package com.example.jayalakshmi.presentation.production

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

private val smallDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

/**
 * weaverMode = true: only the daily entry part (date selector, add button, loom boxes).
 * No summaries, history, graph, reports, delete, or loom changes.
 */
@Composable
fun ProductionScreen(
    userName: String,
    weaverMode: Boolean = false,
    vm: ProductionViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var today by remember { mutableStateOf(LocalDate.now()) }

    // Selected day for the date selector (Today by default)
    var viewDate by remember { mutableStateOf(LocalDate.now()) }
    var showDayPicker by remember { mutableStateOf(false) }

    // After midnight: if the screen was on "Today", move on to the new day
    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000)
            val now = LocalDate.now()
            if (now != today) {
                if (viewDate == today) viewDate = now
                today = now
            }
        }
    }

    var showSheet by remember { mutableStateOf(false) }
    var sheetLoom by remember { mutableIntStateOf(1) }
    var sheetDate by remember { mutableStateOf(LocalDate.now()) }

    var showAddLoom by remember { mutableStateOf(false) }
    var showRemoveLoom by remember { mutableStateOf(false) }

    var detail by remember { mutableStateOf<ProductionDetail?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.messageShown()
        }
    }

    BackHandler(enabled = detail != null) { detail = null }

    fun openSheet(loom: Int, date: LocalDate) {
        sheetLoom = loom
        sheetDate = date
        showSheet = true
    }

    val loomCount = state.loomCount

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
        ProductionCalc.weekStart(today),
        loomCount
    )

    val canRemoveLast = loomCount > 1 && state.entries.none { it.loomNumber == loomCount }

    val currentDetail = detail

    if (currentDetail == null) {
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
                        "$loomCount looms  •  daily sarees",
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

                // ---------- Day selector ( ‹ Yesterday | Today › ) ----------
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
                                    "$loomsEntered of $loomCount looms entered",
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

                // ---------- Loom cards (selected date), any number of looms ----------
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        (1..loomCount).chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                pair.forEach { loom ->
                                    val entry = dayEntries.firstOrNull { it.loomNumber == loom }
                                    LoomCard(
                                        modifier = Modifier.weight(1f),
                                        loom = loom,
                                        dayName = dayLabel,
                                        dayValue = entry?.sarees,
                                        week = if (weaverMode) null
                                        else thisWeek.getOrElse(loom - 1) { 0 },
                                        onClick = { openSheet(loom, viewDate) }
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // ---------- Add / remove loom (members only) ----------
                if (!weaverMode) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { showAddLoom = true },
                                enabled = !state.saving,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Burgundy),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Burgundy
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Add Loom ${loomCount + 1}",
                                    color = Burgundy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (canRemoveLast) {
                                TextButton(
                                    onClick = { showRemoveLoom = true },
                                    enabled = !state.saving
                                ) {
                                    Text(
                                        "Remove Loom $loomCount",
                                        color = WarmGrey,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                if (!weaverMode) {
                    // ---------- Week Production card ----------
                    item {
                        PeriodCard(
                            title = "Week Production",
                            subtitle = prodWeekRange(state.weekStart),
                            total = state.weekTotals.sum(),
                            canGoNext = !state.isCurrentWeek,
                            onPrev = vm::previousWeek,
                            onNext = vm::nextWeek,
                            onClick = { detail = ProductionDetail.Week }
                        )
                    }

                    // ---------- Month Production card ----------
                    item {
                        PeriodCard(
                            title = "Month Production",
                            subtitle = state.month.format(monthFormat),
                            total = state.monthTotals.sum(),
                            canGoNext = !state.isCurrentMonth,
                            onPrev = vm::previousMonth,
                            onNext = vm::nextMonth,
                            onClick = { detail = ProductionDetail.Month }
                        )
                    }

                    // ---------- Production History (opens on yesterday) ----------
                    item {
                        Surface(
                            onClick = {
                                detail = ProductionDetail.Day(today.minusDays(1))
                            },
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Production History",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = Burgundy
                                    )
                                    Text(
                                        "Yesterday and older days, date by date",
                                        fontSize = 13.sp,
                                        color = WarmGrey
                                    )
                                }
                                Text("›", fontSize = 26.sp, color = WarmGrey)
                            }
                        }
                    }

                    // ---------- Graph ----------
                    item {
                        ProductionGraph(
                            selectedLoom = state.graphLoom.coerceIn(1, loomCount),
                            points = state.graphPoints,
                            onSelectLoom = vm::selectGraphLoom,
                            loomCount = loomCount
                        )
                    }

                    // ---------- Report download (at the very end) ----------
                    item {
                        ReportCard(
                            entries = state.entries,
                            weekStart = state.weekStart,
                            month = state.month,
                            loomCount = loomCount
                        )
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    } else {
        when (currentDetail) {
            is ProductionDetail.Week -> PeriodDetailScreen(
                title = "Week Production",
                periodLabel = prodWeekRange(state.weekStart),
                totals = state.weekTotals,
                canGoNext = !state.isCurrentWeek,
                onPrev = vm::previousWeek,
                onNext = vm::nextWeek,
                onBack = { detail = null }
            )

            is ProductionDetail.Month -> PeriodDetailScreen(
                title = "Month Production",
                periodLabel = state.month.format(monthFormat),
                totals = state.monthTotals,
                canGoNext = !state.isCurrentMonth,
                onPrev = vm::previousMonth,
                onNext = vm::nextMonth,
                onBack = { detail = null }
            )

            // Production History (unchanged)
            is ProductionDetail.Day -> HistoryScreen(
                date = currentDetail.date,
                today = today,
                entries = state.entries.filter { it.date == currentDetail.date.toString() },
                onDateChange = { picked ->
                    detail = ProductionDetail.Day(if (picked.isAfter(today)) today else picked)
                },
                onBack = { detail = null },
                onOpenLoom = { loom -> openSheet(loom, currentDetail.date) },
                loomCount = loomCount
            )
        }
    }

    if (showDayPicker) {
        PickDateDialog(
            initial = viewDate,
            onPicked = { viewDate = if (it.isAfter(today)) today else it },
            onDismiss = { showDayPicker = false }
        )
    }

    if (showSheet) {
        AddEntrySheet(
            entries = state.entries,
            initialLoom = sheetLoom,
            initialDate = sheetDate,
            saving = state.saving,
            loomCount = loomCount,
            canDelete = !weaverMode,
            onSave = { loom, date, sarees ->
                vm.save(loom, date, sarees, userName)
                showSheet = false
            },
            onDelete = { entry ->
                vm.delete(entry)
                showSheet = false
            },
            onDismiss = { showSheet = false }
        )
    }

    if (!weaverMode && showAddLoom) {
        AlertDialog(
            onDismissRequest = { showAddLoom = false },
            containerColor = Ivory,
            title = { Text("Add Loom ${loomCount + 1}", color = Burgundy) },
            text = {
                Text(
                    "A new loom will be added for everyone. You can then enter its " +
                            "daily production like the other looms."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showAddLoom = false
                    vm.addLoom(userName)
                }) { Text("Add", color = Burgundy) }
            },
            dismissButton = {
                TextButton(onClick = { showAddLoom = false }) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        )
    }

    if (!weaverMode && showRemoveLoom) {
        AlertDialog(
            onDismissRequest = { showRemoveLoom = false },
            containerColor = Ivory,
            title = { Text("Remove Loom $loomCount", color = Burgundy) },
            text = {
                Text(
                    "Loom $loomCount has no production entries. It will be removed for " +
                            "everyone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveLoom = false
                    vm.removeLoom(userName)
                }) { Text("Remove", color = Burgundy) }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveLoom = false }) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        )
    }
}

@Composable
private fun LoomCard(
    modifier: Modifier,
    loom: Int,
    dayName: String,
    dayValue: Int?,
    week: Int?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = LoomBoxColor,
        border = BorderStroke(1.dp, LoomBoxBorder),
        shadowElevation = 2.dp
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
            if (week != null) {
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
}