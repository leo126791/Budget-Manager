package com.example.debit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
import com.example.debit.ui.components.ExpenseTrendLineChartCard
import com.example.debit.ui.dialogs.AddTransactionDialog
import com.example.debit.ui.screens.EmptyTransactionsCard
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
            savingsGoalDao = inMemoryDb.savingsGoalDao(),
            database = inMemoryDb
        )
    }

    @After
    fun tearDown() {
        inMemoryDb.close()
    }

    @Test
    fun testRoomDatabaseAndRepositoryAllEntities() = runBlocking {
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

        repository.setBudget(Budget(category = "TOTAL", amountLimit = 18000.0, yearMonth = "GLOBAL"))
        repository.setBudget(Budget(category = "餐飲", amountLimit = 6000.0, yearMonth = "2026-11"))
        val globalBudget = repository.globalBudget.first()
        assertNotNull(globalBudget)
        assertEquals(18000.0, globalBudget!!.amountLimit, 0.01)

        repository.addSavingsGoal(SavingsGoal(title = "緊急預備金", targetAmount = 100000.0, currentAmount = 20000.0))
        val goal = repository.allSavingsGoals.first().first()
        repository.updateSavingsGoal(goal.copy(currentAmount = goal.currentAmount + 5000.0))
        val updatedGoal = repository.allSavingsGoals.first().first()
        assertEquals(25000.0, updatedGoal.currentAmount, 0.01)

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
    fun testV122AddTransactionDialogAndEmptyCardUI() {
        var submittedAmount = 0.0
        var submittedType: TransactionType? = null

        composeTestRule.setContent {
            DebitTheme(darkTheme = true) {
                AddTransactionDialog(
                    language = AppLanguage.ZH,
                    initialTransaction = null,
                    isMultiAccountEnabled = true,
                    isIncomeTrackingEnabled = true,
                    onDismissRequest = {},
                    onConfirm = { amount, _, _, _, _, _, _, type ->
                        submittedAmount = amount
                        submittedType = type
                    }
                )
            }
        }

        composeTestRule.onNodeWithText("消費金額 ($)").performTextInput("200")
        composeTestRule.onNodeWithText("儲存紀錄").performClick()

        assertEquals(200.0, submittedAmount, 0.01)
        assertEquals(TransactionType.EXPENSE, submittedType)
    }

    @Test
    fun testMonthlyTrendChartAcrossSixMonthsUI() {
        val calOct = Calendar.getInstance().apply { set(2026, Calendar.OCTOBER, 12, 10, 0, 0) }
        val calNov = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 18, 10, 0, 0) }

        val multiMonthTxs = listOf(
            Transaction(id = 1, amount = 8500.0, category = "居住", type = TransactionType.EXPENSE, date = calOct.timeInMillis),
            Transaction(id = 2, amount = 3200.0, category = "餐飲", type = TransactionType.EXPENSE, date = calNov.timeInMillis)
        )

        composeTestRule.setContent {
            DebitTheme(darkTheme = true) {
                ExpenseTrendLineChartCard(
                    transactions = multiMonthTxs,
                    language = AppLanguage.ZH,
                    selectedYearMonth = "2026-11"
                )
            }
        }

        composeTestRule.onNodeWithText("最高支出: $3,200 (18日)").assertIsDisplayed()
        composeTestRule.onNodeWithText("月趨勢").performClick()
        composeTestRule.onNodeWithText("最高支出: $8,500 (10月)").assertIsDisplayed()
    }

    @Test
    fun testSplitBillAndReimbursementDatabaseAndBackupPreserved() {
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

        val summary = AccountCalculator.calculateNetWorthSummary(
            transactions = listOf(splitTx),
            configs = listOf(AccountConfig(name = "信用卡", initialBalance = 0.0, kind = AccountKind.CREDIT_CARD))
        )
        assertEquals(1200.0, summary.pendingReceivables, 0.01)

        var emptyClicked = false
        composeTestRule.setContent {
            DebitTheme(darkTheme = true) {
                EmptyTransactionsCard(
                    language = AppLanguage.ZH,
                    onAddClick = { emptyClicked = true }
                )
            }
        }
        composeTestRule.onNodeWithText("今天尚未記帳呢").assertIsDisplayed()
        composeTestRule.onNodeWithText("開始第一筆記帳").performClick()
        assertTrue(emptyClicked)
    }
}
