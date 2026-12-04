package com.example.jayalakshmi.presentation.polishing

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.jayalakshmi.data.CollectStatus
import com.example.jayalakshmi.data.PolishingMonthReport
import java.io.OutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object PolishingPdf {

    private const val LEFT = 40f
    private const val RIGHT = 555f
    private const val BOTTOM = 800f

    private val BURG = 0xFF6D1F2F.toInt()
    private val GOLD = 0xFFB8955A.toInt()
    private val BEIGE = 0xFFEFE6D6.toInt()
    private val GREY = 0xFF8A8178.toInt()
    private val INK = 0xFF2B2625.toInt()

    private val dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val genFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    private fun shortDate(s: String): String =
        runCatching { LocalDate.parse(s).format(dayFmt) }.getOrDefault(s)

    private fun money(n: Long): String = "Rs " + "%,d".format(n)

    private fun statusShort(s: CollectStatus?): String = when (s) {
        null -> "-"
        CollectStatus.COLLECTED -> "Collected"
        CollectStatus.PARTIAL -> "Partial"
        CollectStatus.SENT, CollectStatus.READY -> "At Polishing"
    }

    fun fileName(month: YearMonth): String = "Jayalakshmi_Polishing_$month"

    private fun paint(
        size: Float,
        color: Int,
        bold: Boolean = false,
        serif: Boolean = false,
        right: Boolean = false
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT
        typeface = Typeface.create(
            if (serif) Typeface.SERIF else Typeface.SANS_SERIF,
            if (bold) Typeface.BOLD else Typeface.NORMAL
        )
    }

    private fun fill(color: Int): Paint = Paint().apply { this.color = color }

    private val brandP = paint(12f, GOLD, bold = true)
    private val titleP = paint(22f, BURG, bold = true, serif = true)
    private val rangeP = paint(13f, INK)
    private val taglineP = paint(9f, GREY)
    private val sectionP = paint(15f, BURG, bold = true, serif = true)
    private val headL = paint(9f, BURG, bold = true)
    private val headR = paint(9f, BURG, bold = true, right = true)
    private val bodyL = paint(9f, INK)
    private val bodyR = paint(9f, INK, right = true)
    private val mutedL = paint(9f, GREY)
    private val mutedR = paint(9f, GREY, right = true)
    private val boldL = paint(10f, BURG, bold = true)
    private val boldR = paint(10f, BURG, bold = true, right = true)
    private val sumL = paint(11f, INK)
    private val sumR = paint(11f, BURG, bold = true, right = true)
    private val smallP = paint(9f, GREY)

    private class Doc {
        val pdf = PdfDocument()
        var page: PdfDocument.Page? = null
        lateinit var canvas: Canvas
        var y = 0f
        private var number = 0

        fun newPage() {
            page?.let { pdf.finishPage(it) }
            number++
            val p = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, number).create())
            page = p
            canvas = p.canvas
            y = 50f
        }

        fun ensure(space: Float): Boolean {
            if (y + space > BOTTOM) {
                newPage()
                return true
            }
            return false
        }

        fun finish() {
            page?.let { pdf.finishPage(it) }
        }
    }

    private class Col(val title: String, val width: Float, val right: Boolean = false)

    private fun fit(text: String, p: Paint, width: Float): String {
        if (width <= 0f) return ""
        val n = p.breakText(text, true, width, null)
        return if (n >= text.length) text else text.take(maxOf(0, n - 1)) + "…"
    }

    private fun Doc.cell(text: String, x: Float, base: Float, c: Col, l: Paint, r: Paint) {
        val p = if (c.right) r else l
        val t = fit(text, p, c.width - 8f)
        canvas.drawText(t, if (c.right) x + c.width - 4f else x + 4f, base, p)
    }

    private fun Doc.header(cols: List<Col>) {
        canvas.drawRect(LEFT, y, RIGHT, y + 20f, fill(BEIGE))
        var x = LEFT
        for (c in cols) {
            cell(c.title, x, y + 14f, c, headL, headR)
            x += c.width
        }
        y += 20f
    }

    private fun Doc.section(title: String) {
        ensure(70f)
        y += 22f
        canvas.drawText(title, LEFT, y, sectionP)
        y += 12f
    }

    private fun Doc.empty(text: String) {
        ensure(24f)
        canvas.drawText(text, LEFT + 4f, y + 12f, mutedL)
        y += 22f
    }

    private fun Doc.table(
        cols: List<Col>,
        rows: List<List<String>>,
        muted: List<Boolean>,
        total: List<String>?
    ) {
        ensure(60f)
        header(cols)
        rows.forEachIndexed { i, row ->
            if (ensure(20f)) header(cols)
            val m = muted[i]
            var x = LEFT
            cols.forEachIndexed { j, c ->
                cell(row[j], x, y + 13f, c, if (m) mutedL else bodyL, if (m) mutedR else bodyR)
                x += c.width
            }
            canvas.drawRect(LEFT, y + 18f, RIGHT, y + 19f, fill(BEIGE))
            y += 19f
        }
        if (total != null) {
            if (ensure(28f)) header(cols)
            canvas.drawRect(LEFT, y + 3f, RIGHT, y + 25f, fill(BEIGE))
            var x = LEFT
            cols.forEachIndexed { j, c ->
                cell(total[j], x, y + 18f, c, boldL, boldR)
                x += c.width
            }
            y += 28f
        }
    }

    fun write(r: PolishingMonthReport, out: OutputStream) {
        val d = Doc()
        d.newPage()

        d.canvas.drawText("JAYALAKSHMI", LEFT, d.y, brandP); d.y += 26f
        d.canvas.drawText("Monthly Polishing Report", LEFT, d.y, titleP); d.y += 22f
        d.canvas.drawText(r.title, LEFT, d.y, rangeP); d.y += 15f
        d.canvas.drawText(
            "Figures as at ${shortDate(r.asOf)} ${r.asOf.take(4)}  •  POWER LOOM • SILK & SAREES",
            LEFT, d.y, taglineP
        )
        d.y += 12f
        d.canvas.drawRect(LEFT, d.y, RIGHT, d.y + 1.5f, fill(GOLD))
        d.y += 6f

        d.section("Monthly summary")
        val summary = listOf(
            "Sarees produced (all 6 looms)" to "${r.totalProduced}",
            "Sarees given for polishing" to "${r.totalGiven}",
            "Sarees collected" to "${r.totalCollected}",
            "Sarees still at the polishing shop" to "${r.totalPending}",
            "Total polishing expenditure" to money(r.totalCost),
            "Total amount paid" to money(r.totalPaidInMonth),
            "Total outstanding balance" to money(r.totalOutstanding)
        )
        for ((label, value) in summary) {
            d.ensure(22f)
            d.canvas.drawText(label, LEFT + 6f, d.y + 14f, sumL)
            d.canvas.drawText(value, LEFT + 306f, d.y + 14f, sumR)
            d.canvas.drawRect(LEFT, d.y + 19f, LEFT + 312f, d.y + 20f, fill(BEIGE))
            d.y += 21f
        }

        d.section("Date-wise summary")
        if (r.days.isEmpty()) {
            d.empty("No production or polishing records this month.")
        } else {
            d.table(
                cols = listOf(
                    Col("Date", 38f), Col("Produced", 48f, true), Col("Given", 34f, true),
                    Col("Given by", 56f), Col("Cost", 56f, true), Col("Paid", 56f, true),
                    Col("Balance", 56f, true), Col("Collected", 48f, true),
                    Col("Coll. by", 56f), Col("Status", 67f)
                ),
                rows = r.days.map {
                    listOf(
                        shortDate(it.date), "${it.produced}", "${it.given}",
                        it.givenBy.ifBlank { "-" },
                        money(it.cost), money(it.paid), money(it.balance),
                        "${it.collected}", it.collectedBy.ifBlank { "-" },
                        statusShort(it.status)
                    )
                },
                muted = r.days.map { false },
                total = listOf(
                    "Total",
                    "${r.days.sumOf { it.produced }}",
                    "${r.days.sumOf { it.given }}",
                    "",
                    money(r.days.sumOf { it.cost }),
                    money(r.days.sumOf { it.paid }),
                    money(r.days.sumOf { it.balance }),
                    "${r.days.sumOf { it.collected }}",
                    "", ""
                )
            )
        }

        d.ensure(60f)
        d.y += 24f
        d.canvas.drawText(
            "Cost, paid, balance and collected relate to the sarees given on that date.",
            LEFT, d.y, smallP
        )
        d.y += 13f
        d.canvas.drawText(
            "Status: At Polishing = none collected, Partial = some collected, Collected = all collected.",
            LEFT, d.y, smallP
        )
        d.y += 13f
        d.canvas.drawText(
            "Generated on ${LocalDate.now().format(genFmt)}  •  Jayalakshmi",
            LEFT, d.y, smallP
        )

        d.finish()
        d.pdf.writeTo(out)
        d.pdf.close()
    }
}