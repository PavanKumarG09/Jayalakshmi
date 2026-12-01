package com.example.jayalakshmi.presentation.production

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

private val smallDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

@Composable
fun ProductionScreen(
    userName: String,
    vm: ProductionViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val today = LocalDate.now()

    var viewDate by remember { mutableStateOf(LocalDate.now()) }
    var showDayPicker by remember { mutableStateOf(false) }

    var showSheet by remember { mutableStateOf(false) }
    var sheetLoom by remember { mutableIntStateOf(1) }
    var sheetDate by remember { mutableStateOf(LocalDate.now()) }

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.messageShown()
        }
    }

    fun openSheet(loom: Int, date: LocalDate) {
        sheetLoom = loom
        sheetDate = date
        showSheet = true
    }

    val isToday = viewDate == today
    val isYesterday = viewDate == today.minusDays(1)

    val dayLabel = when {
        isToday -> "Today"
        isYesterday -> "Yesterday"
        else -> viewDate.format(entryDateFormat)
    }
    val dayText = viewDate.toString()
    val dayEntries = state.entries.filter { it.date == dayText }
    val dayTotal = dayEntries.sumOf { it.sarees }
    val loomsEntered = dayEntries.map { it.loomNumber }.distinct().size

    // Current week (Monday to Sunday) totals for the loom cards
    val thisWeek = ProductionCalc.weekTotals(
        state.entries,
        ProductionCalc.weekStart(today)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ivory)
    ) {
        // ---------- Header ----------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(Brush.verticalGradient(listOf(Burgundy, BurgundyDark)))
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                Text(
                    "Production",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = Ivory
                )
                Text(
                    "Six looms  •  daily sarees",
                    fontSize = 13.sp,
                    color = AntiqueGold
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------- Add button ----------
            item {
                Button(
                    onClick = { openSheet(1, viewDate) },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Burgundy,
                        contentColor = Ivory
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add daily production", fontSize = 16.sp)
                }
            }

            if (state.loading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Burgundy)
                    }
                }
            }

            state.error?.let { err ->
                item {
                    Text(
                        "Could not load data: $err",
                        color = StatusPending,
                        fontSize = 13.sp
                    )
                }
            }

            // ---------- Day selector ----------
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SoftBeige,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewDate = viewDate.minusDays(1) }) {
                            Icon(
                                Icons.Default.ChevronLeft,
                                contentDescription = "Previous day",
                                tint = Burgundy
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showDayPicker = true }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                dayLabel,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = Burgundy,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                if (isToday || isYesterday) {
                                    viewDate.format(smallDateFormat)
                                } else {
                                    "Tap to pick a date"
                                },
                                fontSize = 11.sp,
                                color = WarmGrey
                            )
                        }
                        IconButton(
                            onClick = { viewDate = viewDate.plusDays(1) },
                            enabled = viewDate.isBefore(today)
                        ) {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = "Next day",
                                tint = if (viewDate.isBefore(today)) Burgundy
                                else WarmGrey.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }

            // ---------- Day total ----------
            item {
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
                                when {
                                    isToday -> "Today's total"
                                    isYesterday -> "Yesterday's total"
                                    else -> "Day total"
                                },
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Burgundy
                            )
                            Text(
                                "$loomsEntered of 6 looms entered",
                                fontSize = 13.sp,
                                color = WarmGrey
                            )
                        }
                        Text(
                            "%,d".format(dayTotal),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            color = AntiqueGold
                        )
                    }
                }
            }

            // ---------- 6 loom cards ----------
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (row in 0..2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (col in 0..1) {
                                val loom = row * 2 + col + 1
                                val entry = dayEntries.firstOrNull { it.loomNumber == loom }
                                LoomCard(
                                    modifier = Modifier.weight(1f),
                                    loom = loom,
                                    dayName = dayLabel,
                                    dayValue = entry?.sarees,
                                    week = thisWeek[loom - 1],
                                    onClick = { openSheet(loom, viewDate) }
                                )
                            }
                        }
                    }
                }
            }

            // ---------- Weekly summary ----------
            item {
                SummaryCard(
                    title = "Weekly production",
                    range = ProductionCalc.formatRange(state.weekStart),
                    totals = state.weekTotals,
                    canGoNext = !state.isCurrentWeek,
                    onPrev = vm::previousWeek,
                    onNext = vm::nextWeek
                )
            }

            // ---------- Monthly summary ----------
            item {
                SummaryCard(
                    title = "Monthly production",
                    range = state.month.format(monthFormat),
                    totals = state.monthTotals,
                    canGoNext = !state.isCurrentMonth,
                    onPrev = vm::previousMonth,
                    onNext = vm::nextMonth
                )
            }

            // ---------- Graph ----------
            item {
                ProductionGraph(
                    selectedLoom = state.graphLoom,
                    points = state.graphPoints,
                    onSelectLoom = vm::selectGraphLoom
                )
            }

            // ---------- History ----------
            historyItems(
                history = state.history,
                filterLoom = state.filterLoom,
                filterFrom = state.filterFrom,
                filterTo = state.filterTo,
                onFilterLoom = vm::setFilterLoom,
                onFilterRange = vm::setFilterRange,
                onClear = vm::clearFilters,
                onEdit = { entry ->
                    openSheet(
                        entry.loomNumber,
                        runCatching { LocalDate.parse(entry.date) }.getOrDefault(today)
                    )
                }
            )

            // ---------- Report download (at the very end) ----------
            item {
                ReportCard(
                    entries = state.entries,
                    weekStart = state.weekStart,
                    month = state.month
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showDayPicker) {
        PickDateDialog(
            initial = viewDate,
            onPicked = { viewDate = it },
            onDismiss = { showDayPicker = false }
        )
    }

    if (showSheet) {
        AddEntrySheet(
            entries = state.entries,
            initialLoom = sheetLoom,
            initialDate = sheetDate,
            saving = state.saving,
            onSave = { loom, date, sarees ->
                vm.save(loom, date, sarees, userName)
                showSheet = false
            },
            onDismiss = { showSheet = false }
        )
    }
}

@Composable
private fun LoomCard(
    modifier: Modifier,
    loom: Int,
    dayName: String,
    dayValue: Int?,
    week: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Loom $loom",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Burgundy
            )
            Spacer(Modifier.height(10.dp))
            Text(
                dayName,
                fontSize = 12.sp,
                color = WarmGrey,
                maxLines = 1
            )
            if (dayValue == null) {
                Text(
                    "Not entered",
                    fontSize = 14.sp,
                    color = StatusPending,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    "$dayValue",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Charcoal
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "This week: $week",
                fontSize = 12.sp,
                color = AntiqueGold,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}