package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.MonthlyPlan
import com.example.data.YearMonthKey
import com.example.ui.components.AnnualMonthlyBarChart
import com.example.ui.components.CashflowSummaryCard
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CategoryComparisonCard
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.DailyCalendarHeatmap
import com.example.ui.components.EmptyExpensesView
import com.example.ui.components.ExpenseRowCard
import com.example.ui.components.ExportActionsRow
import com.example.ui.components.HorizontalBreakdownBar
import com.example.ui.components.MonthNavigatorHeader
import com.example.ui.components.StatusEvaluationBadge
import com.example.ui.components.WeeklySpendingChart
import com.example.ui.theme.LocalSakuSemanticColors
import com.example.util.AnnualEvaluation
import com.example.util.EvaluationStatus
import com.example.util.Formatters
import com.example.util.MonthlyEvaluation
import kotlin.math.abs

@Composable
fun EvaluationScreen(
    selectedMonth: YearMonthKey,
    monthlyEval: MonthlyEvaluation,
    annualEval: AnnualEvaluation,
    currentMonthlyPlan: MonthlyPlan?,
    isSaving: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonthFromYear: (YearMonthKey) -> Unit,
    onSaveReflection: (YearMonthKey, Long?, String?, String?) -> Unit,
    onEditExpense: (ExpenseRecord) -> Unit,
    onAddExpense: () -> Unit,
    onExportPdf: (allYear: Boolean) -> Unit = {},
    onExportCsv: (allYear: Boolean) -> Unit = {},
    onShareSummary: (allYear: Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 0 = Bulanan, 1 = 1 Tahun
    var mode by remember { mutableIntStateOf(0) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Evaluasi Keuangan",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Segmented mode toggle: Bulanan | 1 Tahun
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("eval_mode_monthly")
                    ) { Text("Evaluasi Bulanan") }
                    SegmentedButton(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("eval_mode_annual")
                    ) { Text("Rekap 1 Tahun") }
                }
            }

            if (mode == 0) {
                item {
                    MonthNavigatorHeader(
                        selectedMonth = selectedMonth,
                        onPrevMonth = onPrevMonth,
                        onNextMonth = onNextMonth,
                        subtitle = buildString {
                            append(monthlyEval.cycleRangeLabel)
                            if (monthlyEval.hasBudgetOverride) append(" • Target khusus")
                        }
                    )
                }

                // Monthly verdict card
                item {
                    MonthlyVerdictCard(eval = monthlyEval)
                }

                // Cashflow summary (Pemasukan, Pengeluaran, Saldo Bersih, Rasio Tabungan)
                item {
                    CashflowSummaryCard(
                        title = "Arus Kas Bulanan",
                        totalIncome = monthlyEval.totalIncome,
                        totalSpent = monthlyEval.totalSpent,
                        netCashflow = monthlyEval.netCashflow,
                        savingsRate = monthlyEval.savingsRate
                    )
                }

                // Export / Share row
                item {
                    ExportActionsRow(
                        onExportPdf = { onExportPdf(false) },
                        onExportCsv = { onExportCsv(false) },
                        onShareSummary = { onShareSummary(false) }
                    )
                }

                // Interactive Calendar Heatmap
                item {
                    DailyCalendarHeatmap(
                        yearMonth = selectedMonth,
                        cycleStartDay = monthlyEval.cycleStartDay,
                        dailySpendingByDateKey = monthlyEval.dailySpendingByDateKey,
                        dailyIncomeByDateKey = monthlyEval.dailyIncomeByDateKey
                    )
                }

                if (monthlyEval.transactionCount == 0) {
                    item {
                        EmptyExpensesView(
                            title = "Evaluasi belum tersedia",
                            subtitle = "Catat minimal satu pengeluaran di ${Formatters.yearMonthLabel(selectedMonth)} untuk melihat diagram kategori, pola mingguan, dan rekomendasi.",
                            actionLabel = "Catat Pengeluaran",
                            onAction = onAddExpense
                        )
                    }
                } else {
                    // Donut chart + interactive category breakdown
                    item {
                        CategoryBreakdownCard(eval = monthlyEval)
                    }

                    // Category delta vs previous month
                    item {
                        CategoryComparisonCard(
                            prevMonth = selectedMonth.plusMonths(-1),
                            deltas = monthlyEval.categoryDeltas
                        )
                    }

                    // Needs vs Fixed vs Wants
                    item {
                        SpendingTypeCard(eval = monthlyEval)
                    }

                    // Weekly spending pattern
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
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
                                    Text(
                                        text = "Pola Pengeluaran Mingguan",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (monthlyEval.peakDay != null) {
                                        Text(
                                            text = "Puncak: Tgl ${monthlyEval.peakDay}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                WeeklySpendingChart(buckets = monthlyEval.weeklyBuckets)
                            }
                        }
                    }

                    // Payment method breakdown
                    if (monthlyEval.paymentBreakdowns.isNotEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Metode Pembayaran Terbanyak",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    monthlyEval.paymentBreakdowns.forEach { pm ->
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = pm.method.icon,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "${pm.method.label} (${pm.count}x)",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Text(
                                                    text = "${Formatters.rupiah(pm.amount)} • ${Formatters.formatPercent(pm.share)}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            HorizontalBreakdownBar(
                                                color = MaterialTheme.colorScheme.primary,
                                                fraction = pm.share,
                                                height = 6.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Top 5 largest expenses
                    item {
                        Text(
                            text = "5 Pengeluaran Terbesar",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(monthlyEval.topExpenses, key = { "top_${it.id}" }) { exp ->
                        ExpenseRowCard(
                            expense = exp,
                            onClick = { onEditExpense(exp) },
                            showDate = true
                        )
                    }
                }

                // Editable monthly reflection note
                item {
                    ReflectionNoteCard(
                        ym = selectedMonth,
                        existingPlan = currentMonthlyPlan,
                        isSaving = isSaving,
                        onSave = { note, goal ->
                            onSaveReflection(selectedMonth, currentMonthlyPlan?.budgetOverride, note, goal)
                        }
                    )
                }
            } else {
                // ANNUAL 12-MONTH EVALUATION MODE
                item {
                    AnnualOverviewCard(annualEval = annualEval)
                }

                item {
                    CashflowSummaryCard(
                        title = "Arus Kas 1 Tahun",
                        totalIncome = annualEval.totalIncome,
                        totalSpent = annualEval.totalSpent,
                        netCashflow = annualEval.netCashflow,
                        savingsRate = annualEval.savingsRate
                    )
                }

                item {
                    ExportActionsRow(
                        onExportPdf = { onExportPdf(true) },
                        onExportCsv = { onExportCsv(true) },
                        onShareSummary = { onShareSummary(true) }
                    )
                }

                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Tren Pengeluaran 12 Bulan",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ketuk batang bulan mana saja untuk membuka evaluasi lengkapnya.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AnnualMonthlyBarChart(
                                items = annualEval.monthlyItems,
                                activeMonth = selectedMonth,
                                onSelectMonth = { ym ->
                                    onSelectMonthFromYear(ym)
                                    mode = 0
                                }
                            )
                        }
                    }
                }

                // Highlights: Lowest & Highest month
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HighlightMonthCard(
                            title = "Bulan Paling Hemat",
                            monthLabel = annualEval.lowestMonth?.let { Formatters.yearMonthShort(it.yearMonth) } ?: "-",
                            amountLabel = annualEval.lowestMonth?.let { Formatters.rupiahCompact(it.totalSpent) } ?: "Belum ada",
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        HighlightMonthCard(
                            title = "Bulan Tertinggi",
                            monthLabel = annualEval.highestMonth?.let { Formatters.yearMonthShort(it.yearMonth) } ?: "-",
                            amountLabel = annualEval.highestMonth?.let { Formatters.rupiahCompact(it.totalSpent) } ?: "Belum ada",
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Annual Category Distribution
                if (annualEval.categoryBreakdowns.isNotEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "Distribusi Kategori Setahun",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                annualEval.categoryBreakdowns.forEach { cat ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CategoryBadge(category = cat.category, sizeDp = 38)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${cat.category.shortLabel} (${cat.count}x)",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${Formatters.rupiah(cat.amount)} • ${Formatters.formatPercent(cat.share)}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            HorizontalBreakdownBar(
                                                color = cat.category.color,
                                                fraction = cat.share,
                                                height = 7.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 12-Month Breakdown List
                item {
                    Text(
                        text = "Rincian Evaluasi Per Bulan",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(annualEval.monthlyItems, key = { it.yearMonth.key }) { item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onSelectMonthFromYear(item.yearMonth)
                                mode = 0
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = Formatters.yearMonthLabel(item.yearMonth),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    StatusEvaluationBadge(status = item.status)
                                }
                                Text(
                                    text = if (item.topCategory != null) {
                                        "Terbanyak: ${item.topCategory.shortLabel} • ${item.transactionCount} transaksi"
                                    } else {
                                        "Target ${Formatters.rupiahCompact(item.budget)} • Belum ada catatan"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = Formatters.rupiahCompact(item.totalSpent),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (item.budget > 0 && item.totalSpent > item.budget) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Buka evaluasi",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyVerdictCard(eval: MonthlyEvaluation) {
    val semantic = LocalSakuSemanticColors.current
    val statusColor = when (eval.status) {
        EvaluationStatus.EMPTY -> semantic.neutral
        EvaluationStatus.VERY_SAVING, EvaluationStatus.ON_TRACK -> semantic.success
        EvaluationStatus.CAUTION -> semantic.warning
        EvaluationStatus.OVER_BUDGET -> semantic.danger
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusEvaluationBadge(status = eval.status)
                Text(
                    text = "${Formatters.formatPercent(eval.budgetRatio)} dari target",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = eval.insightHeadline,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = eval.insightSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalBreakdownBar(
                color = statusColor,
                fraction = eval.budgetRatio,
                height = 9.dp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Terpakai: ${Formatters.rupiah(eval.totalSpent)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Target: ${Formatters.rupiah(eval.budget)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(eval: MonthlyEvaluation) {
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Porsi per Kategori",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${eval.categoryBreakdowns.size} kategori aktif",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            CategoryDonutChart(
                breakdowns = eval.categoryBreakdowns,
                totalSpent = eval.totalSpent,
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it }
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                eval.categoryBreakdowns.forEach { cat ->
                    val isSelected = selectedCategory == cat.category
                    val target = cat.budgetTarget
                    val overCatTarget = target != null && cat.amount > target

                    Surface(
                        color = if (isSelected) cat.category.color.copy(alpha = 0.10f) else Color.Transparent,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedCategory = if (isSelected) null else cat.category
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(cat.category.color)
                                )
                                Text(
                                    text = "${cat.category.label} (${cat.count}x)",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = Formatters.rupiah(cat.amount),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (overCatTarget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            HorizontalBreakdownBar(
                                color = cat.category.color,
                                fraction = cat.share,
                                height = 6.dp
                            )
                            if (target != null) {
                                Text(
                                    text = if (overCatTarget) {
                                        "Melebihi batas kategori ${Formatters.rupiahCompact(target)}"
                                    } else {
                                        "Target kategori: ${Formatters.rupiahCompact(target)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (overCatTarget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpendingTypeCard(eval: MonthlyEvaluation) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Kebutuhan vs Keinginan",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Stacked bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                eval.typeBreakdowns.forEach { tb ->
                    if (tb.share > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(tb.share)
                                .height(14.dp)
                                .background(tb.type.color)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                eval.typeBreakdowns.forEach { tb ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(tb.type.color)
                            )
                            Column {
                                Text(
                                    text = tb.type.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tb.type.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Formatters.rupiah(tb.amount),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = Formatters.formatPercent(tb.share),
                                style = MaterialTheme.typography.labelSmall,
                                color = tb.type.color
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReflectionNoteCard(
    ym: YearMonthKey,
    existingPlan: MonthlyPlan?,
    isSaving: Boolean,
    onSave: (note: String?, goal: String?) -> Unit
) {
    var note by remember(ym, existingPlan?.reflectionNote) {
        mutableStateOf(existingPlan?.reflectionNote ?: "")
    }
    var goal by remember(ym, existingPlan?.focusGoal) {
        mutableStateOf(existingPlan?.focusGoal ?: "")
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Catatan Refleksi ${Formatters.monthShort(ym.month)} ${ym.year}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Tulis pelajaran keuangan bulan ini dan target perbaikan untuk bulan berikutnya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(500) },
                label = { Text("Evaluasi pribadi bulan ini") },
                placeholder = { Text("Contoh: Pengeluaran makan di luar naik karena sering lembur.") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reflection_note_input")
            )
            OutlinedTextField(
                value = goal,
                onValueChange = { goal = it.take(160) },
                label = { Text("Fokus perbaikan bulan depan") },
                placeholder = { Text("Contoh: Masak sendiri minimal 4x seminggu") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("focus_goal_input")
            )
            Button(
                onClick = {
                    onSave(
                        note.trim().takeIf { it.isNotEmpty() },
                        goal.trim().takeIf { it.isNotEmpty() }
                    )
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_reflection_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Simpan Catatan Evaluasi")
            }
        }
    }
}

@Composable
private fun AnnualOverviewCard(annualEval: AnnualEvaluation) {
    val isOver = annualEval.totalBudget > 0L && annualEval.totalSpent > annualEval.totalBudget
    val semantic = LocalSakuSemanticColors.current
    val highlightColor = if (isOver) {
        if (semantic.isDark) Color(0xFF4A1B0A) else Color(0xFFFFCFC0)
    } else {
        if (semantic.isDark) Color(0xFF3C2900) else Color(0xFFFCE5B8)
    }
    Surface(
        color = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Periode ${Formatters.cyclePeriodRangeLabel(annualEval.periodMonths, annualEval.cycleStartDay)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
            )
            Text(
                text = Formatters.rupiah(annualEval.totalSpent),
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rata-rata / bulan aktif",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                    )
                    Text(
                        text = Formatters.rupiahCompact(annualEval.averageMonthlySpent),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOver) "Melebihi kuota tahun" else "Sisa kuota 1 tahun",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                    )
                    Text(
                        text = Formatters.rupiahCompact(abs(annualEval.remainingAnnual)),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = highlightColor
                    )
                }
            }
            Text(
                text = "${annualEval.totalTransactions} transaksi total • ${annualEval.overBudgetMonthCount} bulan melewati target",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun HighlightMonthCard(
    title: String,
    monthLabel: String,
    amountLabel: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.titleMedium,
                color = accent
            )
            Text(
                text = amountLabel,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
