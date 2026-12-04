package com.example.jayalakshmi.presentation.otherproduction

import android.content.ContentValues
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.jayalakshmi.data.OtherEntry
import java.io.File
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object OtherProductionPdf {

    private val INDIA: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()
    private fun money(v: Long) = "Rs. " + NumberFormat.getNumberInstance(INDIA).format(v)

    /** Returns where the file was saved, or null if it failed. */
    fun save(
        context: Context,
        month: YearMonth,
        entries: List<OtherEntry>,
        overallOutstanding: Long
    ): String? {
        return try {
            val sorted = entries.sortedBy { it.date }
            val w = 595
            val h = 842
            val m = 40f
            val doc = PdfDocument()

            val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF2B2B2B.toInt(); textSize = 10f
            }
            val bold = Paint(ink).apply { isFakeBoldText = true }
            val title = Paint(ink).apply {
                textSize = 20f; isFakeBoldText = true; color = 0xFF6B1F2E.toInt()
            }
            val grey = Paint(ink).apply { color = 0xFF777777.toInt(); textSize = 10f }
            val rule = Paint().apply { color = 0xFFBBBBBB.toInt(); strokeWidth = 0.8f }
            val xs = floatArrayOf(m, 105f, 185f, 220f, 290f, 360f, 430f)

            var pageNo = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
            var c = page.canvas
            var y = 60f

            fun tableHead() {
                listOf("Date", "Received from", "Sarees", "Total", "Paid", "Balance", "Recorded by")
                    .forEachIndexed { i, t -> c.drawText(t, xs[i], y, bold) }
                y += 6f
                c.drawLine(m, y, w - m, y, rule)
                y += 16f
            }

            fun newPage() {
                doc.finishPage(page)
                pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
                c = page.canvas
                y = 60f
                tableHead()
            }

            val monthText = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
            c.drawText("Other Production - Monthly Report", m, y, title)
            y += 22f
            c.drawText("Month: $monthText", m, y, bold)
            y += 14f
            c.drawText(
                "Generated on " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)),
                m, y, grey
            )
            y += 26f

            tableHead()
            if (sorted.isEmpty()) {
                c.drawText("No collections recorded this month.", m, y, ink)
                y += 18f
            }
            sorted.forEach { e ->
                if (y > h - 150f) newPage()
                val d = LocalDate.parse(e.date)
                    .format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))
                c.drawText(d, xs[0], y, ink)
                c.drawText(e.receivedFrom.ifBlank { "-" }.take(14), xs[1], y, ink)
                c.drawText(e.sarees.toString(), xs[2], y, ink)
                c.drawText(money(e.totalAmount), xs[3], y, ink)
                c.drawText(money(e.paidAmount), xs[4], y, ink)
                c.drawText(money(e.balance), xs[5], y, ink)
                c.drawText(e.recordedBy.take(18), xs[6], y, ink)
                y += 18f
            }

            if (y > h - 150f) newPage()
            y += 4f
            c.drawLine(m, y, w - m, y, rule)
            y += 22f

            val totSarees = sorted.sumOf { it.sarees }
            val totAmount = sorted.sumOf { it.totalAmount }
            val totPaid = sorted.sumOf { it.paidAmount }
            val totBalance = sorted.sumOf { it.balance }

            fun summary(label: String, value: String) {
                c.drawText(label, m, y, bold)
                c.drawText(value, 330f, y, ink)
                y += 18f
            }
            summary("Total sarees received", totSarees.toString())
            summary("Total monthly expenditure", money(totAmount))
            summary("Total monthly payments", money(totPaid))
            summary("Outstanding for this month", money(totBalance))
            summary("Overall outstanding (all months)", money(overallOutstanding))

            doc.finishPage(page)

            val fileName = "Other_Production_$month.pdf"
            val where: String
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver
                    .insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: run { doc.close(); return null }
                context.contentResolver.openOutputStream(uri)?.use { doc.writeTo(it) }
                where = "Downloads folder"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                val f = File(dir, fileName)
                f.outputStream().use { doc.writeTo(it) }
                where = f.absolutePath
            }
            doc.close()
            where
        } catch (e: Exception) {
            null
        }
    }
}