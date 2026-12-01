@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.example.jayalakshmi.presentation.materials

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.PayStatus
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPartial
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val INDIA: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()
private val DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
private val STAMP_FMT = DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.ENGLISH)

fun rupees(v: Long): String = "₹" + NumberFormat.getNumberInstance(INDIA).format(v)

fun showDate(iso: String): String =
    try { LocalDate.parse(iso).format(DATE_FMT) } catch (e: Exception) { iso }

fun showDate(d: LocalDate): String = d.format(DATE_FMT)

fun showStamp(ms: Long): String =
    if (ms <= 0L) "" else Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(STAMP_FMT)

fun fmtQty(d: Double): String = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()

@Composable
fun StatusChip(status: PayStatus) {
    val (label, color) = when (status) {
        PayStatus.PAID -> "Paid" to StatusPaid
        PayStatus.PARTIAL -> "Partial" to StatusPartial
        PayStatus.PENDING -> "Pending" to StatusPending
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Burgundy else SoftBeige)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            color = if (selected) Ivory else Charcoal,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

@Composable
fun FieldLabel(text: String) {
    Text(text, color = WarmGrey, fontSize = 12.sp)
    Spacer(Modifier.height(6.dp))
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Burgundy,
    unfocusedBorderColor = Color(0xFFE0D5C2),
    focusedLabelColor = Burgundy,
    unfocusedLabelColor = WarmGrey,
    cursorColor = Burgundy,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedTextColor = Charcoal,
    unfocusedTextColor = Charcoal
)

@Composable
fun DateField(date: LocalDate, onChange: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)
    val custom = date != today && date != yesterday

    Column {
        FieldLabel("Date")
        ChipRow {
            SelectChip("Today", date == today) { onChange(today) }
            SelectChip("Yesterday", date == yesterday) { onChange(yesterday) }
            SelectChip(if (custom) showDate(date) else "Pick date", custom) { open = true }
        }
    }

    if (open) {
        val st = rememberDatePickerState(
            initialSelectedDateMillis =
                date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let {
                        onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    open = false
                }) { Text("OK", color = Burgundy) }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text("Cancel", color = WarmGrey) }
            }
        ) { DatePicker(state = st) }
    }
}

private val SUCCESS_MESSAGES = setOf(
    "Purchase saved", "Purchase updated", "Payment recorded", "Payment reversed"
)

/** Closes a sheet/dialog after the save finished successfully. */
@Composable
fun CloseOnSuccess(message: String?, saving: Boolean, onClose: () -> Unit) {
    var success by remember { mutableStateOf(false) }
    LaunchedEffect(message) {
        if (message != null && message in SUCCESS_MESSAGES) success = true
    }
    LaunchedEffect(saving, success) {
        if (success && !saving) onClose()
    }
}