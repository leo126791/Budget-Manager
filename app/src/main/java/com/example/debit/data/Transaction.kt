package com.example.debit.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType {
    EXPENSE,
    INCOME,
    TRANSFER
}

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["date"]),
        Index(value = ["category"])
    ]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val category: String,
    val type: TransactionType = TransactionType.EXPENSE,
    val date: Long = System.currentTimeMillis(),
    val note: String = "",
    @ColumnInfo(defaultValue = "")
    val locationName: String = "",
    @ColumnInfo(defaultValue = "0")
    val deductFromPool: Boolean = false,
    @ColumnInfo(defaultValue = "現金")
    val accountName: String = "現金",
    @ColumnInfo(defaultValue = "0.0")
    val receivableAmount: Double = 0.0,
    @ColumnInfo(defaultValue = "0.0")
    val reimbursedAmount: Double = 0.0,
    @ColumnInfo(defaultValue = "")
    val splitCounterparty: String = "",
    @ColumnInfo(defaultValue = "NULL")
    val reimbursementTargetId: Long? = null
) {
    val hasSplitBill: Boolean
        get() = type == TransactionType.EXPENSE && receivableAmount > 0.005

    val remainingReceivable: Double
        get() = if (type == TransactionType.EXPENSE) {
            (receivableAmount - reimbursedAmount).coerceAtLeast(0.0)
        } else {
            0.0
        }

    val isSplitSettled: Boolean
        get() = hasSplitBill && remainingReceivable <= 0.005

    val isReimbursementIncome: Boolean
        get() = type == TransactionType.INCOME && (reimbursementTargetId != null || category == "代墊回款")

    /**
     * 計入個人月度預算與統計圖表的實際自付開銷：
     * - 非支出或勾選「不計入預算」時為 0
     * - 有設定代墊應收款時，僅計入「總刷卡/付款額 - 代墊應收額」之個人負擔部分
     */
    val personalExpenseAmount: Double
        get() = when {
            type != TransactionType.EXPENSE -> 0.0
            deductFromPool -> 0.0
            receivableAmount > 0.0 -> (amount - receivableAmount).coerceAtLeast(0.0)
            else -> amount
        }
}
