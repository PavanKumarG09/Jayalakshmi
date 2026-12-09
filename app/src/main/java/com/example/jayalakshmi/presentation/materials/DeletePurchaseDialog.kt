@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.jayalakshmi.presentation.materials

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.data.MaterialPurchase
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey

@Composable
fun DeletePurchaseDialog(
    purchase: MaterialPurchase,
    saving: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                "Delete this purchase?",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = Burgundy
            )
        },
        text = {
            Text(
                "${purchase.material}  ·  ${fmtQty(purchase.quantity)} ${purchase.unit}  ·  " +
                        "${rupees(purchase.totalAmount)} on ${showDate(purchase.date)} " +
                        "will be deleted permanently, along with its payment history. " +
                        "The saved price per kg is not changed.",
                color = WarmGrey,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !saving) {
                Text("Delete", color = StatusPending, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WarmGrey) }
        }
    )
}