package com.example.jayalakshmi.presentation.production

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

/**
 * Production History: one date at a time.
 * [entries] must contain only the records of [date].
 */
@Composable
fun HistoryScreen(
    date: LocalDate,
    today: LocalDate,
    entries: List<LoomEntry>,
    onDateChange: (LocalDate) -> Unit,
    onBack: () -> Unit,
    onOpenLoom: (Int) -> Unit,
    loomCount: Int = LoomEntry.LOOM_COUNT
) {
    var showPicker by remember { mutableStateOf(false) }

    val isToday = date == today
    val isYesterday = date == today.minusDays(1)
    val label = when {
        isToday -> "Today"
        isYesterday -> "Yesterday"
        else -> prodDayHeader(date)
    }
    val total = entries.sumOf { it.sarees }
    val entered = entries.map { it.loomNumber }.distinct().size

    Column(modifier = Modifier.fillMaxSize().background(Ivory)) {
        // Header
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
                        "Production History",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = Ivory
                    )
                    Text("Date-wise records", fontSize = 13.sp, color = AntiqueGold)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Date navigation:  ‹  Yesterday  ›
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SoftBeige,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onDateChange(date.minusDays(1)) }) {
                        Icon(Icons.Default.ChevronLeft, "Previous day", tint = Burgundy)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showPicker = true }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            label,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Burgundy,
                            textAlign = TextAlign.Center
                        )
                        Text("Tap to pick a date", fontSize = 11.sp, color = WarmGrey)
                    }
                    IconButton(
                        onClick = { onDateChange(date.plusDays(1)) },
                        enabled = date.isBefore(today)
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            "Next day",
                            tint = if (date.isBefore(today)) Burgundy
                            else WarmGrey.copy(alpha = 0.4f)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayChip("Yesterday", isYesterday) { onDateChange(today.minusDays(1)) }
                DayChip("Today", isToday) { onDateChange(today) }
            }

            // Selected date: day name, date and total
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
                            prodFullDay(date),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = Burgundy
                        )
                        Text(
                            "$entered of $loomCount looms entered",
                            fontSize = 13.sp,
                            color = WarmGrey
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "%,d".format(total),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            color = AntiqueGold
                        )
                        Text("sarees", fontSize = 11.sp, color = WarmGrey)
                    }
                }
            }

            // Each loom for this date only
            for (loom in 1..loomCount) {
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
                                    Text(
                                        "Recorded on: $recorded",
                                        fontSize = 12.sp,
                                        color = WarmGrey
                                    )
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

    if (showPicker) {
        PickDateDialog(
            initial = date,
            onPicked = onDateChange,
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
private fun DayChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Burgundy else SoftBeige)
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 9.dp)
    ) {
        Text(
            text,
            color = if (selected) Ivory else Charcoal,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}