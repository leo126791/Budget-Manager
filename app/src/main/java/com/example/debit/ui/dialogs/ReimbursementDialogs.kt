package com.example.debit.ui.dialogs

import kotlin.math.roundToLong

enum class SplitBillMode {
    NONE,
    EQUAL_SPLIT,
    CUSTOM_AMOUNT,
    FULL_ADVANCE
}

fun computeReceivableByMode(
    totalAmount: Double,
    mode: SplitBillMode,
    headcount: Int,
    customReceivable: Double
): Double {
    if (totalAmount <= 0.0) {
        return when (mode) {
            SplitBillMode.CUSTOM_AMOUNT -> customReceivable.coerceAtLeast(0.0)
            else -> 0.0
        }
    }
    return when (mode) {
        SplitBillMode.NONE -> 0.0
        SplitBillMode.EQUAL_SPLIT -> {
            val n = headcount.coerceAtLeast(2)
            val othersShare = (totalAmount * (n - 1).toDouble() / n.toDouble()).roundToLong().toDouble()
            othersShare.coerceIn(0.0, totalAmount)
        }
        SplitBillMode.CUSTOM_AMOUNT -> customReceivable.coerceIn(0.0, totalAmount)
        SplitBillMode.FULL_ADVANCE -> totalAmount
    }
}
