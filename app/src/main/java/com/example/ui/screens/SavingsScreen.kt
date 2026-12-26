package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SavingsCategory
import com.example.data.SavingsGoal
import com.example.data.dateKeyFromMillis
import com.example.data.millisFromDateKey
import com.example.ui.theme.LocalSakuSemanticColors
import com.example.util.Formatters
import java.util.Locale

@Composable
fun SavingsScreen(
    goals: List<SavingsGoal>,
    monthlyNetCashflow: Long,
    isSaving: Boolean,
    onSaveGoal: (
        goalId: String?,
        title: String,
        targetAmount: Long,
        currentAmount: Long,
        category: SavingsCategory,
        targetDateKey: String?,
        note: String?
    ) -> Unit,
    onAdjustBalance: (SavingsGoal, Long) -> Unit,
    onDeleteGoal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSakuSemanticColors.current
    // 0 = Semua, 1 = Berjalan, 2 = Tercapai
    var statusFilter by remember { mutableIntStateOf(0) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var adjustingGoal by remember { mutableStateOf<Pair<SavingsGoal, Boolean>?>(null) } // goal, isDeposit
    var confirmDeleteGoal by remember { mutableStateOf<SavingsGoal?>(null) }

    val totalSaved = goals.sumOf { it.currentAmount }
    val totalTarget = goals.sumOf { it.targetAmount }
    val completedCount = goals.count { it.isCompleted }
    val overallProgress = if (totalTarget > 0L) (totalSaved.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f) else 0f

    val filteredGoals = remember(goals, statusFilter) {
        when (statusFilter) {
            1 -> goals.filter { !it.isCompleted }
            2 -> goals.filter { it.isCompleted }
            else -> goals
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tabungan",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Susun celengan dan pantau progres target impian Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            editingGoal = null
                            showGoalDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_savings_goal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Target")
                    }
                }
            }

            // Hero total savings card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = "Total Tabungan Terkumpul",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.84f)
                                )
                            }
                            if (goals.isNotEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "$completedCount/${goals.size} tercapai",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = Formatters.rupiah(totalSaved),
                            style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onPrimary
                        )

                        LinearProgressIndicator(
                            progress = { overallProgress },
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Dari total target ${Formatters.rupiah(totalTarget)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                            Text(
                                text = Formatters.formatPercent(overallProgress),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            // Surplus hint card from current month cashflow
            if (monthlyNetCashflow > 0L) {
                item {
                    Surface(
                        color = semantic.successBg,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, semantic.success.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = semantic.success,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Surplus siklus ini: ${Formatters.rupiah(monthlyNetCashflow)}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = semantic.success
                                )
                                Text(
                                    text = "Sebagian surplus ini cocok disisihkan ke target tabungan prioritas Anda.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.success.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }

            // Filter chips
            if (goals.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = statusFilter == 0,
                            onClick = { statusFilter = 0 },
                            label = { Text("Semua (${goals.size})") }
                        )
                        FilterChip(
                            selected = statusFilter == 1,
                            onClick = { statusFilter = 1 },
                            label = { Text("Berjalan (${goals.size - completedCount})") }
                        )
                        FilterChip(
                            selected = statusFilter == 2,
                            onClick = { statusFilter = 2 },
                            label = { Text("Tercapai ($completedCount)") }
                        )
                    }
                }
            }

            if (filteredGoals.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = if (goals.isEmpty()) "Belum ada target tabungan" else "Tidak ada target di filter ini",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (goals.isEmpty()) {
                                    "Buat celengan seperti Dana Darurat, Liburan, atau DP Motor agar progres menabung terasa lebih nyata."
                                } else {
                                    "Coba ganti filter di atas untuk melihat target lainnya."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (goals.isEmpty()) {
                                Button(
                                    onClick = {
                                        editingGoal = null
                                        showGoalDialog = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Buat Target Pertama")
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredGoals, key = { it.id }) { goal ->
                    SavingsGoalCard(
                        goal = goal,
                        isSaving = isSaving,
                        onDeposit = { adjustingGoal = goal to true },
                        onWithdraw = { adjustingGoal = goal to false },
                        onEdit = {
                            editingGoal = goal
                            showGoalDialog = true
                        },
                        onDelete = { confirmDeleteGoal = goal }
                    )
                }
            }
        }
    }

    if (showGoalDialog) {
        SavingsGoalDialog(
            existing = editingGoal,
            isSaving = isSaving,
            onDismiss = { showGoalDialog = false },
            onSave = { title, target, current, cat, dateKey, note ->
                onSaveGoal(editingGoal?.id, title, target, current, cat, dateKey, note)
                showGoalDialog = false
            }
        )
    }

    adjustingGoal?.let { (goal, isDeposit) ->
        AdjustSavingsDialog(
            goal = goal,
            isDeposit = isDeposit,
            suggestedSurplus = if (isDeposit && monthlyNetCashflow > 0L) monthlyNetCashflow else null,
            onDismiss = { adjustingGoal = null },
            onConfirm = { amount ->
                val delta = if (isDeposit) amount else -amount
                onAdjustBalance(goal, delta)
                adjustingGoal = null
            }
        )
    }

    confirmDeleteGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = { confirmDeleteGoal = null },
            title = { Text("Hapus Target Tabungan?") },
            text = { Text("Target \"${goal.title}\" beserta catatan saldonya akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGoal(goal.id)
                        confirmDeleteGoal = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteGoal = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SavingsGoalCard(
    goal: SavingsGoal,
    isSaving: Boolean,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = LocalSakuSemanticColors.current
    val cat = goal.categoryEnum()
    val recommendation = goal.recommendedMonthlyDeposit()
    val accentColor = if (goal.isCompleted) semantic.success else cat.color

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (goal.isCompleted) semantic.success.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cat.color.copy(alpha = if (semantic.isDark) 0.28f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = cat.icon,
                        contentDescription = cat.label,
                        tint = if (semantic.isDark) MaterialTheme.colorScheme.onSurface else cat.color,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (goal.isCompleted) {
                            Surface(color = semantic.successBg, shape = RoundedCornerShape(999.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = semantic.success,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Tercapai",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = semantic.success
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append(cat.shortLabel)
                            goal.targetDateKey?.let { date ->
                                append(" • Target ")
                                append(Formatters.formatDateDisplay(date))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Ubah ${goal.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus ${goal.title}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Progress bar & numbers
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = Formatters.rupiah(goal.currentAmount),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = Formatters.formatPercent(goal.progress),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accentColor
                    )
                }

                LinearProgressIndicator(
                    progress = { goal.progress },
                    color = accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Target: ${Formatters.rupiah(goal.targetAmount)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (goal.isCompleted) {
                            "Melebihi / selesai"
                        } else {
                            "Kurang ${Formatters.rupiahCompact(goal.remainingAmount)}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (goal.isCompleted) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Monthly recommendation pill
            recommendation?.let { (monthsLeft, perMonth) ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Saran nabung: ~${Formatters.rupiah(perMonth)}/bulan ($monthsLeft bulan tersisa)",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            if (!goal.note.isNullOrBlank()) {
                Text(
                    text = goal.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Deposit / Withdraw action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onDeposit,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("deposit_goal_${goal.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Setor")
                }
                OutlinedButton(
                    onClick = onWithdraw,
                    enabled = !isSaving && goal.currentAmount > 0L,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("withdraw_goal_${goal.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tarik")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavingsGoalDialog(
    existing: SavingsGoal?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Long, Long, SavingsCategory, String?, String?) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var targetDigits by remember(existing) {
        mutableStateOf(if (existing != null && existing.targetAmount > 0L) existing.targetAmount.toString() else "")
    }
    var currentDigits by remember(existing) {
        mutableStateOf(if (existing != null && existing.currentAmount > 0L) existing.currentAmount.toString() else "0")
    }
    var category by remember(existing) {
        mutableStateOf(existing?.categoryEnum() ?: SavingsCategory.DARURAT)
    }
    var targetDateKey by remember(existing) { mutableStateOf(existing?.targetDateKey) }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Target Tabungan Baru" else "Ubah Target Tabungan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80); errorMsg = null },
                    label = { Text("Nama target") },
                    placeholder = { Text("Contoh: Dana Darurat, Liburan Bali") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = Formatters.formatInputGrouping(targetDigits),
                    onValueChange = { targetDigits = it.filter { c -> c.isDigit() }.take(11); errorMsg = null },
                    label = { Text("Target nominal (Rp)") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = Formatters.formatInputGrouping(currentDigits),
                    onValueChange = { currentDigits = it.filter { c -> c.isDigit() }.take(11) },
                    label = { Text("Saldo awal / terkumpul (Rp)") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SavingsCategory.entries.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.shortLabel) }
                        )
                    }
                }

                // Optional target deadline
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = targetDateKey?.let { "Target: ${Formatters.formatDateDisplay(it)}" }
                            ?: "Tanggal target (opsional)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (targetDateKey != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (targetDateKey != null) {
                        Text(
                            text = "Hapus",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.clickable { targetDateKey = null }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Catatan (opsional)") },
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val target = targetDigits.toLongOrNull() ?: 0L
                    val current = currentDigits.toLongOrNull() ?: 0L
                    when {
                        title.trim().isEmpty() -> errorMsg = "Nama target wajib diisi."
                        target <= 0L -> errorMsg = "Target nominal harus lebih dari Rp 0."
                        else -> onSave(title.trim(), target, current, category, targetDateKey, note.trim().takeIf { it.isNotEmpty() })
                    }
                }
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Simpan")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (showDatePicker) {
        val initialMillis = targetDateKey?.let { millisFromDateKey(it) } ?: System.currentTimeMillis()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val (y, m, d) = dateKeyFromMillis(millis)
                            targetDateKey = String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun AdjustSavingsDialog(
    goal: SavingsGoal,
    isDeposit: Boolean,
    suggestedSurplus: Long?,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var amountDigits by remember(goal, isDeposit) { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val presets = if (isDeposit) {
        buildList {
            add(50_000L to "50rb")
            add(100_000L to "100rb")
            add(250_000L to "250rb")
            add(500_000L to "500rb")
            add(1_000_000L to "1jt")
            if (suggestedSurplus != null && suggestedSurplus > 0L) {
                add(suggestedSurplus to "Surplus")
            }
        }
    } else {
        listOf(50_000L to "50rb", 100_000L to "100rb", 250_000L to "250rb", goal.currentAmount to "Semua")
            .distinctBy { it.first }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isDeposit) "Setor ke ${goal.title}" else "Tarik dari ${goal.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Saldo saat ini: ${Formatters.rupiah(goal.currentAmount)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = Formatters.formatInputGrouping(amountDigits),
                    onValueChange = { amountDigits = it.filter { c -> c.isDigit() }.take(11); errorMsg = null },
                    label = { Text(if (isDeposit) "Nominal setoran (Rp)" else "Nominal penarikan (Rp)") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (value, label) ->
                        FilterChip(
                            selected = amountDigits == value.toString(),
                            onClick = {
                                amountDigits = value.toString()
                                errorMsg = null
                            },
                            label = { Text(label) }
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountDigits.toLongOrNull() ?: 0L
                    when {
                        amt <= 0L -> errorMsg = "Nominal harus lebih dari Rp 0."
                        !isDeposit && amt > goal.currentAmount -> errorMsg = "Nominal melebihi saldo tabungan."
                        else -> onConfirm(amt)
                    }
                }
            ) { Text(if (isDeposit) "Setor" else "Tarik") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
