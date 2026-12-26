package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CycleDay
import com.example.data.YearMonthKey
import com.example.ui.theme.LocalSakuSemanticColors
import com.example.util.CategoryDelta
import com.example.util.Formatters
import kotlin.math.abs

@Composable
fun CashflowSummaryCard(
    title: String,
    totalIncome: Long,
    totalSpent: Long,
    netCashflow: Long,
    savingsRate: Float?,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSakuSemanticColors.current
    val isPositive = netCashflow >= 0L
    val netColor = if (isPositive) semantic.success else semantic.danger
    val netBg = if (isPositive) semantic.successBg else semantic.dangerBg

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (savingsRate != null) {
                    Surface(color = netBg, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = "Tabungan ${Formatters.formatPercent(savingsRate)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = netColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = semantic.successBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = semantic.success,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Pemasukan",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.success
                            )
                        }
                        Text(
                            text = Formatters.rupiahCompact(totalIncome),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = semantic.success,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    color = semantic.dangerBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = semantic.danger,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Pengeluaran",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.danger
                            )
                        }
                        Text(
                            text = Formatters.rupiahCompact(totalSpent),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = semantic.danger,
                            maxLines = 1
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPositive) "Saldo Bersih (Surplus)" else "Saldo Bersih (Defisit)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = (if (netCashflow > 0L) "+" else "") + Formatters.rupiah(netCashflow),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = netColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun DailyCalendarHeatmap(
    yearMonth: YearMonthKey,
    cycleStartDay: Int = 1,
    dailySpendingByDateKey: Map<String, Long>,
    dailyIncomeByDateKey: Map<String, Long>,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSakuSemanticColors.current
    val days = remember(yearMonth, cycleStartDay) { yearMonth.cycleDays(cycleStartDay) }
    val startOffset = days.firstOrNull()?.dayOfWeekOffset ?: 0
    val maxSpend = remember(dailySpendingByDateKey) {
        dailySpendingByDateKey.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    }
    var selectedDate by remember(yearMonth, cycleStartDay) { mutableStateOf<CycleDay?>(null) }

    val dayHeaders = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val cells = remember(days, startOffset) {
        buildList<CycleDay?> {
            repeat(startOffset) { add(null) }
            addAll(days)
            while (size % 7 != 0) add(null)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kalender Pengeluaran Harian",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (cycleStartDay > 1) {
                        Text(
                            text = Formatters.cycleRangeLabel(yearMonth, cycleStartDay),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "Ketuk tanggal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                dayHeaders.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { cell ->
                            if (cell == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            } else {
                                val spend = dailySpendingByDateKey[cell.dateKey] ?: 0L
                                val inc = dailyIncomeByDateKey[cell.dateKey] ?: 0L
                                val intensity = if (spend > 0L) (spend.toFloat() / maxSpend.toFloat()).coerceIn(0.18f, 1f) else 0f
                                val bgColor = when {
                                    spend > 0L -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f + intensity * 0.72f)
                                    inc > 0L -> semantic.successBg
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                }
                                val textColor = if (intensity > 0.6f) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                                val isSelected = selectedDate?.dateKey == cell.dateKey
                                val showMonthTag = cycleStartDay > 1 && (cell.day == 1 || cell.dateKey == days.first().dateKey)

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgColor)
                                        .clickable { selectedDate = if (isSelected) null else cell }
                                        .testTag("heatmap_day_${cell.dateKey}")
                                ) {
                                    if (isSelected) {
                                        Surface(
                                            color = Color.Transparent,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondary),
                                            modifier = Modifier.matchParentSize()
                                        ) {}
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = cell.day.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (spend > 0L || inc > 0L || showMonthTag) FontWeight.Bold else FontWeight.Normal,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = textColor
                                        )
                                        if (showMonthTag) {
                                            Text(
                                                text = Formatters.monthShort(cell.month),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 8.sp,
                                                    lineHeight = 9.sp
                                                ),
                                                color = textColor.copy(alpha = 0.8f)
                                            )
                                        } else if (inc > 0L && spend > 0L) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(
                                                        if (intensity > 0.6f) MaterialTheme.colorScheme.onPrimary
                                                        else semantic.success
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legend row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow))
                    Text("Kosong", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)))
                    Text("Ringan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)))
                    Text("Tinggi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(semantic.successBg))
                    Text("Masuk", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            selectedDate?.let { sel ->
                val spend = dailySpendingByDateKey[sel.dateKey] ?: 0L
                val inc = dailyIncomeByDateKey[sel.dateKey] ?: 0L
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${sel.day} ${Formatters.monthLabel(sel.month)} ${sel.year}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Keluar: ${Formatters.rupiah(spend)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (spend > 0L) semantic.danger else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (inc > 0L) {
                                Text(
                                    text = "Masuk: +${Formatters.rupiah(inc)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = semantic.success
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
fun CategoryComparisonCard(
    prevMonth: YearMonthKey,
    deltas: List<CategoryDelta>,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSakuSemanticColors.current

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Perbandingan Kategori vs ${Formatters.monthShort(prevMonth.month)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Lihat pos yang naik atau turun dibanding siklus sebelumnya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (deltas.isEmpty()) {
                Text(
                    text = "Belum cukup data siklus ini atau ${Formatters.monthLabel(prevMonth.month)} untuk dibandingkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                deltas.take(6).forEach { item ->
                    val isUp = item.deltaAmount > 0L
                    val isDown = item.deltaAmount < 0L
                    val pillColor = when {
                        isUp -> semantic.danger
                        isDown -> semantic.success
                        else -> semantic.neutral
                    }
                    val pillBg = when {
                        isUp -> semantic.dangerBg
                        isDown -> semantic.successBg
                        else -> semantic.neutralBg
                    }
                    val badgeText = when {
                        item.previousAmount == 0L && item.currentAmount > 0L -> "Baru"
                        item.deltaPercent != null -> {
                            val sign = if (isUp) "+" else "-"
                            "$sign${Formatters.formatPercent(abs(item.deltaPercent))}"
                        }
                        else -> "Stabil"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryBadge(category = item.category, sizeDp = 36)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.category.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${Formatters.rupiahCompact(item.previousAmount)} → ${Formatters.rupiahCompact(item.currentAmount)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Surface(color = pillBg, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                    color = pillColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = (if (isUp) "+" else if (isDown) "-" else "") + Formatters.rupiahCompact(abs(item.deltaAmount)),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = pillColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExportActionsRow(
    onExportPdf: () -> Unit = {},
    onExportCsv: () -> Unit,
    onShareSummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onExportPdf,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
                .weight(1.1f)
                .height(48.dp)
                .testTag("export_pdf_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PictureAsPdf,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text("PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onExportCsv,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
                .weight(0.95f)
                .height(48.dp)
                .testTag("export_csv_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text("CSV", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
            onClick = onShareSummary,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
                .weight(1.15f)
                .height(48.dp)
                .testTag("share_summary_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text("Bagikan", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun LocalMigrationBanner(
    localCount: Int,
    isMigrating: Boolean,
    onMigrate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$localCount data lokal ditemukan",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Pindahkan catatan dari Mode Lokal ke akun Google agar tersimpan aman di cloud.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
            Button(
                onClick = onMigrate,
                enabled = !isMigrating,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("migrate_local_button")
            ) {
                if (isMigrating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Memindahkan data...")
                } else {
                    Text("Pindahkan ke Cloud Sekarang")
                }
            }
        }
    }
}
