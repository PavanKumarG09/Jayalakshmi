package com.example.jayalakshmi.presentation.polishing

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jayalakshmi.data.PolishCollection
import com.example.jayalakshmi.data.PolishingBatch
import com.example.jayalakshmi.presentation.production.PickDateDialog
import com.example.jayalakshmi.presentation.production.entryDateFormat
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val smallDateFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
private val headingDateFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val monthFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

@Composable
fun PolishingScreen(
    userName: String,
    vm: PolishingViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showGive by remember { mutableStateOf(false) }
    var showDayPicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            if (it in SUCCESS_MESSAGES) showGive = false
            vm.messageShown()
        }
    }

    if (state.openId != null) {
        BatchDetailScreen(
            state = state,
            vm = vm,
            userName = userName,
            onBack = { vm.close() }
        )
        return
    }

    val today = LocalDate.now()
    val date = state.selectedDate
    val isToday = date == today
    val isYesterday = date == today.minusDays(1)
    val day = state.dayReport(date)
    val yetToGive = maxOf(0, day.produced - day.given)

    val dayLabel = when {
        isToday -> "Today"
        isYesterday -> "Yesterday"
        else -> date.format(entryDateFormat)
    }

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
                    "Polishing",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = Ivory
                )
                Text(
                    "Give  •  Pay  •  Collect",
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
            // ---------- Give button ----------
            item {
                Button(
                    onClick = { showGive = true },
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
                    Text("Give sarees for polishing", fontSize = 16.sp)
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
                    Text("Could not load data: $err", color = StatusPending, fontSize = 13.sp)
                }
            }

            // ---------- Calendar (the only date selector) ----------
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
                        IconButton(onClick = { vm.setDate(date.minusDays(1)) }) {
                            Icon(Icons.Default.ChevronLeft, "Previous day", tint = Burgundy)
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
                                if (isToday || isYesterday) date.format(smallDateFmt)
                                else "Tap to pick a date",
                                fontSize = 11.sp,
                                color = WarmGrey
                            )
                        }
                        IconButton(
                            onClick = { vm.setDate(date.plusDays(1)) },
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
            }

            // ---------- All 6 Looms Together (selected date) ----------
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "All 6 Looms Together",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Burgundy
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Produced", "${day.produced}", Modifier.weight(1f))
                            StatTile("Given", "${day.given}", Modifier.weight(1f))
                            StatTile(
                                "Yet to give", "$yetToGive",
                                Modifier.weight(1f), valueColor = AntiqueGold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile(
                                "Collected", "${day.collected}",
                                Modifier.weight(1f), valueColor = StatusPaid
                            )
                            StatTile(
                                "At polishing shop", "${day.atShop}",
                                Modifier.weight(1f),
                                valueColor = if (day.atShop > 0) AtPolishingColor else StatusPaid
                            )
                        }
                    }
                }
            }

            // ---------- Transactions heading ----------
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(AntiqueGold)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (isToday) "Today's Transactions"
                        else "${date.format(headingDateFmt)} Transactions",
                        modifier = Modifier.weight(1f),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        color = Burgundy
                    )
                    if (day.batches.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(SoftBeige)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "${day.batches.size}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Burgundy
                            )
                        }
                    }
                }
            }
            if (day.batches.isEmpty()) {
                item {
                    Text(
                        "No sarees were given for polishing on this date.",
                        color = WarmGrey,
                        fontSize = 13.sp
                    )
                }
            } else {
                items(day.batches, key = { "d_" + it.id }) { b ->
                    TransactionCard(
                        b = b,
                        collections = state.dayCollections[b.id].orEmpty(),
                        highlightPaid = isToday
                    ) { vm.open(b.id) }
                }
            }

            // ---------- Loom-wise tracking (production only) ----------
            item {
                Column {
                    Text(
                        "Loom-wise tracking",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Burgundy
                    )
                    Text(
                        "Production of each loom. Polishing is tracked for all looms together.",
                        fontSize = 12.sp,
                        color = WarmGrey
                    )
                }
            }
            item {
                val tracking = state.tracking(date)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (row in 0..2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (col in 0..1) {
                                val t = tracking[row * 2 + col]
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(24.dp),
                                    color = Color.White,
                                    shadowElevation = 4.dp
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            "Loom ${t.loom}",
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = Burgundy
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(dayLabel, fontSize = 12.sp, color = WarmGrey)
                                        Text(
                                            "${t.producedOnDate}",
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 24.sp,
                                            color = Charcoal
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Total produced ${t.produced}",
                                            fontSize = 12.sp,
                                            color = AntiqueGold,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------- Monthly summary (boxes only, no batch lists) ----------
            item {
                MonthlySummary(state = state, date = date)
            }

            // ---------- Monthly report (PDF download) ----------
            item {
                PolishingReportCard(
                    report = state.report,
                    loading = state.reportLoading,
                    onBuild = vm::loadReport,
                    onClear = vm::clearReport
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showDayPicker) {
        PickDateDialog(
            initial = date,
            onPicked = { vm.setDate(it) },
            onDismiss = { showDayPicker = false }
        )
    }

    if (showGive) {
        GiveSheet(
            state = state,
            initialDate = date,
            userName = userName,
            onSave = { d, qty, type, shop, paidNow, mode, note ->
                vm.createBatch(d, qty, type, shop, paidNow, mode, note, userName)
            },
            onDismiss = { showGive = false }
        )
    }
}

/** Five summary boxes for the month of the selected date. No batch records. */
@Composable
private fun MonthlySummary(state: PolishingUiState, date: LocalDate) {
    val month = YearMonth.from(date)
    val prefix = month.toString() // "2026-12"
    val produced = state.production.filter { it.date.startsWith(prefix) }.sumOf { it.sarees }
    val monthBatches = state.batches.filter { it.date.startsWith(prefix) }
    val given = monthBatches.sumOf { it.quantity }
    val cost = monthBatches.sumOf { it.totalAmount }
    val paid = monthBatches.sumOf { it.paidAmount }
    val due = state.batches.sumOf { it.totalAmount - it.paidAmount }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                "Monthly summary",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Burgundy
            )
            Text(month.format(monthFmt), fontSize = 12.sp, color = WarmGrey)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Total Sarees Produced", "$produced", Modifier.weight(1f))
                StatTile("Total Sarees Given", "$given", Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Total Polishing Cost", rupee(cost), Modifier.weight(1f))
                StatTile(
                    "Total Amount Paid", rupee(paid), Modifier.weight(1f),
                    valueColor = StatusPaid
                )
            }
            Spacer(Modifier.height(8.dp))
            StatTile(
                "Total Due", rupee(due), Modifier.fillMaxWidth(),
                valueColor = if (due > 0L) StatusPending else StatusPaid
            )
        }
    }
}

// =====================================================================
//  Transaction card
// =====================================================================
// =====================================================================
//  Transaction card
// =====================================================================

private val RoseSoft = Color(0xFFF7E6E8)
private val GreenSoft = Color(0xFFE4F0E9)
private val GreenDeep = Color(0xFF1F5A40)

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = Burgundy
    )
}

/** Plain label on the left, value on the right. */
@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: Color = Charcoal,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = WarmGrey, modifier = Modifier.weight(1f))
        Text(
            value,
            fontSize = 15.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}

/** Label on the left, amount on the right inside a soft coloured band. */
@Composable
private fun AmountBand(
    label: String,
    value: String,
    background: Color,
    textColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
        Text(
            value,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.End
        )
    }
}

/** Small tile: caption on top, a soft pill with a dot below. */
@Composable
private fun StatusTile(
    caption: String,
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SoftBeige.copy(alpha = 0.45f))
            .padding(12.dp)
    ) {
        Text(caption, fontSize = 11.sp, color = WarmGrey)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(color.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = lerp(color, Color.Black, 0.25f)
            )
        }
    }
}

@Composable
private fun PersonRow(
    caption: String,
    name: String,
    color: Color,
    active: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = if (active) 0.13f else 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.trim().take(1).uppercase().ifBlank { "-" },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(caption, fontSize = 11.sp, color = WarmGrey)
            Text(
                name,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = color
            )
        }
    }
}

/** One polishing transaction: Polishing Details, then Collection Details. */
@Composable
private fun TransactionCard(
    b: PolishingBatch,
    collections: List<PolishCollection>,
    highlightPaid: Boolean,
    onClick: () -> Unit
) {
    val collectors = activeCollections(collections)
        .map { it.collectedBy }
        .filter { it.isNotBlank() }
        .distinct()
    val ps = b.payStatus()
    val cs = b.collectStatus()
    val noBalance = b.balance() <= 0L
    val collectedText = if (collectors.isEmpty()) "Not collected yet" else collectors.joinToString(", ")

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {

            // ----- Top: given by + batch number -----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SoftBeige.copy(alpha = 0.45f))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    PersonRow(
                        caption = "Given by",
                        name = b.givenBy.ifBlank { "-" },
                        color = GivenByColor,
                        active = true
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SoftBeige)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        if (b.loomNumber > 0) "${b.batchNo} • Loom ${b.loomNumber}" else b.batchNo,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Burgundy
                    )
                }
            }

            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {

                // ----- Polishing details -----
                SectionLabel("Polishing details")
                Spacer(Modifier.height(8.dp))
                DetailRow("Shop", b.provider.ifBlank { "-" }, bold = true)
                DetailRow("Sarees given", "${b.quantity}", bold = true)
                // Old records have no polish type, so this row is skipped for them
                if (b.polishType.isNotBlank()) {
                    DetailRow(
                        "Polish type",
                        if (b.ratePerSaree > 0L) "${b.polishType}"
                        else b.polishType,
                        valueColor = Burgundy,
                        bold = true
                    )
                }
                DetailRow(
                    "Total cost", rupee(b.totalAmount),
                    valueColor = Charcoal, bold = true
                )
                Spacer(Modifier.height(4.dp))
                AmountBand("Amount paid", rupee(b.paidAmount), GreenSoft, GreenDeep)
                AmountBand(
                    "Remaining balance", rupee(b.balance()),
                    if (noBalance) GreenSoft else RoseSoft,
                    if (noBalance) GreenDeep else BurgundyDark
                )

                // ----- Divider with a small diamond -----
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(SoftBeige)
                    )
                    Text(
                        "  ◆  ",
                        fontSize = 10.sp,
                        color = AntiqueGold
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(SoftBeige)
                    )
                }
                Spacer(Modifier.height(14.dp))

                // ----- Collection details (light, white card) -----
                SectionLabel("Collection details")
                Spacer(Modifier.height(10.dp))
                PersonRow(
                    caption = "Collected by",
                    name = collectedText,
                    color = if (collectors.isEmpty()) WarmGrey else CollectedByColor,
                    active = collectors.isNotEmpty()
                )
                Spacer(Modifier.height(8.dp))
                DetailRow("Sarees collected", "${b.collectedQty}", GreenDeep, bold = true)
                if (b.remaining() > 0) {
                    DetailRow(
                        "Remaining at shop", "${b.remaining()}",
                        AtPolishingColor, bold = true
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusTile(
                        "Collection status",
                        collectStatusText(cs),
                        collectStatusColor(cs),
                        Modifier.weight(1f)
                    )
                    StatusTile(
                        "Payment status",
                        payStatusText(ps),
                        payStatusColor(ps),
                        Modifier.weight(1f)
                    )
                }
            }
        }
    }
}