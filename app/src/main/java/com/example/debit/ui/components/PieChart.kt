package com.example.debit.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.debit.data.AppLanguage
import com.example.debit.data.Transaction
import com.example.debit.ui.theme.DebitDesign
import com.example.debit.ui.theme.LedgerChartPaletteDark
import com.example.debit.ui.theme.tabular
import com.example.debit.ui.utils.AppStrings
import com.example.debit.ui.utils.DateFormatUtils
import com.example.debit.ui.utils.DebitSprings
import com.example.debit.ui.utils.getCategoryIcon
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val pieChartColors = LedgerChartPaletteDark

/**
 * M3E Connected ButtonGroup / Shape-Morphing Segmented Switcher.
 * Selected segment morphs smoothly to a full pill (24.dp) while unselected items sit cleanly
 * inside the stepped surface track with crisp 10.dp inner corners.
 */
@Composable
fun FintechSegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isDarkMode: Boolean = DebitDesign.colors.isDark
) {
    val haptic = LocalHapticFeedback.current
    val ext = DebitDesign.colors
    val containerBg = MaterialTheme.colorScheme.surfaceContainer
    val containerBorder = ext.cardBorder

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerBg,
        border = BorderStroke(1.dp, containerBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                val cornerRadius by animateDpAsState(
                    targetValue = if (isSelected) 20.dp else 10.dp,
                    animationSpec = DebitSprings.expressiveSpatial(),
                    label = "m3eSegmentCorner"
                )
                val segBg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = DebitSprings.smoothUtility(),
                    label = "m3eSegmentBg"
                )
                val segText by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = DebitSprings.smoothUtility(),
                    label = "m3eSegmentText"
                )

                Surface(
                    shape = RoundedCornerShape(cornerRadius),
                    color = segBg,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(cornerRadius))
                        .clickable {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelect(index)
                        }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = segText,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpensePieChartCard(
    categoryExpenses: Map<String, Double>,
    totalExpense: Double,
    totalBudget: Double,
    transactions: List<Transaction>,
    language: AppLanguage,
    selectedYearMonth: String = "",
    isDarkMode: Boolean = DebitDesign.colors.isDark,
    modifier: Modifier = Modifier
) {
    var selectedChartIndex by remember { mutableIntStateOf(0) }
    val ext = DebitDesign.colors

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            FintechSegmentedTabs(
                options = listOf(
                    AppStrings.get("pie_chart", language),
                    AppStrings.get("daily_chart", language)
                ),
                selectedIndex = selectedChartIndex,
                onSelect = { selectedChartIndex = it },
                modifier = Modifier.fillMaxWidth(),
                isDarkMode = isDarkMode
            )

            AnimatedContent(
                targetState = selectedChartIndex,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(DebitSprings.expressiveSpatial()) { width -> width / 4 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(DebitSprings.expressiveSpatial()) { width -> -width / 4 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(DebitSprings.expressiveSpatial()) { width -> -width / 4 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(DebitSprings.expressiveSpatial()) { width -> width / 4 } + fadeOut(tween(180)))
                    }.using(SizeTransform(clip = false))
                },
                label = "ChartSwitchAnimation"
            ) { chartIndex ->
                if (chartIndex == 0) {
                    DonutChartContent(
                        categoryExpenses = categoryExpenses,
                        totalExpense = totalExpense,
                        totalBudget = totalBudget,
                        language = language,
                        isDarkMode = isDarkMode
                    )
                } else {
                    DailyUsageChartContent(
                        transactions = transactions,
                        totalExpense = totalExpense,
                        language = language,
                        selectedYearMonth = selectedYearMonth,
                        isDarkMode = isDarkMode
                    )
                }
            }
        }
    }
}

@Composable
private fun DonutChartContent(
    categoryExpenses: Map<String, Double>,
    totalExpense: Double,
    totalBudget: Double,
    language: AppLanguage,
    isDarkMode: Boolean
) {
    val ext = DebitDesign.colors
    val palette = ext.chartPalette
    val baseAmount = if (totalBudget > 0) maxOf(totalBudget, totalExpense) else totalExpense
    val sortedEntries = categoryExpenses.entries
        .filter { it.value > 0 }
        .sortedByDescending { it.value }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val remainingBudget = if (totalBudget > 0) maxOf(0.0, totalBudget - totalExpense) else 0.0

    val animationProgress = remember { Animatable(0f) }
    LaunchedEffect(categoryExpenses, totalBudget) {
        animationProgress.animateTo(1f, animationSpec = tween(durationMillis = 700))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Expressive Segmented Donut Ring with Clean Gap
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(140.dp)
        ) {
            Canvas(modifier = Modifier.size(128.dp)) {
                val strokeWidth = 20.dp.toPx()

                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                var startAngle = -90f
                sortedEntries.forEachIndexed { index, entry ->
                    val rawSweep = ((entry.value / baseAmount) * 360f * animationProgress.value).toFloat()
                    val gap = if (sortedEntries.size > 1 && rawSweep > 6f) 4f else 0f
                    val sweepAngle = (rawSweep - gap).coerceAtLeast(0.8f)
                    val color = palette[index % palette.size]

                    if (rawSweep > 0.5f) {
                        drawArc(
                            color = color,
                            startAngle = startAngle + gap / 2f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    startAngle += rawSweep
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (totalBudget > 0) {
                    val rawUsagePercent = (totalExpense / totalBudget) * 100
                    val usageText = when {
                        totalExpense <= 0 -> "0%"
                        rawUsagePercent < 1.0 -> "<1%"
                        else -> "${rawUsagePercent.toInt()}%"
                    }
                    Text(
                        text = AppStrings.get("budget_usage", language),
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                    Text(
                        text = usageText,
                        style = MaterialTheme.typography.headlineMedium.tabular().copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 25.sp
                        ),
                        color = if (totalExpense > totalBudget) ext.expense else MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = AppStrings.get("total_expense", language),
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                    Text(
                        text = "$${String.format(Locale.getDefault(), "%,.0f", totalExpense)}",
                        style = MaterialTheme.typography.titleLarge.tabular().copy(fontWeight = FontWeight.Black),
                        color = textPrimary
                    )
                }
            }
        }

        // Category Breakdown Rows
        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .weight(1f)
                .animateContentSize()
        ) {
            sortedEntries.take(4).forEachIndexed { index, entry ->
                val color = palette[index % palette.size]
                val percent = if (totalExpense > 0) ((entry.value / totalExpense) * 100).toInt() else 0
                val catName = AppStrings.getCategoryName(entry.key, language)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = color.copy(alpha = if (isDarkMode) 0.20f else 0.14f),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = getCategoryIcon(entry.key),
                                contentDescription = catName,
                                tint = color,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = catName,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = color.copy(alpha = if (isDarkMode) 0.18f else 0.12f),
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.labelSmall.tabular().copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = color,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = "$${String.format(Locale.getDefault(), "%,.0f", entry.value)}",
                        style = MaterialTheme.typography.bodySmall.tabular().copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = textPrimary
                    )
                }
            }

            if (totalBudget > 0 && remainingBudget > 0) {
                val unusedLabel = AppStrings.get("unused_budget", language)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outline)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = unusedLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "$${String.format(Locale.getDefault(), "%,.0f", remainingBudget)}",
                        style = MaterialTheme.typography.bodySmall.tabular().copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyUsageChartContent(
    transactions: List<Transaction>,
    totalExpense: Double,
    language: AppLanguage,
    selectedYearMonth: String,
    isDarkMode: Boolean
) {
    val ext = DebitDesign.colors
    val ymParts = selectedYearMonth.split("-")
    val calTarget = Calendar.getInstance().apply {
        if (ymParts.size == 2) {
            val y = ymParts[0].toIntOrNull()
            val m = ymParts[1].toIntOrNull()
            if (y != null && m != null) {
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m - 1)
                set(Calendar.DAY_OF_MONTH, 1)
            }
        } else if (transactions.isNotEmpty()) {
            timeInMillis = transactions.first().date
        }
    }

    val targetYear = calTarget.get(Calendar.YEAR)
    val targetMonth = calTarget.get(Calendar.MONTH)
    val daysInMonth = calTarget.getActualMaximum(Calendar.DAY_OF_MONTH)

    val dailyMap = remember(transactions, selectedYearMonth) {
        val map = mutableMapOf<Int, Double>()
        for (i in 1..daysInMonth) map[i] = 0.0
        val calTx = Calendar.getInstance()
        transactions.forEach { tx ->
            val personalAmt = tx.personalExpenseAmount
            if (personalAmt > 0.0) {
                calTx.timeInMillis = tx.date
                if (calTx.get(Calendar.YEAR) == targetYear && calTx.get(Calendar.MONTH) == targetMonth) {
                    val d = calTx.get(Calendar.DAY_OF_MONTH)
                    map[d] = (map[d] ?: 0.0) + personalAmt
                }
            }
        }
        map
    }

    val maxDaily = maxOf(1.0, dailyMap.values.maxOrNull() ?: 1.0)
    val activeDays = if (selectedYearMonth.isBlank() || selectedYearMonth == DateFormatUtils.formatYM(Date())) {
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    } else {
        daysInMonth
    }
    val avgDaily = if (activeDays > 0) totalExpense / activeDays else 0.0

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val activeBarColor = ext.income
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    val animationProgress = remember { Animatable(0f) }
    LaunchedEffect(transactions) {
        animationProgress.animateTo(1f, animationSpec = tween(durationMillis = 700))
    }

    val dailyAvgLabel = AppStrings.get("daily_avg", language)
    val dailyMaxLabel = AppStrings.get("daily_max", language)
    val dayUnitLabel = AppStrings.get("day_unit", language)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
            ) {
                Text(
                    text = "$dailyAvgLabel: $${String.format(Locale.getDefault(), "%,.0f", avgDaily)}",
                    style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.cardElevated,
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Text(
                    text = "$dailyMaxLabel: $${String.format(Locale.getDefault(), "%,.0f", maxDaily)}",
                    style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                    color = textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val barCount = daysInMonth
            val spacing = 2.5.dp.toPx()
            val totalSpacing = spacing * (barCount + 1)
            val barWidth = maxOf(2f, (canvasWidth - totalSpacing) / barCount)

            val isCurrentMonth = selectedYearMonth.isBlank() || selectedYearMonth == DateFormatUtils.formatYM(Date())
            val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

            for (d in 1..daysInMonth) {
                val spent = dailyMap[d] ?: 0.0
                val barHeight = ((spent / maxDaily) * (canvasHeight - 14.dp.toPx()) * animationProgress.value).toFloat()
                val x = spacing + (d - 1) * (barWidth + spacing)
                val y = canvasHeight - barHeight

                val color = when {
                    isCurrentMonth && d == today -> activeBarColor
                    spent > 0 -> primaryColor
                    else -> trackColor
                }

                drawRoundRect(
                    color = trackColor.copy(alpha = if (isDarkMode) 0.55f else 0.75f),
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, canvasHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )

                if (barHeight > 0) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val isZh = language == AppLanguage.ZH
            Text(if (isZh) "1$dayUnitLabel" else "${dayUnitLabel}1", style = MaterialTheme.typography.labelSmall.tabular(), fontSize = 10.sp, color = textSecondary)
            Text(if (isZh) "10$dayUnitLabel" else "${dayUnitLabel}10", style = MaterialTheme.typography.labelSmall.tabular(), fontSize = 10.sp, color = textSecondary)
            Text(if (isZh) "20$dayUnitLabel" else "${dayUnitLabel}20", style = MaterialTheme.typography.labelSmall.tabular(), fontSize = 10.sp, color = textSecondary)
            Text(if (isZh) "$daysInMonth$dayUnitLabel" else "${dayUnitLabel}$daysInMonth", style = MaterialTheme.typography.labelSmall.tabular(), fontSize = 10.sp, color = textSecondary)
        }
    }
}

@Composable
fun ExpenseTrendLineChartCard(
    transactions: List<Transaction>,
    language: AppLanguage,
    selectedYearMonth: String = "",
    isDarkMode: Boolean = DebitDesign.colors.isDark,
    modifier: Modifier = Modifier
) {
    var isMonthlyMode by remember { mutableStateOf(false) }
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors

    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = ext.cardBorder
    val primaryColor = MaterialTheme.colorScheme.primary
    val splineColor = MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isZh) "消費走勢圖" else "Expense Trend",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = textPrimary
                    )
                    Text(
                        text = if (isZh) "追蹤單日與近六個月支出節奏" else "Daily & 6-month trajectory",
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                }

                FintechSegmentedTabs(
                    options = listOf(if (isZh) "日趨勢" else "Daily", if (isZh) "月趨勢" else "Monthly"),
                    selectedIndex = if (!isMonthlyMode) 0 else 1,
                    onSelect = { isMonthlyMode = it == 1 },
                    modifier = Modifier.width(156.dp),
                    isDarkMode = isDarkMode
                )
            }

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isZh) "尚無消費數據可繪製折線圖" else "No expense data for trend chart",
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary
                    )
                }
            } else {
                val ymParts = selectedYearMonth.split("-")
                val calTarget = Calendar.getInstance().apply {
                    if (ymParts.size == 2) {
                        val y = ymParts[0].toIntOrNull()
                        val m = ymParts[1].toIntOrNull()
                        if (y != null && m != null) {
                            set(Calendar.YEAR, y)
                            set(Calendar.MONTH, m - 1)
                            set(Calendar.DAY_OF_MONTH, 1)
                        }
                    } else if (transactions.isNotEmpty()) {
                        timeInMillis = transactions.first().date
                    }
                }

                val targetYear = calTarget.get(Calendar.YEAR)
                val targetMonth = calTarget.get(Calendar.MONTH)
                val daysInMonth = calTarget.getActualMaximum(Calendar.DAY_OF_MONTH)

                val dataPoints: List<Pair<String, Double>> = if (!isMonthlyMode) {
                    val dailyMap = mutableMapOf<Int, Double>()
                    for (d in 1..daysInMonth) dailyMap[d] = 0.0

                    val calTx = Calendar.getInstance()
                    transactions.forEach { tx ->
                        val personalAmt = tx.personalExpenseAmount
                        if (personalAmt > 0.0) {
                            calTx.timeInMillis = tx.date
                            if (calTx.get(Calendar.YEAR) == targetYear && calTx.get(Calendar.MONTH) == targetMonth) {
                                val day = calTx.get(Calendar.DAY_OF_MONTH)
                                dailyMap[day] = (dailyMap[day] ?: 0.0) + personalAmt
                            }
                        }
                    }
                    dailyMap.entries.map { (if (isZh) "${it.key}日" else "Day ${it.key}") to it.value }
                } else {
                    val monthlyMap = mutableMapOf<String, Double>()
                    val ymFormat = SimpleDateFormat("yyyy/MM", Locale.getDefault())
                    for (i in 5 downTo 0) {
                        val calPast = (calTarget.clone() as Calendar).apply {
                            add(Calendar.MONTH, -i)
                        }
                        monthlyMap[ymFormat.format(calPast.time)] = 0.0
                    }
                    transactions.forEach { tx ->
                        val personalAmt = tx.personalExpenseAmount
                        if (personalAmt > 0.0) {
                            val ym = ymFormat.format(Date(tx.date))
                            if (monthlyMap.containsKey(ym)) {
                                monthlyMap[ym] = (monthlyMap[ym] ?: 0.0) + personalAmt
                            }
                        }
                    }
                    monthlyMap.entries.map { (ym, amount) ->
                        val monthLabel = if (isZh) ym.takeLast(2) + "月" else ym.takeLast(2)
                        monthLabel to amount
                    }
                }

                val actualPeakVal = dataPoints.maxOfOrNull { it.second } ?: 0.0
                val maxVal = maxOf(10.0, actualPeakVal)
                val avgVal = if (dataPoints.isNotEmpty()) dataPoints.map { it.second }.average() else 0.0
                val peakPoint = dataPoints.maxByOrNull { it.second }

                val animProgress = remember { Animatable(0f) }
                LaunchedEffect(isMonthlyMode, transactions) {
                    animProgress.animateTo(1f, animationSpec = tween(650))
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
                        ) {
                            val peakLabelPrefix = if (isMonthlyMode) {
                                if (isZh) "單月最高" else "Monthly Peak"
                            } else {
                                if (isZh) "單日最高" else "Daily Peak"
                            }
                            val peakSuffix = if (actualPeakVal > 0 && peakPoint != null) " (${peakPoint.first})" else ""
                            Text(
                                text = "$peakLabelPrefix: $${String.format(Locale.getDefault(), "%,.0f", actualPeakVal)}$peakSuffix",
                                style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.cardElevated,
                            border = BorderStroke(1.dp, ext.cardBorder)
                        ) {
                            Text(
                                text = if (isZh) "平均支出: $${String.format(Locale.getDefault(), "%,.0f", avgVal)}" else "Avg: $${String.format(Locale.getDefault(), "%,.0f", avgVal)}",
                                style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Medium),
                                color = textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val pad = 12.dp.toPx()
                        val chartW = w - pad * 2
                        val chartH = h - pad * 2

                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        for (i in 0..3) {
                            val yLine = pad + (chartH / 3f) * i
                            drawLine(
                                color = gridColor,
                                start = Offset(pad, yLine),
                                end = Offset(w - pad, yLine),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }

                        if (dataPoints.size > 1) {
                            val stepX = chartW / (dataPoints.size - 1)
                            val points = dataPoints.mapIndexed { idx, pair ->
                                val x = pad + idx * stepX
                                val normalizedY = (pair.second / maxVal).toFloat().coerceIn(0f, 1f)
                                val y = pad + chartH * (1f - normalizedY * animProgress.value)
                                Offset(x, y)
                            }

                            val linePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 0 until points.size - 1) {
                                    val p1 = points[i]
                                    val p2 = points[i + 1]
                                    val cx1 = (p1.x + p2.x) / 2f
                                    val cy1 = p1.y
                                    val cx2 = (p1.x + p2.x) / 2f
                                    val cy2 = p2.y
                                    cubicTo(cx1, cy1, cx2, cy2, p2.x, p2.y)
                                }
                            }

                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(points.last().x, pad + chartH)
                                lineTo(points.first().x, pad + chartH)
                                close()
                            }

                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = if (isDarkMode) 0.34f else 0.20f),
                                        primaryColor.copy(alpha = if (isDarkMode) 0.06f else 0.03f),
                                        Color.Transparent
                                    ),
                                    startY = pad,
                                    endY = pad + chartH
                                )
                            )

                            drawPath(
                                path = linePath,
                                color = splineColor,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )

                            val peakIdx = dataPoints.indexOfFirst { it.second == actualPeakVal }
                            if (peakIdx >= 0 && actualPeakVal > 0) {
                                val peakPt = points[peakIdx]
                                drawCircle(
                                    color = primaryColor.copy(alpha = 0.22f),
                                    radius = 12.dp.toPx(),
                                    center = peakPt
                                )
                                drawCircle(
                                    color = primaryColor,
                                    radius = 5.5.dp.toPx(),
                                    center = peakPt
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 2.5.dp.toPx(),
                                    center = peakPt
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (!isMonthlyMode) {
                            Text(if (isZh) "1日" else "Day 1", style = MaterialTheme.typography.labelSmall.tabular(), fontSize = 10.sp, color = textSecondary)
                            Text(if (isZh) "10日" else "Day 10", style = MaterialTheme.typography.labelSmall.tabular(), fontSize = 10.sp, color = textSecondary)
                            Text(if (isZh) "20日" else "Day 20", style = MaterialTheme.typography.labelSmall.tabular(), fontSize = 10.sp, color = textSecondary)
                            Text(if (isZh) "${daysInMonth}日" else "Day $daysInMonth", style = MaterialTheme.typography.labelSmall.tabular(), fontSize = 10.sp, color = textSecondary)
                        } else {
                            dataPoints.forEach { pt ->
                                Text(pt.first, style = MaterialTheme.typography.labelSmall.tabular(), fontSize = 10.sp, color = textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
