package com.example.jayalakshmi.presentation.cutting

import com.google.firebase.firestore.Exclude

/**
 * Firestore: cuttingEntries/{id}
 * dateKey is ISO "yyyy-MM-dd" so day and month queries are simple string ranges.
 */
data class CuttingEntry(
    val id: String = "",
    val supplierName: String = "",
    val sareeCount: Long = 0L,
    val pricePerSaree: Double = 0.0,
    val totalAmount: Double = 0.0,
    val amountPaid: Double = 0.0,
    val dateKey: String = "",
    val createdAt: Long = 0L,
    val createdBy: String = ""
) {
    @get:Exclude
    val balancePending: Double
        get() = (totalAmount - amountPaid).coerceAtLeast(0.0)

    @get:Exclude
    val isPaid: Boolean
        get() = totalAmount > 0.0 && balancePending <= 0.0
}

/** Firestore: cuttingEntries/{id}/payments/{paymentId} */
data class CuttingPayment(
    val id: String = "",
    val amount: Double = 0.0,
    val dateKey: String = "",
    val createdAt: Long = 0L,
    val recordedBy: String = ""
)

data class CuttingSummary(
    val sarees: Long = 0L,
    val total: Double = 0.0,
    val paid: Double = 0.0
) {
    val balance: Double get() = (total - paid).coerceAtLeast(0.0)
}

fun List<CuttingEntry>.toSummary() = CuttingSummary(
    sarees = sumOf { it.sareeCount },
    total = sumOf { it.totalAmount },
    paid = sumOf { it.amountPaid }
)