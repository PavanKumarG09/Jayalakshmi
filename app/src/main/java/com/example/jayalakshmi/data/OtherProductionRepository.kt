package com.example.jayalakshmi.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.LocalDate

data class OtherEntry(
    val id: String = "",
    val date: String = "",
    val receivedFrom: String = "",
    val sarees: Int = 0,
    val totalAmount: Long = 0L,
    val paidAmount: Long = 0L,
    val recordedBy: String = "",
    val editCount: Int = 0,
    val lastEditedBy: String = "",
    val lastEditedAt: Long = 0L
) {
    val balance: Long get() = (totalAmount - paidAmount).coerceAtLeast(0L)
}

data class OtherPayment(
    val id: String,
    val amount: Long,
    val date: String,
    val recordedBy: String,
    val type: String = ""
)

data class OtherEdit(
    val id: String,
    val editedBy: String,
    val editedAt: Long,
    val changes: List<String>
)

object OtherProductionRepository {
    private const val COL = "otherProduction"
    private val db get() = FirebaseFirestore.getInstance()

    fun observeEntries(): Flow<List<OtherEntry>> = callbackFlow {
        val reg = db.collection(COL).addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { d ->
                if (d.getBoolean("deleted") == true) return@mapNotNull null
                val date = d.getString("date") ?: return@mapNotNull null
                OtherEntry(
                    id = d.id,
                    date = date,
                    receivedFrom = d.getString("receivedFrom") ?: "",
                    sarees = (d.getLong("sarees") ?: 0L).toInt(),
                    totalAmount = d.getLong("totalAmount") ?: 0L,
                    paidAmount = d.getLong("paidAmount") ?: 0L,
                    recordedBy = d.getString("recordedBy") ?: "",
                    editCount = (d.getLong("editCount") ?: 0L).toInt(),
                    lastEditedBy = d.getString("lastEditedBy") ?: "",
                    lastEditedAt = d.getTimestamp(
                        "lastEditedAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()?.time ?: 0L
                )
            }?.sortedByDescending { it.date } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observePayments(
        entryId: String,
        onChange: (List<OtherPayment>) -> Unit
    ): ListenerRegistration =
        db.collection(COL).document(entryId).collection("payments")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onChange(emptyList())
                    return@addSnapshotListener
                }
                onChange(
                    snap?.documents?.map { d ->
                        OtherPayment(
                            id = d.id,
                            amount = d.getLong("amount") ?: 0L,
                            date = d.getString("date") ?: "",
                            recordedBy = d.getString("recordedBy") ?: "",
                            type = d.getString("type") ?: ""
                        )
                    }?.sortedBy { it.date } ?: emptyList()
                )
            }

    fun observeEdits(
        entryId: String,
        onChange: (List<OtherEdit>) -> Unit
    ): ListenerRegistration =
        db.collection(COL).document(entryId).collection("edits")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onChange(emptyList())
                    return@addSnapshotListener
                }
                onChange(
                    snap?.documents?.map { d ->
                        OtherEdit(
                            id = d.id,
                            editedBy = d.getString("editedBy") ?: "",
                            editedAt = d.getTimestamp(
                                "editedAt",
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )?.toDate()?.time ?: 0L,
                            changes = (d.get("changes") as? List<*>)
                                ?.mapNotNull { it as? String } ?: emptyList()
                        )
                    }?.sortedByDescending { it.editedAt } ?: emptyList()
                )
            }

    /** Saves one weekly collection. If something was paid now, it is also logged as a payment. */
    fun addEntry(
        date: String,
        receivedFrom: String,
        sarees: Int,
        total: Long,
        paid: Long,
        by: String,
        onDone: (Boolean) -> Unit
    ) {
        val ref = db.collection(COL).document()
        val batch = db.batch()
        batch.set(
            ref,
            hashMapOf(
                "date" to date,
                "receivedFrom" to receivedFrom.trim(),
                "sarees" to sarees,
                "totalAmount" to total,
                "paidAmount" to paid,
                "recordedBy" to by,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        if (paid > 0) {
            batch.set(
                ref.collection("payments").document(),
                hashMapOf(
                    "amount" to paid,
                    "date" to date,
                    "recordedBy" to by,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit()
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    /** Safe payment: re-checks the balance on the server side inside a transaction. */
    fun addPayment(
        entryId: String,
        amount: Long,
        date: String,
        by: String,
        onDone: (String?) -> Unit
    ) {
        val ref = db.collection(COL).document(entryId)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val total = snap.getLong("totalAmount") ?: 0L
            val paid = snap.getLong("paidAmount") ?: 0L
            if (amount <= 0L || paid + amount > total) {
                throw IllegalStateException("EXCEEDS")
            }
            tx.update(ref, "paidAmount", paid + amount)
            tx.set(
                ref.collection("payments").document(),
                hashMapOf(
                    "amount" to amount,
                    "date" to date,
                    "recordedBy" to by,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            Unit
        }
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener {
                onDone(
                    if (it.message?.contains("EXCEEDS") == true)
                        "Payment is more than the balance"
                    else "Could not save. Check internet and Firestore rules"
                )
            }
    }

    /**
     * Edits one entry in place (same document, no duplicate).
     * - [base] is the entry as it was when the edit dialog opened. If someone else changed it
     *   meanwhile, the save is refused so nobody's change is silently overwritten.
     * - If the paid amount changes, the difference is logged as an "adjustment" payment line,
     *   so the payment history always adds up to the paid amount. Nothing is deleted.
     * - Every edit is written to the entry's "edits" log (who, when, old -> new).
     */
    fun editEntry(
        base: OtherEntry,
        date: String,
        receivedFrom: String,
        sarees: Int,
        total: Long,
        paid: Long,
        by: String,
        onDone: (String?) -> Unit
    ) {
        val ref = db.collection(COL).document(base.id)
        val from = receivedFrom.trim()
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val curEdits = snap.getLong("editCount") ?: 0L
            val curPaid = snap.getLong("paidAmount") ?: 0L
            if (curEdits != base.editCount.toLong() || curPaid != base.paidAmount) {
                throw IllegalStateException("CHANGED")
            }
            if (from.isEmpty() || sarees <= 0 || total <= 0L || paid < 0L || paid > total) {
                throw IllegalStateException("INVALID")
            }

            val oldDate = snap.getString("date") ?: ""
            val oldFrom = snap.getString("receivedFrom") ?: ""
            val oldSarees = (snap.getLong("sarees") ?: 0L).toInt()
            val oldTotal = snap.getLong("totalAmount") ?: 0L

            val changes = mutableListOf<String>()
            if (date != oldDate) changes.add("Date: $oldDate -> $date")
            if (from != oldFrom) {
                changes.add("Received from: " + oldFrom.ifBlank { "(not recorded)" } + " -> " + from)
            }
            if (sarees != oldSarees) changes.add("Sarees: $oldSarees -> $sarees")
            if (total != oldTotal) changes.add("Total: Rs. $oldTotal -> Rs. $total")
            if (paid != curPaid) changes.add("Paid: Rs. $curPaid -> Rs. $paid")

            if (changes.isNotEmpty()) {
                tx.update(
                    ref,
                    hashMapOf<String, Any>(
                        "date" to date,
                        "receivedFrom" to from,
                        "sarees" to sarees,
                        "totalAmount" to total,
                        "paidAmount" to paid,
                        "editCount" to (curEdits + 1L),
                        "lastEditedBy" to by,
                        "lastEditedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (paid != curPaid) {
                    tx.set(
                        ref.collection("payments").document(),
                        hashMapOf(
                            "amount" to (paid - curPaid),
                            "date" to LocalDate.now().toString(),
                            "recordedBy" to by,
                            "type" to "adjustment",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.set(
                    ref.collection("edits").document(),
                    hashMapOf(
                        "editedBy" to by,
                        "editedAt" to FieldValue.serverTimestamp(),
                        "changes" to changes
                    )
                )
            }
            Unit
        }
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener {
                val msg = it.message ?: ""
                onDone(
                    when {
                        msg.contains("CHANGED") ->
                            "This entry was changed by someone else. Close and open it again to see the latest."
                        msg.contains("INVALID") -> "Please check the values entered"
                        else -> "Could not save. Check internet and Firestore rules"
                    }
                )
            }
    }

    /**
     * Soft delete: the entry is marked deleted and disappears from the list, monthly
     * report and totals. Its payment history and edit log stay in Firestore.
     * Refused if someone else changed the entry meanwhile.
     */
    fun deleteEntry(
        base: OtherEntry,
        by: String,
        onDone: (String?) -> Unit
    ) {
        val ref = db.collection(COL).document(base.id)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val curEdits = snap.getLong("editCount") ?: 0L
            val curPaid = snap.getLong("paidAmount") ?: 0L
            if (curEdits != base.editCount.toLong() || curPaid != base.paidAmount) {
                throw IllegalStateException("CHANGED")
            }
            tx.update(
                ref,
                hashMapOf<String, Any>(
                    "deleted" to true,
                    "deletedBy" to by,
                    "deletedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                ref.collection("edits").document(),
                hashMapOf(
                    "editedBy" to by,
                    "editedAt" to FieldValue.serverTimestamp(),
                    "changes" to listOf(
                        "Entry deleted (" + base.date + ", " +
                                base.receivedFrom.ifBlank { "not recorded" } + ", " +
                                base.sarees + " sarees, Rs. " + base.totalAmount +
                                ", paid Rs. " + base.paidAmount + ")"
                    )
                )
            )
            Unit
        }
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener {
                onDone(
                    if (it.message?.contains("CHANGED") == true)
                        "This entry was changed by someone else. Close and open it again to see the latest."
                    else "Could not delete. Check internet and Firestore rules"
                )
            }
    }
}