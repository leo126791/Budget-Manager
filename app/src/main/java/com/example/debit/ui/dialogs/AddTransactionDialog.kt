package com.example.debit.ui.dialogs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.ColorUtils
import com.example.debit.data.AccountCalculator
import com.example.debit.data.AppLanguage
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import com.example.debit.ui.theme.DebitDesign
import com.example.debit.ui.theme.tabular
import com.example.debit.ui.utils.AppStrings
import com.example.debit.ui.utils.DebitSprings
import com.example.debit.ui.utils.bouncyClickable
import com.example.debit.ui.utils.getCategoryIcon
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val defaultExpenseCategories = listOf("餐飲", "交通", "購物", "娛樂", "居家", "醫療", "進修", "更多")
val defaultIncomeCategories = listOf("薪水", "兼職", "獎金", "投資", "零用錢", "其他")
val defaultAccounts = listOf("LINE Pay (中信)", "現金", "信用卡", "銀行帳戶", "電子支付")

val defaultSubCategoriesMap = mapOf(
    "餐飲" to listOf("商業午餐", "外帶", "聚餐", "早餐", "晚餐", "飲料"),
    "交通" to listOf("捷運/公車", "加油", "計程車", "停車費"),
    "購物" to listOf("日常用品", "服飾", "3C家電", "網購"),
    "娛樂" to listOf("電影", "遊戲", "聚會", "活動門票"),
    "居家" to listOf("水電費", "洗衣", "房租", "日常雜貨"),
    "醫療" to listOf("掛號費", "藥品", "健檢", "保健品"),
    "進修" to listOf("書籍", "線上課程", "講座", "文具"),
    "更多" to listOf("雜項", "禮物", "公益捐款")
)

private fun evaluateExpression(expr: String): Double? {
    try {
        val clean = expr.replace("×", "*").replace("÷", "/")
        val tokens = mutableListOf<String>()
        var currentNumber = StringBuilder()
        for (char in clean) {
            if (char.isDigit() || char == '.') {
                currentNumber.append(char)
            } else if (char in listOf('+', '-', '*', '/')) {
                if (currentNumber.isNotEmpty()) {
                    tokens.add(currentNumber.toString())
                    currentNumber = StringBuilder()
                }
                tokens.add(char.toString())
            }
        }
        if (currentNumber.isNotEmpty()) {
            tokens.add(currentNumber.toString())
        }
        if (tokens.isEmpty()) return null

        val intermediateTokens = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            if (token == "*" || token == "/") {
                if (intermediateTokens.isNotEmpty() && i + 1 < tokens.size) {
                    val prev = intermediateTokens.removeAt(intermediateTokens.size - 1).toDoubleOrNull() ?: return null
                    val next = tokens[i + 1].toDoubleOrNull() ?: return null
                    val res = if (token == "*") prev * next else if (next != 0.0) prev / next else 0.0
                    intermediateTokens.add(res.toString())
                    i += 2
                    continue
                }
            }
            intermediateTokens.add(token)
            i++
        }

        var result = intermediateTokens.firstOrNull()?.toDoubleOrNull() ?: return null
        var j = 1
        while (j < intermediateTokens.size) {
            val op = intermediateTokens[j]
            val next = intermediateTokens.getOrNull(j + 1)?.toDoubleOrNull() ?: break
            if (op == "+") result += next
            if (op == "-") result -= next
            j += 2
        }
        return result
    } catch (_: Exception) {
        return null
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionDialog(
    initialTransaction: Transaction? = null,
    initialTypeTab: String? = null,
    initialAccountName: String? = null,
    initialOpenSplitDialog: Boolean = false,
    recentSplitCounterparties: List<String> = emptyList(),
    availableAccounts: List<String> = defaultAccounts,
    language: AppLanguage = AppLanguage.ZH,
    isDarkMode: Boolean? = null,
    isIncomeTrackingEnabled: Boolean = false,
    isMultiAccountEnabled: Boolean = true,
    locationPredictionEnabled: Boolean = false,
    recentLocations: List<String> = emptyList(),
    onGetCustomSubCategories: (String) -> List<String> = { emptyList() },
    onAddCustomSubCategory: (String, String) -> Unit = { _, _ -> },
    onGetCustomCategories: (Boolean) -> List<String> = { emptyList() },
    onAddCustomCategory: (Boolean, String) -> Unit = { _, _ -> },
    onRemoveCustomCategory: (Boolean, String) -> Unit = { _, _ -> },
    onGetLocationEstimate: (String) -> Pair<Double, Int> = { Pair(0.0, 0) },
    onDismissRequest: () -> Unit,
    onConfirmSplitBill: ((
        amount: Double,
        category: String,
        note: String,
        date: Long,
        locationName: String,
        deductFromPool: Boolean,
        accountName: String,
        type: TransactionType,
        receivableAmount: Double,
        reimbursedAmount: Double,
        splitCounterparty: String
    ) -> Unit)? = null,
    onConfirm: (amount: Double, category: String, note: String, date: Long, locationName: String, deductFromPool: Boolean, accountName: String, type: TransactionType) -> Unit = { _, _, _, _, _, _, _, _ -> }
) {
    val isZh = language == AppLanguage.ZH
    val haptic = LocalHapticFeedback.current
    val ext = DebitDesign.colors
    val accountOptions = remember(availableAccounts) {
        (availableAccounts + defaultAccounts).distinct()
    }
    val bgLum = ColorUtils.calculateLuminance(MaterialTheme.colorScheme.background.toArgb())
    val dark = isDarkMode ?: (bgLum < 0.5)

    // Unified Theme-Driven Tokens (Adapts to Light/Dark & Custom Palettes)
    val sheetBg = ext.cardSurface
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val textMuted = MaterialTheme.colorScheme.outline
    val trackBg = ext.cardElevated
    val opKeyBg = MaterialTheme.colorScheme.primaryContainer
    val opKeyText = MaterialTheme.colorScheme.onPrimaryContainer
    val activeAccent = MaterialTheme.colorScheme.primary
    val onActiveAccent = MaterialTheme.colorScheme.onPrimary
    val outlinedPillBg = ext.cardSurface
    val outlinedPillBorder = ext.cardBorder

    var selectedTypeTab by remember {
        mutableStateOf(
            when (initialTransaction?.type) {
                TransactionType.INCOME -> "INCOME"
                TransactionType.TRANSFER -> "TRANSFER"
                else -> when {
                    initialTransaction?.note?.startsWith("[轉帳]") == true -> "TRANSFER"
                    initialTypeTab in listOf("EXPENSE", "INCOME", "TRANSFER") -> initialTypeTab!!
                    else -> "EXPENSE"
                }
            }
        )
    }

    var accountName by remember {
        mutableStateOf(
            initialTransaction?.accountName
                ?: initialAccountName
                ?: accountOptions.firstOrNull()
                ?: "現金"
        )
    }
    var toAccountName by remember {
        mutableStateOf(
            initialTransaction?.note?.let { raw ->
                AccountCalculator.extractTransferTargetAccount(raw)
            } ?: accountOptions.firstOrNull { it != accountName } ?: "銀行帳戶"
        )
    }
    var showAccountMenu by remember { mutableStateOf(false) }
    var showToAccountMenu by remember { mutableStateOf(false) }

    var category by remember {
        mutableStateOf(
            initialTransaction?.category ?: defaultExpenseCategories.first()
        )
    }

    var expression by remember {
        mutableStateOf(
            initialTransaction?.amount?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            } ?: ""
        )
    }

    var note by remember {
        mutableStateOf(
            initialTransaction?.note?.let { raw ->
                val cleaned = raw.removePrefix("[轉帳] ").removePrefix("[轉帳]").trim()
                if (cleaned.contains(" ➔ ")) {
                    if (cleaned.contains(" • ")) cleaned.substringAfter(" • ").trim() else ""
                } else cleaned
            } ?: ""
        )
    }
    var excludeFromBudget by remember {
        mutableStateOf(initialTransaction?.deductFromPool ?: false)
    }

    var splitMode by remember {
        mutableStateOf(
            when {
                initialTransaction != null && initialTransaction.receivableAmount > 0.005 -> {
                    if (initialTransaction.receivableAmount >= initialTransaction.amount - 0.005) {
                        SplitBillMode.FULL_ADVANCE
                    } else {
                        SplitBillMode.CUSTOM_AMOUNT
                    }
                }
                else -> SplitBillMode.NONE
            }
        )
    }
    var splitHeadcount by remember { mutableIntStateOf(2) }
    var splitCustomReceivable by remember {
        mutableStateOf(initialTransaction?.receivableAmount ?: 0.0)
    }
    var splitCounterparty by remember {
        mutableStateOf(initialTransaction?.splitCounterparty ?: "")
    }
    var showSplitSetupDialog by remember { mutableStateOf(initialOpenSplitDialog) }

    var selectedDateMillis by remember {
        mutableLongStateOf(initialTransaction?.date ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCustomCategoryDialog by remember { mutableStateOf(false) }
    var customCategoryInput by remember { mutableStateOf("") }
    var customCatVersion by remember { mutableIntStateOf(0) }

    val isIncomeMode = selectedTypeTab == "INCOME"
    val userCustomCategories = remember(isIncomeMode, customCatVersion) {
        onGetCustomCategories(isIncomeMode)
    }

    val calculatedAmount = remember(expression) {
        if (expression.isBlank()) 0.0
        else evaluateExpression(expression) ?: 0.0
    }

    val effectiveReceivableAmount = remember(calculatedAmount, splitMode, splitHeadcount, splitCustomReceivable, selectedTypeTab) {
        if (selectedTypeTab != "EXPENSE" || splitMode == SplitBillMode.NONE) {
            0.0
        } else {
            computeReceivableByMode(
                totalAmount = calculatedAmount,
                mode = splitMode,
                headcount = splitHeadcount,
                customReceivable = splitCustomReceivable
            )
        }
    }

    val displayAmountString = remember(calculatedAmount, expression) {
        if (expression.isBlank()) "0"
        else if (calculatedAmount % 1.0 == 0.0) String.format(Locale.US, "%,d", calculatedAmount.toLong())
        else String.format(Locale.US, "%,.2f", calculatedAmount)
    }

    val dateDisplay = remember(selectedDateMillis, isZh) {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
        val isToday = now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        val formattedDate = SimpleDateFormat("MM/dd", Locale.getDefault()).format(Date(selectedDateMillis))
        if (isToday) {
            (if (isZh) "今天 " else "Today ") + formattedDate
        } else {
            formattedDate
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "cursor")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursorAlpha"
    )

    val typeAccentColor = when (selectedTypeTab) {
        "INCOME" -> ext.income
        "TRANSFER" -> ext.transfer
        else -> activeAccent
    }

    val doSave: (Boolean) -> Unit = { keepOpen ->
        val finalAmount = if (calculatedAmount > 0) calculatedAmount else (expression.toDoubleOrNull() ?: 0.0)
        if (finalAmount > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val transType = when (selectedTypeTab) {
                "INCOME" -> TransactionType.INCOME
                "TRANSFER" -> TransactionType.TRANSFER
                else -> TransactionType.EXPENSE
            }
            val finalCategory = if (selectedTypeTab == "TRANSFER") "轉帳" else category
            val finalNote = if (selectedTypeTab == "TRANSFER") {
                val transferHeader = "$accountName ➔ $toAccountName"
                if (note.isNotBlank()) "$transferHeader • ${note.trim()}" else transferHeader
            } else note.trim()
            val finalDeductFromPool = selectedTypeTab == "EXPENSE" && excludeFromBudget
            val finalReceivable = if (selectedTypeTab == "EXPENSE" && splitMode != SplitBillMode.NONE) {
                computeReceivableByMode(finalAmount, splitMode, splitHeadcount, splitCustomReceivable)
            } else {
                0.0
            }
            val preservedReimbursed = if (finalReceivable > 0.0 && initialTransaction != null) {
                initialTransaction.reimbursedAmount.coerceIn(0.0, finalReceivable)
            } else {
                0.0
            }
            val finalCounterparty = if (finalReceivable > 0.0) splitCounterparty.trim() else ""

            if (onConfirmSplitBill != null) {
                onConfirmSplitBill(
                    finalAmount,
                    finalCategory,
                    finalNote,
                    selectedDateMillis,
                    initialTransaction?.locationName ?: "",
                    finalDeductFromPool,
                    accountName,
                    transType,
                    finalReceivable,
                    preservedReimbursed,
                    finalCounterparty
                )
            } else {
                onConfirm(
                    finalAmount,
                    finalCategory,
                    finalNote,
                    selectedDateMillis,
                    initialTransaction?.locationName ?: "",
                    finalDeductFromPool,
                    accountName,
                    transType
                )
            }

            if (keepOpen) {
                expression = ""
                note = ""
                excludeFromBudget = false
                splitMode = SplitBillMode.NONE
                splitCustomReceivable = 0.0
                splitCounterparty = ""
            } else {
                onDismissRequest()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (dark) 0.72f else 0.45f))
                .clickable(onClick = onDismissRequest),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.94f)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = sheetBg,
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    // M3E Sheet Drag Handle Indicator
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 6.dp)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )

                    // 1. Top Bar: [✕ 記一筆 / Add Record]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onDismissRequest,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = AppStrings.get("close", language),
                                    tint = textPrimary
                                )
                            }

                            Text(
                                text = if (initialTransaction == null) {
                                    AppStrings.get("add_record", language)
                                } else {
                                    AppStrings.get("edit_record", language)
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = textPrimary,
                                modifier = Modifier.padding(start = 2.dp)
                            )
                        }
                    }

                    // 2. M3E Shape-Morphing Type Switcher (支出 / 收入 / 轉帳)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = trackBg,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val tabs = listOf(
                                Triple("EXPENSE", if (isZh) "支出" else "Expense", Icons.AutoMirrored.Filled.TrendingDown),
                                Triple("INCOME", if (isZh) "收入" else "Income", Icons.AutoMirrored.Filled.TrendingUp),
                                Triple("TRANSFER", if (isZh) "轉帳" else "Transfer", Icons.Default.SwapHoriz)
                            )
                            tabs.forEach { (typeKey, title, icon) ->
                                val isSelected = selectedTypeTab == typeKey
                                val corner by animateDpAsState(
                                    targetValue = if (isSelected) 20.dp else 10.dp,
                                    animationSpec = DebitSprings.expressiveSpatial(),
                                    label = "txTypeCorner"
                                )
                                val tabBg by animateColorAsState(
                                    targetValue = if (isSelected) activeAccent else Color.Transparent,
                                    animationSpec = DebitSprings.smoothUtility(),
                                    label = "txTypeBg"
                                )

                                Surface(
                                    shape = RoundedCornerShape(corner),
                                    color = tabBg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(corner))
                                        .clickable {
                                            if (!isSelected) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            selectedTypeTab = typeKey
                                            when (typeKey) {
                                                "INCOME" -> category = defaultIncomeCategories.first()
                                                "EXPENSE" -> if (category == "轉帳" || category in defaultIncomeCategories) category = defaultExpenseCategories.first()
                                                "TRANSFER" -> {
                                                    category = "轉帳"
                                                    if (toAccountName == accountName) {
                                                        toAccountName = accountOptions.firstOrNull { it != accountName } ?: "銀行帳戶"
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = title,
                                            tint = if (isSelected) onActiveAccent else textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = title,
                                            color = if (isSelected) onActiveAccent else textSecondary,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Expression Preview & Big Tabular Amount Display
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val hasFormula = expression.contains("+") || expression.contains("-") ||
                            expression.contains("×") || expression.contains("÷")
                        val formattedExpression = remember(expression) {
                            expression
                                .replace("+", " + ")
                                .replace("-", " - ")
                                .replace("×", " × ")
                                .replace("÷", " ÷ ")
                        }
                        Text(
                            text = if (hasFormula) formattedExpression else " ",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = textSecondary
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "NT$",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = typeAccentColor,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(
                                text = displayAmountString,
                                style = MaterialTheme.typography.displayMedium.tabular().copy(
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .width(2.5.dp)
                                    .height(30.dp)
                                    .alpha(cursorAlpha)
                                    .background(typeAccentColor)
                            )
                        }
                    }

                    // 4. Quick Info Pills Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedTypeTab == "TRANSFER") {
                            Box(modifier = Modifier.weight(1.15f)) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .clickable { showAccountMenu = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CreditCard,
                                            contentDescription = if (isZh) "轉出帳戶" else "From Account",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val fromDisplay = AppStrings.getAccountName(accountName, language)
                                        Text(
                                            text = if (isZh) "從 $fromDisplay" else "From $fromDisplay",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showAccountMenu,
                                    onDismissRequest = { showAccountMenu = false }
                                ) {
                                    accountOptions.forEach { acc ->
                                        DropdownMenuItem(
                                            text = { Text(AppStrings.getAccountName(acc, language), fontSize = 13.sp) },
                                            onClick = {
                                                accountName = acc
                                                if (toAccountName == acc) {
                                                    toAccountName = accountOptions.firstOrNull { it != acc } ?: "銀行帳戶"
                                                }
                                                showAccountMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1.15f)) {
                                Surface(
                                    shape = CircleShape,
                                    color = outlinedPillBg,
                                    border = BorderStroke(1.dp, outlinedPillBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .clickable { showToAccountMenu = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SwapHoriz,
                                            contentDescription = if (isZh) "轉入帳戶" else "To Account",
                                            tint = ext.transfer,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val toDisplay = AppStrings.getAccountName(toAccountName, language)
                                        Text(
                                            text = if (isZh) "至 $toDisplay" else "To $toDisplay",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showToAccountMenu,
                                    onDismissRequest = { showToAccountMenu = false }
                                ) {
                                    accountOptions.forEach { acc ->
                                        DropdownMenuItem(
                                            text = { Text(AppStrings.getAccountName(acc, language), fontSize = 13.sp) },
                                            onClick = {
                                                toAccountName = acc
                                                showToAccountMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .weight(if (isMultiAccountEnabled) 1f else 1.4f)
                                    .clip(CircleShape)
                                    .clickable { showCustomCategoryDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = getCategoryIcon(category),
                                        contentDescription = category,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = AppStrings.getCategoryName(category, language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (isMultiAccountEnabled) {
                                Box(modifier = Modifier.weight(1.3f)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = outlinedPillBg,
                                        border = BorderStroke(1.dp, outlinedPillBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .clickable { showAccountMenu = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CreditCard,
                                                contentDescription = if (isZh) "帳戶" else "Account",
                                                tint = textSecondary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = AppStrings.getAccountName(accountName, language),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = showAccountMenu,
                                        onDismissRequest = { showAccountMenu = false }
                                    ) {
                                        accountOptions.forEach { acc ->
                                            DropdownMenuItem(
                                                text = { Text(AppStrings.getAccountName(acc, language), fontSize = 13.sp) },
                                                onClick = {
                                                    accountName = acc
                                                    showAccountMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = outlinedPillBg,
                            border = BorderStroke(1.dp, outlinedPillBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { showDatePicker = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = AppStrings.get("select_date", language),
                                    tint = textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = dateDisplay,
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 5. Category Selection Grid OR Transfer Summary Banner
                    if (selectedTypeTab == "TRANSFER") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ext.transferContainer,
                            border = BorderStroke(1.dp, ext.transfer.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val fromName = AppStrings.getAccountName(accountName, language)
                                    val toName = AppStrings.getAccountName(toAccountName, language)
                                    Text(
                                        text = "$fromName  ➔  $toName",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ext.transfer
                                    )
                                    Text(
                                        text = if (isZh) "帳戶間資金調度，不計入當月支出預算" else "Inter-account transfer, excluded from monthly budget",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = null,
                                    tint = ext.transfer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedTypeTab == "INCOME") {
                                    if (isZh) "收入類別" else "Income Category"
                                } else {
                                    if (isZh) "消費類別" else "Expense Category"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showCustomCategoryDialog = true }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = if (isZh) "自訂類別" else "Custom Categories",
                                    tint = textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isZh) "自訂類別" else "Customize",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textSecondary
                                )
                            }
                        }

                        val baseDefaults = if (selectedTypeTab == "INCOME") {
                            defaultIncomeCategories.filter { it != "更多" }
                        } else {
                            defaultExpenseCategories.filter { it != "更多" }
                        }
                        val mergedSelectable = (baseDefaults + userCustomCategories).distinct()
                        val displayGridItems = remember(mergedSelectable, category) {
                            val topSeven = mergedSelectable.take(7).toMutableList()
                            if (category != "更多" && category !in topSeven) {
                                if (topSeven.size == 7) {
                                    topSeven[6] = category
                                } else {
                                    topSeven.add(category)
                                }
                            }
                            topSeven + "更多"
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val row1 = displayGridItems.take(4)
                            val row2 = displayGridItems.drop(4).take(4)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                row1.forEach { cat ->
                                    CategoryGridItem(
                                        iconKey = cat,
                                        displayName = AppStrings.getCategoryName(cat, language),
                                        isSelected = category == cat,
                                        activeBg = activeAccent,
                                        onActiveBg = onActiveAccent,
                                        inactiveBg = trackBg,
                                        inactiveIconTint = textPrimary,
                                        activeLabelColor = activeAccent,
                                        inactiveLabelColor = textSecondary,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (cat == "更多") {
                                                showCustomCategoryDialog = true
                                            } else {
                                                category = cat
                                            }
                                        }
                                    )
                                }
                            }

                            if (row2.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    row2.forEach { cat ->
                                        CategoryGridItem(
                                            iconKey = cat,
                                            displayName = AppStrings.getCategoryName(cat, language),
                                            isSelected = category == cat,
                                            activeBg = activeAccent,
                                            onActiveBg = onActiveAccent,
                                            inactiveBg = trackBg,
                                            inactiveIconTint = textPrimary,
                                            activeLabelColor = activeAccent,
                                            inactiveLabelColor = textSecondary,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (cat == "更多") {
                                                    showCustomCategoryDialog = true
                                                } else {
                                                    category = cat
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. Note & Split/Budget Toggles Bar
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = trackBg,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = if (isZh) "備註" else "Note",
                                tint = textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (note.isEmpty()) {
                                    Text(
                                        text = if (isZh) "輸入備註..." else "Add a note...",
                                        fontSize = 13.sp,
                                        color = textMuted
                                    )
                                }
                                BasicTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    cursorBrush = SolidColor(activeAccent),
                                    textStyle = TextStyle(
                                        fontSize = 13.sp,
                                        color = textPrimary,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (selectedTypeTab == "EXPENSE") {
                                val isSplitActive = splitMode != SplitBillMode.NONE
                                val splitPillBg = if (isSplitActive) ext.warningContainer else outlinedPillBg
                                val splitPillText = if (isSplitActive) ext.warning else textSecondary
                                Surface(
                                    shape = CircleShape,
                                    color = splitPillBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSplitActive) ext.warning.copy(alpha = 0.45f) else outlinedPillBorder
                                    ),
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .clip(CircleShape)
                                        .clickable { showSplitSetupDialog = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Groups,
                                            contentDescription = if (isZh) "拆帳代墊" else "Split Bill",
                                            tint = splitPillText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        val splitBadgeLabel = when {
                                            !isSplitActive -> if (isZh) "拆帳/代墊" else "Split"
                                            effectiveReceivableAmount > 0 -> {
                                                if (isZh) "應收 $${effectiveReceivableAmount.toInt()}" else "Due $${effectiveReceivableAmount.toInt()}"
                                            }
                                            splitMode == SplitBillMode.EQUAL_SPLIT -> {
                                                if (isZh) "AA ${splitHeadcount}人" else "AA $splitHeadcount"
                                            }
                                            else -> if (isZh) "代墊中" else "Split On"
                                        }
                                        Text(
                                            text = splitBadgeLabel,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSplitActive) FontWeight.Bold else FontWeight.Medium,
                                            color = splitPillText,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable { excludeFromBudget = !excludeFromBudget }
                                        .padding(start = 6.dp)
                                ) {
                                    Text(
                                        text = if (isZh) "不計預算" else "Excl.",
                                        fontSize = 11.sp,
                                        color = textSecondary
                                    )
                                    Checkbox(
                                        checked = excludeFromBudget,
                                        onCheckedChange = { excludeFromBudget = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = activeAccent,
                                            uncheckedColor = textSecondary,
                                            checkmarkColor = onActiveAccent
                                        ),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 7. Instrument-Panel Tactile Keypad (4x4 Calculator Grid with Haptics)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val keypadRows = listOf(
                            listOf("7", "8", "9", "÷"),
                            listOf("4", "5", "6", "×"),
                            listOf("1", "2", "3", "-"),
                            listOf(".", "0", "⌫", "+")
                        )

                        keypadRows.forEach { rowKeys ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowKeys.forEach { key ->
                                    val isOp = key in listOf("÷", "×", "-", "+")
                                    val isBack = key == "⌫"
                                    val keyBg = when {
                                        isOp -> opKeyBg
                                        isBack -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        else -> trackBg
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = keyBg,
                                        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .bouncyClickable(
                                                pressedScale = 0.94f,
                                                hapticType = HapticFeedbackType.TextHandleMove
                                            ) {
                                                when (key) {
                                                    "⌫" -> {
                                                        if (expression.isNotEmpty()) {
                                                            expression = expression.dropLast(1)
                                                        }
                                                    }
                                                    in listOf("÷", "×", "-", "+") -> {
                                                        if (expression.isNotEmpty()) {
                                                            val last = expression.last()
                                                            if (last in listOf('+', '-', '×', '÷')) {
                                                                expression = expression.dropLast(1) + key
                                                            } else {
                                                                expression += key
                                                            }
                                                        }
                                                    }
                                                    "." -> {
                                                        val lastToken = expression.split('+', '-', '×', '÷').lastOrNull() ?: ""
                                                        if (!lastToken.contains('.')) {
                                                            expression = if (expression.isEmpty()) "0." else "$expression."
                                                        }
                                                    }
                                                    else -> {
                                                        expression += key
                                                    }
                                                }
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isBack) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                    contentDescription = if (isZh) "刪除" else "Backspace",
                                                    tint = textPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = key,
                                                    style = MaterialTheme.typography.headlineSmall.tabular().copy(
                                                        fontSize = if (isOp) 22.sp else 20.sp,
                                                        fontWeight = if (isOp) FontWeight.Bold else FontWeight.SemiBold
                                                    ),
                                                    color = if (isOp) opKeyText else textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 8. Bottom Dual Action Bar: [⊕ 再記一筆] [✓ 完成儲存]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = trackBg,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .bouncyClickable { doSave(true) }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddCircleOutline,
                                    contentDescription = if (isZh) "再記一筆" else "Save & Next",
                                    tint = textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isZh) "再記一筆" else "Save & Next",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = textPrimary
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = activeAccent,
                            modifier = Modifier
                                .weight(1.35f)
                                .heightIn(min = 48.dp)
                                .bouncyClickable { doSave(false) }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = if (isZh) "完成儲存" else "Save",
                                    tint = onActiveAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (initialTransaction == null) {
                                        if (isZh) "完成儲存" else "Save"
                                    } else {
                                        AppStrings.get("update_record", language)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = onActiveAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { newDateUtcMillis ->
                            val oldCal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                            val hour = oldCal.get(Calendar.HOUR_OF_DAY)
                            val minute = oldCal.get(Calendar.MINUTE)

                            val newCal = Calendar.getInstance().apply {
                                timeInMillis = newDateUtcMillis
                                set(Calendar.HOUR_OF_DAY, hour)
                                set(Calendar.MINUTE, minute)
                            }
                            selectedDateMillis = newCal.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(AppStrings.get("confirm", language))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(AppStrings.get("cancel", language))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showSplitSetupDialog) {
        SplitBillSetupDialog(
            totalAmount = calculatedAmount,
            initialMode = splitMode,
            initialHeadcount = splitHeadcount,
            initialCustomReceivable = if (splitCustomReceivable > 0.0) splitCustomReceivable else effectiveReceivableAmount,
            initialCounterparty = splitCounterparty,
            recentCounterparties = recentSplitCounterparties,
            language = language,
            isDarkMode = dark,
            onDismissRequest = { showSplitSetupDialog = false },
            onApplySplit = { mode, count, receivable, counterparty ->
                splitMode = mode
                splitHeadcount = count
                splitCustomReceivable = receivable
                splitCounterparty = counterparty
                showSplitSetupDialog = false
            },
            onClearSplit = {
                splitMode = SplitBillMode.NONE
                splitCustomReceivable = 0.0
                splitCounterparty = ""
                showSplitSetupDialog = false
            }
        )
    }

    if (showCustomCategoryDialog) {
        val baseCats = if (isIncomeMode) defaultIncomeCategories.filter { it != "更多" } else defaultExpenseCategories.filter { it != "更多" }
        val allSelectableCats = (baseCats + userCustomCategories).distinct()

        AlertDialog(
            onDismissRequest = { showCustomCategoryDialog = false },
            containerColor = sheetBg,
            shape = RoundedCornerShape(28.dp),
            titleContentColor = textPrimary,
            textContentColor = textSecondary,
            title = {
                Text(
                    text = if (isIncomeMode) {
                        if (isZh) "選擇或新增收入類別" else "Select or Add Income Category"
                    } else {
                        if (isZh) "選擇或新增消費類別" else "Select or Add Expense Category"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (allSelectableCats.isNotEmpty()) {
                        Text(
                            text = if (isZh) "點擊選擇類別：" else "Tap to select category:",
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allSelectableCats.forEach { catItem ->
                                val isCustom = catItem in userCustomCategories
                                val isSelected = category == catItem
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) activeAccent else trackBg,
                                    border = BorderStroke(1.dp, if (isSelected) activeAccent else ext.cardBorder),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            category = catItem
                                            showCustomCategoryDialog = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = AppStrings.getCategoryName(catItem, language),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) onActiveAccent else textPrimary
                                        )
                                        if (isCustom) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = if (isZh) "刪除自訂類別" else "Delete Category",
                                                tint = if (isSelected) onActiveAccent.copy(alpha = 0.8f) else textSecondary,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable {
                                                        onRemoveCustomCategory(isIncomeMode, catItem)
                                                        if (category == catItem) {
                                                            category = baseCats.firstOrNull() ?: "餐飲"
                                                        }
                                                        customCatVersion++
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customCategoryInput,
                        onValueChange = { customCategoryInput = it },
                        label = {
                            Text(
                                if (isZh) "新增自訂類別 (例如：寵物、咖啡、訂閱...)"
                                else "New category (e.g. Pets, Coffee, Subscriptions)"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = customCategoryInput.trim()
                        if (trimmed.isNotBlank()) {
                            onAddCustomCategory(isIncomeMode, trimmed)
                            category = trimmed
                            customCatVersion++
                            customCategoryInput = ""
                        }
                        showCustomCategoryDialog = false
                    }
                ) {
                    Text(
                        text = if (customCategoryInput.isNotBlank()) {
                            if (isZh) "新增並套用" else "Add & Apply"
                        } else {
                            if (isZh) "完成" else "Done"
                        },
                        color = activeAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomCategoryDialog = false }) {
                    Text(AppStrings.get("cancel", language), color = textSecondary)
                }
            }
        )
    }
}

@Composable
private fun CategoryGridItem(
    iconKey: String,
    displayName: String,
    isSelected: Boolean,
    activeBg: Color,
    onActiveBg: Color,
    inactiveBg: Color,
    inactiveIconTint: Color,
    activeLabelColor: Color,
    inactiveLabelColor: Color,
    onClick: () -> Unit
) {
    val corner by animateDpAsState(
        targetValue = if (isSelected) 26.dp else 16.dp,
        animationSpec = DebitSprings.expressiveSpatial(),
        label = "catItemCorner"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(70.dp)
            .bouncyClickable(pressedScale = 0.94f, hapticType = null, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(corner))
                .background(if (isSelected) activeBg else inactiveBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = getCategoryIcon(iconKey),
                contentDescription = displayName,
                tint = if (isSelected) onActiveBg else inactiveIconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = displayName,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) activeLabelColor else inactiveLabelColor
        )
    }
}
