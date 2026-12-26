package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.IncomeCategory
import com.example.data.IncomeRecord
import com.example.data.SakuDataSource
import com.example.data.MonthlyPlan
import com.example.data.PaymentMethod
import com.example.data.RecurringExpense
import com.example.data.SavingsCategory
import com.example.data.SavingsGoal
import com.example.data.SpendingType
import com.example.data.UiState
import com.example.data.UserSettings
import com.example.data.YearMonthKey
import com.example.data.currentCycleYearMonth
import com.example.data.currentYearMonth
import com.example.data.cycleKeyForDate
import com.example.data.cycleKeyForDateKey
import com.example.data.local.LocalToCloudMigrator
import com.example.util.AnnualEvaluation
import com.example.util.EvaluationEngine
import com.example.util.MonthlyEvaluation
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    DASHBOARD,
    TRANSACTIONS,
    SAVINGS,
    EVALUATION,
    PLAN
}

enum class EntryKindFilter {
    ALL,
    EXPENSE,
    INCOME
}

data class ExpenseFilter(
    val searchQuery: String = "",
    val category: ExpenseCategory? = null,
    val paymentMethod: PaymentMethod? = null,
    val showAllYear: Boolean = false,
    val kind: EntryKindFilter = EntryKindFilter.ALL
)

class ExpenseViewModel(
    private val repository: SakuDataSource
) : ViewModel() {

    private val _selectedMonth = MutableStateFlow(currentYearMonth())
    val selectedMonth: StateFlow<YearMonthKey> = _selectedMonth.asStateFlow()

    private val _activeTab = MutableStateFlow(AppTab.DASHBOARD)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _filter = MutableStateFlow(ExpenseFilter())
    val filter: StateFlow<ExpenseFilter> = _filter.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isMigrating = MutableStateFlow(false)
    val isMigrating: StateFlow<Boolean> = _isMigrating.asStateFlow()

    val expensesState: StateFlow<UiState<List<ExpenseRecord>>> = repository.observeExpenses()
        .map<List<ExpenseRecord>, UiState<List<ExpenseRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat catatan pengeluaran."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val incomesState: StateFlow<UiState<List<IncomeRecord>>> = repository.observeIncomes()
        .map<List<IncomeRecord>, UiState<List<IncomeRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat catatan pemasukan."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val settingsState: StateFlow<UiState<UserSettings>> = repository.observeSettings()
        .map<UserSettings, UiState<UserSettings>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat pengaturan anggaran."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val monthlyPlansState: StateFlow<Map<String, MonthlyPlan>> = repository.observeMonthlyPlans()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyMap())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyMap()
        )

    val recurringState: StateFlow<List<RecurringExpense>> = repository.observeRecurringExpenses()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val savingsGoalsState: StateFlow<List<SavingsGoal>> = repository.observeSavingsGoals()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val effectiveSettings: StateFlow<UserSettings> = settingsState
        .map { state ->
            when (state) {
                is UiState.Success -> state.data
                else -> UserSettings()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserSettings()
        )

    val periodMonths: StateFlow<List<YearMonthKey>> = effectiveSettings
        .map { s -> YearMonthKey.twelveMonthsFrom(s.startYear, s.startMonth) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = YearMonthKey.twelveMonthsFrom(currentYearMonth().year, currentYearMonth().month)
        )

    val monthlyEvaluation: StateFlow<MonthlyEvaluation> = combine(
        selectedMonth,
        expensesState,
        incomesState,
        effectiveSettings,
        monthlyPlansState
    ) { ym, expState, incState, settings, plans ->
        val list = (expState as? UiState.Success)?.data ?: emptyList()
        val incList = (incState as? UiState.Success)?.data ?: emptyList()
        EvaluationEngine.evaluateMonth(ym, list, settings, plans, incList)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = EvaluationEngine.evaluateMonth(
            currentYearMonth(), emptyList(), UserSettings(), emptyMap(), emptyList()
        )
    )

    val annualEvaluation: StateFlow<AnnualEvaluation> = combine(
        expensesState,
        incomesState,
        effectiveSettings,
        monthlyPlansState
    ) { expState, incState, settings, plans ->
        val list = (expState as? UiState.Success)?.data ?: emptyList()
        val incList = (incState as? UiState.Success)?.data ?: emptyList()
        EvaluationEngine.evaluateYear(settings.startYear, settings.startMonth, list, settings, plans, incList)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = EvaluationEngine.evaluateYear(
            currentYearMonth().year, currentYearMonth().month, emptyList(), UserSettings(), emptyMap(), emptyList()
        )
    )

    val filteredTransactions: StateFlow<List<ExpenseRecord>> = combine(
        expensesState,
        selectedMonth,
        filter,
        periodMonths,
        effectiveSettings
    ) { expState, ym, f, months, settings ->
        if (f.kind == EntryKindFilter.INCOME) return@combine emptyList()
        val cycleDay = settings.cycleStartDay.coerceIn(1, 28)
        val all = (expState as? UiState.Success)?.data ?: emptyList()
        val periodKeys = months.map { it.key }.toSet()
        all.filter { exp ->
            val cycleKey = (cycleKeyForDateKey(exp.dateKey, cycleDay) ?: YearMonthKey.fromKey(exp.yearMonth))?.key
            val matchesTime = if (f.showAllYear) cycleKey in periodKeys else cycleKey == ym.key
            val matchesCat = f.category == null || exp.categoryEnum() == f.category
            val matchesMethod = f.paymentMethod == null || exp.paymentMethodEnum() == f.paymentMethod
            val query = f.searchQuery.trim()
            val matchesQuery = query.isEmpty() ||
                exp.title.contains(query, ignoreCase = true) ||
                (exp.note?.contains(query, ignoreCase = true) == true) ||
                exp.categoryEnum().label.contains(query, ignoreCase = true)
            matchesTime && matchesCat && matchesMethod && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val filteredIncomes: StateFlow<List<IncomeRecord>> = combine(
        incomesState,
        selectedMonth,
        filter,
        periodMonths,
        effectiveSettings
    ) { incState, ym, f, months, settings ->
        if (f.kind == EntryKindFilter.EXPENSE || f.category != null) return@combine emptyList()
        val cycleDay = settings.cycleStartDay.coerceIn(1, 28)
        val all = (incState as? UiState.Success)?.data ?: emptyList()
        val periodKeys = months.map { it.key }.toSet()
        all.filter { inc ->
            val cycleKey = (cycleKeyForDateKey(inc.dateKey, cycleDay) ?: YearMonthKey.fromKey(inc.yearMonth))?.key
            val matchesTime = if (f.showAllYear) cycleKey in periodKeys else cycleKey == ym.key
            val matchesMethod = f.paymentMethod == null || inc.paymentMethodEnum() == f.paymentMethod
            val query = f.searchQuery.trim()
            val matchesQuery = query.isEmpty() ||
                inc.title.contains(query, ignoreCase = true) ||
                (inc.note?.contains(query, ignoreCase = true) == true) ||
                inc.categoryEnum().label.contains(query, ignoreCase = true)
            matchesTime && matchesMethod && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun selectMonth(ym: YearMonthKey) {
        _selectedMonth.value = ym
        if (_filter.value.showAllYear) {
            _filter.value = _filter.value.copy(showAllYear = false)
        }
    }

    fun shiftMonth(delta: Int) {
        _selectedMonth.value = _selectedMonth.value.plusMonths(delta)
    }

    fun openMonthEvaluation(ym: YearMonthKey) {
        _selectedMonth.value = ym
        _activeTab.value = AppTab.EVALUATION
    }

    fun updateSearchQuery(query: String) {
        _filter.value = _filter.value.copy(searchQuery = query)
    }

    fun toggleCategoryFilter(category: ExpenseCategory?) {
        _filter.value = _filter.value.copy(
            category = if (_filter.value.category == category) null else category
        )
    }

    fun togglePaymentFilter(method: PaymentMethod?) {
        _filter.value = _filter.value.copy(
            paymentMethod = if (_filter.value.paymentMethod == method) null else method
        )
    }

    fun setShowAllYear(showAll: Boolean) {
        _filter.value = _filter.value.copy(showAllYear = showAll)
    }

    fun setEntryKindFilter(kind: EntryKindFilter) {
        _filter.value = _filter.value.copy(
            kind = kind,
            category = if (kind == EntryKindFilter.INCOME) null else _filter.value.category
        )
    }

    fun resetFilters() {
        _filter.value = ExpenseFilter()
    }

    fun saveExpense(
        expenseId: String?,
        title: String,
        amount: Long,
        category: ExpenseCategory,
        spendingType: SpendingType,
        paymentMethod: PaymentMethod,
        year: Int,
        month: Int,
        dayOfMonth: Int,
        note: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveExpense(
                expenseId = expenseId,
                title = title,
                amount = amount,
                category = category,
                spendingType = spendingType,
                paymentMethod = paymentMethod,
                year = year,
                month = month,
                dayOfMonth = dayOfMonth,
                note = note
            )
            _isSaving.value = false
            result.onSuccess {
                _selectedMonth.value = cycleKeyForDate(year, month, dayOfMonth, effectiveSettings.value.cycleStartDay)
                _messages.tryEmit(
                    if (expenseId.isNullOrBlank()) "Pengeluaran berhasil dicatat." else "Perubahan pengeluaran disimpan."
                )
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan pengeluaran.")
            }
        }
    }

    fun deleteExpense(expenseId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteExpense(expenseId)
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit("Pengeluaran dihapus.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menghapus pengeluaran.")
            }
        }
    }

    fun saveIncome(
        incomeId: String?,
        title: String,
        amount: Long,
        category: IncomeCategory,
        paymentMethod: PaymentMethod,
        year: Int,
        month: Int,
        dayOfMonth: Int,
        note: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveIncome(
                incomeId = incomeId,
                title = title,
                amount = amount,
                category = category,
                paymentMethod = paymentMethod,
                year = year,
                month = month,
                dayOfMonth = dayOfMonth,
                note = note
            )
            _isSaving.value = false
            result.onSuccess {
                _selectedMonth.value = cycleKeyForDate(year, month, dayOfMonth, effectiveSettings.value.cycleStartDay)
                _messages.tryEmit(
                    if (incomeId.isNullOrBlank()) "Pemasukan berhasil dicatat." else "Perubahan pemasukan disimpan."
                )
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan pemasukan.")
            }
        }
    }

    fun deleteIncome(incomeId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteIncome(incomeId)
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit("Pemasukan dihapus.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menghapus pemasukan.")
            }
        }
    }

    fun migrateLocalToCloud(context: Context) {
        if (_isMigrating.value) return
        viewModelScope.launch {
            _isMigrating.value = true
            val result = LocalToCloudMigrator.migrateAllToCloud(
                context = context.applicationContext,
                cloudSource = repository,
                clearLocalAfterSuccess = true
            )
            _isMigrating.value = false
            result.onSuccess { r ->
                if (r.total == 0) {
                    _messages.tryEmit("Tidak ada data lokal yang perlu dipindahkan.")
                } else {
                    _messages.tryEmit(
                        "Migrasi selesai: ${r.expensesMigrated} pengeluaran, ${r.incomesMigrated} pemasukan, ${r.recurringMigrated} rutin dipindahkan ke cloud."
                    )
                }
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal memindahkan data lokal ke cloud.")
            }
        }
    }

    fun showMessage(message: String) {
        _messages.tryEmit(message)
    }

    fun getExpensesForExport(allYear: Boolean): List<ExpenseRecord> {
        val all = (expensesState.value as? UiState.Success)?.data ?: emptyList()
        val cycleDay = effectiveSettings.value.cycleStartDay.coerceIn(1, 28)
        return if (allYear) {
            val keys = periodMonths.value.map { it.key }.toSet()
            all.filter { (cycleKeyForDateKey(it.dateKey, cycleDay) ?: YearMonthKey.fromKey(it.yearMonth))?.key in keys }
        } else {
            val ym = selectedMonth.value.key
            all.filter { (cycleKeyForDateKey(it.dateKey, cycleDay) ?: YearMonthKey.fromKey(it.yearMonth))?.key == ym }
        }
    }

    fun getIncomesForExport(allYear: Boolean): List<IncomeRecord> {
        val all = (incomesState.value as? UiState.Success)?.data ?: emptyList()
        val cycleDay = effectiveSettings.value.cycleStartDay.coerceIn(1, 28)
        return if (allYear) {
            val keys = periodMonths.value.map { it.key }.toSet()
            all.filter { (cycleKeyForDateKey(it.dateKey, cycleDay) ?: YearMonthKey.fromKey(it.yearMonth))?.key in keys }
        } else {
            val ym = selectedMonth.value.key
            all.filter { (cycleKeyForDateKey(it.dateKey, cycleDay) ?: YearMonthKey.fromKey(it.yearMonth))?.key == ym }
        }
    }

    fun saveSettings(
        startYear: Int,
        startMonth: Int,
        defaultMonthlyBudget: Long,
        categoryBudgets: Map<String, Long>,
        cycleStartDay: Int = effectiveSettings.value.cycleStartDay,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val prevCycleDay = effectiveSettings.value.cycleStartDay
            val clampedCycle = cycleStartDay.coerceIn(1, 28)
            _isSaving.value = true
            val result = repository.saveSettings(
                startYear = startYear,
                startMonth = startMonth,
                defaultMonthlyBudget = defaultMonthlyBudget,
                categoryBudgets = categoryBudgets,
                cycleStartDay = clampedCycle
            )
            _isSaving.value = false
            result.onSuccess {
                if (clampedCycle != prevCycleDay) {
                    _selectedMonth.value = currentCycleYearMonth(clampedCycle)
                }
                _messages.tryEmit("Rencana tahunan berhasil diperbarui.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan rencana tahunan.")
            }
        }
    }

    fun saveMonthlyPlan(
        ym: YearMonthKey,
        budgetOverride: Long?,
        reflectionNote: String?,
        focusGoal: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveMonthlyPlan(
                ym = ym,
                budgetOverride = budgetOverride,
                reflectionNote = reflectionNote,
                focusGoal = focusGoal
            )
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit("Catatan evaluasi bulan disimpan.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan evaluasi bulan.")
            }
        }
    }

    fun saveRecurringExpense(
        recurringId: String?,
        title: String,
        amount: Long,
        category: ExpenseCategory,
        spendingType: SpendingType,
        paymentMethod: PaymentMethod,
        dueDay: Int,
        active: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveRecurringExpense(
                recurringId = recurringId,
                title = title,
                amount = amount,
                category = category,
                spendingType = spendingType,
                paymentMethod = paymentMethod,
                dueDay = dueDay,
                active = active
            )
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit("Pengeluaran rutin tersimpan.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan pengeluaran rutin.")
            }
        }
    }

    fun deleteRecurringExpense(recurringId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteRecurringExpense(recurringId)
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit("Pengeluaran rutin dihapus.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menghapus pengeluaran rutin.")
            }
        }
    }

    fun logRecurringForMonth(item: RecurringExpense, ym: YearMonthKey) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveExpense(
                expenseId = null,
                title = item.title,
                amount = item.amount,
                category = item.categoryEnum(),
                spendingType = item.spendingTypeEnum(),
                paymentMethod = item.paymentMethodEnum(),
                year = ym.year,
                month = ym.month,
                dayOfMonth = item.dueDay,
                note = "Dicatat dari pengeluaran rutin bulanan",
                recurringId = item.id
            )
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit("${item.title} dicatat untuk ${ym.key}.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal mencatat pengeluaran rutin.")
            }
        }
    }

    fun saveSavingsGoal(
        goalId: String?,
        title: String,
        targetAmount: Long,
        currentAmount: Long,
        category: SavingsCategory,
        targetDateKey: String?,
        note: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveSavingsGoal(
                goalId = goalId,
                title = title,
                targetAmount = targetAmount,
                currentAmount = currentAmount,
                category = category,
                targetDateKey = targetDateKey,
                note = note
            )
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit(if (goalId == null) "Target tabungan ditambahkan." else "Target tabungan diperbarui.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan target tabungan.")
            }
        }
    }

    fun adjustSavingsBalance(
        goal: SavingsGoal,
        delta: Long,
        onSuccess: () -> Unit = {}
    ) {
        val nextAmount = (goal.currentAmount + delta).coerceIn(0L, 100_000_000_000L)
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveSavingsGoal(
                goalId = goal.id,
                title = goal.title,
                targetAmount = goal.targetAmount,
                currentAmount = nextAmount,
                category = goal.categoryEnum(),
                targetDateKey = goal.targetDateKey,
                note = goal.note
            )
            _isSaving.value = false
            result.onSuccess {
                val msg = when {
                    delta > 0L && nextAmount >= goal.targetAmount && !goal.isCompleted ->
                        "Selamat! Target \"${goal.title}\" telah tercapai!"
                    delta > 0L -> "Setoran berhasil ditambahkan ke \"${goal.title}\"."
                    else -> "Penarikan dicatat dari \"${goal.title}\"."
                }
                _messages.tryEmit(msg)
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal memperbarui saldo tabungan.")
            }
        }
    }

    fun deleteSavingsGoal(goalId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteSavingsGoal(goalId)
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit("Target tabungan dihapus.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menghapus target tabungan.")
            }
        }
    }
}
