package com.example.debit.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.debit.data.AccountCalculator
import com.example.debit.data.AccountConfig
import com.example.debit.data.AccountKind
import com.example.debit.data.AppLanguage
import com.example.debit.data.AppThemeColor
import com.example.debit.data.Budget
import com.example.debit.data.DebitRepository
import com.example.debit.data.NetWorthSummary
import com.example.debit.data.ReminderTime
import com.example.debit.data.SavingsGoal
import com.example.debit.data.SettingsPreferences
import com.example.debit.data.Subscription
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import com.example.debit.ui.dialogs.defaultAccounts
import com.example.debit.ui.utils.BackupUtils
import com.example.debit.ui.utils.DateFormatUtils
import com.example.debit.ui.utils.ReminderUtils
import com.example.debit.widget.BudgetWidgetProvider
import com.example.debit.widget.QuickAddWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class DataTuple(
    val transactions: List<Transaction>,
    val globalBudget: Budget?,
    val subscriptions: List<Subscription>,
    val savingsGoals: List<SavingsGoal>,
    val allBudgets: List<Budget> = emptyList()
)

private data class Tuple1(
    val ym: String,
    val theme: AppThemeColor,
    val lang: AppLanguage,
    val query: String,
    val beta: Boolean
)

private data class Tuple2(
    val gPay: Boolean,
    val dailyReminder: Boolean,
    val reminders: List<ReminderTime>,
    val income: Boolean,
    val search: Boolean
)

private data class Tuple3(
    val sub: Boolean,
    val multi: Boolean,
    val m3d: Boolean,
    val dragDate: Boolean,
    val autoBackup: Boolean
)

private data class Tuple4(
    val lastBackup: Long,
    val init: Boolean,
    val confirmDelete: Boolean,
    val isDark: Boolean,
    val themePalette: Boolean,
    val customHex: String?,
    val accountConfigs: List<AccountConfig>
)

private data class PrefsTuple(
    val selectedYM: String,
    val themeColor: AppThemeColor,
    val language: AppLanguage,
    val searchQuery: String,
    val betaEnabled: Boolean,
    val googlePayEnabled: Boolean,
    val dailyReminderEnabled: Boolean,
    val reminderTimesList: List<ReminderTime>,
    val incomeEnabled: Boolean,
    val searchEnabled: Boolean,
    val subscriptionEnabled: Boolean,
    val multiAccountEnabled: Boolean,
    val modern3DUiEnabled: Boolean,
    val dragDateReorderEnabled: Boolean,
    val autoBackupOn: Boolean,
    val lastBackupTime: Long,
    val initialized: Boolean,
    val confirmDeleteOn: Boolean,
    val isDarkMode: Boolean,
    val themePaletteEnabled: Boolean,
    val customColorHex: String?,
    val accountConfigs: List<AccountConfig>
)

data class DebitUiState(
    val currentYearMonth: String = "",
    val availableMonths: List<String> = emptyList(),
    val isCurrentMonth: Boolean = true,
    val transactions: List<Transaction> = emptyList(),
    val allTransactions: List<Transaction> = emptyList(),
    val filteredTransactions: List<Transaction> = emptyList(),
    val totalExpense: Double = 0.0,
    val totalIncome: Double = 0.0,
    val netSavings: Double = 0.0,
    val todayExpense: Double = 0.0,
    val totalBudgetLimit: Double = 0.0,
    val categoryExpenses: Map<String, Double> = emptyMap(),
    val themeColor: AppThemeColor = AppThemeColor.INDIGO,
    val isDarkMode: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.ZH,
    val searchQuery: String = "",
    val subscriptions: List<Subscription> = emptyList(),
    val totalSubscriptionsMonthly: Double = 0.0,
    val totalFixedIncomeMonthly: Double = 0.0,
    val totalFixedExpenseMonthly: Double = 0.0,
    val isBetaTestingEnabled: Boolean = false,
    val isThemePaletteEnabled: Boolean = false,
    val customColorHex: String? = null,
    val isGooglePayListenerEnabled: Boolean = false,
    val isDailyReminderEnabled: Boolean = false,
    val reminderTimes: List<ReminderTime> = emptyList(),
    val isIncomeTrackingEnabled: Boolean = true,
    val isSearchEnabled: Boolean = true,
    val isSubscriptionEnabled: Boolean = true,
    val isMultiAccountEnabled: Boolean = true,
    val isModern3DUiEnabled: Boolean = true,
    val isDragDateReorderEnabled: Boolean = true,
    val autoBackupEnabled: Boolean = true,
    val lastAutoBackupTime: Long = 0L,
    val isInitialized: Boolean = true,
    val isConfirmDeleteEnabled: Boolean = true,
    val savingsGoals: List<SavingsGoal> = emptyList(),
    val categoryBudgets: Map<String, Double> = emptyMap(),
    val netWorthSummary: NetWorthSummary = NetWorthSummary(),
    val availableAccountNames: List<String> = defaultAccounts,
    val pendingReceivableItems: List<Transaction> = emptyList(),
    val settledReceivableItems: List<Transaction> = emptyList(),
    val pendingReceivablesTotal: Double = 0.0,
    val recentSplitCounterparties: List<String> = emptyList()
) {
    val remainingBudget: Double
        get() = totalBudgetLimit - totalExpense

    val totalBudgetProgress: Float
        get() = if (totalBudgetLimit > 0) (totalExpense / totalBudgetLimit).toFloat().coerceIn(0f, 1f) else 0f

    val isOverBudget: Boolean
        get() = totalBudgetLimit > 0 && totalExpense > totalBudgetLimit

    val isNearBudgetLimit: Boolean
        get() = totalBudgetLimit > 0 && totalBudgetProgress >= 0.8f && !isOverBudget
}

class DebitViewModel(
    application: Application,
    private val repository: DebitRepository
) : AndroidViewModel(application) {

    private val settingsPrefs = SettingsPreferences(application)

    val systemYearMonthStr: String
        get() = DateFormatUtils.formatYM(Date())

    private val _selectedYearMonth = MutableStateFlow(systemYearMonthStr)
    val selectedYearMonth: StateFlow<String> = _selectedYearMonth

    private val _themeColor = MutableStateFlow(settingsPrefs.getThemeColor())
    val themeColor: StateFlow<AppThemeColor> = _themeColor

    private val _appLanguage = MutableStateFlow(settingsPrefs.getLanguage())
    val appLanguage: StateFlow<AppLanguage> = _appLanguage

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _betaTestingEnabled = MutableStateFlow(settingsPrefs.isBetaTestingEnabled())
    val betaTestingEnabled: StateFlow<Boolean> = _betaTestingEnabled

    private val _googlePayListenerEnabled = MutableStateFlow(settingsPrefs.isGooglePayListenerEnabled())
    val googlePayListenerEnabled: StateFlow<Boolean> = _googlePayListenerEnabled

    private val _dailyReminderEnabled = MutableStateFlow(settingsPrefs.isDailyReminderEnabled())
    val dailyReminderEnabled: StateFlow<Boolean> = _dailyReminderEnabled

    private val _reminderTimes = MutableStateFlow(settingsPrefs.getReminderTimes())
    val reminderTimes: StateFlow<List<ReminderTime>> = _reminderTimes

    private val _incomeTrackingEnabled = MutableStateFlow(settingsPrefs.isIncomeTrackingEnabled())
    private val _searchEnabled = MutableStateFlow(settingsPrefs.isSearchEnabled())
    private val _subscriptionEnabled = MutableStateFlow(settingsPrefs.isSubscriptionEnabled())
    private val _multiAccountEnabled = MutableStateFlow(settingsPrefs.isMultiAccountEnabled())
    private val _modern3DUiEnabled = MutableStateFlow(settingsPrefs.isModern3DUiEnabled())
    private val _dragDateReorderEnabled = MutableStateFlow(settingsPrefs.isDragDateReorderEnabled())

    private val _autoBackupEnabled = MutableStateFlow(settingsPrefs.isAutoBackupEnabled())
    val autoBackupEnabled: StateFlow<Boolean> = _autoBackupEnabled

    private val _lastAutoBackupTime = MutableStateFlow(settingsPrefs.getLastAutoBackupTime())
    val lastAutoBackupTime: StateFlow<Long> = _lastAutoBackupTime

    private val _isInitialized = MutableStateFlow(settingsPrefs.isInitialized())
    val isInitialized: StateFlow<Boolean> = _isInitialized

    private val _confirmDeleteEnabled = MutableStateFlow(settingsPrefs.isConfirmDeleteEnabled())
    val confirmDeleteEnabled: StateFlow<Boolean> = _confirmDeleteEnabled

    private val _isDarkMode = MutableStateFlow(settingsPrefs.isDarkMode())
    val isDarkMode: StateFlow<Boolean> = _isDarkMode

    private val _themePaletteEnabled = MutableStateFlow(settingsPrefs.isThemePaletteEnabled())
    val themePaletteEnabled: StateFlow<Boolean> = _themePaletteEnabled

    private val _customColorHex = MutableStateFlow(settingsPrefs.getCustomColorHex())
    val customColorHex: StateFlow<String?> = _customColorHex

    private val _accountConfigs = MutableStateFlow(settingsPrefs.getAccountConfigs())

    init {
        viewModelScope.launch {
            combine(repository.allSubscriptions, repository.allTransactions) { subs, txs ->
                subs to txs
            }.collect { (subs, txs) ->
                checkAndApplyDueSubscriptions(subs, txs)
            }
        }
    }

    private fun checkAndApplyDueSubscriptions(subscriptions: List<Subscription>, transactions: List<Transaction>) {
        if (subscriptions.isEmpty()) return
        val calNow = Calendar.getInstance()
        val currentYear = calNow.get(Calendar.YEAR)
        val currentMonth = calNow.get(Calendar.MONTH) + 1
        val currentDay = calNow.get(Calendar.DAY_OF_MONTH)
        val currentHour = calNow.get(Calendar.HOUR_OF_DAY)
        val nowMs = System.currentTimeMillis()

        viewModelScope.launch {
            subscriptions.forEach { sub ->
                val isTimeDue = currentHour >= sub.billingHour

                val isDueToday = if (sub.isCustomInterval) {
                    val intervalMs = sub.intervalDays.coerceAtLeast(1) * 86_400_000L
                    (sub.lastProcessedDate == 0L || (nowMs - sub.lastProcessedDate >= intervalMs)) && isTimeDue
                } else if (sub.isAnnual) {
                    sub.billingMonth == currentMonth && sub.billingDay == currentDay && isTimeDue
                } else {
                    sub.billingDay == currentDay && isTimeDue
                }

                if (isDueToday) {
                    val alreadyBilled = if (sub.isCustomInterval) {
                        sub.lastProcessedDate > 0L && (nowMs - sub.lastProcessedDate < 86_400_000L)
                    } else {
                        transactions.any { tx ->
                            val calTx = Calendar.getInstance().apply { timeInMillis = tx.date }
                            val isSameDay = calTx.get(Calendar.YEAR) == currentYear &&
                                    calTx.get(Calendar.MONTH) + 1 == currentMonth &&
                                    calTx.get(Calendar.DAY_OF_MONTH) == currentDay
                            isSameDay && (tx.note.contains(sub.name) || tx.note.contains("固定扣款") || tx.note.contains("固定收入"))
                        }
                    }

                    if (!alreadyBilled) {
                        val isIncome = sub.type == TransactionType.INCOME
                        val noteText = if (isIncome) "固定收入: ${sub.name}" else "固定扣款: ${sub.name}"
                        val categoryText = if (isIncome) sub.category.ifBlank { "薪水" } else sub.category.ifBlank { "日常" }

                        repository.addTransaction(
                            Transaction(
                                amount = sub.amount,
                                category = categoryText,
                                note = noteText,
                                date = nowMs,
                                type = sub.type
                            )
                        )
                        if (sub.isCustomInterval) {
                            repository.addSubscription(sub.copy(lastProcessedDate = nowMs))
                        }
                        BudgetWidgetProvider.updateAllWidgets(getApplication())
                        triggerAutoBackup()

                        ReminderUtils.showRecurringItemNotification(
                            getApplication(),
                            sub.name,
                            sub.amount,
                            isIncome,
                            settingsPrefs.getLanguage()
                        )
                    }
                }
            }
        }
    }

    private val flow1 = combine(_selectedYearMonth, _themeColor, _appLanguage, _searchQuery, _betaTestingEnabled) { ym, theme, lang, query, beta ->
        Tuple1(ym, theme, lang, query, beta)
    }

    private val flow2 = combine(_googlePayListenerEnabled, _dailyReminderEnabled, _reminderTimes, _incomeTrackingEnabled, _searchEnabled) { gPay, dailyReminder, reminders, income, search ->
        Tuple2(gPay, dailyReminder, reminders, income, search)
    }

    private val flow3 = combine(_subscriptionEnabled, _multiAccountEnabled, _modern3DUiEnabled, _dragDateReorderEnabled, _autoBackupEnabled) { sub, multi, m3d, dragDate, autoBackup ->
        Tuple3(sub, multi, m3d, dragDate, autoBackup)
    }

    private val flowPalette = combine(_themePaletteEnabled, _customColorHex, _accountConfigs) { p, c, accs ->
        Triple(p, c, accs)
    }

    private val flow4 = combine(_lastAutoBackupTime, _isInitialized, _confirmDeleteEnabled, _isDarkMode, flowPalette) { lastBackup, init, confirmDelete, isDark, paletteInfo ->
        Tuple4(lastBackup, init, confirmDelete, isDark, paletteInfo.first, paletteInfo.second, paletteInfo.third)
    }

    private val settingsTupleFlow = combine(flow1, flow2, flow3, flow4) { t1, t2, t3, t4 ->
        PrefsTuple(
            selectedYM = t1.ym,
            themeColor = t1.theme,
            language = t1.lang,
            searchQuery = t1.query,
            betaEnabled = t1.beta,
            googlePayEnabled = t2.gPay,
            dailyReminderEnabled = t2.dailyReminder,
            reminderTimesList = t2.reminders,
            incomeEnabled = t2.income,
            searchEnabled = t2.search,
            subscriptionEnabled = t3.sub,
            multiAccountEnabled = t3.multi,
            modern3DUiEnabled = t3.m3d,
            dragDateReorderEnabled = t3.dragDate,
            autoBackupOn = t3.autoBackup,
            lastBackupTime = t4.lastBackup,
            initialized = t4.init,
            confirmDeleteOn = t4.confirmDelete,
            isDarkMode = t4.isDark,
            themePaletteEnabled = t4.themePalette,
            customColorHex = t4.customHex,
            accountConfigs = t4.accountConfigs
        )
    }

    val uiState: StateFlow<DebitUiState> = combine(
        combine(
            repository.allTransactions,
            repository.globalBudget,
            repository.allSubscriptions,
            repository.allSavingsGoals,
            repository.allBudgets
        ) { txs, budget, subs, goals, budgets ->
            DataTuple(txs, budget, subs, goals, budgets)
        },
        settingsTupleFlow
    ) { dataTuple, prefsTuple ->
        val (transactions, globalBudget, subscriptions, savingsGoals, allBudgets) = dataTuple
        val selectedYM = prefsTuple.selectedYM
        val themeColor = prefsTuple.themeColor
        val language = prefsTuple.language
        val query = prefsTuple.searchQuery

        val betaEnabled = prefsTuple.betaEnabled
        val googlePayEnabled = prefsTuple.googlePayEnabled
        val dailyReminderEnabled = prefsTuple.dailyReminderEnabled
        val reminderTimesList = prefsTuple.reminderTimesList

        val incomeEnabled = prefsTuple.incomeEnabled
        val searchEnabled = prefsTuple.searchEnabled
        val subscriptionEnabled = prefsTuple.subscriptionEnabled
        val multiAccountEnabled = prefsTuple.multiAccountEnabled
        val modern3DUiEnabled = betaEnabled && prefsTuple.modern3DUiEnabled
        val dragDateReorderEnabled = betaEnabled && prefsTuple.dragDateReorderEnabled
        val themePaletteEnabled = prefsTuple.themePaletteEnabled
        val customColorHex = prefsTuple.customColorHex

        val autoBackupOn = prefsTuple.autoBackupOn
        val lastBackupTime = prefsTuple.lastBackupTime
        val initialized = prefsTuple.initialized

        val currentMonthTransactions = transactions.filter {
            DateFormatUtils.formatYM(Date(it.date)) == selectedYM
        }

        val filteredTx = if (searchEnabled && query.isNotBlank()) {
            val q = query.trim().lowercase(Locale.getDefault())
            currentMonthTransactions.filter {
                it.category.lowercase(Locale.getDefault()).contains(q) ||
                it.note.lowercase(Locale.getDefault()).contains(q) ||
                it.locationName.lowercase(Locale.getDefault()).contains(q) ||
                it.accountName.lowercase(Locale.getDefault()).contains(q) ||
                it.splitCounterparty.lowercase(Locale.getDefault()).contains(q)
            }
        } else {
            currentMonthTransactions
        }

        val todayStr = DateFormatUtils.formatYMD(Date())
        var totalExp = 0.0
        var totalInc = 0.0
        var todayExp = 0.0
        val catExpenses = mutableMapOf<String, Double>()

        for (tx in currentMonthTransactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    if (incomeEnabled && !tx.deductFromPool && !tx.isReimbursementIncome) {
                        totalInc += tx.amount
                    }
                }
                TransactionType.EXPENSE -> {
                    val personalAmt = tx.personalExpenseAmount
                    if (personalAmt > 0.0) {
                        catExpenses[tx.category] = (catExpenses[tx.category] ?: 0.0) + personalAmt
                        totalExp += personalAmt

                        val txDate = Date(tx.date)
                        val txDayStr = DateFormatUtils.formatYMD(txDate)
                        if (txDayStr == todayStr) {
                            todayExp += personalAmt
                        }
                    }
                }
                TransactionType.TRANSFER -> {
                    // Account-to-account transfer does not affect expense budget or income totals
                }
            }
        }

        val totalBgt = globalBudget?.amountLimit ?: 0.0

        fun calcMonthlyAvg(sub: Subscription): Double {
            return when {
                sub.isCustomInterval -> sub.amount * (30.0 / sub.intervalDays.coerceAtLeast(1))
                sub.isAnnual -> sub.amount / 12.0
                else -> sub.amount
            }
        }

        val monthlyFixedIncome = subscriptions.filter { it.type == TransactionType.INCOME }.sumOf { calcMonthlyAvg(it) }
        val monthlyFixedExpense = subscriptions.filter { it.type == TransactionType.EXPENSE }.sumOf { calcMonthlyAvg(it) }

        val monthsInDb = transactions.map {
            DateFormatUtils.formatYM(Date(it.date))
        }
        val allMonths = (monthsInDb + systemYearMonthStr).distinct().sortedDescending()

        val categoryBudgetsMap = allBudgets
            .filter { it.category != "TOTAL" && (it.yearMonth == selectedYM || it.yearMonth == "GLOBAL") }
            .associate { it.category to it.amountLimit }

        val netWorthSummary = AccountCalculator.calculateNetWorthSummary(
            transactions = transactions,
            configs = prefsTuple.accountConfigs
        )
        val mergedAccountNames = (prefsTuple.accountConfigs.map { it.name } +
                netWorthSummary.accounts.map { it.name } +
                defaultAccounts).distinct()

        val splitTransactions = transactions.filter { it.hasSplitBill }.sortedByDescending { it.date }
        val pendingReceivableItems = splitTransactions.filter { it.remainingReceivable > 0.005 }
        val settledReceivableItems = splitTransactions.filter { it.remainingReceivable <= 0.005 }
        val recentCounterparties = transactions
            .map { it.splitCounterparty.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(8)

        DebitUiState(
            currentYearMonth = selectedYM,
            availableMonths = allMonths,
            isCurrentMonth = selectedYM == systemYearMonthStr,
            transactions = currentMonthTransactions,
            allTransactions = transactions,
            filteredTransactions = filteredTx,
            totalExpense = totalExp,
            totalIncome = totalInc,
            netSavings = totalInc - totalExp,
            todayExpense = todayExp,
            totalBudgetLimit = totalBgt,
            categoryExpenses = catExpenses,
            categoryBudgets = categoryBudgetsMap,
            netWorthSummary = netWorthSummary,
            availableAccountNames = mergedAccountNames,
            pendingReceivableItems = pendingReceivableItems,
            settledReceivableItems = settledReceivableItems,
            pendingReceivablesTotal = netWorthSummary.pendingReceivables,
            recentSplitCounterparties = recentCounterparties,
            themeColor = themeColor,
            isDarkMode = prefsTuple.isDarkMode,
            appLanguage = language,
            searchQuery = query,
            subscriptions = subscriptions,
            totalSubscriptionsMonthly = monthlyFixedExpense,
            totalFixedIncomeMonthly = monthlyFixedIncome,
            totalFixedExpenseMonthly = monthlyFixedExpense,
            isBetaTestingEnabled = betaEnabled,
            isThemePaletteEnabled = themePaletteEnabled,
            customColorHex = customColorHex,
            isGooglePayListenerEnabled = googlePayEnabled,
            isDailyReminderEnabled = _dailyReminderEnabled.value,
            reminderTimes = _reminderTimes.value,
            isIncomeTrackingEnabled = incomeEnabled,
            isSearchEnabled = searchEnabled,
            isSubscriptionEnabled = subscriptionEnabled,
            isMultiAccountEnabled = multiAccountEnabled,
            isModern3DUiEnabled = modern3DUiEnabled,
            isDragDateReorderEnabled = dragDateReorderEnabled,
            autoBackupEnabled = autoBackupOn,
            lastAutoBackupTime = lastBackupTime,
            isInitialized = initialized,
            isConfirmDeleteEnabled = prefsTuple.confirmDeleteOn,
            savingsGoals = savingsGoals
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DebitUiState(
            currentYearMonth = systemYearMonthStr,
            themeColor = settingsPrefs.getThemeColor(),
            isDarkMode = settingsPrefs.isDarkMode(),
            appLanguage = settingsPrefs.getLanguage(),
            isBetaTestingEnabled = settingsPrefs.isBetaTestingEnabled(),
            isThemePaletteEnabled = settingsPrefs.isThemePaletteEnabled(),
            customColorHex = settingsPrefs.getCustomColorHex(),
            isGooglePayListenerEnabled = settingsPrefs.isGooglePayListenerEnabled(),
            isDailyReminderEnabled = settingsPrefs.isDailyReminderEnabled(),
            reminderTimes = settingsPrefs.getReminderTimes(),
            isIncomeTrackingEnabled = settingsPrefs.isIncomeTrackingEnabled(),
            isSearchEnabled = settingsPrefs.isSearchEnabled(),
            isSubscriptionEnabled = settingsPrefs.isSubscriptionEnabled(),
            isMultiAccountEnabled = settingsPrefs.isMultiAccountEnabled(),
            isModern3DUiEnabled = settingsPrefs.isBetaTestingEnabled() && settingsPrefs.isModern3DUiEnabled(),
            isDragDateReorderEnabled = settingsPrefs.isBetaTestingEnabled() && settingsPrefs.isDragDateReorderEnabled(),
            autoBackupEnabled = settingsPrefs.isAutoBackupEnabled(),
            lastAutoBackupTime = settingsPrefs.getLastAutoBackupTime(),
            isInitialized = settingsPrefs.isInitialized(),
            isConfirmDeleteEnabled = settingsPrefs.isConfirmDeleteEnabled()
        )
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectYearMonth(yearMonth: String) {
        _selectedYearMonth.value = yearMonth
    }

    fun resetToCurrentMonth() {
        _selectedYearMonth.value = systemYearMonthStr
    }

    private fun triggerAutoBackup() {
        if (settingsPrefs.isAutoBackupEnabled()) {
            viewModelScope.launch(Dispatchers.IO) {
                val allTx = repository.allTransactions.first()
                val allBgts = repository.allBudgets.first()
                val allSubs = repository.allSubscriptions.first()
                val allGoals = repository.allSavingsGoals.first()
                BackupUtils.performAutoBackup(
                    context = getApplication(),
                    transactions = allTx,
                    budgets = allBgts,
                    subscriptions = allSubs,
                    savingsGoals = allGoals,
                    settingsPrefs = settingsPrefs
                )
                _lastAutoBackupTime.value = settingsPrefs.getLastAutoBackupTime()
            }
        }
    }

    fun backupAllDataToGoogleDrive(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val allTx = repository.allTransactions.first()
            val allBgts = repository.allBudgets.first()
            val allSubs = repository.allSubscriptions.first()
            val allGoals = repository.allSavingsGoals.first()
            BackupUtils.backupToGoogleDrive(
                context = context,
                transactions = allTx,
                budgets = allBgts,
                subscriptions = allSubs,
                savingsGoals = allGoals,
                settingsPrefs = settingsPrefs
            )
        }
    }

    fun restoreBackupJson(jsonContent: String, overwrite: Boolean = false, onResult: (txCount: Int) -> Unit) {
        viewModelScope.launch {
            try {
                val fullBackup = BackupUtils.parseFullBackup(jsonContent)
                val txList = fullBackup.transactions
                val bgtList = fullBackup.budgets
                val subList = fullBackup.subscriptions
                val goalsList = fullBackup.savingsGoals
                val settings = fullBackup.settings

                val currentTxs = repository.allTransactions.first()
                val localKeys = currentTxs.map { "${it.date}_${it.amount}_${it.category}_${it.note}" }.toSet()

                var count = 0
                if (overwrite) {
                    repository.deleteAllTransactions()
                    txList.forEach { tx ->
                        repository.addTransaction(tx)
                        count++
                    }
                    repository.deleteAllBudgets()
                    bgtList.forEach { bgt ->
                        repository.setBudget(bgt)
                    }
                    repository.deleteAllSubscriptions()
                    subList.forEach { sub ->
                        repository.addSubscription(sub)
                    }
                    repository.deleteAllSavingsGoals()
                    goalsList.forEach { goal ->
                        repository.addSavingsGoal(goal)
                    }
                } else {
                    txList.forEach { tx ->
                        val key = "${tx.date}_${tx.amount}_${tx.category}_${tx.note}"
                        if (!localKeys.contains(key)) {
                            repository.addTransaction(tx)
                            count++
                        }
                    }
                    bgtList.forEach { bgt ->
                        repository.setBudget(bgt)
                    }
                    val currentSubs = repository.allSubscriptions.first()
                    val currentSubNames = currentSubs.map { it.name }.toSet()
                    subList.forEach { sub ->
                        if (!currentSubNames.contains(sub.name)) {
                            repository.addSubscription(sub)
                        }
                    }
                    val currentGoals = repository.allSavingsGoals.first()
                    val currentGoalTitles = currentGoals.map { it.title }.toSet()
                    goalsList.forEach { goal ->
                        if (!currentGoalTitles.contains(goal.title)) {
                            repository.addSavingsGoal(goal)
                        }
                    }
                }

                // Restore system settings if available
                settings?.let { s ->
                    val color = try { AppThemeColor.valueOf(s.themeColor) } catch (_: Exception) { AppThemeColor.EMERALD }
                    val lang = try { AppLanguage.valueOf(s.language) } catch (_: Exception) { AppLanguage.ZH }

                    settingsPrefs.setThemeColor(color)
                    settingsPrefs.setDarkMode(s.isDarkMode)
                    settingsPrefs.setLanguage(lang)
                    settingsPrefs.setBetaTestingEnabled(s.betaTesting)
                    settingsPrefs.setGooglePayListenerEnabled(s.googlePayListener)
                    settingsPrefs.setDailyReminderEnabled(s.dailyReminderEnabled)
                    settingsPrefs.setReminderTime(s.reminderHour, s.reminderMinute)
                    if (s.reminderTimesRaw.isNotBlank()) {
                        val parsedReminders = s.reminderTimesRaw.split("|").filter { it.isNotBlank() }.map { item ->
                            val parts = item.split(",")
                            ReminderTime(
                                id = parts[0],
                                hour = parts[1].toInt(),
                                minute = parts[2].toInt(),
                                enabled = parts.getOrNull(3) == "1"
                            )
                        }
                        settingsPrefs.saveReminderTimes(parsedReminders)
                    }
                    settingsPrefs.setConfirmDeleteEnabled(s.confirmDelete)
                    settingsPrefs.setIncomeTrackingEnabled(s.incomeTracking)
                    settingsPrefs.setSearchEnabled(s.searchFeature)
                    settingsPrefs.setSubscriptionEnabled(s.subscriptionFeature)
                    settingsPrefs.setMultiAccountEnabled(s.multiAccount)
                    settingsPrefs.setModern3DUiEnabled(s.modern3DUi)
                    settingsPrefs.setDragDateReorderEnabled(s.dragDateReorder)
                    settingsPrefs.setAutoBackupEnabled(s.autoBackup)
                    settingsPrefs.setThemePaletteEnabled(s.betaTesting && s.themePaletteEnabled)
                    settingsPrefs.setCustomColorHex(s.customColorHex)
                    if (s.accountConfigsRaw.isNotBlank()) {
                        settingsPrefs.setAccountConfigsRaw(s.accountConfigsRaw)
                    }

                    _themeColor.value = color
                    _isDarkMode.value = s.isDarkMode
                    _appLanguage.value = lang
                    _betaTestingEnabled.value = s.betaTesting
                    _googlePayListenerEnabled.value = s.googlePayListener
                    _dailyReminderEnabled.value = s.dailyReminderEnabled
                    _reminderTimes.value = settingsPrefs.getReminderTimes()
                    _confirmDeleteEnabled.value = s.confirmDelete
                    _incomeTrackingEnabled.value = s.incomeTracking
                    _searchEnabled.value = s.searchFeature
                    _subscriptionEnabled.value = s.subscriptionFeature
                    _multiAccountEnabled.value = s.multiAccount
                    _modern3DUiEnabled.value = s.modern3DUi
                    _dragDateReorderEnabled.value = s.dragDateReorder
                    _autoBackupEnabled.value = s.autoBackup
                    _themePaletteEnabled.value = s.themePaletteEnabled
                    _customColorHex.value = s.customColorHex
                    _accountConfigs.value = settingsPrefs.getAccountConfigs()

                    ReminderUtils.rescheduleAllReminders(getApplication())
                }

                BudgetWidgetProvider.updateAllWidgets(getApplication())
                onResult(count)
            } catch (_: Exception) {
                onResult(-1)
            }
        }
    }

    fun saveSettings(
        budgetLimit: Double,
        color: AppThemeColor,
        language: AppLanguage,
        betaTestingEnabled: Boolean,
        googlePayListenerEnabled: Boolean = false,
        incomeTrackingEnabled: Boolean = true,
        searchEnabled: Boolean = true,
        subscriptionEnabled: Boolean = true,
        multiAccountEnabled: Boolean = true,
        modern3DUiEnabled: Boolean = true,
        dragDateReorderEnabled: Boolean = true,
        autoBackupEnabled: Boolean = true,
        isDarkMode: Boolean = _isDarkMode.value,
        themePaletteEnabled: Boolean = _themePaletteEnabled.value,
        customColorHex: String? = _customColorHex.value
    ) {
        viewModelScope.launch {
            settingsPrefs.setThemeColor(color)
            settingsPrefs.setLanguage(language)
            settingsPrefs.setBetaTestingEnabled(betaTestingEnabled)
            settingsPrefs.setGooglePayListenerEnabled(googlePayListenerEnabled)
            settingsPrefs.setIncomeTrackingEnabled(incomeTrackingEnabled)
            settingsPrefs.setSearchEnabled(searchEnabled)
            settingsPrefs.setSubscriptionEnabled(subscriptionEnabled)
            settingsPrefs.setMultiAccountEnabled(multiAccountEnabled)
            settingsPrefs.setModern3DUiEnabled(modern3DUiEnabled)
            settingsPrefs.setDragDateReorderEnabled(dragDateReorderEnabled)
            settingsPrefs.setAutoBackupEnabled(autoBackupEnabled)
            settingsPrefs.setDarkMode(isDarkMode)
            settingsPrefs.setThemePaletteEnabled(themePaletteEnabled)
            settingsPrefs.setCustomColorHex(customColorHex)

            _themeColor.value = color
            _appLanguage.value = language
            _betaTestingEnabled.value = betaTestingEnabled
            _googlePayListenerEnabled.value = googlePayListenerEnabled
            _incomeTrackingEnabled.value = incomeTrackingEnabled
            _searchEnabled.value = searchEnabled
            _subscriptionEnabled.value = subscriptionEnabled
            _multiAccountEnabled.value = multiAccountEnabled
            _modern3DUiEnabled.value = modern3DUiEnabled
            _dragDateReorderEnabled.value = dragDateReorderEnabled
            _autoBackupEnabled.value = autoBackupEnabled
            _isDarkMode.value = isDarkMode
            _themePaletteEnabled.value = themePaletteEnabled
            _customColorHex.value = customColorHex

            repository.setBudget(
                Budget(
                    category = "TOTAL",
                    amountLimit = budgetLimit,
                    yearMonth = "GLOBAL"
                )
            )
            BudgetWidgetProvider.updateAllWidgets(getApplication())
            triggerAutoBackup()
        }
    }

    fun addTransaction(
        amount: Double,
        category: String,
        note: String,
        date: Long = System.currentTimeMillis(),
        locationName: String = "",
        deductFromPool: Boolean = false,
        accountName: String = "現金",
        type: TransactionType = TransactionType.EXPENSE,
        receivableAmount: Double = 0.0,
        reimbursedAmount: Double = 0.0,
        splitCounterparty: String = ""
    ) {
        viewModelScope.launch {
            val cleanReceivable = if (type == TransactionType.EXPENSE) {
                receivableAmount.coerceIn(0.0, amount)
            } else {
                0.0
            }
            val cleanReimbursed = if (cleanReceivable > 0.0) {
                reimbursedAmount.coerceIn(0.0, cleanReceivable)
            } else {
                0.0
            }
            repository.addTransaction(
                Transaction(
                    amount = amount,
                    category = category,
                    type = type,
                    note = note,
                    date = date,
                    locationName = locationName,
                    deductFromPool = deductFromPool,
                    accountName = accountName,
                    receivableAmount = cleanReceivable,
                    reimbursedAmount = cleanReimbursed,
                    splitCounterparty = if (cleanReceivable > 0.0) splitCounterparty.trim() else ""
                )
            )
            BudgetWidgetProvider.updateAllWidgets(getApplication())
            triggerAutoBackup()
        }
    }

    fun updateTransaction(
        id: Long,
        amount: Double,
        category: String,
        note: String,
        date: Long,
        locationName: String = "",
        deductFromPool: Boolean = false,
        accountName: String = "現金",
        type: TransactionType = TransactionType.EXPENSE,
        receivableAmount: Double = 0.0,
        reimbursedAmount: Double = 0.0,
        splitCounterparty: String = "",
        reimbursementTargetId: Long? = null
    ) {
        viewModelScope.launch {
            val cleanReceivable = if (type == TransactionType.EXPENSE) {
                receivableAmount.coerceIn(0.0, amount)
            } else {
                0.0
            }
            val cleanReimbursed = if (cleanReceivable > 0.0) {
                reimbursedAmount.coerceIn(0.0, cleanReceivable)
            } else {
                0.0
            }
            repository.updateTransaction(
                Transaction(
                    id = id,
                    amount = amount,
                    category = category,
                    type = type,
                    note = note,
                    date = date,
                    locationName = locationName,
                    deductFromPool = deductFromPool,
                    accountName = accountName,
                    receivableAmount = cleanReceivable,
                    reimbursedAmount = cleanReimbursed,
                    splitCounterparty = if (cleanReceivable > 0.0) splitCounterparty.trim() else splitCounterparty.trim(),
                    reimbursementTargetId = reimbursementTargetId
                )
            )
            BudgetWidgetProvider.updateAllWidgets(getApplication())
            triggerAutoBackup()
        }
    }

    /**
     * 一鍵收款沖銷（支援全額收齊或分批部分收款）：
     * 1. 更新原代墊支出交易的 `reimbursedAmount`
     * 2. 自動在指定入帳帳戶建立一筆「代墊回款」入帳紀錄（增加帳戶餘額，但不虛增月度薪資/收入統計）
     */
    fun settleReimbursement(
        targetTransaction: Transaction,
        settleAmount: Double,
        receivingAccount: String,
        extraNote: String = "",
        dateMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val remaining = targetTransaction.remainingReceivable
            val actualSettle = settleAmount.coerceIn(0.0, remaining)
            if (actualSettle <= 0.005) return@launch

            val updatedReimbursed = (targetTransaction.reimbursedAmount + actualSettle)
                .coerceAtMost(targetTransaction.receivableAmount)

            repository.updateTransaction(
                targetTransaction.copy(reimbursedAmount = updatedReimbursed)
            )

            val isZh = _appLanguage.value == AppLanguage.ZH
            val whoPart = targetTransaction.splitCounterparty.trim()
            val baseDesc = buildString {
                if (isZh) {
                    append("沖銷代墊")
                    if (whoPart.isNotBlank()) append(" ($whoPart)")
                    append("：${targetTransaction.category}")
                } else {
                    append("Reimbursed")
                    if (whoPart.isNotBlank()) append(" ($whoPart)")
                    append(": ${targetTransaction.category}")
                }
                if (extraNote.isNotBlank()) {
                    append(" • ${extraNote.trim()}")
                }
            }

            repository.addTransaction(
                Transaction(
                    amount = actualSettle,
                    category = "代墊回款",
                    type = TransactionType.INCOME,
                    date = dateMillis,
                    note = baseDesc,
                    deductFromPool = true,
                    accountName = receivingAccount.ifBlank { "現金" },
                    splitCounterparty = whoPart,
                    reimbursementTargetId = targetTransaction.id
                )
            )

            BudgetWidgetProvider.updateAllWidgets(getApplication())
            triggerAutoBackup()
        }
    }

    fun moveTransactionToDate(transaction: Transaction, newDateMillis: Long) {
        viewModelScope.launch {
            val updated = transaction.copy(date = newDateMillis)
            repository.updateTransaction(updated)
            BudgetWidgetProvider.updateAllWidgets(getApplication())
            triggerAutoBackup()
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            val targetParentId = transaction.reimbursementTargetId
            if (targetParentId != null) {
                val parent = repository.allTransactions.first().find { it.id == targetParentId }
                if (parent != null && parent.hasSplitBill) {
                    val rolledBack = (parent.reimbursedAmount - transaction.amount).coerceAtLeast(0.0)
                    repository.updateTransaction(parent.copy(reimbursedAmount = rolledBack))
                }
            }
            repository.deleteTransaction(transaction)
            BudgetWidgetProvider.updateAllWidgets(getApplication())
            triggerAutoBackup()
        }
    }

    fun addSubscription(
        name: String,
        amount: Double,
        billingDay: Int,
        billingMonth: Int = 1,
        isAnnual: Boolean = false,
        type: TransactionType = TransactionType.EXPENSE,
        category: String = "日常",
        isCustomInterval: Boolean = false,
        intervalDays: Int = 30,
        billingHour: Int = 9,
        billingMinute: Int = 0
    ) {
        viewModelScope.launch {
            repository.addSubscription(
                Subscription(
                    name = name,
                    amount = amount,
                    billingDay = billingDay,
                    billingMonth = billingMonth,
                    isAnnual = isAnnual,
                    type = type,
                    category = category,
                    isCustomInterval = isCustomInterval,
                    intervalDays = intervalDays,
                    billingHour = billingHour,
                    billingMinute = billingMinute
                )
            )
            triggerAutoBackup()
        }
    }

    fun deleteSubscription(subscription: Subscription) {
        viewModelScope.launch {
            repository.deleteSubscription(subscription)
            triggerAutoBackup()
        }
    }

    fun addSavingsGoal(title: String, targetAmount: Double, currentAmount: Double = 0.0) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addSavingsGoal(
                SavingsGoal(
                    title = title,
                    targetAmount = targetAmount,
                    currentAmount = currentAmount
                )
            )
            triggerAutoBackup()
        }
    }

    fun updateSavingsGoal(savingsGoal: SavingsGoal) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSavingsGoal(savingsGoal)
            triggerAutoBackup()
        }
    }

    fun deleteSavingsGoal(savingsGoal: SavingsGoal) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSavingsGoal(savingsGoal)
            triggerAutoBackup()
        }
    }

    fun setConfirmDeleteEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setConfirmDeleteEnabled(enabled)
            _confirmDeleteEnabled.value = enabled
        }
    }

    fun getCustomSubCategories(category: String): List<String> {
        return settingsPrefs.getCustomSubCategories(category)
    }

    fun addCustomSubCategory(category: String, subCategory: String) {
        settingsPrefs.addCustomSubCategory(category, subCategory)
    }

    fun getCustomCategories(isIncome: Boolean = false): List<String> {
        return settingsPrefs.getCustomCategories(isIncome)
    }

    fun addCustomCategory(isIncome: Boolean = false, categoryName: String) {
        settingsPrefs.addCustomCategory(isIncome, categoryName)
    }

    fun removeCustomCategory(isIncome: Boolean = false, categoryName: String) {
        settingsPrefs.removeCustomCategory(isIncome, categoryName)
    }

    fun upsertAccountConfig(
        name: String,
        initialBalance: Double,
        includeInNetWorth: Boolean,
        kind: AccountKind
    ) {
        viewModelScope.launch {
            settingsPrefs.upsertAccountConfig(
                AccountConfig(
                    name = name.trim(),
                    initialBalance = initialBalance,
                    includeInNetWorth = includeInNetWorth,
                    kind = kind
                )
            )
            _accountConfigs.value = settingsPrefs.getAccountConfigs()
            triggerAutoBackup()
        }
    }

    fun deleteAccountConfig(name: String) {
        viewModelScope.launch {
            settingsPrefs.removeAccountConfig(name)
            _accountConfigs.value = settingsPrefs.getAccountConfigs()
            triggerAutoBackup()
        }
    }

    fun setBudgetLimit(amountLimit: Double) {
        viewModelScope.launch {
            repository.setBudget(
                Budget(
                    category = "TOTAL",
                    amountLimit = amountLimit,
                    yearMonth = "GLOBAL"
                )
            )
            BudgetWidgetProvider.updateAllWidgets(getApplication())
            triggerAutoBackup()
        }
    }

    fun setCategoryBudget(category: String, amountLimit: Double) {
        viewModelScope.launch {
            val all = repository.allBudgets.first()
            val existing = all.find { it.category == category }
            if (amountLimit <= 0.0) {
                if (existing != null) {
                    repository.deleteBudget(existing)
                }
            } else {
                repository.setBudget(
                    Budget(
                        id = existing?.id ?: 0,
                        category = category,
                        amountLimit = amountLimit,
                        yearMonth = "GLOBAL"
                    )
                )
            }
            triggerAutoBackup()
        }
    }

    fun deleteCategoryBudget(category: String) {
        viewModelScope.launch {
            val all = repository.allBudgets.first()
            val existing = all.find { it.category == category }
            if (existing != null) {
                repository.deleteBudget(existing)
            }
            triggerAutoBackup()
        }
    }

    fun setThemeColor(color: AppThemeColor) {
        viewModelScope.launch {
            settingsPrefs.setThemeColor(color)
            _themeColor.value = color
            BudgetWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setDarkMode(enabled)
            _isDarkMode.value = enabled
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsPrefs.setLanguage(language)
            _appLanguage.value = language
        }
    }

    fun setBetaTestingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setBetaTestingEnabled(enabled)
            _betaTestingEnabled.value = enabled
        }
    }

    fun setThemePaletteEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val eff = _betaTestingEnabled.value && enabled
            settingsPrefs.setThemePaletteEnabled(eff)
            _themePaletteEnabled.value = eff
        }
    }

    fun setCustomColorHex(hex: String?) {
        viewModelScope.launch {
            settingsPrefs.setCustomColorHex(hex)
            _customColorHex.value = hex
        }
    }

    fun setGooglePayListenerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setGooglePayListenerEnabled(enabled)
            _googlePayListenerEnabled.value = enabled
        }
    }

    fun setDailyReminderMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setDailyReminderEnabled(enabled)
            _dailyReminderEnabled.value = enabled
            _reminderTimes.value = settingsPrefs.getReminderTimes()
            ReminderUtils.rescheduleAllReminders(getApplication())
        }
    }

    fun addReminderTime(hour: Int, minute: Int) {
        val current = settingsPrefs.getReminderTimes().toMutableList()
        val newReminder = ReminderTime(hour = hour, minute = minute, enabled = true)
        current.add(newReminder)
        settingsPrefs.saveReminderTimes(current)
        _reminderTimes.value = current
        ReminderUtils.rescheduleAllReminders(getApplication())
    }

    fun deleteReminderTime(reminder: ReminderTime) {
        val current = settingsPrefs.getReminderTimes().toMutableList()
        current.removeAll { it.id == reminder.id }
        settingsPrefs.saveReminderTimes(current)
        _reminderTimes.value = current
        ReminderUtils.cancelReminderTime(getApplication(), reminder)
    }

    fun toggleReminderTime(reminder: ReminderTime, enabled: Boolean) {
        val current = settingsPrefs.getReminderTimes().toMutableList()
        val index = current.indexOfFirst { it.id == reminder.id }
        if (index >= 0) {
            val updated = current[index].copy(enabled = enabled)
            current[index] = updated
            settingsPrefs.saveReminderTimes(current)
            _reminderTimes.value = current
            ReminderUtils.rescheduleAllReminders(getApplication())
        }
    }

    fun setIncomeTrackingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setIncomeTrackingEnabled(enabled)
            _incomeTrackingEnabled.value = enabled
        }
    }

    fun setSearchEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setSearchEnabled(enabled)
            _searchEnabled.value = enabled
        }
    }

    fun setSubscriptionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setSubscriptionEnabled(enabled)
            _subscriptionEnabled.value = enabled
        }
    }

    fun setMultiAccountEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setMultiAccountEnabled(enabled)
            _multiAccountEnabled.value = enabled
        }
    }

    fun setModern3DUiEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setModern3DUiEnabled(enabled)
            _modern3DUiEnabled.value = enabled
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setAutoBackupEnabled(enabled)
            _autoBackupEnabled.value = enabled
        }
    }

    fun completeOnboarding(
        budgetLimit: Double,
        color: AppThemeColor = AppThemeColor.EMERALD,
        language: AppLanguage,
        googlePayListenerEnabled: Boolean = false,
        dailyReminderEnabled: Boolean = false,
        reminderHour: Int = 21,
        reminderMinute: Int = 0,
        confirmDeleteEnabled: Boolean = true,
        darkMode: Boolean = false
    ) {
        viewModelScope.launch {
            settingsPrefs.setThemeColor(color)
            settingsPrefs.setLanguage(language)
            settingsPrefs.setDarkMode(darkMode)
            settingsPrefs.setGooglePayListenerEnabled(googlePayListenerEnabled)
            settingsPrefs.setDailyReminderEnabled(dailyReminderEnabled)
            settingsPrefs.setReminderTime(reminderHour, reminderMinute)
            settingsPrefs.setConfirmDeleteEnabled(confirmDeleteEnabled)
            settingsPrefs.setInitialized(true)

            _themeColor.value = color
            _appLanguage.value = language
            _isDarkMode.value = darkMode
            _googlePayListenerEnabled.value = googlePayListenerEnabled
            _googlePayListenerEnabled.value = googlePayListenerEnabled
            _dailyReminderEnabled.value = dailyReminderEnabled
            _reminderTimes.value = settingsPrefs.getReminderTimes()
            _confirmDeleteEnabled.value = confirmDeleteEnabled
            _isInitialized.value = true

            val context = getApplication<Application>()
            if (dailyReminderEnabled) {
                ReminderUtils.rescheduleAllReminders(context)
            } else {
                ReminderUtils.rescheduleAllReminders(context)
            }

            repository.setBudget(
                Budget(
                    category = "TOTAL",
                    amountLimit = budgetLimit,
                    yearMonth = "GLOBAL"
                )
            )
            BudgetWidgetProvider.updateAllWidgets(getApplication())
            triggerAutoBackup()
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch {
            settingsPrefs.setInitialized(false)
            _isInitialized.value = false
        }
    }
}

class DebitViewModelFactory(
    private val application: Application,
    private val repository: DebitRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DebitViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DebitViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
