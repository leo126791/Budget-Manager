package com.example.debit

import com.example.debit.data.Subscription
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import com.example.debit.ui.utils.SubscriptionScheduleUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SubscriptionScheduleTest {

    private fun ts(year: Int, month1To12: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, month1To12 - 1, day, hour, minute, second)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun monthlyBackfill_clampsBillingDay31ToEndOfMonthAndUsesOriginalScheduledDates() {
        val sub = Subscription(
            id = 1L,
            name = "房租",
            amount = 15000.0,
            billingDay = 31,
            billingHour = 9,
            billingMinute = 30,
            lastProcessedDate = ts(2026, 1, 31, 9, 30)
        )

        // User opens app on 2026-04-30 at 09:29 (1 minute before April's 09:30 due time)
        val evalBeforeAprilMinute = SubscriptionScheduleUtils.evaluateSubscription(
            sub = sub,
            nowMs = ts(2026, 4, 30, 9, 29)
        )

        // Feb 2026 (28 days) and Mar 2026 (31 days) must be backfilled with exact scheduled due dates;
        // Apr 30 09:30 is not yet due at 09:29 because billingMinute=30 is respected!
        assertEquals(
            listOf(
                ts(2026, 2, 28, 9, 30),
                ts(2026, 3, 31, 9, 30)
            ),
            evalBeforeAprilMinute.dueTimestamps
        )
        assertEquals(ts(2026, 3, 31, 9, 30), evalBeforeAprilMinute.updatedLastProcessedDate)

        // 1 minute later at 2026-04-30 09:30 -> April's end-of-month (30th) is now due!
        val updatedSub = sub.copy(lastProcessedDate = evalBeforeAprilMinute.updatedLastProcessedDate)
        val evalAtAprilMinute = SubscriptionScheduleUtils.evaluateSubscription(
            sub = updatedSub,
            nowMs = ts(2026, 4, 30, 9, 30)
        )
        assertEquals(listOf(ts(2026, 4, 30, 9, 30)), evalAtAprilMinute.dueTimestamps)
        assertEquals(ts(2026, 4, 30, 9, 30), evalAtAprilMinute.updatedLastProcessedDate)
    }

    @Test
    fun monthlyEndOfMonth_handlesLeapYearFebruary29() {
        val sub = Subscription(
            id = 2L,
            name = "雲端空間",
            amount = 300.0,
            billingDay = 31,
            billingHour = 8,
            billingMinute = 45,
            lastProcessedDate = ts(2028, 1, 31, 8, 45) // 2028 is a leap year
        )

        val eval = SubscriptionScheduleUtils.evaluateSubscription(
            sub = sub,
            nowMs = ts(2028, 3, 2, 12, 0)
        )

        assertEquals(listOf(ts(2028, 2, 29, 8, 45)), eval.dueTimestamps)
    }

    @Test
    fun annualBackfill_clampsFeb29InNonLeapYearsAndBackfillsMissedYears() {
        val sub = Subscription(
            id = 3L,
            name = "年度保險",
            amount = 24000.0,
            billingMonth = 2,
            billingDay = 29,
            isAnnual = true,
            billingHour = 10,
            billingMinute = 15,
            lastProcessedDate = ts(2024, 2, 29, 10, 15)
        )

        val eval = SubscriptionScheduleUtils.evaluateSubscription(
            sub = sub,
            nowMs = ts(2026, 3, 10, 18, 0)
        )

        assertEquals(
            listOf(
                ts(2025, 2, 28, 10, 15),
                ts(2026, 2, 28, 10, 15)
            ),
            eval.dueTimestamps
        )
        assertEquals(ts(2026, 2, 28, 10, 15), eval.updatedLastProcessedDate)
    }

    @Test
    fun customIntervalBackfill_backfillsAllMissedIntervalsWithoutClockDrift() {
        // Suppose previous legacy run saved wall-clock 21:40 instead of scheduled 09:15
        val sub = Subscription(
            id = 4L,
            name = "雙週薪資",
            amount = 30000.0,
            type = TransactionType.INCOME,
            isCustomInterval = true,
            intervalDays = 14,
            billingHour = 9,
            billingMinute = 15,
            lastProcessedDate = ts(2026, 11, 1, 21, 40)
        )

        val eval = SubscriptionScheduleUtils.evaluateSubscription(
            sub = sub,
            nowMs = ts(2026, 11, 29, 9, 20)
        )

        assertEquals(
            listOf(
                ts(2026, 11, 15, 9, 15),
                ts(2026, 11, 29, 9, 15)
            ),
            eval.dueTimestamps
        )
        assertEquals(ts(2026, 11, 29, 9, 15), eval.updatedLastProcessedDate)
    }

    @Test
    fun legacyZeroLastProcessedDate_doesNotBackfillPastHistoryBeforeToday_andTracksFutureMissedMonths() {
        // Upgraded subscription with lastProcessedDate == 0L, billingDay = 5, opened on Dec 31
        val legacySub = Subscription(
            id = 5L,
            name = "Netflix",
            amount = 390.0,
            billingDay = 5,
            billingHour = 9,
            billingMinute = 0,
            lastProcessedDate = 0L
        )

        val upgradeEval = SubscriptionScheduleUtils.evaluateSubscription(
            sub = legacySub,
            nowMs = ts(2026, 12, 31, 18, 0),
            alreadyRecordedToday = false
        )

        // Must NOT backfill Dec 5 or any earlier month!
        assertTrue(upgradeEval.dueTimestamps.isEmpty())
        assertTrue(upgradeEval.updatedLastProcessedDate > 0L)

        // User then misses Jan 5 and opens app on Jan 10, 2027 -> Jan 5 MUST be backfilled!
        val afterUpgradeSub = legacySub.copy(lastProcessedDate = upgradeEval.updatedLastProcessedDate)
        val janEval = SubscriptionScheduleUtils.evaluateSubscription(
            sub = afterUpgradeSub,
            nowMs = ts(2027, 1, 10, 12, 0)
        )
        assertEquals(listOf(ts(2027, 1, 5, 9, 0)), janEval.dueTimestamps)
    }

    @Test
    fun legacyZeroLastProcessedDate_doesNotDuplicateItemAlreadyRecordedToday() {
        val nowMs = ts(2026, 12, 31, 18, 0)
        val legacySub = Subscription(
            id = 6L,
            name = "Spotify",
            amount = 149.0,
            billingDay = 31,
            billingHour = 9,
            billingMinute = 0,
            lastProcessedDate = 0L
        )
        val existingTxToday = listOf(
            Transaction(
                id = 100L,
                amount = 149.0,
                category = "日常",
                type = TransactionType.EXPENSE,
                date = ts(2026, 12, 31, 10, 5),
                note = "固定扣款: Spotify"
            )
        )

        val alreadyToday = SubscriptionScheduleUtils.isLegacyRecordedToday(legacySub, existingTxToday, nowMs)
        assertTrue(alreadyToday)

        val eval = SubscriptionScheduleUtils.evaluateSubscription(
            sub = legacySub,
            nowMs = nowMs,
            alreadyRecordedToday = alreadyToday
        )
        assertTrue(eval.dueTimestamps.isEmpty())
        assertEquals(ts(2026, 12, 31, 9, 0), eval.updatedLastProcessedDate)
    }

    @Test
    fun legacyZeroLastProcessedDate_onBillingDayBeforeDueMinute_waitsUntilBillingMinuteArrives() {
        val legacySub = Subscription(
            id = 7L,
            name = "健身房",
            amount = 1200.0,
            billingDay = 31,
            billingHour = 9,
            billingMinute = 45,
            lastProcessedDate = 0L
        )

        // Opened at 09:10 on Dec 31 (before 09:45)
        val earlyEval = SubscriptionScheduleUtils.evaluateSubscription(
            sub = legacySub,
            nowMs = ts(2026, 12, 31, 9, 10),
            alreadyRecordedToday = false
        )
        assertTrue(earlyEval.dueTimestamps.isEmpty())
        assertTrue(earlyEval.updatedLastProcessedDate > 0L)

        // Opened again at 09:45 on Dec 31 -> fires once with 09:45 timestamp
        val subAfterAnchor = legacySub.copy(lastProcessedDate = earlyEval.updatedLastProcessedDate)
        val onTimeEval = SubscriptionScheduleUtils.evaluateSubscription(
            sub = subAfterAnchor,
            nowMs = ts(2026, 12, 31, 9, 45),
            alreadyRecordedToday = false
        )
        assertEquals(listOf(ts(2026, 12, 31, 9, 45)), onTimeEval.dueTimestamps)
    }
}
