package com.example.debit

import com.example.debit.data.Subscription
import com.example.debit.data.SubscriptionDao
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import com.example.debit.ui.utils.SubscriptionScheduleUtils
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

internal class FakeSqliteSubscriptionDao : SubscriptionDao {
    private var seq = 0L
    private val rows = linkedMapOf<Long, Subscription>()
    private val state = MutableStateFlow<List<Subscription>>(emptyList())

    private fun emitSnapshot() {
        state.value = rows.values.sortedBy { it.billingDay }
    }

    override fun getAllSubscriptions(): Flow<List<Subscription>> = state

    override suspend fun getAllSubscriptionsOnce(): List<Subscription> {
        return rows.values.sortedBy { it.billingDay }
    }

    override suspend fun insertSubscription(subscription: Subscription): Long {
        val id = if (subscription.id == 0L) ++seq else {
            if (subscription.id > seq) seq = subscription.id
            subscription.id
        }
        rows[id] = subscription.copy(id = id)
        emitSnapshot()
        return id
    }

    override suspend fun updateSubscription(subscription: Subscription) {
        if (rows.containsKey(subscription.id)) {
            rows[subscription.id] = subscription
            emitSnapshot()
        }
    }

    override suspend fun deleteSubscription(subscription: Subscription) {
        rows.remove(subscription.id)
        emitSnapshot()
    }

    override suspend fun deleteAllSubscriptions() {
        rows.clear()
        emitSnapshot()
    }
}

class SubscriptionIsolationAndIdempotencyTest {

    private fun ts(year: Int, month1To12: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, month1To12 - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun multipleSameDaySubscriptionsAndManualNotes_doNotBlockEachOther() {
        runTest {
            val txDao = FakeSqliteTransactionDao()
            val subDao = FakeSqliteSubscriptionDao()
            val mutex = Mutex()
            val nowMs = ts(2026, 12, 15, 10, 0)
            val anchor = SubscriptionScheduleUtils.initialLastProcessedDateForNewSubscription(
                isCustomInterval = false,
                intervalDays = 30,
                billingHour = 9,
                billingMinute = 0,
                nowMs = nowMs
            )

            // Pre-existing manual transactions with "固定扣款", "固定收入", and overlapping names on the exact same day!
            txDao.insertTransaction(
                Transaction(
                    amount = 50.0,
                    category = "日常",
                    type = TransactionType.EXPENSE,
                    date = ts(2026, 12, 15, 8, 30),
                    note = "固定扣款手續費"
                )
            )
            txDao.insertTransaction(
                Transaction(
                    amount = 999.0,
                    category = "娛樂",
                    type = TransactionType.EXPENSE,
                    date = ts(2026, 12, 15, 8, 45),
                    note = "幫朋友買 LINE 點數"
                )
            )

            // Five distinct recurring items all due on the 15th (including overlapping names & two identical names!)
            subDao.insertSubscription(Subscription(name = "房租", amount = 15000.0, billingDay = 15, billingHour = 9, billingMinute = 0, lastProcessedDate = anchor))
            subDao.insertSubscription(Subscription(name = "LINE", amount = 100.0, billingDay = 15, billingHour = 9, billingMinute = 0, lastProcessedDate = anchor))
            subDao.insertSubscription(Subscription(name = "LINE Music", amount = 149.0, billingDay = 15, billingHour = 9, billingMinute = 0, lastProcessedDate = anchor))
            subDao.insertSubscription(Subscription(name = "定存扣款", amount = 3000.0, billingDay = 15, billingHour = 9, billingMinute = 0, lastProcessedDate = anchor))
            subDao.insertSubscription(Subscription(name = "定存扣款", amount = 3000.0, billingDay = 15, billingHour = 9, billingMinute = 0, lastProcessedDate = anchor))
            subDao.insertSubscription(Subscription(name = "薪水", amount = 55000.0, billingDay = 15, billingHour = 9, billingMinute = 0, type = TransactionType.INCOME, category = "薪水", lastProcessedDate = anchor))

            val inserted = SubscriptionScheduleUtils.processDueSubscriptions(
                mutex = mutex,
                nowMs = nowMs,
                fetchSubscriptions = { subDao.getAllSubscriptionsOnce() },
                fetchTodayTransactionsForLegacyInit = { s, e -> txDao.getRecentTransactions(s, e) },
                insertTransaction = { txDao.insertTransaction(it) },
                updateSubscription = { subDao.updateSubscription(it) }
            )

            assertEquals(6, inserted)
            val allTxs = txDao.getAllTransactions().first()
            assertEquals(8, allTxs.size) // 2 manual + 6 recurring
            assertEquals(2, allTxs.count { it.note == "固定扣款: 定存扣款" })
            assertEquals(1, allTxs.count { it.note == "固定扣款: LINE" })
            assertEquals(1, allTxs.count { it.note == "固定扣款: LINE Music" })
            assertEquals(1, allTxs.count { it.note == "固定扣款: 房租" })
            assertEquals(1, allTxs.count { it.note == "固定收入: 薪水" })
        }
    }

    @Test
    fun concurrentAndRepeatedTriggers_recordEachSubscriptionStrictlyOnce() {
        runTest {
            val txDao = FakeSqliteTransactionDao()
            val subDao = FakeSqliteSubscriptionDao()
            val mutex = Mutex()
            val nowMs = ts(2026, 12, 20, 12, 0)
            val anchor = ts(2026, 11, 20, 9, 0)

            subDao.insertSubscription(Subscription(name = "Netflix", amount = 390.0, billingDay = 20, billingHour = 9, billingMinute = 0, lastProcessedDate = anchor))
            subDao.insertSubscription(Subscription(name = "iCloud", amount = 90.0, billingDay = 20, billingHour = 9, billingMinute = 0, lastProcessedDate = anchor))

            // Fire 12 concurrent coroutines simultaneously
            val results = (1..12).map {
                async {
                    SubscriptionScheduleUtils.processDueSubscriptions(
                        mutex = mutex,
                        nowMs = nowMs,
                        fetchSubscriptions = { subDao.getAllSubscriptionsOnce() },
                        fetchTodayTransactionsForLegacyInit = { s, e -> txDao.getRecentTransactions(s, e) },
                        insertTransaction = { txDao.insertTransaction(it) },
                        updateSubscription = { subDao.updateSubscription(it) }
                    )
                }
            }.awaitAll()

            // Total across all 12 concurrent runs must be strictly 2 (1 Netflix + 1 iCloud)
            assertEquals(2, results.sum())
            assertEquals(2, txDao.getAllTransactions().first().size)

            // Even if user deletes one transaction manually and triggers check again, it must NOT re-bill the same period
            val netflixTx = txDao.getAllTransactions().first().first { it.note == "固定扣款: Netflix" }
            txDao.deleteTransaction(netflixTx)

            val rerunCount = SubscriptionScheduleUtils.processDueSubscriptions(
                mutex = mutex,
                nowMs = nowMs + 60_000L,
                fetchSubscriptions = { subDao.getAllSubscriptionsOnce() },
                fetchTodayTransactionsForLegacyInit = { s, e -> txDao.getRecentTransactions(s, e) },
                insertTransaction = { txDao.insertTransaction(it) },
                updateSubscription = { subDao.updateSubscription(it) }
            )
            assertEquals(0, rerunCount)
            assertEquals(1, txDao.getAllTransactions().first().size)
        }
    }

    @Test
    fun legacyUpgradeWithTwoSameNameItems_consumesExistingTodayRecordOneToOneWithoutBlockingSecondItem() {
        runTest {
            val txDao = FakeSqliteTransactionDao()
            val subDao = FakeSqliteSubscriptionDao()
            val mutex = Mutex()
            val nowMs = ts(2026, 12, 31, 15, 0)

            // Pre-upgrade DB already billed ONE "固定扣款: 儲蓄險" today, while user actually has TWO legacy "儲蓄險" subscriptions (lastProcessedDate = 0)
            txDao.insertTransaction(
                Transaction(
                    amount = 2000.0,
                    category = "日常",
                    type = TransactionType.EXPENSE,
                    date = ts(2026, 12, 31, 9, 5),
                    note = "固定扣款: 儲蓄險"
                )
            )
            subDao.insertSubscription(Subscription(name = "儲蓄險", amount = 2000.0, billingDay = 31, billingHour = 9, billingMinute = 0, lastProcessedDate = 0L))
            subDao.insertSubscription(Subscription(name = "儲蓄險", amount = 2000.0, billingDay = 31, billingHour = 9, billingMinute = 0, lastProcessedDate = 0L))

            val inserted = SubscriptionScheduleUtils.processDueSubscriptions(
                mutex = mutex,
                nowMs = nowMs,
                fetchSubscriptions = { subDao.getAllSubscriptionsOnce() },
                fetchTodayTransactionsForLegacyInit = { s, e -> txDao.getRecentTransactions(s, e) },
                insertTransaction = { txDao.insertTransaction(it) },
                updateSubscription = { subDao.updateSubscription(it) }
            )

            // Sub #1 consumes the existing legacy record; Sub #2 is NOT blocked and records once -> total 2 records!
            assertEquals(1, inserted)
            assertEquals(2, txDao.getAllTransactions().first().size)
        }
    }
}
