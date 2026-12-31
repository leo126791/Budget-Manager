package com.example.debit.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class DebitRepository(
    private val transactionDao: TransactionDao,
    private val budgetDao: BudgetDao,
    private val subscriptionDao: SubscriptionDao,
    private val savingsGoalDao: SavingsGoalDao,
    private val database: AppDatabase? = null,
    private val transactionRunnerOverride: (suspend (suspend () -> Unit) -> Unit)? = null
) {
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    val globalBudget: Flow<Budget?> = budgetDao.getGlobalTotalBudget()
    val allBudgets: Flow<List<Budget>> = budgetDao.getAllBudgets()
    val allSubscriptions: Flow<List<Subscription>> = subscriptionDao.getAllSubscriptions()
    val allSavingsGoals: Flow<List<SavingsGoal>> = savingsGoalDao.getAllSavingsGoals()

    suspend fun runInTransaction(block: suspend () -> Unit) {
        when {
            transactionRunnerOverride != null -> transactionRunnerOverride.invoke(block)
            database != null -> database.withTransaction { block() }
            else -> block()
        }
    }

    fun getBudgetsForMonth(yearMonth: String): Flow<List<Budget>> {
        return budgetDao.getBudgetsByMonth(yearMonth)
    }

    suspend fun addTransaction(transaction: Transaction): Long {
        return transactionDao.insertTransaction(transaction)
    }

    suspend fun updateTransaction(transaction: Transaction) {
        transactionDao.updateTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.deleteTransaction(transaction)
    }

    suspend fun deleteAllTransactions() {
        transactionDao.deleteAllTransactions()
    }

    suspend fun setBudget(budget: Budget) {
        budgetDao.insertOrUpdateBudget(budget)
    }

    suspend fun deleteBudget(budget: Budget) {
        budgetDao.deleteBudget(budget)
    }

    suspend fun deleteAllBudgets() {
        budgetDao.deleteAllBudgets()
    }

    suspend fun getRecentTransactions(startTime: Long, endTime: Long): List<Transaction> {
        return transactionDao.getRecentTransactions(startTime, endTime)
    }

    suspend fun getSubscriptionsSnapshot(): List<Subscription> {
        return subscriptionDao.getAllSubscriptionsOnce()
    }

    suspend fun addSubscription(subscription: Subscription): Long {
        return subscriptionDao.insertSubscription(subscription)
    }

    suspend fun updateSubscription(subscription: Subscription) {
        subscriptionDao.updateSubscription(subscription)
    }

    suspend fun deleteSubscription(subscription: Subscription) {
        subscriptionDao.deleteSubscription(subscription)
    }

    suspend fun deleteAllSubscriptions() {
        subscriptionDao.deleteAllSubscriptions()
    }

    suspend fun addSavingsGoal(savingsGoal: SavingsGoal) {
        savingsGoalDao.insertSavingsGoal(savingsGoal)
    }

    suspend fun updateSavingsGoal(savingsGoal: SavingsGoal) {
        savingsGoalDao.updateSavingsGoal(savingsGoal)
    }

    suspend fun deleteSavingsGoal(savingsGoal: SavingsGoal) {
        savingsGoalDao.deleteSavingsGoal(savingsGoal)
    }

    suspend fun deleteAllSavingsGoals() {
        savingsGoalDao.deleteAllSavingsGoals()
    }
}
