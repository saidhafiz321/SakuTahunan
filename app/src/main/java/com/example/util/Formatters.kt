package com.example.util

import com.example.data.YearMonthKey
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val indonesiaLocale = Locale.forLanguageTag("id-ID")

    private val monthNamesFull = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    private val monthNamesShort = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    private val dayNames = arrayOf(
        "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"
    )

    fun rupiah(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(indonesiaLocale)
        formatter.maximumFractionDigits = 0
        val prefix = if (amount < 0) "-Rp " else "Rp "
        return prefix + formatter.format(abs(amount))
    }

    fun rupiahCompact(amount: Long): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000L -> {
                val num = absVal / 1_000_000_000.0
                String.format(indonesiaLocale, "%sRp %.1f M", sign, num).replace(",0 ", " ")
            }
            absVal >= 1_000_000L -> {
                val num = absVal / 1_000_000.0
                String.format(indonesiaLocale, "%sRp %.1f jt", sign, num).replace(",0 ", " ")
            }
            absVal >= 1_000L -> {
                val num = absVal / 1_000L
                "${sign}Rp ${num}rb"
            }
            else -> "${sign}Rp $absVal"
        }
    }

    fun monthLabel(month: Int): String = monthNamesFull.getOrElse(month - 1) { "Bulan" }

    fun monthShort(month: Int): String = monthNamesShort.getOrElse(month - 1) { "-" }

    fun yearMonthLabel(ym: YearMonthKey): String = "${monthLabel(ym.month)} ${ym.year}"

    fun yearMonthShort(ym: YearMonthKey): String = "${monthShort(ym.month)} '${ym.year % 100}"

    fun periodRangeLabel(months: List<YearMonthKey>): String {
        if (months.isEmpty()) return ""
        val first = months.first()
        val last = months.last()
        return "${monthShort(first.month)} ${first.year} – ${monthShort(last.month)} ${last.year}"
    }

    fun cycleRangeLabel(ym: YearMonthKey, cycleStartDay: Int): String {
        val startDay = cycleStartDay.coerceIn(1, 28)
        if (startDay == 1) {
            return "1–${ym.daysInMonth()} ${monthShort(ym.month)} ${ym.year}"
        }
        val prev = ym.plusMonths(-1)
        val startD = startDay.coerceAtMost(prev.daysInMonth())
        val endD = (startDay - 1).coerceAtMost(ym.daysInMonth())
        return if (prev.year == ym.year) {
            "$startD ${monthShort(prev.month)} – $endD ${monthShort(ym.month)} ${ym.year}"
        } else {
            "$startD ${monthShort(prev.month)} ${prev.year} – $endD ${monthShort(ym.month)} ${ym.year}"
        }
    }

    fun cyclePeriodRangeLabel(months: List<YearMonthKey>, cycleStartDay: Int): String {
        if (months.isEmpty()) return ""
        val startDay = cycleStartDay.coerceIn(1, 28)
        if (startDay == 1) return periodRangeLabel(months)
        val firstPrev = months.first().plusMonths(-1)
        val last = months.last()
        val startD = startDay.coerceAtMost(firstPrev.daysInMonth())
        val endD = (startDay - 1).coerceAtMost(last.daysInMonth())
        return "$startD ${monthShort(firstPrev.month)} ${firstPrev.year} – $endD ${monthShort(last.month)} ${last.year}"
    }

    fun formatDateDisplay(dateKey: String): String {
        val parts = dateKey.split("-")
        if (parts.size != 3) return dateKey
        val y = parts[0].toIntOrNull() ?: return dateKey
        val m = parts[1].toIntOrNull() ?: return dateKey
        val d = parts[2].toIntOrNull() ?: return dateKey
        return "$d ${monthShort(m)} $y"
    }

    fun formatDateGroupHeader(dateKey: String): String {
        val parts = dateKey.split("-")
        if (parts.size != 3) return dateKey
        val y = parts[0].toIntOrNull() ?: return dateKey
        val m = parts[1].toIntOrNull() ?: return dateKey
        val d = parts[2].toIntOrNull() ?: return dateKey
        val cal = Calendar.getInstance()
        cal.set(y, m - 1, d)
        val dayName = dayNames.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
        return "$dayName, $d ${monthLabel(m)} $y"
    }

    fun formatPercent(fraction: Float): String {
        val pct = (fraction * 100f).toInt()
        return "$pct%"
    }

    fun formatInputGrouping(digitsOnly: String): String {
        val value = digitsOnly.toLongOrNull() ?: return ""
        val formatter = NumberFormat.getNumberInstance(indonesiaLocale)
        formatter.maximumFractionDigits = 0
        return formatter.format(value)
    }

    fun parseAmountDigits(text: String): Long {
        val digits = text.filter { it.isDigit() }
        return digits.toLongOrNull() ?: 0L
    }
}
