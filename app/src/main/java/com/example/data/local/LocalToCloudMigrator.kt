package com.example.data.local

import android.content.Context
import com.example.data.ExpenseCategory
import com.example.data.IncomeCategory
import com.example.data.PaymentMethod
import com.example.data.SakuDataSource
import com.example.data.SavingsCategory
import com.example.data.SpendingType
import com.example.data.YearMonthKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

data class MigrationResult(
    val expensesMigrated: Int,
    val incomesMigrated: Int,
    val recurringMigrated: Int,
    val plansMigrated: Int,
    val savingsMigrated: Int = 0,
    val settingsMigrated: Boolean
) {
    val total: Int
        get() = expensesMigrated + incomesMigrated + recurringMigrated + plansMigrated + savingsMigrated + (if (settingsMigrated) 1 else 0)
}

object LocalToCloudMigrator {

    fun observeLocalRecordCount(context: Context): Flow<Int> =
        SakuLocalDatabase.getInstance(context).dao().observeTotalLocalRecordCount()

    suspend fun migrateAllToCloud(
        context: Context,
        cloudSource: SakuDataSource,
        clearLocalAfterSuccess: Boolean = true
    ): Result<MigrationResult> = try {
        val dao = SakuLocalDatabase.getInstance(context).dao()
        val expenses = dao.getAllExpensesOnce()
        val incomes = dao.getAllIncomesOnce()
        val recurring = dao.getAllRecurringOnce()
        val plans = dao.getAllPlansOnce()
        val savings = dao.getAllSavingsGoalsOnce()
        val settings = dao.getSettingsOnce()

        var expOk = 0
        expenses.forEach { e ->
            val res = cloudSource.saveExpense(
                expenseId = null,
                title = e.title,
                amount = e.amount,
                category = ExpenseCategory.fromRaw(e.category),
                spendingType = SpendingType.fromRaw(e.spendingType),
                paymentMethod = PaymentMethod.fromRaw(e.paymentMethod),
                year = e.year,
                month = e.month,
                dayOfMonth = e.dayOfMonth,
                note = e.note,
                recurringId = null
            )
            res.getOrThrow()
            expOk++
        }

        var incOk = 0
        incomes.forEach { i ->
            val res = cloudSource.saveIncome(
                incomeId = null,
                title = i.title,
                amount = i.amount,
                category = IncomeCategory.fromRaw(i.category),
                paymentMethod = PaymentMethod.fromRaw(i.paymentMethod),
                year = i.year,
                month = i.month,
                dayOfMonth = i.dayOfMonth,
                note = i.note
            )
            res.getOrThrow()
            incOk++
        }

        var recOk = 0
        recurring.forEach { r ->
            val res = cloudSource.saveRecurringExpense(
                recurringId = null,
                title = r.title,
                amount = r.amount,
                category = ExpenseCategory.fromRaw(r.category),
                spendingType = SpendingType.fromRaw(r.spendingType),
                paymentMethod = PaymentMethod.fromRaw(r.paymentMethod),
                dueDay = r.dueDay,
                active = r.active
            )
            res.getOrThrow()
            recOk++
        }

        var planOk = 0
        plans.forEach { p ->
            val ym = YearMonthKey.fromKey(p.yearMonth)
            if (ym != null) {
                val res = cloudSource.saveMonthlyPlan(
                    ym = ym,
                    budgetOverride = p.budgetOverride,
                    reflectionNote = p.reflectionNote,
                    focusGoal = p.focusGoal
                )
                res.getOrThrow()
                planOk++
            }
        }

        var savingsOk = 0
        savings.forEach { g ->
            val res = cloudSource.saveSavingsGoal(
                goalId = null,
                title = g.title,
                targetAmount = g.targetAmount,
                currentAmount = g.currentAmount,
                category = SavingsCategory.fromRaw(g.category),
                targetDateKey = g.targetDateKey,
                note = g.note
            )
            res.getOrThrow()
            savingsOk++
        }

        var settingsOk = false
        if (settings != null) {
            val map = mutableMapOf<String, Long>()
            try {
                val json = JSONObject(settings.categoryBudgetsJson)
                json.keys().forEach { k ->
                    val v = json.optLong(k, 0L)
                    if (v > 0L) map[k] = v
                }
            } catch (_: Exception) {
            }
            cloudSource.saveSettings(
                startYear = settings.startYear,
                startMonth = settings.startMonth,
                defaultMonthlyBudget = settings.defaultMonthlyBudget,
                categoryBudgets = map,
                cycleStartDay = settings.cycleStartDay
            ).getOrThrow()
            settingsOk = true
        }

        if (clearLocalAfterSuccess) {
            dao.clearExpenses()
            dao.clearIncomes()
            dao.clearRecurring()
            dao.clearPlans()
            dao.clearSavingsGoals()
            dao.clearSettings()
        }

        Result.success(
            MigrationResult(
                expensesMigrated = expOk,
                incomesMigrated = incOk,
                recurringMigrated = recOk,
                plansMigrated = planOk,
                savingsMigrated = savingsOk,
                settingsMigrated = settingsOk
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
