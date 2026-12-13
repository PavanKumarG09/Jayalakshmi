@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.jayalakshmi.presentation.cutting

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val dayFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

fun money(v: Double): String {
    val whole = v == Math.floor(v)
    val loc = Locale.forLanguageTag("en-IN")
    return "₹" + if (whole) String.format(loc, "%,.0f", v) else String.format(loc, "%,.2f", v)
}

fun LocalDate.pretty(): String = format(dayFmt)

private fun dayLabel(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        today.plusDays(1) -> "Tomorrow"
        else -> d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    }
}

@Composable
fun CuttingScreen(userName: String = "", vm: CuttingViewModel = viewModel()) {
    val context = LocalContext.current

    val date by vm.selectedDate.collectAsState()
    val entriesState by vm.entries.collectAsState()
    val loadError by vm.loadError.collectAsState()
    val monthEntries by vm.monthEntries.collectAsState()
    val currentMonthEntries by vm.currentMonthEntries.collectAsState()
    val spendMonth by vm.spendMonth.collectAsState()
    val saving by vm.saving.collectAsState()
    val message by vm.message.collectAsState()

    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CuttingEntry?>(null) }
    var openedId by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<CuttingEntry?>(null) }

    val entries = entriesState ?: emptyList()
    val loading = entriesState == null && !loadError
    val opened = entries.firstOrNull { it.id == openedId }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.messageShown()
        }
    }

    BackHandler(enabled = showForm) {
        showForm = false
        editing = null
    }
    BackHandler(enabled = !showForm && openedId != null) { openedId = null }

    if (showForm) {
        CuttingEntryPage(
            existing = editing,
            defaultDate = date,
            saving = saving,
            onBack = { showForm = false; editing = null },
            onSave = { supplier, count, price, d, paid ->
                val e = editing
                val done: (Boolean) -> Unit = { ok ->
                    if (ok) {
                        showForm = false
                        editing = null
                    }
                }
                if (e == null) vm.addEntry(supplier, count, price, d, paid, userName, done)
                else vm.updateEntry(e.id, supplier, count, price, d, done)
            }
        )
    } else if (opened != null) {
        val payments = remember(opened.id) { vm.observePayments(opened.id) }
        CuttingDetailPage(
            entry = opened,
            payments = payments,
            saving = saving,
            onBack = { openedId = null },
            onEdit = { editing = opened; showForm = true },
            onDelete = { deleteTarget = opened },
            onAddPayment = { amount -> vm.addPayment(opened.id, amount, userName) }
        )
    } else {
        CuttingList(
            date = date,
            entries = entries,
            loading = loading,
            loadError = loadError,
            ym = spendMonth,
            monthEntries = monthEntries,
            currentMonthEntries = currentMonthEntries,
            onDate = vm::selectDate,
            onMonth = vm::changeMonth,
            onAdd = { editing = null; showForm = true },
            onOpen = { openedId = it.id },
            onDelete = { deleteTarget = it }
        )
    }

    deleteTarget?.let { t ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Color.White,
            title = {
                Text("Delete this cutting entry?", fontFamily = CutSerif, fontSize = 18.sp)
            },
            text = {
                Text(
                    "${t.supplierName} · ${money(t.totalAmount)}\nThe entry and its payment history will be removed.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        vm.deleteEntry(t.id) { ok ->
                            if (ok) {
                                if (openedId == t.id) openedId = null
                                deleteTarget = null
                            }
                        }
                    }
                ) { Text("Delete", color = StatusPending) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        )
    }
}

@Composable
private fun CuttingList(
    date: LocalDate,
    entries: List<CuttingEntry>,
    loading: Boolean,
    loadError: Boolean,
    ym: YearMonth,
    monthEntries: List<CuttingEntry>,
    currentMonthEntries: List<CuttingEntry>,
    onDate: (LocalDate) -> Unit,
    onMonth: (YearMonth) -> Unit,
    onAdd: () -> Unit,
    onOpen: (CuttingEntry) -> Unit,
    onDelete: (CuttingEntry) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    val day = entries.toSummary()
    val month = monthEntries.toSummary()
    val now = currentMonthEntries.toSummary()

    Box(modifier = Modifier.fillMaxSize().background(Ivory)) {
        Column(modifier = Modifier.fillMaxSize()) {
            CutHeader("Cutting", "Supplier  ·  Sarees  ·  Payments")

            LazyColumn(
                contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Add Cutting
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
                        Text("Add Cutting", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // Total / Paid / Due of the selected date
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CutStatCard("Total", money(day.total), CutTotalText, CutTotalTint)
                        CutStatCard("Paid", money(day.paid), CutPaidText, CutPaidTint)
                        CutStatCard("Due", money(day.balance), CutDueText, CutDueTint)
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // 2. Date navigator (Today / Yesterday / any date)
                item {
                    DateNavigator(
                        date = date,
                        onChange = onDate,
                        onPick = { showPicker = true }
                    )
                    Spacer(Modifier.height(14.dp))
                }

                // 3. Entries of the selected date
                when {
                    loading -> item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(color = Burgundy) }
                    }

                    loadError -> item {
                        Text(
                            "Could not load cutting entries. Check internet and Firestore rules.",
                            color = StatusPending,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(32.dp)
                        )
                    }

                    entries.isEmpty() -> item {
                        val title = when (date) {
                            LocalDate.now() -> "No cutting entries today"
                            LocalDate.now().minusDays(1) -> "No cutting entries yesterday"
                            else -> "No cutting entries on ${date.pretty()}"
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
                                fontFamily = CutSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = Burgundy,
                                textAlign = TextAlign.Center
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

                    else -> items(entries, key = { it.id }) { e ->
                        CuttingCard(e, onDelete = { onDelete(e) }) { onOpen(e) }
                    }
                }

                // 4. Monthly spend
                item {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        shadowElevation = 4.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Monthly spend",
                                fontFamily = CutSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                                color = Charcoal
                            )
                            Spacer(Modifier.height(6.dp))
                            CutMonthNav(ym, onMonth)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                money(month.total),
                                fontFamily = CutSerif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = Burgundy,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "spent on cutting",
                                color = WarmGrey,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = CutBorder)
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CutLabelValue("Total sarees given for cutting", month.sarees.toString())
                                CutLabelValue("Total amount", money(month.total))
                                CutLabelValue("Total amount paid", money(month.paid))
                                CutLabelValue("Total balance pending", money(month.balance), bold = true)
                            }
                        }
                    }
                }

                // 5. Monthly report (follows the month above)
                item {
                    MonthlyReportCard(ym, monthEntries)
                }

                // Bottom line: DEC – ₹X SPENT
                item {
                    val mon = YearMonth.now().month
                        .getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
                    Text(
                        "$mon – ${money(now.total)} SPENT",
                        fontFamily = CutSerif,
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
        CuttingDatePickerDialog(
            initial = date,
            onPick = { onDate(it); showPicker = false },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
private fun DateNavigator(
    date: LocalDate,
    onChange: (LocalDate) -> Unit,
    onPick: () -> Unit
) {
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
                    fontFamily = CutSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = Burgundy
                )
                Text(date.pretty(), color = WarmGrey, fontSize = 14.sp)
            }

            IconButton(onClick = { onChange(date.plusDays(1)) }) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next day",
                    tint = Burgundy
                )
            }
        }
    }
}

@Composable
private fun CuttingCard(e: CuttingEntry, onDelete: () -> Unit, onClick: () -> Unit) {
    val due = e.balancePending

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
                        e.supplierName.take(1).uppercase(),
                        fontFamily = CutSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Burgundy
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        e.supplierName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = Charcoal,
                        maxLines = 1
                    )
                    Text(
                        "${e.sareeCount} sarees  ·  ${money(e.pricePerSaree)} each",
                        color = WarmGrey,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
                CutStatusPill(e)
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
                CutAmountCol("Total", money(e.totalAmount), CutTotalText)
                CutAmountCol("Paid", money(e.amountPaid), CutPaidText)
                CutAmountCol("Due", money(due), if (due > 0) CutDueText else CutPaidText)
            }

            Spacer(Modifier.height(8.dp))

            // Date (left) and Delete (bottom-right corner)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Given on ${LocalDate.parse(e.dateKey).pretty()}",
                        color = WarmGrey,
                        fontSize = 12.sp
                    )
                    if (e.createdBy.isNotBlank()) {
                        Text(
                            "Recorded by ${e.createdBy}",
                            color = WarmGrey,
                            fontSize = 12.sp
                        )
                    }
                }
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

@Composable
private fun MonthlyReportCard(ym: YearMonth, list: List<CuttingEntry>) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Monthly report",
                fontFamily = CutSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = Charcoal
            )
            Text(
                ym.title(),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = Burgundy,
                modifier = Modifier.padding(top = 2.dp)
            )

            if (list.isEmpty()) {
                Text(
                    "No cutting entries this month",
                    color = WarmGrey,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                )
            } else {
                Spacer(Modifier.height(12.dp))
                list.groupBy { it.supplierName.trim().lowercase() }.values.forEach { group ->
                    SupplierBlock(group)
                    Spacer(Modifier.height(10.dp))
                }

                val all = list.toSummary()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CutTotalTint)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Overall monthly expenditure", color = WarmGrey, fontSize = 11.sp)
                    Text(
                        money(all.total),
                        fontFamily = CutSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = CutTotalText
                    )
                    CutLabelValue("Total sarees given", all.sarees.toString())
                    CutLabelValue("Total paid", money(all.paid))
                    CutLabelValue("Total balance pending", money(all.balance), bold = true)
                }
            }
        }
    }
}

@Composable
private fun SupplierBlock(group: List<CuttingEntry>) {
    val s = group.toSummary()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Ivory)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            group.first().supplierName,
            fontFamily = CutSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = Burgundy
        )
        group.forEach { e ->
            Text(
                "${LocalDate.parse(e.dateKey).pretty()}:  ${e.sareeCount} × ${money(e.pricePerSaree)} = ${money(e.totalAmount)}",
                fontSize = 12.sp,
                color = WarmGrey
            )
        }
        HorizontalDivider(color = CutBorder, modifier = Modifier.padding(vertical = 2.dp))
        CutLabelValue("Sarees given", s.sarees.toString())
        CutLabelValue("Cutting charges", money(s.total), bold = true)
        CutLabelValue("Paid", money(s.paid))
        CutLabelValue("Balance pending", money(s.balance))
    }
}

@Composable
fun CuttingDatePickerDialog(
    initial: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val st = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                st.selectedDateMillis?.let {
                    onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                }
            }) { Text("OK", color = Burgundy) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WarmGrey) }
        }
    ) { DatePicker(state = st) }
}