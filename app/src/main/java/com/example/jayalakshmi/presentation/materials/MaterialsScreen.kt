@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.jayalakshmi.presentation.materials

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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

private val TINT_PURCHASED = Color(0xFFF6E6EA)
private val TINT_PAID = Color(0xFFE4F2EA)
private val TINT_DUE = Color(0xFFFBEFD9)

private fun dayLabel(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> showDate(d)
    }
}

@Composable
fun MaterialsScreen(userName: String, vm: MaterialsViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var showForm by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<MaterialPurchase?>(null) }
    var deleteTarget by remember { mutableStateOf<MaterialPurchase?>(null) }
    var dateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var monthIso by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.messageShown()
        }
    }

    // Close the delete popup once the purchase is really gone
    LaunchedEffect(state.purchases) {
        deleteTarget?.let { t ->
            if (state.purchases.none { it.id == t.id }) deleteTarget = null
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
            onDelete = { deleteTarget = opened },
            onAddPayment = { amount, date, note ->
                vm.addPayment(opened.id, amount, date, note, userName)
            },
            onReverse = { paymentId, note ->
                vm.reversePayment(opened.id, paymentId, note, userName)
            }
        )
    } else {
        MaterialsList(
            state = state,
            vm = vm,
            date = LocalDate.parse(dateIso),
            onDate = { d ->
                val today = LocalDate.now()
                dateIso = (if (d.isAfter(today)) today else d).toString()
            },
            ym = YearMonth.parse(monthIso),
            onYm = { monthIso = it.toString() },
            onAdd = {
                editTarget = null
                showForm = true
            },
            onDelete = { deleteTarget = it }
        )
    }

    if (showForm) {
        PurchaseSheet(
            existing = editTarget,
            state = state,
            userName = userName,
            onSave = { date, material, supplier, qty, unit, price, total, buyer, note, balance ->
                val e = editTarget
                if (e == null) {
                    vm.addPurchase(
                        date, material, supplier, qty, unit, price, total, buyer, note,
                        balance, userName
                    )
                } else {
                    vm.updatePurchase(
                        e.id, date, material, supplier, qty, unit, price, total, buyer,
                        note, userName
                    )
                }
            },
            onDismiss = { showForm = false }
        )
    }

    deleteTarget?.let { p ->
        DeletePurchaseDialog(
            purchase = p,
            saving = state.saving,
            onConfirm = { vm.deletePurchase(p.id) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun MaterialsList(
    state: MaterialsUiState,
    vm: MaterialsViewModel,
    date: LocalDate,
    onDate: (LocalDate) -> Unit,
    ym: YearMonth,
    onYm: (YearMonth) -> Unit,
    onAdd: () -> Unit,
    onDelete: (MaterialPurchase) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    val shown = state.filtered.filter { it.date == date.toString() }
    val shownTotal = shown.sumOf { it.totalAmount }
    val shownPaid = shown.sumOf { it.paidAmount }
    val shownDue = shownTotal - shownPaid

    val monthList = MaterialReportBuilder.forMonth(state.purchases, ym)
    val monthTotal = monthList.sumOf { it.totalAmount }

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
                        "Warp  ·  Cone  ·  Weaving Jari  ·  Other",
                        color = AntiqueGold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Add purchase (first section)
                item {
                    Button(
                        onClick = onAdd,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Burgundy,
                            contentColor = Ivory
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(54.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add purchase", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // 2. Purchased / Paid / Due for the selected date
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryCard("Purchased", rupees(shownTotal), Burgundy, TINT_PURCHASED)
                        SummaryCard("Paid", rupees(shownPaid), StatusPaid, TINT_PAID)
                        SummaryCard(
                            "Due", rupees(shownDue),
                            if (shownDue > 0) StatusPending else StatusPaid, TINT_DUE
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // 3. Date navigator
                item {
                    DateNavigator(
                        date = date,
                        onChange = onDate,
                        onPick = { showPicker = true }
                    )
                    Spacer(Modifier.height(14.dp))
                }

                // Material filter
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        FieldLabel("Material")
                        ChipRow {
                            SelectChip("All", state.filterMaterial == null) {
                                vm.setFilterMaterial(null)
                            }
                            (MaterialPurchase.MATERIALS + MaterialPurchase.OTHER).forEach { m ->
                                SelectChip(m, state.filterMaterial == m) {
                                    vm.setFilterMaterial(m)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }

                // 4. Purchases of the selected date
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
                        val title = when (date) {
                            LocalDate.now() -> "No purchases today"
                            LocalDate.now().minusDays(1) -> "No purchases yesterday"
                            else -> "No purchases on ${showDate(date)}"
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
                                "Use the arrows above to see other dates.",
                                color = WarmGrey,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    else -> items(shown, key = { it.id }) { p ->
                        PurchaseCard(p, onDelete = { onDelete(p) }) { vm.open(p.id) }
                    }
                }

                // 5a. Monthly spend (above the report)
                item {
                    Spacer(Modifier.height(10.dp))
                    MonthlySpendCard(ym = ym, total = monthTotal, onChange = onYm)
                }

                // 5b. Monthly report (follows the month above)
                item {
                    MonthlyReportCard(state.purchases, ym)
                }

                // Bottom summary: DEC – ₹25,000 SPENT
                item {
                    val now = YearMonth.now()
                    val nowTotal = MaterialReportBuilder
                        .forMonth(state.purchases, now)
                        .sumOf { it.totalAmount }
                    val mon = now.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
                    Text(
                        "$mon – ${rupees(nowTotal)} SPENT",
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
    }

    if (showPicker) {
        val st = rememberDatePickerState(
            initialSelectedDateMillis =
                date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let {
                        onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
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
private fun DateNavigator(
    date: LocalDate,
    onChange: (LocalDate) -> Unit,
    onPick: () -> Unit
) {
    val canNext = date.isBefore(LocalDate.now())

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        shape = RoundedCornerShape(28.dp),
        color = SoftBeige
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onChange(date.minusDays(1)) }) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous day",
                    tint = Burgundy
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onPick() }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    dayLabel(date),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = Burgundy
                )
                Text(showDate(date), color = WarmGrey, fontSize = 14.sp)
            }

            IconButton(
                onClick = { onChange(date.plusDays(1)) },
                enabled = canNext
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next day",
                    tint = if (canNext) Burgundy else WarmGrey.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun RowScope.SummaryCard(label: String, value: String, color: Color, tint: Color) {
    Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(18.dp),
        color = tint,
        shadowElevation = 2.dp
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
private fun MonthlySpendCard(ym: YearMonth, total: Long, onChange: (YearMonth) -> Unit) {
    val canNext = ym < YearMonth.now()

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Monthly spend",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = Charcoal
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onChange(ym.minusMonths(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month", tint = Burgundy)
                }
                Text(
                    MaterialReportBuilder.monthName(ym),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = Burgundy,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onChange(ym.plusMonths(1)) }, enabled = canNext) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month",
                        tint = if (canNext) Burgundy else WarmGrey.copy(alpha = 0.4f)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                rupees(total),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = Burgundy,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "spent on raw materials",
                color = WarmGrey,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RowScope.AmountCol(label: String, value: String, color: Color) {
    Column(modifier = Modifier.weight(1f)) {
        Text(label, color = WarmGrey, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun PurchaseCard(p: MaterialPurchase, onDelete: () -> Unit, onClick: () -> Unit) {
    val due = p.balance()

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 16.dp, bottom = 6.dp)) {
            Row(
                modifier = Modifier.padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(SoftBeige),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        p.material.take(1).uppercase(),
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
                        fontSize = 17.sp,
                        color = Charcoal,
                        maxLines = 1
                    )
                    Text(
                        "${fmtQty(p.quantity)} ${p.unit}  ·  ${p.supplier}",
                        color = WarmGrey,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
                PurchaseStatusChip(p.status())
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Ivory)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                AmountCol("Total", rupees(p.totalAmount), Burgundy)
                AmountCol("Paid", rupees(p.paidAmount), StatusPaid)
                AmountCol("Due", rupees(due), if (due > 0) StatusPending else StatusPaid)
            }

            Spacer(Modifier.height(8.dp))

            // Bottom row: who recorded it (left) and Delete (bottom-right corner)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Recorded by ${p.createdBy}",
                    color = WarmGrey,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onDelete,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = StatusPending,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Delete",
                        color = StatusPending,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}