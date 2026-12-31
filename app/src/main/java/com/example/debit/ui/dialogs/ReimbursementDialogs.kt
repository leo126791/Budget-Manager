package com.example.debit.ui.dialogs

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.debit.data.AppLanguage
import com.example.debit.data.Transaction
import com.example.debit.ui.components.FintechSegmentedTabs
import com.example.debit.ui.theme.DebitDesign
import com.example.debit.ui.theme.tabular
import com.example.debit.ui.utils.AppStrings
import com.example.debit.ui.utils.getCategoryIcon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SplitBillSetupDialog(
    totalAmount: Double,
    initialMode: SplitBillMode,
    initialHeadcount: Int = 2,
    initialCustomReceivable: Double = 0.0,
    initialCounterparty: String = "",
    recentCounterparties: List<String> = emptyList(),
    language: AppLanguage,
    isDarkMode: Boolean = DebitDesign.colors.isDark,
    onDismissRequest: () -> Unit,
    onApplySplit: (mode: SplitBillMode, headcount: Int, receivableAmount: Double, counterparty: String) -> Unit,
    onClearSplit: () -> Unit
) {
    val isZh = language == AppLanguage.ZH
    val haptic = LocalHapticFeedback.current
    val ext = DebitDesign.colors
    val primaryAccent = MaterialTheme.colorScheme.primary
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    var tabIndex by remember {
        mutableIntStateOf(
            when (initialMode) {
                SplitBillMode.CUSTOM_AMOUNT -> 1
                SplitBillMode.FULL_ADVANCE -> 2
                else -> 0
            }
        )
    }

    var headcount by remember { mutableIntStateOf(initialHeadcount.coerceIn(2, 30)) }
    var customAmountText by remember {
        val initStr = if (initialCustomReceivable <= 0.0) ""
        else if (initialCustomReceivable % 1.0 == 0.0) initialCustomReceivable.toInt().toString()
        else initialCustomReceivable.toString()
        mutableStateOf(initStr)
    }
    var counterpartyInput by remember { mutableStateOf(initialCounterparty) }

    var localTotalText by remember {
        val initTotalStr = if (totalAmount <= 0.0) ""
        else if (totalAmount % 1.0 == 0.0) totalAmount.toInt().toString()
        else totalAmount.toString()
        mutableStateOf(initTotalStr)
    }

    val effectiveTotal = if (totalAmount > 0.0) totalAmount else (localTotalText.toDoubleOrNull() ?: 0.0)
    val activeMode = when (tabIndex) {
        0 -> SplitBillMode.EQUAL_SPLIT
        1 -> SplitBillMode.CUSTOM_AMOUNT
        else -> SplitBillMode.FULL_ADVANCE
    }
    val parsedCustom = customAmountText.toDoubleOrNull() ?: 0.0
    val previewReceivable = computeReceivableByMode(
        totalAmount = effectiveTotal,
        mode = activeMode,
        headcount = headcount,
        customReceivable = parsedCustom
    )
    val previewOwnShare = (effectiveTotal - previewReceivable).coerceAtLeast(0.0)

    val quickPeopleSuggestions = remember(recentCounterparties, isZh) {
        val defaults = if (isZh) listOf("朋友", "同事", "室友", "聚餐群組") else listOf("Friends", "Colleagues", "Roommates", "Dinner Group")
        (recentCounterparties + defaults).distinct().take(6)
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = ext.cardSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isZh) "拆帳／代墊應收設定" else "Split Bill & Advance",
                        style = MaterialTheme.typography.titleLarge,
                        color = textPrimary
                    )
                    Text(
                        text = if (isZh) "代墊部分不佔用個人預算，收回時可一鍵沖銷" else "Advance won't count toward your budget",
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (totalAmount <= 0.0) {
                    OutlinedTextField(
                        value = localTotalText,
                        onValueChange = { raw ->
                            localTotalText = raw.filter { it.isDigit() || it == '.' }
                        },
                        label = {
                            Text(if (isZh) "先預覽刷卡／付款總金額 ($，或稍後於鍵盤輸入)" else "Preview Total Bill ($)")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                FintechSegmentedTabs(
                    options = if (isZh) {
                        listOf("AA 均分", "自訂代墊", "全額代墊")
                    } else {
                        listOf("AA Split", "Custom", "100% Adv")
                    },
                    selectedIndex = tabIndex,
                    onSelect = { tabIndex = it },
                    modifier = Modifier.fillMaxWidth(),
                    isDarkMode = isDarkMode
                )

                when (tabIndex) {
                    0 -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ext.cardElevated,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isZh) "總分攤人數（含自己）" else "Total People (incl. you)",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = textPrimary
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    if (headcount > 2) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        headcount--
                                                    }
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.Remove,
                                                    contentDescription = "-",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (isZh) "$headcount 人" else "$headcount ppl",
                                            style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Black),
                                            color = textPrimary
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    if (headcount < 30) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        headcount++
                                                    }
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.Add,
                                                    contentDescription = "+",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(2, 3, 4, 5, 6).forEach { countPreset ->
                                        FilterChip(
                                            selected = headcount == countPreset,
                                            onClick = { headcount = countPreset },
                                            label = {
                                                Text(
                                                    text = if (isZh) "${countPreset}人平分" else "Split $countPreset",
                                                    fontSize = 11.sp
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        OutlinedTextField(
                            value = customAmountText,
                            onValueChange = { raw ->
                                customAmountText = raw.filter { it.isDigit() || it == '.' }
                            },
                            label = {
                                Text(if (isZh) "朋友應還您的代墊總額 ($)" else "Receivable Amount Owed to You ($)")
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    2 -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ext.cardElevated,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isZh) {
                                    "100% 幫他人代買／代墊：個人預算自付計為 $0，全額列為待收回代墊款。"
                                } else {
                                    "100% advance on behalf of others: $0 counted toward your personal budget."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = counterpartyInput,
                    onValueChange = { counterpartyInput = it },
                    label = {
                        Text(if (isZh) "代墊對象 / 群組 (選填，如：阿明、小美)" else "Who owes you? (Optional, e.g. Alex)")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPeopleSuggestions.forEach { tag ->
                        FilterChip(
                            selected = counterpartyInput == tag,
                            onClick = {
                                counterpartyInput = if (counterpartyInput.isBlank()) tag else "$counterpartyInput、$tag"
                            },
                            label = { Text(tag, fontSize = 11.sp) }
                        )
                    }
                }

                // Live Accounting Breakdown Preview
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.cardElevated,
                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isZh) "刷卡／帳戶實際扣款" else "Account Outflow",
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary
                            )
                            Text(
                                text = "$${String.format(Locale.getDefault(), "%,.0f", effectiveTotal)}",
                                style = MaterialTheme.typography.bodyMedium.tabular().copy(fontWeight = FontWeight.Bold),
                                color = textPrimary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isZh) "計入個人月度預算 (自付)" else "Your Personal Share",
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary
                            )
                            Text(
                                text = "$${String.format(Locale.getDefault(), "%,.0f", previewOwnShare)}",
                                style = MaterialTheme.typography.bodyMedium.tabular().copy(fontWeight = FontWeight.Bold),
                                color = primaryAccent
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isZh) "待收回代墊款項 (應收)" else "Pending Receivable",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ext.warning
                            )
                            Text(
                                text = "+$${String.format(Locale.getDefault(), "%,.0f", previewReceivable)}",
                                style = MaterialTheme.typography.titleSmall.tabular().copy(fontWeight = FontWeight.Black),
                                color = ext.warning
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val chosenReceivable = if (activeMode == SplitBillMode.CUSTOM_AMOUNT) parsedCustom else previewReceivable
                    onApplySplit(activeMode, headcount, chosenReceivable, counterpartyInput.trim())
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = CircleShape
            ) {
                Text(if (isZh) "套用拆帳設定" else "Apply Split", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialMode != SplitBillMode.NONE) {
                    TextButton(onClick = onClearSplit) {
                        Text(
                            text = if (isZh) "清除代墊" else "Clear",
                            color = ext.expense,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                TextButton(onClick = onDismissRequest) {
                    Text(AppStrings.get("cancel", language), color = textSecondary)
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettleReimbursementDialog(
    transaction: Transaction,
    availableAccounts: List<String>,
    language: AppLanguage,
    isDarkMode: Boolean = DebitDesign.colors.isDark,
    onDismissRequest: () -> Unit,
    onConfirmSettle: (settleAmount: Double, receivingAccount: String, note: String) -> Unit
) {
    val isZh = language == AppLanguage.ZH
    val haptic = LocalHapticFeedback.current
    val ext = DebitDesign.colors
    val primaryAccent = MaterialTheme.colorScheme.primary
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    val remaining = transaction.remainingReceivable
    val accountChoices = remember(availableAccounts) {
        (availableAccounts + defaultAccounts).distinct()
    }

    var selectedAccount by remember {
        val preferred = accountChoices.firstOrNull { it.contains("LINE Pay") || it.contains("銀行") || it.contains("Richart") }
            ?: accountChoices.firstOrNull { !it.contains("信用卡") }
            ?: transaction.accountName
        mutableStateOf(preferred)
    }

    var settleAmountInput by remember {
        val formatted = if (remaining % 1.0 == 0.0) remaining.toInt().toString() else String.format(Locale.US, "%.2f", remaining)
        mutableStateOf(formatted)
    }
    var extraNote by remember { mutableStateOf("") }

    val parsedSettle = (settleAmountInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, remaining)
    val isFullSettle = parsedSettle >= remaining - 0.005

    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = ext.cardSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.incomeContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = ext.income,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isZh) "一鍵收款沖銷" else "Settle Reimbursement",
                        style = MaterialTheme.typography.titleLarge,
                        color = textPrimary
                    )
                    val targetDesc = if (transaction.splitCounterparty.isNotBlank()) {
                        "${transaction.splitCounterparty} • ${AppStrings.getCategoryName(transaction.category, language)}"
                    } else {
                        AppStrings.getCategoryName(transaction.category, language)
                    }
                    Text(
                        text = targetDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.cardElevated,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isZh) "尚待收回金額" else "Remaining Receivable",
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary
                            )
                            Text(
                                text = "$${String.format(Locale.getDefault(), "%,.0f", remaining)}",
                                style = MaterialTheme.typography.headlineSmall.tabular(),
                                color = ext.income
                            )
                        }
                        if (transaction.reimbursedAmount > 0.005) {
                            Text(
                                text = if (isZh) {
                                    "總代墊 $${transaction.receivableAmount.toInt()} • 先前已收回 $${transaction.reimbursedAmount.toInt()}"
                                } else {
                                    "Total $${transaction.receivableAmount.toInt()} • Already collected $${transaction.reimbursedAmount.toInt()}"
                                },
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = textSecondary
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = settleAmountInput,
                    onValueChange = { raw ->
                        settleAmountInput = raw.filter { it.isDigit() || it == '.' }
                    },
                    label = {
                        Text(if (isZh) "本次實際收到金額 ($，支援分批收款)" else "Received Amount ($)")
                    },
                    trailingIcon = {
                        if (!isFullSettle) {
                            TextButton(
                                onClick = {
                                    settleAmountInput = if (remaining % 1.0 == 0.0) remaining.toInt().toString() else remaining.toString()
                                }
                            ) {
                                Text(if (isZh) "全額" else "Full", fontSize = 12.sp, color = primaryAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Text(
                    text = if (isZh) "朋友還款入帳至哪個帳戶？" else "Deposit into Account",
                    style = MaterialTheme.typography.labelMedium,
                    color = textPrimary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    accountChoices.forEach { acc ->
                        FilterChip(
                            selected = selectedAccount == acc,
                            onClick = { selectedAccount = acc },
                            label = {
                                Text(AppStrings.getAccountName(acc, language), fontSize = 12.sp)
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = extraNote,
                    onValueChange = { extraNote = it },
                    label = {
                        Text(if (isZh) "收款備註 (選填，如：阿明 LINE Pay 轉帳)" else "Note (Optional)")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Text(
                    text = if (isZh) {
                        "✓ 將自動為「${AppStrings.getAccountName(selectedAccount, language)}」增加餘額 +$${String.format(Locale.getDefault(), "%,.0f", parsedSettle)}，且不會重複計入本月薪資收入。"
                    } else {
                        "✓ Adds +$${String.format(Locale.getDefault(), "%,.0f", parsedSettle)} to ${AppStrings.getAccountName(selectedAccount, language)} without inflating monthly income."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.income
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedSettle > 0.005) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConfirmSettle(parsedSettle, selectedAccount, extraNote)
                    }
                },
                enabled = parsedSettle > 0.005,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = CircleShape
            ) {
                Text(
                    text = if (isFullSettle) {
                        if (isZh) "確認全額沖銷" else "Settle in Full"
                    } else {
                        if (isZh) "確認部分收款" else "Partial Settle"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(AppStrings.get("cancel", language), color = textSecondary)
            }
        }
    )
}

@Composable
fun PendingReceivablesSheetDialog(
    pendingItems: List<Transaction>,
    settledItems: List<Transaction>,
    totalPendingAmount: Double,
    language: AppLanguage,
    isDarkMode: Boolean = DebitDesign.colors.isDark,
    onSettleClick: (Transaction) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onDismissRequest: () -> Unit
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors
    val primaryAccent = MaterialTheme.colorScheme.primary
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()) }

    var tabIndex by remember { mutableIntStateOf(0) }
    val displayList = if (tabIndex == 0) pendingItems else settledItems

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
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.warningContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = ext.warning,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isZh) "拆帳／代墊應收款追蹤" else "Split Bills & Receivables",
                                style = MaterialTheme.typography.titleLarge,
                                color = textPrimary
                            )
                            Text(
                                text = if (isZh) {
                                    "尚待收回總計 NT$ ${String.format(Locale.getDefault(), "%,.0f", totalPendingAmount)}"
                                } else {
                                    "Pending Total NT$ ${String.format(Locale.getDefault(), "%,.0f", totalPendingAmount)}"
                                },
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = ext.warning
                            )
                        }
                    }

                    IconButton(onClick = onDismissRequest, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppStrings.get("close", language),
                            tint = textSecondary
                        )
                    }
                }

                FintechSegmentedTabs(
                    options = if (isZh) {
                        listOf("待收回 (${pendingItems.size})", "已收齊 (${settledItems.size})")
                    } else {
                        listOf("Pending (${pendingItems.size})", "Settled (${settledItems.size})")
                    },
                    selectedIndex = tabIndex,
                    onSelect = { tabIndex = it },
                    modifier = Modifier.fillMaxWidth(),
                    isDarkMode = isDarkMode
                )

                if (displayList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (tabIndex == 0) {
                                if (isZh) "目前沒有尚未收回的代墊款項" else "All caught up! No pending reimbursements"
                            } else {
                                if (isZh) "尚無已結清的拆帳紀錄" else "No settled split records yet"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = textSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(displayList, key = { it.id }) { tx ->
                            val remaining = tx.remainingReceivable
                            val progress = if (tx.receivableAmount > 0.0) {
                                (tx.reimbursedAmount / tx.receivableAmount).toFloat().coerceIn(0f, 1f)
                            } else 1f

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ext.cardElevated,
                                border = BorderStroke(1.dp, ext.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onEditTransaction(tx) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = getCategoryIcon(tx.category),
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Column {
                                                val titleStr = buildString {
                                                    append(AppStrings.getCategoryName(tx.category, language))
                                                    if (tx.splitCounterparty.isNotBlank()) {
                                                        append(" • ${tx.splitCounterparty}")
                                                    }
                                                }
                                                Text(
                                                    text = titleStr,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val subtitleStr = buildString {
                                                    append(dateFormat.format(Date(tx.date)))
                                                    append(" • ${AppStrings.getAccountName(tx.accountName, language)}")
                                                    if (tx.note.isNotBlank()) append(" • ${tx.note}")
                                                }
                                                Text(
                                                    text = subtitleStr,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        if (remaining > 0.005) {
                                            Button(
                                                onClick = { onSettleClick(tx) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = primaryAccent,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                shape = CircleShape,
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (isZh) "一鍵沖銷" else "Settle",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        } else {
                                            Surface(
                                                shape = CircleShape,
                                                color = ext.incomeContainer
                                            ) {
                                                Text(
                                                    text = if (isZh) "✓ 已收齊" else "✓ Settled",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ext.income,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(CircleShape),
                                        color = if (remaining > 0.005) ext.warning else ext.income,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isZh) {
                                                "刷卡總額 $${tx.amount.toInt()} (自付 $${tx.personalExpenseAmount.toInt()})"
                                            } else {
                                                "Bill $${tx.amount.toInt()} (Own $${tx.personalExpenseAmount.toInt()})"
                                            },
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            color = textSecondary
                                        )
                                        Text(
                                            text = if (remaining > 0.005) {
                                                if (isZh) "待收 $${remaining.toInt()} / 應收 $${tx.receivableAmount.toInt()}"
                                                else "Due $${remaining.toInt()} / $${tx.receivableAmount.toInt()}"
                                            } else {
                                                if (isZh) "已全數收回 $${tx.receivableAmount.toInt()}"
                                                else "Collected $${tx.receivableAmount.toInt()}"
                                            },
                                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                            color = if (remaining > 0.005) ext.warning else ext.income
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = ext.cardBorder)

                OutlinedButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.align(Alignment.End),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Text(AppStrings.get("close", language), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
