package com.example.debit.data

import kotlin.math.abs

enum class AccountKind {
    CASH,
    BANK,
    CREDIT_CARD,
    E_WALLET,
    INVESTMENT,
    OTHER
}

data class AccountConfig(
    val name: String,
    val initialBalance: Double = 0.0,
    val includeInNetWorth: Boolean = true,
    val kind: AccountKind = AccountCalculator.inferAccountKind(name)
)

data class AccountBalanceSummary(
    val name: String,
    val kind: AccountKind,
    val initialBalance: Double,
    val totalIncome: Double,
    val totalExpense: Double,
    val transferIn: Double,
    val transferOut: Double,
    val includeInNetWorth: Boolean,
    val transactionCount: Int,
    val isConfigured: Boolean
) {
    val netTransactionFlow: Double
        get() = totalIncome + transferIn - totalExpense - transferOut

    val currentBalance: Double
        get() = initialBalance + netTransactionFlow

    val totalInflow: Double
        get() = totalIncome + transferIn

    val totalOutflow: Double
        get() = totalExpense + transferOut
}

data class NetWorthSummary(
    val netWorth: Double = 0.0,
    val totalAssets: Double = 0.0,
    val totalLiabilities: Double = 0.0,
    val pendingReceivables: Double = 0.0,
    val settledReceivables: Double = 0.0,
    val pendingReceivableCount: Int = 0,
    val accounts: List<AccountBalanceSummary> = emptyList()
)

object AccountCalculator {

    fun inferAccountKind(name: String): AccountKind {
        val lower = name.lowercase()
        return when {
            name.contains("現金") || name.contains("錢包") || lower.contains("cash") -> AccountKind.CASH
            name.contains("信用") || name.contains("卡") || lower.contains("card") || lower.contains("visa") || lower.contains("master") -> {
                if (name.contains("LINE Pay") || name.contains("街口") || name.contains("悠遊") || name.contains("電子支付")) {
                    AccountKind.E_WALLET
                } else {
                    AccountKind.CREDIT_CARD
                }
            }
            name.contains("Pay") || lower.contains("pay") || name.contains("支付") || name.contains("街口") || name.contains("悠遊") || name.contains("一卡通") -> AccountKind.E_WALLET
            name.contains("銀行") || name.contains("郵局") || lower.contains("bank") || name.contains("Richart") || name.contains("網銀") -> AccountKind.BANK
            name.contains("證券") || name.contains("投資") || name.contains("交割") || name.contains("股票") || lower.contains("invest") -> AccountKind.INVESTMENT
            else -> AccountKind.BANK
        }
    }

    fun extractTransferTargetAccount(note: String, knownAccounts: Set<String> = emptySet()): String? {
        val cleaned = note.removePrefix("[轉帳] ").removePrefix("[轉帳]").trim()
        if (!cleaned.contains(" ➔ ")) return null
        val candidate = cleaned
            .substringAfter(" ➔ ")
            .substringBefore(" • ")
            .trim()
        if (candidate.isBlank()) return null
        if (knownAccounts.isNotEmpty() && candidate !in knownAccounts && candidate.contains(" (")) {
            val beforeParen = candidate.substringBefore(" (").trim()
            if (beforeParen in knownAccounts) return beforeParen
        }
        return candidate
    }

    fun isTransferTransaction(tx: Transaction): Boolean {
        return tx.type == TransactionType.TRANSFER || tx.note.startsWith("[轉帳]")
    }

    fun involvesAccount(tx: Transaction, accountName: String): Boolean {
        val fromAcc = tx.accountName.ifBlank { "現金" }
        if (fromAcc == accountName) return true
        if (isTransferTransaction(tx)) {
            val toAcc = extractTransferTargetAccount(tx.note, setOf(accountName))
            if (toAcc == accountName) return true
        }
        return false
    }

    fun calculateNetWorthSummary(
        transactions: List<Transaction>,
        configs: List<AccountConfig>
    ): NetWorthSummary {
        val configMap = configs.associateBy { it.name }
        val knownAccountNames = buildSet {
            configs.forEach { add(it.name) }
            transactions.forEach { tx ->
                val acc = tx.accountName.trim().ifBlank { "現金" }
                add(acc)
            }
        }

        data class MutableStats(
            var income: Double = 0.0,
            var expense: Double = 0.0,
            var transferIn: Double = 0.0,
            var transferOut: Double = 0.0,
            var txCount: Int = 0
        )

        val statsMap = linkedMapOf<String, MutableStats>()
        // Preserve user-configured order first
        configs.forEach { cfg ->
            statsMap.getOrPut(cfg.name) { MutableStats() }
        }

        var pendingReceivablesTotal = 0.0
        var settledReceivablesTotal = 0.0
        var pendingCount = 0

        for (tx in transactions) {
            val fromAcc = tx.accountName.trim().ifBlank { "現金" }
            if (isTransferTransaction(tx)) {
                val fromStats = statsMap.getOrPut(fromAcc) { MutableStats() }
                fromStats.transferOut += tx.amount
                fromStats.txCount += 1

                val toAcc = extractTransferTargetAccount(tx.note, knownAccountNames)
                if (toAcc != null && toAcc != fromAcc) {
                    val toStats = statsMap.getOrPut(toAcc) { MutableStats() }
                    toStats.transferIn += tx.amount
                    toStats.txCount += 1
                } else if (toAcc == fromAcc) {
                    // Self-transfer cancels out
                    fromStats.transferIn += tx.amount
                }
            } else {
                val stats = statsMap.getOrPut(fromAcc) { MutableStats() }
                when (tx.type) {
                    TransactionType.INCOME -> {
                        stats.income += tx.amount
                        stats.txCount += 1
                    }
                    TransactionType.EXPENSE -> {
                        stats.expense += tx.amount
                        stats.txCount += 1
                        if (tx.hasSplitBill) {
                            val rem = tx.remainingReceivable
                            val settled = tx.reimbursedAmount.coerceIn(0.0, tx.receivableAmount)
                            pendingReceivablesTotal += rem
                            settledReceivablesTotal += settled
                            if (rem > 0.005) {
                                pendingCount += 1
                            }
                        }
                    }
                    TransactionType.TRANSFER -> {
                        // Handled above in isTransferTransaction
                    }
                }
            }
        }

        val summaries = statsMap.map { (accName, stats) ->
            val cfg = configMap[accName]
            AccountBalanceSummary(
                name = accName,
                kind = cfg?.kind ?: inferAccountKind(accName),
                initialBalance = cfg?.initialBalance ?: 0.0,
                totalIncome = stats.income,
                totalExpense = stats.expense,
                transferIn = stats.transferIn,
                transferOut = stats.transferOut,
                includeInNetWorth = cfg?.includeInNetWorth ?: true,
                transactionCount = stats.txCount,
                isConfigured = cfg != null
            )
        }

        var assets = 0.0
        var liabilities = 0.0
        var net = 0.0

        for (item in summaries) {
            if (item.includeInNetWorth) {
                val bal = item.currentBalance
                net += bal
                if (bal >= 0.0) {
                    assets += bal
                } else {
                    liabilities += abs(bal)
                }
            }
        }

        // 應收代墊款屬於待收回債權資產（收回後會轉入銀行/現金帳戶，淨資產守恆不波動）
        if (pendingReceivablesTotal > 0.0) {
            assets += pendingReceivablesTotal
            net += pendingReceivablesTotal
        }

        return NetWorthSummary(
            netWorth = net,
            totalAssets = assets,
            totalLiabilities = liabilities,
            pendingReceivables = pendingReceivablesTotal,
            settledReceivables = settledReceivablesTotal,
            pendingReceivableCount = pendingCount,
            accounts = summaries
        )
    }
}
