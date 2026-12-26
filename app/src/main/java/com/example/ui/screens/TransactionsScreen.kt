package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.IncomeRecord
import com.example.data.PaymentMethod
import com.example.data.YearMonthKey
import com.example.ui.EntryKindFilter
import com.example.ui.ExpenseFilter
import com.example.ui.components.EmptyExpensesView
import com.example.ui.components.ExpenseRowCard
import com.example.ui.components.IncomeRowCard
import com.example.ui.theme.LocalSakuSemanticColors
import com.example.util.Formatters

private sealed class LedgerEntry(val dateKey: String, val stableKey: String) {
    class Expense(val record: ExpenseRecord) : LedgerEntry(record.dateKey, "exp_${record.id}")
    class Income(val record: IncomeRecord) : LedgerEntry(record.dateKey, "inc_${record.id}")
}

@Composable
fun TransactionsScreen(
    periodMonths: List<YearMonthKey>,
    selectedMonth: YearMonthKey,
    cycleStartDay: Int = 1,
    filter: ExpenseFilter,
    transactions: List<ExpenseRecord>,
    incomes: List<IncomeRecord> = emptyList(),
    onSelectMonth: (YearMonthKey) -> Unit,
    onSetShowAllYear: (Boolean) -> Unit,
    onSetEntryKind: (EntryKindFilter) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onToggleCategory: (ExpenseCategory?) -> Unit,
    onTogglePayment: (PaymentMethod?) -> Unit,
    onResetFilters: () -> Unit,
    onEditExpense: (ExpenseRecord) -> Unit,
    onEditIncome: (IncomeRecord) -> Unit = {},
    onAddExpense: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSakuSemanticColors.current
    val totalExpense = transactions.sumOf { it.amount }
    val totalIncome = incomes.sumOf { it.amount }
    val combinedEntries = buildList {
        transactions.forEach { add(LedgerEntry.Expense(it)) }
        incomes.forEach { add(LedgerEntry.Income(it)) }
    }
    val groupedByDate = combinedEntries.groupBy { it.dateKey }.toSortedMap(reverseOrder())
    val hasActiveFilter = filter.searchQuery.isNotBlank() ||
        filter.category != null ||
        filter.paymentMethod != null ||
        filter.kind != EntryKindFilter.ALL

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Riwayat Transaksi",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Entry kind filter: Semua | Pengeluaran | Pemasukan
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val kinds = listOf(
                        EntryKindFilter.ALL to "Semua",
                        EntryKindFilter.EXPENSE to "Pengeluaran",
                        EntryKindFilter.INCOME to "Pemasukan"
                    )
                    kinds.forEach { (kind, label) ->
                        FilterChip(
                            selected = filter.kind == kind,
                            onClick = { onSetEntryKind(kind) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (kind == EntryKindFilter.INCOME) semantic.successBg
                                else MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = if (kind == EntryKindFilter.INCOME) semantic.success
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("filter_kind_${kind.name}")
                        )
                    }
                }
            }

            // 12-Month Chip Strip + All Year
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filter.showAllYear,
                        onClick = { onSetShowAllYear(true) },
                        label = { Text("1 Tahun Penuh") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("filter_all_year_chip")
                    )
                    periodMonths.forEach { ym ->
                        val isSelected = !filter.showAllYear && ym == selectedMonth
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectMonth(ym) },
                            label = { Text(Formatters.yearMonthShort(ym)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = filter.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari keperluan, toko, atau catatan...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (filter.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transactions_search_input")
                )
            }

            // Category filter strip (for expenses)
            if (filter.kind != EntryKindFilter.INCOME) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filter.category == null,
                            onClick = { onToggleCategory(null) },
                            label = { Text("Semua Kategori") }
                        )
                        ExpenseCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = filter.category == cat,
                                onClick = { onToggleCategory(cat) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = null,
                                        tint = if (filter.category == cat) cat.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(cat.shortLabel) }
                            )
                        }
                    }
                }
            }

            // Payment method filter strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = filter.paymentMethod == method,
                            onClick = { onTogglePayment(method) },
                            label = { Text(method.label) }
                        )
                    }
                }
            }

            // Summary strip
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (filter.showAllYear) {
                                    "Total 1 Tahun (${combinedEntries.size} item)"
                                } else if (cycleStartDay > 1) {
                                    "${Formatters.cycleRangeLabel(selectedMonth, cycleStartDay)} (${combinedEntries.size} item)"
                                } else {
                                    "${Formatters.yearMonthLabel(selectedMonth)} (${combinedEntries.size} item)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when (filter.kind) {
                                    EntryKindFilter.INCOME -> "+${Formatters.rupiah(totalIncome)}"
                                    EntryKindFilter.EXPENSE -> Formatters.rupiah(totalExpense)
                                    EntryKindFilter.ALL -> "Keluar ${Formatters.rupiahCompact(totalExpense)} • Masuk ${Formatters.rupiahCompact(totalIncome)}"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (filter.kind == EntryKindFilter.INCOME) semantic.success else MaterialTheme.colorScheme.primary
                            )
                        }
                        if (hasActiveFilter) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                onClick = onResetFilters
                            ) {
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (combinedEntries.isEmpty()) {
                item {
                    EmptyExpensesView(
                        title = if (hasActiveFilter) "Tidak ditemukan hasil cocok" else "Belum ada catatan",
                        subtitle = if (hasActiveFilter) {
                            "Coba ubah kata kunci pencarian atau hapus filter untuk melihat transaksi lainnya."
                        } else {
                            "Tambahkan catatan pengeluaran atau pemasukan pertama agar riwayat keuangan Anda tersusun rapi."
                        },
                        actionLabel = if (hasActiveFilter) "Reset Filter" else stringResource(R.string.action_add_expense),
                        onAction = if (hasActiveFilter) onResetFilters else onAddExpense
                    )
                }
            } else {
                groupedByDate.forEach { (dateKey, dayItems) ->
                    item(key = "header_$dateKey") {
                        val dayExpense = dayItems.filterIsInstance<LedgerEntry.Expense>().sumOf { it.record.amount }
                        val dayIncome = dayItems.filterIsInstance<LedgerEntry.Income>().sumOf { it.record.amount }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Formatters.formatDateGroupHeader(dateKey),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = buildString {
                                    if (dayIncome > 0L) append("+${Formatters.rupiahCompact(dayIncome)}")
                                    if (dayIncome > 0L && dayExpense > 0L) append("  •  ")
                                    if (dayExpense > 0L) append(Formatters.rupiah(dayExpense))
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (dayIncome > 0L && dayExpense == 0L) semantic.success else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    items(dayItems, key = { it.stableKey }) { entry ->
                        when (entry) {
                            is LedgerEntry.Expense -> ExpenseRowCard(
                                expense = entry.record,
                                onClick = { onEditExpense(entry.record) }
                            )
                            is LedgerEntry.Income -> IncomeRowCard(
                                income = entry.record,
                                onClick = { onEditIncome(entry.record) }
                            )
                        }
                    }
                }
            }
        }
    }
}
