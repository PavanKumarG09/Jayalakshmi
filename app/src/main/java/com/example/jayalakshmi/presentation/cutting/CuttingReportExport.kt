package com.example.jayalakshmi.presentation.cutting

import android.content.ContentValues
import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import java.io.File
import java.io.OutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

object CuttingReportExport {

    private val inr = Locale.forLanguageTag("en-IN")

    private fun amt(v: Double) =
        if (v == Math.floor(v)) String.format(inr, "%,.0f", v) else String.format(inr, "%,.2f", v)

    private fun plain(v: Double) =
        if (v == Math.floor(v)) v.toLong().toString() else String.format(Locale.US, "%.2f", v)

    private fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""

    private fun sorted(list: List<CuttingEntry>) =
        list.sortedWith(compareBy<CuttingEntry>({ it.supplierName.trim().lowercase() }, { it.dateKey }))

    /** Runs an export and shows the result as a Toast. */
    fun run(context: Context, block: () -> String) {
        val msg = try { block() } catch (e: Exception) { "Could not save: ${e.message}" }
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    }

    private fun save(context: Context, name: String, mime: String, write: (OutputStream) -> Unit): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver
                .insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("could not create file")
            (context.contentResolver.openOutputStream(uri) ?: error("could not open file")).use(write)
            "Saved in Downloads: $name"
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            val f = File(dir, name)
            f.outputStream().use(write)
            "Saved: ${f.absolutePath}"
        }
    }

    fun exportCsv(context: Context, ym: YearMonth, list: List<CuttingEntry>): String {
        val sb = StringBuilder()
        sb.append("Cutting monthly report,${q(ym.title())}\n\n")
        sb.append("Supplier,Date,Sarees,Price per saree,Total,Paid,Balance,Recorded by\n")
        sorted(list).forEach { e ->
            sb.append(
                "${q(e.supplierName)},${e.dateKey},${e.sareeCount},${plain(e.pricePerSaree)}," +
                        "${plain(e.totalAmount)},${plain(e.amountPaid)},${plain(e.balancePending)}," +
                        "${q(e.createdBy)}\n"
            )
        }
        val s = list.toSummary()
        sb.append("TOTAL,,${s.sarees},,${plain(s.total)},${plain(s.paid)},${plain(s.balance)},\n")
        return save(context, "Cutting_Report_$ym.csv", "text/csv") {
            it.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())) // so Excel reads UTF-8
            it.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }

    fun exportPdf(context: Context, ym: YearMonth, list: List<CuttingEntry>): String {
        val w = 595
        val h = 842
        val m = 40f
        val doc = PdfDocument()
        val burgundy = 0xFF6D1F2F.toInt()

        val titleP = Paint().apply {
            textSize = 20f; isFakeBoldText = true; color = burgundy
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val boldP = Paint().apply { textSize = 12f; isFakeBoldText = true; color = 0xFF222222.toInt() }
        val nameP = Paint().apply { textSize = 14f; isFakeBoldText = true; color = burgundy }
        val textP = Paint().apply { textSize = 11f; color = 0xFF333333.toInt() }
        val greyP = Paint().apply { textSize = 10f; color = 0xFF777777.toInt() }
        val linePaint = Paint().apply { color = 0xFFCCCCCC.toInt(); strokeWidth = 1f }

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
        var y = m + 14f

        fun newPage() {
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
            y = m + 14f
        }

        fun need(space: Float) {
            if (y + space > h - m) newPage()
        }

        val cols = floatArrayOf(m, 130f, 185f, 270f, 360f, 450f)

        fun row(cells: List<String>, p: Paint) {
            need(18f)
            cells.forEachIndexed { i, t -> page.canvas.drawText(t, cols[i], y, p) }
            y += 16f
        }

        fun rule() {
            page.canvas.drawLine(m, y - 11f, w - m, y - 11f, linePaint)
        }

        page.canvas.drawText("Cutting monthly report", m, y, titleP); y += 20f
        page.canvas.drawText(ym.title(), m, y, boldP); y += 14f
        page.canvas.drawText("Amounts in Rs.", m, y, greyP); y += 22f

        list.groupBy { it.supplierName.trim().lowercase() }.values.forEach { group ->
            need(80f)
            page.canvas.drawText(group.first().supplierName, m, y, nameP); y += 18f
            row(listOf("Date", "Sarees", "Price", "Total", "Paid", "Balance"), boldP)
            rule()
            group.sortedBy { it.dateKey }.forEach { e ->
                row(
                    listOf(
                        LocalDate.parse(e.dateKey).pretty(), e.sareeCount.toString(),
                        amt(e.pricePerSaree), amt(e.totalAmount), amt(e.amountPaid), amt(e.balancePending)
                    ), textP
                )
            }
            val s = group.toSummary()
            rule()
            row(listOf("Subtotal", s.sarees.toString(), "", amt(s.total), amt(s.paid), amt(s.balance)), boldP)
            y += 12f
        }

        need(70f)
        val all = list.toSummary()
        page.canvas.drawText("Overall monthly expenditure", m, y, nameP); y += 18f
        row(listOf("Total sarees", all.sarees.toString()), textP)
        row(listOf("Total amount", amt(all.total)), textP)
        row(listOf("Total paid", amt(all.paid)), textP)
        row(listOf("Balance pending", amt(all.balance)), boldP)

        doc.finishPage(page)
        return try {
            save(context, "Cutting_Report_$ym.pdf", "application/pdf") { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }
}