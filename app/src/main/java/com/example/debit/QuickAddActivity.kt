package com.example.debit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.lifecycleScope
import com.example.debit.data.AppDatabase
import com.example.debit.data.AppThemeColor
import com.example.debit.data.DebitRepository
import com.example.debit.data.SettingsPreferences
import com.example.debit.data.Transaction
import com.example.debit.ui.dialogs.AddTransactionDialog
import com.example.debit.ui.theme.DebitTheme
import com.example.debit.ui.utils.BackupUtils
import com.example.debit.ui.utils.requestHighRefreshRate
import com.example.debit.widget.BudgetWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class QuickAddActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestHighRefreshRate(this)

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = DebitRepository(
            database.transactionDao(),
            database.budgetDao(),
            database.subscriptionDao(),
            database.savingsGoalDao()
        )
        val settingsPrefs = SettingsPreferences(applicationContext)
        val isDark = settingsPrefs.isDarkMode()
        val lang = settingsPrefs.getLanguage()
        val isPaletteEnabled = settingsPrefs.isThemePaletteEnabled()
        val customHex = if (isPaletteEnabled) settingsPrefs.getCustomColorHex() else null
        val themeColor = if (isPaletteEnabled && !customHex.isNullOrBlank()) {
            AppThemeColor.CUSTOM
        } else if (isPaletteEnabled) {
            settingsPrefs.getThemeColor()
        } else {
            AppThemeColor.EMERALD
        }

        setContent {
            DebitTheme(
                darkTheme = isDark,
                themeColor = themeColor,
                customColorHex = customHex
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0f)
                ) {
                    AddTransactionDialog(
                        availableAccounts = settingsPrefs.getAvailableAccountNames(com.example.debit.ui.dialogs.defaultAccounts),
                        language = lang,
                        isDarkMode = isDark,
                        isIncomeTrackingEnabled = settingsPrefs.isIncomeTrackingEnabled(),
                        isMultiAccountEnabled = settingsPrefs.isMultiAccountEnabled(),
                        onGetCustomSubCategories = { cat -> settingsPrefs.getCustomSubCategories(cat) },
                        onAddCustomSubCategory = { cat, sub -> settingsPrefs.addCustomSubCategory(cat, sub) },
                        onGetCustomCategories = { isInc -> settingsPrefs.getCustomCategories(isInc) },
                        onAddCustomCategory = { isInc, name -> settingsPrefs.addCustomCategory(isInc, name) },
                        onRemoveCustomCategory = { isInc, name -> settingsPrefs.removeCustomCategory(isInc, name) },
                        onDismissRequest = { finish() },
                        onConfirmSplitBill = { amount, category, note, date, locationName, deductFromPool, accountName, type, receivableAmount, reimbursedAmount, splitCounterparty ->
                            lifecycleScope.launch {
                                val cleanReceivable = if (type == com.example.debit.data.TransactionType.EXPENSE) receivableAmount.coerceIn(0.0, amount) else 0.0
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
                                        reimbursedAmount = reimbursedAmount.coerceIn(0.0, cleanReceivable),
                                        splitCounterparty = if (cleanReceivable > 0.0) splitCounterparty else ""
                                    )
                                )
                                BudgetWidgetProvider.updateAllWidgets(applicationContext)
                                if (settingsPrefs.isAutoBackupEnabled()) {
                                    launch(Dispatchers.IO) {
                                        BackupUtils.performAutoBackup(
                                            context = applicationContext,
                                            transactions = repository.allTransactions.first(),
                                            budgets = repository.allBudgets.first(),
                                            subscriptions = repository.allSubscriptions.first(),
                                            savingsGoals = repository.allSavingsGoals.first(),
                                            settingsPrefs = settingsPrefs
                                        )
                                    }
                                }
                                finish()
                            }
                        }
                    )
                }
            }
        }
    }
}
