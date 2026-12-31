package com.example.debit

import com.example.debit.data.TransactionType
import com.example.debit.service.NotificationDedupTracker
import com.example.debit.service.NotificationPayload
import com.example.debit.service.PaymentNotificationAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentNotificationDedupAndRewardTest {

    @Test
    fun dedup_skipsInPlaceUpdateOfSameNotification_bothImmediateEnrichmentAndLaterReDelivery() {
        val tracker = NotificationDedupTracker()
        val t0 = 1_735_000_000_000L

        // Initial post on sbnKey "0|com.google.android.apps.walletnfcrel|101|null|10200"
        val initialPayload = NotificationPayload(
            sbnKey = "0|com.google.android.apps.walletnfcrel|101|null|10200",
            packageName = "com.google.android.apps.walletnfcrel",
            postTime = t0,
            notificationWhen = t0,
            title = "Google 錢包",
            text = "透過 Visa 支付 NT$150"
        )
        val initialCandidate = PaymentNotificationAnalyzer.parseNotification(initialPayload)
        assertNotNull(initialCandidate)
        assertFalse(tracker.shouldSkipAsDuplicateAndRecord(initialPayload, initialCandidate!!, nowMs = t0))

        // 800ms later: app updates the SAME notification in-place with merchant details
        val enrichedUpdatePayload = initialPayload.copy(
            postTime = t0 + 800L,
            notificationWhen = t0 + 800L,
            title = "星巴克",
            text = "Google 錢包 • 透過 Visa 支付 NT$150"
        )
        val enrichedCandidate = PaymentNotificationAnalyzer.parseNotification(enrichedUpdatePayload)!!
        assertTrue(tracker.shouldSkipAsDuplicateAndRecord(enrichedUpdatePayload, enrichedCandidate, nowMs = t0 + 800L))

        // 60 seconds later: Android ranking/channel update re-delivers the notification with preserved notificationWhen
        val rankingReDelivery = enrichedUpdatePayload.copy(
            postTime = t0 + 800L,
            notificationWhen = t0 + 800L
        )
        assertTrue(tracker.shouldSkipAsDuplicateAndRecord(rankingReDelivery, enrichedCandidate, nowMs = t0 + 60_000L))

        // Group summary notification echoing the same payment must also be skipped
        val groupSummary = enrichedUpdatePayload.copy(
            sbnKey = "0|com.google.android.apps.walletnfcrel|0|summary|10200",
            isGroupSummary = true
        )
        assertTrue(tracker.shouldSkipAsDuplicateAndRecord(groupSummary, enrichedCandidate, nowMs = t0 + 900L))
    }

    @Test
    fun dedup_allowsTwoSameAmountPurchases_withDifferentKeysOrReusedFixedIdOrAfterDismissal() {
        val tracker = NotificationDedupTracker()
        val t0 = 1_735_100_000_000L

        // Case A: Two NT$55 purchases at 7-ELEVEN 3 seconds apart with distinct notification keys
        val purchase1 = NotificationPayload(
            sbnKey = "0|jp.naver.line.android|501|tx1|10123",
            packageName = "jp.naver.line.android",
            postTime = t0,
            notificationWhen = t0,
            title = "LINE 錢包",
            text = "LINE Pay 付款完成：於 7-ELEVEN 消費 NT$55"
        )
        val purchase2DifferentKey = purchase1.copy(
            sbnKey = "0|jp.naver.line.android|502|tx2|10123",
            postTime = t0 + 3_000L,
            notificationWhen = t0 + 3_000L
        )

        val cand1 = PaymentNotificationAnalyzer.parseNotification(purchase1)!!
        val cand2 = PaymentNotificationAnalyzer.parseNotification(purchase2DifferentKey)!!

        assertFalse(tracker.shouldSkipAsDuplicateAndRecord(purchase1, cand1, nowMs = t0))
        assertFalse(tracker.shouldSkipAsDuplicateAndRecord(purchase2DifferentKey, cand2, nowMs = t0 + 3_000L))

        // Case B: Wallet app reuses a FIXED notification ID (same sbnKey) for a 2nd NT$150 tap 15 seconds later
        val walletTap1 = NotificationPayload(
            sbnKey = "0|com.google.android.apps.walletnfcrel|1|null|10200",
            packageName = "com.google.android.apps.walletnfcrel",
            postTime = t0 + 20_000L,
            notificationWhen = t0 + 20_000L,
            title = "星巴克",
            text = "Google Pay 已付款 NT$150"
        )
        val walletTap2SameFixedId = walletTap1.copy(
            postTime = t0 + 35_000L,
            notificationWhen = t0 + 35_000L
        )
        val walletCand1 = PaymentNotificationAnalyzer.parseNotification(walletTap1)!!
        val walletCand2 = PaymentNotificationAnalyzer.parseNotification(walletTap2SameFixedId)!!

        assertFalse(tracker.shouldSkipAsDuplicateAndRecord(walletTap1, walletCand1, nowMs = t0 + 20_000L))
        assertFalse(tracker.shouldSkipAsDuplicateAndRecord(walletTap2SameFixedId, walletCand2, nowMs = t0 + 35_000L))

        // Case C: User dismisses notification and makes another same-amount purchase 2s later on same sbnKey
        tracker.onNotificationRemoved(walletTap2SameFixedId.sbnKey)
        val walletTap3AfterDismiss = walletTap1.copy(
            postTime = t0 + 37_000L,
            notificationWhen = t0 + 37_000L
        )
        assertFalse(tracker.shouldSkipAsDuplicateAndRecord(walletTap3AfterDismiss, walletCand2, nowMs = t0 + 37_000L))
    }

    @Test
    fun dedup_serviceRestartCachePersistence_blocksReDeliveredOldNotificationButAllowsNewSameAmountPurchase() {
        val tracker1 = NotificationDedupTracker()
        val t0 = 1_735_200_000_000L

        val payload = NotificationPayload(
            sbnKey = "0|com.google.android.apps.walletnfcrel|99|null|10200",
            packageName = "com.google.android.apps.walletnfcrel",
            postTime = t0,
            notificationWhen = t0,
            title = "全家",
            text = "Google Pay 付款成功 NT$85"
        )
        val cand = PaymentNotificationAnalyzer.parseNotification(payload)!!
        assertFalse(tracker1.shouldSkipAsDuplicateAndRecord(payload, cand, nowMs = t0))

        val exportedJson = tracker1.exportToJson()

        // Simulate service restart 30s later
        val trackerAfterRestart = NotificationDedupTracker()
        trackerAfterRestart.importFromJson(exportedJson, nowMs = t0 + 30_000L)

        // Re-delivery of existing notification -> skipped
        assertTrue(trackerAfterRestart.shouldSkipAsDuplicateAndRecord(payload, cand, nowMs = t0 + 30_000L))

        // Brand-new $85 purchase at FamilyMart 35s later -> recorded!
        val secondPurchase = payload.copy(
            postTime = t0 + 35_000L,
            notificationWhen = t0 + 35_000L
        )
        assertFalse(trackerAfterRestart.shouldSkipAsDuplicateAndRecord(secondPurchase, cand, nowMs = t0 + 35_000L))
    }

    @Test
    fun pointsAndCashbackInExplicitPaymentSuccess_isPreservedWithCorrectAmountAndExpenseType() {
        // 1. LINE Pay payment success mentioning LINE POINTS cashback
        val linePayWithCashback = NotificationPayload(
            sbnKey = "k1",
            packageName = "jp.naver.line.android",
            postTime = 1000L,
            title = "LINE 錢包",
            text = "LINE Pay 付款完成\n商店：7-ELEVEN\n付款金額：NT$ 120\n預計獲得 LINE POINTS 點數回饋 2 點"
        )
        val parsed1 = PaymentNotificationAnalyzer.parseNotification(linePayWithCashback)
        assertNotNull(parsed1)
        assertEquals(TransactionType.EXPENSE, parsed1!!.transactionType)
        assertEquals(120.0, parsed1.amount, 0.01)
        assertEquals("7-ELEVEN", parsed1.merchantName)

        // 2. Points discount NT$20 appears BEFORE actual paid amount NT$130 AND cashback mentions "入帳"
        val linePayPointsOffsetBeforeAmount = NotificationPayload(
            sbnKey = "k2",
            packageName = "jp.naver.line.android",
            postTime = 2000L,
            title = "LINE 錢包",
            text = "LINE Pay 交易成功！於 星巴克 使用點數折抵 NT$20，實際付款金額：NT$130（回饋點數 3 點將於商店請款後入帳）"
        )
        val parsed2 = PaymentNotificationAnalyzer.parseNotification(linePayPointsOffsetBeforeAmount)
        assertNotNull(parsed2)
        assertEquals(TransactionType.EXPENSE, parsed2!!.transactionType) // Must NOT become INCOME despite "入帳"
        assertEquals(130.0, parsed2.amount, 0.01) // Must extract 130, NOT 20!
        assertEquals("星巴克", parsed2.merchantName)

        // 3. Google Wallet payment mentioning cashback percentage
        val gpayWithReward = NotificationPayload(
            sbnKey = "k3",
            packageName = "com.google.android.apps.walletnfcrel",
            postTime = 3000L,
            title = "Google 錢包",
            text = "透過 玉山信用卡 在 全聯 支付 NT$360（享 2% 紅利點數回饋）"
        )
        val parsed3 = PaymentNotificationAnalyzer.parseNotification(gpayWithReward)
        assertNotNull(parsed3)
        assertEquals(TransactionType.EXPENSE, parsed3!!.transactionType)
        assertEquals(360.0, parsed3.amount, 0.01)
        assertEquals("全聯", parsed3.merchantName)
    }

    @Test
    fun promotionalOffersAndStandalonePointsNotices_areStillRejected() {
        val campaignOffer1 = NotificationPayload(
            sbnKey = "p1",
            packageName = "jp.naver.line.android",
            postTime = 1000L,
            title = "LINE 錢包",
            text = "【限時活動】週末使用 LINE Pay 付款滿 NT$200 享 10% 點數回饋！立即領取優惠券"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(campaignOffer1))

        val campaignOffer2 = NotificationPayload(
            sbnKey = "p2",
            packageName = "com.google.android.apps.walletnfcrel",
            postTime = 2000L,
            title = "Google Pay",
            text = "指定通路使用 Google Pay 付款享最高 NT$50 點數回饋"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(campaignOffer2))

        val standalonePointsReward = NotificationPayload(
            sbnKey = "p3",
            packageName = "jp.naver.line.android",
            postTime = 3000L,
            title = "LINE POINTS",
            text = "您已獲得 LINE Pay 點數回饋 5 點（折合 NT$5）"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(standalonePointsReward))
    }

    @Test
    fun explicitPaymentSuccess_containingClaimRecommendOrInviteKeywords_isNotDiscarded() {
        // 1. Contains "領取" (e.g. stamp/reward claim footer on real receipt)
        val paymentWithClaim = NotificationPayload(
            sbnKey = "c1",
            packageName = "jp.naver.line.android",
            postTime = 10_000L,
            title = "LINE 錢包",
            text = "LINE Pay 付款完成\n商店：星巴克\n付款金額：NT$ 155\n您獲得門市集點獎勵，請前往領取"
        )
        val parsedClaim = PaymentNotificationAnalyzer.parseNotification(paymentWithClaim)
        assertNotNull(parsedClaim)
        assertEquals(TransactionType.EXPENSE, parsedClaim!!.transactionType)
        assertEquals(155.0, parsedClaim.amount, 0.01)
        assertEquals("星巴克", parsedClaim.merchantName)

        // 2. Contains "推薦" and "邀請" (e.g. referral footer on real receipt)
        val paymentWithRecommendAndInvite = NotificationPayload(
            sbnKey = "c2",
            packageName = "com.google.android.apps.walletnfcrel",
            postTime = 11_000L,
            title = "全家",
            text = "Google Pay 付款成功 NT$89（推薦並邀請好友使用 Google 錢包）"
        )
        val parsedReferralFooter = PaymentNotificationAnalyzer.parseNotification(paymentWithRecommendAndInvite)
        assertNotNull(parsedReferralFooter)
        assertEquals(TransactionType.EXPENSE, parsedReferralFooter!!.transactionType)
        assertEquals(89.0, parsedReferralFooter.amount, 0.01)
        assertEquals("全家", parsedReferralFooter.merchantName)

        // 3. Contains all three ("領取", "推薦", "邀請") + a referral bonus amount that must NOT override actual paid amount
        val paymentWithAllThreeAndBonusAmount = NotificationPayload(
            sbnKey = "c3",
            packageName = "com.google.android.apps.walletnfcrel",
            postTime = 12_000L,
            title = "Google 錢包",
            text = "已於 麥當勞 刷卡 210 元（邀請好友使用推薦碼即可領取 NT$50 回饋）"
        )
        val parsedAllThree = PaymentNotificationAnalyzer.parseNotification(paymentWithAllThreeAndBonusAmount)
        assertNotNull(parsedAllThree)
        assertEquals(TransactionType.EXPENSE, parsedAllThree!!.transactionType)
        assertEquals(210.0, parsedAllThree.amount, 0.01)
        assertEquals("麥當勞", parsedAllThree.merchantName)

        // 4. Non-payment referral / claim marketing notifications MUST still be rejected
        val pureInviteAndClaimPromo = NotificationPayload(
            sbnKey = "c4",
            packageName = "jp.naver.line.android",
            postTime = 13_000L,
            title = "LINE 錢包",
            text = "邀請好友註冊 LINE Pay，推薦成功雙方皆可領取 NT$100 回饋金！"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(pureInviteAndClaimPromo))

        val conditionalPaymentClaimPromo = NotificationPayload(
            sbnKey = "c5",
            packageName = "jp.naver.line.android",
            postTime = 14_000L,
            title = "LINE 錢包",
            text = "活動期間於指定通路使用 LINE Pay 付款完成即可領取 NT$50 獎勵"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(conditionalPaymentClaimPromo))
    }
}
