package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.IncomeCategory
import com.example.data.IncomeRecord
import com.example.data.PaymentMethod
import com.example.data.SpendingType
import com.example.data.YearMonthKey
import com.example.data.dateKeyFromMillis
import com.example.data.millisFromDateKey
import com.example.data.todayDayOfMonth
import com.example.ui.theme.LocalSakuSemanticColors
import com.example.util.Formatters
import java.util.Locale

enum class EntrySheetMode {
    EXPENSE,
    INCOME
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditExpenseSheet(
    editingExpense: ExpenseRecord?,
    editingIncome: IncomeRecord? = null,
    initialMode: EntrySheetMode = EntrySheetMode.EXPENSE,
    defaultMonth: YearMonthKey,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        expenseId: String?,
        title: String,
        amount: Long,
        category: ExpenseCategory,
        spendingType: SpendingType,
        paymentMethod: PaymentMethod,
        year: Int,
        month: Int,
        dayOfMonth: Int,
        note: String?
    ) -> Unit,
    onDelete: (String) -> Unit,
    onSaveIncome: (
        incomeId: String?,
        title: String,
        amount: Long,
        category: IncomeCategory,
        paymentMethod: PaymentMethod,
        year: Int,
        month: Int,
        dayOfMonth: Int,
        note: String?
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteIncome: (String) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditingAny = editingExpense != null || editingIncome != null
    val resolvedInitialMode = when {
        editingIncome != null -> EntrySheetMode.INCOME
        editingExpense != null -> EntrySheetMode.EXPENSE
        else -> initialMode
    }

    var mode by remember(editingExpense, editingIncome, initialMode) {
        mutableStateOf(resolvedInitialMode)
    }

    var title by remember(editingExpense, editingIncome) {
        mutableStateOf(editingExpense?.title ?: editingIncome?.title ?: "")
    }
    var amountDigits by remember(editingExpense, editingIncome) {
        val initial = editingExpense?.amount ?: editingIncome?.amount ?: 0L
        mutableStateOf(if (initial > 0L) initial.toString() else "")
    }
    var category by remember(editingExpense) {
        mutableStateOf(editingExpense?.categoryEnum() ?: ExpenseCategory.MAKANAN)
    }
    var incomeCategory by remember(editingIncome) {
        mutableStateOf(editingIncome?.categoryEnum() ?: IncomeCategory.GAJI)
    }
    var spendingType by remember(editingExpense) {
        mutableStateOf(editingExpense?.spendingTypeEnum() ?: ExpenseCategory.MAKANAN.defaultType)
    }
    var paymentMethod by remember(editingExpense, editingIncome) {
        mutableStateOf(
            editingExpense?.paymentMethodEnum()
                ?: editingIncome?.paymentMethodEnum()
                ?: if (resolvedInitialMode == EntrySheetMode.INCOME) PaymentMethod.TRANSFER else PaymentMethod.EWALLET
        )
    }
    var year by remember(editingExpense, editingIncome, defaultMonth) {
        mutableIntStateOf(editingExpense?.year ?: editingIncome?.year ?: defaultMonth.year)
    }
    var month by remember(editingExpense, editingIncome, defaultMonth) {
        mutableIntStateOf(editingExpense?.month ?: editingIncome?.month ?: defaultMonth.month)
    }
    var dayOfMonth by remember(editingExpense, editingIncome, defaultMonth) {
        val initialDay = editingExpense?.dayOfMonth
            ?: editingIncome?.dayOfMonth
            ?: todayDayOfMonth().coerceIn(1, defaultMonth.daysInMonth())
        mutableIntStateOf(initialDay)
    }
    var note by remember(editingExpense, editingIncome) {
        mutableStateOf(editingExpense?.note ?: editingIncome?.note ?: "")
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val semantic = LocalSakuSemanticColors.current
    val isIncome = mode == EntrySheetMode.INCOME
    val accentColor = if (isIncome) semantic.success else MaterialTheme.colorScheme.primary
    val onAccentColor = if (isIncome) {
        if (semantic.isDark) Color(0xFF07291D) else Color.White
    } else MaterialTheme.colorScheme.onPrimary
    val dateKeyDisplay = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayOfMonth)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val heading = when {
                    editingIncome != null -> "Ubah Pemasukan"
                    editingExpense != null -> "Ubah Pengeluaran"
                    isIncome -> "Catat Pemasukan"
                    else -> "Catat Pengeluaran"
                }
                Text(
                    text = heading,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_expense_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet)
                    )
                }
            }

            // Mode toggle (only when creating a new record)
            if (!isEditingAny) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            Triple(EntrySheetMode.EXPENSE, "Pengeluaran", Icons.Rounded.ArrowUpward),
                            Triple(EntrySheetMode.INCOME, "Pemasukan", Icons.Rounded.ArrowDownward)
                        )
                        tabs.forEach { (m, label, icon) ->
                            val selected = mode == m
                            val activeBg = if (m == EntrySheetMode.INCOME) semantic.success else MaterialTheme.colorScheme.primary
                            val activeFg = if (m == EntrySheetMode.INCOME) {
                                if (semantic.isDark) Color(0xFF07291D) else Color.White
                            } else MaterialTheme.colorScheme.onPrimary
                            Surface(
                                color = if (selected) activeBg else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        mode = m
                                        validationError = null
                                        if (m == EntrySheetMode.INCOME && paymentMethod == PaymentMethod.EWALLET) {
                                            paymentMethod = PaymentMethod.TRANSFER
                                        }
                                    }
                                    .testTag("sheet_mode_${m.name}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Nominal input
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = Formatters.formatInputGrouping(amountDigits),
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(11)
                        amountDigits = digits
                        validationError = null
                    },
                    label = { Text(if (isIncome) "Nominal Pemasukan" else "Nominal Pengeluaran") },
                    prefix = {
                        Text(
                            text = "Rp ",
                            style = MaterialTheme.typography.titleLarge,
                            color = accentColor
                        )
                    },
                    placeholder = { Text("0") },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )

                // Quick add preset chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val presets = if (isIncome) {
                        listOf(
                            "+100rb" to 100_000L,
                            "+500rb" to 500_000L,
                            "+1jt" to 1_000_000L,
                            "+5jt" to 5_000_000L
                        )
                    } else {
                        listOf(
                            "+10rb" to 10_000L,
                            "+25rb" to 25_000L,
                            "+50rb" to 50_000L,
                            "+100rb" to 100_000L,
                            "+500rb" to 500_000L
                        )
                    }
                    presets.forEach { (label, delta) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val current = amountDigits.toLongOrNull() ?: 0L
                                amountDigits = (current + delta).coerceAtMost(50_000_000_000L).toString()
                                validationError = null
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }
            }

            // Title input
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(80)
                    validationError = null
                },
                label = {
                    Text(if (isIncome) "Dari mana pemasukan ini?" else "Untuk apa pengeluaran ini?")
                },
                placeholder = {
                    Text(
                        if (isIncome) "Contoh: Gaji bulanan, proyek freelance, bonus"
                        else "Contoh: Makan siang, bensin, bayar WiFi"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )

            // Date selector
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showDatePicker = true }
                    .testTag("expense_date_picker_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Tanggal Transaksi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatDateGroupHeader(dateKeyDisplay),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Text(
                        text = "Ubah",
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                }
            }

            if (isIncome) {
                // Income Category selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sumber Pemasukan",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        IncomeCategory.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { cat ->
                                    val isSelected = incomeCategory == cat
                                    Surface(
                                        color = if (isSelected) cat.color.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) cat.color else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { incomeCategory = cat }
                                            .testTag("inc_cat_chip_${cat.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = cat.icon,
                                                contentDescription = null,
                                                tint = if (isSelected) cat.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = cat.shortLabel,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) cat.color else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Expense Category selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Kategori",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpenseCategory.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { cat ->
                                    val isSelected = category == cat
                                    Surface(
                                        color = if (isSelected) cat.color.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) cat.color else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                category = cat
                                                if (editingExpense == null) {
                                                    spendingType = cat.defaultType
                                                }
                                            }
                                            .testTag("cat_chip_${cat.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = cat.icon,
                                                contentDescription = null,
                                                tint = if (isSelected) cat.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = cat.shortLabel,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) cat.color else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Spending Type selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Jenis Pengeluaran",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpendingType.entries.forEach { t ->
                            val isSelected = spendingType == t
                            Surface(
                                color = if (isSelected) t.color.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) t.color else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { spendingType = t }
                                    .testTag("type_chip_${t.name}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = t.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) t.color else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Payment method selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isIncome) "Diterima Melalui" else "Metode Pembayaran",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMethod.entries.forEach { method ->
                        val isSelected = paymentMethod == method
                        FilterChip(
                            selected = isSelected,
                            onClick = { paymentMethod = method },
                            leadingIcon = {
                                Icon(
                                    imageVector = method.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(method.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (isIncome) semantic.successBg
                                else MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = if (isIncome) semantic.success
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = if (isIncome) semantic.success
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            // Optional note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Catatan tambahan (opsional)") },
                placeholder = { Text(if (isIncome) "Klien, periode gaji, atau keterangan" else "Toko, nomor struk, atau pengingat") },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_note_input")
            )

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isEditingAny) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("delete_expense_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val parsedAmount = amountDigits.toLongOrNull() ?: 0L
                        val trimmedTitle = title.trim()
                        val trimmedNote = note.trim().takeIf { it.isNotEmpty() }
                        when {
                            parsedAmount <= 0L -> validationError = "Masukkan nominal lebih dari Rp 0."
                            trimmedTitle.isEmpty() -> validationError =
                                if (isIncome) "Isi sumber atau judul pemasukan." else "Isi judul atau keperluan pengeluaran."
                            isIncome -> onSaveIncome(
                                editingIncome?.id,
                                trimmedTitle,
                                parsedAmount,
                                incomeCategory,
                                paymentMethod,
                                year,
                                month,
                                dayOfMonth,
                                trimmedNote
                            )
                            else -> onSave(
                                editingExpense?.id,
                                trimmedTitle,
                                parsedAmount,
                                category,
                                spendingType,
                                paymentMethod,
                                year,
                                month,
                                dayOfMonth,
                                trimmedNote
                            )
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = onAccentColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_expense_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = onAccentColor,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = when {
                            isEditingAny -> "Simpan Perubahan"
                            isIncome -> "Simpan Pemasukan"
                            else -> "Simpan Pengeluaran"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = millisFromDateKey(dateKeyDisplay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = datePickerState.selectedDateMillis
                        if (selected != null) {
                            val (y, m, d) = dateKeyFromMillis(selected)
                            year = y.coerceIn(2020, 2050)
                            month = m
                            dayOfMonth = d
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && isEditingAny) {
        val delTitle = editingExpense?.title ?: editingIncome?.title ?: ""
        val delAmount = editingExpense?.amount ?: editingIncome?.amount ?: 0L
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (editingIncome != null) "Hapus Pemasukan?" else "Hapus Pengeluaran?") },
            text = {
                Text("Catatan \"$delTitle\" sebesar ${Formatters.rupiah(delAmount)} akan dihapus permanen.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        if (editingIncome != null) onDeleteIncome(editingIncome.id)
                        else if (editingExpense != null) onDelete(editingExpense.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
}
