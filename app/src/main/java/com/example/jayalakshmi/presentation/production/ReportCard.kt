package com.example.jayalakshmi.presentation.production

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.LoomEntry
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.WarmGrey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class ReportPeriod { WEEK, MONTH }

private val chipMonth: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

@Composable
fun ReportCard(
    entries: List<LoomEntry>,
    weekStart: LocalDate,
    month: YearMonth,
    loomCount: Int = LoomEntry.LOOM_COUNT
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var period by remember { mutableStateOf(ReportPeriod.WEEK) }
    var pending by remember { mutableStateOf<Report?>(null) }

    fun currentReport(): Report =
        if (period == ReportPeriod.WEEK) {
            ReportExporter.weekReport(entries, weekStart, loomCount)
        } else {
            ReportExporter.monthReport(entries, month, loomCount)
        }

    fun saveTo(uri: Uri, isPdf: Boolean) {
        val report = pending ?: return
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        if (isPdf) {
                            ReportExporter.writePdf(report, out)
                        } else {
                            out.write(ReportExporter.toCsvBytes(report))
                        }
                    } ?: error("Cannot open file")
                }.isSuccess
            }
            Toast.makeText(
                context,
                if (ok) "Report saved" else "Could not save report",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) saveTo(uri, true)
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) saveTo(uri, false)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                "Download report",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Burgundy
            )
            Text(
                "Uses the week and month selected in the cards above",
                fontSize = 13.sp,
                color = WarmGrey
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = period == ReportPeriod.WEEK,
                    onClick = { period = ReportPeriod.WEEK },
                    label = { Text("Week: ${ProductionCalc.formatRange(weekStart)}", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Burgundy,
                        selectedLabelColor = Ivory
                    )
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = period == ReportPeriod.MONTH,
                    onClick = { period = ReportPeriod.MONTH },
                    label = { Text("Month: ${month.format(chipMonth)}", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Burgundy,
                        selectedLabelColor = Ivory
                    )
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val r = currentReport()
                        pending = r
                        pdfLauncher.launch(r.fileBase + ".pdf")
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Burgundy,
                        contentColor = Ivory
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("PDF")
                }
                OutlinedButton(
                    onClick = {
                        val r = currentReport()
                        pending = r
                        csvLauncher.launch(r.fileBase + ".csv")
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Excel (CSV)", color = Burgundy)
                }
            }
        }
    }
}

