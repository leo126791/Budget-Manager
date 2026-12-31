package com.example.debit.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.debit.data.AppLanguage
import com.example.debit.data.Transaction
import com.example.debit.data.TransactionType
import com.example.debit.ui.theme.DebitDesign
import com.example.debit.ui.theme.LedgerChartPaletteLight
import com.example.debit.ui.theme.tabular
import com.example.debit.ui.utils.AppStrings
import com.example.debit.ui.utils.DateFormatUtils
import com.example.debit.ui.utils.DebitSprings
import com.example.debit.ui.utils.bouncyClickable
import com.example.debit.ui.utils.getCategoryIcon
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HandDrawnBorder(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(
            width = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )
        drawRoundRect(
            color = color,
            style = stroke,
            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
        )
    }
}

/**
 * 1. Editorial Vault Hero Card (Estimated Monthly Savings)
 */
@Composable
fun Modern3DSavingsHeroCard(
    totalBudget: Double,
    totalExpense: Double,
    remainingBudget: Double,
    language: AppLanguage,
    onOpenMonthlyBreakdown: () -> Unit
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors
    val estimatedSavings = if (totalBudget > 0) maxOf(0.0, remainingBudget) else maxOf(0.0, totalBudget - totalExpense)
    val progress = if (totalBudget > 0) (totalExpense / totalBudget).toFloat().coerceIn(0f, 1f) else 0f
    val remainingProgressPercent = maxOf(0, (100 - (progress * 100)).toInt())
    val spentPercent = (progress * 100).toInt()
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = DebitSprings.expressiveSpatial(),
        label = "savingsProgress"
    )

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
                .background(
                    Brush.linearGradient(
                        colors = listOf(ext.heroStart, ext.heroEnd)
                    )
                )
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isZh) "預估本月儲蓄" else "Estimated Savings",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ext.heroOnSurfaceMuted
                )

                Surface(
                    shape = CircleShape,
                    color = ext.heroCardSubtle,
                    border = BorderStroke(1.dp, ext.heroCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ext.heroAccent)
                        )
                        Text(
                            text = if (isZh) "即時結算" else "Live Sync",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = ext.heroAccent
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$${String.format(Locale.getDefault(), "%,.0f", estimatedSavings)}",
                    style = MaterialTheme.typography.displaySmall.tabular().copy(fontSize = 38.sp),
                    color = ext.heroOnSurface
                )
                Text(
                    text = "TWD",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ext.heroAccent,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isZh) "儲蓄容量水位" else "Savings Capacity",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.heroOnSurfaceMuted
                    )
                    Text(
                        text = if (isZh) "剩餘 $remainingProgressPercent%" else "Left $remainingProgressPercent%",
                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                        color = ext.heroAccent
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(ext.heroCardSubtle)
                        .border(1.dp, ext.heroCardBorder, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(ext.heroAccent)
                    )
                }
            }

            // Stepped Solid Footer Sub-Card (Zero Cheap Black Alpha)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.heroCardSubtle,
                border = BorderStroke(1.dp, ext.heroCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isZh) "本月累積花費" else "Total Spent",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.heroOnSurfaceMuted
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$${String.format(Locale.getDefault(), "%,.0f", totalExpense)}",
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = ext.heroOnSurface
                            )
                            Text(
                                text = "($spentPercent%)",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = ext.heroAccent,
                                modifier = Modifier.padding(bottom = 1.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(ext.heroCardBorder)
                    )

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isZh) "月預算金庫" else "Total Budget",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.heroOnSurfaceMuted
                        )
                        Text(
                            text = "$${String.format(Locale.getDefault(), "%,.0f", totalBudget)}",
                            style = MaterialTheme.typography.titleMedium.tabular(),
                            color = ext.heroOnSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Side-by-Side KPI Cards: Spent & Remaining Left
 */
@Composable
fun Modern3DStatRow(
    totalExpense: Double,
    totalBudget: Double,
    remainingBudget: Double,
    language: AppLanguage
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors
    val spentPercent = if (totalBudget > 0) (totalExpense / totalBudget * 100).toInt() else 0
    val daysInMonth = Calendar.getInstance().getActualMaximum(Calendar.DAY_OF_MONTH)
    val currentDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    val remainingDays = maxOf(1, daysInMonth - currentDay + 1)
    val dailyAvailable = if (remainingBudget > 0) remainingBudget / remainingDays else 0.0

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isZh) "總花費" else "Spent",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.expenseContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                                contentDescription = null,
                                tint = ext.expense,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "$${String.format(Locale.getDefault(), "%,.0f", totalExpense)}",
                    style = MaterialTheme.typography.headlineSmall.tabular(),
                    color = ext.expense
                )
                Text(
                    text = if (isZh) "佔總預算 $spentPercent%" else "Used $spentPercent% of budget",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isZh) "預算剩餘" else "Remaining",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (remainingBudget >= 0) ext.incomeContainer else ext.expenseContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (remainingBudget >= 0) ext.income else ext.expense,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "$${String.format(Locale.getDefault(), "%,.0f", maxOf(0.0, remainingBudget))}",
                    style = MaterialTheme.typography.headlineSmall.tabular(),
                    color = if (remainingBudget >= 0) ext.income else ext.expense
                )
                Text(
                    text = if (isZh) "剩餘日均可花 $${String.format(Locale.getDefault(), "%,.0f", dailyAvailable)}" else "Daily left $${String.format(Locale.getDefault(), "%,.0f", dailyAvailable)}",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

val paletteColors = LedgerChartPaletteLight

/**
 * 3. Spending Allocation Card (Dynamic Real Categories)
 */
@Composable
fun Modern3DAllocationCard(
    categoryExpenses: Map<String, Double>,
    totalExpense: Double,
    language: AppLanguage
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors
    val palette = ext.chartPalette

    val activeCategories = categoryExpenses.filter { it.value > 0 }.entries.sortedByDescending { it.value }
    val effectiveTotal = if (totalExpense > 0) totalExpense else activeCategories.sumOf { it.value }

    val slices = if (activeCategories.isNotEmpty() && effectiveTotal > 0) {
        activeCategories.mapIndexed { index, entry ->
            val localizedName = AppStrings.getCategoryName(entry.key, language)
            val percent = (entry.value / effectiveTotal).toFloat()
            val color = palette[index % palette.size]
            Triple(localizedName, percent, color)
        }
    } else {
        listOf(
            Triple(if (isZh) "尚無花費" else "No Data", 1.0f, MaterialTheme.colorScheme.surfaceContainerHighest)
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isZh) "本月預算佔比結構" else "Budget Allocation",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isZh) "前四大主力開銷類別比例" else "Top 4 spending categories",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(124.dp)
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val stroke = 18.dp.toPx()
                        var startAngle = -90f

                        slices.forEach { (_, percent, color) ->
                            val sweep = percent * 360f
                            val gap = if (slices.size > 1 && sweep > 6f) 4f else 0f
                            drawArc(
                                color = color,
                                startAngle = startAngle + gap / 2f,
                                sweepAngle = (sweep - gap).coerceAtLeast(1f),
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            startAngle += sweep
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isZh) "總支出" else "Spent",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$${String.format(Locale.getDefault(), "%,.0f", totalExpense)}",
                            style = MaterialTheme.typography.titleSmall.tabular().copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    slices.take(4).forEach { (label, percent, color) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(color, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${(percent * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                    color = color
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(percent.coerceIn(0.03f, 1f))
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. Tactile Ledger Transaction Card Item
 */
@Composable
fun Modern3DTransactionItem(
    transaction: Transaction,
    language: AppLanguage,
    isDragDateReorderEnabled: Boolean = false,
    onStartDrag: () -> Unit = {},
    onDrag: (Offset) -> Unit = {},
    onEndDrag: () -> Unit = {},
    onCancelDrag: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = DebitDesign.colors
    val timeStr = DateFormatUtils.formatHM(Date(transaction.date))
    val localizedCategory = AppStrings.getCategoryName(transaction.category, language)
    val localizedNote = if (transaction.note.isNotBlank()) {
        transaction.note.split(" • ").joinToString(" • ") { AppStrings.getSubCategoryName(it, language) }
    } else ""

    val locPrefix = if (transaction.locationName.isNotBlank()) "${transaction.locationName} • " else ""
    val noteDisplay = "$locPrefix${if (localizedNote.isNotBlank()) "$localizedNote • $timeStr" else timeStr}"

    val amountColor = when (transaction.type) {
        TransactionType.INCOME -> ext.income
        TransactionType.TRANSFER -> ext.transfer
        TransactionType.EXPENSE -> MaterialTheme.colorScheme.onSurface
    }
    val amountPrefix = when (transaction.type) {
        TransactionType.INCOME -> "+"
        TransactionType.TRANSFER -> "⇄ "
        TransactionType.EXPENSE -> "-"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(transaction, isDragDateReorderEnabled) {
                if (isDragDateReorderEnabled) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onStartDrag() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount)
                        },
                        onDragEnd = { onEndDrag() },
                        onDragCancel = { onCancelDrag() }
                    )
                }
            }
    ) {
        Card(
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val chipBgColor = when (transaction.type) {
                        TransactionType.INCOME -> ext.incomeContainer
                        TransactionType.TRANSFER -> ext.transferContainer
                        TransactionType.EXPENSE -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val chipTintColor = when (transaction.type) {
                        TransactionType.INCOME -> ext.income
                        TransactionType.TRANSFER -> ext.transfer
                        TransactionType.EXPENSE -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = chipBgColor,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = getCategoryIcon(transaction.category),
                                contentDescription = localizedCategory,
                                tint = chipTintColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = localizedCategory,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (transaction.type == TransactionType.EXPENSE && transaction.deductFromPool) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.ZH) "不計入預算" else "Excl.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (transaction.accountName.isNotBlank() && transaction.accountName != "現金") {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = transaction.accountName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = noteDisplay,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$amountPrefix$${String.format(Locale.getDefault(), "%,.0f", transaction.amount)}",
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = amountColor
                    )

                    IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = AppStrings.get("edit_item", language),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = AppStrings.get("delete_item", language),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
