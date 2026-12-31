package com.example.debit

import com.example.debit.data.Budget
import com.example.debit.data.BudgetDao
import com.example.debit.data.DebitRepository
import com.example.debit.data.SavingsGoal
import com.example.debit.data.SavingsGoalDao
import com.example.debit.data.Subscription
import com.example.debit.data.SubscriptionDao
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionDao
import com.example.debit.data.TransactionType
import com.example.debit.ui.utils.BackupUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Simulates SQLite + Room AUTOINCREMENT and OnConflictStrategy.REPLACE semantics:
 * - autoIncrementSequence never resets on deleteAllTransactions() (like sqlite_sequence)
 * - inserting with id == 0 allocates ++autoIncrementSequence
 * - inserting with id > 0 replaces any existing row with that id (OnConflictStrategy.REPLACE)
 */
internal class FakeSqliteTransactionDao(initialSequence: Long = 0L) : TransactionDao {
    private var autoIncrementSequence = initialSequence
    private val rows = linkedMapOf<Long, Transaction>()
    private val state = MutableStateFlow<List<Transaction>>(emptyList())

    private fun emitSnapshot() {
        state.value = rows.values.sortedByDescending { it.date }
    }

    override fun getAllTransactions(): Flow<List<Transaction>> = state

    override fun getTransactionsByDateRange(startTime: Long, endTime: Long): Flow<List<Transaction>> {
        return state.map { list -> list.filter { it.date in startTime..endTime } }
    }

    override suspend fun getRecentTransactions(startTime: Long, endTime: Long): List<Transaction> {
        return rows.values.filter { it.date in startTime..endTime }
    }

    override suspend fun insertTransaction(transaction: Transaction): Long {
        val assignedId = if (transaction.id == 0L) {
            ++autoIncrementSequence
        } else {
            if (transaction.id > autoIncrementSequence) {
                autoIncrementSequence = transaction.id
            }
            transaction.id
        }
        rows[assignedId] = transaction.copy(id = assignedId)
        emitSnapshot()
        return assignedId
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        if (rows.containsKey(transaction.id)) {
            rows[transaction.id] = transaction
            emitSnapshot()
        }
    }

    override suspend fun deleteTransaction(transaction: Transaction) {
        rows.remove(transaction.id)
        emitSnapshot()
    }

    override suspend fun deleteAllTransactions() {
        rows.clear()
        emitSnapshot()
    }
}

internal class EmptyBudgetDao : BudgetDao {
    private val flow = MutableStateFlow<List<Budget>>(emptyList())
    override fun getBudgetsByMonth(yearMonth: String): Flow<List<Budget>> = flow
    override fun getGlobalTotalBudget(): Flow<Budget?> = MutableStateFlow(null)
    override fun getAllBudgets(): Flow<List<Budget>> = flow
    override suspend fun insertOrUpdateBudget(budget: Budget) {}
    override suspend fun deleteBudget(budget: Budget) {}
    override suspend fun deleteAllBudgets() {}
}

internal class EmptySubscriptionDao : SubscriptionDao {
    private val flow = MutableStateFlow<List<Subscription>>(emptyList())
    override fun getAllSubscriptions(): Flow<List<Subscription>> = flow
    override suspend fun getAllSubscriptionsOnce(): List<Subscription> = emptyList()
    override suspend fun insertSubscription(subscription: Subscription): Long = 1L
    override suspend fun updateSubscription(subscription: Subscription) {}
    override suspend fun deleteSubscription(subscription: Subscription) {}
    override suspend fun deleteAllSubscriptions() {}
}

internal class EmptySavingsGoalDao : SavingsGoalDao {
    private val flow = MutableStateFlow<List<SavingsGoal>>(emptyList())
    override fun getAllSavingsGoals(): Flow<List<SavingsGoal>> = flow
    override suspend fun insertSavingsGoal(savingsGoal: SavingsGoal) {}
    override suspend fun updateSavingsGoal(savingsGoal: SavingsGoal) {}
    override suspend fun deleteSavingsGoal(savingsGoal: SavingsGoal) {}
    override suspend fun deleteAllSavingsGoals() {}
}

class BackupRestoreReimbursementTest {

    private fun createRepository(initialSequence: Long = 0L): DebitRepository {
        return DebitRepository(
            transactionDao = FakeSqliteTransactionDao(initialSequence),
            budgetDao = EmptyBudgetDao(),
            subscriptionDao = EmptySubscriptionDao(),
            savingsGoalDao = EmptySavingsGoalDao()
        )
    }

    @Test
    fun createBackupJson_bumpsVersionTo3AndSerializesTransactionId() {
        val parent = Transaction(
            id = 10L,
            amount = 2000.0,
            category = "餐飲",
            type = TransactionType.EXPENSE,
            date = 1_730_000_000_000L,
            note = "聚餐",
            accountName = "信用卡",
            receivableAmount = 1500.0,
            reimbursedAmount = 1500.0,
            splitCounterparty = "阿明"
        )
        val child = Transaction(
            id = 11L,
            amount = 1500.0,
            category = "代墊回款",
            type = TransactionType.INCOME,
            date = 1_730_003_600_000L,
            note = "沖銷代墊 (阿明)：餐飲",
            deductFromPool = true,
            accountName = "LINE Pay",
            splitCounterparty = "阿明",
            reimbursementTargetId = 10L
        )

        val json = BackupUtils.createBackupJson(
            transactions = listOf(child, parent),
            budgets = emptyList()
        )
        val root = JSONObject(json)
        assertEquals(3, root.getInt("version"))

        val parsed = BackupUtils.parseFullBackup(json)
        assertEquals(3, parsed.version)
        assertEquals(11L, parsed.transactions[0].id)
        assertEquals(10L, parsed.transactions[0].reimbursementTargetId)
        assertEquals(10L, parsed.transactions[1].id)
    }

    @Test
    fun overwriteRestore_maintainsReimbursementLinkWhenSqliteAssignsNewIdsAndChildAppearsBeforeParent() {
        runTest {
        val repository = createRepository(initialSequence = 50L)
        // Pre-populate unrelated row so sqlite_sequence is already > 50
        repository.addTransaction(
            Transaction(amount = 80.0, category = "餐飲", note = "舊資料", date = 1_700_000_000_000L)
        )

        // Room exports ORDER BY date DESC -> child reimbursements appear BEFORE parent split expense!
        val parentInBackup = Transaction(
            id = 10L,
            amount = 2400.0,
            category = "餐飲",
            type = TransactionType.EXPENSE,
            date = 1_731_000_000_000L,
            note = "火鍋代墊",
            accountName = "信用卡",
            receivableAmount = 1800.0,
            reimbursedAmount = 1800.0,
            splitCounterparty = "小美、阿傑"
        )
        val child1InBackup = Transaction(
            id = 12L,
            amount = 900.0,
            category = "代墊回款",
            type = TransactionType.INCOME,
            date = 1_731_010_000_000L,
            note = "沖銷代墊 (小美)",
            deductFromPool = true,
            accountName = "現金",
            reimbursementTargetId = 10L
        )
        val child2InBackup = Transaction(
            id = 15L,
            amount = 900.0,
            category = "代墊回款",
            type = TransactionType.INCOME,
            date = 1_731_020_000_000L,
            note = "沖銷代墊 (阿傑)",
            deductFromPool = true,
            accountName = "銀行帳戶",
            reimbursementTargetId = 10L
        )

        val backupJson = BackupUtils.createBackupJson(
            transactions = listOf(child2InBackup, child1InBackup, parentInBackup),
            budgets = emptyList()
        )
        val parsed = BackupUtils.parseFullBackup(backupJson)

        val restoredCount = BackupUtils.restoreTransactions(
            backupTransactions = parsed.transactions,
            backupVersion = parsed.version,
            overwrite = true,
            existingLocalTransactions = repository.allTransactions.first(),
            deleteAllTransactions = { repository.deleteAllTransactions() },
            insertTransaction = { repository.addTransaction(it) },
            updateTransaction = { repository.updateTransaction(it) }
        )

        assertEquals(3, restoredCount)
        val allRestored = repository.allTransactions.first()
        assertEquals(3, allRestored.size)

        val newParent = allRestored.single { it.type == TransactionType.EXPENSE }
        val newChildren = allRestored.filter { it.type == TransactionType.INCOME }
        assertEquals(2, newChildren.size)
        // New parent ID must be > 50 (not 10), and both children must point to newParent.id
        assertEquals(true, newParent.id > 50L)
            newChildren.forEach { child ->
                assertEquals(newParent.id, child.reimbursementTargetId)
            }
        }
    }

    @Test
    fun mergeRestore_remapsOldIdsToNewIdsWithoutOverwritingExistingLocalRecordsWithSameIds() {
        runTest {
        val repository = createRepository(initialSequence = 9L)
        // Local DB ALREADY has records with id = 10 and id = 11!
        val localTx10Id = repository.addTransaction(
            Transaction(amount = 65.0, category = "餐飲", note = "本機早餐", date = 1_730_500_000_000L)
        )
        val localTx11Id = repository.addTransaction(
            Transaction(amount = 30.0, category = "交通", note = "本機捷運", date = 1_730_500_100_000L)
        )
        assertEquals(10L, localTx10Id)
        assertEquals(11L, localTx11Id)

        // Backup from another device ALSO uses id = 10 (parent) and id = 11 (child -> target 10)!
        val backupParent = Transaction(
            id = 10L,
            amount = 1600.0,
            category = "餐飲",
            type = TransactionType.EXPENSE,
            date = 1_732_000_000_000L,
            note = "跨裝置聚餐",
            accountName = "信用卡",
            receivableAmount = 800.0,
            reimbursedAmount = 800.0,
            splitCounterparty = "阿明"
        )
        val backupChild = Transaction(
            id = 11L,
            amount = 800.0,
            category = "代墊回款",
            type = TransactionType.INCOME,
            date = 1_732_005_000_000L,
            note = "沖銷代墊 (阿明)：餐飲",
            deductFromPool = true,
            accountName = "LINE Pay",
            splitCounterparty = "阿明",
            reimbursementTargetId = 10L
        )

        val backupJson = BackupUtils.createBackupJson(
            transactions = listOf(backupChild, backupParent),
            budgets = emptyList()
        )
        val parsed = BackupUtils.parseFullBackup(backupJson)

        val mergedCount = BackupUtils.restoreTransactions(
            backupTransactions = parsed.transactions,
            backupVersion = parsed.version,
            overwrite = false,
            existingLocalTransactions = repository.allTransactions.first(),
            deleteAllTransactions = { repository.deleteAllTransactions() },
            insertTransaction = { repository.addTransaction(it) },
            updateTransaction = { repository.updateTransaction(it) }
        )

        assertEquals(2, mergedCount)
        val all = repository.allTransactions.first()
        assertEquals(4, all.size)

        // Existing local records id = 10 and id = 11 MUST NOT be overwritten
        val stillLocal10 = all.find { it.id == 10L }
        val stillLocal11 = all.find { it.id == 11L }
        assertNotNull(stillLocal10)
        assertNotNull(stillLocal11)
        assertEquals("本機早餐", stillLocal10!!.note)
        assertEquals(65.0, stillLocal10.amount, 0.01)
        assertEquals("本機捷運", stillLocal11!!.note)
        assertEquals(30.0, stillLocal11.amount, 0.01)

        // Merged parent & child must have fresh IDs and valid mapped link
        val mergedParent = all.single { it.note == "跨裝置聚餐" }
        val mergedChild = all.single { it.note == "沖銷代墊 (阿明)：餐飲" }
        assertEquals(true, mergedParent.id > 11L)
        assertEquals(mergedParent.id, mergedChild.reimbursementTargetId)
        }
    }

    @Test
    fun legacyV2Backup_importsSuccessfullyWithoutGuessingOrKeepingStaleReimbursementTargetId() {
        runTest {
        val repository = createRepository(initialSequence = 9L)
        // Local DB happens to have a split bill at id = 10 that is UNRELATED to the legacy backup
        val unrelatedLocalSplitId = repository.addTransaction(
            Transaction(
                amount = 1000.0,
                category = "餐飲",
                type = TransactionType.EXPENSE,
                date = 1_729_000_000_000L,
                note = "本機另一筆代墊",
                receivableAmount = 500.0,
                reimbursedAmount = 0.0,
                splitCounterparty = "阿明"
            )
        )
        assertEquals(10L, unrelatedLocalSplitId)

        // Legacy version 2 backup JSON: NO "id" field on transactions, but child has "reimbursementTargetId": 10
        val legacyV2Json = """
            {
              "version": 2,
              "exportDate": 1732100000000,
              "transactions": [
                {
                  "amount": 500.0,
                  "category": "代墊回款",
                  "type": "INCOME",
                  "date": 1732100500000,
                  "note": "沖銷代墊 (阿明)：餐飲",
                  "locationName": "",
                  "deductFromPool": true,
                  "accountName": "現金",
                  "receivableAmount": 0.0,
                  "reimbursedAmount": 0.0,
                  "splitCounterparty": "阿明",
                  "reimbursementTargetId": 10
                },
                {
                  "amount": 1000.0,
                  "category": "餐飲",
                  "type": "EXPENSE",
                  "date": 1732100000000,
                  "note": "舊版備份聚餐",
                  "locationName": "",
                  "deductFromPool": false,
                  "accountName": "信用卡",
                  "receivableAmount": 500.0,
                  "reimbursedAmount": 500.0,
                  "splitCounterparty": "阿明"
                }
              ],
              "budgets": []
            }
        """.trimIndent()

        val parsed = BackupUtils.parseFullBackup(legacyV2Json)
        assertEquals(2, parsed.version)

        val importedCount = BackupUtils.restoreTransactions(
            backupTransactions = parsed.transactions,
            backupVersion = parsed.version,
            overwrite = false,
            existingLocalTransactions = repository.allTransactions.first(),
            deleteAllTransactions = { repository.deleteAllTransactions() },
            insertTransaction = { repository.addTransaction(it) },
            updateTransaction = { repository.updateTransaction(it) }
        )

        assertEquals(2, importedCount)
        val all = repository.allTransactions.first()
        assertEquals(3, all.size)

        val importedChild = all.single { it.date == 1_732_100_500_000L }
        // Must NOT point to local id = 10 and must NOT guess link to imported parent
        assertNull(importedChild.reimbursementTargetId)
        assertEquals(true, importedChild.isReimbursementIncome)
        }
    }

    @Test
    fun mergeRestore_linksImportedRepaymentsToExistingLocalExpense_andSyncsReimbursedAmountWithoutDoubleAccumulation() {
        runTest {
            val repository = createRepository(initialSequence = 20L)

            // 1. Local DB initially has an unpaid split-bill expense (id = 21, receivable = 1000, reimbursed = 0)
            val localParentId = repository.addTransaction(
                Transaction(
                    amount = 1500.0,
                    category = "餐飲",
                    type = TransactionType.EXPENSE,
                    date = 1_733_000_000_000L,
                    note = "聚餐分帳",
                    accountName = "信用卡",
                    receivableAmount = 1000.0,
                    reimbursedAmount = 0.0,
                    splitCounterparty = "小華、阿傑"
                )
            )
            assertEquals(21L, localParentId)

            // Backup #1 from another device has the same expense (old id = 77, reimbursed = 400) + repayment #1 (400 -> 77)
            val backupParentV1 = Transaction(
                id = 77L,
                amount = 1500.0,
                category = "餐飲",
                type = TransactionType.EXPENSE,
                date = 1_733_000_000_000L,
                note = "聚餐分帳",
                accountName = "信用卡",
                receivableAmount = 1000.0,
                reimbursedAmount = 400.0,
                splitCounterparty = "小華、阿傑"
            )
            val backupChild1 = Transaction(
                id = 78L,
                amount = 400.0,
                category = "代墊回款",
                type = TransactionType.INCOME,
                date = 1_733_005_000_000L,
                note = "沖銷代墊 (小華)",
                deductFromPool = true,
                accountName = "現金",
                splitCounterparty = "小華",
                reimbursementTargetId = 77L
            )

            val parsed1 = BackupUtils.parseFullBackup(
                BackupUtils.createBackupJson(listOf(backupChild1, backupParentV1), emptyList())
            )

            val mergedCount1 = BackupUtils.restoreTransactions(
                backupTransactions = parsed1.transactions,
                backupVersion = parsed1.version,
                overwrite = false,
                existingLocalTransactions = repository.allTransactions.first(),
                deleteAllTransactions = { repository.deleteAllTransactions() },
                insertTransaction = { repository.addTransaction(it) },
                updateTransaction = { repository.updateTransaction(it) }
            )

            assertEquals(1, mergedCount1)
            val afterFirstMerge = repository.allTransactions.first()
            val localParentAfter1 = afterFirstMerge.single { it.id == localParentId }
            val importedChild1 = afterFirstMerge.single { it.note == "沖銷代墊 (小華)" }
            assertEquals(localParentId, importedChild1.reimbursementTargetId)
            assertEquals(400.0, localParentAfter1.reimbursedAmount, 0.01)

            // 2. Re-merging the EXACT SAME backup again must NOT double-accumulate reimbursedAmount
            val mergedCountRepeat = BackupUtils.restoreTransactions(
                backupTransactions = parsed1.transactions,
                backupVersion = parsed1.version,
                overwrite = false,
                existingLocalTransactions = repository.allTransactions.first(),
                deleteAllTransactions = { repository.deleteAllTransactions() },
                insertTransaction = { repository.addTransaction(it) },
                updateTransaction = { repository.updateTransaction(it) }
            )
            assertEquals(0, mergedCountRepeat)
            assertEquals(
                400.0,
                repository.allTransactions.first().single { it.id == localParentId }.reimbursedAmount,
                0.01
            )

            // 3. Local device records a local partial repayment ($250 -> total local reimbursed = $650);
            //    Meanwhile Backup #2 contains child1 ($400, already on local) + brand-new child3 ($350)
            repository.addTransaction(
                Transaction(
                    amount = 250.0,
                    category = "代墊回款",
                    type = TransactionType.INCOME,
                    date = 1_733_010_000_000L,
                    note = "沖銷代墊 (阿傑部分1)",
                    deductFromPool = true,
                    accountName = "銀行帳戶",
                    reimbursementTargetId = localParentId
                )
            )
            repository.updateTransaction(localParentAfter1.copy(reimbursedAmount = 650.0))

            val backupParentV2 = backupParentV1.copy(reimbursedAmount = 750.0)
            val backupChild3 = Transaction(
                id = 79L,
                amount = 350.0,
                category = "代墊回款",
                type = TransactionType.INCOME,
                date = 1_733_020_000_000L,
                note = "沖銷代墊 (阿傑尾款)",
                deductFromPool = true,
                accountName = "LINE Pay",
                splitCounterparty = "阿傑",
                reimbursementTargetId = 77L
            )
            val parsed2 = BackupUtils.parseFullBackup(
                BackupUtils.createBackupJson(listOf(backupChild3, backupChild1, backupParentV2), emptyList())
            )

            val mergedCount2 = BackupUtils.restoreTransactions(
                backupTransactions = parsed2.transactions,
                backupVersion = parsed2.version,
                overwrite = false,
                existingLocalTransactions = repository.allTransactions.first(),
                deleteAllTransactions = { repository.deleteAllTransactions() },
                insertTransaction = { repository.addTransaction(it) },
                updateTransaction = { repository.updateTransaction(it) }
            )

            assertEquals(1, mergedCount2) // Only child3 is new
            val afterSecondMerge = repository.allTransactions.first()
            val importedChild3 = afterSecondMerge.single { it.note == "沖銷代墊 (阿傑尾款)" }
            val localParentFinal = afterSecondMerge.single { it.id == localParentId }
            assertEquals(localParentId, importedChild3.reimbursementTargetId)
            // 400 (child1, counted once) + 250 (local child2) + 350 (new child3) = 1000.0
            assertEquals(1000.0, localParentFinal.reimbursedAmount, 0.01)
            assertEquals(true, localParentFinal.isSplitSettled)
        }
    }

    @Test
    fun mergeRestore_relinksUnlinkedLocalChildWithoutDoublingAlreadyPopulatedReimbursedAmount() {
        runTest {
            val repository = createRepository(initialSequence = 30L)
            // Local DB had parent with reimbursedAmount = 500 already populated (e.g. from v2 restore) and unlinked child
            val localParentId = repository.addTransaction(
                Transaction(
                    amount = 1200.0,
                    category = "餐飲",
                    type = TransactionType.EXPENSE,
                    date = 1_733_500_000_000L,
                    note = "燒肉代墊",
                    accountName = "信用卡",
                    receivableAmount = 1000.0,
                    reimbursedAmount = 500.0,
                    splitCounterparty = "阿明"
                )
            )
            val localUnlinkedChildId = repository.addTransaction(
                Transaction(
                    amount = 500.0,
                    category = "代墊回款",
                    type = TransactionType.INCOME,
                    date = 1_733_505_000_000L,
                    note = "沖銷代墊 (阿明)",
                    deductFromPool = true,
                    accountName = "現金",
                    reimbursementTargetId = null
                )
            )

            val v3Backup = BackupUtils.parseFullBackup(
                BackupUtils.createBackupJson(
                    listOf(
                        Transaction(
                            id = 91L,
                            amount = 500.0,
                            category = "代墊回款",
                            type = TransactionType.INCOME,
                            date = 1_733_505_000_000L,
                            note = "沖銷代墊 (阿明)",
                            deductFromPool = true,
                            accountName = "現金",
                            reimbursementTargetId = 90L
                        ),
                        Transaction(
                            id = 90L,
                            amount = 1200.0,
                            category = "餐飲",
                            type = TransactionType.EXPENSE,
                            date = 1_733_500_000_000L,
                            note = "燒肉代墊",
                            accountName = "信用卡",
                            receivableAmount = 1000.0,
                            reimbursedAmount = 500.0,
                            splitCounterparty = "阿明"
                        )
                    ),
                    emptyList()
                )
            )

            val merged = BackupUtils.restoreTransactions(
                backupTransactions = v3Backup.transactions,
                backupVersion = v3Backup.version,
                overwrite = false,
                existingLocalTransactions = repository.allTransactions.first(),
                deleteAllTransactions = { repository.deleteAllTransactions() },
                insertTransaction = { repository.addTransaction(it) },
                updateTransaction = { repository.updateTransaction(it) }
            )

            assertEquals(0, merged)
            val all = repository.allTransactions.first()
            val relinkedChild = all.single { it.id == localUnlinkedChildId }
            val parent = all.single { it.id == localParentId }
            assertEquals(localParentId, relinkedChild.reimbursementTargetId)
            // Must stay 500.0, NOT double-accumulate to 1000.0!
            assertEquals(500.0, parent.reimbursedAmount, 0.01)
        }
    }

    @Test
    fun mergeRestore_doesNotGuessLinkWhenLocalParentHasConflictingReceivableOrDanglingTargetId() {
        runTest {
            val repository = createRepository(initialSequence = 20L)
            // Local parent has receivableAmount = 300 (conflicting split setup vs backup's receivableAmount = 500)
            val localParentId = repository.addTransaction(
                Transaction(
                    amount = 1000.0,
                    category = "餐飲",
                    type = TransactionType.EXPENSE,
                    date = 1_733_000_000_000L,
                    note = "聚餐分帳",
                    accountName = "信用卡",
                    receivableAmount = 300.0,
                    reimbursedAmount = 0.0,
                    splitCounterparty = "小華"
                )
            )

            val backupParent = Transaction(
                id = 77L,
                amount = 1000.0,
                category = "餐飲",
                type = TransactionType.EXPENSE,
                date = 1_733_000_000_000L,
                note = "聚餐分帳",
                accountName = "信用卡",
                receivableAmount = 500.0,
                reimbursedAmount = 500.0,
                splitCounterparty = "小華"
            )
            val backupChild = Transaction(
                id = 78L,
                amount = 500.0,
                category = "代墊回款",
                type = TransactionType.INCOME,
                date = 1_733_005_000_000L,
                note = "沖銷代墊 (小華)",
                deductFromPool = true,
                accountName = "現金",
                reimbursementTargetId = 77L
            )
            val danglingChild = Transaction(
                id = 79L,
                amount = 300.0,
                category = "代墊回款",
                type = TransactionType.INCOME,
                date = 1_733_009_000_000L,
                note = "孤兒回款",
                deductFromPool = true,
                accountName = "現金",
                reimbursementTargetId = 999L
            )

            val parsed = BackupUtils.parseFullBackup(
                BackupUtils.createBackupJson(listOf(danglingChild, backupChild, backupParent), emptyList())
            )

            val mergedCount = BackupUtils.restoreTransactions(
                backupTransactions = parsed.transactions,
                backupVersion = parsed.version,
                overwrite = false,
                existingLocalTransactions = repository.allTransactions.first(),
                deleteAllTransactions = { repository.deleteAllTransactions() },
                insertTransaction = { repository.addTransaction(it) },
                updateTransaction = { repository.updateTransaction(it) }
            )

            assertEquals(2, mergedCount)
            val all = repository.allTransactions.first()
            val stillLocalParent = all.single { it.id == localParentId }
            assertEquals(0.0, stillLocalParent.reimbursedAmount, 0.01)

            val importedChild1 = all.single { it.note == "沖銷代墊 (小華)" }
            val importedChild2 = all.single { it.note == "孤兒回款" }
            assertNull(importedChild1.reimbursementTargetId)
            assertNull(importedChild2.reimbursementTargetId)
        }
    }
}
