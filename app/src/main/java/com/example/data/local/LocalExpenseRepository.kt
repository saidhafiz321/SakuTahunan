package com.example.data.local

import android.content.Context
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.IncomeCategory
import com.example.data.IncomeRecord
import com.example.data.MonthlyPlan
import com.example.data.PaymentMethod
import com.example.data.RecurringExpense
import com.example.data.SakuDataSource
import com.example.data.SavingsCategory
import com.example.data.SavingsGoal
import com.example.data.SpendingType
import com.example.data.UserSettings
import com.example.data.YearMonthKey
import com.example.data.currentYearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

class LocalExpenseRepository(context: Context) : SakuDataSource {

    private val dao = SakuLocalDatabase.getInstance(context).dao()

    override fun observeExpenses(): Flow<List<ExpenseRecord>> =
        dao.observeExpenses().map { list ->
            list.map { entity ->
                ExpenseRecord(
                    id = entity.id,
                    userId = "local",
                    title = entity.title,
                    amount = entity.amount,
                    category = entity.category,
                    spendingType = entity.spendingType,
                    paymentMethod = entity.paymentMethod,
                    dateKey = entity.dateKey,
                    yearMonth = entity.yearMonth,
                    year = entity.year,
                    month = entity.month,
                    dayOfMonth = entity.dayOfMonth,
                    note = entity.note,
                    recurringId = entity.recurringId
                )
            }
        }

    override fun observeIncomes(): Flow<List<IncomeRecord>> =
        dao.observeIncomes().map { list ->
            list.map { entity ->
                IncomeRecord(
                    id = entity.id,
                    userId = "local",
                    title = entity.title,
                    amount = entity.amount,
                    category = entity.category,
                    paymentMethod = entity.paymentMethod,
                    dateKey = entity.dateKey,
                    yearMonth = entity.yearMonth,
                    year = entity.year,
                    month = entity.month,
                    dayOfMonth = entity.dayOfMonth,
                    note = entity.note
                )
            }
        }

    override fun observeSettings(): Flow<UserSettings> =
        dao.observeSettings().map { entity ->
            if (entity == null) {
                val ym = currentYearMonth()
                UserSettings(
                    userId = "local",
                    startYear = ym.year,
                    startMonth = ym.month,
                    defaultMonthlyBudget = 5_000_000L
                )
            } else {
                UserSettings(
                    userId = "local",
                    startYear = entity.startYear,
                    startMonth = entity.startMonth,
                    defaultMonthlyBudget = entity.defaultMonthlyBudget,
                    cycleStartDay = entity.cycleStartDay.coerceIn(1, 28),
                    categoryBudgets = decodeBudgetMap(entity.categoryBudgetsJson)
                )
            }
        }

    override fun observeMonthlyPlans(): Flow<Map<String, MonthlyPlan>> =
        dao.observeMonthlyPlans().map { list ->
            list.associate { entity ->
                entity.yearMonth to MonthlyPlan(
                    id = entity.yearMonth,
                    userId = "local",
                    yearMonth = entity.yearMonth,
                    budgetOverride = entity.budgetOverride,
                    reflectionNote = entity.reflectionNote,
                    focusGoal = entity.focusGoal
                )
            }
        }

    override fun observeRecurringExpenses(): Flow<List<RecurringExpense>> =
        dao.observeRecurring().map { list ->
            list.map { entity ->
                RecurringExpense(
                    id = entity.id,
                    userId = "local",
                    title = entity.title,
                    amount = entity.amount,
                    category = entity.category,
                    spendingType = entity.spendingType,
                    paymentMethod = entity.paymentMethod,
                    dueDay = entity.dueDay,
                    active = entity.active
                )
            }
        }

    override fun observeSavingsGoals(): Flow<List<SavingsGoal>> =
        dao.observeSavingsGoals().map { list ->
            list.map { entity ->
                SavingsGoal(
                    id = entity.id,
                    userId = "local",
                    title = entity.title,
                    targetAmount = entity.targetAmount,
                    currentAmount = entity.currentAmount,
                    targetDateKey = entity.targetDateKey,
                    category = entity.category,
                    note = entity.note
                )
            }
        }

    override suspend fun saveExpense(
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
        recurringId: String?
    ): Result<Unit> = try {
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Judul pengeluaran wajib diisi." }
        require(amount in 1L..10_000_000_000L) { "Nominal harus lebih dari Rp 0." }
        val ym = YearMonthKey(year.coerceIn(2020, 2050), month.coerceIn(1, 12))
        val clampedDay = dayOfMonth.coerceIn(1, ym.daysInMonth())
        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", ym.year, ym.month, clampedDay)
        val now = System.currentTimeMillis()
        val id = expenseId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val existingCreatedAt = if (!expenseId.isNullOrBlank()) {
            dao.getExpenseById(expenseId)?.createdAtMillis ?: now
        } else now

        dao.upsertExpense(
            LocalExpenseEntity(
                id = id,
                title = cleanTitle,
                amount = amount,
                category = category.name,
                spendingType = spendingType.name,
                paymentMethod = paymentMethod.name,
                dateKey = dateKey,
                yearMonth = ym.key,
                year = ym.year,
                month = ym.month,
                dayOfMonth = clampedDay,
                note = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                recurringId = recurringId?.trim()?.takeIf { it.isNotEmpty() },
                createdAtMillis = existingCreatedAt,
                updatedAtMillis = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteExpense(expenseId: String): Result<Unit> = try {
        dao.deleteExpense(expenseId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun saveIncome(
        incomeId: String?,
        title: String,
        amount: Long,
        category: IncomeCategory,
        paymentMethod: PaymentMethod,
        year: Int,
        month: Int,
        dayOfMonth: Int,
        note: String?
    ): Result<Unit> = try {
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Sumber pemasukan wajib diisi." }
        require(amount in 1L..10_000_000_000L) { "Nominal harus lebih dari Rp 0." }
        val ym = YearMonthKey(year.coerceIn(2020, 2050), month.coerceIn(1, 12))
        val clampedDay = dayOfMonth.coerceIn(1, ym.daysInMonth())
        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", ym.year, ym.month, clampedDay)
        val now = System.currentTimeMillis()
        val id = incomeId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val existingCreatedAt = if (!incomeId.isNullOrBlank()) {
            dao.getIncomeById(incomeId)?.createdAtMillis ?: now
        } else now

        dao.upsertIncome(
            LocalIncomeEntity(
                id = id,
                title = cleanTitle,
                amount = amount,
                category = category.name,
                paymentMethod = paymentMethod.name,
                dateKey = dateKey,
                yearMonth = ym.key,
                year = ym.year,
                month = ym.month,
                dayOfMonth = clampedDay,
                note = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                createdAtMillis = existingCreatedAt,
                updatedAtMillis = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteIncome(incomeId: String): Result<Unit> = try {
        dao.deleteIncome(incomeId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun saveSettings(
        startYear: Int,
        startMonth: Int,
        defaultMonthlyBudget: Long,
        categoryBudgets: Map<String, Long>,
        cycleStartDay: Int
    ): Result<Unit> = try {
        val sanitized = categoryBudgets
            .filter { (k, v) -> ExpenseCategory.entries.any { it.name == k } && v > 0L && v <= 10_000_000_000L }
        dao.upsertSettings(
            LocalSettingsEntity(
                startYear = startYear.coerceIn(2020, 2050),
                startMonth = startMonth.coerceIn(1, 12),
                defaultMonthlyBudget = defaultMonthlyBudget.coerceIn(0L, 10_000_000_000L),
                categoryBudgetsJson = encodeBudgetMap(sanitized),
                cycleStartDay = cycleStartDay.coerceIn(1, 28)
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun saveMonthlyPlan(
        ym: YearMonthKey,
        budgetOverride: Long?,
        reflectionNote: String?,
        focusGoal: String?
    ): Result<Unit> = try {
        dao.upsertMonthlyPlan(
            LocalMonthlyPlanEntity(
                yearMonth = ym.key,
                budgetOverride = budgetOverride?.takeIf { it >= 0L },
                reflectionNote = reflectionNote?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                focusGoal = focusGoal?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun saveRecurringExpense(
        recurringId: String?,
        title: String,
        amount: Long,
        category: ExpenseCategory,
        spendingType: SpendingType,
        paymentMethod: PaymentMethod,
        dueDay: Int,
        active: Boolean
    ): Result<Unit> = try {
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Nama pengeluaran rutin wajib diisi." }
        require(amount in 1L..10_000_000_000L) { "Nominal harus lebih dari Rp 0." }
        val id = recurringId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        dao.upsertRecurring(
            LocalRecurringEntity(
                id = id,
                title = cleanTitle,
                amount = amount,
                category = category.name,
                spendingType = spendingType.name,
                paymentMethod = paymentMethod.name,
                dueDay = dueDay.coerceIn(1, 31),
                active = active
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteRecurringExpense(recurringId: String): Result<Unit> = try {
        dao.deleteRecurring(recurringId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun saveSavingsGoal(
        goalId: String?,
        title: String,
        targetAmount: Long,
        currentAmount: Long,
        category: SavingsCategory,
        targetDateKey: String?,
        note: String?
    ): Result<Unit> = try {
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Nama target tabungan wajib diisi." }
        require(targetAmount in 1L..100_000_000_000L) { "Target nominal harus lebih dari Rp 0." }
        val clampedCurrent = currentAmount.coerceIn(0L, 100_000_000_000L)
        val cleanDate = targetDateKey?.trim()?.takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) }
        val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
        val now = System.currentTimeMillis()
        val id = goalId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val existingCreatedAt = if (!goalId.isNullOrBlank()) {
            dao.getSavingsGoalById(goalId)?.createdAtMillis ?: now
        } else now

        dao.upsertSavingsGoal(
            LocalSavingsGoalEntity(
                id = id,
                title = cleanTitle,
                targetAmount = targetAmount,
                currentAmount = clampedCurrent,
                targetDateKey = cleanDate,
                category = category.name,
                note = cleanNote,
                createdAtMillis = existingCreatedAt,
                updatedAtMillis = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteSavingsGoal(goalId: String): Result<Unit> = try {
        dao.deleteSavingsGoal(goalId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun encodeBudgetMap(map: Map<String, Long>): String {
        val json = JSONObject()
        map.forEach { (k, v) -> json.put(k, v) }
        return json.toString()
    }

    private fun decodeBudgetMap(raw: String): Map<String, Long> {
        return try {
            val json = JSONObject(raw)
            val result = mutableMapOf<String, Long>()
            json.keys().forEach { key ->
                val value = json.optLong(key, 0L)
                if (value > 0L) result[key] = value
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
