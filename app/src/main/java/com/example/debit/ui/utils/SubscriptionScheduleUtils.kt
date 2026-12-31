package com.example.debit.ui.utils

import com.example.debit.data.Subscription
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import kotlin.math.abs

data class SubscriptionEvaluationResult(
    val dueTimestamps: List<Long>,
    val updatedLastProcessedDate: Long
)

object SubscriptionScheduleUtils {

    private const val MAX_BACKFILL_PERIODS = 600

    fun expectedTransactionNote(subscription: Subscription): String {
        return if (subscription.type == TransactionType.INCOME) {
            "固定收入: ${subscription.name}"
        } else {
            "固定扣款: ${subscription.name}"
        }
    }

    fun resolvedCategory(subscription: Subscription): String {
        return if (subscription.type == TransactionType.INCOME) {
            subscription.category.ifBlank { "薪水" }
        } else {
            subscription.category.ifBlank { "日常" }
        }
    }

    fun startOfDayMillis(timeMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun isSameCalendarDay(timeA: Long, timeB: Long): Boolean {
        val calA = Calendar.getInstance().apply { timeInMillis = timeA }
        val calB = Calendar.getInstance().apply { timeInMillis = timeB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.MONTH) == calB.get(Calendar.MONTH) &&
            calA.get(Calendar.DAY_OF_MONTH) == calB.get(Calendar.DAY_OF_MONTH)
    }

    /**
     * Computes the exact scheduled due timestamp for a given (year, month 1..12),
     * clamping billingDay to the last day of that month when billingDay exceeds month length,
     * and applying both billingHour and billingMinute.
     */
    fun scheduledTimeForMonth(
        year: Int,
        month1To12: Int,
        billingDay: Int,
        billingHour: Int,
        billingMinute: Int
    ): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1To12 - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDayInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val effectiveDay = billingDay.coerceAtLeast(1).coerceAtMost(maxDayInMonth)
        cal.set(Calendar.DAY_OF_MONTH, effectiveDay)
        cal.set(Calendar.HOUR_OF_DAY, billingHour.coerceIn(0, 23))
        cal.set(Calendar.MINUTE, billingMinute.coerceIn(0, 59))
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun addDaysAtBillingTime(
        baseTimeMillis: Long,
        deltaDays: Int,
        billingHour: Int,
        billingMinute: Int
    ): Long {
        return Calendar.getInstance().apply {
            timeInMillis = baseTimeMillis
            add(Calendar.DAY_OF_MONTH, deltaDays)
            set(Calendar.HOUR_OF_DAY, billingHour.coerceIn(0, 23))
            set(Calendar.MINUTE, billingMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun scheduledTimeIfDueOnTodayDate(sub: Subscription, nowMs: Long): Long? {
        val calNow = Calendar.getInstance().apply { timeInMillis = nowMs }
        val year = calNow.get(Calendar.YEAR)
        val month = calNow.get(Calendar.MONTH) + 1
        val day = calNow.get(Calendar.DAY_OF_MONTH)

        return when {
            sub.isCustomInterval -> {
                Calendar.getInstance().apply {
                    timeInMillis = nowMs
                    set(Calendar.HOUR_OF_DAY, sub.billingHour.coerceIn(0, 23))
                    set(Calendar.MINUTE, sub.billingMinute.coerceIn(0, 59))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
            sub.isAnnual -> {
                val targetMonth = sub.billingMonth.coerceIn(1, 12)
                if (targetMonth != month) {
                    null
                } else {
                    val monthDueMs = scheduledTimeForMonth(year, targetMonth, sub.billingDay, sub.billingHour, sub.billingMinute)
                    val dueDay = Calendar.getInstance().apply { timeInMillis = monthDueMs }.get(Calendar.DAY_OF_MONTH)
                    if (dueDay == day) monthDueMs else null
                }
            }
            else -> {
                val monthDueMs = scheduledTimeForMonth(year, month, sub.billingDay, sub.billingHour, sub.billingMinute)
                val dueDay = Calendar.getInstance().apply { timeInMillis = monthDueMs }.get(Calendar.DAY_OF_MONTH)
                if (dueDay == day) monthDueMs else null
            }
        }
    }

    /**
     * Evaluates due timestamps for [sub] at [nowMs].
     *
     * - When [sub.lastProcessedDate] == 0L (legacy/upgraded records):
     *   never backfills historical periods prior to today, and checks [alreadyRecordedToday]
     *   so an item already recorded today before upgrading is not billed twice.
     * - When [sub.lastProcessedDate] > 0L:
     *   returns all missed scheduled due timestamps strictly in (lastProcessedDate, nowMs]
     *   in chronological order, each carrying its original scheduled due date/time.
     */
    fun evaluateSubscription(
        sub: Subscription,
        nowMs: Long,
        alreadyRecordedToday: Boolean = false
    ): SubscriptionEvaluationResult {
        val todayStartMs = startOfDayMillis(nowMs)

        if (sub.lastProcessedDate == 0L) {
            val todayDueMs = scheduledTimeIfDueOnTodayDate(sub, nowMs)
            if (todayDueMs == null) {
                return SubscriptionEvaluationResult(
                    dueTimestamps = emptyList(),
                    updatedLastProcessedDate = todayStartMs - 1L
                )
            }
            if (alreadyRecordedToday) {
                return SubscriptionEvaluationResult(
                    dueTimestamps = emptyList(),
                    updatedLastProcessedDate = todayDueMs
                )
            }
            return if (todayDueMs <= nowMs) {
                SubscriptionEvaluationResult(
                    dueTimestamps = listOf(todayDueMs),
                    updatedLastProcessedDate = todayDueMs
                )
            } else {
                val preTodayAnchor = if (sub.isCustomInterval) {
                    addDaysAtBillingTime(
                        baseTimeMillis = todayDueMs,
                        deltaDays = -sub.intervalDays.coerceAtLeast(1),
                        billingHour = sub.billingHour,
                        billingMinute = sub.billingMinute
                    )
                } else {
                    todayStartMs - 1L
                }
                SubscriptionEvaluationResult(
                    dueTimestamps = emptyList(),
                    updatedLastProcessedDate = preTodayAnchor
                )
            }
        }

        val anchorMs = sub.lastProcessedDate
        if (anchorMs >= nowMs) {
            return SubscriptionEvaluationResult(
                dueTimestamps = emptyList(),
                updatedLastProcessedDate = anchorMs
            )
        }

        val dueList = mutableListOf<Long>()
        val calAnchor = Calendar.getInstance().apply { timeInMillis = anchorMs }
        val calNow = Calendar.getInstance().apply { timeInMillis = nowMs }
        val nowYear = calNow.get(Calendar.YEAR)
        val nowMonth = calNow.get(Calendar.MONTH) + 1

        when {
            sub.isCustomInterval -> {
                val stepDays = sub.intervalDays.coerceAtLeast(1)
                var candidateMs = Calendar.getInstance().apply {
                    timeInMillis = anchorMs
                    set(Calendar.HOUR_OF_DAY, sub.billingHour.coerceIn(0, 23))
                    set(Calendar.MINUTE, sub.billingMinute.coerceIn(0, 59))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                while (candidateMs <= anchorMs) {
                    candidateMs = addDaysAtBillingTime(candidateMs, stepDays, sub.billingHour, sub.billingMinute)
                }

                while (candidateMs <= nowMs && dueList.size < MAX_BACKFILL_PERIODS) {
                    dueList.add(candidateMs)
                    candidateMs = addDaysAtBillingTime(candidateMs, stepDays, sub.billingHour, sub.billingMinute)
                }
            }
            sub.isAnnual -> {
                val targetMonth = sub.billingMonth.coerceIn(1, 12)
                var year = calAnchor.get(Calendar.YEAR)
                while (year <= nowYear && dueList.size < MAX_BACKFILL_PERIODS) {
                    val dueMs = scheduledTimeForMonth(
                        year = year,
                        month1To12 = targetMonth,
                        billingDay = sub.billingDay,
                        billingHour = sub.billingHour,
                        billingMinute = sub.billingMinute
                    )
                    if (dueMs > anchorMs && dueMs <= nowMs) {
                        dueList.add(dueMs)
                    }
                    year++
                }
            }
            else -> {
                var year = calAnchor.get(Calendar.YEAR)
                var month = calAnchor.get(Calendar.MONTH) + 1
                while ((year < nowYear || (year == nowYear && month <= nowMonth)) && dueList.size < MAX_BACKFILL_PERIODS) {
                    val dueMs = scheduledTimeForMonth(
                        year = year,
                        month1To12 = month,
                        billingDay = sub.billingDay,
                        billingHour = sub.billingHour,
                        billingMinute = sub.billingMinute
                    )
                    if (dueMs > anchorMs && dueMs <= nowMs) {
                        dueList.add(dueMs)
                    }
                    if (month == 12) {
                        year++
                        month = 1
                    } else {
                        month++
                    }
                }
            }
        }

        val finalLastProcessed = dueList.lastOrNull() ?: anchorMs
        return SubscriptionEvaluationResult(
            dueTimestamps = dueList,
            updatedLastProcessedDate = finalLastProcessed
        )
    }

    fun initialLastProcessedDateForNewSubscription(
        isCustomInterval: Boolean,
        intervalDays: Int,
        billingHour: Int,
        billingMinute: Int,
        nowMs: Long
    ): Long {
        return if (isCustomInterval) {
            val todayAtBillingTime = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, billingHour.coerceIn(0, 23))
                set(Calendar.MINUTE, billingMinute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            addDaysAtBillingTime(
                baseTimeMillis = todayAtBillingTime,
                deltaDays = -intervalDays.coerceAtLeast(1),
                billingHour = billingHour,
                billingMinute = billingMinute
            )
        } else {
            startOfDayMillis(nowMs) - 1L
        }
    }

    fun isLegacyRecordedToday(
        sub: Subscription,
        transactions: List<Transaction>,
        nowMs: Long
    ): Boolean {
        val expectedNote = expectedTransactionNote(sub)
        return transactions.any { tx ->
            isSameCalendarDay(tx.date, nowMs) &&
                tx.type == sub.type &&
                abs(tx.amount - sub.amount) < 0.005 &&
                tx.note == expectedNote
        }
    }

    /**
     * Thread-safe, idempotent processor that tracks each [Subscription]'s own [Subscription.lastProcessedDate]
     * rather than inspecting transaction notes, and wraps each subscription's transaction insertion(s)
     * plus [Subscription.lastProcessedDate] update atomically inside [runInTransaction].
     */
    suspend fun processDueSubscriptions(
        mutex: Mutex,
        nowMs: Long,
        fetchSubscriptions: suspend () -> List<Subscription>,
        fetchTodayTransactionsForLegacyInit: suspend (startOfDayMs: Long, endOfDayMs: Long) -> List<Transaction>,
        insertTransaction: suspend (Transaction) -> Long,
        updateSubscription: suspend (Subscription) -> Unit,
        runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() },
        onSubscriptionBilled: (Subscription) -> Unit = {}
    ): Int = mutex.withLock {
        val currentSubs = fetchSubscriptions()
        if (currentSubs.isEmpty()) return@withLock 0

        val todayStartMs = startOfDayMillis(nowMs)
        val todayEndMs = addDaysAtBillingTime(todayStartMs, 1, 0, 0) - 1L

        val availableLegacyTodayTxs: MutableList<Transaction> = if (currentSubs.any { it.lastProcessedDate == 0L }) {
            fetchTodayTransactionsForLegacyInit(todayStartMs, todayEndMs).toMutableList()
        } else {
            mutableListOf()
        }

        var totalInserted = 0
        for (sub in currentSubs) {
            val alreadyRecordedToday = if (sub.lastProcessedDate == 0L) {
                val expectedNote = expectedTransactionNote(sub)
                val matchedIdx = availableLegacyTodayTxs.indexOfFirst { tx ->
                    isSameCalendarDay(tx.date, nowMs) &&
                        tx.type == sub.type &&
                        abs(tx.amount - sub.amount) < 0.005 &&
                        tx.note == expectedNote
                }
                if (matchedIdx >= 0) {
                    availableLegacyTodayTxs.removeAt(matchedIdx)
                    true
                } else {
                    false
                }
            } else {
                false
            }

            val eval = evaluateSubscription(
                sub = sub,
                nowMs = nowMs,
                alreadyRecordedToday = alreadyRecordedToday
            )

            val shouldUpdateLastProcessed = eval.updatedLastProcessedDate != sub.lastProcessedDate
            if (eval.dueTimestamps.isNotEmpty() || shouldUpdateLastProcessed) {
                val noteText = expectedTransactionNote(sub)
                val categoryText = resolvedCategory(sub)
                runInTransaction {
                    for (dueTimeMs in eval.dueTimestamps) {
                        insertTransaction(
                            Transaction(
                                amount = sub.amount,
                                category = categoryText,
                                note = noteText,
                                date = dueTimeMs,
                                type = sub.type
                            )
                        )
                    }
                    if (shouldUpdateLastProcessed) {
                        updateSubscription(sub.copy(lastProcessedDate = eval.updatedLastProcessedDate))
                    }
                }
                totalInserted += eval.dueTimestamps.size
                if (eval.dueTimestamps.isNotEmpty()) {
                    onSubscriptionBilled(sub)
                }
            }
        }
        totalInserted
    }
}

/**
 * Coordinates recurring subscription checks across initial/Flow emissions and Activity foreground (onResume)
 * triggers, sharing a single [mutex] instance and executing DB writes atomically via [runInTransaction].
 */
class SubscriptionBillingCoordinator(
    val mutex: Mutex = Mutex(),
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val fetchSubscriptions: suspend () -> List<Subscription>,
    private val fetchTodayTransactionsForLegacyInit: suspend (startOfDayMs: Long, endOfDayMs: Long) -> List<Transaction>,
    private val insertTransaction: suspend (Transaction) -> Long,
    private val updateSubscription: suspend (Subscription) -> Unit,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit,
    private val onSubscriptionBilled: (Subscription) -> Unit = {},
    private val onBatchCommitted: (insertedCount: Int) -> Unit = {}
) {
    fun observeSubscriptions(
        scope: CoroutineScope,
        subscriptionsFlow: Flow<List<Subscription>>
    ): Job {
        return scope.launch {
            subscriptionsFlow.collect {
                checkAndApplyDueSubscriptions()
            }
        }
    }

    fun onAppResumed(scope: CoroutineScope): Job {
        return scope.launch {
            checkAndApplyDueSubscriptions()
        }
    }

    suspend fun checkAndApplyDueSubscriptions(nowMs: Long = nowProvider()): Int {
        val insertedCount = SubscriptionScheduleUtils.processDueSubscriptions(
            mutex = mutex,
            nowMs = nowMs,
            fetchSubscriptions = fetchSubscriptions,
            fetchTodayTransactionsForLegacyInit = fetchTodayTransactionsForLegacyInit,
            insertTransaction = insertTransaction,
            updateSubscription = updateSubscription,
            runInTransaction = runInTransaction,
            onSubscriptionBilled = onSubscriptionBilled
        )
        if (insertedCount > 0) {
            onBatchCommitted(insertedCount)
        }
        return insertedCount
    }
}
