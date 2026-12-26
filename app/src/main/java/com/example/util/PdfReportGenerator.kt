package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.ExpenseRecord
import com.example.data.IncomeRecord
import com.example.data.MonthlyPlan
import com.example.data.SpendingType
import com.example.data.YearMonthKey
import com.example.data.todayDateKey
import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Generates editorial, print-ready A4 PDF financial reports using Android's native PdfDocument API.
 * Color palette mirrors the SakuTahun visual identity (Deep Emerald, Warm Gold, Ivory, Terracotta).
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 34f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)
    private const val FOOTER_Y = 816f
    private const val MAX_CONTENT_Y = 788f

    // SakuTahun editorial palette
    private val COLOR_EMERALD = Color.parseColor("#0F3D32")
    private val COLOR_EMERALD_MID = Color.parseColor("#1E6F50")
    private val COLOR_EMERALD_LIGHT = Color.parseColor("#E3F2EB")
    private val COLOR_GOLD = Color.parseColor("#C58B2A")
    private val COLOR_GOLD_SOFT = Color.parseColor("#FDF5E6")
    private val COLOR_TERRACOTTA = Color.parseColor("#B3261E")
    private val COLOR_TERRACOTTA_SOFT = Color.parseColor("#FBEAE9")
    private val COLOR_AMBER = Color.parseColor("#A66708")
    private val COLOR_AMBER_SOFT = Color.parseColor("#FDF1DC")
    private val COLOR_IVORY = Color.parseColor("#FAF8F4")
    private val COLOR_WHITE = Color.parseColor("#FFFFFF")
    private val COLOR_OUTLINE = Color.parseColor("#E3DED4")
    private val COLOR_INK = Color.parseColor("#18201D")
    private val COLOR_MUTED = Color.parseColor("#5E6B65")
    private val COLOR_NEUTRAL_BG = Color.parseColor("#EFECE6")

    private val sansRegular = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val sansMedium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

    fun suggestedPdfName(ym: YearMonthKey?, allYear: Boolean): String =
        if (allYear || ym == null) "SakuTahun_Rekap_1Tahun.pdf" else "SakuTahun_Laporan_${ym.key}.pdf"

    fun writeMonthlyPdfToUri(
        context: Context,
        uri: Uri,
        eval: MonthlyEvaluation,
        plan: MonthlyPlan?,
        expenses: List<ExpenseRecord>,
        incomes: List<IncomeRecord>
    ): Result<Unit> = runCatching {
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Tidak dapat membuka berkas tujuan PDF.")
        stream.use { out ->
            generateMonthlyPdf(out, eval, plan, expenses, incomes)
        }
    }

    fun writeAnnualPdfToUri(
        context: Context,
        uri: Uri,
        annual: AnnualEvaluation,
        expenses: List<ExpenseRecord>,
        incomes: List<IncomeRecord>
    ): Result<Unit> = runCatching {
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Tidak dapat membuka berkas tujuan PDF.")
        stream.use { out ->
            generateAnnualPdf(out, annual, expenses, incomes)
        }
    }

    private fun generateMonthlyPdf(
        output: OutputStream,
        eval: MonthlyEvaluation,
        plan: MonthlyPlan?,
        expenses: List<ExpenseRecord>,
        incomes: List<IncomeRecord>
    ) {
        val doc = PdfDocument()
        val printedDate = Formatters.formatDateDisplay(todayDateKey())
        var pageIndex = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex).create())
        var c = page.canvas
        drawPageBackground(c)

        val statusColors = statusPalette(eval.status)

        // Hero Header
        var y = drawHeroBanner(
            canvas = c,
            eyebrow = "LAPORAN KEUANGAN BULANAN",
            title = Formatters.yearMonthLabel(eval.yearMonth),
            subtitle = "Siklus ${eval.cycleRangeLabel}  •  ${eval.transactionCount} keluar, ${eval.incomeCount} masuk",
            badgeText = eval.status.label,
            badgeTextColor = statusColors.first,
            badgeBgColor = statusColors.second,
            printedDate = printedDate
        )

        // 4 KPI Cards
        y = drawKpiRow(
            canvas = c,
            y = y,
            cards = listOf(
                KpiCardData(
                    label = "Total Pemasukan",
                    value = Formatters.rupiahCompact(eval.totalIncome),
                    sub = "${eval.incomeCount} transaksi",
                    accent = COLOR_EMERALD_MID,
                    valueColor = COLOR_EMERALD_MID
                ),
                KpiCardData(
                    label = "Total Pengeluaran",
                    value = Formatters.rupiahCompact(eval.totalSpent),
                    sub = "Target ${Formatters.rupiahCompact(eval.budget)}",
                    accent = COLOR_TERRACOTTA,
                    valueColor = COLOR_INK
                ),
                KpiCardData(
                    label = if (eval.netCashflow >= 0L) "Saldo Bersih (Surplus)" else "Saldo Bersih (Defisit)",
                    value = (if (eval.netCashflow > 0L) "+" else "") + Formatters.rupiahCompact(eval.netCashflow),
                    sub = eval.savingsRate?.let { "Rasio tabungan ${Formatters.formatPercent(it)}" } ?: "Belum ada pemasukan",
                    accent = if (eval.netCashflow >= 0L) COLOR_EMERALD_MID else COLOR_TERRACOTTA,
                    valueColor = if (eval.netCashflow >= 0L) COLOR_EMERALD_MID else COLOR_TERRACOTTA
                ),
                KpiCardData(
                    label = if (eval.remaining >= 0L) "Sisa Target" else "Melebihi Target",
                    value = Formatters.rupiahCompact(abs(eval.remaining)),
                    sub = "${Formatters.formatPercent(eval.budgetRatio)} dari anggaran",
                    accent = if (eval.remaining >= 0L) COLOR_GOLD else COLOR_TERRACOTTA,
                    valueColor = if (eval.remaining >= 0L) COLOR_EMERALD else COLOR_TERRACOTTA
                )
            )
        )

        // Budget progress bar strip
        y = drawBudgetProgressStrip(
            canvas = c,
            y = y,
            spent = eval.totalSpent,
            budget = eval.budget,
            ratio = eval.budgetRatio,
            accent = if (eval.remaining >= 0L) COLOR_EMERALD_MID else COLOR_TERRACOTTA
        )

        // Insight & reflection box
        y = drawInsightBox(
            canvas = c,
            y = y,
            headline = eval.insightHeadline,
            summary = eval.insightSummary,
            reflectionNote = plan?.reflectionNote?.takeIf { it.isNotBlank() },
            focusGoal = plan?.focusGoal?.takeIf { it.isNotBlank() }
        )

        // Visual Charts Row (Donut + Weekly Bars)
        if (eval.categoryBreakdowns.isNotEmpty() || eval.weeklyBuckets.any { it.amount > 0L }) {
            y = drawMonthlyChartsRow(canvas = c, y = y, eval = eval)
        }

        // Category breakdown table
        if (eval.categoryBreakdowns.isNotEmpty()) {
            if (y + 150f > MAX_CONTENT_Y) {
                drawFooter(c, pageIndex, printedDate)
                doc.finishPage(page)
                pageIndex++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex).create())
                c = page.canvas
                drawPageBackground(c)
                y = drawContinuationHeader(c, "Ringkasan Kategori — ${Formatters.yearMonthLabel(eval.yearMonth)}", printedDate)
            }
            val res = drawCategoryBreakdownTable(
                doc = doc,
                initialCanvas = c,
                initialPage = page,
                initialPageIndex = pageIndex,
                startY = y,
                title = "Rincian Pengeluaran per Kategori",
                categories = eval.categoryBreakdowns,
                showBudgetCap = true,
                printedDate = printedDate
            )
            c = res.canvas
            page = res.page
            pageIndex = res.pageIndex
            y = res.nextY
        }

        // Spending type breakdown strip (Kebutuhan / Wajib / Keinginan)
        if (eval.typeBreakdowns.any { it.amount > 0L }) {
            if (y + 92f > MAX_CONTENT_Y) {
                drawFooter(c, pageIndex, printedDate)
                doc.finishPage(page)
                pageIndex++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex).create())
                c = page.canvas
                drawPageBackground(c)
                y = drawContinuationHeader(c, "Evaluasi Bulanan — ${Formatters.yearMonthLabel(eval.yearMonth)}", printedDate)
            }
            y = drawSpendingTypeStrip(c, y, eval.typeBreakdowns)
        }

        // Paginated Transactions Ledger
        val ledgerRows = buildLedgerRows(expenses, incomes)
        if (ledgerRows.isNotEmpty()) {
            val res = drawLedgerPages(
                doc = doc,
                currentCanvas = c,
                currentPage = page,
                currentPageIndex = pageIndex,
                currentY = y,
                sectionTitle = "Rincian Transaksi — ${Formatters.yearMonthLabel(eval.yearMonth)}",
                rows = ledgerRows,
                printedDate = printedDate,
                forceNewPage = y > 540f
            )
            c = res.canvas
            page = res.page
            pageIndex = res.pageIndex
        }

        drawFooter(c, pageIndex, printedDate)
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    private fun generateAnnualPdf(
        output: OutputStream,
        annual: AnnualEvaluation,
        expenses: List<ExpenseRecord>,
        incomes: List<IncomeRecord>
    ) {
        val doc = PdfDocument()
        val printedDate = Formatters.formatDateDisplay(todayDateKey())
        val periodLabel = Formatters.cyclePeriodRangeLabel(annual.periodMonths, annual.cycleStartDay)
        var pageIndex = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex).create())
        var c = page.canvas
        drawPageBackground(c)

        val isOver = annual.remainingAnnual < 0L
        var y = drawHeroBanner(
            canvas = c,
            eyebrow = "REKAP KEUANGAN 1 TAHUN",
            title = periodLabel,
            subtitle = "${annual.activeMonthCount} bulan aktif  •  ${annual.totalTransactions} pengeluaran tercatat  •  Mulai tgl ${annual.cycleStartDay}",
            badgeText = if (isOver) "Melebihi Kuota" else "Terkendali",
            badgeTextColor = if (isOver) COLOR_TERRACOTTA else COLOR_EMERALD_MID,
            badgeBgColor = if (isOver) COLOR_TERRACOTTA_SOFT else COLOR_EMERALD_LIGHT,
            printedDate = printedDate
        )

        y = drawKpiRow(
            canvas = c,
            y = y,
            cards = listOf(
                KpiCardData(
                    label = "Total Pemasukan",
                    value = Formatters.rupiahCompact(annual.totalIncome),
                    sub = "${incomes.size} transaksi",
                    accent = COLOR_EMERALD_MID,
                    valueColor = COLOR_EMERALD_MID
                ),
                KpiCardData(
                    label = "Total Pengeluaran",
                    value = Formatters.rupiahCompact(annual.totalSpent),
                    sub = "Kuota ${Formatters.rupiahCompact(annual.totalBudget)}",
                    accent = COLOR_TERRACOTTA,
                    valueColor = COLOR_INK
                ),
                KpiCardData(
                    label = if (annual.netCashflow >= 0L) "Saldo Bersih 1 Tahun" else "Defisit 1 Tahun",
                    value = (if (annual.netCashflow > 0L) "+" else "") + Formatters.rupiahCompact(annual.netCashflow),
                    sub = annual.savingsRate?.let { "Tabungan ${Formatters.formatPercent(it)}" } ?: "Belum ada pemasukan",
                    accent = if (annual.netCashflow >= 0L) COLOR_EMERALD_MID else COLOR_TERRACOTTA,
                    valueColor = if (annual.netCashflow >= 0L) COLOR_EMERALD_MID else COLOR_TERRACOTTA
                ),
                KpiCardData(
                    label = "Rata-rata / Bulan",
                    value = Formatters.rupiahCompact(annual.averageMonthlySpent),
                    sub = "${annual.overBudgetMonthCount} bulan lewat target",
                    accent = COLOR_GOLD,
                    valueColor = COLOR_EMERALD
                )
            )
        )

        // 12-Month dual bar chart (Income vs Expense)
        y = drawAnnualTrendChart(canvas = c, y = y, annual = annual)

        // Highlight mini row
        y = drawAnnualHighlightsRow(canvas = c, y = y, annual = annual)

        // 12-Month Summary Table
        y = drawAnnualMonthlyTable(canvas = c, y = y, items = annual.monthlyItems)

        // Page 2+: Annual Category Distribution + Transactions Ledger
        if (annual.categoryBreakdowns.isNotEmpty()) {
            drawFooter(c, pageIndex, printedDate)
            doc.finishPage(page)
            pageIndex++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex).create())
            c = page.canvas
            drawPageBackground(c)
            y = drawContinuationHeader(c, "Distribusi Kategori 1 Tahun — $periodLabel", printedDate)

            // Donut + top summary row
            y = drawAnnualCategoryDonutCard(c, y, annual)

            val catRes = drawCategoryBreakdownTable(
                doc = doc,
                initialCanvas = c,
                initialPage = page,
                initialPageIndex = pageIndex,
                startY = y,
                title = "Rincian Kategori Setahun",
                categories = annual.categoryBreakdowns,
                showBudgetCap = false,
                printedDate = printedDate
            )
            c = catRes.canvas
            page = catRes.page
            pageIndex = catRes.pageIndex
            y = catRes.nextY

            if (annual.typeBreakdowns.any { it.amount > 0L } && y + 92f <= MAX_CONTENT_Y) {
                y = drawSpendingTypeStrip(c, y, annual.typeBreakdowns)
            }
        }

        val ledgerRows = buildLedgerRows(expenses, incomes)
        if (ledgerRows.isNotEmpty()) {
            val res = drawLedgerPages(
                doc = doc,
                currentCanvas = c,
                currentPage = page,
                currentPageIndex = pageIndex,
                currentY = y,
                sectionTitle = "Lampiran Rincian Transaksi 1 Tahun",
                rows = ledgerRows,
                printedDate = printedDate,
                forceNewPage = true
            )
            c = res.canvas
            page = res.page
            pageIndex = res.pageIndex
        }

        drawFooter(c, pageIndex, printedDate)
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    // -------------------------------------------------------------------------
    // Drawing Building Blocks
    // -------------------------------------------------------------------------

    private data class PageCursor(
        val canvas: Canvas,
        val page: PdfDocument.Page,
        val pageIndex: Int,
        val nextY: Float
    )

    private data class KpiCardData(
        val label: String,
        val value: String,
        val sub: String,
        val accent: Int,
        val valueColor: Int
    )

    private data class LedgerRow(
        val dateKey: String,
        val isIncome: Boolean,
        val title: String,
        val category: String,
        val method: String,
        val amount: Long
    )

    private fun drawPageBackground(canvas: Canvas) {
        val bg = Paint().apply { color = COLOR_WHITE }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bg)
    }

    private fun drawHeroBanner(
        canvas: Canvas,
        eyebrow: String,
        title: String,
        subtitle: String,
        badgeText: String,
        badgeTextColor: Int,
        badgeBgColor: Int,
        printedDate: String
    ): Float {
        val top = 26f
        val height = 104f
        val rect = RectF(MARGIN_X, top, PAGE_WIDTH - MARGIN_X, top + height)

        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_EMERALD }
        canvas.drawRoundRect(rect, 14f, 14f, bannerPaint)

        // Decorative subtle translucent circles on right
        val decoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(24, 255, 255, 255)
        }
        canvas.save()
        canvas.clipRect(rect)
        canvas.drawCircle(PAGE_WIDTH - MARGIN_X - 24f, top + 18f, 68f, decoPaint)
        canvas.drawCircle(PAGE_WIDTH - MARGIN_X - 92f, top + height + 10f, 44f, decoPaint)
        canvas.restore()

        // Gold accent stripe along bottom edge of banner
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GOLD }
        canvas.drawRoundRect(
            RectF(MARGIN_X + 18f, top + height - 4f, MARGIN_X + 116f, top + height),
            2f, 2f, stripePaint
        )

        // Brand mark
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 10f
            color = Color.parseColor("#E6C27A")
            letterSpacing = 0.08f
        }
        canvas.drawText("SAKUTAHUN  •  $eyebrow", MARGIN_X + 20f, top + 28f, brandPaint)

        // Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = if (title.length > 22) 17f else 22f
            color = COLOR_WHITE
        }
        canvas.drawText(ellipsize(title, titlePaint, CONTENT_WIDTH - 165f), MARGIN_X + 20f, top + 58f, titlePaint)

        // Subtitle
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 9.5f
            color = Color.argb(215, 255, 255, 255)
        }
        canvas.drawText(ellipsize(subtitle, subPaint, CONTENT_WIDTH - 165f), MARGIN_X + 20f, top + 78f, subPaint)

        // Status pill badge on top right
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 9f
            color = badgeTextColor
        }
        val pillTextW = badgeTextPaint.measureText(badgeText)
        val pillW = pillTextW + 20f
        val pillH = 22f
        val pillLeft = PAGE_WIDTH - MARGIN_X - 20f - pillW
        val pillTop = top + 26f
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBgColor }
        canvas.drawRoundRect(RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH), 11f, 11f, pillBgPaint)
        canvas.drawText(badgeText, pillLeft + 10f, pillTop + 14.5f, badgeTextPaint)

        // Print date right aligned below badge
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 8f
            color = Color.argb(180, 255, 255, 255)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Dicetak: $printedDate", PAGE_WIDTH - MARGIN_X - 20f, top + 78f, datePaint)

        return top + height + 14f
    }

    private fun drawContinuationHeader(canvas: Canvas, title: String, printedDate: String): Float {
        val top = 26f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_EMERALD; strokeWidth = 2f }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 12.5f
            color = COLOR_EMERALD
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 8.5f
            color = COLOR_MUTED
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(ellipsize(title, titlePaint, CONTENT_WIDTH - 130f), MARGIN_X, top + 14f, titlePaint)
        canvas.drawText("SakuTahun • $printedDate", PAGE_WIDTH - MARGIN_X, top + 14f, rightPaint)
        canvas.drawLine(MARGIN_X, top + 22f, PAGE_WIDTH - MARGIN_X, top + 22f, linePaint)
        return top + 34f
    }

    private fun drawKpiRow(canvas: Canvas, y: Float, cards: List<KpiCardData>): Float {
        val gap = 8f
        val cardW = (CONTENT_WIDTH - gap * (cards.size - 1)) / cards.size
        val cardH = 68f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_IVORY }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_OUTLINE
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansMedium
            textSize = 7.8f
            color = COLOR_MUTED
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 12.5f
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 7.5f
            color = COLOR_MUTED
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        cards.forEachIndexed { idx, card ->
            val left = MARGIN_X + idx * (cardW + gap)
            val rect = RectF(left, y, left + cardW, y + cardH)
            canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
            canvas.drawRoundRect(rect, 10f, 10f, borderPaint)

            // Top thin accent bar
            accentPaint.color = card.accent
            canvas.drawRoundRect(RectF(left + 10f, y, left + cardW - 10f, y + 3f), 1.5f, 1.5f, accentPaint)

            canvas.drawText(ellipsize(card.label, labelPaint, cardW - 16f), left + 9f, y + 20f, labelPaint)
            valuePaint.color = card.valueColor
            canvas.drawText(ellipsize(card.value, valuePaint, cardW - 16f), left + 9f, y + 42f, valuePaint)
            canvas.drawText(ellipsize(card.sub, subPaint, cardW - 16f), left + 9f, y + 57f, subPaint)
        }
        return y + cardH + 12f
    }

    private fun drawBudgetProgressStrip(
        canvas: Canvas,
        y: Float,
        spent: Long,
        budget: Long,
        ratio: Float,
        accent: Int
    ): Float {
        val h = 34f
        val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + h)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_OUTLINE
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRoundRect(rect, 9f, 9f, bgPaint)
        canvas.drawRoundRect(rect, 9f, 9f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansMedium
            textSize = 8.2f
            color = COLOR_INK
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 8.2f
            color = accent
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            "Realisasi Anggaran: ${Formatters.rupiah(spent)} / ${Formatters.rupiah(budget)}",
            MARGIN_X + 12f,
            y + 14.5f,
            labelPaint
        )
        canvas.drawText(Formatters.formatPercent(ratio), PAGE_WIDTH - MARGIN_X - 12f, y + 14.5f, rightPaint)

        val barLeft = MARGIN_X + 12f
        val barRight = PAGE_WIDTH - MARGIN_X - 12f
        val barTop = y + 21f
        val barH = 6.5f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NEUTRAL_BG }
        canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + barH), 3.5f, 3.5f, trackPaint)

        val fillW = (barRight - barLeft) * ratio.coerceIn(0f, 1f)
        if (fillW > 2f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + fillW, barTop + barH), 3.5f, 3.5f, fillPaint)
        }
        return y + h + 12f
    }

    private fun drawInsightBox(
        canvas: Canvas,
        y: Float,
        headline: String,
        summary: String,
        reflectionNote: String?,
        focusGoal: String?
    ): Float {
        val textMaxW = CONTENT_WIDTH - 34f
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 8.6f
            color = COLOR_MUTED
        }
        val summaryLines = wrapText(summary, bodyPaint, textMaxW).take(3)
        val extraLines = mutableListOf<String>()
        if (focusGoal != null) extraLines += wrapText("Fokus berikutnya: $focusGoal", bodyPaint, textMaxW).take(2)
        if (reflectionNote != null) extraLines += wrapText("Catatan evaluasi: \"$reflectionNote\"", bodyPaint, textMaxW).take(2)

        val boxH = 32f + (summaryLines.size * 12f) + (if (extraLines.isNotEmpty()) 8f + extraLines.size * 11.5f else 0f) + 6f
        val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + boxH)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GOLD_SOFT }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECD6A8")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GOLD }
        canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
        canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
        canvas.drawRoundRect(RectF(MARGIN_X, y, MARGIN_X + 4.5f, y + boxH), 2.5f, 2.5f, accentPaint)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 9.5f
            color = COLOR_INK
        }
        canvas.drawText(ellipsize(headline, headPaint, textMaxW), MARGIN_X + 16f, y + 18f, headPaint)

        var ly = y + 32f
        summaryLines.forEach { line ->
            canvas.drawText(line, MARGIN_X + 16f, ly, bodyPaint)
            ly += 12f
        }
        if (extraLines.isNotEmpty()) {
            ly += 4f
            bodyPaint.typeface = sansMedium
            bodyPaint.color = COLOR_EMERALD
            extraLines.forEach { line ->
                canvas.drawText(line, MARGIN_X + 16f, ly, bodyPaint)
                ly += 11.5f
            }
        }
        return y + boxH + 14f
    }

    private fun drawMonthlyChartsRow(canvas: Canvas, y: Float, eval: MonthlyEvaluation): Float {
        val gap = 10f
        val halfW = (CONTENT_WIDTH - gap) / 2f
        val cardH = 166f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_OUTLINE
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val cardTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 9.8f
            color = COLOR_INK
        }

        // Left card: Donut Chart
        val leftRect = RectF(MARGIN_X, y, MARGIN_X + halfW, y + cardH)
        canvas.drawRoundRect(leftRect, 11f, 11f, bgPaint)
        canvas.drawRoundRect(leftRect, 11f, 11f, borderPaint)
        canvas.drawText("Komposisi Kategori", MARGIN_X + 14f, y + 20f, cardTitlePaint)

        if (eval.categoryBreakdowns.isNotEmpty()) {
            drawDonutWithLegend(
                canvas = canvas,
                centerX = MARGIN_X + 64f,
                centerY = y + 96f,
                radius = 40f,
                strokeWidth = 15f,
                centerLabelTop = "Total",
                centerLabelValue = Formatters.rupiahCompact(eval.totalSpent),
                breakdowns = eval.categoryBreakdowns.take(5),
                legendX = MARGIN_X + 122f,
                legendStartY = y + 52f,
                legendMaxW = halfW - 134f
            )
        } else {
            drawEmptyHint(canvas, leftRect, "Belum ada pengeluaran")
        }

        // Right card: Weekly Bar Chart
        val rightLeft = MARGIN_X + halfW + gap
        val rightRect = RectF(rightLeft, y, rightLeft + halfW, y + cardH)
        canvas.drawRoundRect(rightRect, 11f, 11f, bgPaint)
        canvas.drawRoundRect(rightRect, 11f, 11f, borderPaint)
        canvas.drawText("Pola Pengeluaran Mingguan", rightLeft + 14f, y + 20f, cardTitlePaint)

        val buckets = eval.weeklyBuckets
        val maxAmt = max(buckets.maxOfOrNull { it.amount } ?: 0L, 1L)
        if (buckets.any { it.amount > 0L }) {
            val chartLeft = rightLeft + 16f
            val chartRight = rightLeft + halfW - 16f
            val chartTop = y + 48f
            val chartBottom = y + cardH - 30f
            val chartH = chartBottom - chartTop

            // Baseline & mid gridline
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_OUTLINE
                strokeWidth = 0.7f
            }
            canvas.drawLine(chartLeft, chartBottom, chartRight, chartBottom, gridPaint)
            canvas.drawLine(chartLeft, chartTop + chartH / 2f, chartRight, chartTop + chartH / 2f, gridPaint)

            val slotW = (chartRight - chartLeft) / buckets.size
            val barW = min(slotW * 0.56f, 28f)
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansBold
                textSize = 7.2f
                color = COLOR_INK
                textAlign = Paint.Align.CENTER
            }
            val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansRegular
                textSize = 7.5f
                color = COLOR_MUTED
                textAlign = Paint.Align.CENTER
            }

            buckets.forEachIndexed { i, b ->
                val cx = chartLeft + slotW * i + slotW / 2f
                val frac = (b.amount.toFloat() / maxAmt.toFloat()).coerceIn(0f, 1f)
                val bH = if (b.amount > 0L) max(frac * chartH, 4f) else 0f
                val isPeak = b.amount == maxAmt && b.amount > 0L
                barPaint.color = if (isPeak) COLOR_GOLD else COLOR_EMERALD_MID
                if (bH > 0f) {
                    canvas.drawRoundRect(
                        RectF(cx - barW / 2f, chartBottom - bH, cx + barW / 2f, chartBottom),
                        4f, 4f, barPaint
                    )
                    canvas.drawText(shortCompact(b.amount), cx, chartBottom - bH - 4f, valPaint)
                }
                canvas.drawText(b.label.replace("Minggu ", "M"), cx, chartBottom + 13f, lblPaint)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansRegular
                textSize = 7.2f
                color = COLOR_MUTED
            }
            val peakInfo = eval.peakDateKey?.let {
                "Puncak: ${Formatters.formatDateDisplay(it)} (${Formatters.rupiahCompact(eval.peakDayAmount)})"
            } ?: ""
            if (peakInfo.isNotEmpty()) {
                canvas.drawText(ellipsize(peakInfo, subPaint, halfW - 28f), rightLeft + 14f, y + cardH - 6f, subPaint)
            }
        } else {
            drawEmptyHint(canvas, rightRect, "Belum ada data mingguan")
        }

        return y + cardH + 14f
    }

    private fun drawAnnualCategoryDonutCard(canvas: Canvas, y: Float, annual: AnnualEvaluation): Float {
        val cardH = 148f
        val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + cardH)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_IVORY }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_OUTLINE
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRoundRect(rect, 11f, 11f, bgPaint)
        canvas.drawRoundRect(rect, 11f, 11f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 10f
            color = COLOR_INK
        }
        canvas.drawText("Proporsi 6 Kategori Terbesar (1 Tahun)", MARGIN_X + 16f, y + 21f, titlePaint)

        drawDonutWithLegend(
            canvas = canvas,
            centerX = MARGIN_X + 86f,
            centerY = y + 84f,
            radius = 44f,
            strokeWidth = 17f,
            centerLabelTop = "Setahun",
            centerLabelValue = Formatters.rupiahCompact(annual.totalSpent),
            breakdowns = annual.categoryBreakdowns.take(6),
            legendX = MARGIN_X + 166f,
            legendStartY = y + 46f,
            legendMaxW = CONTENT_WIDTH - 186f
        )
        return y + cardH + 14f
    }

    private fun drawDonutWithLegend(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        strokeWidth: Float,
        centerLabelTop: String,
        centerLabelValue: String,
        breakdowns: List<CategoryBreakdown>,
        legendX: Float,
        legendStartY: Float,
        legendMaxW: Float
    ) {
        val arcRect = RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.BUTT
        }

        // Track ring
        arcPaint.color = COLOR_NEUTRAL_BG
        canvas.drawOval(arcRect, arcPaint)

        val totalDisplayed = breakdowns.sumOf { it.amount }.toFloat().coerceAtLeast(1f)
        val otherShare = (1f - breakdowns.sumOf { it.share.toDouble() }.toFloat()).coerceAtLeast(0f)
        var startAngle = -90f
        breakdowns.forEach { item ->
            val sweep = (item.amount / totalDisplayed) * (1f - otherShare) * 360f
            if (sweep > 1f) {
                arcPaint.color = composeColorToInt(item.category.color)
                canvas.drawArc(arcRect, startAngle, max(sweep - 1.5f, 1f), false, arcPaint)
            }
            startAngle += sweep
        }
        if (otherShare > 0.01f) {
            arcPaint.color = Color.parseColor("#B5B0A6")
            canvas.drawArc(arcRect, startAngle, max(otherShare * 360f - 1.5f, 1f), false, arcPaint)
        }

        // Center text
        val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 7.2f
            color = COLOR_MUTED
            textAlign = Paint.Align.CENTER
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 9.2f
            color = COLOR_INK
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(centerLabelTop, centerX, centerY - 3f, topPaint)
        canvas.drawText(ellipsize(centerLabelValue, valPaint, (radius - strokeWidth / 2f) * 1.85f), centerX, centerY + 9f, valPaint)

        // Legend rows
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansMedium
            textSize = 8f
            color = COLOR_INK
        }
        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 8f
            color = COLOR_MUTED
            textAlign = Paint.Align.RIGHT
        }
        var ly = legendStartY
        val rowStep = if (breakdowns.size >= 6) 17f else 19.5f
        breakdowns.forEach { item ->
            dotPaint.color = composeColorToInt(item.category.color)
            canvas.drawCircle(legendX + 4f, ly - 3f, 3.8f, dotPaint)
            canvas.drawText(
                ellipsize(item.category.shortLabel, namePaint, legendMaxW - 44f),
                legendX + 12f,
                ly,
                namePaint
            )
            canvas.drawText(Formatters.formatPercent(item.share), legendX + legendMaxW, ly, pctPaint)
            ly += rowStep
        }
    }

    private fun drawAnnualTrendChart(canvas: Canvas, y: Float, annual: AnnualEvaluation): Float {
        val cardH = 178f
        val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + cardH)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_OUTLINE
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRoundRect(rect, 11f, 11f, bgPaint)
        canvas.drawRoundRect(rect, 11f, 11f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 10f
            color = COLOR_INK
        }
        canvas.drawText("Tren Pemasukan vs Pengeluaran (12 Bulan)", MARGIN_X + 16f, y + 21f, titlePaint)

        // Legend top right
        val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansMedium
            textSize = 7.6f
            color = COLOR_MUTED
        }
        val swatch = Paint(Paint.ANTI_ALIAS_FLAG)
        val lx = PAGE_WIDTH - MARGIN_X - 156f
        swatch.color = COLOR_EMERALD_MID
        canvas.drawRoundRect(RectF(lx, y + 13.5f, lx + 9f, y + 20.5f), 2f, 2f, swatch)
        canvas.drawText("Pemasukan", lx + 13f, y + 20f, legendPaint)

        swatch.color = COLOR_GOLD
        canvas.drawRoundRect(RectF(lx + 68f, y + 13.5f, lx + 77f, y + 20.5f), 2f, 2f, swatch)
        canvas.drawText("Pengeluaran", lx + 81f, y + 20f, legendPaint)

        val maxVal = max(
            annual.monthlyItems.maxOfOrNull { max(it.totalSpent, it.totalIncome) } ?: 0L,
            1L
        )
        val chartLeft = MARGIN_X + 46f
        val chartRight = PAGE_WIDTH - MARGIN_X - 16f
        val chartTop = y + 36f
        val chartBottom = y + cardH - 26f
        val chartH = chartBottom - chartTop

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_OUTLINE
            strokeWidth = 0.6f
        }
        val yLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 6.8f
            color = COLOR_MUTED
            textAlign = Paint.Align.RIGHT
        }

        // 3 horizontal gridlines
        listOf(0f, 0.5f, 1f).forEach { frac ->
            val gy = chartBottom - (chartH * frac)
            canvas.drawLine(chartLeft, gy, chartRight, gy, gridPaint)
            val tickVal = (maxVal * frac).toLong()
            canvas.drawText(if (tickVal == 0L) "0" else shortCompact(tickVal), chartLeft - 6f, gy + 2.5f, yLabelPaint)
        }

        val items = annual.monthlyItems
        val slotW = (chartRight - chartLeft) / max(items.size, 1)
        val pairBarW = min(slotW * 0.34f, 11f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val monthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 7.2f
            color = COLOR_MUTED
            textAlign = Paint.Align.CENTER
        }

        items.forEachIndexed { i, item ->
            val cx = chartLeft + slotW * i + slotW / 2f
            if (item.totalIncome > 0L) {
                val h = max((item.totalIncome.toFloat() / maxVal.toFloat()) * chartH, 2.5f)
                barPaint.color = COLOR_EMERALD_MID
                canvas.drawRoundRect(
                    RectF(cx - pairBarW - 1f, chartBottom - h, cx - 1f, chartBottom),
                    2f, 2f, barPaint
                )
            }
            if (item.totalSpent > 0L) {
                val h = max((item.totalSpent.toFloat() / maxVal.toFloat()) * chartH, 2.5f)
                barPaint.color = if (item.status == EvaluationStatus.OVER_BUDGET) COLOR_TERRACOTTA else COLOR_GOLD
                canvas.drawRoundRect(
                    RectF(cx + 1f, chartBottom - h, cx + pairBarW + 1f, chartBottom),
                    2f, 2f, barPaint
                )
            }
            canvas.drawText(Formatters.monthShort(item.yearMonth.month), cx, chartBottom + 13f, monthPaint)
        }

        return y + cardH + 12f
    }

    private fun drawAnnualHighlightsRow(canvas: Canvas, y: Float, annual: AnnualEvaluation): Float {
        val gap = 10f
        val halfW = (CONTENT_WIDTH - gap) / 2f
        val h = 44f

        val lowest = annual.lowestMonth
        val highest = annual.highestMonth

        drawMiniHighlight(
            canvas = canvas,
            left = MARGIN_X,
            top = y,
            width = halfW,
            height = h,
            label = "BULAN PALING HEMAT",
            value = lowest?.let { "${Formatters.yearMonthLabel(it.yearMonth)} • ${Formatters.rupiahCompact(it.totalSpent)}" } ?: "Belum ada data",
            bgColor = COLOR_EMERALD_LIGHT,
            accent = COLOR_EMERALD_MID
        )
        drawMiniHighlight(
            canvas = canvas,
            left = MARGIN_X + halfW + gap,
            top = y,
            width = halfW,
            height = h,
            label = "BULAN PENGELUARAN TERTINGGI",
            value = highest?.let { "${Formatters.yearMonthLabel(it.yearMonth)} • ${Formatters.rupiahCompact(it.totalSpent)}" } ?: "Belum ada data",
            bgColor = COLOR_TERRACOTTA_SOFT,
            accent = COLOR_TERRACOTTA
        )
        return y + h + 14f
    }

    private fun drawMiniHighlight(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        label: String,
        value: String,
        bgColor: Int,
        accent: Int
    ) {
        val rect = RectF(left, top, left + width, top + height)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(rect, 9f, 9f, bgPaint)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRoundRect(RectF(left, top, left + 4f, top + height), 2f, 2f, accentPaint)

        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 7f
            color = accent
            letterSpacing = 0.05f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 9.5f
            color = COLOR_INK
        }
        canvas.drawText(label, left + 12f, top + 16f, lblPaint)
        canvas.drawText(ellipsize(value, valPaint, width - 20f), left + 12f, top + 32f, valPaint)
    }

    private fun drawAnnualMonthlyTable(canvas: Canvas, y: Float, items: List<MonthlyOverviewItem>): Float {
        var curY = y
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 10.5f
            color = COLOR_INK
        }
        canvas.drawText("Ringkasan Per Bulan (12 Siklus)", MARGIN_X, curY + 10f, sectionPaint)
        curY += 18f

        val headerH = 22f
        val rowH = 20.5f
        val tableRight = PAGE_WIDTH - MARGIN_X

        // Column X positions
        val colMonth = MARGIN_X + 10f
        val colIncEnd = MARGIN_X + 185f
        val colExpEnd = MARGIN_X + 275f
        val colTargetEnd = MARGIN_X + 365f
        val colNetEnd = MARGIN_X + 455f
        val colStatusCenter = tableRight - 36f

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_EMERALD }
        canvas.drawRoundRect(RectF(MARGIN_X, curY, tableRight, curY + headerH), 6f, 6f, headerPaint)

        val hText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 7.6f
            color = COLOR_WHITE
        }
        canvas.drawText("Bulan", colMonth, curY + 14f, hText)
        hText.textAlign = Paint.Align.RIGHT
        canvas.drawText("Pemasukan", colIncEnd, curY + 14f, hText)
        canvas.drawText("Pengeluaran", colExpEnd, curY + 14f, hText)
        canvas.drawText("Target", colTargetEnd, curY + 14f, hText)
        canvas.drawText("Saldo Bersih", colNetEnd, curY + 14f, hText)
        hText.textAlign = Paint.Align.CENTER
        canvas.drawText("Status", colStatusCenter, curY + 14f, hText)
        curY += headerH

        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_IVORY }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_OUTLINE; strokeWidth = 0.5f }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansRegular; textSize = 7.9f }
        val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 7f
            textAlign = Paint.Align.CENTER
        }

        items.forEachIndexed { idx, item ->
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN_X, curY, tableRight, curY + rowH, stripePaint)
            }
            val textY = curY + 13.5f
            cellPaint.textAlign = Paint.Align.LEFT
            cellPaint.typeface = sansMedium
            cellPaint.color = COLOR_INK
            canvas.drawText(Formatters.yearMonthShort(item.yearMonth), colMonth, textY, cellPaint)

            cellPaint.typeface = sansRegular
            cellPaint.textAlign = Paint.Align.RIGHT
            cellPaint.color = if (item.totalIncome > 0L) COLOR_EMERALD_MID else COLOR_MUTED
            canvas.drawText(if (item.totalIncome > 0L) Formatters.rupiahCompact(item.totalIncome) else "-", colIncEnd, textY, cellPaint)

            cellPaint.color = if (item.totalSpent > 0L) COLOR_INK else COLOR_MUTED
            canvas.drawText(if (item.totalSpent > 0L) Formatters.rupiahCompact(item.totalSpent) else "-", colExpEnd, textY, cellPaint)

            cellPaint.color = COLOR_MUTED
            canvas.drawText(Formatters.rupiahCompact(item.budget), colTargetEnd, textY, cellPaint)

            val net = item.totalIncome - item.totalSpent
            cellPaint.typeface = sansMedium
            cellPaint.color = when {
                item.totalIncome == 0L && item.totalSpent == 0L -> COLOR_MUTED
                net >= 0L -> COLOR_EMERALD_MID
                else -> COLOR_TERRACOTTA
            }
            canvas.drawText(
                if (item.totalIncome == 0L && item.totalSpent == 0L) "-" else (if (net > 0L) "+" else "") + Formatters.rupiahCompact(net),
                colNetEnd,
                textY,
                cellPaint
            )

            val (sc, _) = statusPalette(item.status)
            statusPaint.color = sc
            val shortStatus = when (item.status) {
                EvaluationStatus.EMPTY -> "-"
                EvaluationStatus.VERY_SAVING -> "Sangat Hemat"
                EvaluationStatus.ON_TRACK -> "Terkendali"
                EvaluationStatus.CAUTION -> "Waspada"
                EvaluationStatus.OVER_BUDGET -> "Lewat"
            }
            canvas.drawText(shortStatus, colStatusCenter, textY, statusPaint)

            curY += rowH
            canvas.drawLine(MARGIN_X, curY, tableRight, curY, dividerPaint)
        }

        return curY + 14f
    }

    private fun drawCategoryBreakdownTable(
        doc: PdfDocument,
        initialCanvas: Canvas,
        initialPage: PdfDocument.Page,
        initialPageIndex: Int,
        startY: Float,
        title: String,
        categories: List<CategoryBreakdown>,
        showBudgetCap: Boolean,
        printedDate: String
    ): PageCursor {
        var c = initialCanvas
        var page = initialPage
        var pageIndex = initialPageIndex
        var y = startY

        fun drawHeader(canvas: Canvas, topY: Float): Float {
            val sPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansBold
                textSize = 10.5f
                color = COLOR_INK
            }
            canvas.drawText(title, MARGIN_X, topY + 10f, sPaint)
            val barTop = topY + 18f
            val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_EMERALD }
            canvas.drawRoundRect(RectF(MARGIN_X, barTop, PAGE_WIDTH - MARGIN_X, barTop + 20f), 6f, 6f, hPaint)
            val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansBold
                textSize = 7.6f
                color = COLOR_WHITE
            }
            canvas.drawText("Kategori", MARGIN_X + 10f, barTop + 13f, tPaint)
            tPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("Transaksi", MARGIN_X + 195f, barTop + 13f, tPaint)
            canvas.drawText("Porsi", MARGIN_X + 255f, barTop + 13f, tPaint)
            tPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(if (showBudgetCap) "Progres / Batas" else "Distribusi", MARGIN_X + 292f, barTop + 13f, tPaint)
            tPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Nominal", PAGE_WIDTH - MARGIN_X - 10f, barTop + 13f, tPaint)
            return barTop + 20f
        }

        y = drawHeader(c, y)

        val rowH = 22f
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_IVORY }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_OUTLINE; strokeWidth = 0.5f }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansMedium; textSize = 8.2f; color = COLOR_INK }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansRegular; textSize = 8f; color = COLOR_MUTED; textAlign = Paint.Align.CENTER }
        val amtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansBold; textSize = 8.2f; color = COLOR_INK; textAlign = Paint.Align.RIGHT }
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NEUTRAL_BG }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansRegular; textSize = 6.7f; color = COLOR_MUTED }

        categories.forEachIndexed { idx, cat ->
            if (y + rowH > MAX_CONTENT_Y) {
                drawFooter(c, pageIndex, printedDate)
                doc.finishPage(page)
                pageIndex++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex).create())
                c = page.canvas
                drawPageBackground(c)
                y = drawContinuationHeader(c, title, printedDate)
                y = drawHeader(c, y)
            }
            if (idx % 2 == 1) {
                c.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, stripePaint)
            }
            val colorInt = composeColorToInt(cat.category.color)
            dotPaint.color = colorInt
            c.drawCircle(MARGIN_X + 13f, y + rowH / 2f, 3.8f, dotPaint)
            c.drawText(ellipsize(cat.category.label, namePaint, 142f), MARGIN_X + 22f, y + 14f, namePaint)
            c.drawText("${cat.count}x", MARGIN_X + 195f, y + 14f, numPaint)
            c.drawText(Formatters.formatPercent(cat.share), MARGIN_X + 255f, y + 14f, numPaint)

            val barLeft = MARGIN_X + 292f
            val barW = 128f
            val target = cat.budgetTarget?.takeIf { showBudgetCap && it > 0L }
            val barFrac = if (target != null) (cat.amount.toFloat() / target.toFloat()).coerceIn(0f, 1f) else cat.share.coerceIn(0f, 1f)
            val barTop = if (target != null) y + 5.5f else y + 8.5f
            c.drawRoundRect(RectF(barLeft, barTop, barLeft + barW, barTop + 5f), 2.5f, 2.5f, trackPaint)
            val fillW = max(barW * barFrac, if (cat.amount > 0L) 3f else 0f)
            fillPaint.color = if (target != null && cat.amount > target) COLOR_TERRACOTTA else colorInt
            if (fillW > 0f) {
                c.drawRoundRect(RectF(barLeft, barTop, barLeft + fillW, barTop + 5f), 2.5f, 2.5f, fillPaint)
            }
            if (target != null) {
                val capStatus = if (cat.amount > target) "Lewat batas ${Formatters.rupiahCompact(target)}" else "Batas ${Formatters.rupiahCompact(target)}"
                capPaint.color = if (cat.amount > target) COLOR_TERRACOTTA else COLOR_MUTED
                c.drawText(capStatus, barLeft, y + 18.5f, capPaint)
            }

            c.drawText(Formatters.rupiah(cat.amount), PAGE_WIDTH - MARGIN_X - 10f, y + 14f, amtPaint)
            y += rowH
            c.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
        }

        return PageCursor(c, page, pageIndex, y + 14f)
    }

    private fun drawSpendingTypeStrip(canvas: Canvas, y: Float, types: List<TypeBreakdown>): Float {
        val h = 72f
        val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + h)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_IVORY }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_OUTLINE
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
        canvas.drawRoundRect(rect, 10f, 10f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 9.5f
            color = COLOR_INK
        }
        canvas.drawText("Keseimbangan Sifat Pengeluaran", MARGIN_X + 14f, y + 18f, titlePaint)

        // Stacked horizontal bar
        val barLeft = MARGIN_X + 14f
        val barW = CONTENT_WIDTH - 28f
        val barTop = y + 26f
        val barH = 9f
        val totalShare = types.sumOf { it.share.toDouble() }.toFloat().coerceAtLeast(0.01f)
        val segPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        var curX = barLeft
        types.forEach { t ->
            val w = barW * (t.share / totalShare)
            if (w > 1f) {
                segPaint.color = composeColorToInt(t.type.color)
                canvas.drawRect(curX, barTop, curX + w, barTop + barH, segPaint)
                curX += w
            }
        }

        // 3 columns summary below
        val colW = barW / 3f
        val ordered = listOf(SpendingType.KEBUTUHAN, SpendingType.WAJIB, SpendingType.KEINGINAN)
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansMedium; textSize = 7.8f; color = COLOR_MUTED }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansBold; textSize = 9f; color = COLOR_INK }
        ordered.forEachIndexed { i, type ->
            val item = types.firstOrNull { it.type == type }
            val lx = barLeft + i * colW
            segPaint.color = composeColorToInt(type.color)
            canvas.drawCircle(lx + 4f, y + 48f, 3.5f, segPaint)
            canvas.drawText("${type.label} (${Formatters.formatPercent(item?.share ?: 0f)})", lx + 11f, y + 51f, lblPaint)
            canvas.drawText(Formatters.rupiah(item?.amount ?: 0L), lx + 11f, y + 63f, valPaint)
        }

        return y + h + 14f
    }

    private fun drawLedgerPages(
        doc: PdfDocument,
        currentCanvas: Canvas,
        currentPage: PdfDocument.Page,
        currentPageIndex: Int,
        currentY: Float,
        sectionTitle: String,
        rows: List<LedgerRow>,
        printedDate: String,
        forceNewPage: Boolean
    ): PageCursor {
        var c = currentCanvas
        var page = currentPage
        var pageIndex = currentPageIndex
        var y = currentY

        if (forceNewPage || y + 90f > MAX_CONTENT_Y) {
            drawFooter(c, pageIndex, printedDate)
            doc.finishPage(page)
            pageIndex++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex).create())
            c = page.canvas
            drawPageBackground(c)
            y = drawContinuationHeader(c, sectionTitle, printedDate)
        }

        fun drawLedgerHeader(canvas: Canvas, topY: Float): Float {
            val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_EMERALD }
            canvas.drawRoundRect(RectF(MARGIN_X, topY, PAGE_WIDTH - MARGIN_X, topY + 20f), 6f, 6f, hPaint)
            val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansBold
                textSize = 7.6f
                color = COLOR_WHITE
            }
            canvas.drawText("Tanggal", MARGIN_X + 8f, topY + 13f, tPaint)
            canvas.drawText("Jenis", MARGIN_X + 76f, topY + 13f, tPaint)
            canvas.drawText("Keterangan", MARGIN_X + 122f, topY + 13f, tPaint)
            canvas.drawText("Kategori", MARGIN_X + 298f, topY + 13f, tPaint)
            canvas.drawText("Metode", MARGIN_X + 382f, topY + 13f, tPaint)
            tPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Nominal", PAGE_WIDTH - MARGIN_X - 8f, topY + 13f, tPaint)
            return topY + 20f
        }

        val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 8.2f
            color = COLOR_MUTED
        }
        if (!forceNewPage) {
            val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansBold; textSize = 10.5f; color = COLOR_INK }
            c.drawText(sectionTitle, MARGIN_X, y + 10f, tPaint)
            y += 16f
        }
        c.drawText("Menampilkan ${rows.size} transaksi (diurutkan terbaru).", MARGIN_X, y + 8f, countPaint)
        y += 16f
        y = drawLedgerHeader(c, y)

        val rowH = 19.5f
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_IVORY }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_OUTLINE; strokeWidth = 0.45f }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 7.6f }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansBold; textSize = 6.5f; textAlign = Paint.Align.CENTER }

        rows.forEachIndexed { idx, row ->
            if (y + rowH > MAX_CONTENT_Y) {
                drawFooter(c, pageIndex, printedDate)
                doc.finishPage(page)
                pageIndex++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex).create())
                c = page.canvas
                drawPageBackground(c)
                y = drawContinuationHeader(c, sectionTitle, printedDate)
                y = drawLedgerHeader(c, y)
            }
            if (idx % 2 == 1) {
                c.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, stripePaint)
            }
            val ty = y + 12.8f

            textPaint.typeface = sansRegular
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.color = COLOR_MUTED
            c.drawText(Formatters.formatDateDisplay(row.dateKey), MARGIN_X + 8f, ty, textPaint)

            // Type pill
            pillPaint.color = if (row.isIncome) COLOR_EMERALD_LIGHT else COLOR_TERRACOTTA_SOFT
            c.drawRoundRect(RectF(MARGIN_X + 74f, y + 4f, MARGIN_X + 114f, y + 15.5f), 5f, 5f, pillPaint)
            pillTextPaint.color = if (row.isIncome) COLOR_EMERALD_MID else COLOR_TERRACOTTA
            c.drawText(if (row.isIncome) "Masuk" else "Keluar", MARGIN_X + 94f, y + 12f, pillTextPaint)

            textPaint.typeface = sansMedium
            textPaint.color = COLOR_INK
            c.drawText(ellipsize(row.title, textPaint, 168f), MARGIN_X + 122f, ty, textPaint)

            textPaint.typeface = sansRegular
            textPaint.color = COLOR_MUTED
            c.drawText(ellipsize(row.category, textPaint, 78f), MARGIN_X + 298f, ty, textPaint)
            c.drawText(ellipsize(row.method, textPaint, 66f), MARGIN_X + 382f, ty, textPaint)

            textPaint.typeface = sansBold
            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.color = if (row.isIncome) COLOR_EMERALD_MID else COLOR_INK
            val prefix = if (row.isIncome) "+" else "-"
            c.drawText(prefix + Formatters.rupiah(row.amount), PAGE_WIDTH - MARGIN_X - 8f, ty, textPaint)

            y += rowH
            c.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
        }

        // Totals footer strip right under table
        if (y + 28f <= MAX_CONTENT_Y) {
            val totalInc = rows.filter { it.isIncome }.sumOf { it.amount }
            val totalExp = rows.filter { !it.isIncome }.sumOf { it.amount }
            val net = totalInc - totalExp
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_EMERALD_LIGHT }
            c.drawRoundRect(RectF(MARGIN_X, y + 4f, PAGE_WIDTH - MARGIN_X, y + 26f), 6f, 6f, bg)
            val sPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansBold; textSize = 8f; color = COLOR_EMERALD }
            c.drawText(
                "Total Pemasukan: +${Formatters.rupiah(totalInc)}   •   Total Pengeluaran: -${Formatters.rupiah(totalExp)}",
                MARGIN_X + 10f,
                y + 18f,
                sPaint
            )
            sPaint.textAlign = Paint.Align.RIGHT
            sPaint.color = if (net >= 0L) COLOR_EMERALD_MID else COLOR_TERRACOTTA
            c.drawText("Saldo: ${(if (net > 0L) "+" else "")}${Formatters.rupiah(net)}", PAGE_WIDTH - MARGIN_X - 10f, y + 18f, sPaint)
            y += 32f
        }

        return PageCursor(c, page, pageIndex, y)
    }

    private fun drawFooter(canvas: Canvas, pageIndex: Int, printedDate: String) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_OUTLINE; strokeWidth = 0.6f }
        canvas.drawLine(MARGIN_X, FOOTER_Y - 12f, PAGE_WIDTH - MARGIN_X, FOOTER_Y - 12f, linePaint)

        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 7.4f
            color = COLOR_MUTED
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansMedium
            textSize = 7.6f
            color = COLOR_EMERALD
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Laporan otomatis dari SakuTahun  •  Dicetak $printedDate", MARGIN_X, FOOTER_Y, leftPaint)
        canvas.drawText("Halaman $pageIndex", PAGE_WIDTH - MARGIN_X, FOOTER_Y, rightPaint)
    }

    private fun drawEmptyHint(canvas: Canvas, rect: RectF, text: String) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansRegular
            textSize = 8.5f
            color = COLOR_MUTED
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(text, rect.centerX(), rect.centerY() + 4f, paint)
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun buildLedgerRows(expenses: List<ExpenseRecord>, incomes: List<IncomeRecord>): List<LedgerRow> {
        val list = ArrayList<LedgerRow>(expenses.size + incomes.size)
        expenses.forEach { e ->
            list += LedgerRow(
                dateKey = e.dateKey,
                isIncome = false,
                title = e.title,
                category = e.categoryEnum().shortLabel,
                method = e.paymentMethodEnum().label,
                amount = e.amount
            )
        }
        incomes.forEach { i ->
            list += LedgerRow(
                dateKey = i.dateKey,
                isIncome = true,
                title = i.title,
                category = i.categoryEnum().shortLabel,
                method = i.paymentMethodEnum().label,
                amount = i.amount
            )
        }
        return list.sortedByDescending { it.dateKey }
    }

    private fun statusPalette(status: EvaluationStatus): Pair<Int, Int> = when (status) {
        EvaluationStatus.EMPTY -> COLOR_MUTED to COLOR_NEUTRAL_BG
        EvaluationStatus.VERY_SAVING, EvaluationStatus.ON_TRACK -> COLOR_EMERALD_MID to COLOR_EMERALD_LIGHT
        EvaluationStatus.CAUTION -> COLOR_AMBER to COLOR_AMBER_SOFT
        EvaluationStatus.OVER_BUDGET -> COLOR_TERRACOTTA to COLOR_TERRACOTTA_SOFT
    }

    private fun composeColorToInt(color: androidx.compose.ui.graphics.Color): Int {
        val a = (color.alpha * 255f).toInt().coerceIn(0, 255)
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    private fun shortCompact(amount: Long): String {
        val absVal = abs(amount)
        val sign = if (amount < 0L) "-" else ""
        return when {
            absVal >= 1_000_000_000L -> "${sign}${trimZero(absVal / 1_000_000_000.0)}M"
            absVal >= 1_000_000L -> "${sign}${trimZero(absVal / 1_000_000.0)}jt"
            absVal >= 1_000L -> "${sign}${absVal / 1_000L}rb"
            else -> "$amount"
        }
    }

    private fun trimZero(v: Double): String {
        val s = String.format(java.util.Locale.US, "%.1f", v)
        return if (s.endsWith(".0")) s.dropLast(2) else s.replace('.', ',')
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 0 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return if (end <= 0) ellipsis else text.substring(0, end).trimEnd() + ellipsis
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current.clear()
                current.append(candidate)
            } else {
                if (current.isNotEmpty()) lines += current.toString()
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }
}
