package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.YearMonthKey
import com.example.util.CategoryBreakdown
import com.example.util.Formatters
import com.example.util.MonthlyOverviewItem
import com.example.util.WeeklyBucket

@Composable
fun CategoryDonutChart(
    breakdowns: List<CategoryBreakdown>,
    totalSpent: Long,
    selectedCategory: ExpenseCategory?,
    onSelectCategory: (ExpenseCategory?) -> Unit,
    modifier: Modifier = Modifier,
    chartSize: Dp = 196.dp
) {
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "donut_sweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeItem = breakdowns.firstOrNull { it.category == selectedCategory }

    Box(
        modifier = modifier.size(chartSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val strokeWidth = 24.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            if (breakdowns.isEmpty() || totalSpent <= 0L) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            } else {
                var startAngle = -90f
                val gap = if (breakdowns.size > 1) 2.5f else 0f
                breakdowns.forEach { item ->
                    val sweep = (item.share * 360f * animProgress - gap).coerceAtLeast(1f)
                    val isDimmed = selectedCategory != null && selectedCategory != item.category
                    val stroke = if (selectedCategory == item.category) strokeWidth + 6.dp.toPx() else strokeWidth
                    drawArc(
                        color = if (isDimmed) item.category.color.copy(alpha = 0.25f) else item.category.color,
                        startAngle = startAngle + (gap / 2f),
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    startAngle += item.share * 360f * animProgress
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .clickable(enabled = selectedCategory != null) { onSelectCategory(null) }
        ) {
            Text(
                text = activeItem?.category?.shortLabel ?: "Total Bulan",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = Formatters.rupiahCompact(activeItem?.amount ?: totalSpent),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (activeItem != null) {
                Text(
                    text = Formatters.formatPercent(activeItem.share),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = activeItem.category.color
                )
            }
        }
    }
}

@Composable
fun HorizontalBreakdownBar(
    color: Color,
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bar_fraction"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (animatedFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun WeeklySpendingChart(
    buckets: List<WeeklyBucket>,
    modifier: Modifier = Modifier
) {
    val maxAmount = (buckets.maxOfOrNull { it.amount } ?: 0L).coerceAtLeast(1L)
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(152.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        buckets.forEach { bucket ->
            val ratio = (bucket.amount.toFloat() / maxAmount.toFloat()).coerceIn(0f, 1f)
            val animRatio by animateFloatAsState(
                targetValue = ratio,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "weekly_bar"
            )
            val isPeak = bucket.amount > 0L && bucket.amount == maxAmount
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = if (bucket.amount > 0L) Formatters.rupiahCompact(bucket.amount) else "-",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (isPeak) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(84.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    )
                    if (animRatio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(animRatio.coerceAtLeast(0.06f))
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isPeak) accentColor else primaryColor)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = bucket.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = MaterialTheme.typography.labelSmall.lineHeight
                )
            }
        }
    }
}

@Composable
fun AnnualMonthlyBarChart(
    items: List<MonthlyOverviewItem>,
    activeMonth: YearMonthKey,
    onSelectMonth: (YearMonthKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxVal = (items.maxOfOrNull { maxOf(it.totalSpent, it.budget) } ?: 1_000_000L).coerceAtLeast(1L)
    val avgBudget = if (items.isNotEmpty()) items.map { it.budget }.average().toLong() else 0L
    val budgetLineRatio = (avgBudget.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
    val scrollState = rememberScrollState()
    val lineColor = MaterialTheme.colorScheme.secondary
    val barNormal = MaterialTheme.colorScheme.primary
    val barOver = MaterialTheme.colorScheme.tertiary
    val barEmpty = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .horizontalScroll(scrollState)
        ) {
            val contentWidth = (items.size * 52).dp
            Box(
                modifier = Modifier
                    .width(contentWidth)
                    .fillMaxHeight()
            ) {
                // Dashed target line
                if (avgBudget > 0L) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .align(Alignment.TopStart)
                            .padding(top = 18.dp)
                    ) {
                        val y = size.height * (1f - budgetLineRatio)
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    items.forEach { item ->
                        val ratio = (item.totalSpent.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                        val animRatio by animateFloatAsState(
                            targetValue = ratio,
                            animationSpec = spring(stiffness = Spring.StiffnessLow),
                            label = "annual_bar"
                        )
                        val isSelected = item.yearMonth == activeMonth
                        val isOver = item.budget > 0L && item.totalSpent > item.budget
                        val barColor = when {
                            item.totalSpent == 0L -> barEmpty
                            isOver -> barOver
                            else -> barNormal
                        }

                        Column(
                            modifier = Modifier
                                .width(46.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectMonth(item.yearMonth) }
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else Color.Transparent
                                )
                                .padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = if (item.totalSpent > 0L) {
                                    if (item.totalSpent >= 1_000_000L) {
                                        "${(item.totalSpent / 100_000L) / 10.0}jt"
                                    } else {
                                        "${item.totalSpent / 1_000L}rb"
                                    }
                                } else "",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (isOver) barOver else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(104.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(if (item.totalSpent == 0L) 0.05f else animRatio.coerceAtLeast(0.06f))
                                        .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                        .background(barColor)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = Formatters.monthShort(item.yearMonth.month),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = barNormal, label = "Di bawah target")
            LegendDot(color = barOver, label = "Melebihi target")
            Surface(color = lineColor, modifier = Modifier.width(14.dp).height(2.dp)) {}
            Text(
                text = "Rata-rata target",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
