package com.example.jayalakshmi.presentation.production

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.LoomEntry
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.StatusPartial
import com.example.jayalakshmi.ui.theme.WarmGrey
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

val entryDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEntrySheet(
    entries: List<LoomEntry>,
    initialLoom: Int,
    initialDate: LocalDate,
    saving: Boolean,
    loomCount: Int = LoomEntry.LOOM_COUNT,
    canDelete: Boolean = true,
    onSave: (loom: Int, date: LocalDate, sarees: Int) -> Unit,
    onDelete: (LoomEntry) -> Unit,
    onDismiss: () -> Unit
) {
    var loom by remember { mutableIntStateOf(initialLoom) }
    var date by remember { mutableStateOf(initialDate) }
    var text by remember { mutableStateOf("") }
    var showPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val existing = entries.firstOrNull {
        it.loomNumber == loom && it.date == date.toString()
    }

    LaunchedEffect(loom, date) {
        text = existing?.sarees?.toString() ?: ""
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Ivory,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existing != null) "Edit production entry" else "Daily production entry",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = Burgundy
            )

            Text("Select loom", color = WarmGrey, fontSize = 13.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (n in 1..loomCount) {
                FilterChip(
                        selected = loom == n,
                        onClick = { loom = n },
                        label = { Text("Loom $n") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Burgundy,
                            selectedLabelColor = Ivory
                        )
                    )
                }
            }

            Text("Production date", color = WarmGrey, fontSize = 13.sp)
            OutlinedButton(
                onClick = { showPicker = true },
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

            OutlinedTextField(
                value = text,
                onValueChange = { v -> text = v.filter { it.isDigit() }.take(4) },
                label = { Text("Sarees produced") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Delete button: only shown when an entry exists for this loom + date
            if (existing != null && canDelete) {
                Text(
                    "An entry already exists for this loom and date. Saving will update it.",
                    color = StatusPartial,
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    text.toIntOrNull()?.let { onSave(loom, date, it) }
                },
                enabled = text.isNotBlank() && !saving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Burgundy,
                    contentColor = Ivory
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    if (existing != null) "Update entry" else "Save entry",
                    fontSize = 16.sp
                )
            }

            // Delete button: only shown when an entry exists for this loom + date
            if (existing != null) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !saving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Delete entry", color = Burgundy, fontSize = 16.sp)
                }
            }
        }
    }

    if (showDeleteConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Ivory,
            title = { Text("Delete entry", color = Burgundy) },
            text = {
                Text(
                    "Are you sure you want to delete this entry?\n\n" +
                            "Loom $loom • ${date.format(entryDateFormat)} • ${existing.sarees} sarees"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(existing)
                }) { Text("Delete", color = Burgundy) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        )
    }

    if (showPicker) {
        PickDateDialog(
            initial = date,
            onPicked = { date = it },
            onDismiss = { showPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickDateDialog(
    initial: LocalDate?,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val todayMillis = remember {
        LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= todayMillis
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let {
                    onPicked(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                }
                onDismiss()
            }) { Text("OK", color = Burgundy) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WarmGrey) }
        }
    ) {
        DatePicker(state = pickerState)
    }
}