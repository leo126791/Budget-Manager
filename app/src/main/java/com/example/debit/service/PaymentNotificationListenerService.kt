package com.example.debit.service

import android.app.Notification
import android.app.Person
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import android.widget.Toast
import com.example.debit.data.AppDatabase
import com.example.debit.data.AppLanguage
import com.example.debit.data.SettingsPreferences
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import com.example.debit.widget.BudgetWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.regex.Pattern
import kotlin.math.abs

data class NotificationPayload(
    val sbnKey: String,
    val packageName: String,
    val postTime: Long,
    val notificationWhen: Long = 0L,
    val isGroupSummary: Boolean = false,
    val notificationCategory: String? = null,
    val channelId: String = "",
    val isGroupConversation: Boolean = false,
    val conversationTitle: String = "",
    val messagingSenders: List<String> = emptyList(),
    val title: String = "",
    val text: String = "",
    val bigText: String = "",
    val subText: String = "",
    val titleBig: String = "",
    val summaryText: String = ""
) {
    val combinedText: String
        get() = listOf(title, text, bigText, subText, titleBig, summaryText)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
}

data class ParsedPaymentCandidate(
    val paymentSource: String,
    val transactionType: TransactionType,
    val amount: Double,
    val merchantName: String,
    val category: String,
    val transactionRef: String?
)

class NotificationDedupTracker(
    private val inPlaceUpdateWindowMs: Long = 4_000L,
    private val retentionWindowMs: Long = 15 * 60_000L,
    private val maxEntries: Int = 50
) {
    data class DedupRecord(
        val sbnKey: String,
        val postTime: Long,
        val notificationWhen: Long,
        val recordedAtMs: Long,
        val paymentSource: String,
        val type: TransactionType,
        val amount: Double,
        var merchant: String,
        val transactionRef: String?,
        var normalizedContent: String,
        var isActiveInShade: Boolean
    ) {
        val eventTimestamp: Long
            get() = when {
                postTime > 0L -> postTime
                notificationWhen > 0L -> notificationWhen
                else -> recordedAtMs
            }
    }

    private val records = mutableListOf<DedupRecord>()

    @Synchronized
    fun clear() {
        records.clear()
    }

    @Synchronized
    fun onNotificationRemoved(sbnKey: String?) {
        if (sbnKey.isNullOrBlank()) return
        records.forEach { record ->
            if (record.sbnKey == sbnKey) {
                record.isActiveInShade = false
            }
        }
    }

    /**
     * Returns true if [payload] + [candidate] represents an update or re-delivery of an already-recorded
     * notification; returns false (and records the fingerprint) if it is a distinct transaction.
     */
    @Synchronized
    fun shouldSkipAsDuplicateAndRecord(
        payload: NotificationPayload,
        candidate: ParsedPaymentCandidate,
        nowMs: Long
    ): Boolean {
        if (payload.isGroupSummary) {
            return true
        }

        records.removeAll { nowMs - it.recordedAtMs > retentionWindowMs }

        val normalizedContent = payload.combinedText.replace(Regex("\\s+"), " ").trim()
        val incomingEventTime = when {
            payload.postTime > 0L -> payload.postTime
            payload.notificationWhen > 0L -> payload.notificationWhen
            else -> nowMs
        }

        // 1. If an explicit transaction/order reference exists, compare it directly
        val ref = candidate.transactionRef
        if (!ref.isNullOrBlank()) {
            val sameRefExists = records.any {
                it.transactionRef == ref &&
                    it.paymentSource == candidate.paymentSource &&
                    it.type == candidate.transactionType
            }
            if (sameRefExists) {
                return true
            }
        }

        // 2. Check existing records sharing the same StatusBarNotification key
        if (payload.sbnKey.isNotBlank()) {
            val sameKeyRecords = records.filter { it.sbnKey == payload.sbnKey }
            for (existing in sameKeyRecords) {
                val hasConflictingRef = !ref.isNullOrBlank() &&
                    !existing.transactionRef.isNullOrBlank() &&
                    ref != existing.transactionRef
                if (hasConflictingRef) continue

                val sameCoreTransaction = existing.paymentSource == candidate.paymentSource &&
                    existing.type == candidate.transactionType &&
                    abs(existing.amount - candidate.amount) < 0.01

                if (!sameCoreTransaction) continue

                // 2a. Exact same postTime or notification.when -> OS re-delivery, ranking/group update, or setWhen-preserved update
                val samePostTime = payload.postTime > 0L && existing.postTime == payload.postTime
                val sameWhen = payload.notificationWhen > 0L && existing.notificationWhen == payload.notificationWhen
                if (samePostTime || sameWhen) {
                    if (existing.merchant.isBlank() && candidate.merchantName.isNotBlank()) {
                        existing.merchant = candidate.merchantName
                    }
                    existing.normalizedContent = normalizedContent
                    return true
                }

                // 2b. Rapid in-place update on a still-active notification slot (e.g. initial stub -> enriched details)
                val compatibleMerchant = existing.merchant.isBlank() ||
                    candidate.merchantName.isBlank() ||
                    existing.merchant.equals(candidate.merchantName, ignoreCase = true)

                val eventDeltaMs = abs(incomingEventTime - existing.eventTimestamp)
                val wallDeltaMs = abs(nowMs - existing.recordedAtMs)
                if (
                    existing.isActiveInShade &&
                    compatibleMerchant &&
                    minOf(eventDeltaMs, wallDeltaMs) <= inPlaceUpdateWindowMs
                ) {
                    if (existing.merchant.isBlank() && candidate.merchantName.isNotBlank()) {
                        existing.merchant = candidate.merchantName
                    }
                    existing.normalizedContent = normalizedContent
                    return true
                }

                // 2c. Fallback when neither postTime nor notificationWhen was supplied
                if (
                    payload.postTime <= 0L &&
                    payload.notificationWhen <= 0L &&
                    existing.isActiveInShade &&
                    existing.normalizedContent == normalizedContent
                ) {
                    return true
                }
            }

            // A new distinct transaction is reusing this sbnKey; retire older active flags on the slot
            sameKeyRecords.forEach { it.isActiveInShade = false }
        }

        records.add(
            DedupRecord(
                sbnKey = payload.sbnKey,
                postTime = payload.postTime,
                notificationWhen = payload.notificationWhen,
                recordedAtMs = nowMs,
                paymentSource = candidate.paymentSource,
                type = candidate.transactionType,
                amount = candidate.amount,
                merchant = candidate.merchantName,
                transactionRef = ref,
                normalizedContent = normalizedContent,
                isActiveInShade = true
            )
        )
        while (records.size > maxEntries) {
            records.removeAt(0)
        }
        return false
    }

    @Synchronized
    fun exportToJson(): String {
        val arr = JSONArray()
        records.forEach { r ->
            val obj = JSONObject()
            obj.put("sbnKey", r.sbnKey)
            obj.put("postTime", r.postTime)
            obj.put("notificationWhen", r.notificationWhen)
            obj.put("recordedAtMs", r.recordedAtMs)
            obj.put("paymentSource", r.paymentSource)
            obj.put("type", r.type.name)
            obj.put("amount", r.amount)
            obj.put("merchant", r.merchant)
            if (r.transactionRef != null) obj.put("transactionRef", r.transactionRef)
            obj.put("isActiveInShade", r.isActiveInShade)
            arr.put(obj)
        }
        return arr.toString()
    }

    @Synchronized
    fun importFromJson(json: String, nowMs: Long) {
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val recordedAtMs = obj.optLong("recordedAtMs", 0L)
                if (nowMs - recordedAtMs > retentionWindowMs) continue
                val typeStr = obj.optString("type", TransactionType.EXPENSE.name)
                val type = try { TransactionType.valueOf(typeStr) } catch (_: Exception) { TransactionType.EXPENSE }
                records.add(
                    DedupRecord(
                        sbnKey = obj.optString("sbnKey", ""),
                        postTime = obj.optLong("postTime", 0L),
                        notificationWhen = obj.optLong("notificationWhen", 0L),
                        recordedAtMs = recordedAtMs,
                        paymentSource = obj.optString("paymentSource", ""),
                        type = type,
                        amount = obj.optDouble("amount", 0.0),
                        merchant = obj.optString("merchant", ""),
                        transactionRef = if (obj.has("transactionRef") && !obj.isNull("transactionRef")) obj.optString("transactionRef") else null,
                        normalizedContent = "",
                        isActiveInShade = obj.optBoolean("isActiveInShade", true)
                    )
                )
            }
        } catch (_: Exception) {
            // Ignore malformed cache file
        }
    }
}

object PaymentNotificationAnalyzer {

    const val PACKAGE_GOOGLE_WALLET = "com.google.android.apps.walletnfcrel"
    const val PACKAGE_GOOGLE_PLAY_SERVICES = "com.google.android.gms"
    const val PACKAGE_LINE = "jp.naver.line.android"

    val WHITELISTED_GOOGLE_PAY_PACKAGES: Set<String> = setOf(
        PACKAGE_GOOGLE_WALLET,
        PACKAGE_GOOGLE_PLAY_SERVICES
    )

    val WHITELISTED_LINE_PACKAGES: Set<String> = setOf(
        PACKAGE_LINE
    )

    private val officialLinePaySendersNormalized: Set<String> = setOf(
        "line錢包",
        "linepay"
    )

    private val lineChatNonPaymentMarkers = listOf(
        "傳送了貼圖", "傳送了照片", "傳送了影片", "傳送了語音訊息", "傳送了檔案",
        "傳送了位置資訊", "傳送了聯絡資訊", "未接來電", "語音通話", "視訊通話",
        "收回訊息", "邀請您加入群組", "已加入群組"
    )

    private val hardMarketingKeywords = listOf(
        "抽獎", "優惠券", "領取", "廣告", "促銷", "邀請", "推薦", "特價",
        "禮券", "好康", "問券", "問卷", "點此查看", "立即參加", "活動辦法", "活動詳情"
    )

    private val softPromoOrRewardKeywords = listOf(
        "優惠", "折扣", "點數", "回饋", "現折", "限時", "訂閱", "紅利", "序號", "活動"
    )

    private val conditionalOfferPatterns = listOf(
        Pattern.compile("""(?:消費|付款|支付|刷卡|單筆|滿額)[^。\n]{0,15}滿\s*(?:NT\$|TWD|\$|新臺幣|新台幣)?\s*[0-9,]+"""),
        Pattern.compile("""(?:付款|支付|消費|刷卡)\s*(?:即享|可享|立享|享|最高享|送|贈)""")
    )

    private val explicitPaymentSuccessPatterns = listOf(
        Pattern.compile("""(?:付款|支付|消費|刷卡|扣款|交易)\s*(?:成功|完成)"""),
        Pattern.compile("""已完成\s*(?:付款|支付|扣款|交易)"""),
        Pattern.compile("""(?:您)?已\s*(?:付款|支付|扣款)"""),
        Pattern.compile("""(?:您)?已(?:於|在)\s*\S+.*?(?:付款|支付|消費|刷卡|扣款)"""),
        Pattern.compile("""透過\s*.+?(?:支付|付款|消費)\s*(?:NT\$|TWD|\$|新臺幣|新台幣|[0-9])"""),
        Pattern.compile("""(?:實際|實付)?(?:付款|支付|消費|刷卡|扣款)金額\s*[:：]?\s*(?:NT\$|TWD|\$|新臺幣|新台幣)?\s*[0-9]"""),
        Pattern.compile("""(?i)\b(?:payment\s+(?:successful|completed?|approved)|you\s+paid|paid\s+(?:NT\$|TWD|\$|[0-9])|tap\s+to\s+pay\s+succeeded)""")
    )

    private val refundKeywords = listOf("退款", "退回", "退刷", "取消交易", "Refund", "refunded")

    private val incomeKeywords = listOf(
        "入帳", "轉入", "存款", "存入", "退款", "退回", "撥款", "利息", "薪水", "收入",
        "Refund", "Deposit", "Received"
    )

    private val expenseKeywords = listOf(
        "付款", "支付", "消費", "刷卡", "扣款", "轉出", "提款", "支出", "Tap to pay", "Paid", "Spent"
    )

    private val rewardAndDiscountClauseRegex = Regex(
        """(?:LINE\s*POINTS?\s*)?(?:點數|紅利|活動)?\s*(?:折抵|折扣|現折|回饋)\s*[:：]?\s*(?:NT\$|TWD|\$|新臺幣|新台幣)?\s*[0-9,]+(?:\.[0-9]+)?\s*(?:元|點|%|％)?""",
        RegexOption.IGNORE_CASE
    )

    private val transactionRefPattern = Pattern.compile(
        """(?:交易(?:號碼|序號|編號)|訂單編號|授權碼|Transaction\s*ID)\s*[:：#]?\s*([A-Za-z0-9_-]{4,})""",
        Pattern.CASE_INSENSITIVE
    )

    fun isWhitelistedPackage(packageName: String): Boolean {
        return packageName in WHITELISTED_GOOGLE_PAY_PACKAGES ||
            packageName in WHITELISTED_LINE_PACKAGES
    }

    fun isOfficialLinePaySender(rawSenderOrTitle: String): Boolean {
        val normalized = rawSenderOrTitle.trim().replace(Regex("\\s+"), "").lowercase()
        return normalized in officialLinePaySendersNormalized
    }

    fun isLineFriendOrGroupChat(payload: NotificationPayload): Boolean {
        if (payload.notificationCategory == Notification.CATEGORY_CALL) {
            return true
        }
        if (payload.isGroupConversation) {
            return true
        }
        if (payload.conversationTitle.isNotBlank() && !isOfficialLinePaySender(payload.conversationTitle)) {
            return true
        }
        if (!isOfficialLinePaySender(payload.title)) {
            return true
        }
        if (payload.titleBig.isNotBlank() && !isOfficialLinePaySender(payload.titleBig)) {
            return true
        }
        if (payload.messagingSenders.isNotEmpty() && payload.messagingSenders.any { !isOfficialLinePaySender(it) }) {
            return true
        }
        val combined = payload.combinedText
        if (lineChatNonPaymentMarkers.any { combined.contains(it) }) {
            return true
        }
        return false
    }

    fun parseNotification(payload: NotificationPayload): ParsedPaymentCandidate? {
        val packageName = payload.packageName
        if (!isWhitelistedPackage(packageName)) {
            return null
        }

        val combined = payload.combinedText
        if (combined.isBlank()) return null

        val hasEmailKeywords = combined.contains("Gmail") ||
            combined.contains("收件匣") ||
            combined.contains("電子郵件") ||
            combined.contains("寄件者") ||
            combined.contains("@gmail.com")
        if (hasEmailKeywords) {
            return null
        }

        // 1. Source recognition strictly scoped to whitelisted packages
        val isGooglePay = when (packageName) {
            PACKAGE_GOOGLE_WALLET -> true
            PACKAGE_GOOGLE_PLAY_SERVICES -> {
                combined.contains("Google Pay", ignoreCase = true) ||
                    combined.contains("Google 錢包") ||
                    combined.contains("Google Wallet", ignoreCase = true)
            }
            else -> false
        }

        val isLinePay = when (packageName) {
            PACKAGE_LINE -> {
                if (isLineFriendOrGroupChat(payload)) {
                    return null
                }
                combined.contains("LINE Pay", ignoreCase = true) ||
                    combined.contains("LINE 錢包") ||
                    combined.contains("LINE錢包") ||
                    combined.contains("LINEPay", ignoreCase = true)
            }
            else -> false
        }

        if (!isGooglePay && !isLinePay) {
            return null
        }

        // 2. Promotional / Marketing Exclusions with Explicit Payment-Success Preservation
        if (isMarketingOrCampaignOffer(combined)) {
            return null
        }

        val explicitPaymentSuccess = isExplicitPaymentSuccess(combined)
        if (!explicitPaymentSuccess && softPromoOrRewardKeywords.any { combined.contains(it) }) {
            return null
        }

        // 3. Action & Currency Verification (Income vs Expense)
        val isRefund = refundKeywords.any { combined.contains(it, ignoreCase = true) }
        val isIncomeNotif = if (explicitPaymentSuccess && !isRefund) {
            false
        } else {
            incomeKeywords.any { combined.contains(it, ignoreCase = true) }
        }
        val isExpenseNotif = explicitPaymentSuccess ||
            expenseKeywords.any { combined.contains(it, ignoreCase = true) } ||
            combined.contains("交易")

        val hasCurrencySymbol = combined.contains("$") ||
            combined.contains("NT$") ||
            combined.contains("TWD", ignoreCase = true) ||
            combined.contains("新臺幣") ||
            combined.contains("新台幣") ||
            combined.contains("元")

        if ((!isIncomeNotif && !isExpenseNotif) || !hasCurrencySymbol) {
            return null
        }

        val transactionType = if (isIncomeNotif) TransactionType.INCOME else TransactionType.EXPENSE

        // 4. Extract actual transaction amount (ignoring points/discount amounts)
        val amount = extractAmount(combined) ?: return null
        if (amount <= 0.0) return null

        val bodyText = listOf(payload.text, payload.bigText).filter { it.isNotBlank() }.joinToString(" ")
        val merchantName = extractMerchant(payload.title, bodyText)
        val category = if (transactionType == TransactionType.INCOME) "薪水" else inferCategory(combined)
        val paymentSource = if (isLinePay) "LINE Pay" else "Google Pay"
        val txRef = extractTransactionRef(combined)

        return ParsedPaymentCandidate(
            paymentSource = paymentSource,
            transactionType = transactionType,
            amount = amount,
            merchantName = merchantName,
            category = category,
            transactionRef = txRef
        )
    }

    fun isMarketingOrCampaignOffer(text: String): Boolean {
        if (hardMarketingKeywords.any { text.contains(it) }) return true
        return conditionalOfferPatterns.any { it.matcher(text).find() }
    }

    fun isExplicitPaymentSuccess(text: String): Boolean {
        return explicitPaymentSuccessPatterns.any { it.matcher(text).find() }
    }

    fun extractTransactionRef(text: String): String? {
        val matcher = transactionRefPattern.matcher(text)
        return if (matcher.find()) matcher.group(1)?.trim()?.takeIf { it.isNotEmpty() } else null
    }

    fun extractAmount(text: String): Double? {
        // Priority 1: Explicitly labeled payment / transaction amount fields
        val primaryLabeledPatterns = listOf(
            Pattern.compile("""(?:實際|實付)?(?:付款|支付|消費|刷卡|扣款|交易|退款|入帳|存入)金額\s*[:：]?\s*(?:NT\$|TWD|\$|新臺幣|新台幣)?\s*([0-9,]+(?:\.[0-9]+)?)""", Pattern.CASE_INSENSITIVE),
            Pattern.compile("""(?:付款|支付|消費|刷卡|扣款|存入|入帳|轉入|退款)(?:成功|完成)?\s*[:：]?\s*(?:NT\$|TWD|\$|新臺幣|新台幣)\s*([0-9,]+(?:\.[0-9]+)?)""", Pattern.CASE_INSENSITIVE),
            Pattern.compile("""(?i)\bpaid\s+(?:NT\$|TWD|\$)\s*([0-9,]+(?:\.[0-9]+)?)""")
        )

        for (pattern in primaryLabeledPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val parsed = matcher.group(1)?.replace(",", "")?.toDoubleOrNull()
                if (parsed != null && parsed > 0.0) {
                    return parsed
                }
            }
        }

        // Priority 2: Strip points/discount/cashback clauses before running general currency patterns
        val sanitized = rewardAndDiscountClauseRegex.replace(text, " ")
        val fallbackPatterns = listOf(
            Pattern.compile("""(?:NT\$|TWD|\$|新臺幣|新台幣)\s*([0-9,]+(?:\.[0-9]+)?)""", Pattern.CASE_INSENSITIVE),
            Pattern.compile("""(?:消費|付款|金額|支出|支付|存入|入帳|轉入|退款)\s*[:：]?\s*\$?\s*([0-9,]+(?:\.[0-9]+)?)"""),
            Pattern.compile("""([0-9,]+(?:\.[0-9]+)?)\s*(?:元|TWD|\$)""", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in fallbackPatterns) {
            val matcher = pattern.matcher(sanitized)
            if (matcher.find()) {
                val parsed = matcher.group(1)?.replace(",", "")?.toDoubleOrNull()
                if (parsed != null && parsed > 0.0) {
                    return parsed
                }
            }
        }
        return null
    }

    fun extractMerchant(title: String, text: String): String {
        val combined = "$title $text"
        val knownMerchants = listOf(
            "7-ELEVEN", "7-11", "全家", "萊爾富", "OK超商", "全聯", "麥當勞", "摩斯漢堡",
            "肯德基", "星巴克", "家樂福", "寶雅", "大潤發", "中油", "台亞", "捷運", "公車",
            "Uber", "Foodpanda", "55688", "蝦皮", "PChome", "momo", "統一超商", "LINE 錢包", "LINE Pay"
        )
        for (merchant in knownMerchants) {
            if (combined.contains(merchant, ignoreCase = true)) {
                return when (merchant) {
                    "統一超商" -> "7-11"
                    "LINE 錢包" -> "LINE Pay"
                    else -> merchant
                }
            }
        }
        if (
            title.isNotBlank() &&
            !title.contains("Google") &&
            !title.contains("付款") &&
            !title.contains("消費") &&
            !title.contains("刷卡") &&
            !title.contains("LINE")
        ) {
            return title.trim()
        }
        return ""
    }

    fun inferCategory(combined: String): String {
        return when {
            combined.contains("餐") || combined.contains("飯") || combined.contains("麵") ||
                combined.contains("麥當勞") || combined.contains("肯德基") || combined.contains("星巴克") ||
                combined.contains("7-11") || combined.contains("7-ELEVEN") || combined.contains("全家") ||
                combined.contains("統一超商") -> "餐飲"

            combined.contains("中油") || combined.contains("加油") || combined.contains("捷運") ||
                combined.contains("公車") || combined.contains("Uber") || combined.contains("高鐵") || combined.contains("台鐵") -> "交通"

            combined.contains("家樂福") || combined.contains("全聯") || combined.contains("寶雅") || combined.contains("大潤發") -> "日常"

            combined.contains("電影") || combined.contains("遊戲") || combined.contains("KTV") -> "娛樂"

            combined.contains("診所") || combined.contains("醫院") || combined.contains("藥局") -> "醫療"

            else -> "日常"
        }
    }
}

class PaymentNotificationListenerService : NotificationListenerService() {

    companion object {
        private val dedupTracker = NotificationDedupTracker()
        private var cacheInitialized = false
        private const val DEDUP_CACHE_FILE = "payment_notif_dedup_cache.json"

        fun isPermissionGranted(context: Context): Boolean {
            val packageName = context.packageName
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            return flat != null && flat.contains(packageName)
        }

        private fun ensureDedupCacheLoaded(context: Context, nowMs: Long) {
            synchronized(dedupTracker) {
                if (cacheInitialized) return
                cacheInitialized = true
                val file = File(context.noBackupFilesDir, DEDUP_CACHE_FILE)
                if (file.exists()) {
                    runCatching { file.readText(Charsets.UTF_8) }.getOrNull()?.let {
                        dedupTracker.importFromJson(it, nowMs)
                    }
                }
            }
        }

        private fun persistDedupCache(context: Context) {
            runCatching {
                val json = dedupTracker.exportToJson()
                val file = File(context.noBackupFilesDir, DEDUP_CACHE_FILE)
                file.writeText(json, Charsets.UTF_8)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        dedupTracker.onNotificationRemoved(sbn?.key)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val context = applicationContext
        val settingsPrefs = SettingsPreferences(context)
        if (!settingsPrefs.isGooglePayListenerEnabled()) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        fun getStr(key: String): String {
            return try {
                extras.getCharSequence(key)?.toString() ?: ""
            } catch (_: Exception) {
                ""
            }
        }

        fun extractMessagingSenders(bundle: Bundle): List<String> {
            val senders = mutableListOf<String>()
            fun collectFromKey(key: String) {
                try {
                    @Suppress("DEPRECATION")
                    val rawArray = bundle.getParcelableArray(key) ?: return
                    for (item in rawArray) {
                        val msgBundle = item as? Bundle ?: continue
                        val senderText = msgBundle.getCharSequence("sender")?.toString()?.trim()
                        if (!senderText.isNullOrEmpty()) {
                            senders.add(senderText)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            @Suppress("DEPRECATION")
                            val person = msgBundle.getParcelable("sender_person") as? Person
                            val personName = person?.name?.toString()?.trim()
                            if (!personName.isNullOrEmpty()) {
                                senders.add(personName)
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Ignore malformed extras
                }
            }
            collectFromKey(Notification.EXTRA_MESSAGES)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                collectFromKey(Notification.EXTRA_HISTORIC_MESSAGES)
            }
            return senders.distinct()
        }

        val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notification.channelId ?: ""
        } else {
            ""
        }

        val payload = NotificationPayload(
            sbnKey = sbn.key ?: "${sbn.packageName}|${sbn.id}|${sbn.tag}",
            packageName = sbn.packageName ?: "",
            postTime = sbn.postTime,
            notificationWhen = notification.`when`,
            isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0,
            notificationCategory = notification.category,
            channelId = channelId,
            isGroupConversation = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false),
            conversationTitle = getStr(Notification.EXTRA_CONVERSATION_TITLE),
            messagingSenders = extractMessagingSenders(extras),
            title = getStr("android.title"),
            text = getStr("android.text"),
            bigText = getStr("android.bigText"),
            subText = getStr("android.subText"),
            titleBig = getStr("android.title.big"),
            summaryText = getStr("android.summaryText")
        )

        val candidate = PaymentNotificationAnalyzer.parseNotification(payload) ?: return
        val currentTime = System.currentTimeMillis()
        ensureDedupCacheLoaded(context, currentTime)

        val isDuplicateUpdate = dedupTracker.shouldSkipAsDuplicateAndRecord(
            payload = payload,
            candidate = candidate,
            nowMs = currentTime
        )
        if (isDuplicateUpdate) {
            Log.d("PaymentService", "Duplicate notification update skipped (${payload.packageName}).")
            return
        }

        val isZh = settingsPrefs.getLanguage() == AppLanguage.ZH
        val paymentSource = candidate.paymentSource
        val merchantName = candidate.merchantName
        val transactionType = candidate.transactionType
        val amount = candidate.amount
        val category = candidate.category

        CoroutineScope(Dispatchers.IO).launch {
            persistDedupCache(context)
            val db = AppDatabase.getDatabase(context)

            val transactionNote = if (merchantName.isNotBlank() && merchantName != paymentSource) {
                "$paymentSource • $merchantName"
            } else {
                if (transactionType == TransactionType.INCOME) {
                    if (isZh) "$paymentSource • 入帳" else "$paymentSource • Deposit"
                } else {
                    if (isZh) "$paymentSource 自動捕捉" else "$paymentSource Auto-Captured"
                }
            }

            val newTx = Transaction(
                amount = amount,
                category = category,
                type = transactionType,
                date = currentTime,
                note = transactionNote,
                locationName = merchantName,
                accountName = paymentSource
            )

            db.transactionDao().insertTransaction(newTx)
            BudgetWidgetProvider.updateAllWidgets(context)

            Handler(Looper.getMainLooper()).post {
                val displayMsg = if (transactionType == TransactionType.INCOME) {
                    if (isZh) "🎉 自動記錄 $paymentSource 收入 $${amount.toInt()}" else "🎉 Auto-recorded $paymentSource Income: $${amount.toInt()}"
                } else {
                    if (isZh) "🎉 自動記錄 $paymentSource 消費 $${amount.toInt()} ($category)" else "🎉 Auto-recorded $paymentSource Expense: $${amount.toInt()} ($category)"
                }
                Toast.makeText(context, displayMsg, Toast.LENGTH_LONG).show()
            }
        }
    }
}
