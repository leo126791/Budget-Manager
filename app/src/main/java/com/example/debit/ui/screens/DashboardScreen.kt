package com.example.debit.ui.screens

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.debit.R
import com.example.debit.data.AppLanguage
import com.example.debit.data.SavingsGoal
import com.example.debit.data.Subscription
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import com.example.debit.ui.DebitUiState
import com.example.debit.ui.DebitViewModel
import com.example.debit.ui.components.ExpensePieChartCard
import com.example.debit.ui.components.ExpenseTrendLineChartCard
import com.example.debit.ui.components.FintechSegmentedTabs
import com.example.debit.ui.components.Modern3DAllocationCard
import com.example.debit.ui.components.Modern3DStatRow
import com.example.debit.ui.dialogs.AddTransactionDialog
import com.example.debit.ui.dialogs.HelpDialog
import com.example.debit.ui.dialogs.MonthSelectorDialog
import com.example.debit.ui.dialogs.MonthlyBreakdownDialog
import com.example.debit.ui.dialogs.PendingReceivablesSheetDialog
import com.example.debit.ui.dialogs.SettleReimbursementDialog
import com.example.debit.ui.theme.DebitDesign
import com.example.debit.ui.theme.tabular
import com.example.debit.ui.utils.AppStrings
import com.example.debit.ui.utils.BackupCompareInfo
import com.example.debit.ui.utils.BackupUtils
import com.example.debit.ui.utils.DebitSprings
import com.example.debit.ui.utils.ExportUtils
import com.example.debit.ui.utils.OrganicShapeMedium
import com.example.debit.ui.utils.bouncyClickable
import com.example.debit.ui.utils.getCategoryIcon
import com.example.debit.ui.utils.getWarmTimeGreeting
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class DateGroup(
    val dateKey: String,
    val displayDate: String,
    val totalDailyExpense: Double,
    val transactions: List<Transaction>
)

fun groupTransactionsByDate(
    transactions: List<Transaction>,
    language: AppLanguage
): List<DateGroup> {
    val grouped = transactions.groupBy { tx ->
        val cal = Calendar.getInstance().apply { timeInMillis = tx.date }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    return grouped.map { (dateKey, list) ->
        val sum = list.sumOf {
            when (it.type) {
                TransactionType.EXPENSE -> it.personalExpenseAmount
                TransactionType.INCOME -> if (it.deductFromPool || it.isReimbursementIncome) 0.0 else -it.amount
                TransactionType.TRANSFER -> 0.0
            }
        }
        val firstMillis = list.firstOrNull()?.date ?: System.currentTimeMillis()
        val displayStr = formatDisplayDateHeader(firstMillis, language)
        DateGroup(
            dateKey = dateKey,
            displayDate = displayStr,
            totalDailyExpense = sum,
            transactions = list
        )
    }.sortedByDescending { it.dateKey }
}

fun formatDisplayDateHeader(timeMillis: Long, language: AppLanguage): String {
    val nowCal = Calendar.getInstance()
    val targetCal = Calendar.getInstance().apply { timeInMillis = timeMillis }

    val isToday = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)

    val tempCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = tempCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            tempCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)

    val isZh = language == AppLanguage.ZH
    val prefix = when {
        isToday -> if (isZh) "今天 " else "Today "
        isYesterday -> if (isZh) "昨日 " else "Yesterday "
        else -> ""
    }

    return if (isZh) {
        val pattern = SimpleDateFormat("MM月dd日 EEEE", Locale.TAIWAN)
        prefix + pattern.format(Date(timeMillis))
    } else {
        val pattern = SimpleDateFormat("MMM dd, EEEE", Locale.US)
        prefix + pattern.format(Date(timeMillis))
    }
}

fun parseDateKeyToMillis(dateKey: String, originalMillis: Long): Long {
    val parts = dateKey.split("-")
    if (parts.size != 3) return originalMillis
    val y = parts[0].toIntOrNull() ?: return originalMillis
    val m = parts[1].toIntOrNull() ?: return originalMillis
    val d = parts[2].toIntOrNull() ?: return originalMillis

    val calendar = Calendar.getInstance().apply { timeInMillis = originalMillis }
    calendar.set(Calendar.YEAR, y)
    calendar.set(Calendar.MONTH, m - 1)
    calendar.set(Calendar.DAY_OF_MONTH, d)
    return calendar.timeInMillis
}

fun findClosestDateHeaderKey(
    touchWindowY: Float,
    boundsMap: Map<String, Rect>
): String? {
    var closestKey: String? = null
    var minDistance = Float.MAX_VALUE

    for ((key, rect) in boundsMap) {
        val centerY = rect.center.y
        val distance = abs(centerY - touchWindowY)
        if (distance < minDistance) {
            minDistance = distance
            closestKey = key
        }
    }

    return if (minDistance <= 500f) closestKey else null
}

private data class NavTabSpec(
    val labelZh: String,
    val labelEn: String,
    val contentDescZh: String,
    val contentDescEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun M3ExpressiveDockedNavBar(
    selectedIndex: Int,
    isZh: Boolean,
    onSelect: (Int) -> Unit
) {
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary
    val haptic = LocalHapticFeedback.current

    val items = remember {
        listOf(
            NavTabSpec("概覽", "Home", "概覽", "Overview", Icons.Default.Home, Icons.Outlined.Home),
            NavTabSpec("資產", "Assets", "資產", "Assets", Icons.Default.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            NavTabSpec("統計", "Stats", "統計", "Stats", Icons.Default.PieChart, Icons.Outlined.PieChart),
            NavTabSpec("規劃", "Plan", "規劃", "Plan", Icons.Default.Savings, Icons.Outlined.Savings),
            NavTabSpec("設定", "Settings", "設定", "Settings", Icons.Default.Settings, Icons.Outlined.Settings)
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ext.cardSurface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = ext.cardBorder, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, spec ->
                    val isSelected = selectedIndex == idx
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        animationSpec = DebitSprings.smoothUtility(),
                        label = "navPillColor"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = DebitSprings.smoothUtility(),
                        label = "navContentColor"
                    )
                    val pillScale by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.88f,
                        animationSpec = DebitSprings.expressiveSpatial(),
                        label = "navPillScale"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (selectedIndex != idx) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(idx)
                                }
                            }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = pillScale
                                    scaleY = pillScale
                                }
                                .width(54.dp)
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(pillColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) spec.selectedIcon else spec.unselectedIcon,
                                contentDescription = if (isZh) spec.contentDescZh else spec.contentDescEn,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Text(
                            text = if (isZh) spec.labelZh else spec.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DebitViewModel
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val lang = uiState.appLanguage
    val isZh = lang == AppLanguage.ZH
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary

    var selectedBottomNavIndex by remember { mutableIntStateOf(0) }

    var showAddDialog by remember { mutableStateOf(false) }
    var addDialogInitialTypeTab by remember { mutableStateOf<String?>(null) }
    var addDialogInitialAccount by remember { mutableStateOf<String?>(null) }
    var addDialogOpenSplitSetup by remember { mutableStateOf(false) }
    var settlingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showPendingReceivablesSheet by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showMonthSelectorDialog by remember { mutableStateOf(false) }
    var showMonthlyBreakdownDialog by remember { mutableStateOf(false) }
    var showAddSubscriptionDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var editingSavingsGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var settingCategoryBudget by remember { mutableStateOf<Pair<String?, Double>?>(null) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var deletingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var deletingSubscription by remember { mutableStateOf<Subscription?>(null) }

    var draggingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var hoveredDateKey by remember { mutableStateOf<String?>(null) }
    var draggedItemRect by remember { mutableStateOf<Rect?>(null) }
    val dateHeaderBoundsMap = remember { mutableStateMapOf<String, Rect>() }

    var pendingBackupInfo by remember { mutableStateOf<BackupCompareInfo?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            try {
                context.contentResolver.openInputStream(it)?.use { stream ->
                    val jsonContent = stream.bufferedReader().readText()
                    val compareInfo = BackupUtils.parseCompareInfo(jsonContent, uiState.allTransactions.ifEmpty { uiState.transactions })
                    pendingBackupInfo = compareInfo
                }
            } catch (_: Exception) {
                Toast.makeText(context, if (isZh) "無法讀取選取的備份檔案" else "Failed to read backup file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val groupedTransactions = remember(uiState.filteredTransactions, lang) {
        groupTransactionsByDate(uiState.filteredTransactions, lang)
    }

    val headerMonthDisplay = if (isZh)
        "${uiState.currentYearMonth.replace("-", "年")}月概覽"
    else
        "Overview (${uiState.currentYearMonth})"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (selectedBottomNavIndex == 4) {
                TopAppBar(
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
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isZh) "設定 (Settings)" else "Settings",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showHelpDialog = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = if (isZh) "說明" else "Help",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            } else {
                val isAssetsTab = selectedBottomNavIndex == 1
                TopAppBar(
                    title = {
                        Row(
                            modifier = if (isAssetsTab) Modifier else Modifier.bouncyClickable { showMonthSelectorDialog = true },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, ext.cardBorder),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_piggy_bank),
                                        contentDescription = "App Logo",
                                        tint = primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Budget Manager",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (isAssetsTab) {
                                    Text(
                                        text = if (isZh) "淨資產與各帳戶餘額總覽" else "Net Worth & Account Balances",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = headerMonthDisplay,
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            color = primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "切換月份",
                                            tint = primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showHelpDialog = true },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = if (isZh) "說明" else "Help",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = { selectedBottomNavIndex = 4 },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = AppStrings.get("settings", lang),
                                tint = primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        bottomBar = {
            M3ExpressiveDockedNavBar(
                selectedIndex = selectedBottomNavIndex,
                isZh = isZh,
                onSelect = { selectedBottomNavIndex = it }
            )
        },
        floatingActionButton = {
            if (selectedBottomNavIndex != 4) {
                ExtendedFloatingActionButton(
                    onClick = {
                        addDialogInitialTypeTab = null
                        addDialogInitialAccount = null
                        showAddDialog = true
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = if (isZh) "記一筆" else "Add Record",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    },
                    text = {
                        Text(
                            text = if (isZh) "記一筆" else "Add",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    },
                    shape = CircleShape,
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedBottomNavIndex,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally { width -> width / 4 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally { width -> -width / 4 } + fadeOut(tween(220)))
                } else {
                    (slideInHorizontally { width -> -width / 4 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally { width -> width / 4 } + fadeOut(tween(220)))
                }.using(SizeTransform(clip = false))
            },
            label = "BottomNavTabTransition",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { tabIndex ->
            when (tabIndex) {
                0 -> {
                    // Tab 0: Overview & Transactions
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(
                                text = getWarmTimeGreeting(lang),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }

                        // 0. Search Bar (Clean Pill Bar, No Raw Emoji)
                        if (uiState.isSearchEnabled) {
                            item {
                                OutlinedTextField(
                                    value = uiState.searchQuery,
                                    onValueChange = { viewModel.setSearchQuery(it) },
                                    placeholder = {
                                        Text(
                                            text = if (lang == AppLanguage.ZH) "搜尋備註、地點、類別或帳戶..." else "Search notes, locations, accounts...",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "搜尋",
                                            tint = primary
                                        )
                                    },
                                    trailingIcon = {
                                        if (uiState.searchQuery.isNotBlank()) {
                                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                                Icon(Icons.Default.Close, contentDescription = "清除")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = CircleShape,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = ext.cardSurface,
                                        unfocusedContainerColor = ext.cardSurface,
                                        focusedBorderColor = primary,
                                        unfocusedBorderColor = ext.cardBorder
                                    )
                                )
                            }
                        }

                        // Historical Month Banner
                        if (!uiState.isCurrentMonth) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, ext.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${AppStrings.get("viewing_history", lang)} (${uiState.currentYearMonth})",
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            color = primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(onClick = { viewModel.resetToCurrentMonth() }) {
                                            Text(
                                                text = AppStrings.get("return_current_month", lang),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Signature Editorial Vault Budget Card
                        item {
                            BudgetOverviewCard(
                                totalBudget = uiState.totalBudgetLimit,
                                totalExpense = uiState.totalExpense,
                                todayExpense = uiState.todayExpense,
                                remainingBudget = uiState.remainingBudget,
                                progress = uiState.totalBudgetProgress,
                                isOverBudget = uiState.isOverBudget,
                                isNearLimit = uiState.isNearBudgetLimit,
                                language = lang,
                                onOpenBudgetSettings = { selectedBottomNavIndex = 4 },
                                onOpenMonthlyBreakdown = { showMonthlyBreakdownDialog = true }
                            )
                        }

                        // Pending Split Bill / Reimbursements Callout Banner
                        if (uiState.pendingReceivablesTotal > 0.005) {
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bouncyClickable { showPendingReceivablesSheet = true },
                                    shape = RoundedCornerShape(20.dp),
                                    color = ext.warningContainer,
                                    border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = ext.cardSurface,
                                                modifier = Modifier.size(38.dp)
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
                                                    text = if (isZh) {
                                                        "待收回代墊款項  NT$ ${String.format(Locale.getDefault(), "%,.0f", uiState.pendingReceivablesTotal)}"
                                                    } else {
                                                        "Pending Reimbursements  NT$ ${String.format(Locale.getDefault(), "%,.0f", uiState.pendingReceivablesTotal)}"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall.tabular(),
                                                    color = ext.warning
                                                )
                                                Text(
                                                    text = if (isZh) {
                                                        "共 ${uiState.pendingReceivableItems.size} 筆聚餐／代買尚未收齊，點擊一鍵沖銷"
                                                    } else {
                                                        "${uiState.pendingReceivableItems.size} unsettled split bills • Tap to settle"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = CircleShape,
                                            color = primary
                                        ) {
                                            Text(
                                                text = if (isZh) "一鍵沖銷 ›" else "Settle ›",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Recent Transactions Section Header
                        item {
                            Text(
                                text = AppStrings.get("records_breakdown", lang),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 8.dp, start = 2.dp)
                            )
                        }

                        // Grouped Transactions By Date
                        if (groupedTransactions.isEmpty()) {
                            item {
                                EmptyTransactionsCard(language = lang, onAddClick = {
                                    addDialogInitialTypeTab = null
                                    addDialogInitialAccount = null
                                    showAddDialog = true
                                })
                            }
                        } else {
                            groupedTransactions.forEach { group ->
                                item(key = "header_${group.dateKey}") {
                                    DateHeaderItem(
                                        group = group,
                                        language = lang,
                                        isHovered = hoveredDateKey == group.dateKey,
                                        onBoundsMeasured = { rect ->
                                            dateHeaderBoundsMap[group.dateKey] = rect
                                        }
                                    )
                                }

                                items(
                                    items = group.transactions,
                                    key = { it.id }
                                ) { transaction ->
                                    val isBeingDragged = draggingTransaction?.id == transaction.id

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { coordinates ->
                                                if (isBeingDragged && draggedItemRect == null) {
                                                    draggedItemRect = coordinates.boundsInWindow()
                                                }
                                            }
                                            .graphicsLayer {
                                                if (isBeingDragged) {
                                                    translationX = dragOffset.x
                                                    translationY = dragOffset.y
                                                    alpha = 0.72f
                                                    scaleX = 1.02f
                                                    scaleY = 1.02f
                                                    shadowElevation = 16f
                                                }
                                            }
                                    ) {
                                        TransactionItem(
                                            transaction = transaction,
                                            language = lang,
                                            isDragDateReorderEnabled = uiState.isDragDateReorderEnabled,
                                            onStartDrag = {
                                                draggingTransaction = transaction
                                                dragOffset = Offset.Zero
                                                hoveredDateKey = null
                                                draggedItemRect = null
                                            },
                                            onDrag = { dragAmount ->
                                                dragOffset += dragAmount
                                                val startRect = draggedItemRect
                                                if (startRect != null) {
                                                    val currentTouchY = startRect.center.y + dragOffset.y
                                                    hoveredDateKey = findClosestDateHeaderKey(currentTouchY, dateHeaderBoundsMap)
                                                }
                                            },
                                            onEndDrag = {
                                                if (draggingTransaction != null && hoveredDateKey != null) {
                                                    val newDateMillis = parseDateKeyToMillis(hoveredDateKey!!, draggingTransaction!!.date)
                                                    viewModel.moveTransactionToDate(draggingTransaction!!, newDateMillis)
                                                }
                                                draggingTransaction = null
                                                dragOffset = Offset.Zero
                                                hoveredDateKey = null
                                                draggedItemRect = null
                                            },
                                            onEdit = { editingTransaction = transaction },
                                            onQuickSettle = if (transaction.hasSplitBill && !transaction.isSplitSettled) {
                                                { settlingTransaction = transaction }
                                            } else null,
                                            onDelete = {
                                                if (uiState.isConfirmDeleteEnabled) {
                                                    deletingTransaction = transaction
                                                } else {
                                                    viewModel.deleteTransaction(transaction)
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(96.dp))
                            }
                        }
                    }
                }

                1 -> {
                    // Tab 1: Account Balances & Net Worth Overview
                    AssetsScreenContent(
                        uiState = uiState,
                        lang = lang,
                        onQuickTransfer = { fromAccount ->
                            addDialogInitialTypeTab = "TRANSFER"
                            addDialogInitialAccount = fromAccount
                            addDialogOpenSplitSetup = false
                            showAddDialog = true
                        },
                        onQuickRecordForAccount = { accountName ->
                            addDialogInitialTypeTab = "EXPENSE"
                            addDialogInitialAccount = accountName
                            addDialogOpenSplitSetup = false
                            showAddDialog = true
                        },
                        onSaveAccountConfig = { name, initialBalance, includeInNetWorth, kind ->
                            viewModel.upsertAccountConfig(name, initialBalance, includeInNetWorth, kind)
                        },
                        onDeleteAccountConfig = { name ->
                            viewModel.deleteAccountConfig(name)
                        },
                        onEditTransaction = { tx ->
                            editingTransaction = tx
                        },
                        onSettleReimbursement = { tx, settleAmt, recvAcc, note ->
                            viewModel.settleReimbursement(
                                targetTransaction = tx,
                                settleAmount = settleAmt,
                                receivingAccount = recvAcc,
                                extraNote = note
                            )
                            val msg = if (isZh) {
                                "已沖銷收款 +$${settleAmt.toInt()} 入帳至 ${AppStrings.getAccountName(recvAcc, lang)}！"
                            } else {
                                "Settled +$${settleAmt.toInt()} into ${AppStrings.getAccountName(recvAcc, lang)}!"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        onQuickSplitBill = {
                            addDialogInitialTypeTab = "EXPENSE"
                            addDialogInitialAccount = null
                            addDialogOpenSplitSetup = true
                            showAddDialog = true
                        }
                    )
                }

                2 -> {
                    // Tab 2: Analytics & Charts
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(2.dp)) }

                        if ((uiState.totalExpense > 0 || uiState.totalBudgetLimit > 0) && uiState.categoryExpenses.isNotEmpty()) {
                            item {
                                ExpensePieChartCard(
                                    categoryExpenses = uiState.categoryExpenses,
                                    totalExpense = uiState.totalExpense,
                                    totalBudget = uiState.totalBudgetLimit,
                                    transactions = uiState.transactions,
                                    language = lang,
                                    selectedYearMonth = uiState.currentYearMonth,
                                    isDarkMode = uiState.isDarkMode
                                )
                            }
                        } else {
                            item {
                                EmptyTransactionsCard(language = lang, onAddClick = {
                                    addDialogInitialTypeTab = null
                                    addDialogInitialAccount = null
                                    showAddDialog = true
                                })
                            }
                        }

                        // Trend Line Chart Card
                        item {
                            ExpenseTrendLineChartCard(
                                transactions = uiState.allTransactions.ifEmpty { uiState.transactions },
                                language = lang,
                                selectedYearMonth = uiState.currentYearMonth,
                                isDarkMode = uiState.isDarkMode
                            )
                        }

                        // Net Savings Overview Card (Crisp Vector Badges, Zero Raw Emojis)
                        if (uiState.isIncomeTrackingEnabled) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                                    border = BorderStroke(1.dp, ext.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 18.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Income
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                                    contentDescription = null,
                                                    tint = ext.income,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (lang == AppLanguage.ZH) "總收入" else "Income",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "$${String.format(Locale.getDefault(), "%,.0f", uiState.totalIncome)}",
                                                style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.ExtraBold),
                                                color = ext.income
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(32.dp)
                                                .background(ext.cardBorder)
                                        )

                                        // Expenses
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                                                    contentDescription = null,
                                                    tint = ext.expense,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (lang == AppLanguage.ZH) "總支出" else "Expenses",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "$${String.format(Locale.getDefault(), "%,.0f", uiState.totalExpense)}",
                                                style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.ExtraBold),
                                                color = ext.expense
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(32.dp)
                                                .background(ext.cardBorder)
                                        )

                                        // Net Savings
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Savings,
                                                    contentDescription = null,
                                                    tint = if (uiState.netSavings >= 0) primary else ext.expense,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (lang == AppLanguage.ZH) "本月淨儲蓄" else "Net Savings",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            val netColor = if (uiState.netSavings >= 0) primary else ext.expense
                                            val signStr = if (uiState.netSavings >= 0) "+" else ""
                                            Text(
                                                text = "$signStr$${String.format(Locale.getDefault(), "%,.0f", uiState.netSavings)}",
                                                style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.ExtraBold),
                                                color = netColor
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.isModern3DUiEnabled) {
                            item {
                                Modern3DStatRow(
                                    totalExpense = uiState.totalExpense,
                                    totalBudget = uiState.totalBudgetLimit,
                                    remainingBudget = uiState.remainingBudget,
                                    language = lang
                                )
                            }

                            item {
                                Modern3DAllocationCard(
                                    categoryExpenses = uiState.categoryExpenses,
                                    totalExpense = uiState.totalExpense,
                                    language = lang
                                )
                            }
                        }

                        item { Spacer(modifier = Modifier.height(96.dp)) }
                    }
                }

                3 -> {
                    // Tab 3: Planning (小金庫與夢想存錢目標 + 各分類預算設定與監控)
                    PlanningScreenContent(
                        uiState = uiState,
                        lang = lang,
                        onAddGoal = { showAddGoalDialog = true },
                        onEditGoal = { goal -> editingSavingsGoal = goal },
                        onAddSubscription = { showAddSubscriptionDialog = true },
                        onDeleteSubscription = { sub ->
                            if (uiState.isConfirmDeleteEnabled) {
                                deletingSubscription = sub
                            } else {
                                viewModel.deleteSubscription(sub)
                            }
                        },
                        onDeleteGoal = { goal ->
                            viewModel.deleteSavingsGoal(goal)
                        },
                        onOpenSetBudget = { cat, currentLimit ->
                            settingCategoryBudget = Pair(cat, currentLimit)
                        }
                    )
                }

                4 -> {
                    // Tab 4: Settings Screen
                    SettingsScreen(
                        initialTotalBudget = uiState.totalBudgetLimit,
                        currentThemeColor = uiState.themeColor,
                        currentThemePaletteEnabled = uiState.isThemePaletteEnabled,
                        currentCustomColorHex = uiState.customColorHex,
                        currentDarkMode = uiState.isDarkMode,
                        currentLanguage = uiState.appLanguage,
                        currentBetaTestingEnabled = uiState.isBetaTestingEnabled,
                        currentGooglePayListenerEnabled = uiState.isGooglePayListenerEnabled,
                        currentDailyReminderEnabled = uiState.isDailyReminderEnabled,
                        reminderTimes = uiState.reminderTimes,
                        currentConfirmDeleteEnabled = uiState.isConfirmDeleteEnabled,
                        currentIncomeTrackingEnabled = uiState.isIncomeTrackingEnabled,
                        currentSearchEnabled = uiState.isSearchEnabled,
                        currentSubscriptionEnabled = uiState.isSubscriptionEnabled,
                        currentMultiAccountEnabled = uiState.isMultiAccountEnabled,
                        currentModern3DUiEnabled = uiState.isModern3DUiEnabled,
                        currentDragDateReorderEnabled = uiState.isDragDateReorderEnabled,
                        currentAutoBackupEnabled = uiState.autoBackupEnabled,
                        lastAutoBackupTime = uiState.lastAutoBackupTime,
                        isEmbedded = true,
                        onDailyReminderMasterChange = { enabled ->
                            viewModel.setDailyReminderMasterEnabled(enabled)
                        },
                        onAddReminderTime = { h, m ->
                            viewModel.addReminderTime(h, m)
                        },
                        onDeleteReminderTime = { reminder ->
                            viewModel.deleteReminderTime(reminder)
                        },
                        onToggleReminderTime = { reminder, enabled ->
                            viewModel.toggleReminderTime(reminder, enabled)
                        },
                        onConfirmDeleteChange = { enabled ->
                            viewModel.setConfirmDeleteEnabled(enabled)
                        },
                        onDarkModeChange = { dark ->
                            viewModel.setDarkMode(dark)
                        },
                        onSaveSettings = { budgetLimit, color, language, betaTesting, gPay, incomeTracking, search, subscription, multiAccount, modern3D, dragDateReorder, autoBackup, themePalette, customColor ->
                            viewModel.saveSettings(
                                budgetLimit = budgetLimit,
                                color = color,
                                language = language,
                                betaTestingEnabled = betaTesting,
                                googlePayListenerEnabled = gPay,
                                incomeTrackingEnabled = incomeTracking,
                                searchEnabled = search,
                                subscriptionEnabled = subscription,
                                multiAccountEnabled = multiAccount,
                                modern3DUiEnabled = modern3D,
                                dragDateReorderEnabled = dragDateReorder,
                                autoBackupEnabled = autoBackup,
                                themePaletteEnabled = themePalette,
                                customColorHex = customColor
                            )
                        },
                        onExportReport = {
                            ExportUtils.exportTransactionsToCsv(context, uiState.allTransactions.ifEmpty { uiState.transactions }, uiState.appLanguage)
                        },
                        onBackupToGoogleDrive = {
                            viewModel.backupAllDataToGoogleDrive(context)
                        },
                        onRestoreFromGoogleDrive = {
                            filePickerLauncher.launch("*/*")
                        },
                        onReplayOnboarding = {
                            viewModel.resetOnboarding()
                        },
                        onDismissRequest = { selectedBottomNavIndex = 0 }
                    )
                }
            }
        }
    }

    if (showHelpDialog) {
        HelpDialog(
            language = lang,
            onDismissRequest = { showHelpDialog = false },
            onReplayOnboarding = {
                viewModel.resetOnboarding()
            }
        )
    }

    if (showAddDialog) {
        AddTransactionDialog(
            language = lang,
            isDarkMode = uiState.isDarkMode,
            initialTransaction = null,
            initialTypeTab = addDialogInitialTypeTab,
            initialAccountName = addDialogInitialAccount,
            initialOpenSplitDialog = addDialogOpenSplitSetup,
            recentSplitCounterparties = uiState.recentSplitCounterparties,
            availableAccounts = uiState.availableAccountNames,
            isMultiAccountEnabled = uiState.isMultiAccountEnabled || addDialogInitialTypeTab == "TRANSFER" || addDialogInitialAccount != null,
            isIncomeTrackingEnabled = uiState.isIncomeTrackingEnabled,
            onGetCustomSubCategories = { category -> viewModel.getCustomSubCategories(category) },
            onAddCustomSubCategory = { category, sub -> viewModel.addCustomSubCategory(category, sub) },
            onGetCustomCategories = { isInc -> viewModel.getCustomCategories(isInc) },
            onAddCustomCategory = { isInc, name -> viewModel.addCustomCategory(isInc, name) },
            onRemoveCustomCategory = { isInc, name -> viewModel.removeCustomCategory(isInc, name) },
            onDismissRequest = {
                showAddDialog = false
                addDialogInitialTypeTab = null
                addDialogInitialAccount = null
                addDialogOpenSplitSetup = false
            },
            onConfirmSplitBill = { amount, category, note, date, locationName, deductFromPool, accountName, type, receivableAmount, reimbursedAmount, splitCounterparty ->
                viewModel.addTransaction(
                    amount = amount,
                    category = category,
                    note = note,
                    date = date,
                    locationName = locationName,
                    deductFromPool = deductFromPool,
                    accountName = accountName,
                    type = type,
                    receivableAmount = receivableAmount,
                    reimbursedAmount = reimbursedAmount,
                    splitCounterparty = splitCounterparty
                )
                addDialogInitialTypeTab = null
                addDialogInitialAccount = null
                addDialogOpenSplitSetup = false
            }
        )
    }

    if (editingTransaction != null) {
        AddTransactionDialog(
            language = lang,
            isDarkMode = uiState.isDarkMode,
            initialTransaction = editingTransaction,
            recentSplitCounterparties = uiState.recentSplitCounterparties,
            availableAccounts = uiState.availableAccountNames,
            isMultiAccountEnabled = uiState.isMultiAccountEnabled,
            isIncomeTrackingEnabled = uiState.isIncomeTrackingEnabled,
            onGetCustomSubCategories = { category -> viewModel.getCustomSubCategories(category) },
            onAddCustomSubCategory = { category, sub -> viewModel.addCustomSubCategory(category, sub) },
            onGetCustomCategories = { isInc -> viewModel.getCustomCategories(isInc) },
            onAddCustomCategory = { isInc, name -> viewModel.addCustomCategory(isInc, name) },
            onRemoveCustomCategory = { isInc, name -> viewModel.removeCustomCategory(isInc, name) },
            onDismissRequest = { editingTransaction = null },
            onConfirmSplitBill = { amount, category, note, date, locationName, deductFromPool, accountName, type, receivableAmount, reimbursedAmount, splitCounterparty ->
                viewModel.updateTransaction(
                    id = editingTransaction!!.id,
                    amount = amount,
                    category = category,
                    note = note,
                    date = date,
                    locationName = locationName,
                    deductFromPool = deductFromPool,
                    accountName = accountName,
                    type = type,
                    receivableAmount = receivableAmount,
                    reimbursedAmount = reimbursedAmount,
                    splitCounterparty = splitCounterparty,
                    reimbursementTargetId = editingTransaction!!.reimbursementTargetId
                )
                editingTransaction = null
            }
        )
    }

    if (showPendingReceivablesSheet) {
        PendingReceivablesSheetDialog(
            pendingItems = uiState.pendingReceivableItems,
            settledItems = uiState.settledReceivableItems,
            totalPendingAmount = uiState.pendingReceivablesTotal,
            language = lang,
            isDarkMode = uiState.isDarkMode,
            onSettleClick = { tx ->
                showPendingReceivablesSheet = false
                settlingTransaction = tx
            },
            onEditTransaction = { tx ->
                showPendingReceivablesSheet = false
                editingTransaction = tx
            },
            onDismissRequest = { showPendingReceivablesSheet = false }
        )
    }

    if (settlingTransaction != null) {
        val target = settlingTransaction!!
        SettleReimbursementDialog(
            transaction = target,
            availableAccounts = uiState.availableAccountNames,
            language = lang,
            isDarkMode = uiState.isDarkMode,
            onDismissRequest = { settlingTransaction = null },
            onConfirmSettle = { settleAmt, recvAcc, note ->
                viewModel.settleReimbursement(
                    targetTransaction = target,
                    settleAmount = settleAmt,
                    receivingAccount = recvAcc,
                    extraNote = note
                )
                settlingTransaction = null
                val msg = if (isZh) {
                    "已沖銷收款 +$${settleAmt.toInt()} 入帳至 ${AppStrings.getAccountName(recvAcc, lang)}！"
                } else {
                    "Settled +$${settleAmt.toInt()} into ${AppStrings.getAccountName(recvAcc, lang)}!"
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (deletingTransaction != null) {
        val tx = deletingTransaction!!
        val amountSign = when (tx.type) {
            TransactionType.INCOME -> "+"
            TransactionType.TRANSFER -> "⇄ "
            TransactionType.EXPENSE -> "-"
        }
        AlertDialog(
            onDismissRequest = { deletingTransaction = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = ext.cardSurface,
            title = {
                Text(
                    text = if (isZh) "確定要刪除這筆紀錄嗎？" else "Delete Record?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = if (isZh)
                        "刪除後將無法恢復：${tx.category} $amountSign$${tx.amount.toInt()}"
                    else
                        "This record will be permanently deleted: ${tx.category} $amountSign$${tx.amount.toInt()}"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTransaction(tx)
                        deletingTransaction = null
                    }
                ) {
                    Text(
                        text = if (isZh) "確定刪除" else "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTransaction = null }) {
                    Text(AppStrings.get("cancel", lang))
                }
            }
        )
    }

    if (deletingSubscription != null) {
        val sub = deletingSubscription!!
        val isIncome = sub.type == TransactionType.INCOME
        val amountSign = if (isIncome) "+" else "-"
        AlertDialog(
            onDismissRequest = { deletingSubscription = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = ext.cardSurface,
            title = {
                Text(
                    text = if (isZh) "確定要刪除此固定收支嗎？" else "Delete Recurring Item?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = if (isZh)
                        "刪除後將停止自動扣款/入帳：${sub.name} $amountSign$${sub.amount.toInt()}"
                    else
                        "This recurring item will be deleted: ${sub.name} $amountSign$${sub.amount.toInt()}"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSubscription(sub)
                        deletingSubscription = null
                    }
                ) {
                    Text(
                        text = if (isZh) "確定刪除" else "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSubscription = null }) {
                    Text(AppStrings.get("cancel", lang))
                }
            }
        )
    }

    if (showMonthSelectorDialog) {
        MonthSelectorDialog(
            currentSelectedMonth = uiState.currentYearMonth,
            availableMonths = uiState.availableMonths,
            language = lang,
            onSelectMonth = { monthStr -> viewModel.selectYearMonth(monthStr) },
            onResetToCurrentMonth = { viewModel.resetToCurrentMonth() },
            onDismissRequest = { showMonthSelectorDialog = false }
        )
    }

    if (showMonthlyBreakdownDialog) {
        MonthlyBreakdownDialog(
            currentYearMonth = uiState.currentYearMonth,
            dateGroups = groupedTransactions,
            totalExpense = uiState.totalExpense,
            language = lang,
            onDismissRequest = { showMonthlyBreakdownDialog = false }
        )
    }

    if (showAddSubscriptionDialog) {
        AddSubscriptionDialog(
            language = lang,
            onDismissRequest = { showAddSubscriptionDialog = false },
            onSaveSubscription = { name, amount, billingDay, billingMonth, isAnnual, type, category, isCustomInterval, intervalDays, billingHour, billingMinute ->
                viewModel.addSubscription(
                    name = name,
                    amount = amount,
                    billingDay = billingDay,
                    billingMonth = billingMonth,
                    isAnnual = isAnnual,
                    type = type,
                    category = category,
                    isCustomInterval = isCustomInterval,
                    intervalDays = intervalDays,
                    billingHour = billingHour,
                    billingMinute = billingMinute
                )
            }
        )
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            language = lang,
            onDismissRequest = { showAddGoalDialog = false },
            onConfirm = { title, target, current ->
                viewModel.addSavingsGoal(title, target, current)
            }
        )
    }

    if (editingSavingsGoal != null) {
        EditSavingsGoalDialog(
            language = lang,
            goal = editingSavingsGoal!!,
            onDismissRequest = { editingSavingsGoal = null },
            onConfirm = { updatedGoal ->
                viewModel.updateSavingsGoal(updatedGoal)
            }
        )
    }

    if (settingCategoryBudget != null) {
        val (cat, currentLimit) = settingCategoryBudget!!
        val allBudgetCategories = remember(uiState.transactions) {
            (listOf("餐飲", "交通", "購物", "娛樂", "居家", "醫療", "進修") + viewModel.getCustomCategories(false) + listOf("更多")).distinct()
        }
        SetCategoryBudgetDialog(
            language = lang,
            categoryName = cat,
            currentLimit = currentLimit,
            availableCategories = allBudgetCategories,
            onDismissRequest = { settingCategoryBudget = null },
            onConfirm = { targetCat, limit ->
                viewModel.setCategoryBudget(targetCat, limit)
            },
            onDelete = { targetCat ->
                viewModel.deleteCategoryBudget(targetCat)
            }
        )
    }

    if (pendingBackupInfo != null) {
        val info = pendingBackupInfo!!
        val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(info.exportDate))

        AlertDialog(
            onDismissRequest = { pendingBackupInfo = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = ext.cardSurface,
            title = {
                Text(
                    text = if (isZh) "雲端備份與本地資料比對" else "Backup Comparison",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isZh) "備份建立時間：$dateStr" else "Backup Date: $dateStr",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.cardElevated,
                        border = BorderStroke(1.dp, ext.cardBorder),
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
                                Text(if (isZh) "項目" else "Item", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                Text(if (isZh) "雲端備份" else "Cloud", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = primary)
                                Text(if (isZh) "本地資料" else "Local", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }

                            HorizontalDivider(color = ext.cardBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isZh) "總紀錄筆數" else "Total Records", style = MaterialTheme.typography.bodyMedium)
                                Text("${info.cloudTxCount} 筆", fontWeight = FontWeight.Bold, color = primary, style = MaterialTheme.typography.bodyMedium.tabular())
                                Text("${info.localTxCount} 筆", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium.tabular())
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isZh) "總支出金額" else "Total Expense", style = MaterialTheme.typography.bodyMedium)
                                Text("$${String.format(Locale.getDefault(), "%,.0f", info.cloudTotalExpense)}", fontWeight = FontWeight.Bold, color = primary, style = MaterialTheme.typography.bodyMedium.tabular())
                                Text("$${String.format(Locale.getDefault(), "%,.0f", info.localTotalExpense)}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium.tabular())
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isZh) "總收入金額" else "Total Income", style = MaterialTheme.typography.bodyMedium)
                                Text("$${String.format(Locale.getDefault(), "%,.0f", info.cloudTotalIncome)}", fontWeight = FontWeight.Bold, color = ext.income, style = MaterialTheme.typography.bodyMedium.tabular())
                                Text("$${String.format(Locale.getDefault(), "%,.0f", info.localTotalIncome)}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium.tabular())
                            }
                        }
                    }

                    if (info.hasSettings || info.cloudSubscriptionCount > 0) {
                        Text(
                            text = if (isZh)
                                "備份檔案包含：所有月份紀錄、固定收支(${info.cloudSubscriptionCount}筆) 及完整系統設定偏好。"
                            else
                                "Backup includes: all monthly history, recurring items (${info.cloudSubscriptionCount}), and system preferences.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.income,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (info.uniqueCloudCount > 0) {
                        Text(
                            text = if (isZh)
                                "比對結果：雲端包含 ${info.uniqueCloudCount} 筆本地尚未記錄的新資料。"
                            else
                                "Cloud backup contains ${info.uniqueCloudCount} new records not in local data.",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = if (isZh)
                                "比對結果：本地資料與雲端備份紀錄一致。"
                            else
                                "Local data matches cloud backup.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.restoreBackupJson(info.jsonContent, overwrite = false) { count ->
                                val msg = if (isZh) "已成功合併 $count 筆紀錄及系統設定！" else "Successfully merged $count records and settings!"
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                            pendingBackupInfo = null
                        },
                        shape = CircleShape
                    ) {
                        Text(if (isZh) "合併雲端資料" else "Merge Cloud", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.restoreBackupJson(info.jsonContent, overwrite = true) { count ->
                                val msg = if (isZh) "已成功覆蓋還原 $count 筆紀錄及系統設定！" else "Successfully restored $count records and settings!"
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                            pendingBackupInfo = null
                        },
                        shape = CircleShape
                    ) {
                        Text(if (isZh) "覆蓋本地資料" else "Overwrite Local", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBackupInfo = null }) {
                    Text(AppStrings.get("cancel", lang))
                }
            }
        )
    }
}

@Composable
fun DateHeaderItem(
    group: DateGroup,
    language: AppLanguage,
    isHovered: Boolean,
    onBoundsMeasured: (Rect) -> Unit
) {
    val backgroundColor = if (isHovered)
        MaterialTheme.colorScheme.primaryContainer
    else
        Color.Transparent

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp)
            .onGloballyPositioned { coordinates ->
                onBoundsMeasured(coordinates.boundsInWindow())
            },
        color = backgroundColor,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = group.displayDate.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val sign = if (group.totalDailyExpense > 0) "-" else "+"
            val absAmount = abs(group.totalDailyExpense)
            Text(
                text = "$sign$${String.format(Locale.getDefault(), "%,.0f", absAmount)}",
                style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun TransactionItem(
    transaction: Transaction,
    language: AppLanguage,
    isDragDateReorderEnabled: Boolean = true,
    onStartDrag: () -> Unit = {},
    onDrag: (Offset) -> Unit = {},
    onEndDrag: () -> Unit = {},
    onEdit: () -> Unit,
    onQuickSettle: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary

    val amountPrefix = when (transaction.type) {
        TransactionType.EXPENSE -> "-"
        TransactionType.INCOME -> "+"
        TransactionType.TRANSFER -> "⇄ "
    }
    val amountColor = when (transaction.type) {
        TransactionType.EXPENSE -> MaterialTheme.colorScheme.onSurface
        TransactionType.INCOME -> ext.income
        TransactionType.TRANSFER -> ext.transfer
    }
    val (iconTint, iconBg) = when (transaction.type) {
        TransactionType.EXPENSE -> primary to MaterialTheme.colorScheme.primaryContainer
        TransactionType.INCOME -> ext.income to ext.incomeContainer
        TransactionType.TRANSFER -> ext.transfer to ext.transferContainer
    }

    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val timeStr = timeFormat.format(Date(transaction.date))

    val modifierWithDrag = if (isDragDateReorderEnabled) {
        Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onStartDrag() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount)
                    },
                    onDragEnd = { onEndDrag() },
                    onDragCancel = { onEndDrag() }
                )
            }
    } else {
        Modifier.fillMaxWidth()
    }

    Surface(
        modifier = modifierWithDrag
            .bouncyClickable { onEdit() },
        shape = RoundedCornerShape(18.dp),
        color = ext.cardSurface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = iconBg,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = getCategoryIcon(transaction.category),
                            contentDescription = transaction.category,
                            tint = iconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val localizedCategory = AppStrings.getCategoryName(transaction.category, language)
                    val localizedNote = transaction.note.split(" • ").joinToString(" • ") { part ->
                        AppStrings.getSubCategoryName(part, language)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = localizedCategory,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (transaction.type == TransactionType.EXPENSE && transaction.deductFromPool) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ext.cardSubtle
                            ) {
                                Text(
                                    text = if (isZh) "不計入預算" else "Excl.",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (transaction.hasSplitBill) {
                            if (!transaction.isSplitSettled) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ext.warningContainer
                                ) {
                                    Text(
                                        text = if (isZh) "待收 $${transaction.remainingReceivable.toInt()}" else "Due $${transaction.remainingReceivable.toInt()}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ext.warning,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ext.incomeContainer
                                ) {
                                    Text(
                                        text = if (isZh) "✓ 已收齊" else "✓ Settled",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ext.income,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        } else if (transaction.isReimbursementIncome) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (isZh) "不計收入" else "Reimb.",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    val noteSubtitle = buildString {
                        if (transaction.hasSplitBill) {
                            append(if (isZh) "自付 $${transaction.personalExpenseAmount.toInt()}" else "Own $${transaction.personalExpenseAmount.toInt()}")
                            if (transaction.splitCounterparty.isNotBlank()) {
                                append(" • ${transaction.splitCounterparty}")
                            }
                            append(" • ")
                        }
                        if (localizedNote.isNotBlank()) {
                            append("$localizedNote • $timeStr")
                        } else {
                            append(timeStr)
                        }
                    }
                    Text(
                        text = noteSubtitle,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (onQuickSettle != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.bouncyClickable { onQuickSettle() }
                    ) {
                        Text(
                            text = if (isZh) "沖銷" else "Settle",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Text(
                    text = "$amountPrefix$${String.format(Locale.getDefault(), "%,.0f", transaction.amount)}",
                    style = MaterialTheme.typography.titleMedium.tabular().copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = amountColor
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "刪除這筆紀錄",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetOverviewCard(
    totalBudget: Double,
    totalExpense: Double,
    todayExpense: Double,
    remainingBudget: Double,
    progress: Float,
    isOverBudget: Boolean,
    isNearLimit: Boolean,
    language: AppLanguage,
    onOpenBudgetSettings: () -> Unit,
    onOpenMonthlyBreakdown: () -> Unit
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors
    val calendar = Calendar.getInstance()
    val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val remainingDays = (daysInMonth - currentDay + 1).coerceAtLeast(1)

    val dailyEstimatedUsable = if (remainingBudget > 0) (remainingBudget / remainingDays) else 0.0
    val progressClamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressClamped,
        animationSpec = DebitSprings.expressiveSpatial(),
        label = "budgetProgress"
    )

    val statusColor = when {
        isOverBudget -> Color(0xFFFFB4AB)
        isNearLimit -> Color(0xFFFDE68A)
        else -> ext.heroAccent
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable { onOpenMonthlyBreakdown() },
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, ext.heroCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd)))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Bar: Vault Label + Live Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = (if (isZh) "本月總資產動態" else "Monthly Asset Overview").uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        ),
                        color = ext.heroOnSurfaceMuted
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = ext.heroCardSubtle,
                    border = BorderStroke(1.dp, ext.heroCardBorder)
                ) {
                    Text(
                        text = if (isOverBudget) "超出預算" else "${(progressClamped * 100).toInt()}% 已用",
                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.ExtraBold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Big Headline Amount: Spent
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isZh) "本月累積支出" else "Total Spent This Month",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.heroOnSurfaceMuted
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ext.heroAccent
                        ),
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                    Text(
                        text = String.format(Locale.getDefault(), "%,.0f", totalExpense),
                        style = MaterialTheme.typography.displaySmall.tabular().copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 42.sp
                        ),
                        color = ext.heroOnSurface
                    )
                    Text(
                        text = "TWD",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = ext.heroOnSurfaceMuted
                        ),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            // M3E Thick Expressive Pill Progress Track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(ext.heroCardSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
            }

            // Stepped Solid Metric Footer Card (已花費 / 剩餘資金 / 日均配額)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = ext.heroCardSubtle,
                border = BorderStroke(1.dp, ext.heroCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Column 1: Remaining Funds
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isZh) "剩餘資金" else "Remaining Funds",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.heroOnSurfaceMuted
                        )
                        Text(
                            text = "$${String.format(Locale.getDefault(), "%,.0f", remainingBudget)}",
                            style = MaterialTheme.typography.titleSmall.tabular().copy(fontWeight = FontWeight.Bold),
                            color = if (remainingBudget >= 0) ext.heroAccent else Color(0xFFFFB4AB)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(ext.heroCardBorder)
                    )

                    // Column 2: Total Budget Limit
                    Column(
                        modifier = Modifier.clickable { onOpenBudgetSettings() },
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isZh) "預算目標" else "Budget Limit",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.heroOnSurfaceMuted
                        )
                        Text(
                            text = "$${String.format(Locale.getDefault(), "%,.0f", totalBudget)}",
                            style = MaterialTheme.typography.titleSmall.tabular().copy(fontWeight = FontWeight.Bold),
                            color = ext.heroOnSurface
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(ext.heroCardBorder)
                    )

                    // Column 3: Daily Available
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isZh) "日均配額 ($remainingDays 天)" else "Daily ($remainingDays d)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.heroOnSurfaceMuted
                        )
                        Text(
                            text = "$${String.format(Locale.getDefault(), "%,.0f", dailyEstimatedUsable)}/天",
                            style = MaterialTheme.typography.titleSmall.tabular().copy(fontWeight = FontWeight.Bold),
                            color = ext.heroOnSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyTransactionsCard(language: AppLanguage, onAddClick: () -> Unit) {
    val ext = DebitDesign.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = OrganicShapeMedium,
        colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Today,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = AppStrings.get("no_records_title", language),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = AppStrings.get("no_records_subtitle", language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAddClick,
                shape = CircleShape
            ) {
                Text(AppStrings.get("start_add", language), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AddSubscriptionDialog(
    language: AppLanguage,
    onDismissRequest: () -> Unit,
    onSaveSubscription: (
        name: String,
        amount: Double,
        billingDay: Int,
        billingMonth: Int,
        isAnnual: Boolean,
        type: TransactionType,
        category: String,
        isCustomInterval: Boolean,
        intervalDays: Int,
        billingHour: Int,
        billingMinute: Int
    ) -> Unit
) {
    val context = LocalContext.current
    val ext = DebitDesign.colors
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var billingMonthText by remember { mutableStateOf("1") }
    var billingDayText by remember { mutableStateOf("1") }
    var intervalDaysText by remember { mutableStateOf("14") }
    var frequencyMode by remember { mutableIntStateOf(0) } // 0: 按月, 1: 按年, 2: 自訂天數
    var billingHourState by remember { mutableIntStateOf(9) }
    var billingMinuteState by remember { mutableIntStateOf(0) }
    var transactionType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var isError by remember { mutableStateOf(false) }

    val isZh = language == AppLanguage.ZH

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(28.dp),
        containerColor = ext.cardSurface,
        title = {
            Text(
                text = if (isZh) "新增固定收支" else "Add Recurring Item",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // M3E Shape-Morphing Switcher (replaces retired SegmentedButton)
                FintechSegmentedTabs(
                    options = if (isZh) listOf("固定支出", "固定收入") else listOf("Expense", "Income"),
                    selectedIndex = if (transactionType == TransactionType.EXPENSE) 0 else 1,
                    onSelect = { idx ->
                        transactionType = if (idx == 0) TransactionType.EXPENSE else TransactionType.INCOME
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                FintechSegmentedTabs(
                    options = if (isZh) listOf("按月", "按年", "自訂天數") else listOf("Monthly", "Annual", "Custom"),
                    selectedIndex = frequencyMode,
                    onSelect = { frequencyMode = it },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; isError = false },
                    label = {
                        Text(
                            if (isZh) {
                                if (transactionType == TransactionType.INCOME) "項目名稱 (例如 薪水, 租金收入)" else "項目名稱 (例如 房租, Netflix)"
                            } else "Item Name"
                        )
                    },
                    singleLine = true,
                    isError = isError,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; isError = false },
                    textStyle = MaterialTheme.typography.titleMedium.tabular(),
                    label = {
                        Text(
                            if (isZh) {
                                if (transactionType == TransactionType.INCOME) "收入金額 ($)" else "扣款金額 ($)"
                            } else "Amount ($)"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = isError,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (frequencyMode == 2) {
                    OutlinedTextField(
                        value = intervalDaysText,
                        onValueChange = { intervalDaysText = it },
                        textStyle = MaterialTheme.typography.bodyLarge.tabular(),
                        label = {
                            Text(
                                if (isZh) {
                                    if (transactionType == TransactionType.INCOME) "每幾天發放一次 (例如 14, 30)" else "每幾天扣款一次 (例如 14, 30)"
                                } else "Interval Days (e.g. 14, 30)"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (frequencyMode == 1) {
                            OutlinedTextField(
                                value = billingMonthText,
                                onValueChange = { billingMonthText = it },
                                textStyle = MaterialTheme.typography.bodyLarge.tabular(),
                                label = {
                                    Text(
                                        if (isZh) {
                                            if (transactionType == TransactionType.INCOME) "入帳月份 (1-12)" else "扣款月份 (1-12)"
                                        } else "Month (1-12)"
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = billingDayText,
                            onValueChange = { billingDayText = it },
                            textStyle = MaterialTheme.typography.bodyLarge.tabular(),
                            label = {
                                Text(
                                    if (isZh) {
                                        if (transactionType == TransactionType.INCOME) "入帳日期 (1-31)" else "扣款日期 (1-31)"
                                    } else "Day (1-31)"
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Time Picker Section
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ext.cardElevated,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isZh)
                                (if (transactionType == TransactionType.INCOME) "入帳時間：%02d:%02d".format(billingHourState, billingMinuteState) else "扣款時間：%02d:%02d".format(billingHourState, billingMinuteState))
                            else
                                "Time: %02d:%02d".format(billingHourState, billingMinuteState),
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, hourOfDay, minute ->
                                        billingHourState = hourOfDay
                                        billingMinuteState = minute
                                    },
                                    billingHourState,
                                    billingMinuteState,
                                    true
                                ).show()
                            },
                            shape = CircleShape
                        ) {
                            Text(if (isZh) "變更時間" else "Change Time", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    val day = billingDayText.toIntOrNull()?.coerceIn(1, 31) ?: 1
                    val month = billingMonthText.toIntOrNull()?.coerceIn(1, 12) ?: 1
                    val intervalDays = intervalDaysText.toIntOrNull()?.coerceIn(1, 365) ?: 30
                    val isAnnual = frequencyMode == 1
                    val isCustom = frequencyMode == 2
                    val defaultCat = if (transactionType == TransactionType.INCOME) "薪水" else "日常"

                    if (name.isNotBlank() && amount > 0) {
                        onSaveSubscription(
                            name, amount, day, month, isAnnual, transactionType, defaultCat,
                            isCustom, intervalDays, billingHourState, billingMinuteState
                        )
                        onDismissRequest()
                    } else {
                        isError = true
                    }
                },
                shape = CircleShape
            ) {
                Text(AppStrings.get("save", language), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(AppStrings.get("cancel", language))
            }
        }
    )
}

private data class PlanningCategoryMeta(
    val displayNameZh: String,
    val displayNameEn: String,
    val icon: ImageVector,
    val iconBgLight: Color,
    val iconBgDark: Color,
    val iconTint: Color
)

private fun getPlanningCategoryMeta(categoryKey: String): PlanningCategoryMeta {
    return when (categoryKey) {
        "餐飲" -> PlanningCategoryMeta("食品與外食餐飲", "Food & Dining", Icons.Default.Restaurant, Color(0xFFDCFCE7), Color(0xFF142E1F), Color(0xFF15803D))
        "居家" -> PlanningCategoryMeta("居家生活與水電", "Home & Utilities", Icons.Default.Home, Color(0xFFFEF3C7), Color(0xFF332A15), Color(0xFFB45309))
        "交通" -> PlanningCategoryMeta("交通通勤", "Transport & Commute", Icons.Default.DirectionsSubway, Color(0xFFCCFBF1), Color(0xFF122C27), Color(0xFF0F766E))
        "娛樂" -> PlanningCategoryMeta("休閒與數位娛樂", "Leisure & Entertainment", Icons.Default.SportsEsports, Color(0xFFF3E8FF), Color(0xFF2B1B38), Color(0xFF7E22CE))
        "購物" -> PlanningCategoryMeta("購物與日用", "Shopping & Retail", Icons.Default.ShoppingBag, Color(0xFFFFE4E6), Color(0xFF381A22), Color(0xFFE11D48))
        "醫療" -> PlanningCategoryMeta("醫療與身心照護", "Healthcare & Wellness", Icons.Default.LocalHospital, Color(0xFFFFEDD5), Color(0xFF351F14), Color(0xFFC2410C))
        "進修" -> PlanningCategoryMeta("教育與學習進修", "Education & Learning", Icons.Default.School, Color(0xFFE0E7FF), Color(0xFF1E1B4B), Color(0xFF4338CA))
        "更多" -> PlanningCategoryMeta("其他雜項", "Miscellaneous", Icons.Default.GridView, Color(0xFFF1F5F9), Color(0xFF1E293B), Color(0xFF475569))
        else -> PlanningCategoryMeta(categoryKey, categoryKey, getCategoryIcon(categoryKey), Color(0xFFF1F5F9), Color(0xFF1E293B), Color(0xFF475569))
    }
}

private data class PlanningCategoryItem(
    val categoryKey: String,
    val spent: Double,
    val limit: Double,
    val remaining: Double,
    val progress: Float,
    val isOverBudget: Boolean,
    val isAlert: Boolean,
    val isAmple: Boolean,
    val statusText: String
)

@Composable
internal fun PlanningScreenContent(
    uiState: DebitUiState,
    lang: AppLanguage,
    onAddGoal: () -> Unit,
    onEditGoal: (SavingsGoal) -> Unit,
    onAddSubscription: () -> Unit,
    onDeleteSubscription: (Subscription) -> Unit,
    onDeleteGoal: (SavingsGoal) -> Unit,
    onOpenSetBudget: (category: String?, currentLimit: Double) -> Unit
) {
    val isZh = lang == AppLanguage.ZH
    val isDark = uiState.isDarkMode
    val ext = DebitDesign.colors
    val primary = MaterialTheme.colorScheme.primary
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    var showSubscriptionsSection by remember { mutableStateOf(false) }

    val allActiveCategoryKeys = remember(uiState.categoryExpenses, uiState.categoryBudgets) {
        (uiState.categoryExpenses.keys + uiState.categoryBudgets.keys).toList().distinct()
    }

    val dynamicCategories = remember(allActiveCategoryKeys, uiState.categoryExpenses, uiState.categoryBudgets, isZh) {
        allActiveCategoryKeys.map { catKey ->
            val spent = uiState.categoryExpenses[catKey] ?: 0.0
            val limit = uiState.categoryBudgets[catKey] ?: 0.0
            val remaining = (limit - spent).coerceAtLeast(0.0)
            val progress = if (limit > 0) (spent / limit).toFloat().coerceIn(0f, 1f) else 0f
            val isOver = limit > 0 && spent > limit
            val isAlert = isOver || (limit > 0 && progress >= 0.85f)
            val isAmple = (limit > 0 && progress < 0.60f) || (limit <= 0)

            val statusText = when {
                isOver -> if (isZh) "超支 $${String.format(Locale.getDefault(), "%,.0f", spent - limit)}" else "Over $${String.format(Locale.getDefault(), "%,.0f", spent - limit)}"
                limit <= 0 -> if (isZh) "未設上限" else "No Limit"
                progress >= 0.85f -> if (isZh) "接近上限" else "Near Limit"
                progress < 0.60f -> if (isZh) "額度充裕" else "Ample"
                else -> if (isZh) "進度健康" else "On Track"
            }

            PlanningCategoryItem(
                categoryKey = catKey,
                spent = spent,
                limit = limit,
                remaining = remaining,
                progress = progress,
                isOverBudget = isOver,
                isAlert = isAlert,
                isAmple = isAmple,
                statusText = statusText
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(2.dp)) }

        // ==========================================
        // SECTION 1: 小金庫與夢想存錢目標 (純真實資料，無任何假預設)
        // ==========================================
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Savings,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isZh) "小金庫與夢想存錢目標" else "Vault & Savings Goals",
                        style = MaterialTheme.typography.titleMedium,
                        color = textPrimary
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.bouncyClickable { onAddGoal() }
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
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isZh) "新增目標" else "Add Goal",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                    }
                }
            }
        }

        if (uiState.savingsGoals.isEmpty()) {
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Savings,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isZh) "尚無存錢目標" else "No Savings Goals Yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary
                        )
                        Text(
                            text = if (isZh) "點擊右上角「新增目標」，開始規劃您的夢想存錢基金！" else "Tap 'Add Goal' to start planning your savings goals!",
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onAddGoal,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isZh) "新增第一個存錢目標" else "Add First Goal",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        } else {
            items(uiState.savingsGoals, key = { it.id }) { goal ->
                val progress = if (goal.targetAmount > 0) (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
                val percent = (progress * 100).toInt()
                val diff = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0.0)
                val isCompleted = goal.targetAmount > 0 && goal.currentAmount >= goal.targetAmount

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bouncyClickable { onEditGoal(goal) },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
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
                                    modifier = Modifier.size(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCompleted) ext.incomeContainer else MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Savings,
                                            contentDescription = null,
                                            tint = if (isCompleted) ext.income else primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = textPrimary
                                    )
                                    Text(
                                        text = if (isCompleted) {
                                            if (isZh) "已達成存錢目標！" else "Goal Reached!"
                                        } else {
                                            if (isZh) "點擊可存入資金或編輯目標" else "Tap to deposit or edit"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCompleted) ext.income else textSecondary
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "$${String.format(Locale.getDefault(), "%,.0f", goal.currentAmount)}",
                                        style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.ExtraBold),
                                        color = primary
                                    )
                                    Text(
                                        text = "/ $${String.format(Locale.getDefault(), "%,.0f", goal.targetAmount)}",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = textSecondary
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.clickable { onEditGoal(goal) }
                                ) {
                                    Text(
                                        text = if (isZh) "+ 存入" else "+ Save",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteGoal(goal) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "刪除",
                                        tint = textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = if (isCompleted) ext.income else primary,
                            trackColor = ext.cardSubtle
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isZh) "累積進度 $percent%" else "Progress: $percent%",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = textSecondary
                            )
                            Text(
                                text = if (isCompleted) {
                                    if (isZh) "目標已圓滿達成" else "Completed!"
                                } else {
                                    if (isZh) "還差 $${String.format(Locale.getDefault(), "%,.0f", diff)}" else "Remaining $${String.format(Locale.getDefault(), "%,.0f", diff)}"
                                },
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCompleted) ext.income else primary
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // SECTION 2: 各分類預算設定與監控 (純真實資料，無任何假預設)
        // ==========================================
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isZh) "各分類預算設定與監控" else "Category Budgets & Monitor",
                        style = MaterialTheme.typography.titleMedium,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isZh) "共 ${dynamicCategories.size} 項分類項目" else "${dynamicCategories.size} Categories",
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.bouncyClickable { onOpenSetBudget(null, 0.0) }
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
                            text = if (isZh) "設定預算" else "Set Budget",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                    }
                }
            }
        }

        if (dynamicCategories.isEmpty()) {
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isZh) "尚無分類開銷或預算" else "No Category Expenses or Budgets",
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary
                        )
                        Text(
                            text = if (isZh) "本月記帳後將自動歸類在此，您也可以點擊下方按鈕預先設定分類預算。" else "Expenses will be tracked here, or you can set limits in advance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = { onOpenSetBudget(null, 0.0) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, primary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isZh) "設定分類預算" else "Set Category Budget", color = primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(dynamicCategories, key = { it.categoryKey }) { cat ->
                val meta = getPlanningCategoryMeta(cat.categoryKey)
                val spent = cat.spent
                val limit = cat.limit
                val remaining = cat.remaining
                val progress = cat.progress
                val isOver = cat.isOverBudget
                val isAlert = cat.isAlert
                val isAmple = cat.isAmple

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bouncyClickable { onOpenSetBudget(cat.categoryKey, limit) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    modifier = Modifier.size(44.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    color = if (isDark) meta.iconBgDark else meta.iconBgLight
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = meta.icon,
                                            contentDescription = if (isZh) meta.displayNameZh else meta.displayNameEn,
                                            tint = meta.iconTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (isZh) meta.displayNameZh else meta.displayNameEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = textPrimary
                                    )
                                    Text(
                                        text = if (limit > 0) {
                                            if (isZh)
                                                "上限 $${String.format(Locale.getDefault(), "%,.0f", limit)}・已用 $${String.format(Locale.getDefault(), "%,.0f", spent)}"
                                            else
                                                "Limit $${String.format(Locale.getDefault(), "%,.0f", limit)} • Spent $${String.format(Locale.getDefault(), "%,.0f", spent)}"
                                        } else {
                                            if (isZh)
                                                "已用 $${String.format(Locale.getDefault(), "%,.0f", spent)}・未設上限"
                                            else
                                                "Spent $${String.format(Locale.getDefault(), "%,.0f", spent)} • No Limit"
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = textSecondary
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (limit > 0) {
                                            if (isOver) {
                                                if (isZh) "超支 $${String.format(Locale.getDefault(), "%,.0f", spent - limit)}" else "Over $${String.format(Locale.getDefault(), "%,.0f", spent - limit)}"
                                            } else {
                                                if (isZh) "剩 $${String.format(Locale.getDefault(), "%,.0f", remaining)}" else "Left $${String.format(Locale.getDefault(), "%,.0f", remaining)}"
                                            }
                                        } else {
                                            if (isZh) "設定預算" else "Set Limit"
                                        },
                                        style = MaterialTheme.typography.titleSmall.tabular(),
                                        color = if (isOver) ext.expense else (if (isAlert) ext.warning else (if (limit > 0) textPrimary else primary))
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = cat.statusText,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = if (isOver) ext.expense else (if (isAlert) ext.warning else (if (isAmple) primary else textSecondary))
                                )
                            }
                        }

                        if (limit > 0) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = if (isOver) ext.expense else (if (isAlert) ext.warning else primary),
                                trackColor = ext.cardSubtle
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // SECTION 3: 固定收支與定期扣款管理 (可展開收合)
        // ==========================================
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSubscriptionsSection = !showSubscriptionsSection },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isZh) "定期扣款與固定收支 (${uiState.subscriptions.size})" else "Recurring Cash Flow (${uiState.subscriptions.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = textPrimary
                            )
                        }

                        Text(
                            text = if (showSubscriptionsSection) (if (isZh) "收起 ▲" else "Collapse ▲") else (if (isZh) "展開檢視 ▼" else "Expand ▼"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                    }

                    if (showSubscriptionsSection) {
                        HorizontalDivider(color = ext.cardBorder, thickness = 1.dp)

                        val fixedMonthlyNet = uiState.totalFixedIncomeMonthly - uiState.totalFixedExpenseMonthly
                        val fixedMonthlyNetText = if (fixedMonthlyNet >= 0) {
                            "+$${String.format(Locale.getDefault(), "%,.0f", abs(fixedMonthlyNet))}"
                        } else {
                            "-$${String.format(Locale.getDefault(), "%,.0f", abs(fixedMonthlyNet))}"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isZh) "每月固定結餘: $fixedMonthlyNetText" else "Monthly Net: $fixedMonthlyNetText",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = textSecondary
                            )

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.clickable { onAddSubscription() }
                            ) {
                                Text(
                                    text = if (isZh) "+ 新增定期項目" else "+ Add Item",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (uiState.subscriptions.isEmpty()) {
                            Text(
                                text = if (isZh) "尚無固定收支項目，點擊上方按鈕新增。" else "No recurring items.",
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                uiState.subscriptions.forEach { sub ->
                                    val isIncome = sub.type == TransactionType.INCOME
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = sub.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = textPrimary
                                            )
                                            Text(
                                                text = if (isZh) "每月 ${sub.billingDay} 日" else "Day ${sub.billingDay} monthly",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = textSecondary
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${if (isIncome) "+" else "-"}$${String.format(Locale.getDefault(), "%,.0f", sub.amount)}",
                                                style = MaterialTheme.typography.titleSmall.tabular(),
                                                color = if (isIncome) ext.income else ext.expense
                                            )
                                            IconButton(
                                                onClick = { onDeleteSubscription(sub) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "刪除",
                                                    tint = textSecondary,
                                                    modifier = Modifier.size(16.dp)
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
        }

        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

@Composable
fun AddGoalDialog(
    language: AppLanguage,
    onDismissRequest: () -> Unit,
    onConfirm: (title: String, targetAmount: Double, currentAmount: Double) -> Unit
) {
    val ext = DebitDesign.colors
    var title by remember { mutableStateOf("") }
    var targetAmountStr by remember { mutableStateOf("") }
    var currentAmountStr by remember { mutableStateOf("") }
    val isZh = language == AppLanguage.ZH

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(28.dp),
        containerColor = ext.cardSurface,
        title = {
            Text(
                text = if (isZh) "新增存錢目標" else "New Savings Goal",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isZh) "目標名稱 (例如：日本冬季旅遊基金)" else "Goal Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = targetAmountStr,
                    onValueChange = { targetAmountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    textStyle = MaterialTheme.typography.titleMedium.tabular(),
                    label = { Text(if (isZh) "目標金額 ($)" else "Target Amount ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = currentAmountStr,
                    onValueChange = { currentAmountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    textStyle = MaterialTheme.typography.titleMedium.tabular(),
                    label = { Text(if (isZh) "已存入金額 (選填，預設 0)" else "Current Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = targetAmountStr.toDoubleOrNull() ?: 0.0
                    val current = currentAmountStr.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && target > 0) {
                        onConfirm(title.trim(), target, current)
                        onDismissRequest()
                    }
                },
                shape = CircleShape
            ) {
                Text(if (isZh) "建立目標" else "Create Goal", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(if (isZh) "取消" else "Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetCategoryBudgetDialog(
    language: AppLanguage,
    categoryName: String?,
    currentLimit: Double,
    availableCategories: List<String> = listOf("餐飲", "交通", "購物", "娛樂", "居家", "醫療", "進修", "更多"),
    onDismissRequest: () -> Unit,
    onConfirm: (category: String, limit: Double) -> Unit,
    onDelete: ((category: String) -> Unit)? = null
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors
    var selectedCategory by remember { mutableStateOf(categoryName ?: availableCategories.first()) }
    var limitStr by remember {
        mutableStateOf(if (currentLimit > 0) currentLimit.toInt().toString() else "")
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(28.dp),
        containerColor = ext.cardSurface,
        title = {
            Text(
                text = if (categoryName != null) {
                    val localizedCat = AppStrings.getCategoryName(categoryName, language)
                    if (isZh) "設定「$localizedCat」預算" else "Set Budget for $localizedCat"
                } else {
                    if (isZh) "新增分類預算" else "New Category Budget"
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (categoryName == null) {
                    Text(
                        text = if (isZh) "選擇消費分類" else "Select Category",
                        style = MaterialTheme.typography.labelMedium
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableCategories) { cat ->
                            val isSel = cat == selectedCategory
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedCategory = cat },
                                label = { Text(AppStrings.getCategoryName(cat, language)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = getCategoryIcon(cat),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = limitStr,
                    onValueChange = { limitStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    textStyle = MaterialTheme.typography.titleMedium.tabular(),
                    label = { Text(if (isZh) "每月預算上限 ($)" else "Monthly Limit ($)") },
                    placeholder = { Text(if (isZh) "例如：5000" else "e.g. 5000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                if (currentLimit > 0 && onDelete != null) {
                    TextButton(
                        onClick = {
                            onDelete(selectedCategory)
                            onDismissRequest()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = if (isZh) "移除此分類預算" else "Remove Budget Limit",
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
                    val limit = limitStr.toDoubleOrNull() ?: 0.0
                    onConfirm(selectedCategory, limit)
                    onDismissRequest()
                },
                shape = CircleShape
            ) {
                Text(if (isZh) "儲存預算" else "Save Budget", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(if (isZh) "取消" else "Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditSavingsGoalDialog(
    language: AppLanguage,
    goal: SavingsGoal,
    onDismissRequest: () -> Unit,
    onConfirm: (SavingsGoal) -> Unit
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors

    var title by remember { mutableStateOf(goal.title) }
    var targetAmountStr by remember { mutableStateOf(goal.targetAmount.toInt().toString()) }
    var currentAmountStr by remember { mutableStateOf(goal.currentAmount.toInt().toString()) }
    var depositStr by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(28.dp),
        containerColor = ext.cardSurface,
        title = {
            Text(
                text = if (isZh) "存入資金 / 編輯目標" else "Deposit / Edit Goal",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = depositStr,
                    onValueChange = { depositStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    textStyle = MaterialTheme.typography.titleMedium.tabular(),
                    label = { Text(if (isZh) "本次存入金額 (+$)" else "Deposit Amount (+$)") },
                    placeholder = { Text(if (isZh) "輸入欲累加的存款金額" else "Amount to add") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(500, 1000, 5000).forEach { quickAdd ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val existing = depositStr.toDoubleOrNull() ?: 0.0
                                depositStr = (existing + quickAdd).toInt().toString()
                            },
                            label = { Text("+$${String.format(Locale.getDefault(), "%,d", quickAdd)}", fontSize = 12.sp) }
                        )
                    }
                }

                HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(vertical = 2.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isZh) "目標名稱" else "Goal Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = currentAmountStr,
                    onValueChange = { currentAmountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    textStyle = MaterialTheme.typography.titleMedium.tabular(),
                    label = { Text(if (isZh) "目前累積金額 ($)" else "Current Saved ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = targetAmountStr,
                    onValueChange = { targetAmountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    textStyle = MaterialTheme.typography.titleMedium.tabular(),
                    label = { Text(if (isZh) "目標總金額 ($)" else "Target Amount ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = targetAmountStr.toDoubleOrNull() ?: goal.targetAmount
                    val baseCurrent = currentAmountStr.toDoubleOrNull() ?: goal.currentAmount
                    val addDeposit = depositStr.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && target > 0) {
                        onConfirm(
                            goal.copy(
                                title = title.trim(),
                                targetAmount = target,
                                currentAmount = (baseCurrent + addDeposit).coerceAtLeast(0.0)
                            )
                        )
                        onDismissRequest()
                    }
                },
                shape = CircleShape
            ) {
                Text(if (isZh) "儲存更新" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(if (isZh) "取消" else "Cancel")
            }
        }
    )
}
