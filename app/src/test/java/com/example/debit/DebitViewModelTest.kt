package com.example.debit

import com.example.debit.data.AccountCalculator
import com.example.debit.data.AccountConfig
import com.example.debit.data.AccountKind
import com.example.debit.data.AppLanguage
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import com.example.debit.ui.DebitUiState
import com.example.debit.ui.screens.groupTransactionsByDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DebitViewModelTest {

    @Test
    fun testBudgetCalculations_NormalState() {
        val state = DebitUiState(
            currentYearMonth = "2026-09",
            totalExpense = 5000.0,
            totalBudgetLimit = 10000.0
        )

        assertEquals(5000.0, state.remainingBudget, 0.01)
        assertEquals(0.5f, state.totalBudgetProgress, 0.01f)
        assertFalse(state.isOverBudget)
        assertFalse(state.isNearBudgetLimit)
    }

    @Test
    fun testBudgetCalculations_NearLimitState() {
        val state = DebitUiState(
            currentYearMonth = "2026-09",
            totalExpense = 8500.0,
            totalBudgetLimit = 10000.0
        )

        assertEquals(1500.0, state.remainingBudget, 0.01)
        assertEquals(0.85f, state.totalBudgetProgress, 0.01f)
        assertFalse(state.isOverBudget)
        assertTrue(state.isNearBudgetLimit)
    }

    @Test
    fun testBudgetCalculations_OverBudgetState() {
        val state = DebitUiState(
            currentYearMonth = "2026-09",
            totalExpense = 12000.0,
            totalBudgetLimit = 10000.0
        )

        assertEquals(-2000.0, state.remainingBudget, 0.01)
        assertEquals(1.0f, state.totalBudgetProgress, 0.01f)
        assertTrue(state.isOverBudget)
        assertFalse(state.isNearBudgetLimit)
    }

    @Test
    fun testGroupTransactionsByDate_ExcludesBudgetIgnoredAndTransfer() {
        val testTime = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 15, 12, 0, 0)
        }.timeInMillis

        val transactions = listOf(
            Transaction(
                id = 1,
                amount = 300.0,
                category = "餐飲",
                type = TransactionType.EXPENSE,
                date = testTime,
                deductFromPool = false
            ),
            Transaction(
                id = 2,
                amount = 1500.0,
                category = "購物",
                type = TransactionType.EXPENSE,
                date = testTime,
                deductFromPool = true // 不計入預算
            ),
            Transaction(
                id = 3,
                amount = 5000.0,
                category = "轉帳",
                type = TransactionType.TRANSFER,
                date = testTime,
                note = "現金 ➔ 銀行帳戶"
            ),
            Transaction(
                id = 4,
                amount = 100.0,
                category = "零用錢",
                type = TransactionType.INCOME,
                date = testTime
            )
        )

        val grouped = groupTransactionsByDate(transactions, AppLanguage.ZH)
        assertEquals(1, grouped.size)
        // 300 (normal expense) + 0 (excluded expense) + 0 (transfer) - 100 (income) = 200.0
        assertEquals(200.0, grouped.first().totalDailyExpense, 0.01)
        assertEquals(4, grouped.first().transactions.size)
    }

    @Test
    fun testAccountCalculator_ZeroPresetsWhenEmpty() {
        val summary = AccountCalculator.calculateNetWorthSummary(
            transactions = emptyList(),
            configs = emptyList()
        )
        assertEquals(0.0, summary.netWorth, 0.01)
        assertEquals(0.0, summary.totalAssets, 0.01)
        assertEquals(0.0, summary.totalLiabilities, 0.01)
        assertTrue(summary.accounts.isEmpty())
    }

    @Test
    fun testAccountCalculator_BalancesTransfersLiabilitiesAndExclusions() {
        val configs = listOf(
            AccountConfig(name = "銀行帳戶", initialBalance = 50000.0, kind = AccountKind.BANK, includeInNetWorth = true),
            AccountConfig(name = "現金", initialBalance = 2000.0, kind = AccountKind.CASH, includeInNetWorth = true),
            AccountConfig(name = "信用卡", initialBalance = 0.0, kind = AccountKind.CREDIT_CARD, includeInNetWorth = true),
            AccountConfig(name = "代管公費", initialBalance = 10000.0, kind = AccountKind.BANK, includeInNetWorth = false)
        )

        val txs = listOf(
            // 1. Salary income +40,000 into 銀行帳戶 -> 90,000
            Transaction(id = 1, amount = 40000.0, category = "薪資", type = TransactionType.INCOME, accountName = "銀行帳戶"),
            // 2. ATM withdrawal transfer 5,000 from 銀行帳戶 to 現金 -> 銀行帳戶 85,000, 現金 7,000 (Net worth unchanged!)
            Transaction(id = 2, amount = 5000.0, category = "轉帳", type = TransactionType.TRANSFER, accountName = "銀行帳戶", note = "銀行帳戶 ➔ 現金 • ATM提款"),
            // 3. Lunch cash expense -200 -> 現金 6,800
            Transaction(id = 3, amount = 200.0, category = "餐飲", type = TransactionType.EXPENSE, accountName = "現金"),
            // 4. Credit card shopping -12,000 (excluded from budget pool, STILL deducts from credit card balance!) -> 信用卡 -12,000
            Transaction(id = 4, amount = 12000.0, category = "購物", type = TransactionType.EXPENSE, accountName = "信用卡", deductFromPool = true),
            // 5. Pay part of credit card bill 4,000 from 銀行帳戶 (with legacy paren note) -> 銀行帳戶 81,000, 信用卡 -8,000
            Transaction(id = 5, amount = 4000.0, category = "轉帳", type = TransactionType.TRANSFER, accountName = "銀行帳戶", note = "銀行帳戶 ➔ 信用卡 (自動扣繳)")
        )

        val summary = AccountCalculator.calculateNetWorthSummary(txs, configs)

        val byName = summary.accounts.associateBy { it.name }
        assertEquals(81000.0, byName.getValue("銀行帳戶").currentBalance, 0.01)
        assertEquals(6800.0, byName.getValue("現金").currentBalance, 0.01)
        assertEquals(-8000.0, byName.getValue("信用卡").currentBalance, 0.01)
        assertEquals(10000.0, byName.getValue("代管公費").currentBalance, 0.01)

        // Included assets: 81,000 + 6,800 = 87,800 (代管公費 excluded)
        assertEquals(87800.0, summary.totalAssets, 0.01)
        // Included liabilities: |-8,000| = 8,000
        assertEquals(8000.0, summary.totalLiabilities, 0.01)
        // Net worth: 87,800 - 8,000 = 79,800
        assertEquals(79800.0, summary.netWorth, 0.01)
    }

    @Test
    fun testSplitBill_PersonalExpenseNetWorthConservationAndSettlement() {
        // Verify AA mode helper math: $2,000 split 4 ways -> others owe $1,500, own share $500
        val aaReceivable = com.example.debit.ui.dialogs.computeReceivableByMode(
            totalAmount = 2000.0,
            mode = com.example.debit.ui.dialogs.SplitBillMode.EQUAL_SPLIT,
            headcount = 4,
            customReceivable = 0.0
        )
        assertEquals(1500.0, aaReceivable, 0.01)

        val configs = listOf(
            AccountConfig(name = "銀行帳戶", initialBalance = 10000.0, kind = AccountKind.BANK, includeInNetWorth = true),
            AccountConfig(name = "LINE Pay (中信)", initialBalance = 0.0, kind = AccountKind.E_WALLET, includeInNetWorth = true),
            AccountConfig(name = "信用卡", initialBalance = 0.0, kind = AccountKind.CREDIT_CARD, includeInNetWorth = true)
        )

        val dinnerTime = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 20, 19, 30, 0)
        }.timeInMillis

        // Step 1: Swipe credit card $2,000 for 4-person dinner (own $500, friends owe $1,500)
        val dinnerTx = Transaction(
            id = 10L,
            amount = 2000.0,
            category = "餐飲",
            type = TransactionType.EXPENSE,
            date = dinnerTime,
            accountName = "信用卡",
            receivableAmount = 1500.0,
            reimbursedAmount = 0.0,
            splitCounterparty = "阿明、小美"
        )

        assertEquals(500.0, dinnerTx.personalExpenseAmount, 0.01)
        assertEquals(1500.0, dinnerTx.remainingReceivable, 0.01)
        assertFalse(dinnerTx.isSplitSettled)

        val summaryBeforeSettle = AccountCalculator.calculateNetWorthSummary(listOf(dinnerTx), configs)
        assertEquals(-2000.0, summaryBeforeSettle.accounts.first { it.name == "信用卡" }.currentBalance, 0.01)
        assertEquals(1500.0, summaryBeforeSettle.pendingReceivables, 0.01)
        assertEquals(1, summaryBeforeSettle.pendingReceivableCount)
        // Net worth conserved: Bank 10,000 - Card 2,000 + Pending Receivable 1,500 = 9,500 (only -$500 own meal!)
        assertEquals(9500.0, summaryBeforeSettle.netWorth, 0.01)

        // Step 2: Friends transfer $1,500 back via LINE Pay -> settle reimbursement!
        val settledDinnerTx = dinnerTx.copy(reimbursedAmount = 1500.0)
        val settlementInflowTx = Transaction(
            id = 11L,
            amount = 1500.0,
            category = "代墊回款",
            type = TransactionType.INCOME,
            date = dinnerTime + 3600_000L,
            note = "沖銷代墊 (阿明、小美)：餐飲",
            deductFromPool = true,
            accountName = "LINE Pay (中信)",
            splitCounterparty = "阿明、小美",
            reimbursementTargetId = 10L
        )

        assertTrue(settledDinnerTx.isSplitSettled)
        assertEquals(0.0, settledDinnerTx.remainingReceivable, 0.01)
        assertTrue(settlementInflowTx.isReimbursementIncome)

        val summaryAfterSettle = AccountCalculator.calculateNetWorthSummary(
            listOf(settledDinnerTx, settlementInflowTx),
            configs
        )
        assertEquals(1500.0, summaryAfterSettle.accounts.first { it.name == "LINE Pay (中信)" }.currentBalance, 0.01)
        assertEquals(0.0, summaryAfterSettle.pendingReceivables, 0.01)
        assertEquals(1500.0, summaryAfterSettle.settledReceivables, 0.01)
        // Net worth remains exact 9,500 when receivable converts to liquid account balance!
        assertEquals(9500.0, summaryAfterSettle.netWorth, 0.01)

        // Daily expense group subtotal only counts the $500 personal share (and ignores reimbursement inflow)
        val grouped = groupTransactionsByDate(listOf(settledDinnerTx, settlementInflowTx), AppLanguage.ZH)
        assertEquals(500.0, grouped.first().totalDailyExpense, 0.01)
    }
}
