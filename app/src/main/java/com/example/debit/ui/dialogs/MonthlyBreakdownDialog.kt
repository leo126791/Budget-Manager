package com.example.debit.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.debit.data.AppLanguage
import com.example.debit.data.TransactionType
import com.example.debit.ui.screens.DateGroup
import com.example.debit.ui.theme.DebitDesign
import com.example.debit.ui.theme.tabular
import com.example.debit.ui.utils.AppStrings
import com.example.debit.ui.utils.DateFormatUtils
import com.example.debit.ui.utils.getCategoryIcon
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun MonthlyBreakdownDialog(
    currentYearMonth: String,
    dateGroups: List<DateGroup>,
    totalExpense: Double,
    language: AppLanguage,
    onDismissRequest: () -> Unit
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors

    val activeDaysCount = dateGroups.size
    val dailyAverage = if (activeDaysCount > 0) totalExpense / activeDaysCount else 0.0

    val monthFormatted = if (isZh) {
        currentYearMonth.replace("-", "年") + "月"
    } else {
        currentYearMonth
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(28.dp),
            color = ext.cardSurface,
            border = BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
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
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FormatListNumbered,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "$monthFormatted " + (if (isZh) "財務開銷明細" else "Monthly Expense Details"),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = if (isZh) "全月消費紀錄總覽 (僅供檢視)" else "Monthly records overview (Read-only)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismissRequest, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppStrings.get("close", language)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Solid Stepped KPI Strip
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = AppStrings.get("month_spent", language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$${String.format(Locale.getDefault(), "%,.0f", totalExpense)}",
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .width(1.dp)
                                .background(ext.cardBorder)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = AppStrings.get("active_days", language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$activeDaysCount " + AppStrings.get("days_unit", language),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .width(1.dp)
                                .background(ext.cardBorder)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = AppStrings.get("daily_avg", language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$${String.format(Locale.getDefault(), "%,.0f", dailyAverage)}",
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (dateGroups.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.get("no_records", language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(dateGroups, key = { it.dateKey }) { dateGroup ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                                border = BorderStroke(1.dp, ext.cardBorder)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = dateGroup.displayDate,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        val dailyNetSign = when {
                                            dateGroup.totalDailyExpense > 0 -> "-"
                                            dateGroup.totalDailyExpense < 0 -> "+"
                                            else -> ""
                                        }
                                        val dailyNetColor = if (dateGroup.totalDailyExpense < 0) {
                                            ext.income
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }

                                        Text(
                                            text = "$dailyNetSign$${String.format(Locale.getDefault(), "%,.0f", abs(dateGroup.totalDailyExpense))}",
                                            style = MaterialTheme.typography.titleSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                            color = dailyNetColor
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = ext.cardBorder)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        dateGroup.transactions.forEach { tx ->
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp)),
                                                color = ext.cardSurface,
                                                border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.6f))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = MaterialTheme.colorScheme.primaryContainer,
                                                            modifier = Modifier.size(34.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    imageVector = getCategoryIcon(tx.category),
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }

                                                        Spacer(modifier = Modifier.width(10.dp))

                                                        Column {
                                                            Text(
                                                                text = AppStrings.getCategoryName(tx.category, language),
                                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )

                                                            val timeStr = DateFormatUtils.formatHM(Date(tx.date))
                                                            val localizedNote = tx.note.split(" • ").joinToString(" • ") { AppStrings.getSubCategoryName(it, language) }
                                                            val splitHint = if (tx.hasSplitBill) {
                                                                if (isZh) "自付 $${String.format(Locale.getDefault(), "%,.0f", tx.personalExpenseAmount)}"
                                                                else "Own $${String.format(Locale.getDefault(), "%,.0f", tx.personalExpenseAmount)}"
                                                            } else ""
                                                            val baseDetail = when {
                                                                localizedNote.isNotBlank() -> "$timeStr • $localizedNote"
                                                                tx.locationName.isNotBlank() -> "$timeStr • ${tx.locationName}"
                                                                else -> timeStr
                                                            }
                                                            val detailText = if (splitHint.isNotEmpty()) "$baseDetail • $splitHint" else baseDetail

                                                            Text(
                                                                text = detailText,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }

                                                    val sign = when (tx.type) {
                                                        TransactionType.INCOME -> "+"
                                                        TransactionType.TRANSFER -> "⇄ "
                                                        TransactionType.EXPENSE -> "-"
                                                    }
                                                    val amountColor = when (tx.type) {
                                                        TransactionType.INCOME -> ext.income
                                                        TransactionType.TRANSFER -> ext.transfer
                                                        TransactionType.EXPENSE -> MaterialTheme.colorScheme.onSurface
                                                    }

                                                    Text(
                                                        text = "$sign$${String.format(Locale.getDefault(), "%,.0f", tx.amount)}",
                                                        style = MaterialTheme.typography.bodyLarge.tabular().copy(fontWeight = FontWeight.Bold),
                                                        color = amountColor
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

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onDismissRequest,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = AppStrings.get("close", language),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
