package com.example.jayalakshmi.presentation.production

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.LoomEntry
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.LocalDate

/** Which detail view is open on top of the Production screen. */
sealed interface ProductionDetail {
    object Week : ProductionDetail
    object Month : ProductionDetail
    data class Day(val date: LocalDate) : ProductionDetail
}

@Composable
private fun DetailHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(Burgundy, BurgundyDark)))
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(start = 8.dp, end = 22.dp, top = 12.dp, bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Ivory)
            }
            Column {
                Text(
                    title,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = Ivory
                )
                Text(subtitle, fontSize = 13.sp, color = AntiqueGold)
            }
        }
    }
}

/** Week or month detail: every loom's production and the overall total. */
@Composable
fun PeriodDetailScreen(
    title: String,
    periodLabel: String,
    totals: List<Int>,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val max = (totals.maxOrNull() ?: 0).coerceAtLeast(1)

    Column(modifier = Modifier.fillMaxSize().background(Ivory)) {
        DetailHeader(title, "Loom-wise production", onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SoftBeige,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrev) {
                        Icon(Icons.Default.ChevronLeft, "Previous", tint = Burgundy)
                    }
                    Text(
                        periodLabel,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Burgundy,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onNext, enabled = canGoNext) {
                        Icon(
                            Icons.Default.ChevronRight,
                            "Next",
                            tint = if (canGoNext) Burgundy else WarmGrey.copy(alpha = 0.4f)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Total production",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Burgundy
                        )
                        Text("All six looms", fontSize = 13.sp, color = WarmGrey)
                    }
                    Text(
                        "%,d".format(totals.sum()),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = AntiqueGold
                    )
                }
            }

            totals.forEachIndexed { i, value ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = LoomBoxColor,
                    border = BorderStroke(1.dp, LoomBoxBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Loom ${i + 1}",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Burgundy,
                            modifier = Modifier.width(78.dp)
                        )
                        LinearProgressIndicator(
                            progress = { value.toFloat() / max },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = AntiqueGold,
                            trackColor = SoftBeige
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            "%,d".format(value),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Charcoal,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(72.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** One date: each loom's production, who entered it and when. */
@Composable
fun DayDetailScreen(
    date: LocalDate,
    entries: List<LoomEntry>,
    onBack: () -> Unit,
    onOpenLoom: (Int) -> Unit
) {
    val total = entries.sumOf { it.sarees }
    val entered = entries.map { it.loomNumber }.distinct().size

    Column(modifier = Modifier.fillMaxSize().background(Ivory)) {
        DetailHeader("Production", prodFullDay(date), onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Day total",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Burgundy
                        )
                        Text(
                            "$entered of ${LoomEntry.LOOM_COUNT} looms entered",
                            fontSize = 13.sp,
                            color = WarmGrey
                        )
                    }
                    Text(
                        "%,d".format(total),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = AntiqueGold
                    )
                }
            }

            for (loom in 1..LoomEntry.LOOM_COUNT) {
                val entry = entries.firstOrNull { it.loomNumber == loom }
                Surface(
                    onClick = { onOpenLoom(loom) },
                    shape = RoundedCornerShape(20.dp),
                    color = LoomBoxColor,
                    border = BorderStroke(1.dp, LoomBoxBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Loom $loom",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = Burgundy
                            )
                            Spacer(Modifier.height(6.dp))
                            if (entry == null) {
                                Text(
                                    "Not entered",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusPending
                                )
                                Text("Tap to add", fontSize = 12.sp, color = WarmGrey)
                            } else {
                                val recorder = prodRecorder(entry)
                                val recorded = prodStamp(prodRecordedAt(entry))
                                val updatedBy = prodUpdatedBy(entry)
                                val updated = prodStamp(prodUpdatedAt(entry))

                                Text(
                                    "Recorded by: $recorder",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Charcoal
                                )
                                if (recorded.isNotBlank()) {
                                    Text("Recorded on: $recorded", fontSize = 12.sp, color = WarmGrey)
                                }
                                if (updated.isNotBlank() &&
                                    (updated != recorded || updatedBy != recorder)
                                ) {
                                    Text(
                                        "Last updated: $updatedBy, $updated",
                                        fontSize = 12.sp,
                                        color = WarmGrey
                                    )
                                }
                            }
                        }
                        if (entry != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${entry.sarees}",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    color = Charcoal
                                )
                                Text("sarees", fontSize = 11.sp, color = WarmGrey)
                            }
                            Spacer(Modifier.width(10.dp))
                            Icon(Icons.Default.Edit, "Edit", tint = WarmGrey)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}