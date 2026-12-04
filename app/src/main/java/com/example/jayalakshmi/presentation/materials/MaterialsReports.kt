package com.example.jayalakshmi.presentation.materials

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.MaterialPurchase
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.io.OutputStream
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object MaterialReportBuilder {

    private val MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val INDIA: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()

    fun monthName(ym: YearMonth): String = ym.format(MONTH_FMT)

    fun forMonth(all: List<MaterialPurchase>, ym: YearMonth): List<MaterialPurchase> =
        all.filter {
            runCatching { YearMonth.from(LocalDate.parse(it.date)) }.getOrNull() == ym
        }.sortedWith(compareBy({ it.date }, { it.createdAt }))

    private fun money(v: Long) = "Rs. " + NumberFormat.getNumberInstance(INDIA).format(v)

    private fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""

    fun csv(ym: YearMonth, list: List<MaterialPurchase>): String {
        val sb = StringBuilder()
        sb.append("Raw Materials Report,${monthName(ym)}\n\n")
        sb.append("Material,Date,Supplier,Quantity,Unit,Cost,Recorded by\n")
        MaterialPurchase.MATERIALS.forEach { m ->
            val items = list.filter { it.material == m }
            if (items.isEmpty()) return@forEach
            items.forEach { p ->
                sb.append(
                    "${esc(m)},${p.date},${esc(p.supplier)},${fmtQty(p.quantity)}," +
                            "${esc(p.unit)},${p.totalAmount},${esc(p.createdBy)}\n"
                )
            }
            sb.append("${esc("Total $m")},,,,,${items.sumOf { it.totalAmount }},\n\n")
        }
        sb.append("Overall spent,,,,,${list.sumOf { it.totalAmount }},\n")
        return sb.toString()
    }

    fun writePdf(ym: YearMonth, list: List<MaterialPurchase>, out: OutputStream) {
        val doc = PdfDocument()
        val w = 595
        val h = 842
        val head = Paint().apply {
            textSize = 20f; isFakeBoldText = true; color = 0xFF7A1530.toInt(); isAntiAlias = true
        }
        val bold = Paint().apply {
            textSize = 12f; isFakeBoldText = true; color = 0xFF222222.toInt(); isAntiAlias = true
        }
        val norm = Paint().apply {
            textSize = 11f; color = 0xFF222222.toInt(); isAntiAlias = true
        }
        val right = Paint(norm).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = Paint(bold).apply { textAlign = Paint.Align.RIGHT }
        val rule = Paint().apply { color = 0xFFCCCCCC.toInt(); strokeWidth = 1f }

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
        var c = page.canvas
        var y = 50f

        fun room(need: Float) {
            if (y + need > h - 40f) {
                doc.finishPage(page)
                pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
                c = page.canvas
                y = 50f
            }
        }

        try {
            c.drawText("Jayalakshmi - Raw Materials Report", 40f, y, head)
            y += 24f
            c.drawText(monthName(ym), 40f, y, bold)
            y += 30f

            MaterialPurchase.MATERIALS.forEach { m ->
                val items = list.filter { it.material == m }
                if (items.isEmpty()) return@forEach
                room(60f)
                c.drawText(m, 40f, y, bold)
                c.drawText(
                    "Combined: " + money(items.sumOf { it.totalAmount }),
                    555f, y, rightBold
                )
                y += 8f
                c.drawLine(40f, y, 555f, y, rule)
                y += 16f
                items.forEach { p ->
                    room(18f)
                    c.drawText(showDate(p.date), 40f, y, norm)
                    c.drawText(p.supplier.take(16), 125f, y, norm)
                    c.drawText("${fmtQty(p.quantity)} ${p.unit}".take(14), 250f, y, norm)
                    c.drawText(p.createdBy.take(14), 340f, y, norm)
                    c.drawText(money(p.totalAmount), 555f, y, right)
                    y += 18f
                }
                y += 14f
            }

            room(40f)
            c.drawLine(40f, y, 555f, y, rule)
            y += 20f
            c.drawText("Overall spent this month", 40f, y, bold)
            c.drawText(money(list.sumOf { it.totalAmount }), 555f, y, rightBold)

            doc.finishPage(page)
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }
}

private fun saveTo(context: Context, uri: Uri, write: (OutputStream) -> Unit) {
    try {
        context.contentResolver.openOutputStream(uri)?.use(write)
        Toast.makeText(context, "Report saved", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Could not save report", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun MonthlyReportCard(all: List<MaterialPurchase>, ym: YearMonth) {
    val context = LocalContext.current
    val list = remember(all, ym) { MaterialReportBuilder.forMonth(all, ym) }
    val total = list.sumOf { it.totalAmount }
    val fileBase = "Materials_" + MaterialReportBuilder.monthName(ym).replace(' ', '_')

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) saveTo(context, uri) { MaterialReportBuilder.writePdf(ym, list, it) }
    }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) saveTo(context, uri) {
            it.write(MaterialReportBuilder.csv(ym, list).toByteArray(Charsets.UTF_8))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Monthly report",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = Charcoal
            )
            Text(
                MaterialReportBuilder.monthName(ym),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = Burgundy
            )
            Spacer(Modifier.height(8.dp))

            if (list.isEmpty()) {
                Text(
                    "No purchases this month",
                    color = WarmGrey,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            } else {
                MaterialPurchase.MATERIALS.forEach { m ->
                    val items = list.filter { it.material == m }
                    if (items.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp)) {
                            Text(
                                m,
                                color = Charcoal,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "Total " + rupees(items.sumOf { it.totalAmount }),
                                color = Burgundy,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        items.forEach { p ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                Text(
                                    "${showDate(p.date)}  ·  ${fmtQty(p.quantity)} ${p.unit}",
                                    color = WarmGrey,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(rupees(p.totalAmount), color = Charcoal, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Total spent",
                        fontWeight = FontWeight.Bold,
                        color = Charcoal,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        rupees(total),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Burgundy
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { pdfLauncher.launch("$fileBase.pdf") },
                    enabled = list.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Ivory),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Download PDF", fontWeight = FontWeight.SemiBold) }

                OutlinedButton(
                    onClick = { csvLauncher.launch("$fileBase.csv") },
                    enabled = list.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Burgundy),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Burgundy),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Download CSV", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}