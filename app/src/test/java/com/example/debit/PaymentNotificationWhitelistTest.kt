package com.example.debit

import android.app.Notification
import com.example.debit.data.TransactionType
import com.example.debit.service.NotificationPayload
import com.example.debit.service.PaymentNotificationAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentNotificationWhitelistTest {

    @Test
    fun nonWhitelistedPackages_areRejectedEvenWhenTextContainsLinePayOrGooglePay() {
        val nonWhitelistedPackages = listOf(
            "com.facebook.orca",                // Messenger
            "com.google.android.apps.messaging",// Google Messages (SMS)
            "com.Slack",                        // Slack
            "com.shopee.tw",                    // Shopee
            "com.google.android.gm",            // Gmail
            "com.crypto.mywallet",              // Unrelated app containing "wallet"
            "com.game.lineage.tw"               // Unrelated app containing "line"
        )

        for (pkg in nonWhitelistedPackages) {
            val fakeLinePay = NotificationPayload(
                sbnKey = "0|$pkg|1|null|10000",
                packageName = pkg,
                postTime = 1_735_300_000_000L,
                title = "LINE 錢包",
                text = "LINE Pay 付款完成：於 7-ELEVEN 消費 NT$150"
            )
            assertNull("Expected package $pkg to be rejected for LINE Pay text", PaymentNotificationAnalyzer.parseNotification(fakeLinePay))

            val fakeGooglePay = NotificationPayload(
                sbnKey = "0|$pkg|2|null|10000",
                packageName = pkg,
                postTime = 1_735_300_001_000L,
                title = "星巴克",
                text = "Google Pay 付款成功 NT$165"
            )
            assertNull("Expected package $pkg to be rejected for Google Pay text", PaymentNotificationAnalyzer.parseNotification(fakeGooglePay))
        }
    }

    @Test
    fun googlePlayServices_rejectsNonGooglePayNotifications_andAcceptsExplicitGooglePay() {
        val unrelatedGms = NotificationPayload(
            sbnKey = "0|com.google.android.gms|10|null|10010",
            packageName = "com.google.android.gms",
            postTime = 1_735_300_010_000L,
            title = "Google Play 服務",
            text = "雲端儲存空間扣款成功 NT$65"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(unrelatedGms))

        val crossBrandInGms = NotificationPayload(
            sbnKey = "0|com.google.android.gms|11|null|10010",
            packageName = "com.google.android.gms",
            postTime = 1_735_300_011_000L,
            title = "LINE 錢包",
            text = "LINE Pay 付款成功 NT$100"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(crossBrandInGms))

        val legitimateGmsGooglePay = NotificationPayload(
            sbnKey = "0|com.google.android.gms|12|null|10010",
            packageName = "com.google.android.gms",
            postTime = 1_735_300_012_000L,
            title = "Google 錢包",
            text = "已於 全家 付款 NT$75"
        )
        val parsed = PaymentNotificationAnalyzer.parseNotification(legitimateGmsGooglePay)
        assertNotNull(parsed)
        assertEquals("Google Pay", parsed!!.paymentSource)
        assertEquals(75.0, parsed.amount, 0.01)
    }

    @Test
    fun linePackage_excludesDirectFriendChats_andGroupChats() {
        // 1. 1-on-1 friend DM mentioning LINE Pay payment
        val friendDm = NotificationPayload(
            sbnKey = "0|jp.naver.line.android|100|chat1|10123",
            packageName = "jp.naver.line.android",
            postTime = 1_735_300_100_000L,
            notificationCategory = Notification.CATEGORY_MESSAGE,
            title = "王小明",
            messagingSenders = listOf("王小明"),
            text = "我剛剛在星巴克用 LINE Pay 付款成功 NT$320 了，等等轉給我"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(friendDm))

        // 2. Group chat with isGroupConversation = true (even if title/sender looks like LINE 錢包)
        val groupChatFlagged = NotificationPayload(
            sbnKey = "0|jp.naver.line.android|101|group1|10123",
            packageName = "jp.naver.line.android",
            postTime = 1_735_300_101_000L,
            isGroupConversation = true,
            conversationTitle = "部門聚餐 (8)",
            title = "LINE 錢包",
            text = "LINE Pay 付款完成 NT$2400"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(groupChatFlagged))

        // 3. Group chat identified via conversationTitle or member-count title without isGroupConversation flag
        val groupChatByConversationTitle = NotificationPayload(
            sbnKey = "0|jp.naver.line.android|102|group2|10123",
            packageName = "jp.naver.line.android",
            postTime = 1_735_300_102_000L,
            isGroupConversation = false,
            conversationTitle = "家庭群組",
            title = "LINE Pay",
            text = "LINE Pay 付款完成 NT$500"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(groupChatByConversationTitle))

        val groupNamedLikeWalletWithCount = NotificationPayload(
            sbnKey = "0|jp.naver.line.android|103|group3|10123",
            packageName = "jp.naver.line.android",
            postTime = 1_735_300_103_000L,
            title = "LINE 錢包 (3)",
            text = "LINE Pay 付款完成 NT$500"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(groupNamedLikeWalletWithCount))

        // 4. MessagingStyle where one of the senders is a friend
        val mixedMessagingSenders = NotificationPayload(
            sbnKey = "0|jp.naver.line.android|104|chat2|10123",
            packageName = "jp.naver.line.android",
            postTime = 1_735_300_104_000L,
            title = "LINE 錢包",
            messagingSenders = listOf("陳小華"),
            text = "LINE Pay 付款完成 NT$200"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(mixedMessagingSenders))

        // 5. LINE voice call notification
        val lineCall = NotificationPayload(
            sbnKey = "0|jp.naver.line.android|105|call|10123",
            packageName = "jp.naver.line.android",
            postTime = 1_735_300_105_000L,
            notificationCategory = Notification.CATEGORY_CALL,
            title = "LINE 錢包",
            text = "語音通話 LINE Pay NT$100"
        )
        assertNull(PaymentNotificationAnalyzer.parseNotification(lineCall))
    }

    @Test
    fun whitelistedOfficialNotifications_forLineWalletAndGoogleWallet_areAccepted() {
        val officialLineWallet = NotificationPayload(
            sbnKey = "0|jp.naver.line.android|201|official|10123",
            packageName = "jp.naver.line.android",
            postTime = 1_735_300_200_000L,
            notificationCategory = Notification.CATEGORY_MESSAGE,
            isGroupConversation = false,
            title = "LINE錢包",
            messagingSenders = listOf("LINE錢包"),
            text = "LINE Pay 付款完成",
            bigText = "LINE Pay 付款完成\n商店：麥當勞\n付款金額：NT$ 189"
        )
        val lineParsed = PaymentNotificationAnalyzer.parseNotification(officialLineWallet)
        assertNotNull(lineParsed)
        assertEquals("LINE Pay", lineParsed!!.paymentSource)
        assertEquals(TransactionType.EXPENSE, lineParsed.transactionType)
        assertEquals(189.0, lineParsed.amount, 0.01)
        assertEquals("麥當勞", lineParsed.merchantName)

        val officialGoogleWallet = NotificationPayload(
            sbnKey = "0|com.google.android.apps.walletnfcrel|202|tap|10200",
            packageName = "com.google.android.apps.walletnfcrel",
            postTime = 1_735_300_205_000L,
            title = "星巴克",
            text = "透過 Mastercard 支付 NT$155"
        )
        val gpayParsed = PaymentNotificationAnalyzer.parseNotification(officialGoogleWallet)
        assertNotNull(gpayParsed)
        assertEquals("Google Pay", gpayParsed!!.paymentSource)
        assertEquals(TransactionType.EXPENSE, gpayParsed.transactionType)
        assertEquals(155.0, gpayParsed.amount, 0.01)
        assertEquals("星巴克", gpayParsed.merchantName)
    }
}
