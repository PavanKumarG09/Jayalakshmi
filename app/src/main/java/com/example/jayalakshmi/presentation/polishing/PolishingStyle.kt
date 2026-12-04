package com.example.jayalakshmi.presentation.polishing

import androidx.compose.ui.graphics.Color
import com.example.jayalakshmi.data.CollectStatus
import com.example.jayalakshmi.data.PayStatus
import com.example.jayalakshmi.data.PolishCollection
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPending

val GivenByColor = Color(0xFF1F5FA8)      // blue
val CollectedByColor = Color(0xFF7B3FA0)  // purple
val OrangeStatus = Color(0xFFE08A1E)      // partially paid / partially collected
val AtPolishingColor = Burgundy           // at polishing
val ReadyColor = Color(0xFF0E8A8A)        // ready to collect

fun payStatusText(s: PayStatus): String = when (s) {
    PayStatus.PAID -> "Fully Paid"
    PayStatus.PARTIAL -> "Partially Paid"
    PayStatus.PENDING -> "Payment Pending"
}

fun payStatusColor(s: PayStatus): Color = when (s) {
    PayStatus.PAID -> StatusPaid
    PayStatus.PARTIAL -> OrangeStatus
    PayStatus.PENDING -> StatusPending
}

fun collectStatusText(s: CollectStatus): String = when (s) {
    CollectStatus.COLLECTED -> "Fully Collected"
    CollectStatus.PARTIAL -> "Partially Collected"
    CollectStatus.READY -> "Ready to collect"
    CollectStatus.SENT -> "At Polishing"
}

fun collectStatusColor(s: CollectStatus): Color = when (s) {
    CollectStatus.COLLECTED -> StatusPaid
    CollectStatus.PARTIAL -> OrangeStatus
    CollectStatus.READY -> ReadyColor
    CollectStatus.SENT -> AtPolishingColor
}

/** Collection records that are not reversed. */
fun activeCollections(list: List<PolishCollection>): List<PolishCollection> {
    val reversed = list.filter { it.type == "reversal" }.map { it.reversesId }.toSet()
    return list.filter { it.type == "collection" && it.id !in reversed }
}