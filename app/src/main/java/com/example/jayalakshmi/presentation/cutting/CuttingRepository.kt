package com.example.jayalakshmi.presentation.cutting

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.YearMonth

/** Uses only the new "cuttingEntries" collection. Nothing else in Firestore is read or written. */
class CuttingRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val col get() = db.collection(COLLECTION)

    fun observeByDate(dateKey: String): Flow<List<CuttingEntry>> =
        observe(col.whereEqualTo("dateKey", dateKey))

    fun observeByMonth(month: YearMonth): Flow<List<CuttingEntry>> {
        val start = month.atDay(1).toString()
        val end = month.plusMonths(1).atDay(1).toString()
        return observe(
            col.whereGreaterThanOrEqualTo("dateKey", start).whereLessThan("dateKey", end)
        )
    }

    private fun observe(query: Query): Flow<List<CuttingEntry>> = callbackFlow {
        val reg = query.addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            val list = snap?.documents.orEmpty().mapNotNull { d ->
                d.toObject(CuttingEntry::class.java)?.copy(id = d.id)
            }.sortedWith(compareBy<CuttingEntry> { it.dateKey }.thenBy { it.createdAt })
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observePayments(entryId: String): Flow<List<CuttingPayment>> = callbackFlow {
        val reg = col.document(entryId).collection(PAYMENTS).addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            trySend(
                snap?.documents.orEmpty().mapNotNull { d ->
                    d.toObject(CuttingPayment::class.java)?.copy(id = d.id)
                }.sortedBy { it.createdAt }
            )
        }
        awaitClose { reg.remove() }
    }

    suspend fun addEntry(
        supplier: String,
        sareeCount: Long,
        pricePerSaree: Double,
        date: LocalDate,
        initialPaid: Double,
        createdBy: String
    ) {
        val total = sareeCount * pricePerSaree
        val paid = initialPaid.coerceIn(0.0, total)
        val now = System.currentTimeMillis()
        val ref = col.document()
        val batch = db.batch()
        batch.set(
            ref,
            CuttingEntry(
                supplierName = supplier.trim(),
                sareeCount = sareeCount,
                pricePerSaree = pricePerSaree,
                totalAmount = total,
                amountPaid = paid,
                dateKey = date.toString(),
                createdAt = now,
                createdBy = createdBy
            )
        )
        if (paid > 0.0) {
            batch.set(
                ref.collection(PAYMENTS).document(),
                CuttingPayment(
                    amount = paid,
                    dateKey = date.toString(),
                    createdAt = now,
                    recordedBy = createdBy
                )
            )
        }
        batch.commit().await()
    }

    /** Edits the entry details only; recorded payments are kept untouched. */
    suspend fun updateEntry(
        id: String,
        supplier: String,
        sareeCount: Long,
        pricePerSaree: Double,
        date: LocalDate
    ) {
        col.document(id).update(
            mapOf(
                "supplierName" to supplier.trim(),
                "sareeCount" to sareeCount,
                "pricePerSaree" to pricePerSaree,
                "totalAmount" to sareeCount * pricePerSaree,
                "dateKey" to date.toString()
            )
        ).await()
    }

    /** Adds a payment and updates amountPaid atomically. Extra amount beyond the balance is rejected. */
    suspend fun addPayment(id: String, amount: Double, date: LocalDate, recordedBy: String) {
        val ref = col.document(id)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val total = snap.getDouble("totalAmount") ?: 0.0
            val paid = snap.getDouble("amountPaid") ?: 0.0
            require(amount > 0.0) { "Enter a valid amount" }
            require(paid + amount <= total + 0.001) { "Amount is more than the balance pending" }
            tx.update(ref, "amountPaid", paid + amount)
            tx.set(
                ref.collection(PAYMENTS).document(),
                CuttingPayment(
                    amount = amount,
                    dateKey = date.toString(),
                    createdAt = System.currentTimeMillis(),
                    recordedBy = recordedBy
                )
            )
        }.await()
    }

    suspend fun deleteEntry(id: String) {
        val ref = col.document(id)
        val payments = ref.collection(PAYMENTS).get().await()
        val batch = db.batch()
        payments.documents.forEach { batch.delete(it.reference) }
        batch.delete(ref)
        batch.commit().await()
    }

    companion object {
        const val COLLECTION = "cuttingEntries"
        const val PAYMENTS = "payments"
    }
}