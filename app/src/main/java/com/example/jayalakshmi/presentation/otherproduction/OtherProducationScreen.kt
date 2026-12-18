package com.example.jayalakshmi.presentation.otherproduction

import android.app.DatePickerDialog
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jayalakshmi.data.OtherEdit
import com.example.jayalakshmi.data.OtherEntry
import com.example.jayalakshmi.data.OtherPayment
import com.example.jayalakshmi.data.OtherProductionRepository
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.WarmGrey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

class OtherProductionViewModel : ViewModel() {
    val entries: StateFlow<List<OtherEntry>> = OtherProductionRepository.observeEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

private val INDIA: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()
private fun inr(v: Long): String = "₹" + NumberFormat.getNumberInstance(INDIA).format(v)
private fun signedInr(v: Long): String = if (v < 0) "-" + inr(-v) else "+" + inr(v)
private fun fmtDate(iso: String): String = try {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))
} catch (e: Exception) { iso }
private fun fmtDateTime(ms: Long): String =
    if (ms <= 0L) "just now"
    else SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(ms))

private fun pickDate(context: Context, initial: LocalDate, onPick: (LocalDate) -> Unit) {
    DatePickerDialog(
        context,
        { _, y, m, d -> onPick(LocalDate.of(y, m + 1, d)) },
        initial.year, initial.monthValue - 1, initial.dayOfMonth
    ).show()
}

@Composable
fun OtherProductionScreen(
    userName: String,
    onBack: () -> Unit,
    vm: OtherProductionViewModel = viewModel()
) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var month by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var showAdd by remember { mutableStateOf(false) }
    var payId by remember { mutableStateOf<String?>(null) }
    var editTarget by remember { mutableStateOf<OtherEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<OtherEntry?>(null) }

    val ym = YearMonth.parse(month)
    val monthEntries = entries.filter { it.date.startsWith(month) }
    val totSarees = monthEntries.sumOf { it.sarees }
    val totAmount = monthEntries.sumOf { it.totalAmount }
    val totPaid = monthEntries.sumOf { it.paidAmount }
    val totBalance = monthEntries.sumOf { it.balance }
    val overall = entries.sumOf { it.balance }
    val monthLabel = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

    Column(modifier = Modifier.fillMaxSize().background(Ivory)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(Brush.verticalGradient(listOf(Burgundy, BurgundyDark)))
        ) {
            Row(
                modifier = Modifier.statusBarsPadding().padding(horizontal = 14.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(42.dp).clip(CircleShape).clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = AntiqueGold)
                }
                Spacer(Modifier.size(8.dp))
                Column {
                    Text(
                        "Other Production",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Ivory
                    )
                    Text("Outside looms, weekly collections", fontSize = 12.sp, color = Ivory.copy(alpha = 0.85f))
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "‹",
                    fontSize = 32.sp,
                    color = Burgundy,
                    modifier = Modifier.clickable { month = ym.minusMonths(1).toString() }.padding(horizontal = 16.dp)
                )
                Text(
                    monthLabel,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = Charcoal
                )
                Text(
                    "›",
                    fontSize = 32.sp,
                    color = Burgundy,
                    modifier = Modifier.clickable { month = ym.plusMonths(1).toString() }.padding(horizontal = 16.dp)
                )
            }

            Surface(shape = RoundedCornerShape(22.dp), color = Color.White, shadowElevation = 4.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        "Monthly Overview",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Burgundy
                    )
                    Spacer(Modifier.height(10.dp))
                    SummaryRow("Sarees received", totSarees.toString())
                    SummaryRow("Total amount spent", inr(totAmount))
                    SummaryRow("Total paid", inr(totPaid))
                    SummaryRow("Outstanding (this month)", inr(totBalance), highlight = totBalance > 0)
                    SummaryRow("Overall outstanding", inr(overall), highlight = overall > 0)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { showAdd = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Add Entry")
                }
                OutlinedButton(
                    onClick = {
                        val where = OtherProductionPdf.save(context, ym, monthEntries, overall)
                        Toast.makeText(
                            context,
                            if (where != null) "PDF saved to $where" else "Could not create PDF",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Download PDF", color = Burgundy)
                }
            }

            if (monthEntries.isEmpty()) {
                Text(
                    "No collections recorded in $monthLabel.",
                    color = WarmGrey,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 20.dp).align(Alignment.CenterHorizontally)
                )
            }

            monthEntries.forEach { e ->
                EntryCard(
                    e,
                    onPay = { payId = e.id },
                    onEdit = { editTarget = e },
                    onDelete = { deleteTarget = e }
                )
            }
        }
    }

    if (showAdd) {
        AddEntryDialog(
            userName = userName,
            onDismiss = { showAdd = false },
            onSave = { date, from, sarees, total, paid, done ->
                OtherProductionRepository.addEntry(
                    date.toString(), from, sarees, total, paid, userName
                ) { ok ->
                    done()
                    if (ok) showAdd = false
                    else Toast.makeText(
                        context, "Could not save. Check internet and Firestore rules", Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    val payEntry = entries.firstOrNull { it.id == payId }
    if (payEntry != null) {
        PaymentDialog(
            entry = payEntry,
            onDismiss = { payId = null },
            onSave = { amount, date, done ->
                OtherProductionRepository.addPayment(
                    payEntry.id, amount, date.toString(), userName
                ) { err ->
                    done()
                    if (err == null) payId = null
                    else Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    editTarget?.let { target ->
        EditEntryDialog(
            entry = target,
            userName = userName,
            onDismiss = { editTarget = null },
            onSave = { date, from, sarees, total, paid, done ->
                OtherProductionRepository.editEntry(
                    target, date.toString(), from, sarees, total, paid, userName
                ) { err ->
                    done()
                    if (err == null) {
                        editTarget = null
                        Toast.makeText(context, "Entry updated", Toast.LENGTH_SHORT).show()
                    } else Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    deleteTarget?.let { target ->
        DeleteEntryDialog(
            entry = target,
            onDismiss = { deleteTarget = null },
            onConfirm = { done ->
                OtherProductionRepository.deleteEntry(target, userName) { err ->
                    done()
                    if (err == null) {
                        deleteTarget = null
                        Toast.makeText(context, "Entry deleted", Toast.LENGTH_SHORT).show()
                    } else Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
            }
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, color = Charcoal)
        Text(
            value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) Color(0xFFB3261E) else Burgundy
        )
    }
}

@Composable
private fun EntryCard(e: OtherEntry, onPay: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    var payments by remember { mutableStateOf<List<OtherPayment>>(emptyList()) }
    var edits by remember { mutableStateOf<List<OtherEdit>>(emptyList()) }

    DisposableEffect(e.id, open) {
        if (!open) return@DisposableEffect onDispose { }
        val regPay = OtherProductionRepository.observePayments(e.id) { payments = it }
        val regEdit = OtherProductionRepository.observeEdits(e.id) { edits = it }
        onDispose { regPay.remove(); regEdit.remove() }
    }

    Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 3.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    fmtDate(e.date),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Burgundy
                )
                Text("${e.sarees} sarees", fontWeight = FontWeight.SemiBold, color = AntiqueGold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Received from: " + e.receivedFrom.ifBlank { "Not recorded" },
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Charcoal
            )
            Spacer(Modifier.height(6.dp))
            SummaryRow("Total", inr(e.totalAmount))
            SummaryRow("Paid", inr(e.paidAmount))
            SummaryRow("Balance", inr(e.balance), highlight = e.balance > 0)
            Text("Recorded by ${e.recordedBy}", fontSize = 12.sp, color = WarmGrey)
            if (e.editCount > 0) {
                Text(
                    "Edited by ${e.lastEditedBy} on ${fmtDateTime(e.lastEditedAt)}",
                    fontSize = 12.sp,
                    color = WarmGrey
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { open = !open }) {
                    Text(if (open) "Hide details" else "View payments", color = Burgundy)
                }
                Row {
                    TextButton(onClick = onEdit) {
                        Text("Edit", color = Burgundy, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (e.balance > 0) {
                Button(
                    onClick = onPay,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
                ) { Text("Add Payment") }
            }

            if (open) {
                Spacer(Modifier.height(4.dp))
                if (payments.isEmpty()) {
                    Text("No payments yet", fontSize = 13.sp, color = WarmGrey)
                }
                payments.forEach { p ->
                    val adjust = p.type == "adjustment"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SoftBeige)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                fmtDate(p.date) + if (adjust) " · Adjustment" else "",
                                fontSize = 13.sp,
                                color = Charcoal
                            )
                            Text("by ${p.recordedBy}", fontSize = 11.sp, color = WarmGrey)
                        }
                        Text(
                            if (adjust) signedInr(p.amount) else inr(p.amount),
                            fontWeight = FontWeight.Bold,
                            color = Burgundy,
                            fontSize = 14.sp
                        )
                    }
                }

                if (edits.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Edit history",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Burgundy
                    )
                    edits.forEach { ed ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SoftBeige)
                                .padding(10.dp)
                        ) {
                            Text(
                                "${ed.editedBy} · ${fmtDateTime(ed.editedAt)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Charcoal
                            )
                            ed.changes.forEach { c ->
                                Text(c, fontSize = 12.sp, color = WarmGrey)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddEntryDialog(
    userName: String,
    onDismiss: () -> Unit,
    onSave: (LocalDate, String, Int, Long, Long, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var date by remember { mutableStateOf(LocalDate.now()) }
    var from by remember { mutableStateOf("") }
    var sarees by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val s = sarees.toIntOrNull() ?: 0
    val pr = price.toDoubleOrNull() ?: 0.0
    // Total Amount = Number of Sarees x Price Per Saree (automatic)
    val t: Long = Math.round(s * pr)
    val p = paid.toLongOrNull() ?: 0L
    val valid = from.trim().isNotEmpty() && s > 0 && t > 0 && p >= 0 && p <= t

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("New collection", fontFamily = FontFamily.Serif, color = Burgundy) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { pickDate(context, date) { date = it } },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Collection date: ${fmtDate(date.toString())}", color = Burgundy) }
                OutlinedTextField(
                    value = from,
                    onValueChange = { if (it.length <= 60) from = it },
                    label = { Text("Received from (name)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        keyboardType = KeyboardType.Text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                NumberField("Number of sarees", sarees) { sarees = it }
                PriceField("Price per saree (₹)", price) { price = it }
                ReadOnlyField("Total amount (₹)", if (t > 0) inr(t) else "")
                NumberField("Amount paid (₹)", paid) { paid = it }
                if (t > 0 && p > t) {
                    Text("Paid cannot be more than total", color = Color(0xFFB3261E), fontSize = 12.sp)
                }
                ReadOnlyField("Balance pending (₹)", inr((t - p).coerceAtLeast(0L)))
                Text("Recorded by: $userName", fontSize = 12.sp, color = WarmGrey)
            }
        },
        confirmButton = {
            Button(
                enabled = valid && !saving,
                onClick = {
                    saving = true
                    onSave(date, from.trim(), s, t, p) { saving = false }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
            ) { Text(if (saving) "Saving..." else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel", color = WarmGrey) }
        }
    )
}

@Composable
private fun EditEntryDialog(
    entry: OtherEntry,
    userName: String,
    onDismiss: () -> Unit,
    onSave: (LocalDate, String, Int, Long, Long, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var date by remember(entry.id) {
        mutableStateOf(runCatching { LocalDate.parse(entry.date) }.getOrDefault(LocalDate.now()))
    }
    var from by remember(entry.id) { mutableStateOf(entry.receivedFrom) }
    var sarees by remember(entry.id) { mutableStateOf(entry.sarees.toString()) }
    var price by remember(entry.id) {
        mutableStateOf(
            if (entry.sarees > 0) priceToText(entry.totalAmount.toDouble() / entry.sarees) else ""
        )
    }
    var touched by remember(entry.id) { mutableStateOf(false) }
    var paid by remember(entry.id) { mutableStateOf(entry.paidAmount.toString()) }
    var saving by remember { mutableStateOf(false) }

    val s = sarees.toIntOrNull() ?: 0
    val pr = price.toDoubleOrNull() ?: 0.0
    // Old entries keep their saved total until sarees or price is changed
    val t: Long = if (touched) Math.round(s * pr) else entry.totalAmount
    val p = paid.toLongOrNull() ?: 0L
    val changed = date.toString() != entry.date ||
            from.trim() != entry.receivedFrom ||
            s != entry.sarees ||
            t != entry.totalAmount ||
            p != entry.paidAmount
    val valid = from.trim().isNotEmpty() && s > 0 && t > 0 && p >= 0 && p <= t && changed

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Edit collection", fontFamily = FontFamily.Serif, color = Burgundy) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { pickDate(context, date) { date = it } },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Collection date: ${fmtDate(date.toString())}", color = Burgundy) }
                OutlinedTextField(
                    value = from,
                    onValueChange = { if (it.length <= 60) from = it },
                    label = { Text("Received from (name)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        keyboardType = KeyboardType.Text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                NumberField("Number of sarees", sarees) { sarees = it; touched = true }
                PriceField("Price per saree (₹)", price) { price = it; touched = true }
                ReadOnlyField("Total amount (₹)", if (t > 0) inr(t) else "")
                NumberField("Amount paid (₹)", paid) { paid = it }
                if (t > 0 && p > t) {
                    Text("Paid cannot be more than total", color = Color(0xFFB3261E), fontSize = 12.sp)
                }
                if (p != entry.paidAmount && p <= t) {
                    Text(
                        "The change in paid amount is added to the payment history as an adjustment. Earlier payments are kept.",
                        fontSize = 12.sp,
                        color = WarmGrey
                    )
                }
                ReadOnlyField("Balance pending (₹)", inr((t - p).coerceAtLeast(0L)))
                Text("Originally recorded by: ${entry.recordedBy}", fontSize = 12.sp, color = WarmGrey)
                Text("This edit will be saved under: $userName", fontSize = 12.sp, color = WarmGrey)
            }
        },
        confirmButton = {
            Button(
                enabled = valid && !saving,
                onClick = {
                    saving = true
                    onSave(date, from.trim(), s, t, p) { saving = false }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
            ) { Text(if (saving) "Saving..." else "Save changes") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel", color = WarmGrey) }
        }
    )
}

@Composable
private fun DeleteEntryDialog(
    entry: OtherEntry,
    onDismiss: () -> Unit,
    onConfirm: (() -> Unit) -> Unit
) {
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Delete this entry?", fontFamily = FontFamily.Serif, color = Burgundy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${fmtDate(entry.date)} · ${entry.receivedFrom.ifBlank { "Not recorded" }}", color = Charcoal)
                Text("${entry.sarees} sarees · Total ${inr(entry.totalAmount)} · Paid ${inr(entry.paidAmount)}", color = Charcoal)
                Spacer(Modifier.height(4.dp))
                Text(
                    "It will be removed from the list, the monthly report and all totals. The payment history is kept in the records.",
                    fontSize = 13.sp,
                    color = WarmGrey
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    busy = true
                    onConfirm { busy = false }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E))
            ) { Text(if (busy) "Deleting..." else "Delete") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel", color = WarmGrey) }
        }
    )
}

@Composable
private fun PaymentDialog(
    entry: OtherEntry,
    onDismiss: () -> Unit,
    onSave: (Long, LocalDate, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var date by remember { mutableStateOf(LocalDate.now()) }
    var amount by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val a = amount.toLongOrNull() ?: 0L
    val valid = a > 0 && a <= entry.balance

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Add payment", fontFamily = FontFamily.Serif, color = Burgundy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Collection of ${fmtDate(entry.date)}", fontSize = 13.sp, color = WarmGrey)
                Text(
                    "Received from: " + entry.receivedFrom.ifBlank { "Not recorded" },
                    fontSize = 13.sp,
                    color = Charcoal
                )
                Text("Balance: " + inr(entry.balance), fontWeight = FontWeight.Bold, color = Burgundy)
                OutlinedButton(
                    onClick = { pickDate(context, date) { date = it } },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Payment date: ${fmtDate(date.toString())}", color = Burgundy) }
                NumberField("Amount (₹)", amount) { amount = it }
                if (a > entry.balance) {
                    Text("Cannot be more than the balance", color = Color(0xFFB3261E), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = valid && !saving,
                onClick = {
                    saving = true
                    onSave(a, date) { saving = false }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
            ) { Text(if (saving) "Saving..." else "Pay") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel", color = WarmGrey) }
        }
    )
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { s -> if (s.all { it.isDigit() } && s.length <= 9) onChange(s) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}

private fun priceToText(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString()
    else String.format(Locale.ENGLISH, "%.2f", v).trimEnd('0').trimEnd('.')

@Composable
private fun PriceField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { s ->
            if (s.length <= 9 && s.count { it == '.' } <= 1 &&
                s.all { it.isDigit() || it == '.' }
            ) onChange(s)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ReadOnlyField(label: String, value: String) {
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}