package com.example.jayalakshmi.data

const val INITIAL_PAYMENT_NOTE = "Paid at the time of giving"

const val POLISH_SINGLE = "Single Polish"
const val POLISH_DOUBLE = "Double Polish"
val POLISH_TYPES = listOf(POLISH_SINGLE, POLISH_DOUBLE)

/** Cost per saree for each polish type. Unknown / old records return 0. */
fun polishRate(type: String): Long = when (type) {
    POLISH_SINGLE -> 18L
    POLISH_DOUBLE -> 23L
    else -> 0L
}

enum class CollectStatus { SENT, READY, PARTIAL, COLLECTED }

data class PolishingBatch(
    val id: String = "",
    val batchNo: String = "",          // PB-001
    val date: String = "",             // yyyy-MM-dd, date given for polishing
    val loomNumber: Int = 0,           // 0 = combined production (new). 1..6 only on older entries
    val quantity: Int = 0,
    val polishType: String = "",       // "Single Polish" / "Double Polish". "" on older records
    val ratePerSaree: Long = 0L,       // rate used when saved. 0 on older records
    val provider: String = "",
    val totalAmount: Long = 0L,
    val paidAmount: Long = 0L,         // changed only by payment records
    val ready: Boolean = false,
    val readyDate: String = "",
    val collectedQty: Int = 0,         // changed only by collection records
    val lastCollectionDate: String = "",
    val givenBy: String = "",          // logged-in user who gave the sarees
    val note: String = "",
    val createdBy: String = "",
    val createdAt: Long = 0L,
    val updatedBy: String = "",
    val updatedAt: Long = 0L
) {
    fun balance(): Long = totalAmount - paidAmount

    fun payStatus(): PayStatus = when {
        paidAmount <= 0L -> PayStatus.PENDING
        paidAmount >= totalAmount -> PayStatus.PAID
        else -> PayStatus.PARTIAL
    }

    fun collectStatus(): CollectStatus = when {
        collectedQty >= quantity -> CollectStatus.COLLECTED
        collectedQty > 0 -> CollectStatus.PARTIAL
        ready -> CollectStatus.READY
        else -> CollectStatus.SENT
    }

    /** Sarees still at the polishing shop. */
    fun remaining(): Int = quantity - collectedQty
}

/**
 * Stored under polishingBatches/{id}/collections/{collectionId}.
 * Never edited or deleted. A mistake is fixed with a "reversal" record.
 * givenBy = who gave the sarees, collectedBy = who picked them up,
 * createdBy = the logged-in user who recorded the entry.
 */
data class PolishCollection(
    val id: String = "",
    val batchId: String = "",
    val type: String = "collection",   // "collection" or "reversal"
    val reversesId: String = "",
    val quantity: Int = 0,
    val date: String = "",
    val givenBy: String = "",
    val collectedBy: String = "",
    val note: String = "",
    val createdBy: String = "",
    val createdAt: Long = 0L
)

/** One day of Loom Production, read from the existing loomEntries records. */
data class ProductionRow(val loom: Int, val date: String, val sarees: Int)

/** Production only. Polishing is tracked for all looms together. */
data class LoomTracking(
    val loom: Int,
    val produced: Int,
    val producedOnDate: Int
)

/** Everything for one selected date (all looms combined). */
data class DayReport(
    val date: String,
    val produced: Int,
    val batches: List<PolishingBatch>
) {
    val given: Int get() = batches.sumOf { it.quantity }
    val collected: Int get() = batches.sumOf { it.collectedQty }
    val atShop: Int get() = given - collected
    val cost: Long get() = batches.sumOf { it.totalAmount }
    val paid: Long get() = batches.sumOf { it.paidAmount }
    val balance: Long get() = cost - paid

    val status: CollectStatus
        get() = when {
            given == 0 -> CollectStatus.SENT
            collected >= given -> CollectStatus.COLLECTED
            collected > 0 -> CollectStatus.PARTIAL
            else -> CollectStatus.SENT
        }
}