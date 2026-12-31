package com.example.debit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.debit.data.AccountBalanceSummary
import com.example.debit.data.AccountCalculator
import com.example.debit.data.AccountKind
import com.example.debit.data.AppLanguage
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import com.example.debit.ui.DebitUiState
import com.example.debit.ui.components.FintechSegmentedTabs
import com.example.debit.ui.dialogs.PendingReceivablesSheetDialog
import com.example.debit.ui.dialogs.SettleReimbursementDialog
import com.example.debit.ui.dialogs.defaultAccounts
import com.example.debit.ui.theme.DebitDesign
import com.example.debit.ui.theme.DebitExtendedColors
import com.example.debit.ui.theme.tabular
import com.example.debit.ui.utils.AppStrings
import com.example.debit.ui.utils.bouncyClickable
import com.example.debit.ui.utils.getCategoryIcon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private fun formatCurrencyAmount(value: Double, showPlus: Boolean = false): String {
    val absFormatted = String.format(Locale.getDefault(), "%,.0f", abs(value))
    return when {
        value < -0.005 -> "-$$absFormatted"
        value > 0.005 && showPlus -> "+$$absFormatted"
        else -> "$$absFormatted"
    }
}

private fun getAccountKindIcon(kind: AccountKind): ImageVector {
    return when (kind) {
        AccountKind.CASH -> Icons.Default.Payments
        AccountKind.BANK -> Icons.Default.AccountBalance
        AccountKind.CREDIT_CARD -> Icons.Default.CreditCard
        AccountKind.E_WALLET -> Icons.Default.QrCode2
        AccountKind.INVESTMENT -> Icons.AutoMirrored.Filled.TrendingUp
        AccountKind.OTHER -> Icons.Default.AccountBalanceWallet
    }
}

private fun getAccountKindLabel(kind: AccountKind, isZh: Boolean): String {
    return when (kind) {
        AccountKind.CASH -> if (isZh) "現金錢包" else "Cash"
        AccountKind.BANK -> if (isZh) "銀行存款" else "Bank"
        AccountKind.CREDIT_CARD -> if (isZh) "信用卡 / 負債" else "Credit Card"
        AccountKind.E_WALLET -> if (isZh) "行動 / 電子支付" else "E-Wallet"
        AccountKind.INVESTMENT -> if (isZh) "投資理財" else "Investment"
        AccountKind.OTHER -> if (isZh) "其他帳戶" else "Other"
    }
}

private fun getAccountKindTokens(kind: AccountKind, ext: DebitExtendedColors): Pair<Color, Color> {
    return when (kind) {
        AccountKind.CASH -> ext.income to ext.incomeContainer
        AccountKind.BANK -> ext.transfer to ext.transferContainer
        AccountKind.CREDIT_CARD -> ext.expense to ext.expenseContainer
        AccountKind.E_WALLET -> {
            val fg = ext.chartPalette.getOrElse(3) { ext.transfer }
            val bg = if (ext.isDark) Color(0xFF251D38) else Color(0xFFF3E8FF)
            fg to bg
        }
        AccountKind.INVESTMENT -> ext.warning to ext.warningContainer
        AccountKind.OTHER -> {
            val fg = if (ext.isDark) Color(0xFF9AA8A1) else Color(0xFF475569)
            fg to ext.cardSubtle
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssetsScreenContent(
    uiState: DebitUiState,
    lang: AppLanguage,
    onQuickTransfer: (fromAccount: String?) -> Unit,
    onQuickRecordForAccount: (accountName: String) -> Unit,
    onSaveAccountConfig: (name: String, initialBalance: Double, includeInNetWorth: Boolean, kind: AccountKind) -> Unit,
    onDeleteAccountConfig: (name: String) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onSettleReimbursement: (tx: Transaction, settleAmount: Double, receivingAccount: String, note: String) -> Unit = { _, _, _, _ -> },
    onQuickSplitBill: () -> Unit = {}
) {
    val isZh = lang == AppLanguage.ZH
    val isDark = uiState.isDarkMode
    val summary = uiState.netWorthSummary
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    var filterIndex by remember { mutableIntStateOf(0) } // 0: All, 1: Positive Assets, 2: Liabilities
    var editingAccountTarget by remember { mutableStateOf<AccountBalanceSummary?>(null) }
    var creatingPresetName by remember { mutableStateOf<String?>(null) }
    var showCreateAccountDialog by remember { mutableStateOf(false) }
    var viewingAccountDetail by remember { mutableStateOf<AccountBalanceSummary?>(null) }
    var settlingTargetTx by remember { mutableStateOf<Transaction?>(null) }
    var showAllReceivablesSheet by remember { mutableStateOf(false) }

    val filteredAccounts = remember(summary.accounts, filterIndex) {
        when (filterIndex) {
            1 -> summary.accounts.filter { it.currentBalance >= 0.0 }
            2 -> summary.accounts.filter { it.currentBalance < 0.0 || it.kind == AccountKind.CREDIT_CARD }
            else -> summary.accounts
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(modifier = Modifier.height(2.dp)) }

        // ==========================================
        // 1. 淨資產總覽英雄金庫卡 (Architectural Net Worth Vault)
        // ==========================================
        item {
            val heroBgBrush = Brush.linearGradient(
                colors = listOf(ext.heroStart, ext.heroEnd)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(1.dp, ext.heroCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBgBrush)
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ext.heroCardSubtle,
                                border = BorderStroke(1.dp, ext.heroCardBorder),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = ext.heroAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isZh) "個人淨資產總覽" else "Total Net Worth",
                                style = MaterialTheme.typography.titleSmall,
                                color = ext.heroOnSurfaceMuted
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = ext.heroCardSubtle,
                            border = BorderStroke(1.dp, ext.heroCardBorder)
                        ) {
                            Text(
                                text = if (isZh) "${summary.accounts.size} 個活躍帳戶" else "${summary.accounts.size} Accounts",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ext.heroAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Main Net Worth Value (Preserves exact "NT$ 79,800" format)
                    Text(
                        text = if (summary.netWorth < -0.005) {
                            "-NT$ ${String.format(Locale.getDefault(), "%,.0f", abs(summary.netWorth))}"
                        } else {
                            "NT$ ${String.format(Locale.getDefault(), "%,.0f", abs(summary.netWorth))}"
                        },
                        style = MaterialTheme.typography.displaySmall.tabular().copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (summary.netWorth < -0.005) Color(0xFFFFB4AB) else ext.heroOnSurface
                    )

                    // Assets vs Liabilities Stepped Solid Sub-Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = ext.heroCardSubtle,
                            border = BorderStroke(1.dp, ext.heroCardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = if (isZh) "總資產 (Assets)" else "Total Assets",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.heroOnSurfaceMuted
                                )
                                Text(
                                    text = formatCurrencyAmount(summary.totalAssets),
                                    style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold),
                                    color = ext.heroAccent
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = ext.heroCardSubtle,
                            border = BorderStroke(1.dp, ext.heroCardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = if (isZh) "總負債 / 待繳卡費" else "Liabilities / Debt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.heroOnSurfaceMuted
                                )
                                Text(
                                    text = if (summary.totalLiabilities > 0.005) {
                                        "-${formatCurrencyAmount(summary.totalLiabilities)}"
                                    } else {
                                        "$0"
                                    },
                                    style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold),
                                    color = if (summary.totalLiabilities > 0.005) Color(0xFFFFB4AB) else ext.heroOnSurface
                                )
                            }
                        }
                    }

                    // Positive Asset Allocation Stacked Bar
                    val positiveAccounts = summary.accounts.filter { it.includeInNetWorth && it.currentBalance > 0.0 }
                        .sortedByDescending { it.currentBalance }
                    if (positiveAccounts.isNotEmpty() && summary.totalAssets > 0.0) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(ext.heroCardSubtle),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                positiveAccounts.forEachIndexed { idx, acc ->
                                    val weightFrac = (acc.currentBalance / summary.totalAssets).toFloat().coerceAtLeast(0.02f)
                                    Box(
                                        modifier = Modifier
                                            .weight(weightFrac)
                                            .fillMaxHeight()
                                            .background(ext.chartPalette[idx % ext.chartPalette.size])
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                positiveAccounts.take(4).forEachIndexed { idx, acc ->
                                    val pct = ((acc.currentBalance / summary.totalAssets) * 100).toInt()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(ext.chartPalette[idx % ext.chartPalette.size])
                                        )
                                        Text(
                                            text = "${AppStrings.getAccountName(acc.name, lang)} $pct%",
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            color = ext.heroOnSurfaceMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quick Action Pill Buttons inside Hero Card
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ext.heroCardSubtle,
                            border = BorderStroke(1.dp, ext.heroCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncyClickable { onQuickTransfer(summary.accounts.firstOrNull()?.name) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = null,
                                    tint = ext.heroOnSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isZh) "帳戶轉帳 / 繳費" else "Transfer",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.heroOnSurface
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = ext.heroOnSurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncyClickable {
                                    creatingPresetName = null
                                    editingAccountTarget = null
                                    showCreateAccountDialog = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = ext.heroStart,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isZh) "新增 / 設定帳戶" else "Add Account",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.heroStart
                                )
                            }
                        }
                    }

                    if (summary.pendingReceivables > 0.005) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ext.heroCardSubtle,
                            border = BorderStroke(1.dp, ext.heroCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable { showAllReceivablesSheet = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isZh) {
                                            "含待收回代墊款 (${summary.pendingReceivableCount} 筆)"
                                        } else {
                                            "Includes Pending Receivables (${summary.pendingReceivableCount})"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.heroOnSurface
                                    )
                                }
                                Text(
                                    text = "+$${String.format(Locale.getDefault(), "%,.0f", summary.pendingReceivables)} ›",
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    color = Color(0xFFFDE68A)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // 1.5 拆帳／代墊應收款追蹤卡 (Split Bills & Reimbursements)
        // ==========================================
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                border = BorderStroke(
                    1.dp,
                    if (summary.pendingReceivables > 0.005) ext.warning.copy(alpha = 0.45f) else ext.cardBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = ext.warningContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = null,
                                        tint = ext.warning,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (isZh) "拆帳／代墊應收款追蹤" else "Split Bills & Reimbursements",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = textPrimary
                                )
                                Text(
                                    text = if (summary.pendingReceivables > 0.005) {
                                        if (isZh) "尚待收回 $${String.format(Locale.getDefault(), "%,.0f", summary.pendingReceivables)} • 已收 $${String.format(Locale.getDefault(), "%,.0f", summary.settledReceivables)}"
                                        else "Pending $${String.format(Locale.getDefault(), "%,.0f", summary.pendingReceivables)} • Settled $${String.format(Locale.getDefault(), "%,.0f", summary.settledReceivables)}"
                                    } else if (summary.settledReceivables > 0.005) {
                                        if (isZh) "所有代墊款皆已收齊（累計收回 $${String.format(Locale.getDefault(), "%,.0f", summary.settledReceivables)}）"
                                        else "All settled (Collected $${String.format(Locale.getDefault(), "%,.0f", summary.settledReceivables)})"
                                    } else {
                                        if (isZh) "聚餐刷卡或幫買代墊，朋友還錢時一鍵沖銷入帳"
                                        else "Track group bills and settle repayments in one tap"
                                    },
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = if (summary.pendingReceivables > 0.005) ext.warning else textSecondary
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.bouncyClickable { onQuickSplitBill() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isZh) "記拆帳" else "Split",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = primary
                                )
                            }
                        }
                    }

                    if (uiState.pendingReceivableItems.isNotEmpty()) {
                        HorizontalDivider(color = ext.cardBorder, thickness = 1.dp)

                        val shortDateFmt = remember { SimpleDateFormat("MM/dd", Locale.getDefault()) }
                        uiState.pendingReceivableItems.take(3).forEach { tx ->
                            val rem = tx.remainingReceivable
                            val prog = if (tx.receivableAmount > 0.0) {
                                (tx.reimbursedAmount / tx.receivableAmount).toFloat().coerceIn(0f, 1f)
                            } else 0f

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ext.cardElevated,
                                border = BorderStroke(1.dp, ext.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditTransaction(tx) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val whoTitle = if (tx.splitCounterparty.isNotBlank()) {
                                                "${tx.splitCounterparty} • ${AppStrings.getCategoryName(tx.category, lang)}"
                                            } else {
                                                AppStrings.getCategoryName(tx.category, lang)
                                            }
                                            Text(
                                                text = whoTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val metaStr = buildString {
                                                append("${shortDateFmt.format(Date(tx.date))} • ")
                                                append(if (isZh) "待收 $${rem.toInt()}" else "Due $${rem.toInt()}")
                                                if (tx.reimbursedAmount > 0.005) {
                                                    append(if (isZh) " (已收 $${tx.reimbursedAmount.toInt()})" else " (Paid $${tx.reimbursedAmount.toInt()})")
                                                }
                                                if (tx.note.isNotBlank()) append(" • ${tx.note}")
                                            }
                                            Text(
                                                text = metaStr,
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Button(
                                            onClick = { settlingTargetTx = tx },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = if (isZh) "一鍵沖銷" else "Settle",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (tx.reimbursedAmount > 0.005) {
                                        LinearProgressIndicator(
                                            progress = { prog },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape),
                                            color = ext.warning,
                                            trackColor = ext.cardSubtle
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.pendingReceivableItems.size > 3 || uiState.settledReceivableItems.isNotEmpty()) {
                        TextButton(
                            onClick = { showAllReceivablesSheet = true },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            val totalRecords = uiState.pendingReceivableItems.size + uiState.settledReceivableItems.size
                            Text(
                                text = if (isZh) "查看全部拆帳與歷史結清紀錄 ($totalRecords 筆) ›" else "View All Split Records ($totalRecords) ›",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = primary
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // 2. 各帳戶餘額明細標題與篩選器
        // ==========================================
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isZh) "各帳戶餘額明細" else "Account Balances",
                    style = MaterialTheme.typography.titleMedium,
                    color = textPrimary
                )

                if (summary.accounts.isNotEmpty()) {
                    FintechSegmentedTabs(
                        options = if (isZh) {
                            listOf("全部", "資產", "負債")
                        } else {
                            listOf("All", "Assets", "Debt")
                        },
                        selectedIndex = filterIndex,
                        onSelect = { filterIndex = it },
                        modifier = Modifier.width(184.dp),
                        isDarkMode = isDark
                    )
                }
            }
        }

        // ==========================================
        // 3. 空狀態（無任何假預設資料，提供快速建立引導）
        // ==========================================
        if (summary.accounts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Text(
                            text = if (isZh) "尚未設定任何帳戶餘額" else "No Accounts Set Up Yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary
                        )

                        Text(
                            text = if (isZh) {
                                "點選下方常用帳戶設定初始餘額，或直接記一筆帳，系統將自動為您追蹤各帳戶流入、流出與淨資產變化！"
                            } else {
                                "Tap a quick preset below to set your starting balance, or add a custom bank/card account!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary,
                            textAlign = TextAlign.Center
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            defaultAccounts.forEach { preset ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        creatingPresetName = preset
                                        editingAccountTarget = null
                                        showCreateAccountDialog = true
                                    },
                                    label = {
                                        Text(
                                            text = "+ ${AppStrings.getAccountName(preset, lang)}",
                                            fontSize = 12.sp
                                        )
                                    }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                creatingPresetName = null
                                editingAccountTarget = null
                                showCreateAccountDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = CircleShape,
                            modifier = Modifier.height(46.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isZh) "新增自訂帳戶 (如：國泰、Richart)" else "Add Custom Account",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        } else if (filteredAccounts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isZh) "此篩選條件下尚無帳戶" else "No accounts match this filter",
                            style = MaterialTheme.typography.bodyMedium,
                            color = textSecondary
                        )
                    }
                }
            }
        } else {
            items(filteredAccounts, key = { it.name }) { acc ->
                val (accent, accentBg) = getAccountKindTokens(acc.kind, ext)
                val isNegative = acc.currentBalance < -0.005

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bouncyClickable { viewingAccountDetail = acc },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = accentBg
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = getAccountKindIcon(acc.kind),
                                            contentDescription = acc.name,
                                            tint = accent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = AppStrings.getAccountName(acc.name, lang),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!acc.includeInNetWorth) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = ext.cardSubtle
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.VisibilityOff,
                                                        contentDescription = null,
                                                        tint = textSecondary,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                    Text(
                                                        text = if (isZh) "不計淨值" else "Excl.",
                                                        fontSize = 9.sp,
                                                        color = textSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = if (isZh) {
                                            "${getAccountKindLabel(acc.kind, true)} • ${acc.transactionCount} 筆收支轉帳"
                                        } else {
                                            "${getAccountKindLabel(acc.kind, false)} • ${acc.transactionCount} records"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textSecondary
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatCurrencyAmount(acc.currentBalance),
                                        style = MaterialTheme.typography.titleLarge.tabular().copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isNegative) ext.expense else textPrimary
                                    )
                                    Text(
                                        text = if (isZh) "點擊查看或平帳" else "Tap for details",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = ext.cardBorder, thickness = 1.dp)

                        // Flow summary footer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isZh) {
                                    "期初 ${formatCurrencyAmount(acc.initialBalance)}"
                                } else {
                                    "Init ${formatCurrencyAmount(acc.initialBalance)}"
                                },
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = textSecondary
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (isZh) {
                                        "流入 +$${String.format(Locale.getDefault(), "%,.0f", acc.totalInflow)}"
                                    } else {
                                        "In +$${String.format(Locale.getDefault(), "%,.0f", acc.totalInflow)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = ext.income,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isZh) {
                                        "流出 -$${String.format(Locale.getDefault(), "%,.0f", acc.totalOutflow)}"
                                    } else {
                                        "Out -$${String.format(Locale.getDefault(), "%,.0f", acc.totalOutflow)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = ext.expense,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Spacer for FAB
        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }

    // Account Detail & Recent Transactions Dialog
    if (viewingAccountDetail != null) {
        val currentAcc = summary.accounts.find { it.name == viewingAccountDetail!!.name } ?: viewingAccountDetail!!
        val accountTransactions = remember(uiState.allTransactions, currentAcc.name) {
            uiState.allTransactions
                .filter { AccountCalculator.involvesAccount(it, currentAcc.name) }
                .sortedByDescending { it.date }
                .take(20)
        }

        AccountDetailDialog(
            account = currentAcc,
            recentTransactions = accountTransactions,
            language = lang,
            onDismissRequest = { viewingAccountDetail = null },
            onOpenCalibrate = {
                val target = currentAcc
                viewingAccountDetail = null
                editingAccountTarget = target
                creatingPresetName = null
                showCreateAccountDialog = true
            },
            onAddRecordWithAccount = {
                val targetName = currentAcc.name
                viewingAccountDetail = null
                onQuickRecordForAccount(targetName)
            },
            onTransferFromAccount = {
                val targetName = currentAcc.name
                viewingAccountDetail = null
                onQuickTransfer(targetName)
            },
            onSelectTransaction = { tx ->
                viewingAccountDetail = null
                onEditTransaction(tx)
            }
        )
    }

    // Add / Edit / Calibrate Account Dialog
    if (showCreateAccountDialog || editingAccountTarget != null) {
        val targetSummary = editingAccountTarget ?: creatingPresetName?.let { presetName ->
            summary.accounts.find { it.name == presetName }
        }
        UpsertAccountDialog(
            language = lang,
            isDarkMode = isDark,
            existingAccount = targetSummary,
            presetName = creatingPresetName,
            allExistingSummaryMap = summary.accounts.associateBy { it.name },
            onDismissRequest = {
                showCreateAccountDialog = false
                editingAccountTarget = null
                creatingPresetName = null
            },
            onConfirm = { name, initBal, includeNet, kind ->
                onSaveAccountConfig(name, initBal, includeNet, kind)
                showCreateAccountDialog = false
                editingAccountTarget = null
                creatingPresetName = null
            },
            onDeleteConfig = if (targetSummary?.isConfigured == true) {
                { name ->
                    onDeleteAccountConfig(name)
                    showCreateAccountDialog = false
                    editingAccountTarget = null
                    creatingPresetName = null
                }
            } else null
        )
    }

    if (showAllReceivablesSheet) {
        PendingReceivablesSheetDialog(
            pendingItems = uiState.pendingReceivableItems,
            settledItems = uiState.settledReceivableItems,
            totalPendingAmount = summary.pendingReceivables,
            language = lang,
            isDarkMode = isDark,
            onSettleClick = { tx ->
                showAllReceivablesSheet = false
                settlingTargetTx = tx
            },
            onEditTransaction = { tx ->
                showAllReceivablesSheet = false
                onEditTransaction(tx)
            },
            onDismissRequest = { showAllReceivablesSheet = false }
        )
    }

    if (settlingTargetTx != null) {
        val target = settlingTargetTx!!
        SettleReimbursementDialog(
            transaction = target,
            availableAccounts = uiState.availableAccountNames,
            language = lang,
            isDarkMode = isDark,
            onDismissRequest = { settlingTargetTx = null },
            onConfirmSettle = { settleAmt, recvAcc, note ->
                onSettleReimbursement(target, settleAmt, recvAcc, note)
                settlingTargetTx = null
            }
        )
    }
}

@Composable
private fun AccountDetailDialog(
    account: AccountBalanceSummary,
    recentTransactions: List<Transaction>,
    language: AppLanguage,
    onDismissRequest: () -> Unit,
    onOpenCalibrate: () -> Unit,
    onAddRecordWithAccount: () -> Unit,
    onTransferFromAccount: () -> Unit,
    onSelectTransaction: (Transaction) -> Unit
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dateFormat = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(28.dp),
            color = ext.cardSurface,
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val (accent, accentBg) = getAccountKindTokens(account.kind, ext)
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = accentBg
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = getAccountKindIcon(account.kind),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = AppStrings.getAccountName(account.name, language),
                                style = MaterialTheme.typography.titleLarge,
                                color = textPrimary
                            )
                            Text(
                                text = getAccountKindLabel(account.kind, isZh),
                                style = MaterialTheme.typography.labelMedium,
                                color = textSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isZh) "關閉" else "Close",
                            tint = textSecondary
                        )
                    }
                }

                // Balance Summary Card (Preserves "目前帳戶餘額")
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.cardElevated,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isZh) "目前帳戶餘額" else "Current Balance",
                                style = MaterialTheme.typography.labelMedium,
                                color = textSecondary
                            )
                            Text(
                                text = formatCurrencyAmount(account.currentBalance),
                                style = MaterialTheme.typography.headlineSmall.tabular().copy(fontWeight = FontWeight.ExtraBold),
                                color = if (account.currentBalance < -0.005) ext.expense else primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = (if (isZh) "期初: " else "Init: ") + formatCurrencyAmount(account.initialBalance),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = textSecondary
                            )
                            Text(
                                text = (if (isZh) "總流入: +" else "In: +") + "$${String.format(Locale.getDefault(), "%,.0f", account.totalInflow)}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = ext.income
                            )
                            Text(
                                text = (if (isZh) "總流出: -" else "Out: -") + "$${String.format(Locale.getDefault(), "%,.0f", account.totalOutflow)}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = ext.expense
                            )
                        }
                    }
                }

                // Action Row (Preserves "平帳")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCalibrate,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ext.cardBorder)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isZh) "平帳" else "Calibrate", fontSize = 12.sp, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onTransferFromAccount,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ext.cardBorder)
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isZh) "轉帳" else "Transfer", fontSize = 12.sp, maxLines = 1)
                    }

                    Button(
                        onClick = onAddRecordWithAccount,
                        modifier = Modifier.weight(1f).height(44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (isZh) "記一筆" else "Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = if (isZh) "近期帳戶異動明細" else "Recent Account Activity",
                    style = MaterialTheme.typography.titleSmall,
                    color = textPrimary
                )

                if (recentTransactions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isZh) "此帳戶尚無交易紀錄" else "No transactions for this account yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = textSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(recentTransactions, key = { it.id }) { tx ->
                            val isTransfer = AccountCalculator.isTransferTransaction(tx)
                            val isIncoming = when {
                                isTransfer -> AccountCalculator.extractTransferTargetAccount(tx.note) == account.name && tx.accountName != account.name
                                tx.type == TransactionType.INCOME -> true
                                else -> false
                            }
                            val sign = if (isIncoming) "+" else "-"
                            val amtColor = if (isIncoming) ext.income else textPrimary

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ext.cardElevated,
                                border = BorderStroke(1.dp, ext.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectTransaction(tx) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = getCategoryIcon(tx.category),
                                            contentDescription = null,
                                            tint = if (isTransfer) ext.transfer else textSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = AppStrings.getCategoryName(tx.category, language),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = textPrimary
                                            )
                                            val subText = if (tx.note.isNotBlank()) {
                                                "${tx.note} • ${dateFormat.format(Date(tx.date))}"
                                            } else {
                                                dateFormat.format(Date(tx.date))
                                            }
                                            Text(
                                                text = subText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Text(
                                        text = "$sign$${String.format(Locale.getDefault(), "%,.0f", tx.amount)}",
                                        style = MaterialTheme.typography.titleSmall.tabular(),
                                        color = amtColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun UpsertAccountDialog(
    language: AppLanguage,
    isDarkMode: Boolean,
    existingAccount: AccountBalanceSummary?,
    presetName: String?,
    allExistingSummaryMap: Map<String, AccountBalanceSummary>,
    onDismissRequest: () -> Unit,
    onConfirm: (name: String, initialBalance: Double, includeInNetWorth: Boolean, kind: AccountKind) -> Unit,
    onDeleteConfig: ((name: String) -> Unit)?
) {
    val isZh = language == AppLanguage.ZH
    val primary = MaterialTheme.colorScheme.primary
    val ext = DebitDesign.colors
    val isEditingExisting = existingAccount != null

    var nameInput by remember {
        mutableStateOf(existingAccount?.name ?: presetName ?: "")
    }
    var selectedKind by remember {
        mutableStateOf(
            existingAccount?.kind
                ?: presetName?.let { AccountCalculator.inferAccountKind(it) }
                ?: AccountKind.BANK
        )
    }
    var includeInNetWorth by remember {
        mutableStateOf(existingAccount?.includeInNetWorth ?: true)
    }

    var inputMode by remember {
        mutableIntStateOf(if (existingAccount != null && existingAccount.transactionCount > 0) 0 else 1)
    }

    var amountInput by remember(inputMode) {
        val seedVal = if (inputMode == 0) {
            existingAccount?.currentBalance ?: 0.0
        } else {
            existingAccount?.initialBalance ?: 0.0
        }
        val formatted = if (seedVal == 0.0) ""
        else if (seedVal % 1.0 == 0.0) seedVal.toInt().toString()
        else seedVal.toString()
        mutableStateOf(formatted)
    }

    val matchedSummary = allExistingSummaryMap[nameInput.trim()] ?: existingAccount
    val netFlow = matchedSummary?.netTransactionFlow ?: 0.0
    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val resolvedInitialBalance = if (inputMode == 0) {
        parsedAmount - netFlow
    } else {
        parsedAmount
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(28.dp),
        containerColor = ext.cardSurface,
        title = {
            Text(
                text = if (isEditingExisting) {
                    if (isZh) "設定帳戶與餘額平帳" else "Edit / Calibrate Account"
                } else {
                    if (isZh) "新增 / 設定資產帳戶" else "Add / Configure Account"
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it
                        if (!isEditingExisting) {
                            selectedKind = AccountCalculator.inferAccountKind(it)
                        }
                    },
                    enabled = !isEditingExisting,
                    label = { Text(if (isZh) "帳戶名稱 (如：台新 Richart、國泰卡)" else "Account Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                if (!isEditingExisting && nameInput.isBlank()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("現金", "銀行帳戶", "信用卡", "LINE Pay (中信)", "台新 Richart", "國泰 Cube 卡").forEach { suggestion ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    nameInput = suggestion
                                    selectedKind = AccountCalculator.inferAccountKind(suggestion)
                                },
                                label = { Text(suggestion, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Text(
                    text = if (isZh) "帳戶類型" else "Account Type",
                    style = MaterialTheme.typography.labelMedium
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        AccountKind.CASH,
                        AccountKind.BANK,
                        AccountKind.CREDIT_CARD,
                        AccountKind.E_WALLET,
                        AccountKind.INVESTMENT
                    ).forEach { kindOption ->
                        FilterChip(
                            selected = selectedKind == kindOption,
                            onClick = { selectedKind = kindOption },
                            label = { Text(getAccountKindLabel(kindOption, isZh), fontSize = 11.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = getAccountKindIcon(kindOption),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        )
                    }
                }

                FintechSegmentedTabs(
                    options = if (isZh) {
                        listOf("校準目前實際餘額", "設定期初餘額")
                    } else {
                        listOf("Current Balance", "Initial Balance")
                    },
                    selectedIndex = inputMode,
                    onSelect = { inputMode = it },
                    modifier = Modifier.fillMaxWidth(),
                    isDarkMode = isDarkMode
                )

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw ->
                        val cleaned = buildString {
                            raw.forEachIndexed { idx, ch ->
                                if (ch.isDigit() || ch == '.' || (ch == '-' && idx == 0)) {
                                    append(ch)
                                }
                            }
                        }
                        amountInput = cleaned
                    },
                    textStyle = MaterialTheme.typography.titleMedium.tabular(),
                    label = {
                        Text(
                            if (inputMode == 0) {
                                if (isZh) "目前實際餘額 ($，卡費負債可加 - 號)" else "Actual Current Balance ($)"
                            } else {
                                if (isZh) "期初初始餘額 ($，預設 0)" else "Initial Starting Balance ($)"
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                if (inputMode == 0 && netFlow != 0.0) {
                    Text(
                        text = if (isZh) {
                            "依歷史淨收支 (${formatCurrencyAmount(netFlow, showPlus = true)}) 自動推算期初餘額為：${formatCurrencyAmount(resolvedInitialBalance)}"
                        } else {
                            "Auto-calculated initial balance: ${formatCurrencyAmount(resolvedInitialBalance)}"
                        },
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isZh) "計入個人總淨資產" else "Include in Total Net Worth",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (isZh) "關閉後（如公司公帳、代管款）將不計入頂部淨資產總額" else "Exclude corporate or custodial accounts from net worth",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = includeInNetWorth,
                        onCheckedChange = { includeInNetWorth = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = primary)
                    )
                }

                if (onDeleteConfig != null && existingAccount != null) {
                    TextButton(
                        onClick = { onDeleteConfig(existingAccount.name) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = if (isZh) "移除此自訂帳戶設定" else "Remove Account Config",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isNotBlank()) {
                        onConfirm(trimmed, resolvedInitialBalance, includeInNetWorth, selectedKind)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = CircleShape
            ) {
                Text(if (isZh) "儲存帳戶" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(AppStrings.get("cancel", language))
            }
        }
    )
}
