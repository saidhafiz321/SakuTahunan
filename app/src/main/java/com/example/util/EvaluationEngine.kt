package com.example.util

import androidx.compose.ui.graphics.Color
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.IncomeRecord
import com.example.data.MonthlyPlan
import com.example.data.PaymentMethod
import com.example.data.SpendingType
import com.example.data.UserSettings
import com.example.data.YearMonthKey
import com.example.data.cycleKeyForDateKey
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusNeutral
import com.example.ui.theme.StatusNeutralBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import kotlin.math.abs

enum class EvaluationStatus(
    val label: String,
    val color: Color,
    val bgColor: Color
) {
    EMPTY("Belum Ada Catatan", StatusNeutral, StatusNeutralBg),
    VERY_SAVING("Sangat Hemat", StatusSuccess, StatusSuccessBg),
    ON_TRACK("Terkendali", StatusSuccess, StatusSuccessBg),
    CAUTION("Waspada", StatusWarning, StatusWarningBg),
    OVER_BUDGET("Melebihi Target", StatusDanger, StatusDangerBg)
}

data class CategoryBreakdown(
    val category: ExpenseCategory,
    val amount: Long,
    val count: Int,
    val share: Float,
    val budgetTarget: Long? = null
)

data class TypeBreakdown(
    val type: SpendingType,
    val amount: Long,
    val share: Float
)

data class PaymentBreakdown(
    val method: PaymentMethod,
    val amount: Long,
    val count: Int,
    val share: Float
)

data class WeeklyBucket(
    val label: String,
    val amount: Long
)

data class CategoryDelta(
    val category: ExpenseCategory,
    val currentAmount: Long,
    val previousAmount: Long,
    val deltaAmount: Long,
    val deltaPercent: Float?
)

data class MonthlyEvaluation(
    val yearMonth: YearMonthKey,
    val cycleStartDay: Int,
    val cycleRangeLabel: String,
    val totalSpent: Long,
    val totalIncome: Long,
    val netCashflow: Long,
    val savingsRate: Float?,
    val budget: Long,
    val hasBudgetOverride: Boolean,
    val remaining: Long,
    val budgetRatio: Float,
    val status: EvaluationStatus,
    val transactionCount: Int,
    val incomeCount: Int,
    val averagePerActiveDay: Long,
    val previousMonthTotal: Long,
    val deltaFromPrevAmount: Long,
    val deltaFromPrevPercent: Float?,
    val categoryBreakdowns: List<CategoryBreakdown>,
    val categoryDeltas: List<CategoryDelta>,
    val typeBreakdowns: List<TypeBreakdown>,
    val paymentBreakdowns: List<PaymentBreakdown>,
    val weeklyBuckets: List<WeeklyBucket>,
    val dailySpendingMap: Map<Int, Long>,
    val dailyIncomeMap: Map<Int, Long>,
    val dailySpendingByDateKey: Map<String, Long>,
    val dailyIncomeByDateKey: Map<String, Long>,
    val peakDay: Int?,
    val peakDateKey: String?,
    val peakDayAmount: Long,
    val topExpenses: List<ExpenseRecord>,
    val insightHeadline: String,
    val insightSummary: String
)

data class MonthlyOverviewItem(
    val yearMonth: YearMonthKey,
    val totalSpent: Long,
    val totalIncome: Long,
    val budget: Long,
    val ratio: Float,
    val status: EvaluationStatus,
    val transactionCount: Int,
    val topCategory: ExpenseCategory?
)

data class AnnualEvaluation(
    val periodMonths: List<YearMonthKey>,
    val cycleStartDay: Int,
    val totalSpent: Long,
    val totalIncome: Long,
    val netCashflow: Long,
    val savingsRate: Float?,
    val totalBudget: Long,
    val remainingAnnual: Long,
    val annualRatio: Float,
    val averageMonthlySpent: Long,
    val activeMonthCount: Int,
    val monthlyItems: List<MonthlyOverviewItem>,
    val categoryBreakdowns: List<CategoryBreakdown>,
    val typeBreakdowns: List<TypeBreakdown>,
    val lowestMonth: MonthlyOverviewItem?,
    val highestMonth: MonthlyOverviewItem?,
    val overBudgetMonthCount: Int,
    val totalTransactions: Int
)

object EvaluationEngine {

    fun effectiveBudget(
        ym: YearMonthKey,
        settings: UserSettings,
        plans: Map<String, MonthlyPlan>
    ): Long {
        return plans[ym.key]?.budgetOverride ?: settings.defaultMonthlyBudget
    }

    fun evaluateMonth(
        ym: YearMonthKey,
        allExpenses: List<ExpenseRecord>,
        settings: UserSettings,
        plans: Map<String, MonthlyPlan>,
        allIncomes: List<IncomeRecord> = emptyList()
    ): MonthlyEvaluation {
        val cycleDay = settings.cycleStartDay.coerceIn(1, 28)
        val rangeLabel = Formatters.cycleRangeLabel(ym, cycleDay)
        val monthExpenses = allExpenses
            .filter { (cycleKeyForDateKey(it.dateKey, cycleDay) ?: YearMonthKey.fromKey(it.yearMonth)) == ym }
            .sortedByDescending { it.dateKey }
        val monthIncomes = allIncomes
            .filter { (cycleKeyForDateKey(it.dateKey, cycleDay) ?: YearMonthKey.fromKey(it.yearMonth)) == ym }
        val prevYm = ym.plusMonths(-1)
        val prevExpenses = allExpenses
            .filter { (cycleKeyForDateKey(it.dateKey, cycleDay) ?: YearMonthKey.fromKey(it.yearMonth)) == prevYm }
        val prevTotal = prevExpenses.sumOf { it.amount }

        val totalSpent = monthExpenses.sumOf { it.amount }
        val totalIncome = monthIncomes.sumOf { it.amount }
        val netCashflow = totalIncome - totalSpent
        val savingsRate = if (totalIncome > 0L) netCashflow.toFloat() / totalIncome.toFloat() else null
        val budgetOverride = plans[ym.key]?.budgetOverride
        val budget = budgetOverride ?: settings.defaultMonthlyBudget
        val remaining = budget - totalSpent
        val ratio = if (budget > 0L) totalSpent.toFloat() / budget.toFloat() else 0f

        val status = resolveStatus(totalSpent, budget, monthExpenses.isNotEmpty())

        val activeDays = monthExpenses.map { it.dateKey }.distinct().size
        val averagePerActiveDay = if (activeDays > 0) totalSpent / activeDays else 0L

        val deltaAmount = totalSpent - prevTotal
        val deltaPercent = if (prevTotal > 0L && totalSpent > 0L) {
            deltaAmount.toFloat() / prevTotal.toFloat()
        } else {
            null
        }

        val categoryBreakdowns = ExpenseCategory.entries.mapNotNull { cat ->
            val items = monthExpenses.filter { it.categoryEnum() == cat }
            val sum = items.sumOf { it.amount }
            if (sum <= 0L) null
            else CategoryBreakdown(
                category = cat,
                amount = sum,
                count = items.size,
                share = if (totalSpent > 0L) sum.toFloat() / totalSpent.toFloat() else 0f,
                budgetTarget = settings.categoryBudgets[cat.name]?.takeIf { it > 0L }
            )
        }.sortedByDescending { it.amount }

        val typeBreakdowns = SpendingType.entries.map { t ->
            val sum = monthExpenses.filter { it.spendingTypeEnum() == t }.sumOf { it.amount }
            TypeBreakdown(
                type = t,
                amount = sum,
                share = if (totalSpent > 0L) sum.toFloat() / totalSpent.toFloat() else 0f
            )
        }

        val paymentBreakdowns = PaymentMethod.entries.mapNotNull { m ->
            val items = monthExpenses.filter { it.paymentMethodEnum() == m }
            val sum = items.sumOf { it.amount }
            if (sum <= 0L) null
            else PaymentBreakdown(
                method = m,
                amount = sum,
                count = items.size,
                share = if (totalSpent > 0L) sum.toFloat() / totalSpent.toFloat() else 0f
            )
        }.sortedByDescending { it.amount }

        val cycleDays = ym.cycleDays(cycleDay)
        val weekRanges = if (cycleDay == 1) {
            val daysInMonth = ym.daysInMonth()
            listOf(
                "M1\n1-7" to cycleDays.filter { it.day in 1..7 }.map { it.dateKey }.toSet(),
                "M2\n8-14" to cycleDays.filter { it.day in 8..14 }.map { it.dateKey }.toSet(),
                "M3\n15-21" to cycleDays.filter { it.day in 15..21 }.map { it.dateKey }.toSet(),
                "M4\n22-$daysInMonth" to cycleDays.filter { it.day >= 22 }.map { it.dateKey }.toSet()
            )
        } else {
            val n = cycleDays.size
            val q1 = (n / 4).coerceAtLeast(1)
            val q2 = (n / 2).coerceAtLeast(q1 + 1)
            val q3 = ((n * 3) / 4).coerceAtLeast(q2 + 1)
            listOf(
                cycleDays.subList(0, q1),
                cycleDays.subList(q1, q2),
                cycleDays.subList(q2, q3),
                cycleDays.subList(q3, n)
            ).mapIndexed { idx, slice ->
                val lbl = "M${idx + 1}\n${slice.first().day}-${slice.last().day}"
                lbl to slice.map { it.dateKey }.toSet()
            }
        }
        val weeklyBuckets = weekRanges.map { (label, keySet) ->
            WeeklyBucket(
                label = label,
                amount = monthExpenses.filter { it.dateKey in keySet }.sumOf { it.amount }
            )
        }

        val byDay = monthExpenses.groupBy { it.dayOfMonth }.mapValues { (_, list) -> list.sumOf { it.amount } }
        val incomeByDay = monthIncomes.groupBy { it.dayOfMonth }.mapValues { (_, list) -> list.sumOf { it.amount } }
        val byDateKey = monthExpenses.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.amount } }
        val incomeByDateKey = monthIncomes.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.amount } }
        val peakEntry = byDateKey.maxByOrNull { it.value }
        val peakDayNumber = peakEntry?.key?.split("-")?.getOrNull(2)?.toIntOrNull()

        val categoryDeltas = ExpenseCategory.entries.mapNotNull { cat ->
            val cur = monthExpenses.filter { it.categoryEnum() == cat }.sumOf { it.amount }
            val prev = prevExpenses.filter { it.categoryEnum() == cat }.sumOf { it.amount }
            if (cur == 0L && prev == 0L) null
            else {
                val diff = cur - prev
                val pct = if (prev > 0L) diff.toFloat() / prev.toFloat() else null
                CategoryDelta(
                    category = cat,
                    currentAmount = cur,
                    previousAmount = prev,
                    deltaAmount = diff,
                    deltaPercent = pct
                )
            }
        }.sortedByDescending { abs(it.deltaAmount) }

        val topExpenses = monthExpenses.sortedByDescending { it.amount }.take(5)

        val (headline, summary) = buildInsightCopy(
            ym = ym,
            status = status,
            totalSpent = totalSpent,
            budget = budget,
            remaining = remaining,
            topCategory = categoryBreakdowns.firstOrNull(),
            deltaPercent = deltaPercent,
            prevYm = prevYm,
            wantsShare = typeBreakdowns.firstOrNull { it.type == SpendingType.KEINGINAN }?.share ?: 0f
        )

        return MonthlyEvaluation(
            yearMonth = ym,
            cycleStartDay = cycleDay,
            cycleRangeLabel = rangeLabel,
            totalSpent = totalSpent,
            totalIncome = totalIncome,
            netCashflow = netCashflow,
            savingsRate = savingsRate,
            budget = budget,
            hasBudgetOverride = budgetOverride != null,
            remaining = remaining,
            budgetRatio = ratio,
            status = status,
            transactionCount = monthExpenses.size,
            incomeCount = monthIncomes.size,
            averagePerActiveDay = averagePerActiveDay,
            previousMonthTotal = prevTotal,
            deltaFromPrevAmount = deltaAmount,
            deltaFromPrevPercent = deltaPercent,
            categoryBreakdowns = categoryBreakdowns,
            categoryDeltas = categoryDeltas,
            typeBreakdowns = typeBreakdowns,
            paymentBreakdowns = paymentBreakdowns,
            weeklyBuckets = weeklyBuckets,
            dailySpendingMap = byDay,
            dailyIncomeMap = incomeByDay,
            dailySpendingByDateKey = byDateKey,
            dailyIncomeByDateKey = incomeByDateKey,
            peakDay = peakDayNumber,
            peakDateKey = peakEntry?.key,
            peakDayAmount = peakEntry?.value ?: 0L,
            topExpenses = topExpenses,
            insightHeadline = headline,
            insightSummary = summary
        )
    }

    fun evaluateYear(
        startYear: Int,
        startMonth: Int,
        allExpenses: List<ExpenseRecord>,
        settings: UserSettings,
        plans: Map<String, MonthlyPlan>,
        allIncomes: List<IncomeRecord> = emptyList()
    ): AnnualEvaluation {
        val cycleDay = settings.cycleStartDay.coerceIn(1, 28)
        val periodMonths = YearMonthKey.twelveMonthsFrom(startYear, startMonth)
        val periodKeySet = periodMonths.map { it.key }.toSet()
        val expByCycle = allExpenses.groupBy {
            (cycleKeyForDateKey(it.dateKey, cycleDay) ?: YearMonthKey.fromKey(it.yearMonth))?.key ?: ""
        }
        val incByCycle = allIncomes.groupBy {
            (cycleKeyForDateKey(it.dateKey, cycleDay) ?: YearMonthKey.fromKey(it.yearMonth))?.key ?: ""
        }
        val periodExpenses = periodKeySet.flatMap { expByCycle[it].orEmpty() }

        val monthlyItems = periodMonths.map { ym ->
            val items = expByCycle[ym.key].orEmpty()
            val sum = items.sumOf { it.amount }
            val incSum = incByCycle[ym.key].orEmpty().sumOf { it.amount }
            val budget = effectiveBudget(ym, settings, plans)
            val ratio = if (budget > 0L) sum.toFloat() / budget.toFloat() else 0f
            val topCat = items.groupBy { it.categoryEnum() }
                .maxByOrNull { (_, list) -> list.sumOf { it.amount } }
                ?.key
            MonthlyOverviewItem(
                yearMonth = ym,
                totalSpent = sum,
                totalIncome = incSum,
                budget = budget,
                ratio = ratio,
                status = resolveStatus(sum, budget, items.isNotEmpty()),
                transactionCount = items.size,
                topCategory = topCat
            )
        }

        val totalSpent = monthlyItems.sumOf { it.totalSpent }
        val totalIncome = monthlyItems.sumOf { it.totalIncome }
        val netCashflow = totalIncome - totalSpent
        val savingsRate = if (totalIncome > 0L) netCashflow.toFloat() / totalIncome.toFloat() else null
        val totalBudget = monthlyItems.sumOf { it.budget }
        val activeItems = monthlyItems.filter { it.transactionCount > 0 }
        val averageMonthly = if (activeItems.isNotEmpty()) totalSpent / activeItems.size else 0L

        val categoryBreakdowns = ExpenseCategory.entries.mapNotNull { cat ->
            val items = periodExpenses.filter { it.categoryEnum() == cat }
            val sum = items.sumOf { it.amount }
            if (sum <= 0L) null
            else CategoryBreakdown(
                category = cat,
                amount = sum,
                count = items.size,
                share = if (totalSpent > 0L) sum.toFloat() / totalSpent.toFloat() else 0f
            )
        }.sortedByDescending { it.amount }

        val typeBreakdowns = SpendingType.entries.map { t ->
            val sum = periodExpenses.filter { it.spendingTypeEnum() == t }.sumOf { it.amount }
            TypeBreakdown(
                type = t,
                amount = sum,
                share = if (totalSpent > 0L) sum.toFloat() / totalSpent.toFloat() else 0f
            )
        }

        return AnnualEvaluation(
            periodMonths = periodMonths,
            cycleStartDay = cycleDay,
            totalSpent = totalSpent,
            totalIncome = totalIncome,
            netCashflow = netCashflow,
            savingsRate = savingsRate,
            totalBudget = totalBudget,
            remainingAnnual = totalBudget - totalSpent,
            annualRatio = if (totalBudget > 0L) totalSpent.toFloat() / totalBudget.toFloat() else 0f,
            averageMonthlySpent = averageMonthly,
            activeMonthCount = activeItems.size,
            monthlyItems = monthlyItems,
            categoryBreakdowns = categoryBreakdowns,
            typeBreakdowns = typeBreakdowns,
            lowestMonth = activeItems.minByOrNull { it.totalSpent },
            highestMonth = activeItems.maxByOrNull { it.totalSpent },
            overBudgetMonthCount = monthlyItems.count { it.status == EvaluationStatus.OVER_BUDGET },
            totalTransactions = periodExpenses.size
        )
    }

    private fun resolveStatus(totalSpent: Long, budget: Long, hasTransactions: Boolean): EvaluationStatus {
        if (!hasTransactions || totalSpent == 0L) return EvaluationStatus.EMPTY
        if (budget <= 0L) return EvaluationStatus.ON_TRACK
        val ratio = totalSpent.toFloat() / budget.toFloat()
        return when {
            ratio <= 0.65f -> EvaluationStatus.VERY_SAVING
            ratio <= 0.90f -> EvaluationStatus.ON_TRACK
            ratio <= 1.00f -> EvaluationStatus.CAUTION
            else -> EvaluationStatus.OVER_BUDGET
        }
    }

    private fun buildInsightCopy(
        ym: YearMonthKey,
        status: EvaluationStatus,
        totalSpent: Long,
        budget: Long,
        remaining: Long,
        topCategory: CategoryBreakdown?,
        deltaPercent: Float?,
        prevYm: YearMonthKey,
        wantsShare: Float
    ): Pair<String, String> {
        if (status == EvaluationStatus.EMPTY) {
            return "Siap mulai mencatat" to "Belum ada pengeluaran tercatat untuk ${Formatters.yearMonthLabel(ym)}. Tambahkan transaksi pertama agar evaluasi bulanan otomatis terbentuk."
        }

        val topPart = topCategory?.let {
            "Pos terbesar adalah ${it.category.label} (${Formatters.formatPercent(it.share)} / ${Formatters.rupiahCompact(it.amount)})."
        } ?: ""

        val trendPart = deltaPercent?.let { dp ->
            val pct = (abs(dp) * 100f).toInt()
            if (dp > 0.02f) " Naik $pct% dari ${Formatters.monthShort(prevYm.month)}."
            else if (dp < -0.02f) " Turun $pct% dibanding ${Formatters.monthShort(prevYm.month)}."
            else " Stabil dibanding ${Formatters.monthShort(prevYm.month)}."
        } ?: ""

        val wantsPart = if (wantsShare >= 0.35f) {
            " Porsi Keinginan cukup tinggi (${Formatters.formatPercent(wantsShare)}), pertimbangkan batas ekstra."
        } else ""

        return when (status) {
            EvaluationStatus.VERY_SAVING -> {
                "Bulan ini sangat hemat" to "Sisa anggaran masih ${Formatters.rupiah(remaining)} dari target ${Formatters.rupiah(budget)}. $topPart$trendPart"
            }
            EvaluationStatus.ON_TRACK -> {
                "Arus pengeluaran terkendali" to "Pemakaian Anda berada di jalur aman dengan sisa ${Formatters.rupiah(remaining)}. $topPart$trendPart$wantsPart"
            }
            EvaluationStatus.CAUTION -> {
                "Mendekati batas anggaran" to "Tersisa ${Formatters.rupiah(remaining)} lagi sebelum menyentuh batas ${Formatters.rupiah(budget)}. $topPart$trendPart$wantsPart"
            }
            EvaluationStatus.OVER_BUDGET -> {
                "Melebihi target sebesar ${Formatters.rupiahCompact(abs(remaining))}" to "Total ${Formatters.rupiah(totalSpent)} melewati rencana ${Formatters.rupiah(budget)}. $topPart$trendPart$wantsPart"
            }
            EvaluationStatus.EMPTY -> "" to ""
        }
    }
}
