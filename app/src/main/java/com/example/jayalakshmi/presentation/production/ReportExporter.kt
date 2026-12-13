package com.example.jayalakshmi.presentation.production

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.jayalakshmi.data.LoomEntry
import java.io.OutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DayRow(
    val date: LocalDate,
    val values: List<Int?>,
    val total: Int
)

data class Report(
    val title: String,
    val rangeText: String,
    val fileBase: String,
    val loomTotals: List<Int>,
    val days: List<DayRow>
) {
    val grandTotal: Int get() = loomTotals.sum()
    val loomCount: Int get() = loomTotals.size
}

object ReportExporter {

    private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val genFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    fun weekReport(
        entries: List<LoomEntry>,
        weekStart: LocalDate,
        loomCount: Int = LoomEntry.LOOM_COUNT
    ): Report =
        build(
            entries = entries,
            from = weekStart,
            to = weekStart.plusDays(6),
            title = "Weekly Production Report",
            rangeText = ProductionCalc.formatRange(weekStart),
            fileBase = "Jayalakshmi_Week_$weekStart",
            loomCount = loomCount
        )

    fun monthReport(
        entries: List<LoomEntry>,
        month: YearMonth,
        loomCount: Int = LoomEntry.LOOM_COUNT
    ): Report =
        build(
            entries = entries,
            from = month.atDay(1),
            to = month.atEndOfMonth(),
            title = "Monthly Production Report",
            rangeText = month.format(monthFormat),
            fileBase = "Jayalakshmi_Month_$month",
            loomCount = loomCount
        )

    private fun build(
        entries: List<LoomEntry>,
        from: LocalDate,
        to: LocalDate,
        title: String,
        rangeText: String,
        fileBase: String,
        loomCount: Int
    ): Report {
        val map = HashMap<String, Int>()
        for (e in entries) {
            map["${e.date}#${e.loomNumber}"] = e.sarees
        }
        val days = ArrayList<DayRow>()
        var d = from
        while (!d.isAfter(to)) {
            val values = (1..loomCount).map { loom -> map["$d#$loom"] }
            days.add(DayRow(d, values, values.sumOf { it ?: 0 }))
            d = d.plusDays(1)
        }
        val totals = (0 until loomCount).map { i ->
            days.sumOf { it.values[i] ?: 0 }
        }
        return Report(title, rangeText, fileBase, totals, days)
    }

    // ---------------- CSV ----------------

    fun toCsvBytes(r: Report): ByteArray {
        val sb = StringBuilder()
        sb.append("Jayalakshmi - ").append(r.title).append('\n')
        sb.append("Period,").append(r.rangeText.replace(",", "")).append("\n\n")
        sb.append("Date,")
        sb.append((1..r.loomCount).joinToString(",") { "Loom $it" })
        sb.append(",Day Total\n")
        for (day in r.days) {
            sb.append(day.date).append(',')
            sb.append(day.values.joinToString(",") { it?.toString() ?: "" })
            sb.append(',').append(day.total).append('\n')
        }
        sb.append("Total,")
        sb.append(r.loomTotals.joinToString(","))
        sb.append(',').append(r.grandTotal).append('\n')
        // BOM so Excel opens it correctly
        return ("\uFEFF" + sb.toString()).toByteArray(Charsets.UTF_8)
    }

    // ---------------- PDF ----------------

    private class Pager(val doc: PdfDocument) {
        var page: PdfDocument.Page? = null
        lateinit var canvas: Canvas
        var y = 0f
        var number = 0

        fun next() {
            page?.let { doc.finishPage(it) }
            number++
            val p = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, number).create())
            page = p
            canvas = p.canvas
            y = 50f
        }

        fun ensure(space: Float, onNewPage: () -> Unit) {
            if (y + space > 800f) {
                next()
                onNewPage()
            }
        }

        fun finish() {
            page?.let { doc.finishPage(it) }
        }
    }

    private fun text(
        size: Float,
        color: Int,
        bold: Boolean = false,
        serif: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        textAlign = align
        typeface = Typeface.create(
            if (serif) Typeface.SERIF else Typeface.SANS_SERIF,
            if (bold) Typeface.BOLD else Typeface.NORMAL
        )
    }

    private fun fill(color: Int): Paint = Paint().apply { this.color = color }

    fun writePdf(r: Report, out: OutputStream) {
        val burg = 0xFF6D1F2F.toInt()
        val gold = 0xFFB8955A.toInt()
        val beige = 0xFFEFE6D6.toInt()
        val grey = 0xFF8A8178.toInt()
        val ink = 0xFF2B2625.toInt()

        val n = r.loomCount
        val left = 40f
        val right = 555f
        // Same layout as before for up to 6 looms; narrower columns for more looms
        val colW = minOf(52f, 330f / n)
        fun loomRight(i: Int) = 150f + colW * (i + 1) - 6f
        val totalRight = 549f
        val numSize = if (n > 8) 9f else 11f
        val totalNumSize = if (n > 8) 9f else 12f

        val brand = text(12f, gold, bold = true)
        val title = text(22f, burg, bold = true, serif = true)
        val range = text(13f, ink)
        val tagline = text(9f, grey)
        val section = text(15f, burg, bold = true, serif = true)
        val body = text(11f, ink)
        val bodyRight = text(numSize, ink, align = Paint.Align.RIGHT)
        val bodyBold = text(numSize, ink, bold = true, align = Paint.Align.RIGHT)
        val headLeft = text(10f, burg, bold = true)
        val headRight = text(if (n > 8) 9f else 10f, burg, bold = true, align = Paint.Align.RIGHT)
        val totalLeft = text(12f, burg, bold = true)
        val totalNum = text(totalNumSize, burg, bold = true, align = Paint.Align.RIGHT)
        val small = text(9f, grey)

        val doc = PdfDocument()
        val pager = Pager(doc)
        pager.next()

        // ---- Heading ----
        var c = pager.canvas
        c.drawText("JAYALAKSHMI", left, pager.y, brand); pager.y += 26f
        c.drawText(r.title, left, pager.y, title); pager.y += 22f
        c.drawText(r.rangeText, left, pager.y, range); pager.y += 16f
        c.drawText("POWER LOOM • SILK & SAREES", left, pager.y, tagline); pager.y += 12f
        c.drawRect(left, pager.y, right, pager.y + 1.5f, fill(gold)); pager.y += 28f

        // ---- Loom totals ----
        c.drawText("Loom totals", left, pager.y, section); pager.y += 10f
        for (i in 0 until n) {
            pager.ensure(24f) { }
            c = pager.canvas
            pager.y += 20f
            c.drawText("Loom ${i + 1}", left + 6f, pager.y, body)
            c.drawText("%,d".format(r.loomTotals[i]), 300f, pager.y, bodyBold)
            c.drawRect(left, pager.y + 5f, 306f, pager.y + 6f, fill(beige))
        }
        pager.y += 10f
        c.drawRect(left, pager.y, 306f, pager.y + 24f, fill(beige))
        c.drawText("Total sarees", left + 6f, pager.y + 16f, totalLeft)
        c.drawText("%,d".format(r.grandTotal), 300f, pager.y + 16f, totalNum)
        pager.y += 54f

        // ---- Daily table ----
        c.drawText("Daily production", left, pager.y, section); pager.y += 12f

        fun dayHeader() {
            val cv = pager.canvas
            cv.drawRect(left, pager.y, right, pager.y + 22f, fill(beige))
            val base = pager.y + 15f
            cv.drawText("Date", left + 6f, base, headLeft)
            for (i in 0 until n) {
                cv.drawText("L${i + 1}", loomRight(i), base, headRight)
            }
            cv.drawText("Day total", totalRight, base, headRight)
            pager.y += 22f
        }

        pager.ensure(60f) { }
        dayHeader()

        for (day in r.days) {
            pager.ensure(22f) { dayHeader() }
            val cv = pager.canvas
            val base = pager.y + 14f
            cv.drawText(day.date.format(dayFormat), left + 6f, base, body)
            for (i in 0 until n) {
                cv.drawText(day.values[i]?.toString() ?: "-", loomRight(i), base, bodyRight)
            }
            cv.drawText("%,d".format(day.total), totalRight, base, bodyBold)
            cv.drawRect(left, pager.y + 19f, right, pager.y + 20f, fill(beige))
            pager.y += 20f
        }

        // ---- Grand total row ----
        pager.ensure(40f) { dayHeader() }
        c = pager.canvas
        pager.y += 4f
        c.drawRect(left, pager.y, right, pager.y + 24f, fill(beige))
        val tb = pager.y + 16f
        c.drawText("Total", left + 6f, tb, totalLeft)
        for (i in 0 until n) {
            c.drawText("%,d".format(r.loomTotals[i]), loomRight(i), tb, totalNum)
        }
        c.drawText("%,d".format(r.grandTotal), totalRight, tb, totalNum)
        pager.y += 40f

        c.drawText(
            "Generated on ${LocalDate.now().format(genFormat)}  •  Jayalakshmi",
            left, pager.y, small
        )

        pager.finish()
        doc.writeTo(out)
        doc.close()
    }
}