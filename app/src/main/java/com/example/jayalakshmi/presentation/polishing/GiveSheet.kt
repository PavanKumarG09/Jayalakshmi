package com.example.jayalakshmi.presentation.polishing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.POLISH_TYPES
import com.example.jayalakshmi.data.polishRate
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.LocalDate

@Composable
fun GiveSheet(
    state: PolishingUiState,
    initialDate: LocalDate,
    userName: String,
    onSave: (
        date: LocalDate, quantity: Int, polishType: String, shop: String,
        paidNow: Long, mode: String, note: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var date by remember { mutableStateOf(initialDate) }
    var qty by remember { mutableStateOf("") }
    var polishType by remember { mutableStateOf("") }
    var shop by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Cash") }
    var note by remember { mutableStateOf("") }

    val available = maxOf(0, state.available())
    val qtyI = qty.toIntOrNull() ?: 0
    val rate = polishRate(polishType)
    val totalL = qtyI * rate
    val paidL = paid.toLongOrNull() ?: 0L
    val balance = totalL - paidL

    // If quantity or polish type changes and paid becomes more than the total, bring it down
    LaunchedEffect(totalL) {
        if ((paid.toLongOrNull() ?: 0L) > totalL) {
            paid = if (totalL > 0L) totalL.toString() else ""
        }
    }

    FormSheet(title = "Give sarees for polishing", onDismiss = onDismiss) {

        Text("Given by: $userName", color = WarmGrey, fontSize = 13.sp)

        DateField("Date given", date) { date = it }

        StatTile(
            label = "Produced on this date (all 6 looms)",
            value = "${state.producedOn(date)}",
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Total produced", "${state.totalProduced}", Modifier.weight(1f))
            StatTile("Already given", "${state.totalGiven}", Modifier.weight(1f))
            StatTile(
                "Remaining", "$available", Modifier.weight(1f),
                valueColor = AntiqueGold
            )
        }

        NumberField(qty, "Total sarees given", 5) { qty = it }
        if (qtyI > available) {
            Text(
                "Only $available sarees are available to give",
                color = StatusPending,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Text("Polish type", color = WarmGrey, fontSize = 13.sp)
        ChoiceRow(
            POLISH_TYPES.map { "$it – ₹${polishRate(it)}" },
            POLISH_TYPES.firstOrNull { it == polishType }?.let { "$it – ₹${polishRate(it)}" }
        ) { label -> polishType = POLISH_TYPES.first { label.startsWith(it) } }

        OutlinedTextField(
            value = shop,
            onValueChange = { shop = it },
            label = { Text("Polishing shop name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (state.providers.isNotEmpty()) {
            ChoiceRow(state.providers, shop.takeIf { it in state.providers }) { shop = it }
        }

        // Automatic total
        StatTile(
            label = if (rate > 0L) "Total polishing cost  ($qtyI × ₹$rate)"
            else "Total polishing cost (select polish type)",
            value = rupee(totalL),
            modifier = Modifier.fillMaxWidth(),
            valueColor = Burgundy
        )

        NumberField(paid, "Amount paid now (₹)", 8) { v ->
            val n = v.toLongOrNull() ?: 0L
            paid = if (n > totalL) (if (totalL > 0L) totalL.toString() else "") else v
        }

        if (paidL > 0L) {
            Text("Payment mode", color = WarmGrey, fontSize = 13.sp)
            ChoiceRow(POLISH_MODES, mode) { mode = it }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Remaining balance", color = WarmGrey, fontSize = 14.sp)
            Text(
                rupee(maxOf(0L, balance)),
                color = if (balance > 0L) StatusPending else StatusPaid,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (optional)") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { onSave(date, qtyI, polishType, shop, paidL, mode, note) },
            enabled = !state.saving,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Burgundy,
                contentColor = Ivory
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(if (state.saving) "Saving…" else "Save batch", fontSize = 16.sp)
        }
    }
}