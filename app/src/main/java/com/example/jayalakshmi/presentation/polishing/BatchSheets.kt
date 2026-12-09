package com.example.jayalakshmi.presentation.polishing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.PolishingBatch
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.LocalDate

@Composable
private fun SaveButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Burgundy,
            contentColor = Ivory
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text(text, fontSize = 16.sp)
    }
}

@Composable
fun AddPaymentSheet(
    batch: PolishingBatch,
    saving: Boolean,
    onSave: (amount: Long, date: LocalDate, mode: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var mode by remember { mutableStateOf("Cash") }
    var note by remember { mutableStateOf("") }

    FormSheet(title = "Add payment", onDismiss = onDismiss) {
        Text(
            "${batch.batchNo}  •  Balance due ${rupee(batch.balance())}",
            color = WarmGrey,
            fontSize = 13.sp
        )
        NumberField(amount, "Amount (₹)", 8) { amount = it }
        TextButton(onClick = { amount = batch.balance().toString() }) {
            Text("Pay full balance", color = Burgundy)
        }
        DateField("Payment date", date) { date = it }
        Text("Payment mode", color = WarmGrey, fontSize = 13.sp)
        ChoiceRow(POLISH_MODES, mode) { mode = it }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (optional)") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        SaveButton(
            text = if (saving) "Saving…" else "Save payment",
            enabled = !saving
        ) {
            onSave(amount.toLongOrNull() ?: 0L, date, mode, note)
        }
    }
}

@Composable
fun CollectSheet(
    batch: PolishingBatch,
    userName: String,
    saving: Boolean,
    onSave: (quantity: Int, date: LocalDate, collectedBy: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var qty by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var collectedBy by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }

    FormSheet(title = "Record collection", onDismiss = onDismiss) {
        Text(
            "${batch.batchNo}  •  ${batch.remaining()} sarees left to collect",
            color = WarmGrey,
            fontSize = 13.sp
        )
        Text("Given by: ${batch.givenBy}", color = Burgundy, fontSize = 14.sp)

        NumberField(qty, "Sarees collected", 5) { qty = it }
        TextButton(onClick = { qty = batch.remaining().toString() }) {
            Text("Collect all ${batch.remaining()}", color = Burgundy)
        }

        DateField("Collection date", date) { date = it }

        Text("Collected by (who picked them up)", color = WarmGrey, fontSize = 13.sp)
        ChoiceRow(POLISH_MEMBERS, collectedBy) { collectedBy = it }

        Text("Recorded by: $userName", color = WarmGrey, fontSize = 13.sp)

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (optional)") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        SaveButton(
            text = if (saving) "Saving…" else "Save collection",
            enabled = !saving
        ) {
            onSave(qty.toIntOrNull() ?: 0, date, collectedBy ?: "", note)
        }
    }
}

/**
 * New batches (with a saved polish type and rate): cost = quantity x saved rate, automatic.
 * Old batches (no type): the manual cost field stays.
 */
@Composable
fun EditBatchSheet(
    batch: PolishingBatch,
    saving: Boolean,
    onSave: (date: LocalDate, quantity: Int, shop: String, total: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var date by remember {
        mutableStateOf(runCatching { LocalDate.parse(batch.date) }.getOrDefault(LocalDate.now()))
    }
    var qty by remember { mutableStateOf(batch.quantity.toString()) }
    var shop by remember { mutableStateOf(batch.provider) }
    var total by remember { mutableStateOf(batch.totalAmount.toString()) }
    var note by remember { mutableStateOf(batch.note) }

    val typed = batch.polishType.isNotBlank() && batch.ratePerSaree > 0L
    val qtyI = qty.toIntOrNull() ?: 0
    val finalTotal = if (typed) qtyI * batch.ratePerSaree else (total.toLongOrNull() ?: 0L)

    FormSheet(title = "Edit ${batch.batchNo}", onDismiss = onDismiss) {
        Text(
            "Payments and collections are not affected by this edit.",
            color = WarmGrey,
            fontSize = 13.sp
        )
        DateField("Date given", date) { date = it }
        NumberField(qty, "Number of sarees", 5) { qty = it }
        OutlinedTextField(
            value = shop,
            onValueChange = { shop = it },
            label = { Text("Polishing shop name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (typed) {
            StatTile(
                label = "${batch.polishType}  ($qtyI × ₹${batch.ratePerSaree})",
                value = rupee(finalTotal),
                modifier = Modifier.fillMaxWidth(),
                valueColor = Burgundy
            )
        } else {
            NumberField(total, "Polishing cost (₹)", 8) { total = it }
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (optional)") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        SaveButton(
            text = if (saving) "Saving…" else "Update batch",
            enabled = !saving
        ) {
            onSave(date, qtyI, shop, finalTotal, note)
        }
    }
}

@Composable
fun ReasonDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ivory,
        title = {
            Text(title, fontFamily = FontFamily.Serif, color = Burgundy)
        },
        text = {
            Column {
                Text(message, fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reason (optional)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(note) }) {
                Text(confirmText, color = StatusPending)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WarmGrey) }
        }
    )
}