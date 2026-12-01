@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.jayalakshmi.presentation.materials

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jayalakshmi.data.MaterialPurchase
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MaterialsScreen(userName: String, vm: MaterialsViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var showForm by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<MaterialPurchase?>(null) }
    var day by rememberSaveable { mutableStateOf("TODAY") }
    var pickedIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.messageShown()
        }
    }

    BackHandler(enabled = state.openId != null) { vm.close() }

    val opened = state.opened
    if (opened != null) {
        PurchaseDetail(
            purchase = opened,
            state = state,
            userName = userName,
            onBack = { vm.close() },
            onEdit = {
                editTarget = opened
                showForm = true
            },
            onAddPayment = { amount, date, mode, note ->
                vm.addPayment(opened.id, amount, date, mode, note, userName)
            },
            onReverse = { paymentId, note ->
                vm.reversePayment(opened.id, paymentId, note, userName)
            }
        )
    } else {
        MaterialsList(
            state = state,
            vm = vm,
            day = day,
            pickedIso = pickedIso,
            onDay = { day = it },
            onPick = { iso ->
                pickedIso = iso
                day = "PICK"
            },
            onAdd = {
                editTarget = null
                showForm = true
            }
        )
    }

    if (showForm) {
        PurchaseSheet(
            existing = editTarget,
            state = state,
            userName = userName,
            onSave = { date, material, supplier, qty, unit, total, buyer, note ->
                val e = editTarget
                if (e == null) {
                    vm.addPurchase(date, material, supplier, qty, unit, total, buyer, note, userName)
                } else {
                    vm.updatePurchase(
                        e.id, date, material, supplier, qty, unit, total, buyer, note, userName
                    )
                }
            },
            onDismiss = { showForm = false }
        )
    }
}

@Composable
private fun MaterialsList(
    state: MaterialsUiState,
    vm: MaterialsViewModel,
    day: String,
    pickedIso: String,
    onDay: (String) -> Unit,
    onPick: (String) -> Unit,
    onAdd: () -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val targetDate: String? = when (day) {
        "TODAY" -> today.toString()
        "YESTERDAY" -> today.minusDays(1).toString()
        "PICK" -> pickedIso
        else -> null
    }
    val shown = state.filtered.filter { targetDate == null || it.date == targetDate }
    val shownTotal = shown.sumOf { it.totalAmount }
    val shownPaid = shown.sumOf { it.paidAmount }
    val shownDue = shownTotal - shownPaid

    Box(modifier = Modifier.fillMaxSize().background(Ivory)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(Brush.verticalGradient(listOf(Burgundy, BurgundyDark)))
            ) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 24.dp)
                ) {
                    Text(
                        "Raw Materials",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = Ivory
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Warp  ·  Threads  ·  Cone  ·  Kalabath",
                        color = AntiqueGold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(top = 18.dp, bottom = 100.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniStat("Purchased", rupees(shownTotal), Burgundy)
                        MiniStat("Paid", rupees(shownPaid), StatusPaid)
                        MiniStat(
                            "Due", rupees(shownDue),
                            if (shownDue > 0) StatusPending else StatusPaid
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }

                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        FieldLabel("Day")
                        ChipRow {
                            SelectChip("All", day == "ALL") { onDay("ALL") }
                            SelectChip("Today", day == "TODAY") { onDay("TODAY") }
                            SelectChip("Yesterday", day == "YESTERDAY") { onDay("YESTERDAY") }
                            SelectChip(
                                if (day == "PICK") showDate(pickedIso) else "Pick a date",
                                day == "PICK"
                            ) { showPicker = true }
                        }
                        Spacer(Modifier.height(12.dp))

                        FieldLabel("Material")
                        ChipRow {
                            SelectChip("All", state.filterMaterial == null) {
                                vm.setFilterMaterial(null)
                            }
                            MaterialPurchase.MATERIALS.forEach { m ->
                                SelectChip(m, state.filterMaterial == m) {
                                    vm.setFilterMaterial(m)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }

                if (targetDate != null) {
                    item {
                        val label = when (day) {
                            "TODAY" -> "Today"
                            "YESTERDAY" -> "Yesterday"
                            else -> "Selected date"
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = SoftBeige
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        label,
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = Burgundy
                                    )
                                    Text(showDate(targetDate), color = WarmGrey, fontSize = 13.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Spent", color = WarmGrey, fontSize = 11.sp)
                                    Text(
                                        rupees(shownTotal),
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = Burgundy
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }

                when {
                    state.loading -> item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(color = Burgundy) }
                    }

                    state.error != null -> item {
                        Text(
                            "Could not load purchases. Check internet and Firestore rules.",
                            color = StatusPending,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(32.dp)
                        )
                    }

                    shown.isEmpty() -> item {
                        val title = when (day) {
                            "TODAY" -> "No purchases today"
                            "YESTERDAY" -> "No purchases yesterday"
                            "PICK" -> "No purchases on this date"
                            else -> "No purchases yet"
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier.width(28.dp).height(3.dp)
                                    .clip(RoundedCornerShape(2.dp)).background(AntiqueGold)
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                title,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = Burgundy
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Tap Add purchase to record warp, threads, cone or kalabath.",
                                color = WarmGrey,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    else -> items(shown, key = { it.id }) { p ->
                        PurchaseCard(p) { vm.open(p.id) }
                    }
                }

                item {
                    Spacer(Modifier.height(10.dp))
                    MonthlyReportCard(state.purchases)
                }

                item {
                    val now = YearMonth.now()
                    val monthTotal = MaterialReportBuilder
                        .forMonth(state.purchases, now)
                        .sumOf { it.totalAmount }
                    val mon = now.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
                    Text(
                        "$mon – ${rupees(monthTotal)} SPENT",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Burgundy,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAdd,
            containerColor = Burgundy,
            contentColor = Ivory,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Add purchase", fontWeight = FontWeight.SemiBold)
        }
    }

    if (showPicker) {
        val st = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.parse(pickedIso)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let {
                        val d = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        onPick(d.toString())
                    }
                    showPicker = false
                }) { Text("OK", color = Burgundy) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        ) { DatePicker(state = st) }
    }
}

@Composable
private fun RowScope.MiniStat(label: String, value: String, color: Color) {
    Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Text(label, color = WarmGrey, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PurchaseCard(p: MaterialPurchase, onClick: () -> Unit) {
    val frac = if (p.totalAmount > 0)
        (p.paidAmount.toFloat() / p.totalAmount).coerceIn(0f, 1f) else 0f

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(SoftBeige),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        p.material.take(1),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Burgundy
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        p.material,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Charcoal
                    )
                    Text(p.supplier, color = WarmGrey, fontSize = 13.sp, maxLines = 1)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        rupees(p.totalAmount),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Burgundy
                    )
                    Spacer(Modifier.height(4.dp))
                    StatusChip(p.status())
                }
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { frac },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = Burgundy,
                trackColor = SoftBeige
            )
            Spacer(Modifier.height(8.dp))
            Row {
                Text(
                    "Paid ${rupees(p.paidAmount)}",
                    color = StatusPaid,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "Due ${rupees(p.balance())}",
                    color = if (p.balance() > 0) StatusPending else WarmGrey,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${showDate(p.date)}  ·  ${p.createdBy}  ·  ${fmtQty(p.quantity)} ${p.unit}",
                color = WarmGrey,
                fontSize = 12.sp
            )
        }
    }
}