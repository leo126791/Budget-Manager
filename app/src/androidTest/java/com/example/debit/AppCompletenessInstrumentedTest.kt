package com.example.debit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.debit.data.AccountCalculator
import com.example.debit.data.AccountConfig
import com.example.debit.data.AccountKind
import com.example.debit.data.AppDatabase
import com.example.debit.data.AppLanguage
import com.example.debit.data.Budget
import com.example.debit.data.DebitRepository
import com.example.debit.data.SavingsGoal
import com.example.debit.data.Subscription
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import com.example.debit.ui.DebitUiState
import com.example.debit.ui.components.ExpenseTrendLineChartCard
import com.example.debit.ui.dialogs.AddTransactionDialog
import com.example.debit.ui.screens.AssetsScreenContent
import com.example.debit.ui.theme.DebitTheme
import com.example.debit.ui.utils.BackupUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class AppCompletenessInstrumentedTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var inMemoryDb: AppDatabase
    private lateinit var repository: DebitRepository

    @Before
    fun setup() {
        inMemoryDb = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()

        repository = DebitRepository(
            transactionDao = inMemoryDb.transactionDao(),
            budgetDao = inMemoryDb.budgetDao(),
            subscriptionDao = inMemoryDb.subscriptionDao(),
            savingsGoalDao = inMemoryDb.savingsGoalDao()
        )
    }

    @After
    fun tearDown() {
        inMemoryDb.close()
    }

    @Test
    fun testRoomDatabaseAndRepositoryAllEntities() = runBlocking {
        // 1. Transactions (Expense, Budget-Excluded Expense, Income, Transfer)
        val now = System.currentTimeMillis()
        repository.addTransaction(
            Transaction(amount = 250.0, category = "餐飲", type = TransactionType.EXPENSE, date = now, note = "午餐", accountName = "現金")
        )
        repository.addTransaction(
            Transaction(amount = 3000.0, category = "購物", type = TransactionType.EXPENSE, date = now, deductFromPool = true, accountName = "信用卡")
        )
        repository.addTransaction(
            Transaction(amount = 45000.0, category = "薪資", type = TransactionType.INCOME, date = now, accountName = "銀行帳戶")
        )
        repository.addTransaction(
            Transaction(amount = 5000.0, category = "轉帳", type = TransactionType.TRANSFER, date = now, note = "銀行帳戶 ➔ 現金 • 提款", accountName = "銀行帳戶")
        )

        val storedTxs = repository.allTransactions.first()
        assertEquals(4, storedTxs.size)
        assertTrue(storedTxs.any { it.type == TransactionType.TRANSFER && it.amount == 5000.0 })
        assertTrue(storedTxs.any { it.deductFromPool && it.accountName == "信用卡" })

        // 2. Budgets (Global + Category)
        repository.setBudget(Budget(category = "TOTAL", amountLimit = 18000.0, yearMonth = "GLOBAL"))
        repository.setBudget(Budget(category = "餐飲", amountLimit = 6000.0, yearMonth = "2026-11"))
        val globalBudget = repository.globalBudget.first()
        assertNotNull(globalBudget)
        assertEquals(18000.0, globalBudget!!.amountLimit, 0.01)

        // 3. Savings Goals (Create + Deposit Update + Delete)
        repository.addSavingsGoal(SavingsGoal(title = "緊急預備金", targetAmount = 100000.0, currentAmount = 20000.0))
        val goal = repository.allSavingsGoals.first().first()
        repository.updateSavingsGoal(goal.copy(currentAmount = goal.currentAmount + 5000.0))
        val updatedGoal = repository.allSavingsGoals.first().first()
        assertEquals(25000.0, updatedGoal.currentAmount, 0.01)

        // 4. Subscriptions
        repository.addSubscription(Subscription(name = "Netflix", amount = 390.0, billingDay = 15, category = "娛樂"))
        val subs = repository.allSubscriptions.first()
        assertEquals(1, subs.size)
        assertEquals("Netflix", subs.first().name)
    }

    @Test
    fun testBackupAndRestoreFullRoundtrip() {
        val sampleTxs = listOf(
            Transaction(amount = 180.0, category = "餐飲", type = TransactionType.EXPENSE, date = 1730000000000L, note = "拉麵", deductFromPool = false, accountName = "現金"),
            Transaction(amount = 8800.0, category = "購物", type = TransactionType.EXPENSE, date = 1730003600000L, note = "螢幕", deductFromPool = true, accountName = "信用卡"),
            Transaction(amount = 6000.0, category = "轉帳", type = TransactionType.TRANSFER, date = 1730007200000L, note = "銀行帳戶 ➔ 信用卡 • 繳費", deductFromPool = false, accountName = "銀行帳戶")
        )
        val sampleBudgets = listOf(Budget(category = "TOTAL", amountLimit = 20000.0, yearMonth = "GLOBAL"))
        val sampleSubs = listOf(Subscription(name = "Spotify", amount = 149.0, billingDay = 5, category = "娛樂"))
        val sampleGoals = listOf(SavingsGoal(title = "旅遊基金", targetAmount = 50000.0, currentAmount = 12000.0))

        val json = BackupUtils.createBackupJson(
            transactions = sampleTxs,
            budgets = sampleBudgets,
            subscriptions = sampleSubs,
            savingsGoals = sampleGoals,
            settingsPrefs = null
        )

        val parsed = BackupUtils.parseFullBackup(json)
        assertEquals(3, parsed.transactions.size)
        assertEquals(TransactionType.TRANSFER, parsed.transactions[2].type)
        assertTrue(parsed.transactions[1].deductFromPool)
        assertEquals("信用卡", parsed.transactions[1].accountName)
        assertEquals(1, parsed.budgets.size)
        assertEquals(1, parsed.subscriptions.size)
        assertEquals(1, parsed.savingsGoals.size)
        assertEquals(12000.0, parsed.savingsGoals.first().currentAmount, 0.01)
    }

    @Test
    fun testAssetsScreenZeroPresetAndNetWorthUI() {
        // Phase A: Verify Zero-Preset Empty State
        val emptySummary = AccountCalculator.calculateNetWorthSummary(emptyList(), emptyList())
        val configs = listOf(
            AccountConfig(name = "銀行帳戶", initialBalance = 50000.0, kind = AccountKind.BANK, includeInNetWorth = true),
            AccountConfig(name = "現金", initialBalance = 2000.0, kind = AccountKind.CASH, includeInNetWorth = true),
            AccountConfig(name = "信用卡", initialBalance = 0.0, kind = AccountKind.CREDIT_CARD, includeInNetWorth = true)
        )
        val txs = listOf(
            Transaction(id = 1, amount = 40000.0, category = "薪資", type = TransactionType.INCOME, accountName = "銀行帳戶"),
            Transaction(id = 2, amount = 5000.0, category = "轉帳", type = TransactionType.TRANSFER, accountName = "銀行帳戶", note = "銀行帳戶 ➔ 現金 • 提款"),
            Transaction(id = 3, amount = 200.0, category = "餐飲", type = TransactionType.EXPENSE, accountName = "現金"),
            Transaction(id = 4, amount = 12000.0, category = "購物", type = TransactionType.EXPENSE, accountName = "信用卡", deductFromPool = true),
            Transaction(id = 5, amount = 4000.0, category = "轉帳", type = TransactionType.TRANSFER, accountName = "銀行帳戶", note = "銀行帳戶 ➔ 信用卡")
        )
        val populatedSummary = AccountCalculator.calculateNetWorthSummary(txs, configs)

        val usePopulatedState = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            val usePopulated = usePopulatedState.value
            DebitTheme(darkTheme = true) {
                AssetsScreenContent(
                    uiState = DebitUiState(
                        allTransactions = if (usePopulated) txs else emptyList(),
                        netWorthSummary = if (usePopulated) populatedSummary else emptySummary,
                        isDarkMode = true,
                        appLanguage = AppLanguage.ZH
                    ),
                    lang = AppLanguage.ZH,
                    onQuickTransfer = {},
                    onQuickRecordForAccount = {},
                    onSaveAccountConfig = { _, _, _, _ -> },
                    onDeleteAccountConfig = {},
                    onEditTransaction = {}
                )
            }
        }

        // Empty state must NOT show fake mock accounts
        composeTestRule.onNodeWithText("尚未設定任何帳戶餘額").assertIsDisplayed()
        assertEquals(0.0, emptySummary.netWorth, 0.01)

        // Switch to populated state & verify Net Worth UI + AccountDetailDialog
        composeTestRule.runOnIdle { usePopulatedState.value = true }
        composeTestRule.onNodeWithText("NT$ 79,800").assertIsDisplayed()
        composeTestRule.onNodeWithText("信用卡").performClick()
        composeTestRule.onNodeWithText("目前帳戶餘額").assertIsDisplayed()
        composeTestRule.onNodeWithText("平帳").assertIsDisplayed()
    }

    @Test
    fun testAddTransactionDialogCalculatorAndTransferUI() {
        var submittedAmount = 0.0
        var submittedType: TransactionType? = null
        var submittedNote = ""

        composeTestRule.setContent {
            DebitTheme(darkTheme = true) {
                AddTransactionDialog(
                    language = AppLanguage.ZH,
                    isDarkMode = true,
                    initialTransaction = null,
                    isMultiAccountEnabled = true,
                    isIncomeTrackingEnabled = true,
                    onDismissRequest = {},
                    onConfirm = { amount, _, note, _, _, _, _, type ->
                        submittedAmount = amount
                        submittedNote = note
                        submittedType = type
                    }
                )
            }
        }

        // Switch to 轉帳 (TRANSFER) tab
        composeTestRule.onNodeWithText("轉帳").performClick()

        // Enter 1 5 0 + 5 0 using custom calculator numpad -> 200
        composeTestRule.onNodeWithText("1").performClick()
        composeTestRule.onNodeWithText("5").performClick()
        composeTestRule.onNodeWithText("0").performClick()
        composeTestRule.onNodeWithText("+").performClick()
        composeTestRule.onNodeWithText("5").performClick()
        composeTestRule.onNodeWithText("0").performClick()

        // Save
        composeTestRule.onNodeWithText("完成儲存").performClick()

        assertEquals(200.0, submittedAmount, 0.01)
        assertEquals(TransactionType.TRANSFER, submittedType)
        assertTrue(submittedNote.contains("➔"))
    }

    @Test
    fun testMonthlyTrendChartAcrossSixMonthsUI() {
        val calOct = Calendar.getInstance().apply { set(2026, Calendar.OCTOBER, 12, 10, 0, 0) }
        val calNov = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 18, 10, 0, 0) }

        val multiMonthTxs = listOf(
            Transaction(id = 1, amount = 8500.0, category = "居家", type = TransactionType.EXPENSE, date = calOct.timeInMillis),
            Transaction(id = 2, amount = 3200.0, category = "餐飲", type = TransactionType.EXPENSE, date = calNov.timeInMillis)
        )

        composeTestRule.setContent {
            DebitTheme(darkTheme = true) {
                ExpenseTrendLineChartCard(
                    transactions = multiMonthTxs,
                    language = AppLanguage.ZH,
                    selectedYearMonth = "2026-11",
                    isDarkMode = true
                )
            }
        }

        // Daily mode shows November peak ($3,200)
        composeTestRule.onNodeWithText("單日最高: $3,200 (18日)").assertIsDisplayed()

        // Switch to Monthly mode -> must aggregate October's $8,500!
        composeTestRule.onNodeWithText("月趨勢").performClick()
        composeTestRule.onNodeWithText("單月最高: $8,500 (10月)").assertIsDisplayed()
    }

    @Test
    fun testPlanningScreenGoalsBudgetsAndSubscriptionsUI() {
        var clickedGoalTitle: String? = null
        val sampleGoal = SavingsGoal(id = 1L, title = "日本旅遊基金", targetAmount = 50000.0, currentAmount = 25000.0)

        composeTestRule.setContent {
            DebitTheme(darkTheme = true) {
                com.example.debit.ui.screens.PlanningScreenContent(
                    uiState = DebitUiState(
                        savingsGoals = listOf(sampleGoal),
                        categoryExpenses = mapOf("餐飲" to 4500.0),
                        categoryBudgets = mapOf("餐飲" to 6000.0),
                        subscriptions = listOf(Subscription(id = 1L, name = "Netflix", amount = 390.0)),
                        isDarkMode = true,
                        appLanguage = AppLanguage.ZH
                    ),
                    lang = AppLanguage.ZH,
                    onAddGoal = {},
                    onEditGoal = { clickedGoalTitle = it.title },
                    onAddSubscription = {},
                    onDeleteSubscription = {},
                    onDeleteGoal = {},
                    onOpenSetBudget = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithText("日本旅遊基金").assertIsDisplayed().performClick()
        assertEquals("日本旅遊基金", clickedGoalTitle)
        composeTestRule.onNodeWithText("食品與外食餐飲").assertIsDisplayed()
    }

    @Test
    fun testSplitBillAndReimbursementEndToEndUIAndBackup() {
        // 1. Verify Backup & Restore preserves split bill & reimbursement metadata
        val splitTx = Transaction(
            id = 88L,
            amount = 2400.0,
            category = "餐飲",
            type = TransactionType.EXPENSE,
            date = 1731000000000L,
            note = "部門聚餐火鍋",
            accountName = "信用卡",
            receivableAmount = 1800.0,
            reimbursedAmount = 600.0,
            splitCounterparty = "阿明、小美、阿傑"
        )
        val json = BackupUtils.createBackupJson(
            transactions = listOf(splitTx),
            budgets = emptyList()
        )
        val restored = BackupUtils.parseFullBackup(json).transactions.first()
        assertEquals(1800.0, restored.receivableAmount, 0.01)
        assertEquals(600.0, restored.reimbursedAmount, 0.01)
        assertEquals(1200.0, restored.remainingReceivable, 0.01)
        assertEquals(600.0, restored.personalExpenseAmount, 0.01)
        assertEquals("阿明、小美、阿傑", restored.splitCounterparty)

        // 2. Verify AssetsScreen Split Bill card & One-Tap Settle Dialog UI
        var settledAmountResult = 0.0
        var settledReceivingAccount = ""
        val summary = AccountCalculator.calculateNetWorthSummary(
            transactions = listOf(splitTx),
            configs = listOf(AccountConfig(name = "信用卡", initialBalance = 0.0, kind = AccountKind.CREDIT_CARD))
        )

        composeTestRule.setContent {
            DebitTheme(darkTheme = true) {
                AssetsScreenContent(
                    uiState = DebitUiState(
                        allTransactions = listOf(splitTx),
                        netWorthSummary = summary,
                        pendingReceivableItems = listOf(splitTx),
                        pendingReceivablesTotal = splitTx.remainingReceivable,
                        isDarkMode = true,
                        appLanguage = AppLanguage.ZH
                    ),
                    lang = AppLanguage.ZH,
                    onQuickTransfer = {},
                    onQuickRecordForAccount = {},
                    onSaveAccountConfig = { _, _, _, _ -> },
                    onDeleteAccountConfig = {},
                    onEditTransaction = {},
                    onSettleReimbursement = { _, amt, acc, _ ->
                        settledAmountResult = amt
                        settledReceivingAccount = acc
                    }
                )
            }
        }

        // Verify pending receivable card & click "一鍵沖銷"
        composeTestRule.onNodeWithText("拆帳／代墊應收款追蹤").assertIsDisplayed()
        composeTestRule.onNodeWithText("一鍵沖銷").performClick()

        // Inside SettleReimbursementDialog, remaining receivable $1,200 is pre-filled -> confirm full settle!
        composeTestRule.onNodeWithText("一鍵收款沖銷").assertIsDisplayed()
        composeTestRule.onNodeWithText("確認全額沖銷").performClick()

        assertEquals(1200.0, settledAmountResult, 0.01)
        assertTrue(settledReceivingAccount.isNotBlank())
    }
}
