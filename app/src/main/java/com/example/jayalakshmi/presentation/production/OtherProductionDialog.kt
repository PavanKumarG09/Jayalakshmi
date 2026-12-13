package com.example.jayalakshmi.presentation.production

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.WarmGrey

@Composable
fun OtherProductionDialog(
    monthLabel: String,
    current: Int,
    saving: Boolean,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(if (current > 0) current.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ivory,
        title = {
            Text("Other production", fontFamily = FontFamily.Serif, color = Burgundy)
        },
        text = {
            Column {
                Text(
                    "Sarees made outside Looms 1 to 6 during $monthLabel. " +
                            "This is added to the monthly total.",
                    fontSize = 14.sp,
                    color = WarmGrey
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { v -> text = v.filter { it.isDigit() }.take(6) },
                    label = { Text("Number of sarees") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(text.toIntOrNull() ?: 0) },
                enabled = text.isNotBlank() && !saving
            ) {
                Text("Save", color = Burgundy)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WarmGrey) }
        }
    )
}