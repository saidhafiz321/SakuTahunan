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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Switch
import androidx.compose.ui.platform.LocalContext
import com.example.data.ExpenseCategory
import com.example.data.MonthlyPlan
import com.example.data.PaymentMethod
import com.example.data.RecurringExpense
import com.example.data.SpendingType
import com.example.data.UserSettings
import com.example.data.YearMonthKey
import com.example.data.currentCycleYearMonth
import com.example.data.currentYearMonth
import com.example.ui.components.CategoryBadge
import com.example.ui.components.ExportActionsRow
import com.example.ui.components.LocalMigrationBanner
import com.example.ui.theme.ThemeMode
import com.example.util.Formatters
import com.example.util.ReminderHelper

@Composable
fun BudgetSettingsScreen(
    userEmail: String,
    userName: String,
    isLocalMode: Boolean,
    settings: UserSettings,
    selectedMonth: YearMonthKey,
    currentMonthlyPlan: MonthlyPlan?,
    recurringExpenses: List<RecurringExpense>,
    isSaving: Boolean,
    localRecordCount: Int = 0,
    isMigrating: Boolean = false,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onMigrateLocal: () -> Unit = {},
    onExportAnnualPdf: () -> Unit = {},
    onExportAnnualCsv: () -> Unit = {},
    onShareAnnualSummary: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onSaveSettings: (Int, Int, Long, Map<String, Long>, Int) -> Unit,
    onSaveMonthlyOverride: (YearMonthKey, Long?, String?, String?) -> Unit,
    onSaveRecurring: (String?, String, Long, ExpenseCategory, SpendingType, PaymentMethod, Int, Boolean) -> Unit,
    onDeleteRecurring: (String) -> Unit,
    onLogRecurring: (RecurringExpense, YearMonthKey) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var startYear by remember(settings.startYear) { mutableIntStateOf(settings.startYear) }
    var startMonth by remember(settings.startMonth) { mutableIntStateOf(settings.startMonth) }
    var cycleStartDay by remember(settings.cycleStartDay) {
        mutableIntStateOf(settings.cycleStartDay.coerceIn(1, 28))
    }
    var defaultBudgetDigits by remember(settings.defaultMonthlyBudget) {
        mutableStateOf(settings.defaultMonthlyBudget.toString())
    }
    var overrideDigits by remember(selectedMonth, currentMonthlyPlan?.budgetOverride) {
        mutableStateOf(currentMonthlyPlan?.budgetOverride?.toString() ?: "")
    }
    var categoryBudgetMap by remember(settings.categoryBudgets) {
        mutableStateOf(settings.categoryBudgets)
    }

    var editingCategoryBudget by remember { mutableStateOf<ExpenseCategory?>(null) }
    var showRecurringDialog by remember { mutableStateOf(false) }
    var editingRecurring by remember { mutableStateOf<RecurringExpense?>(null) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var reminderSettings by remember { mutableStateOf(ReminderHelper.loadSettings(context)) }
    var pendingEnableAction by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingEnableAction) {
                "daily" -> {
                    ReminderHelper.updateDailyReminder(context, true, reminderSettings.dailyHour)
                    reminderSettings = reminderSettings.copy(dailyEnabled = true)
                    onShowMessage("Pengingat harian diaktifkan pukul ${reminderSettings.dailyHour}:00.")
                }
                "bill" -> {
                    ReminderHelper.updateBillReminder(context, true)
                    reminderSettings = reminderSettings.copy(billEnabled = true)
                    onShowMessage("Pengingat jatuh tempo tagihan diaktifkan.")
                }
                "test" -> {
                    ReminderHelper.showNotification(
                        context,
                        id = 5199,
                        title = "Tes Pengingat SakuTahun",
                        message = "Notifikasi pengingat aktif dan siap membantu mencatat setiap hari."
                    )
                }
            }
        } else {
            onShowMessage("Izin notifikasi ditolak. Aktifkan di Pengaturan HP jika ingin menerima pengingat.")
        }
        pendingEnableAction = null
    }

    val previewPeriod = YearMonthKey.twelveMonthsFrom(startYear, startMonth)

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
                    text = "Rencana 1 Tahun",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 1. Annual period, custom payday cycle & default monthly budget
            item {
                val previewCycleSample = currentCycleYearMonth(cycleStartDay)
                val previewCycleRange = Formatters.cycleRangeLabel(previewCycleSample, cycleStartDay)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Periode, Siklus & Anggaran Default",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = "Rentang aktif: ${Formatters.cyclePeriodRangeLabel(previewPeriod, cycleStartDay)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Quick start year picker
                        val thisYear = currentYearMonth().year
                        val yearOptions = listOf(thisYear, thisYear + 1, thisYear + 2)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            yearOptions.forEach { y ->
                                FilterChip(
                                    selected = startYear == y,
                                    onClick = { startYear = y },
                                    label = { Text("Tahun $y") }
                                )
                            }
                        }

                        // Start month chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (1..12).forEach { m ->
                                FilterChip(
                                    selected = startMonth == m,
                                    onClick = { startMonth = m },
                                    label = { Text(Formatters.monthShort(m)) }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        // Custom payday cycle start day (1..28)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Tanggal Mulai Siklus (Tanggal Gajian)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(1, 5, 10, 15, 20, 25, 28).forEach { day ->
                                    FilterChip(
                                        selected = cycleStartDay == day,
                                        onClick = { cycleStartDay = day },
                                        label = { Text("Tgl $day") },
                                        modifier = Modifier.testTag("cycle_day_chip_$day")
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (cycleStartDay == 1) {
                                                    "Tanggal 1 (Kalender Normal)"
                                                } else {
                                                    "Tanggal $cycleStartDay – ${cycleStartDay - 1} bulan berikutnya"
                                                },
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Siklus saat ini: $previewCycleRange",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { if (cycleStartDay > 1) cycleStartDay -= 1 },
                                                enabled = cycleStartDay > 1,
                                                modifier = Modifier.testTag("cycle_day_dec_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Remove,
                                                    contentDescription = "Kurangi tanggal mulai siklus"
                                                )
                                            }
                                            Text(
                                                text = cycleStartDay.toString(),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            )
                                            IconButton(
                                                onClick = { if (cycleStartDay < 28) cycleStartDay += 1 },
                                                enabled = cycleStartDay < 28,
                                                modifier = Modifier.testTag("cycle_day_inc_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = "Tambah tanggal mulai siklus"
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (cycleStartDay == 1) {
                                            "Semua transaksi dihitung dari tanggal 1 sampai akhir bulan."
                                        } else {
                                            "Perhitungan berakhir di tanggal ${cycleStartDay - 1} agar transaksi tanggal $cycleStartDay tidak terhitung dua kali di dua bulan."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = Formatters.formatInputGrouping(defaultBudgetDigits),
                            onValueChange = { raw ->
                                defaultBudgetDigits = raw.filter { it.isDigit() }.take(10)
                            },
                            label = { Text("Target Anggaran Bulanan Default") },
                            prefix = { Text("Rp ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("default_budget_input")
                        )

                        Button(
                            onClick = {
                                val parsed = defaultBudgetDigits.toLongOrNull() ?: 0L
                                onSaveSettings(startYear, startMonth, parsed, categoryBudgetMap, cycleStartDay)
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_settings_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Simpan Pengaturan Tahunan")
                        }
                    }
                }
            }

            // 1b. App Theme Mode (System / Light / Dark)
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Tampilan Aplikasi",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Pilih mode terang, gelap, atau ikuti pengaturan tema ponsel Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { index, mode ->
                                val icon = when (mode) {
                                    ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                                }
                                SegmentedButton(
                                    selected = themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = ThemeMode.entries.size
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Per-month custom budget override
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
                            text = "Target Khusus ${Formatters.yearMonthLabel(selectedMonth)}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (settings.cycleStartDay > 1) {
                                "Siklus ${Formatters.cycleRangeLabel(selectedMonth, settings.cycleStartDay)}. Kosongkan bila mengikuti default (${Formatters.rupiah(settings.defaultMonthlyBudget)})."
                            } else {
                                "Kosongkan bila ingin mengikuti target default (${Formatters.rupiah(settings.defaultMonthlyBudget)})."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = Formatters.formatInputGrouping(overrideDigits),
                            onValueChange = { raw ->
                                overrideDigits = raw.filter { it.isDigit() }.take(10)
                            },
                            label = { Text("Override Anggaran Bulan Ini (opsional)") },
                            prefix = { Text("Rp ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (currentMonthlyPlan?.budgetOverride != null) {
                                OutlinedButton(
                                    onClick = {
                                        overrideDigits = ""
                                        onSaveMonthlyOverride(
                                            selectedMonth,
                                            null,
                                            currentMonthlyPlan.reflectionNote,
                                            currentMonthlyPlan.focusGoal
                                        )
                                    },
                                    enabled = !isSaving,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Pakai Default") }
                            }
                            Button(
                                onClick = {
                                    val overrideVal = overrideDigits.toLongOrNull()?.takeIf { it > 0L }
                                    onSaveMonthlyOverride(
                                        selectedMonth,
                                        overrideVal,
                                        currentMonthlyPlan?.reflectionNote,
                                        currentMonthlyPlan?.focusGoal
                                    )
                                },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Simpan Target") }
                        }
                    }
                }
            }

            // 3. Per-category budget caps
            item {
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
                        Text(
                            text = "Batas Anggaran per Kategori",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Ketuk kategori untuk memasang batas pengeluaran bulanan khusus.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        ExpenseCategory.entries.forEachIndexed { index, cat ->
                            val cap = categoryBudgetMap[cat.name]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { editingCategoryBudget = cat }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CategoryBadge(category = cat, sizeDp = 36)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (cap != null && cap > 0L) Formatters.rupiah(cap) else "Belum dibatasi",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (cap != null && cap > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Ubah batas ${cat.shortLabel}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (index < ExpenseCategory.entries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }

            // 4. Recurring fixed expenses manager
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pengeluaran Rutin Bulanan",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Kos, listrik, WiFi, atau cicilan untuk dicatat 1 ketukan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            editingRecurring = null
                            showRecurringDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("add_recurring_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah")
                    }
                }
            }

            if (recurringExpenses.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada template pengeluaran rutin. Tambahkan biaya tetap bulanan agar pencatatan 12 bulan ke depan jauh lebih cepat.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(recurringExpenses, key = { it.id }) { item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CategoryBadge(category = item.categoryEnum(), sizeDp = 40)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Tgl ${item.dueDay} • ${item.categoryEnum().shortLabel} • ${item.paymentMethodEnum().label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = Formatters.rupiah(item.amount),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onLogRecurring(item, selectedMonth) },
                                    enabled = !isSaving,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlaylistAddCheck,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Catat ke ${Formatters.monthShort(selectedMonth.month)}")
                                }
                                IconButton(
                                    onClick = {
                                        editingRecurring = item
                                        showRecurringDialog = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Ubah ${item.title}"
                                    )
                                }
                                IconButton(onClick = { onDeleteRecurring(item.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus ${item.title}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Reminder notifications card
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Pengingat Notifikasi",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Daily logging reminder
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pengingat Catat Harian",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Ingatkan setiap pukul ${reminderSettings.dailyHour}:00",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = reminderSettings.dailyEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderHelper.hasNotificationPermission(context)) {
                                        pendingEnableAction = "daily"
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        ReminderHelper.updateDailyReminder(context, enable, reminderSettings.dailyHour)
                                        reminderSettings = reminderSettings.copy(dailyEnabled = enable)
                                        onShowMessage(
                                            if (enable) "Pengingat harian diaktifkan pukul ${reminderSettings.dailyHour}:00."
                                            else "Pengingat harian dimatikan."
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("daily_reminder_switch")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(19, 20, 21).forEach { hour ->
                                FilterChip(
                                    selected = reminderSettings.dailyHour == hour,
                                    onClick = {
                                        reminderSettings = reminderSettings.copy(dailyHour = hour)
                                        if (reminderSettings.dailyEnabled) {
                                            ReminderHelper.updateDailyReminder(context, true, hour)
                                        }
                                    },
                                    label = { Text("$hour:00") }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        // Recurring bill reminder
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pengingat Tagihan Rutin",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Cek jatuh tempo hari ini & besok pukul 08:30",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = reminderSettings.billEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderHelper.hasNotificationPermission(context)) {
                                        pendingEnableAction = "bill"
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        ReminderHelper.updateBillReminder(context, enable)
                                        reminderSettings = reminderSettings.copy(billEnabled = enable)
                                        onShowMessage(
                                            if (enable) "Pengingat tagihan rutin diaktifkan."
                                            else "Pengingat tagihan rutin dimatikan."
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("bill_reminder_switch")
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderHelper.hasNotificationPermission(context)) {
                                    pendingEnableAction = "test"
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ReminderHelper.showNotification(
                                        context,
                                        id = 5199,
                                        title = "Tes Pengingat SakuTahun",
                                        message = "Notifikasi pengingat aktif dan siap membantu mencatat setiap hari."
                                    )
                                    onShowMessage("Notifikasi tes dikirim.")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_notification_button")
                        ) {
                            Text("Kirim Tes Notifikasi")
                        }
                    }
                }
            }

            // 6. Backup & Export 1 year report
            item {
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
                        Text(
                            text = "Ekspor Laporan 1 Tahun",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Simpan laporan 1 tahun bergrafik ke berkas PDF, unduh data mentah CSV (Excel), atau bagikan ringkasannya.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ExportActionsRow(
                            onExportPdf = onExportAnnualPdf,
                            onExportCsv = onExportAnnualCsv,
                            onShareSummary = onShareAnnualSummary
                        )
                    }
                }
            }

            // 7. Local-to-cloud migration card
            if (!isLocalMode && localRecordCount > 0) {
                item {
                    LocalMigrationBanner(
                        localCount = localRecordCount,
                        isMigrating = isMigrating,
                        onMigrate = onMigrateLocal
                    )
                }
            }

            // 8. Account & Sign Out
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isLocalMode) "Mode Lokal (Perangkat Ini)" else userName.ifBlank { "Akun Google" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isLocalMode) "Tersimpan di perangkat • belum sinkron cloud" else userEmail.ifBlank { "Tersambung ke Cloud" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = if (isLocalMode) "Tersimpan lokal" else "Tersinkronisasi",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (isLocalMode) {
                            Button(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("switch_to_google_button")
                            ) {
                                Text("Hubungkan Akun Google (Cloud)")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showSignOutConfirm = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Keluar Akun Google")
                            }
                        }
                    }
                }
            }

            // 9. About & Proprietary License Notice
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Tentang & Lisensi",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "SakuTahun © 2026 • All Rights Reserved.\nPenggunaan, modifikasi, atau distribusi ulang dari repositori ini memerlukan izin tertulis dari pemilik.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:saidhafiz321@gmail.com")
                                    putExtra(Intent.EXTRA_SUBJECT, "Izin Penggunaan Aplikasi SakuTahun")
                                }
                                try {
                                    context.startActivity(mailIntent)
                                } catch (_: ActivityNotFoundException) {
                                    onShowMessage("Hubungi pemilik di: saidhafiz321@gmail.com")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("contact_owner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Hubungi Pemilik (saidhafiz321@gmail.com)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    // Category budget dialog
    editingCategoryBudget?.let { cat ->
        var capDigits by remember(cat) {
            mutableStateOf(categoryBudgetMap[cat.name]?.toString() ?: "")
        }
        AlertDialog(
            onDismissRequest = { editingCategoryBudget = null },
            title = { Text("Batas ${cat.label}") },
            text = {
                OutlinedTextField(
                    value = Formatters.formatInputGrouping(capDigits),
                    onValueChange = { capDigits = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("Maksimal per bulan (Rp)") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedMap = categoryBudgetMap.toMutableMap()
                        val value = capDigits.toLongOrNull() ?: 0L
                        if (value > 0L) updatedMap[cat.name] = value else updatedMap.remove(cat.name)
                        categoryBudgetMap = updatedMap
                        val defaultBudget = defaultBudgetDigits.toLongOrNull() ?: settings.defaultMonthlyBudget
                        onSaveSettings(startYear, startMonth, defaultBudget, updatedMap, cycleStartDay)
                        editingCategoryBudget = null
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { editingCategoryBudget = null }) { Text("Batal") }
            }
        )
    }

    // Recurring expense add/edit dialog
    if (showRecurringDialog) {
        RecurringExpenseDialog(
            existing = editingRecurring,
            onDismiss = { showRecurringDialog = false },
            onSave = { title, amount, cat, type, method, dueDay ->
                onSaveRecurring(editingRecurring?.id, title, amount, cat, type, method, dueDay, true)
                showRecurringDialog = false
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Keluar dari Akun?") },
            text = { Text("Semua catatan Anda tetap tersimpan aman di cloud dan akan kembali saat masuk lagi.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Keluar") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun RecurringExpenseDialog(
    existing: RecurringExpense?,
    onDismiss: () -> Unit,
    onSave: (String, Long, ExpenseCategory, SpendingType, PaymentMethod, Int) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var amountDigits by remember(existing) {
        mutableStateOf(if (existing != null) existing.amount.toString() else "")
    }
    var category by remember(existing) {
        mutableStateOf(existing?.categoryEnum() ?: ExpenseCategory.TAGIHAN)
    }
    var dueDayText by remember(existing) { mutableStateOf((existing?.dueDay ?: 1).toString()) }
    var method by remember(existing) {
        mutableStateOf(existing?.paymentMethodEnum() ?: PaymentMethod.TRANSFER)
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Pengeluaran Rutin" else "Ubah Pengeluaran Rutin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80); errorMsg = null },
                    label = { Text("Nama tagihan / rutin") },
                    placeholder = { Text("Contoh: Sewa Kos, Internet WiFi") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = Formatters.formatInputGrouping(amountDigits),
                    onValueChange = { amountDigits = it.filter { c -> c.isDigit() }.take(10); errorMsg = null },
                    label = { Text("Nominal (Rp)") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDayText,
                    onValueChange = { dueDayText = it.filter { c -> c.isDigit() }.take(2); errorMsg = null },
                    label = { Text("Tanggal jatuh tempo (1–31)") },
                    supportingText = {
                        Text("Pada bulan lebih pendek (mis. Februari), otomatis jatuh di hari terakhir bulan.")
                    },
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
                    listOf(
                        ExpenseCategory.HUNIAN,
                        ExpenseCategory.TAGIHAN,
                        ExpenseCategory.CICILAN,
                        ExpenseCategory.TRANSPORT,
                        ExpenseCategory.LAINNYA
                    ).forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.shortLabel) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.label) }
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
                    val due = dueDayText.toIntOrNull()
                    when {
                        title.trim().isEmpty() -> errorMsg = "Nama wajib diisi."
                        amt <= 0L -> errorMsg = "Nominal harus lebih dari Rp 0."
                        due == null || due !in 1..31 -> errorMsg = "Tanggal jatuh tempo harus antara 1 sampai 31."
                        else -> onSave(title.trim(), amt, category, category.defaultType, method, due)
                    }
                }
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
