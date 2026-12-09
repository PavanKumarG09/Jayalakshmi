package com.example.jayalakshmi.presentation.polishing

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.INITIAL_PAYMENT_NOTE
import com.example.jayalakshmi.data.MaterialPayment
import com.example.jayalakshmi.data.PolishCollection
import com.example.jayalakshmi.data.PolishingBatch
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey

@Composable
fun BatchDetailScreen(
    state: PolishingUiState,
    vm: PolishingViewModel,
    userName: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val batch = state.opened

    var showPay by remember { mutableStateOf(false) }
    var showCollect by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var reversePayId by remember { mutableStateOf<String?>(null) }
    var reverseColId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.message) {
        if (state.message in SUCCESS_MESSAGES) {
            showPay = false
            showCollect = false
            showEdit = false
            reversePayId = null
            reverseColId = null
        }
    }

    if (batch == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Ivory),
            contentAlignment = Alignment.Center
        ) {
            TextButton(onClick = onBack) { Text("Back", color = Burgundy) }
        }
        return
    }

    val reversedPay = state.payments.filter { it.type == "reversal" }
        .map { it.reversesId }.toSet()
    val reversedCol = state.collections.filter { it.type == "reversal" }
        .map { it.reversesId }.toSet()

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
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Ivory)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        batch.batchNo,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Ivory
                    )
                    Text(
                        if (batch.loomNumber > 0) "Loom ${batch.loomNumber}  •  ${prettyDate(batch.date)}" else prettyDate(batch.date),
                        fontSize = 13.sp,
                        color = AntiqueGold
                    )
                }
                IconButton(onClick = { showEdit = true }) {
                    Icon(Icons.Default.Edit, "Edit", tint = Ivory)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------- Info ----------
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusChip(payLabel(batch.payStatus()), payColor(batch.payStatus()))
                            StatusChip(
                                collectLabel(batch.collectStatus()),
                                collectColor(batch.collectStatus())
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        InfoRow("Polishing shop", batch.provider)
                        InfoRow("Given by", batch.givenBy)
                        InfoRow("Sarees given", "${batch.quantity}")
                        InfoRow("Collected", "${batch.collectedQty}")
                        InfoRow("Still with shop", "${batch.remaining()}")
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Cost", rupee(batch.totalAmount), Modifier.weight(1f))
                            StatTile(
                                "Paid", rupee(batch.paidAmount), Modifier.weight(1f),
                                valueColor = StatusPaid
                            )
                            StatTile(
                                "Balance", rupee(batch.balance()), Modifier.weight(1f),
                                valueColor = if (batch.balance() > 0L) StatusPending else StatusPaid
                            )
                        }
                        if (batch.note.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Note: ${batch.note}", fontSize = 13.sp, color = WarmGrey)
                        }
                    }
                }
            }

            // ---------- Payments ----------
            item {
                Text(
                    "Payments",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Burgundy
                )
            }
            item {
                Button(
                    onClick = { showPay = true },
                    enabled = batch.balance() > 0L,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Burgundy,
                        contentColor = Ivory
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(if (batch.balance() > 0L) "Add payment" else "Fully paid")
                }
            }
            if (state.payments.isEmpty()) {
                item { Text("No payments recorded yet.", color = WarmGrey, fontSize = 14.sp) }
            }
            items(state.payments, key = { it.id }) { p ->
                PaymentRow(
                    p = p,
                    reversed = p.id in reversedPay,
                    onReverse = { reversePayId = p.id }
                )
            }

            // ---------- Collections ----------
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Collections",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Burgundy
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showCollect = true },
                        enabled = batch.remaining() > 0,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Burgundy,
                            contentColor = Ivory
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            if (batch.remaining() > 0) "Record collection"
                            else "All sarees collected"
                        )
                    }
                    if (!batch.ready && batch.remaining() > 0) {
                        OutlinedButton(
                            onClick = { vm.setReady(batch.id, true, userName) },
                            enabled = !state.saving,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Mark ready for collection", color = Burgundy)
                        }
                    }
                    if (batch.ready && batch.collectedQty == 0) {
                        OutlinedButton(
                            onClick = { vm.setReady(batch.id, false, userName) },
                            enabled = !state.saving,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Move back to polishing", color = WarmGrey)
                        }
                    }
                }
            }
            if (state.collections.isEmpty()) {
                item { Text("Nothing collected yet.", color = WarmGrey, fontSize = 14.sp) }
            }
            items(state.collections, key = { it.id }) { c ->
                CollectionRow(
                    c = c,
                    reversed = c.id in reversedCol,
                    onReverse = { reverseColId = c.id }
                )
            }

            // ---------- Delete entry (bottom-right) ----------
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = { showDelete = true },
                        enabled = !state.saving,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusPending,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Delete", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    // ---------- Sheets and dialogs ----------
    if (showPay) {
        AddPaymentSheet(
            batch = batch,
            saving = state.saving,
            onSave = { amount, date, mode, note ->
                vm.addPayment(batch.id, amount, date, mode, note, userName)
            },
            onDismiss = { showPay = false }
        )
    }
    if (showCollect) {
        CollectSheet(
            batch = batch,
            userName = userName,
            saving = state.saving,
            onSave = { qty, date, by, note ->
                vm.recordCollection(batch.id, qty, date, by, note, userName)
            },
            onDismiss = { showCollect = false }
        )
    }
    if (showEdit) {
        EditBatchSheet(
            batch = batch,
            saving = state.saving,
            onSave = { date, qty, shop, total, note ->
                vm.updateBatch(batch, date, qty, shop, total, note, userName)
            },
            onDismiss = { showEdit = false }
        )
    }
    reversePayId?.let { id ->
        ReasonDialog(
            title = "Reverse this payment?",
            message = "The payment stays in the history and a reversal record is added. " +
                    "The balance goes back up.",
            confirmText = "Reverse",
            onConfirm = { note -> vm.reversePayment(batch.id, id, note, userName) },
            onDismiss = { reversePayId = null }
        )
    }
    reverseColId?.let { id ->
        ReasonDialog(
            title = "Reverse this collection?",
            message = "The collection stays in the history and a reversal record is added. " +
                    "Those sarees count as still with the shop.",
            confirmText = "Reverse",
            onConfirm = { note -> vm.reverseCollection(batch.id, id, note, userName) },
            onDismiss = { reverseColId = null }
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            containerColor = Ivory,
            text = {
                Text("Are you sure you want to delete this polishing entry?", fontSize = 15.sp)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDelete = false
                        vm.deleteBatch(batch.id)
                    }
                ) {
                    Text("Delete", color = StatusPending, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = WarmGrey, fontSize = 14.sp)
        Text(value, color = Charcoal, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun PaymentRow(p: MaterialPayment, reversed: Boolean, onReverse: () -> Unit) {
    val isReversal = p.type == "reversal"
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isReversal) "Payment reversed" else p.mode,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (isReversal) StatusPending else Charcoal
                )
                Text(
                    "${prettyDate(p.date)}  •  by ${p.createdBy}",
                    fontSize = 12.sp,
                    color = WarmGrey
                )
                val note = if (p.note == INITIAL_PAYMENT_NOTE) "Paid at the time of giving" else p.note
                if (note.isNotBlank()) {
                    Text(note, fontSize = 12.sp, color = WarmGrey)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (isReversal) "− ${rupee(p.amount)}" else rupee(p.amount),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = if (isReversal) StatusPending else Burgundy,
                    textDecoration = if (reversed) TextDecoration.LineThrough else null
                )
                if (!isReversal && !reversed) {
                    TextButton(onClick = onReverse) {
                        Text("Reverse", color = StatusPending, fontSize = 12.sp)
                    }
                }
                if (reversed) {
                    StatusChip("Reversed", WarmGrey)
                }
            }
        }
    }
}

@Composable
private fun CollectionRow(c: PolishCollection, reversed: Boolean, onReverse: () -> Unit) {
    val isReversal = c.type == "reversal"
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isReversal) "Collection reversed" else prettyDate(c.date),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (isReversal) StatusPending else Charcoal
                )
                if (isReversal) {
                    Text(
                        "${prettyDate(c.date)}  •  by ${c.createdBy}",
                        fontSize = 12.sp,
                        color = WarmGrey
                    )
                } else {
                    Text(
                        "Given by ${c.givenBy}  •  Collected by ${c.collectedBy}",
                        fontSize = 12.sp,
                        color = WarmGrey
                    )
                    Text("Recorded by ${c.createdBy}", fontSize = 12.sp, color = WarmGrey)
                }
                if (c.note.isNotBlank()) {
                    Text(c.note, fontSize = 12.sp, color = WarmGrey)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (isReversal) "− ${c.quantity}" else "${c.quantity}",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = if (isReversal) StatusPending else Burgundy,
                    textDecoration = if (reversed) TextDecoration.LineThrough else null
                )
                if (!isReversal && !reversed) {
                    TextButton(onClick = onReverse) {
                        Text("Reverse", color = StatusPending, fontSize = 12.sp)
                    }
                }
                if (reversed) {
                    StatusChip("Reversed", WarmGrey)
                }
            }
        }
    }
}