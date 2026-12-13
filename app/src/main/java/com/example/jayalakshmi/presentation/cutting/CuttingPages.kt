@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.jayalakshmi.presentation.cutting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

private fun decimalOnly(v: String) =
    v.count { it == '.' } <= 1 && v.all { it.isDigit() || it == '.' }

private fun trimNumber(v: Double): String =
    if (v == Math.floor(v)) v.toLong().toString() else v.toString()

/**
 * Full-screen Add / Edit page (opens when you tap Add Cutting or Edit).
 * When editing, payment fields are hidden: payments are managed on the detail page
 * so the recorded payment history is never overwritten.
 */
@Composable
fun CuttingEntryPage(
    existing: CuttingEntry?,
    defaultDate: LocalDate,
    saving: Boolean,
    onBack: () -> Unit,
    onSave: (supplier: String, count: Long, price: Double, date: LocalDate, paid: Double) -> Unit
) {
    val today = LocalDate.now()
    var supplier by remember { mutableStateOf(existing?.supplierName ?: "") }
    var countText by remember { mutableStateOf(existing?.sareeCount?.toString() ?: "") }
    var priceText by remember {
        mutableStateOf(existing?.pricePerSaree?.let { trimNumber(it) } ?: "")
    }
    var date by remember {
        mutableStateOf(existing?.dateKey?.let(LocalDate::parse) ?: defaultDate)
    }
    var fullyPaid by remember { mutableStateOf(true) }
    var paidText by remember { mutableStateOf("") }
    var showPicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val count = countText.toLongOrNull() ?: 0L
    val price = priceText.toDoubleOrNull() ?: 0.0
    val total = count * price // Total = sarees × price (nothing hardcoded)
    val paid = if (fullyPaid) total else (paidText.toDoubleOrNull() ?: 0.0)
    val balance = (total - paid).coerceAtLeast(0.0)
    val customDate = date != today && date != today.minusDays(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ivory)
            .imePadding()
    ) {
        CutTopBar(
            title = if (existing == null) "Add cutting" else "Edit cutting",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CutFieldLabel("Date")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CutPill("Today", date == today) { date = today }
                CutPill("Yesterday", date == today.minusDays(1)) { date = today.minusDays(1) }
                CutPill("Pick date", customDate) { showPicker = true }
            }
            if (customDate) {
                Text("Selected: ${date.pretty()}", fontSize = 13.sp, color = Burgundy)
            }

            CutField(supplier, { supplier = it }, "Supplier name")
            CutField(
                countText,
                { v -> countText = v.filter { it.isDigit() } },
                "Number of sarees given",
                keyboardType = KeyboardType.Number
            )
            CutField(
                priceText,
                { v -> if (decimalOnly(v)) priceText = v },
                "Price per saree",
                keyboardType = KeyboardType.Decimal,
                prefix = "₹ "
            )
            CutField(
                value = if (total > 0) money(total) else "",
                onValueChange = {},
                label = "Total amount",
                readOnly = true
            )

            if (existing == null) {
                Spacer(Modifier.height(4.dp))
                CutFieldLabel("Payment status")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CutPill("Paid", fullyPaid) { fullyPaid = true }
                    CutPill("Balance Pending", !fullyPaid) { fullyPaid = false }
                }
                if (!fullyPaid) {
                    CutField(
                        paidText,
                        { v -> if (decimalOnly(v)) paidText = v },
                        "Amount paid (optional)",
                        keyboardType = KeyboardType.Decimal,
                        prefix = "₹ "
                    )
                    Text(
                        "Balance pending: ${money(balance)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CutDueText
                    )
                }
            }

            error?.let { Text(it, color = StatusPending, fontSize = 13.sp) }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    when {
                        supplier.isBlank() -> error = "Enter supplier name"
                        count <= 0L -> error = "Enter number of sarees"
                        price <= 0.0 -> error = "Enter price per saree"
                        paid > total -> error = "Amount paid is more than total"
                        else -> {
                            error = null
                            onSave(supplier, count, price, date, paid)
                        }
                    }
                },
                enabled = !saving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Burgundy,
                    contentColor = Ivory
                ),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text(
                    when {
                        saving -> "Saving…"
                        existing == null -> "Save cutting"
                        else -> "Update cutting"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showPicker) {
        CuttingDatePickerDialog(
            initial = date,
            onPick = { date = it; showPicker = false },
            onDismiss = { showPicker = false }
        )
    }
}

/** Full-screen detail page of one cutting entry, with payments, Edit and Delete. */
@Composable
fun CuttingDetailPage(
    entry: CuttingEntry,
    payments: Flow<List<CuttingPayment>>,
    saving: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddPayment: (Double) -> Unit
) {
    val paymentList by payments.collectAsState(initial = emptyList())
    var payText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ivory)
            .imePadding()
    ) {
        CutTopBar(title = entry.supplierName, onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    LocalDate.parse(entry.dateKey).pretty(),
                    fontSize = 14.sp,
                    color = WarmGrey
                )
                CutStatusPill(entry)
            }

            CutCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CutLabelValue("Supplier", entry.supplierName)
                    if (entry.createdBy.isNotBlank()) {
                        CutLabelValue("Recorded by", entry.createdBy)
                    }
                    CutLabelValue("Sarees given", entry.sareeCount.toString())
                    CutLabelValue("Price per saree", money(entry.pricePerSaree))
                    HorizontalDivider(color = CutBorder)
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        CutAmountCol("Total", money(entry.totalAmount), CutTotalText)
                        CutAmountCol("Paid", money(entry.amountPaid), CutPaidText)
                        CutAmountCol(
                            "Due",
                            money(entry.balancePending),
                            if (entry.balancePending > 0) CutDueText else CutPaidText
                        )
                    }
                }
            }

            Text(
                "Payments",
                fontFamily = CutSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = Charcoal
            )
            if (paymentList.isEmpty()) {
                Text("No payments recorded yet.", fontSize = 13.sp, color = WarmGrey)
            } else {
                CutCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        paymentList.forEach {
                            CutLabelValue(
                                LocalDate.parse(it.dateKey).pretty() +
                                        if (it.recordedBy.isNotBlank()) "  ·  ${it.recordedBy}" else "",
                                money(it.amount)
                            )
                        }
                    }
                }
            }

            if (!entry.isPaid) {
                CutField(
                    payText,
                    { v -> if (decimalOnly(v)) payText = v },
                    "Add payment (balance ${money(entry.balancePending)})",
                    keyboardType = KeyboardType.Decimal,
                    prefix = "₹ "
                )
                Button(
                    onClick = {
                        payText.toDoubleOrNull()?.takeIf { it > 0 }?.let {
                            onAddPayment(it)
                            payText = ""
                        }
                    },
                    enabled = !saving,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Burgundy,
                        contentColor = Ivory
                    ),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Add payment", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("Edit", color = Burgundy, fontSize = 15.sp) }
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("Delete", color = StatusPending, fontSize = 15.sp) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}