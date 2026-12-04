package com.example.jayalakshmi.presentation.polishing

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.PolishingMonthReport
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthTitleFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

@Composable
fun PolishingReportCard(
    report: PolishingMonthReport?,
    loading: Boolean,
    onBuild: (YearMonth) -> Unit,
    onClear: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var month by remember { mutableStateOf(YearMonth.now()) }
    var pending by remember { mutableStateOf<PolishingMonthReport?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val r = pending
        if (uri != null && r != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            PolishingPdf.write(r, out)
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
    }

    val ready = report != null && report.title == month.format(monthTitleFmt)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                "Monthly polishing report",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Burgundy
            )
            Text(
                "Pick a month, build the report, then download the PDF",
                fontSize = 13.sp,
                color = WarmGrey
            )

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    month = month.minusMonths(1)
                    onClear()
                }) {
                    Icon(Icons.Default.ChevronLeft, "Previous month", tint = Burgundy)
                }
                Text(
                    month.format(monthTitleFmt),
                    modifier = Modifier.weight(1f),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Burgundy,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                val canNext = month.isBefore(YearMonth.now())
                IconButton(
                    onClick = {
                        month = month.plusMonths(1)
                        onClear()
                    },
                    enabled = canNext
                ) {
                    Icon(
                        Icons.Default.ChevronRight,
                        "Next month",
                        tint = if (canNext) Burgundy else WarmGrey.copy(alpha = 0.4f)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (loading) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Burgundy)
                }
            } else if (ready && report != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Produced", "${report.totalProduced}", Modifier.weight(1f))
                    StatTile("Sent", "${report.totalGiven}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Collected", "${report.totalCollected}", Modifier.weight(1f))
                    StatTile(
                        "Pending at shop", "${report.totalPending}", Modifier.weight(1f),
                        valueColor = AntiqueGold
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Expenditure", rupee(report.totalCost), Modifier.weight(1f))
                    StatTile(
                        "Paid", rupee(report.totalPaidInMonth), Modifier.weight(1f),
                        valueColor = StatusPaid
                    )
                }
                Spacer(Modifier.height(8.dp))
                StatTile(
                    "Total outstanding",
                    rupee(report.totalOutstanding),
                    Modifier.fillMaxWidth(),
                    valueColor = if (report.totalOutstanding > 0L) StatusPending else StatusPaid
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        pending = report
                        launcher.launch(PolishingPdf.fileName(month) + ".pdf")
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Burgundy,
                        contentColor = Ivory
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Download PDF")
                }
            } else {
                Button(
                    onClick = { onBuild(month) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Burgundy,
                        contentColor = Ivory
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Build report")
                }
            }
        }
    }
}