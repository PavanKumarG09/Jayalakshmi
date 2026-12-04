package com.example.jayalakshmi.presentation.calculations

import android.app.DatePickerDialog
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jayalakshmi.data.CalcExpression
import com.example.jayalakshmi.data.LoomCalcEntry
import com.example.jayalakshmi.data.LoomCalculationRepository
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
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

class CalculationsViewModel : ViewModel() {
    val entries: StateFlow<List<LoomCalcEntry>> = LoomCalculationRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

private val INDIA: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()

/** The only predefined item names. Anything else is typed by the user. */
private val PRESET_ITEMS = listOf("Item", "Jari", "Wrap")

private val DANGER = Color(0xFFB3261E)

private fun inrPaise(p: Long): String {
    val neg = p < 0
    val abs = if (neg) -p else p
    val nf = NumberFormat.getNumberInstance(INDIA)
    nf.maximumFractionDigits = 2
    nf.minimumFractionDigits = if (abs % 100L == 0L) 0 else 2
    val text = "₹" + nf.format(BigDecimal(abs).movePointLeft(2))
    return if (neg) "-$text" else text
}

private fun shortDate(iso: String): String = try {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH))
} catch (e: Exception) { iso }

private fun fullDate(iso: String): String = try {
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
fun CalculationsScreen(
    userName: String,
    onBack: () -> Unit,
    vm: CalculationsViewModel = viewModel()
) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }

    BackHandler { if (selected != null) selected = null else onBack() }

    val loom = selected
    if (loom == null) {
        LoomListContent(entries = entries, onOpen = { selected = it }, onBack = onBack)
    } else {
        LoomDetailContent(
            loom = loom,
            entries = entries.filter { it.loom == loom },
            userName = userName,
            onBack = { selected = null }
        )
    }
}

@Composable
private fun CalcHeader(title: String, subtitle: String, onBack: () -> Unit) {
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
                    title,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = Ivory
                )
                Text(subtitle, fontSize = 12.sp, color = Ivory.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun LoomListContent(
    entries: List<LoomCalcEntry>,
    onOpen: (Int) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(Ivory)) {
        CalcHeader("Calculations", "Pick a loom to view or add calculations", onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            (1..6).forEach { n ->
                val list = entries.filter { it.loom == n }
                val total = list.sumOf { it.totalPaise }
                Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 3.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(n) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Loom $n",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Burgundy
                            )
                            Text(
                                if (list.size == 1) "1 entry" else "${list.size} entries",
                                fontSize = 13.sp,
                                color = WarmGrey
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                inrPaise(total),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = AntiqueGold
                            )
                            Text("  ›", fontSize = 26.sp, color = Burgundy)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoomDetailContent(
    loom: Int,
    entries: List<LoomCalcEntry>,
    userName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LoomCalcEntry?>(null) }
    var deleting by remember { mutableStateOf<LoomCalcEntry?>(null) }
    var deleteBusy by remember { mutableStateOf(false) }

    val sorted = entries.sortedWith(compareBy<LoomCalcEntry>({ it.date }, { it.createdAt }))
    val grandTotal = entries.sumOf { it.totalPaise }

    Column(modifier = Modifier.fillMaxSize().background(Ivory)) {
        CalcHeader("Loom $loom", "Calculations", onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = RoundedCornerShape(22.dp), color = Color.White, shadowElevation = 4.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        "Overall Total",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Burgundy
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(inrPaise(grandTotal), fontWeight = FontWeight.Bold, fontSize = 26.sp, color = Charcoal)
                    Text(
                        if (entries.size == 1) "1 calculation" else "${entries.size} calculations",
                        fontSize = 12.sp,
                        color = WarmGrey
                    )
                }
            }

            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Add Calculation")
            }

            Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 3.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SoftBeige)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text("Date", Modifier.weight(0.9f), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Burgundy)
                        Text("Particulars", Modifier.weight(1.1f), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Burgundy)
                        Text("Calculation", Modifier.weight(1.4f), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Burgundy)
                        Text(
                            "Total", Modifier.weight(1.3f), fontWeight = FontWeight.Bold,
                            fontSize = 12.sp, color = Burgundy, textAlign = TextAlign.End
                        )
                    }

                    if (sorted.isEmpty()) {
                        Text(
                            "No calculations for Loom $loom yet.",
                            color = WarmGrey,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(20.dp)
                        )
                    }

                    sorted.forEach { e ->
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(0.9f)) {
                                    Text(shortDate(e.date), fontSize = 13.sp, color = Charcoal)
                                    Text(e.date.take(4), fontSize = 10.sp, color = WarmGrey)
                                }
                                Text(e.particulars, Modifier.weight(1.1f), fontSize = 13.sp, color = Charcoal)
                                Text(e.expression, Modifier.weight(1.4f), fontSize = 13.sp, color = Charcoal)
                                Text(
                                    inrPaise(e.totalPaise), Modifier.weight(1.3f),
                                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                    color = Burgundy, textAlign = TextAlign.End
                                )
                            }
                            Text(
                                "by ${e.recordedBy} · ${fmtDateTime(e.createdAt)}",
                                fontSize = 10.sp,
                                color = WarmGrey
                            )
                            if (e.editedBy.isNotBlank()) {
                                Text(
                                    "edited by ${e.editedBy} · ${fmtDateTime(e.updatedAt)}",
                                    fontSize = 10.sp,
                                    color = WarmGrey
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    "Edit",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Burgundy,
                                    modifier = Modifier
                                        .clickable { editing = e }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                                Text(
                                    "Delete",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DANGER,
                                    modifier = Modifier
                                        .clickable { deleting = e }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(SoftBeige))
                    }

                    if (sorted.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Charcoal)
                            Text(inrPaise(grandTotal), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Burgundy)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        CalculationDialog(
            loom = loom,
            userName = userName,
            existing = null,
            onDismiss = { showAdd = false },
            onSave = { date, particulars, expression, paise, done ->
                LoomCalculationRepository.addEntry(
                    loom, date.toString(), particulars, expression, paise, userName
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

    val toEdit = editing
    if (toEdit != null) {
        CalculationDialog(
            loom = loom,
            userName = userName,
            existing = toEdit,
            onDismiss = { editing = null },
            onSave = { date, particulars, expression, paise, done ->
                LoomCalculationRepository.updateEntry(
                    toEdit.id, date.toString(), particulars, expression, paise, userName
                ) { ok ->
                    done()
                    if (ok) editing = null
                    else Toast.makeText(
                        context, "Could not update. Check internet and Firestore rules", Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    val toDelete = deleting
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { if (!deleteBusy) deleting = null },
            title = { Text("Delete this calculation?", fontFamily = FontFamily.Serif, color = Burgundy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${fullDate(toDelete.date)} · ${toDelete.particulars}", color = Charcoal)
                    Text("${toDelete.expression} = ${inrPaise(toDelete.totalPaise)}", color = Charcoal)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "This will permanently remove it from Loom $loom and its total. This cannot be undone.",
                        fontSize = 13.sp,
                        color = WarmGrey
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !deleteBusy,
                    onClick = {
                        deleteBusy = true
                        LoomCalculationRepository.deleteEntry(toDelete.id) { ok ->
                            deleteBusy = false
                            if (ok) deleting = null
                            else Toast.makeText(
                                context, "Could not delete. Check internet and Firestore rules", Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DANGER)
                ) { Text(if (deleteBusy) "Deleting..." else "Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }, enabled = !deleteBusy) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        )
    }
}

/** Used for both adding a new entry (existing = null) and editing a saved one. */
@Composable
private fun CalculationDialog(
    loom: Int,
    userName: String,
    existing: LoomCalcEntry?,
    onDismiss: () -> Unit,
    onSave: (LocalDate, String, String, Long, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var date by remember {
        mutableStateOf(
            existing?.let { runCatching { LocalDate.parse(it.date) }.getOrNull() } ?: LocalDate.now()
        )
    }
    var particulars by remember { mutableStateOf(existing?.particulars ?: "") }
    var expr by remember { mutableStateOf(existing?.expression ?: "") }
    var saving by remember { mutableStateOf(false) }

    val result: BigDecimal? = if (expr.isBlank()) null else CalcExpression.evaluate(expr)
    val paise: Long? = result?.let { CalcExpression.toPaise(it) }
    val valid = particulars.trim().isNotEmpty() && paise != null

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = {
            Text(
                if (existing == null) "New calculation · Loom $loom" else "Edit calculation · Loom $loom",
                fontFamily = FontFamily.Serif,
                color = Burgundy
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { pickDate(context, date) { date = it } },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Date: ${fullDate(date.toString())}", color = Burgundy) }

                OutlinedTextField(
                    value = particulars,
                    onValueChange = { if (it.length <= 60) particulars = it },
                    label = { Text("Item name") },
                    supportingText = { Text("Tap Item, Jari or Wrap, or type any name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        keyboardType = KeyboardType.Text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PRESET_ITEMS.forEach { label ->
                        val chosen = particulars.trim().equals(label, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (chosen) Burgundy else SoftBeige,
                            modifier = Modifier.clickable { particulars = label }
                        ) {
                            Text(
                                label,
                                fontSize = 13.sp,
                                color = if (chosen) Ivory else Burgundy,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = expr,
                    onValueChange = { v ->
                        if (v.length <= 80 && v.all { it.isDigit() || it in "+-−–×÷*/()xX.,  " }) expr = v
                    },
                    label = { Text("Calculation, e.g. 670 × 270") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("×", "÷", "+", "−", "(", ")").forEach { op ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SoftBeige,
                            modifier = Modifier.weight(1f).clickable {
                                if (expr.length < 80) expr += op
                            }
                        ) {
                            Text(
                                op,
                                fontSize = 18.sp,
                                color = Burgundy,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                when {
                    paise != null -> Text(
                        "Total: " + inrPaise(paise),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Burgundy
                    )
                    expr.isNotBlank() -> Text(
                        "Check the calculation",
                        color = DANGER,
                        fontSize = 12.sp
                    )
                }
                Text(
                    if (existing == null) "Recorded by: $userName"
                    else "Originally by ${existing.recordedBy}. This edit will be logged as $userName.",
                    fontSize = 12.sp,
                    color = WarmGrey
                )
            }
        },
        confirmButton = {
            Button(
                enabled = valid && !saving,
                onClick = {
                    saving = true
                    onSave(date, particulars.trim(), CalcExpression.pretty(expr), paise ?: 0L) {
                        saving = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
            ) {
                Text(
                    if (saving) "Saving..."
                    else if (existing == null) "Save" else "Update"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel", color = WarmGrey) }
        }
    )
}