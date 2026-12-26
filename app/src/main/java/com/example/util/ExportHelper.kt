package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.ExpenseRecord
import com.example.data.IncomeRecord
import com.example.data.YearMonthKey
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

object ExportHelper {

    fun buildCsvContent(
        expenses: List<ExpenseRecord>,
        incomes: List<IncomeRecord>
    ): String {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel opens Indonesian characters cleanly
        sb.append('\uFEFF')
        sb.appendLine("Tanggal,Jenis,Judul,Kategori,Sifat,Metode Pembayaran,Nominal (Rp),Catatan")

        data class Row(val dateKey: String, val line: String)
        val rows = mutableListOf<Row>()

        expenses.forEach { e ->
            rows += Row(
                e.dateKey,
                listOf(
                    e.dateKey,
                    "Pengeluaran",
                    csvEscape(e.title),
                    csvEscape(e.categoryEnum().label),
                    csvEscape(e.spendingTypeEnum().label),
                    csvEscape(e.paymentMethodEnum().label),
                    (-e.amount).toString(),
                    csvEscape(e.note ?: "")
                ).joinToString(",")
            )
        }

        incomes.forEach { i ->
            rows += Row(
                i.dateKey,
                listOf(
                    i.dateKey,
                    "Pemasukan",
                    csvEscape(i.title),
                    csvEscape(i.categoryEnum().label),
                    "Pendapatan",
                    csvEscape(i.paymentMethodEnum().label),
                    i.amount.toString(),
                    csvEscape(i.note ?: "")
                ).joinToString(",")
            )
        }

        rows.sortedByDescending { it.dateKey }.forEach { sb.appendLine(it.line) }
        return sb.toString()
    }

    fun writeTextToUri(context: Context, uri: Uri, content: String): Result<Unit> = try {
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Tidak dapat membuka berkas tujuan.")
        stream.use { out ->
            OutputStreamWriter(out, StandardCharsets.UTF_8).use { writer ->
                writer.write(content)
                writer.flush()
            }
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun buildMonthlySummaryText(eval: MonthlyEvaluation): String = buildString {
        appendLine("RINGKASAN SAKUTAHUN — ${Formatters.yearMonthLabel(eval.yearMonth).uppercase()}")
        appendLine("Siklus          : ${eval.cycleRangeLabel}")
        appendLine("--------------------------------")
        appendLine("Status Evaluasi : ${eval.status.label}")
        appendLine("Total Pemasukan : ${Formatters.rupiah(eval.totalIncome)}")
        appendLine("Total Pengeluaran: ${Formatters.rupiah(eval.totalSpent)} / Target ${Formatters.rupiah(eval.budget)}")
        appendLine("Saldo Bersih    : ${Formatters.rupiah(eval.netCashflow)}")
        eval.savingsRate?.let { rate ->
            appendLine("Rasio Tabungan  : ${Formatters.formatPercent(rate)}")
        }
        appendLine()
        if (eval.categoryBreakdowns.isNotEmpty()) {
            appendLine("Pos Pengeluaran Terbesar:")
            eval.categoryBreakdowns.take(5).forEachIndexed { idx, cat ->
                appendLine("${idx + 1}. ${cat.category.label}: ${Formatters.rupiah(cat.amount)} (${Formatters.formatPercent(cat.share)})")
            }
            appendLine()
        }
        appendLine("Catatan: ${eval.insightHeadline}")
        appendLine(eval.insightSummary)
    }

    fun buildAnnualSummaryText(annual: AnnualEvaluation): String = buildString {
        appendLine("REKAP 1 TAHUN SAKUTAHUN")
        appendLine("Periode: ${Formatters.cyclePeriodRangeLabel(annual.periodMonths, annual.cycleStartDay)}")
        appendLine("--------------------------------")
        appendLine("Total Pemasukan  : ${Formatters.rupiah(annual.totalIncome)}")
        appendLine("Total Pengeluaran: ${Formatters.rupiah(annual.totalSpent)}")
        appendLine("Saldo Bersih     : ${Formatters.rupiah(annual.netCashflow)}")
        annual.savingsRate?.let { rate ->
            appendLine("Rasio Tabungan   : ${Formatters.formatPercent(rate)}")
        }
        appendLine("Rata-rata/Bulan  : ${Formatters.rupiah(annual.averageMonthlySpent)}")
        annual.lowestMonth?.let { appendLine("Bulan Paling Hemat: ${Formatters.yearMonthLabel(it.yearMonth)} (${Formatters.rupiah(it.totalSpent)})") }
        annual.highestMonth?.let { appendLine("Bulan Tertinggi   : ${Formatters.yearMonthLabel(it.yearMonth)} (${Formatters.rupiah(it.totalSpent)})") }
        appendLine()
        appendLine("Rincian Per Bulan:")
        annual.monthlyItems.forEach { item ->
            appendLine("- ${Formatters.yearMonthShort(item.yearMonth)}: Keluar ${Formatters.rupiahCompact(item.totalSpent)} | Masuk ${Formatters.rupiahCompact(item.totalIncome)} (${item.status.label})")
        }
    }

    fun shareText(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Laporan"))
    }

    fun suggestedCsvName(ym: YearMonthKey?, allYear: Boolean): String =
        if (allYear || ym == null) "SakuTahun_Rekap_1Tahun.csv" else "SakuTahun_${ym.key}.csv"

    private fun csvEscape(raw: String): String {
        val clean = raw.replace("\"", "\"\"")
        return if (clean.contains(",") || clean.contains("\"") || clean.contains("\n")) "\"$clean\"" else clean
    }
}
