package com.example.jayalakshmi.data

enum class PayStatus { PENDING, PARTIAL, PAID }

data class MaterialPurchase(
    val id: String = "",
    val date: String = "",             // "yyyy-MM-dd"
    val material: String = "",         // Warp, Threads, Cone, Kalabath
    val supplier: String = "",
    val quantity: Double = 0.0,
    val unit: String = "kg",
    val totalAmount: Long = 0L,        // typed manually, in rupees
    val paidAmount: Long = 0L,         // updated only by payment transactions
    val purchasedBy: String = "",
    val note: String = "",
    val createdBy: String = "",
    val createdAt: Long = 0L,
    val updatedBy: String = "",
    val updatedAt: Long = 0L
) {
    fun balance(): Long = totalAmount - paidAmount

    fun status(): PayStatus = when {
        paidAmount <= 0L -> PayStatus.PENDING
        paidAmount >= totalAmount -> PayStatus.PAID
        else -> PayStatus.PARTIAL
    }

    companion object {
        val MATERIALS = listOf("Warp", "Threads", "Cone", "Kalabath")
        val UNITS = listOf("kg", "bundle", "beam", "piece")
        val MEMBERS = listOf("Pavan", "Charan", "Anitha")
        val MODES = listOf("Cash", "UPI", "Bank")
    }
}

/**
 * Stored under materialPurchases/{id}/payments/{paymentId}.
 * Never edited or deleted. A mistake is fixed with a "reversal" record.
 */
data class MaterialPayment(
    val id: String = "",
    val purchaseId: String = "",
    val type: String = "payment",      // "payment" or "reversal"
    val reversesId: String = "",       // for a reversal: the payment it cancels
    val amount: Long = 0L,
    val date: String = "",
    val mode: String = "Cash",
    val note: String = "",
    val createdBy: String = "",
    val createdAt: Long = 0L
)