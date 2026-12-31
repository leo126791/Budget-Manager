package com.example.debit

import com.example.debit.data.DebitRepository
import com.example.debit.data.Subscription
import com.example.debit.data.SubscriptionDao
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionDao
import com.example.debit.ui.utils.SubscriptionBillingCoordinator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Calendar

/**
 * Simulates RoomDatabase.withTransaction atomicity across [TransactionDao] and [SubscriptionDao]:
 * snapshots both tables + sequences when entering a transaction, commits on normal completion,
 * and rolls back both tables if any DAO operation inside the transaction throws.
 */
private class AtomicFakeDatabase {
    private var txSeq = 0L
    private var subSeq = 0L
    private val txRows = linkedMapOf<Long, Transaction>()
    private val subRows = linkedMapOf<Long, Subscription>()

    private val txFlow = MutableStateFlow<List<Transaction>>(emptyList())
    private val subFlow = MutableStateFlow<List<Subscription>>(emptyList())

    private var inTransactionDepth = 0
    var transactionBeginCount = 0
        private set
    var transactionCommitCount = 0
        private set
    var transactionRollbackCount = 0
        private set

    var failOnUpdateSubscription: Boolean = false
    var failOnInsertTransactionAttempt: Int? = null
    private var insertAttemptCounter = 0

    private fun emitSnapshotsIfTopLevel() {
        if (inTransactionDepth == 0) {
            txFlow.value = txRows.values.sortedByDescending { it.date }
            subFlow.value = subRows.values.sortedBy { it.billingDay }
        }
    }

    suspend fun runInTransaction(block: suspend () -> Unit) {
        transactionBeginCount++
        val savedTxSeq = txSeq
        val savedSubSeq = subSeq
        val savedTxRows = LinkedHashMap(txRows)
        val savedSubRows = LinkedHashMap(subRows)
        inTransactionDepth++
        try {
            block()
            inTransactionDepth--
            transactionCommitCount++
            emitSnapshotsIfTopLevel()
        } catch (t: Throwable) {
            inTransactionDepth--
            txSeq = savedTxSeq
            subSeq = savedSubSeq
            txRows.clear()
            txRows.putAll(savedTxRows)
            subRows.clear()
            subRows.putAll(savedSubRows)
            transactionRollbackCount++
            emitSnapshotsIfTopLevel()
            throw t
        }
    }

    val transactionDao: TransactionDao = object : TransactionDao {
        override fun getAllTransactions(): Flow<List<Transaction>> = txFlow

        override fun getTransactionsByDateRange(startTime: Long, endTime: Long): Flow<List<Transaction>> {
            return txFlow.map { list -> list.filter { it.date in startTime..endTime } }
        }

        override suspend fun getRecentTransactions(startTime: Long, endTime: Long): List<Transaction> {
            return txRows.values.filter { it.date in startTime..endTime }
        }

        override suspend fun insertTransaction(transaction: Transaction): Long {
            insertAttemptCounter++
            if (failOnInsertTransactionAttempt == insertAttemptCounter) {
                throw IllegalStateException("Simulated SQLite insert failure on attempt #$insertAttemptCounter")
            }
            val id = if (transaction.id == 0L) ++txSeq else {
                if (transaction.id > txSeq) txSeq = transaction.id
                transaction.id
            }
            txRows[id] = transaction.copy(id = id)
            emitSnapshotsIfTopLevel()
            return id
        }

        override suspend fun updateTransaction(transaction: Transaction) {
            if (txRows.containsKey(transaction.id)) {
                txRows[transaction.id] = transaction
                emitSnapshotsIfTopLevel()
            }
        }

        override suspend fun deleteTransaction(transaction: Transaction) {
            txRows.remove(transaction.id)
            emitSnapshotsIfTopLevel()
        }

        override suspend fun deleteAllTransactions() {
            txRows.clear()
            emitSnapshotsIfTopLevel()
        }
    }

    val subscriptionDao: SubscriptionDao = object : SubscriptionDao {
        override fun getAllSubscriptions(): Flow<List<Subscription>> = subFlow

        override suspend fun getAllSubscriptionsOnce(): List<Subscription> {
            return subRows.values.sortedBy { it.billingDay }
        }

        override suspend fun insertSubscription(subscription: Subscription): Long {
            val id = if (subscription.id == 0L) ++subSeq else {
                if (subscription.id > subSeq) subSeq = subscription.id
                subscription.id
            }
            subRows[id] = subscription.copy(id = id)
            emitSnapshotsIfTopLevel()
            return id
        }

        override suspend fun updateSubscription(subscription: Subscription) {
            if (failOnUpdateSubscription) {
                throw IllegalStateException("Simulated SQLite failure updating lastProcessedDate")
            }
            if (subRows.containsKey(subscription.id)) {
                subRows[subscription.id] = subscription
                emitSnapshotsIfTopLevel()
            }
        }

        override suspend fun deleteSubscription(subscription: Subscription) {
            subRows.remove(subscription.id)
            emitSnapshotsIfTopLevel()
        }

        override suspend fun deleteAllSubscriptions() {
            subRows.clear()
            emitSnapshotsIfTopLevel()
        }
    }

    fun resetInsertAttemptCounter() {
        insertAttemptCounter = 0
    }
}

class SubscriptionForegroundAndTransactionTest {

    private fun ts(year: Int, month1To12: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, month1To12 - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun onAppResumed_billsDueSubscriptionAfterBackgroundTimeAdvance_andSharesExactSameMutexWithFlowObserver() = runTest {
        val db = AtomicFakeDatabase()
        val repository = DebitRepository(
            transactionDao = db.transactionDao,
            budgetDao = EmptyBudgetDao(),
            subscriptionDao = db.subscriptionDao,
            savingsGoalDao = EmptySavingsGoalDao(),
            transactionRunnerOverride = { block -> db.runInTransaction(block) }
        )

        var currentNowMs = ts(2026, 12, 15, 8, 55) // 5 minutes BEFORE 09:00 billing time
        val sharedMutex = Mutex()
        val billedNotifications = mutableListOf<String>()
        var batchCommittedCalls = 0

        repository.addSubscription(
            Subscription(
                name = "Spotify",
                amount = 149.0,
                billingDay = 15,
                billingHour = 9,
                billingMinute = 0,
                lastProcessedDate = ts(2026, 11, 15, 9, 0)
            )
        )

        val coordinator = SubscriptionBillingCoordinator(
            mutex = sharedMutex,
            nowProvider = { currentNowMs },
            fetchSubscriptions = { repository.getSubscriptionsSnapshot() },
            fetchTodayTransactionsForLegacyInit = { s, e -> repository.getRecentTransactions(s, e) },
            insertTransaction = { repository.addTransaction(it) },
            updateSubscription = { repository.updateSubscription(it) },
            runInTransaction = { block -> repository.runInTransaction(block) },
            onSubscriptionBilled = { billedNotifications.add(it.name) },
            onBatchCommitted = { batchCommittedCalls++ }
        )

        assertSame(sharedMutex, coordinator.mutex)

        // 1. Start Flow observer (as in DebitViewModel.init) at 08:55 -> not yet due
        val observerJob = coordinator.observeSubscriptions(backgroundScope, repository.allSubscriptions)
        advanceUntilIdle()
        assertEquals(0, repository.allTransactions.first().size)
        assertEquals(0, db.transactionBeginCount) // No unnecessary write transaction when nothing changed

        // 2. App sits in background until 09:05; subscriptions Flow does NOT emit because table didn't change
        currentNowMs = ts(2026, 12, 15, 9, 5)
        advanceUntilIdle()
        assertEquals(0, repository.allTransactions.first().size)

        // 3. Verify onAppResumed uses the EXACT same sharedMutex:
        // Hold sharedMutex externally, launch onAppResumed, confirm it suspends on sharedMutex until unlocked
        sharedMutex.lock()
        val resumeJob = coordinator.onAppResumed(this)
        advanceUntilIdle()
        assertFalse("onAppResumed must wait on the shared subscription mutex", resumeJob.isCompleted)
        assertEquals(0, repository.allTransactions.first().size)

        sharedMutex.unlock()
        resumeJob.join()
        advanceUntilIdle()

        // 4. Billed exactly once inside 1 atomic transaction, even though updating lastProcessedDate also re-triggered Flow observer!
        val txs = repository.allTransactions.first()
        assertEquals(1, txs.size)
        assertEquals("固定扣款: Spotify", txs.single().note)
        assertEquals(ts(2026, 12, 15, 9, 0), txs.single().date)
        assertEquals(ts(2026, 12, 15, 9, 0), repository.getSubscriptionsSnapshot().single().lastProcessedDate)
        assertEquals(listOf("Spotify"), billedNotifications)
        assertEquals(1, batchCommittedCalls)
        assertEquals(1, db.transactionCommitCount)

        // 5. Multiple concurrent onAppResumed triggers at 09:10 must not duplicate billing or open extra write transactions
        currentNowMs = ts(2026, 12, 15, 9, 10)
        (1..6).map { async { coordinator.onAppResumed(this).join() } }.awaitAll()
        advanceUntilIdle()
        assertEquals(1, repository.allTransactions.first().size)
        assertEquals(1, db.transactionCommitCount)

        observerJob.cancel()
    }

    @Test
    fun withTransaction_rollsBackInsertedTransactionsWhenLastProcessedDateUpdateFails() = runTest {
        val db = AtomicFakeDatabase()
        val repository = DebitRepository(
            transactionDao = db.transactionDao,
            budgetDao = EmptyBudgetDao(),
            subscriptionDao = db.subscriptionDao,
            savingsGoalDao = EmptySavingsGoalDao(),
            transactionRunnerOverride = { block -> db.runInTransaction(block) }
        )

        val initialAnchor = ts(2026, 9, 10, 9, 0)
        repository.addSubscription(
            Subscription(
                name = "雲端硬碟",
                amount = 65.0,
                billingDay = 10,
                billingHour = 9,
                billingMinute = 0,
                lastProcessedDate = initialAnchor
            )
        )

        val billedNotifications = mutableListOf<String>()
        var batchCommits = 0
        val coordinator = SubscriptionBillingCoordinator(
            nowProvider = { ts(2026, 12, 10, 10, 0) }, // 3 due periods: Oct 10, Nov 10, Dec 10
            fetchSubscriptions = { repository.getSubscriptionsSnapshot() },
            fetchTodayTransactionsForLegacyInit = { s, e -> repository.getRecentTransactions(s, e) },
            insertTransaction = { repository.addTransaction(it) },
            updateSubscription = { repository.updateSubscription(it) },
            runInTransaction = { block -> repository.runInTransaction(block) },
            onSubscriptionBilled = { billedNotifications.add(it.name) },
            onBatchCommitted = { batchCommits++ }
        )

        // Simulate failure on updateSubscription AFTER the 3 transactions are inserted
        db.failOnUpdateSubscription = true
        try {
            coordinator.checkAndApplyDueSubscriptions()
            fail("Expected simulated failure from updateSubscription")
        } catch (_: IllegalStateException) {
            // Expected
        }

        // All 3 inserted transactions MUST be rolled back; no notification or commit callback fired
        assertEquals(1, db.transactionRollbackCount)
        assertEquals(0, db.transactionCommitCount)
        assertTrue(repository.allTransactions.first().isEmpty())
        assertEquals(initialAnchor, repository.getSubscriptionsSnapshot().single().lastProcessedDate)
        assertTrue(billedNotifications.isEmpty())
        assertEquals(0, batchCommits)

        // Simulate failure on 2nd of 3 insertTransaction calls
        db.failOnUpdateSubscription = false
        db.resetInsertAttemptCounter()
        db.failOnInsertTransactionAttempt = 2
        try {
            coordinator.checkAndApplyDueSubscriptions()
            fail("Expected simulated failure on 2nd insertTransaction")
        } catch (_: IllegalStateException) {
            // Expected
        }

        assertEquals(2, db.transactionRollbackCount)
        assertTrue(repository.allTransactions.first().isEmpty())
        assertEquals(initialAnchor, repository.getSubscriptionsSnapshot().single().lastProcessedDate)

        // Once healthy, retry commits all 3 due transactions + lastProcessedDate atomically
        db.failOnInsertTransactionAttempt = null
        val count = coordinator.checkAndApplyDueSubscriptions()
        assertEquals(3, count)
        assertEquals(1, db.transactionCommitCount)
        assertEquals(3, repository.allTransactions.first().size)
        assertEquals(ts(2026, 12, 10, 9, 0), repository.getSubscriptionsSnapshot().single().lastProcessedDate)
        assertEquals(listOf("雲端硬碟"), billedNotifications)
        assertEquals(1, batchCommits)
    }
}
