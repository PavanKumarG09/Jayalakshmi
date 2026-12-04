package com.example.jayalakshmi.presentation.polishing

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.CollectStatus
import com.example.jayalakshmi.data.PayStatus
import com.example.jayalakshmi.presentation.production.PickDateDialog
import com.example.jayalakshmi.presentation.production.entryDateFormat
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPartial
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val POLISH_MODES = listOf("Cash", "UPI", "Bank")
val POLISH_MEMBERS = listOf("Pavan", "Charan", "Anitha")

/** Messages from the ViewModel that mean "saved OK" (used to close sheets). */
val SUCCESS_MESSAGES = setOf(
    "Batch saved", "Batch updated", "Payment recorded", "Payment reversed",
    "Marked ready for collection", "Moved back to polishing",
    "Collection recorded", "Collection reversed"
)

fun rupee(n: Long): String = "₹" + "%,d".format(n)

private val prettyFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

fun prettyDate(s: String): String =
    runCatching { LocalDate.parse(s).format(prettyFmt) }.getOrDefault(s)

fun payColor(s: PayStatus): Color = when (s) {
    PayStatus.PAID -> StatusPaid
    PayStatus.PARTIAL -> StatusPartial
    PayStatus.PENDING -> StatusPending
}

fun payLabel(s: PayStatus): String = when (s) {
    PayStatus.PAID -> "Paid"
    PayStatus.PARTIAL -> "Partial"
    PayStatus.PENDING -> "Pending"
}

fun collectColor(s: CollectStatus): Color = when (s) {
    CollectStatus.COLLECTED -> StatusPaid
    CollectStatus.PARTIAL -> StatusPartial
    CollectStatus.READY -> Burgundy
    CollectStatus.SENT -> WarmGrey
}

fun collectLabel(s: CollectStatus): String = when (s) {
    CollectStatus.COLLECTED -> "Fully Collected"
    CollectStatus.PARTIAL -> "Partially Collected"
    CollectStatus.READY -> "Ready to collect"
    CollectStatus.SENT -> "At Polishing"
}

@Composable
fun StatusChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Charcoal
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SoftBeige)
            .padding(12.dp)
    ) {
        Text(label, fontSize = 11.sp, color = WarmGrey)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Ivory,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                title,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = Burgundy
            )
            content()
        }
    }
}

@Composable
fun DateField(label: String, date: LocalDate, onChange: (LocalDate) -> Unit) {
    var show by remember { mutableStateOf(false) }
    Text(label, color = WarmGrey, fontSize = 13.sp)
    OutlinedButton(
        onClick = { show = true },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            Icons.Default.CalendarMonth,
            contentDescription = null,
            tint = Burgundy,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(date.format(entryDateFormat), color = Burgundy)
    }
    if (show) {
        PickDateDialog(
            initial = date,
            onPicked = onChange,
            onDismiss = { show = false }
        )
    }
}

@Composable
fun NumberField(value: String, label: String, max: Int, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(max)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun ChoiceRow(options: List<String>, selected: String?, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { opt ->
            FilterChip(
                selected = selected == opt,
                onClick = { onSelect(opt) },
                label = { Text(opt) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Burgundy,
                    selectedLabelColor = Ivory
                )
            )
        }
    }
}