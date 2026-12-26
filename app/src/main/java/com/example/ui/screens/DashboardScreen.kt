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
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ExpenseRecord
import com.example.data.SavingsGoal
import com.example.data.UiState
import com.example.data.YearMonthKey
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.IconButton
import com.example.data.cycleKeyForDateKey
import com.example.ui.components.CashflowSummaryCard
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyExpensesView
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.ExpenseRowCard
import com.example.ui.components.HorizontalBreakdownBar
import com.example.ui.components.LocalMigrationBanner
import com.example.ui.components.MonthNavigatorHeader
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusEvaluationBadge
import com.example.ui.theme.ThemeMode
import com.example.util.AnnualEvaluation
import com.example.util.Formatters
import com.example.util.MonthlyEvaluation
import kotlin.math.abs

@Composable
fun DashboardScreen(
    displayName: String,
    selectedMonth: YearMonthKey,
    expensesState: UiState<List<ExpenseRecord>>,
    monthlyEval: MonthlyEvaluation,
    annualEval: AnnualEvaluation,
    savingsGoals: List<SavingsGoal> = emptyList(),
    isLocalMode: Boolean = false,
    localRecordCount: Int = 0,
    isMigrating: Boolean = false,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onCycleTheme: () -> Unit = {},
    onMigrateLocal: () -> Unit = {},
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (ExpenseRecord) -> Unit,
    onOpenEvaluation: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSavings: () -> Unit = {},
    onOpenAnnualPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstName = displayName.substringBefore(" ").takeIf { it.isNotBlank() } ?: "Sahabat"

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Greeting Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Halo, $firstName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Periode ${Formatters.cyclePeriodRangeLabel(annualEval.periodMonths, annualEval.cycleStartDay)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onCycleTheme,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            val icon = when (themeMode) {
                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                                ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = "Ganti tema (${themeMode.label})",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenAnnualPlan)
                                .testTag("period_badge_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "12 Bln",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Month switcher
            item {
                MonthNavigatorHeader(
                    selectedMonth = selectedMonth,
                    onPrevMonth = onPrevMonth,
                    onNextMonth = onNextMonth,
                    subtitle = if (monthlyEval.cycleStartDay > 1) {
                        "${monthlyEval.cycleRangeLabel} • ${monthlyEval.transactionCount} transaksi"
                    } else {
                        "${monthlyEval.transactionCount} transaksi tercatat"
                    }
                )
            }

            if (expensesState is UiState.Error) {
                item {
                    ErrorStateBanner(message = expensesState.message)
                }
            }

            if (expensesState is UiState.Loading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            // Local-to-cloud migration prompt when signed in with Google and Room still has records
            if (!isLocalMode && localRecordCount > 0) {
                item {
                    LocalMigrationBanner(
                        localCount = localRecordCount,
                        isMigrating = isMigrating,
                        onMigrate = onMigrateLocal
                    )
                }
            }

            // Hero Dark Emerald Summary Card
            item {
                MonthlyHeroCard(
                    eval = monthlyEval,
                    onOpenEvaluation = onOpenEvaluation
                )
            }

            // Monthly Cashflow Summary Card (Pemasukan, Pengeluaran, Saldo Bersih, Rasio Tabungan)
            item {
                CashflowSummaryCard(
                    title = "Arus Kas ${Formatters.monthShort(selectedMonth.month)} ${selectedMonth.year}",
                    totalIncome = monthlyEval.totalIncome,
                    totalSpent = monthlyEval.totalSpent,
                    netCashflow = monthlyEval.netCashflow,
                    savingsRate = monthlyEval.savingsRate
                )
            }

            // Compact Savings Summary Card linking to Tabungan tab
            item {
                val totalSaved = savingsGoals.sumOf { it.currentAmount }
                val totalTarget = savingsGoals.sumOf { it.targetAmount }
                val progress = if (totalTarget > 0L) (totalSaved.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f) else 0f
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenSavings)
                        .testTag("dashboard_savings_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Tabungan & Target",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = if (savingsGoals.isEmpty()) "Buat target →" else "${savingsGoals.size} target →",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (savingsGoals.isEmpty()) {
                            Text(
                                text = "Pisahkan Dana Darurat, liburan, atau impian Anda agar lebih terarah.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = Formatters.rupiah(totalSaved),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${Formatters.formatPercent(progress)} dari ${Formatters.rupiahCompact(totalTarget)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }

            // Quick Insight Evaluation Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenEvaluation)
                        .testTag("dashboard_insight_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoGraph,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Evaluasi Cepat",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            StatusEvaluationBadge(status = monthlyEval.status)
                        }
                        Text(
                            text = monthlyEval.insightHeadline,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = monthlyEval.insightSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Quick Stats Row (Rata-rata harian & Total 1 Tahun)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatMiniCard(
                        label = "Rata-rata / Hari Aktif",
                        value = Formatters.rupiahCompact(monthlyEval.averagePerActiveDay),
                        subtext = if (monthlyEval.peakDay != null) {
                            "Puncak tgl ${monthlyEval.peakDay}"
                        } else "Belum ada data",
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        label = "Total 1 Tahun",
                        value = Formatters.rupiahCompact(annualEval.totalSpent),
                        subtext = "${annualEval.activeMonthCount} dari 12 bulan terisi",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Top 3 Categories
            if (monthlyEval.categoryBreakdowns.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SectionHeader(
                                title = "Terbanyak Dipakai Untuk",
                                actionLabel = "Detail",
                                onAction = onOpenEvaluation
                            )
                            monthlyEval.categoryBreakdowns.take(3).forEach { cat ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CategoryBadge(category = cat.category, sizeDp = 40)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = cat.category.shortLabel,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${Formatters.rupiah(cat.amount)} (${Formatters.formatPercent(cat.share)})",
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

            // Recent transactions section
            val monthExpenses = (expensesState as? UiState.Success)?.data
                ?.filter { (cycleKeyForDateKey(it.dateKey, monthlyEval.cycleStartDay) ?: YearMonthKey.fromKey(it.yearMonth)) == selectedMonth }
                .orEmpty()

            item {
                SectionHeader(
                    title = "Pengeluaran Terbaru",
                    actionLabel = if (monthExpenses.size > 4) "Lihat Semua" else null,
                    onAction = if (monthExpenses.size > 4) onOpenHistory else null
                )
            }

            if (expensesState is UiState.Success && monthExpenses.isEmpty()) {
                item {
                    EmptyExpensesView(
                        title = "Belum ada catatan bulan ini",
                        subtitle = "Mulai catat pengeluaran harian untuk ${Formatters.yearMonthLabel(selectedMonth)} agar tren 1 tahun Anda terbentuk otomatis.",
                        actionLabel = stringResource(R.string.action_add_expense),
                        onAction = onAddExpense
                    )
                }
            } else {
                items(monthExpenses.take(5), key = { it.id }) { expense ->
                    ExpenseRowCard(
                        expense = expense,
                        onClick = { onEditExpense(expense) },
                        showDate = true
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyHeroCard(
    eval: MonthlyEvaluation,
    onOpenEvaluation: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_year_banner)
    } else null

    val isOver = eval.budget > 0L && eval.totalSpent > eval.budget
    val progress = eval.budgetRatio.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpenEvaluation)
    ) {
        AsyncImage(
            model = R.drawable.img_year_banner,
            contentDescription = stringResource(R.string.cd_year_banner),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xDD0A2E22), Color(0x8809261D))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Pengeluaran",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFD5E6DD)
                )
                eval.deltaFromPrevPercent?.let { dp ->
                    val isUp = dp > 0.01f
                    val pct = (abs(dp) * 100f).toInt()
                    Surface(
                        color = if (isUp) Color(0x38EC9B7E) else Color(0x3884C9AB),
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isUp) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = if (isUp) Color(0xFFFFCFC0) else Color(0xFFB7F0D6),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${if (isUp) "+" else "-"}$pct% vs bln lalu",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isUp) Color(0xFFFFCFC0) else Color(0xFFB7F0D6)
                            )
                        }
                    }
                }
            }

            Text(
                text = Formatters.rupiah(eval.totalSpent),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = Color(0xFFFBF8F3),
                maxLines = 1
            )

            // Progress bar vs budget
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isOver) Color(0xFFEC9B7E) else Color(0xFFE3B866)
                                )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isOver) {
                            "Lewat ${Formatters.rupiahCompact(abs(eval.remaining))}"
                        } else {
                            "Sisa ${Formatters.rupiah(eval.remaining)}"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (isOver) Color(0xFFFFCFC0) else Color(0xFFD6EDE2)
                    )
                    Text(
                        text = "Target ${Formatters.rupiahCompact(eval.budget)} (${Formatters.formatPercent(eval.budgetRatio)})",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = Color(0xFFD5E6DD)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    subtext: String,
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
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
