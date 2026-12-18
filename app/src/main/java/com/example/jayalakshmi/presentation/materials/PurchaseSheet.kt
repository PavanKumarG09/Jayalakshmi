@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.jayalakshmi.presentation.materials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.MaterialPurchase
import com.example.jayalakshmi.data.calcTotal
import com.example.jayalakshmi.data.derivePrice
import com.example.jayalakshmi.data.fmtPrice
import com.example.jayalakshmi.data.isWeightUnit
import com.example.jayalakshmi.data.normalizeMaterial
import com.example.jayalakshmi.data.priceKey
import com.example.jayalakshmi.data.priceLabel
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPartial
import com.example.jayalakshmi.ui.theme.StatusPending
import java.time.LocalDate

@Composable
fun PurchaseSheet(
    existing: MaterialPurchase?,
    state: MaterialsUiState,
    userName: String,
    onSave: (
        date: LocalDate, material: String, supplier: String, quantity: Double,
        unit: String, pricePerKg: Double, total: Long, buyer: String, note: String,
        balance: Long
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var date by remember {
        mutableStateOf(
            existing?.let { runCatching { LocalDate.parse(it.date) }.getOrNull() }
                ?: LocalDate.now()
        )
    }

    // Material chip: Warp / Cone / Weaving Jari / Other. Old records with any other
    // material name open under "Other" with that name filled in. A NEW purchase
    // under "Other" always starts with a blank name field.
    val isStandard = existing == null || existing.material in MaterialPurchase.MATERIALS
    var selected by remember {
        mutableStateOf(
            if (isStandard) existing?.material ?: MaterialPurchase.MATERIALS.first()
            else MaterialPurchase.OTHER
        )
    }
    var customName by remember {
        mutableStateOf(if (isStandard) "" else existing?.material ?: "")
    }
    val material =
        if (selected == MaterialPurchase.OTHER) normalizeMaterial(customName) else selected

    var supplier by remember { mutableStateOf(existing?.supplier ?: "") }
    var qty by remember { mutableStateOf(existing?.let { fmtQty(it.quantity) } ?: "") }
    var unit by remember { mutableStateOf(existing?.unit ?: "kg") }
    var price by remember {
        mutableStateOf(
            existing?.let {
                if (it.pricePerKg > 0) fmtPrice(it.pricePerKg)
                else derivePrice(it.totalAmount, it.quantity, it.unit)   // old records
            } ?: ""
        )
    }
    // Not selectable: old records keep their saved value, new ones use the logged-in name
    val buyer = existing?.purchasedBy?.takeIf { it.isNotBlank() } ?: userName
    var note by remember { mutableStateOf(existing?.note ?: "") }

    // Payment status (new purchases only): Paid by default, or Balance Pending
    var balancePending by remember { mutableStateOf(false) }
    var paidText by remember { mutableStateOf("") }

    // An old purchase keeps its saved total until quantity/unit/price are changed
    var touched by remember { mutableStateOf(existing == null) }
    var priceEdited by remember { mutableStateOf(existing != null) }

    // Remembered price for this material (standard or custom)
    val key = priceKey(material, unit)
    val saved = state.prices[key]
    val unitKey = if (isWeightUnit(unit)) "kg" else unit.trim().lowercase()

    // Switching material chip or unit: load that material's saved price (or empty)
    LaunchedEffect(selected, unitKey) {
        if (existing == null) {
            priceEdited = false
            price = state.prices[key]?.let { fmtPrice(it) } ?: ""
        }
    }
    // Typing a custom name that has a saved price: load it. No saved price: keep what was typed
    LaunchedEffect(key) {
        if (existing == null && selected == MaterialPurchase.OTHER && saved != null) {
            price = fmtPrice(saved)
            priceEdited = false
        }
    }
    // Saved prices arriving late from Firestore
    LaunchedEffect(saved) {
        if (existing == null && !priceEdited) price = saved?.let { fmtPrice(it) } ?: ""
    }

    val total: Long =
        if (existing != null && !touched) existing.totalAmount else calcTotal(qty, unit, price)

    // Balance Pending = Total - Amount Paid (updates live)
    val paidInput: Long = paidText.toLongOrNull() ?: 0L
    val balance: Long = if (balancePending) (total - paidInput).coerceAtLeast(0L) else 0L
    val paid = (total - balance).coerceAtLeast(0L)
    val paidMissing = existing == null && balancePending && paidText.isBlank()
    val paidTooHigh = existing == null && balancePending && total > 0 && paidInput >= total
    val balanceMissing = paidMissing || paidTooHigh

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
                if (existing == null) "Add purchase" else "Edit purchase",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Burgundy
            )
            Spacer(Modifier.height(16.dp))

            FieldLabel("Material")
            ChipRow {
                (MaterialPurchase.MATERIALS + MaterialPurchase.OTHER).forEach { m ->
                    SelectChip(m, selected == m) { selected = m }
                }
            }

            // Other: a blank field to type the material name
            if (selected == MaterialPurchase.OTHER) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = customName,
                    onValueChange = { if (it.length <= 40) customName = it },
                    label = { Text("Material name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                // Suggestions only appear after typing, so the field starts truly blank
                val nameHints = if (customName.isBlank()) emptyList()
                else state.customMaterials
                    .filter {
                        it.contains(customName.trim(), ignoreCase = true) &&
                                !it.equals(customName.trim(), true)
                    }
                    .take(4)
                if (nameHints.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    ChipRow { nameHints.forEach { h -> SelectChip(h, false) { customName = h } } }
                }
            }
            Spacer(Modifier.height(16.dp))

            DateField(date) { date = it }
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = supplier,
                onValueChange = { if (it.length <= 40) supplier = it },
                label = { Text("Supplier") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            val hints = state.suppliers
                .filter { it.contains(supplier.trim(), ignoreCase = true) && !it.equals(supplier.trim(), true) }
                .take(4)
            if (hints.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                ChipRow { hints.forEach { h -> SelectChip(h, false) { supplier = h } } }
            }
            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = qty,
                    onValueChange = {
                        if (it.length <= 8 && it.count { c -> c == '.' } <= 1 &&
                            it.all { c -> c.isDigit() || c == '.' }
                        ) {
                            qty = it
                            touched = true
                        }
                    },
                    label = { Text("Quantity") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = {
                        if (it.length <= 12) {
                            unit = it
                            touched = true
                        }
                    },
                    label = { Text("Unit") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            ChipRow {
                MaterialPurchase.UNITS.forEach { u ->
                    SelectChip(u, unit == u) {
                        unit = u
                        touched = true
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            // Price per 1 kg (editable, remembered per material)
            OutlinedTextField(
                value = price,
                onValueChange = {
                    if (it.length <= 8 && it.count { c -> c == '.' } <= 1 &&
                        it.all { c -> c.isDigit() || c == '.' }
                    ) {
                        price = it
                        priceEdited = true
                        touched = true
                    }
                },
                label = { Text(priceLabel(unit)) },
                prefix = { Text("₹ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))

            // Total (automatic, read-only)
            OutlinedTextField(
                value = if (total > 0) rupees(total) else "",
                onValueChange = {},
                readOnly = true,
                label = { Text("Total amount") },
                supportingText = {
                    if (total > 0 && (existing == null || touched)) {
                        Text("${qty.trim()} ${unit.trim()} × ₹${price.trim()}")
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            if (existing != null && existing.paidAmount > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Already paid ${rupees(existing.paidAmount)}. Total cannot go below this.",
                    color = StatusPartial,
                    fontSize = 12.sp
                )
            }

            // Payment status (new purchases only; existing ones use "Add payment")
            if (existing == null) {
                Spacer(Modifier.height(16.dp))
                FieldLabel("Payment status")
                ChipRow {
                    SelectChip("Paid", !balancePending) {
                        balancePending = false
                        paidText = ""
                    }
                    SelectChip("Balance Pending", balancePending) { balancePending = true }
                }
                if (balancePending) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = {
                            if (it.length <= 9 && it.all { c -> c.isDigit() }) paidText = it
                        },
                        label = { Text("Amount paid") },
                        prefix = { Text("₹ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (paidMissing || paidTooHigh) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (paidMissing) "Enter the amount paid"
                            else "Amount paid must be less than the total",
                            color = StatusPartial,
                            fontSize = 12.sp
                        )
                    }
                }
                if (total > 0) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Text(
                            "Paid ${rupees(paid)}",
                            color = StatusPaid,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Balance ${rupees(balance)}",
                            color = if (balance > 0) StatusPending else StatusPaid,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 200) note = it },
                label = { Text("Note (optional)") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(22.dp))

            Button(
                onClick = {
                    onSave(
                        date, material, supplier,
                        qty.toDoubleOrNull() ?: 0.0, unit,
                        price.toDoubleOrNull() ?: 0.0, total, buyer, note, balance
                    )
                },
                enabled = !state.saving && !balanceMissing,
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
                    Text(
                        if (existing == null) "Save purchase" else "Save changes",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}