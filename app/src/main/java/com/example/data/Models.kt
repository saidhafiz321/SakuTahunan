package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatBelanja
import com.example.ui.theme.CatCicilan
import com.example.ui.theme.CatHiburan
import com.example.ui.theme.CatHunian
import com.example.ui.theme.CatKesehatan
import com.example.ui.theme.CatLainnya
import com.example.ui.theme.CatMakanan
import com.example.ui.theme.CatPendidikan
import com.example.ui.theme.CatTagihan
import com.example.ui.theme.CatTransport
import com.example.ui.theme.TypeKebutuhan
import com.example.ui.theme.TypeKeinginan
import com.example.ui.theme.TypeWajib
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale

enum class ExpenseCategory(
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val color: Color,
    val defaultType: SpendingType
) {
    MAKANAN("Makanan & Minuman", "Makanan", Icons.Rounded.Restaurant, CatMakanan, SpendingType.KEBUTUHAN),
    TRANSPORT("Transportasi", "Transport", Icons.Rounded.DirectionsCar, CatTransport, SpendingType.KEBUTUHAN),
    BELANJA("Belanja Kebutuhan", "Belanja", Icons.Rounded.ShoppingBag, CatBelanja, SpendingType.KEBUTUHAN),
    TAGIHAN("Tagihan & Utilitas", "Tagihan", Icons.Rounded.ReceiptLong, CatTagihan, SpendingType.WAJIB),
    HUNIAN("Kos / Sewa / Rumah", "Hunian", Icons.Rounded.Home, CatHunian, SpendingType.WAJIB),
    KESEHATAN("Kesehatan", "Kesehatan", Icons.Rounded.Favorite, CatKesehatan, SpendingType.KEBUTUHAN),
    HIBURAN("Hiburan & Nongkrong", "Hiburan", Icons.Rounded.LocalCafe, CatHiburan, SpendingType.KEINGINAN),
    PENDIDIKAN("Pendidikan & Kerja", "Pendidikan", Icons.Rounded.School, CatPendidikan, SpendingType.KEBUTUHAN),
    CICILAN("Cicilan & Kewajiban", "Cicilan", Icons.Rounded.CreditCard, CatCicilan, SpendingType.WAJIB),
    LAINNYA("Lain-lain", "Lainnya", Icons.Rounded.Category, CatLainnya, SpendingType.KEINGINAN);

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: LAINNYA
    }
}

enum class SpendingType(val label: String, val description: String, val color: Color) {
    KEBUTUHAN("Kebutuhan", "Pengeluaran pokok sehari-hari", TypeKebutuhan),
    WAJIB("Tetap / Wajib", "Tagihan rutin, hunian, atau cicilan", TypeWajib),
    KEINGINAN("Keinginan", "Hiburan, gaya hidup, & sekunder", TypeKeinginan);

    companion object {
        fun fromRaw(raw: String?): SpendingType =
            entries.firstOrNull { it.name == raw } ?: KEBUTUHAN
    }
}

enum class PaymentMethod(val label: String, val icon: ImageVector) {
    TUNAI("Tunai", Icons.Rounded.Payments),
    EWALLET("E-Wallet / QRIS", Icons.Rounded.QrCode2),
    DEBIT("Kartu Debit", Icons.Rounded.Wallet),
    TRANSFER("Transfer Bank", Icons.Rounded.AccountBalance),
    KREDIT("Kartu Kredit", Icons.Rounded.CreditCard);

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: TUNAI
    }
}

enum class IncomeCategory(
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val color: Color
) {
    GAJI("Gaji Utama", "Gaji", Icons.Rounded.AccountBalanceWallet, Color(0xFF1E6F50)),
    BONUS("Bonus & THR", "Bonus", Icons.Rounded.Savings, Color(0xFF2E8B67)),
    FREELANCE("Freelance / Sampingan", "Freelance", Icons.Rounded.LaptopMac, Color(0xFF2E6F8E)),
    BISNIS("Usaha / Bisnis", "Bisnis", Icons.Rounded.Storefront, Color(0xFF0F5A45)),
    INVESTASI("Dividen / Investasi", "Investasi", Icons.Rounded.TrendingUp, Color(0xFFC58B2A)),
    HADIAH("Hadiah & Lainnya", "Hadiah", Icons.Rounded.CardGiftcard, Color(0xFF5D5F9E));

    companion object {
        fun fromRaw(raw: String?): IncomeCategory =
            entries.firstOrNull { it.name == raw } ?: HADIAH
    }
}

@Keep
@IgnoreExtraProperties
data class IncomeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val category: String = IncomeCategory.GAJI.name,
    val paymentMethod: String = PaymentMethod.TRANSFER.name,
    val dateKey: String = todayDateKey(),
    val yearMonth: String = currentYearMonth().key,
    val year: Int = currentYearMonth().year,
    val month: Int = currentYearMonth().month,
    val dayOfMonth: Int = todayDayOfMonth(),
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): IncomeCategory = IncomeCategory.fromRaw(category)
    fun paymentMethodEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
    val userId: String = "",
    val startYear: Int = currentYearMonth().year,
    val startMonth: Int = currentYearMonth().month,
    val defaultMonthlyBudget: Long = 5_000_000L,
    val cycleStartDay: Int = 1,
    val categoryBudgets: Map<String, Long> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val category: String = ExpenseCategory.MAKANAN.name,
    val spendingType: String = SpendingType.KEBUTUHAN.name,
    val paymentMethod: String = PaymentMethod.TUNAI.name,
    val dateKey: String = todayDateKey(),
    val yearMonth: String = currentYearMonth().key,
    val year: Int = currentYearMonth().year,
    val month: Int = currentYearMonth().month,
    val dayOfMonth: Int = todayDayOfMonth(),
    val note: String? = null,
    val recurringId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ExpenseCategory = ExpenseCategory.fromRaw(category)
    fun spendingTypeEnum(): SpendingType = SpendingType.fromRaw(spendingType)
    fun paymentMethodEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
}

@Keep
@IgnoreExtraProperties
data class MonthlyPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val yearMonth: String = "",
    val budgetOverride: Long? = null,
    val reflectionNote: String? = null,
    val focusGoal: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecurringExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val category: String = ExpenseCategory.TAGIHAN.name,
    val spendingType: String = SpendingType.WAJIB.name,
    val paymentMethod: String = PaymentMethod.TRANSFER.name,
    val dueDay: Int = 1,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ExpenseCategory = ExpenseCategory.fromRaw(category)
    fun spendingTypeEnum(): SpendingType = SpendingType.fromRaw(spendingType)
    fun paymentMethodEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
}

enum class SavingsCategory(
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val color: Color
) {
    DARURAT("Dana Darurat", "Darurat", Icons.Rounded.Shield, Color(0xFF1E6F50)),
    LIBURAN("Liburan & Jalan", "Liburan", Icons.Rounded.Flight, Color(0xFF2E6F8E)),
    PENDIDIKAN("Pendidikan", "Pendidikan", Icons.Rounded.School, Color(0xFF5D5F9E)),
    GADGET("Gadget & Elektronik", "Gadget", Icons.Rounded.LaptopMac, Color(0xFF455A64)),
    KENDARAAN("Kendaraan", "Kendaraan", Icons.Rounded.DirectionsCar, Color(0xFFC58B2A)),
    RUMAH("Rumah & Properti", "Rumah", Icons.Rounded.Home, Color(0xFFB35C3E)),
    INVESTASI("Modal / Investasi", "Investasi", Icons.Rounded.TrendingUp, Color(0xFF0F5A45)),
    LAINNYA("Target Lainnya", "Lainnya", Icons.Rounded.Savings, Color(0xFF6B705C));

    companion object {
        fun fromRaw(raw: String?): SavingsCategory =
            entries.firstOrNull { it.name == raw } ?: LAINNYA
    }
}

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmount: Long = 0L,
    val currentAmount: Long = 0L,
    val targetDateKey: String? = null,
    val category: String = SavingsCategory.DARURAT.name,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): SavingsCategory = SavingsCategory.fromRaw(category)

    val progress: Float
        get() = if (targetAmount <= 0L) 0f else (currentAmount.toFloat() / targetAmount.toFloat()).coerceIn(0f, 1f)

    val remainingAmount: Long
        get() = (targetAmount - currentAmount).coerceAtLeast(0L)

    val isCompleted: Boolean
        get() = targetAmount > 0L && currentAmount >= targetAmount

    /**
     * Suggested monthly deposit based on months remaining until [targetDateKey].
     * Uses java.util.Calendar to stay compatible with minSdk 24 without desugaring.
     */
    fun recommendedMonthlyDeposit(): Pair<Int, Long>? {
        val raw = targetDateKey ?: return null
        if (isCompleted) return null
        val parts = raw.split("-")
        if (parts.size != 3) return null
        val targetY = parts[0].toIntOrNull() ?: return null
        val targetM = parts[1].toIntOrNull() ?: return null
        val now = Calendar.getInstance()
        val monthsLeft = ((targetY - now.get(Calendar.YEAR)) * 12) + (targetM - (now.get(Calendar.MONTH) + 1))
        val effectiveMonths = monthsLeft.coerceAtLeast(1)
        val perMonth = (remainingAmount + effectiveMonths - 1) / effectiveMonths
        return effectiveMonths to perMonth
    }
}

data class CycleDay(
    val dateKey: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val dayOfWeekOffset: Int // Monday = 0 .. Sunday = 6
)

data class YearMonthKey(val year: Int, val month: Int) : Comparable<YearMonthKey> {
    val key: String
        get() = String.format(Locale.US, "%04d-%02d", year, month)

    fun plusMonths(offset: Int): YearMonthKey {
        val totalMonths = (year * 12) + (month - 1) + offset
        val newYear = totalMonths / 12
        val newMonth = (totalMonths % 12) + 1
        return YearMonthKey(newYear, newMonth)
    }

    fun daysInMonth(): Int {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun toDateKey(day: Int): String {
        val clampedDay = day.coerceIn(1, daysInMonth())
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, clampedDay)
    }

    /**
     * Returns inclusive (startDateKey, endDateKey) for this monthly cycle.
     * - cycleStartDay == 1 -> e.g. 2026-02-01..2026-02-28
     * - cycleStartDay == 25 -> e.g. 2026-01-25..2026-02-24 (no overlap with adjacent months)
     */
    fun cycleDateRange(cycleStartDay: Int): Pair<String, String> {
        val startDay = cycleStartDay.coerceIn(1, 28)
        if (startDay == 1) {
            return toDateKey(1) to toDateKey(daysInMonth())
        }
        val prev = plusMonths(-1)
        val startKey = prev.toDateKey(startDay)
        val endKey = toDateKey(startDay - 1)
        return startKey to endKey
    }

    /**
     * Returns every calendar date in this cycle in chronological order, aligned with weekday offsets.
     */
    fun cycleDays(cycleStartDay: Int): List<CycleDay> {
        val startDay = cycleStartDay.coerceIn(1, 28)
        val result = mutableListOf<CycleDay>()
        val cal = Calendar.getInstance()
        if (startDay == 1) {
            val total = daysInMonth()
            for (d in 1..total) {
                cal.set(year, month - 1, d)
                val offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
                result.add(CycleDay(toDateKey(d), year, month, d, offset))
            }
        } else {
            val prev = plusMonths(-1)
            val prevMax = prev.daysInMonth()
            for (d in startDay..prevMax) {
                cal.set(prev.year, prev.month - 1, d)
                val offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
                result.add(CycleDay(prev.toDateKey(d), prev.year, prev.month, d, offset))
            }
            val endDay = (startDay - 1).coerceAtMost(daysInMonth())
            for (d in 1..endDay) {
                cal.set(year, month - 1, d)
                val offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
                result.add(CycleDay(toDateKey(d), year, month, d, offset))
            }
        }
        return result
    }

    override fun compareTo(other: YearMonthKey): Int {
        return if (year != other.year) year.compareTo(other.year) else month.compareTo(other.month)
    }

    companion object {
        fun fromKey(key: String): YearMonthKey? {
            val parts = key.split("-")
            if (parts.size != 2) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            if (m !in 1..12) return null
            return YearMonthKey(y, m)
        }

        fun twelveMonthsFrom(startYear: Int, startMonth: Int): List<YearMonthKey> {
            val start = YearMonthKey(startYear, startMonth.coerceIn(1, 12))
            return (0 until 12).map { start.plusMonths(it) }
        }
    }
}

fun cycleKeyForDate(year: Int, month: Int, dayOfMonth: Int, cycleStartDay: Int): YearMonthKey {
    val startDay = cycleStartDay.coerceIn(1, 28)
    val base = YearMonthKey(year, month)
    return if (startDay > 1 && dayOfMonth >= startDay) base.plusMonths(1) else base
}

fun cycleKeyForDateKey(dateKey: String, cycleStartDay: Int): YearMonthKey? {
    val parts = dateKey.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    return cycleKeyForDate(y, m, d, cycleStartDay)
}

fun currentYearMonth(): YearMonthKey {
    val cal = Calendar.getInstance()
    return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun currentCycleYearMonth(cycleStartDay: Int): YearMonthKey {
    val cal = Calendar.getInstance()
    return cycleKeyForDate(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
        cycleStartDay
    )
}

fun todayDayOfMonth(): Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

fun todayDateKey(): String {
    val cal = Calendar.getInstance()
    return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}

fun dateKeyFromMillis(millis: Long): Triple<Int, Int, Int> {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    return Triple(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}

fun millisFromDateKey(dateKey: String): Long {
    val parts = dateKey.split("-")
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 12)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    if (parts.size == 3) {
        val y = parts[0].toIntOrNull()
        val m = parts[1].toIntOrNull()
        val d = parts[2].toIntOrNull()
        if (y != null && m != null && d != null) {
            cal.set(Calendar.YEAR, y)
            cal.set(Calendar.MONTH, m - 1)
            cal.set(Calendar.DAY_OF_MONTH, d)
        }
    }
    return cal.timeInMillis
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
