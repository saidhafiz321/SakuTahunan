package com.example.data

import kotlinx.coroutines.flow.Flow

interface SakuDataSource {
    fun observeExpenses(): Flow<List<ExpenseRecord>>
    fun observeIncomes(): Flow<List<IncomeRecord>>
    fun observeSettings(): Flow<UserSettings>
    fun observeMonthlyPlans(): Flow<Map<String, MonthlyPlan>>
    fun observeRecurringExpenses(): Flow<List<RecurringExpense>>
    fun observeSavingsGoals(): Flow<List<SavingsGoal>>

    suspend fun saveExpense(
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
        recurringId: String? = null
    ): Result<Unit>

    suspend fun deleteExpense(expenseId: String): Result<Unit>

    suspend fun saveIncome(
        incomeId: String?,
        title: String,
        amount: Long,
        category: IncomeCategory,
        paymentMethod: PaymentMethod,
        year: Int,
        month: Int,
        dayOfMonth: Int,
        note: String?
    ): Result<Unit>

    suspend fun deleteIncome(incomeId: String): Result<Unit>

    suspend fun saveSettings(
        startYear: Int,
        startMonth: Int,
        defaultMonthlyBudget: Long,
        categoryBudgets: Map<String, Long>,
        cycleStartDay: Int = 1
    ): Result<Unit>

    suspend fun saveMonthlyPlan(
        ym: YearMonthKey,
        budgetOverride: Long?,
        reflectionNote: String?,
        focusGoal: String?
    ): Result<Unit>

    suspend fun saveRecurringExpense(
        recurringId: String?,
        title: String,
        amount: Long,
        category: ExpenseCategory,
        spendingType: SpendingType,
        paymentMethod: PaymentMethod,
        dueDay: Int,
        active: Boolean
    ): Result<Unit>

    suspend fun deleteRecurringExpense(recurringId: String): Result<Unit>

    suspend fun saveSavingsGoal(
        goalId: String?,
        title: String,
        targetAmount: Long,
        currentAmount: Long,
        category: SavingsCategory,
        targetDateKey: String?,
        note: String?
    ): Result<Unit>

    suspend fun deleteSavingsGoal(goalId: String): Result<Unit>
}
