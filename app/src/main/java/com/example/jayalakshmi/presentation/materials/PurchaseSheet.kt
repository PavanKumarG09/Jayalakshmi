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
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.StatusPartial
import java.time.LocalDate

@Composable
fun PurchaseSheet(
    existing: MaterialPurchase?,
    state: MaterialsUiState,
    userName: String,
    onSave: (
        date: LocalDate, material: String, supplier: String, quantity: Double,
        unit: String, total: Long, buyer: String, note: String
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
    var material by remember { mutableStateOf(existing?.material ?: MaterialPurchase.MATERIALS.first()) }
    var supplier by remember { mutableStateOf(existing?.supplier ?: "") }
    var qty by remember { mutableStateOf(existing?.let { fmtQty(it.quantity) } ?: "") }
    var unit by remember { mutableStateOf(existing?.unit ?: "kg") }
    var total by remember { mutableStateOf(existing?.totalAmount?.toString() ?: "") }
    // Not selectable: old records keep their saved value, new ones use the logged-in name
    val buyer = existing?.purchasedBy?.takeIf { it.isNotBlank() } ?: userName
    var note by remember { mutableStateOf(existing?.note ?: "") }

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
                MaterialPurchase.MATERIALS.forEach { m ->
                    SelectChip(m, material == m) { material = m }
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
                        ) qty = it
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
                    onValueChange = { if (it.length <= 12) unit = it },
                    label = { Text("Unit") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            ChipRow {
                MaterialPurchase.UNITS.forEach { u -> SelectChip(u, unit == u) { unit = u } }
            }
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = total,
                onValueChange = { if (it.length <= 9 && it.all { c -> c.isDigit() }) total = it },
                label = { Text("Total amount") },
                prefix = { Text("₹ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                        total.toLongOrNull() ?: 0L, buyer, note
                    )
                },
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