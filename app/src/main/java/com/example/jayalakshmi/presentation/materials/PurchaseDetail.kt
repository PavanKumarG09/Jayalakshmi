@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.jayalakshmi.presentation.materials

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.MaterialPayment
import com.example.jayalakshmi.data.MaterialPurchase
import com.example.jayalakshmi.data.fmtPrice
import com.example.jayalakshmi.data.priceLabel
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

@Composable
fun PurchaseDetail(
    purchase: MaterialPurchase,
    state: MaterialsUiState,
    userName: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddPayment: (amount: Long, date: LocalDate, note: String) -> Unit,
    onReverse: (paymentId: String, note: String) -> Unit
) {
    var showPay by remember { mutableStateOf(false) }
    var reversing by remember { mutableStateOf<MaterialPayment?>(null) }
    val reversedIds = remember(state.payments) {
        state.payments.filter { it.type == "reversal" }.map { it.reversesId }.toSet()
    }
    val balance = purchase.balance()
    val frac = if (purchase.totalAmount > 0)
        (purchase.paidAmount.toFloat() / purchase.totalAmount).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ivory)
            .verticalScroll(rememberScrollState())
    ) {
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
                    .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Ivory)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        purchase.material,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = Ivory
                    )
                    Text(purchase.supplier, color = AntiqueGold, fontSize = 13.sp)
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, "Edit", tint = AntiqueGold)
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Payment summary
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Payment",
                        color = WarmGrey,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    PurchaseStatusChip(purchase.status())
                }
                Spacer(Modifier.height(14.dp))
                Row {
                    AmountBlock("Total", rupees(purchase.totalAmount), Charcoal)
                    AmountBlock("Paid", rupees(purchase.paidAmount), StatusPaid)
                    AmountBlock(
                        "Balance", rupees(balance),
                        if (balance > 0) StatusPending else StatusPaid
                    )
                }
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { frac },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = Burgundy,
                    trackColor = SoftBeige
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Details (Delete sits at the bottom-right corner of this card)
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                DetailRow("Date", showDate(purchase.date))
                HorizontalDivider(color = SoftBeige)
                DetailRow("Quantity", "${fmtQty(purchase.quantity)} ${purchase.unit}")
                if (purchase.pricePerKg > 0) {
                    HorizontalDivider(color = SoftBeige)
                    DetailRow(priceLabel(purchase.unit), "₹" + fmtPrice(purchase.pricePerKg))
                }
                HorizontalDivider(color = SoftBeige)
                DetailRow("Purchased by", purchase.purchasedBy)
                if (purchase.note.isNotBlank()) {
                    HorizontalDivider(color = SoftBeige)
                    DetailRow("Note", purchase.note)
                }
                HorizontalDivider(color = SoftBeige)
                DetailRow("Entered by", "${purchase.createdBy}  ${showStamp(purchase.createdAt)}")
                if (purchase.updatedAt != purchase.createdAt) {
                    HorizontalDivider(color = SoftBeige)
                    DetailRow("Last updated", "${purchase.updatedBy}  ${showStamp(purchase.updatedAt)}")
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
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

        Spacer(Modifier.height(18.dp))

        if (balance > 0) {
            Button(
                onClick = { showPay = true },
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
                Text("Add payment", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Text(
                "Fully paid ✓",
                color = StatusPaid,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(22.dp))

        // Payment history
        Text(
            "Payment history",
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            color = Charcoal,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                if (state.payments.isEmpty()) {
                    Text(
                        "No payments yet",
                        color = WarmGrey,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp)
                    )
                } else {
                    state.payments.forEachIndexed { i, p ->
                        PaymentRow(
                            p = p,
                            reversed = p.id in reversedIds,
                            onReverse = { reversing = p }
                        )
                        if (i < state.payments.lastIndex) {
                            HorizontalDivider(color = SoftBeige)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(30.dp))
    }

    if (showPay) {
        PaymentSheet(
            balance = balance,
            state = state,
            userName = userName,
            onSave = onAddPayment,
            onDismiss = { showPay = false }
        )
    }

    reversing?.let { p ->
        ReverseDialog(
            p = p,
            state = state,
            onConfirm = { note -> onReverse(p.id, note) },
            onDismiss = { reversing = null }
        )
    }
}

@Composable
private fun RowScope.AmountBlock(label: String, value: String, color: Color) {
    Column(modifier = Modifier.weight(1f)) {
        Text(label, color = WarmGrey, fontSize = 12.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = color
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = WarmGrey, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(
            value,
            color = Charcoal,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(2f)
        )
    }
}

@Composable
private fun SmallTag(text: String, color: Color) {
    Box(
        Modifier
            .padding(start = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PaymentRow(p: MaterialPayment, reversed: Boolean, onReverse: () -> Unit) {
    val isReversal = p.type == "reversal"
    val amountColor = when {
        isReversal -> StatusPending
        reversed -> WarmGrey
        else -> StatusPaid
    }
    // No payment method is shown any more
    val line = listOf(showDate(p.date), p.createdBy)
        .filter { it.isNotBlank() }
        .joinToString("  ·  ")

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (isReversal) "−${rupees(p.amount)}" else rupees(p.amount),
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = amountColor,
                    textDecoration = if (reversed) TextDecoration.LineThrough else null
                )
                if (isReversal) SmallTag("Reversal", StatusPending)
                if (reversed) SmallTag("Reversed", WarmGrey)
            }
            Spacer(Modifier.height(2.dp))
            Text(line, color = WarmGrey, fontSize = 12.sp)
            if (p.note.isNotBlank()) {
                Text(p.note, color = Charcoal, fontSize = 12.sp)
            }
        }
        if (!isReversal && !reversed) {
            TextButton(onClick = onReverse) {
                Text("Reverse", color = StatusPending, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun PaymentSheet(
    balance: Long,
    state: MaterialsUiState,
    userName: String,
    onSave: (amount: Long, date: LocalDate, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }

    CloseOnSuccess(state.message, state.saving, onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Ivory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                "Add payment",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Burgundy
            )
            Text(
                "Balance due ${rupees(balance)}  ·  Recorded by $userName",
                color = WarmGrey,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = amount,
                onValueChange = { if (it.length <= 9 && it.all { c -> c.isDigit() }) amount = it },
                label = { Text("Amount") },
                prefix = { Text("₹ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            ChipRow {
                SelectChip("Full balance", amount == balance.toString()) {
                    amount = balance.toString()
                }
            }
            Spacer(Modifier.height(16.dp))

            DateField(date) { date = it }
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 150) note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(22.dp))

            Button(
                onClick = { onSave(amount.toLongOrNull() ?: 0L, date, note) },
                enabled = !state.saving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Burgundy,
                    contentColor = Ivory,
                    disabledContainerColor = Burgundy.copy(alpha = 0.6f),
                    disabledContentColor = Ivory
                ),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                if (state.saving) {
                    CircularProgressIndicator(
                        color = AntiqueGold,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text("Save payment", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ReverseDialog(
    p: MaterialPayment,
    state: MaterialsUiState,
    onConfirm: (note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    CloseOnSuccess(state.message, state.saving, onDismiss)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                "Reverse payment?",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = Burgundy
            )
        },
        text = {
            Column {
                Text(
                    "${rupees(p.amount)} paid on ${showDate(p.date)} will be cancelled. " +
                            "The record stays in the history.",
                    color = WarmGrey,
                    fontSize = 14.sp
                )
                Spacer(Modifier.width(1.dp).height(12.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 150) note = it },
                    label = { Text("Reason (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(note) }, enabled = !state.saving) {
                Text("Reverse", color = StatusPending, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WarmGrey) }
        }
    )
}