package com.example.jayalakshmi.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

class MaterialRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val col = db.collection("materialPurchases")

    fun observePurchases(): Flow<List<MaterialPurchase>> = callbackFlow {
        val reg = col.addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { d ->
                d.toObject(MaterialPurchase::class.java)?.copy(id = d.id)
            } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observePayments(purchaseId: String): Flow<List<MaterialPayment>> = callbackFlow {
        val reg = col.document(purchaseId).collection("payments")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(MaterialPayment::class.java)?.copy(id = d.id)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun addPurchase(
        date: String,
        material: String,
        supplier: String,
        quantity: Double,
        unit: String,
        totalAmount: Long,
        purchasedBy: String,
        note: String,
        userName: String
    ): Result<Unit> = try {
        val ref = col.document()
        val now = System.currentTimeMillis()
        ref.set(
            MaterialPurchase(
                id = ref.id,
                date = date,
                material = material,
                supplier = supplier,
                quantity = quantity,
                unit = unit,
                totalAmount = totalAmount,
                paidAmount = 0L,
                purchasedBy = purchasedBy,
                note = note,
                createdBy = userName,
                createdAt = now,
                updatedBy = userName,
                updatedAt = now
            )
        ).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Edit a purchase. The paid amount is never touched here. */
    suspend fun updatePurchase(
        id: String,
        date: String,
        material: String,
        supplier: String,
        quantity: Double,
        unit: String,
        totalAmount: Long,
        purchasedBy: String,
        note: String,
        userName: String
    ): Result<Unit> = try {
        val ref = col.document(id)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) throw IllegalStateException("Purchase not found")
            val paid = snap.getLong("paidAmount") ?: 0L
            if (totalAmount < paid) {
                throw IllegalStateException(
                    "Total cannot be less than the amount already paid (₹$paid)"
                )
            }
            tx.update(
                ref,
                mapOf(
                    "date" to date,
                    "material" to material,
                    "supplier" to supplier,
                    "quantity" to quantity,
                    "unit" to unit,
                    "totalAmount" to totalAmount,
                    "purchasedBy" to purchasedBy,
                    "note" to note,
                    "updatedBy" to userName,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            Unit
        }.await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Adds a separate payment record. Blocks paying more than the balance. */
    suspend fun addPayment(
        purchaseId: String,
        amount: Long,
        date: String,
        mode: String,
        note: String,
        userName: String
    ): Result<Unit> = try {
        val ref = col.document(purchaseId)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) throw IllegalStateException("Purchase not found")
            val total = snap.getLong("totalAmount") ?: 0L
            val paid = snap.getLong("paidAmount") ?: 0L
            if (amount <= 0L) throw IllegalStateException("Enter an amount above 0")
            if (paid + amount > total) {
                throw IllegalStateException(
                    "Amount is more than the balance due (₹${total - paid})"
                )
            }
            val now = System.currentTimeMillis()
            val payRef = ref.collection("payments").document()
            tx.set(
                payRef,
                MaterialPayment(
                    id = payRef.id,
                    purchaseId = purchaseId,
                    type = "payment",
                    amount = amount,
                    date = date,
                    mode = mode,
                    note = note,
                    createdBy = userName,
                    createdAt = now
                )
            )
            tx.update(
                ref,
                mapOf(
                    "paidAmount" to (paid + amount),
                    "updatedBy" to userName,
                    "updatedAt" to now
                )
            )
            Unit
        }.await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Payments are never edited or deleted. This adds a "reversal" record
     * (document id "rev_<paymentId>", so a payment can only be reversed once).
     */
    suspend fun reversePayment(
        purchaseId: String,
        paymentId: String,
        note: String,
        userName: String
    ): Result<Unit> = try {
        val ref = col.document(purchaseId)
        val payRef = ref.collection("payments").document(paymentId)
        val revRef = ref.collection("payments").document("rev_$paymentId")
        db.runTransaction { tx ->
            val purchase = tx.get(ref)
            val pay = tx.get(payRef)
            val rev = tx.get(revRef)
            if (!purchase.exists()) throw IllegalStateException("Purchase not found")
            if (!pay.exists() || pay.getString("type") != "payment") {
                throw IllegalStateException("Payment not found")
            }
            if (rev.exists()) throw IllegalStateException("This payment is already reversed")

            val amount = pay.getLong("amount") ?: 0L
            val paid = purchase.getLong("paidAmount") ?: 0L
            val now = System.currentTimeMillis()

            tx.set(
                revRef,
                MaterialPayment(
                    id = revRef.id,
                    purchaseId = purchaseId,
                    type = "reversal",
                    reversesId = paymentId,
                    amount = amount,
                    date = LocalDate.now().toString(),
                    mode = pay.getString("mode") ?: "",
                    note = note,
                    createdBy = userName,
                    createdAt = now
                )
            )
            tx.update(
                ref,
                mapOf(
                    "paidAmount" to maxOf(0L, paid - amount),
                    "updatedBy" to userName,
                    "updatedAt" to now
                )
            )
            Unit
        }.await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}