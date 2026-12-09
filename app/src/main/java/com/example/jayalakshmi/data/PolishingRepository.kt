package com.example.jayalakshmi.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.YearMonth

class ReportRaw(
    val production: List<ProductionRow>,
    val batches: List<PolishingBatch>,
    val payments: Map<String, List<MaterialPayment>>,
    val collections: Map<String, List<PolishCollection>>
)

class PolishingRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val col = db.collection("polishingBatches")
    private val statsRef get() = db.collection("loomStats").document("all")
    private val counterRef get() = db.collection("counters").document("polishing")

    private fun friendly(e: Throwable): String {
        var t: Throwable? = e
        while (t != null) {
            if (t is IllegalStateException) return t.message ?: "Could not save"
            t = t.cause
        }
        val m = e.message ?: ""
        return when {
            m.contains("PERMISSION_DENIED", true) -> "Not allowed. Check Firestore rules"
            m.contains("UNAVAILABLE", true) -> "No internet connection"
            m.isBlank() -> "Could not save"
            else -> m
        }
    }

    private inline fun <T> attempt(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(friendly(e)))
    }

    // ---------- Live data ----------

    fun observeBatches(): Flow<List<PolishingBatch>> = callbackFlow {
        val reg = col.addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { d ->
                d.toObject(PolishingBatch::class.java)?.copy(id = d.id)
            } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    /** Every saved Loom Production entry (loom, date, sarees). */
    fun observeProduction(): Flow<List<ProductionRow>> = callbackFlow {
        val reg = db.collection("loomEntries").addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            val rows = snap?.documents?.mapNotNull { d ->
                val loom = d.getLong("loomNumber")?.toInt() ?: return@mapNotNull null
                val date = d.getString("date") ?: return@mapNotNull null
                ProductionRow(loom, date, (d.getLong("sarees") ?: 0L).toInt())
            } ?: emptyList()
            trySend(rows)
        }
        awaitClose { reg.remove() }
    }

    fun observePayments(batchId: String): Flow<List<MaterialPayment>> = callbackFlow {
        val reg = col.document(batchId).collection("payments")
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

    fun observeCollections(batchId: String): Flow<List<PolishCollection>> = callbackFlow {
        val reg = col.document(batchId).collection("collections")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(PolishCollection::class.java)?.copy(id = d.id)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    /** Fresh total of sarees produced by all 6 looms, straight from the saved records. */
    private suspend fun producedTotal(): Int {
        val snap = db.collection("loomEntries").get().await()
        return snap.documents.sumOf { (it.getLong("sarees") ?: 0L).toInt() }
    }

    /** Fresh total of sarees already given for polishing (all batches). */
    private suspend fun givenTotal(): Int {
        val snap = col.get().await()
        return snap.documents.sumOf { (it.getLong("quantity") ?: 0L).toInt() }
    }

    // ---------- Giving sarees for polishing ----------

    /**
     * One transaction: checks the available sarees (all 6 looms combined), gives the
     * next batch number (PB-001...), saves the batch, saves the amount paid now as the
     * first payment record, and adds the quantity to the "given" counter.
     * The total cost is calculated here from the polish type:
     * Single Polish = Rs 18 per saree, Double Polish = Rs 23 per saree.
     * requestId makes the save safe against double taps and retries.
     */
    suspend fun createBatch(
        requestId: String,
        date: String,
        quantity: Int,
        polishType: String,
        provider: String,
        initialPaid: Long,
        payMode: String,
        note: String,
        userName: String
    ): Result<String> = attempt {
        if (quantity <= 0) throw IllegalStateException("Enter the number of sarees")
        val rate = polishRate(polishType)
        if (rate <= 0L) throw IllegalStateException("Select Single Polish or Double Polish")
        val totalAmount = quantity * rate
        if (initialPaid < 0L || initialPaid > totalAmount) {
            throw IllegalStateException("Amount paid cannot be more than the polishing cost")
        }
        val produced = producedTotal()
        val preSent = givenTotal()
        val batchRef = col.document(requestId)
        var batchNo = ""

        db.runTransaction { tx ->
            if (tx.get(batchRef).exists()) {
                throw IllegalStateException("This batch was already saved")
            }
            val statsSnap = tx.get(statsRef)
            val counterSnap = tx.get(counterRef)
            val sent = if (statsSnap.exists()) {
                (statsSnap.getLong("sent") ?: 0L).toInt()
            } else {
                preSent
            }
            if (sent + quantity > produced) {
                throw IllegalStateException(
                    "Only ${maxOf(0, produced - sent)} sarees are available to give"
                )
            }
            val next = (counterSnap.getLong("last") ?: 0L) + 1
            batchNo = "PB-" + next.toString().padStart(3, '0')
            val now = System.currentTimeMillis()

            tx.set(
                batchRef,
                PolishingBatch(
                    id = batchRef.id,
                    batchNo = batchNo,
                    date = date,
                    loomNumber = 0,
                    quantity = quantity,
                    polishType = polishType,
                    ratePerSaree = rate,
                    provider = provider,
                    totalAmount = totalAmount,
                    paidAmount = initialPaid,
                    ready = false,
                    collectedQty = 0,
                    givenBy = userName,
                    note = note,
                    createdBy = userName,
                    createdAt = now,
                    updatedBy = userName,
                    updatedAt = now
                )
            )
            if (initialPaid > 0L) {
                val payRef = batchRef.collection("payments").document()
                tx.set(
                    payRef,
                    MaterialPayment(
                        id = payRef.id,
                        purchaseId = batchRef.id,
                        type = "payment",
                        amount = initialPaid,
                        date = date,
                        mode = payMode,
                        note = INITIAL_PAYMENT_NOTE,
                        createdBy = userName,
                        createdAt = now
                    )
                )
            }
            tx.set(statsRef, mapOf("sent" to (sent + quantity)), SetOptions.merge())
            tx.set(counterRef, mapOf("last" to next), SetOptions.merge())
            Unit
        }.await()
        batchNo
    }

    /** Edit a batch. Paid and collected amounts are never touched. */
    suspend fun updateBatch(
        id: String,
        date: String,
        provider: String,
        quantity: Int,
        totalAmount: Long,
        note: String,
        userName: String
    ): Result<Unit> = attempt {
        val ref = col.document(id)
        val produced = producedTotal()
        val preSent = givenTotal()

        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) throw IllegalStateException("Batch not found")
            val statsSnap = tx.get(statsRef)
            val oldQty = (snap.getLong("quantity") ?: 0L).toInt()
            val oldDate = snap.getString("date") ?: ""
            val collected = (snap.getLong("collectedQty") ?: 0L).toInt()
            val paid = snap.getLong("paidAmount") ?: 0L
            val sent = if (statsSnap.exists()) {
                (statsSnap.getLong("sent") ?: 0L).toInt()
            } else {
                preSent
            }

            if (quantity <= 0) throw IllegalStateException("Enter the number of sarees")
            if (totalAmount <= 0L) throw IllegalStateException("Enter the polishing cost")
            if (quantity < collected) {
                throw IllegalStateException("$collected sarees are already collected")
            }
            if (totalAmount < paid) {
                throw IllegalStateException(
                    "Cost cannot be less than the amount already paid (₹$paid)"
                )
            }
            if (date != oldDate && (collected > 0 || paid > 0L)) {
                throw IllegalStateException(
                    "Date cannot be changed after a payment or collection is recorded"
                )
            }
            val delta = quantity - oldQty
            if (delta > 0 && sent + delta > produced) {
                throw IllegalStateException(
                    "Only ${maxOf(0, produced - sent)} more sarees are available to give"
                )
            }
            tx.update(
                ref,
                mapOf(
                    "date" to date,
                    "provider" to provider,
                    "quantity" to quantity,
                    "totalAmount" to totalAmount,
                    "note" to note,
                    "updatedBy" to userName,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            if (delta != 0) {
                tx.set(statsRef, mapOf("sent" to (sent + delta)), SetOptions.merge())
            }
            Unit
        }.await()
        Unit
    }

    // ---------- Delete ----------

    /**
     * Permanently deletes ONE polishing entry, together with its own payment and
     * collection records. Other entries are not touched. The sarees of this entry
     * go back to "available to give".
     */
    suspend fun deleteBatch(batchId: String): Result<Unit> = attempt {
        val ref = col.document(batchId)
        val preSent = givenTotal()
        val payRefs = ref.collection("payments").get().await().documents.map { it.reference }
        val colRefs = ref.collection("collections").get().await().documents.map { it.reference }

        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) throw IllegalStateException("Entry not found")
            val statsSnap = tx.get(statsRef)
            val qty = (snap.getLong("quantity") ?: 0L).toInt()
            val sent = if (statsSnap.exists()) {
                (statsSnap.getLong("sent") ?: 0L).toInt()
            } else {
                preSent
            }
            payRefs.forEach { tx.delete(it) }
            colRefs.forEach { tx.delete(it) }
            tx.delete(ref)
            tx.set(statsRef, mapOf("sent" to maxOf(0, sent - qty)), SetOptions.merge())
            Unit
        }.await()
        Unit
    }

    // ---------- Payments ----------

    suspend fun addPayment(
        batchId: String,
        amount: Long,
        date: String,
        mode: String,
        note: String,
        userName: String
    ): Result<Unit> = attempt {
        val ref = col.document(batchId)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) throw IllegalStateException("Batch not found")
            val total = snap.getLong("totalAmount") ?: 0L
            val paid = snap.getLong("paidAmount") ?: 0L
            val batchDate = snap.getString("date") ?: ""
            if (amount <= 0L) throw IllegalStateException("Enter an amount above 0")
            if (date < batchDate) {
                throw IllegalStateException(
                    "Payment date cannot be before the date the sarees were given"
                )
            }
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
                    purchaseId = batchId,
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
        Unit
    }

    /** Adds a "reversal" record (id rev_<paymentId>), so a payment can be reversed once. */
    suspend fun reversePayment(
        batchId: String,
        paymentId: String,
        note: String,
        userName: String
    ): Result<Unit> = attempt {
        val ref = col.document(batchId)
        val payRef = ref.collection("payments").document(paymentId)
        val revRef = ref.collection("payments").document("rev_$paymentId")
        db.runTransaction { tx ->
            val batch = tx.get(ref)
            val pay = tx.get(payRef)
            val rev = tx.get(revRef)
            if (!batch.exists()) throw IllegalStateException("Batch not found")
            if (!pay.exists() || pay.getString("type") != "payment") {
                throw IllegalStateException("Payment not found")
            }
            if (rev.exists()) throw IllegalStateException("This payment is already reversed")

            val amount = pay.getLong("amount") ?: 0L
            val paid = batch.getLong("paidAmount") ?: 0L
            val now = System.currentTimeMillis()

            tx.set(
                revRef,
                MaterialPayment(
                    id = revRef.id,
                    purchaseId = batchId,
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
        Unit
    }

    // ---------- Collection (separate from giving and from payment) ----------

    suspend fun setReady(batchId: String, ready: Boolean, userName: String): Result<Unit> =
        attempt {
            val ref = col.document(batchId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) throw IllegalStateException("Batch not found")
                val collected = (snap.getLong("collectedQty") ?: 0L).toInt()
                if (!ready && collected > 0) {
                    throw IllegalStateException("Some sarees are already collected")
                }
                tx.update(
                    ref,
                    mapOf(
                        "ready" to ready,
                        "readyDate" to (if (ready) LocalDate.now().toString() else ""),
                        "updatedBy" to userName,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                Unit
            }.await()
            Unit
        }

    /**
     * Adds one collection record. givenBy is copied from the batch,
     * collectedBy is who picked the sarees up, userName is who recorded it.
     */
    suspend fun recordCollection(
        batchId: String,
        quantity: Int,
        date: String,
        collectedBy: String,
        note: String,
        userName: String
    ): Result<Unit> = attempt {
        val ref = col.document(batchId)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) throw IllegalStateException("Batch not found")
            val total = (snap.getLong("quantity") ?: 0L).toInt()
            val collected = (snap.getLong("collectedQty") ?: 0L).toInt()
            val batchDate = snap.getString("date") ?: ""
            val givenBy = snap.getString("givenBy") ?: ""
            if (quantity <= 0) throw IllegalStateException("Enter the number of sarees collected")
            if (collectedBy.isBlank()) throw IllegalStateException("Select who collected the sarees")
            if (date < batchDate) {
                throw IllegalStateException(
                    "Collection date cannot be before the date the sarees were given"
                )
            }
            if (collected + quantity > total) {
                throw IllegalStateException("Only ${total - collected} sarees are left to collect")
            }
            val now = System.currentTimeMillis()
            val cRef = ref.collection("collections").document()
            tx.set(
                cRef,
                PolishCollection(
                    id = cRef.id,
                    batchId = batchId,
                    type = "collection",
                    quantity = quantity,
                    date = date,
                    givenBy = givenBy,
                    collectedBy = collectedBy,
                    note = note,
                    createdBy = userName,
                    createdAt = now
                )
            )
            tx.update(
                ref,
                mapOf(
                    "collectedQty" to (collected + quantity),
                    "lastCollectionDate" to date,
                    "updatedBy" to userName,
                    "updatedAt" to now
                )
            )
            Unit
        }.await()
        Unit
    }

    suspend fun reverseCollection(
        batchId: String,
        collectionId: String,
        note: String,
        userName: String
    ): Result<Unit> = attempt {
        val ref = col.document(batchId)
        val cRef = ref.collection("collections").document(collectionId)
        val revRef = ref.collection("collections").document("rev_$collectionId")
        db.runTransaction { tx ->
            val batch = tx.get(ref)
            val c = tx.get(cRef)
            val rev = tx.get(revRef)
            if (!batch.exists()) throw IllegalStateException("Batch not found")
            if (!c.exists() || c.getString("type") != "collection") {
                throw IllegalStateException("Collection not found")
            }
            if (rev.exists()) throw IllegalStateException("This collection is already reversed")

            val qty = (c.getLong("quantity") ?: 0L).toInt()
            val collected = (batch.getLong("collectedQty") ?: 0L).toInt()
            val now = System.currentTimeMillis()

            tx.set(
                revRef,
                PolishCollection(
                    id = revRef.id,
                    batchId = batchId,
                    type = "reversal",
                    reversesId = collectionId,
                    quantity = qty,
                    date = LocalDate.now().toString(),
                    givenBy = c.getString("givenBy") ?: "",
                    collectedBy = c.getString("collectedBy") ?: "",
                    note = note,
                    createdBy = userName,
                    createdAt = now
                )
            )
            tx.update(
                ref,
                mapOf(
                    "collectedQty" to maxOf(0, collected - qty),
                    "updatedBy" to userName,
                    "updatedAt" to now
                )
            )
            Unit
        }.await()
        Unit
    }

    // ---------- Monthly report data ----------

    suspend fun loadReportData(month: YearMonth): Result<ReportRaw> = attempt {
        val start = month.atDay(1).toString()
        val end = month.atEndOfMonth().toString()

        val prodSnap = db.collection("loomEntries")
            .whereGreaterThanOrEqualTo("date", start)
            .whereLessThanOrEqualTo("date", end)
            .get().await()
        val production = prodSnap.documents.mapNotNull { d ->
            val loom = d.getLong("loomNumber")?.toInt() ?: return@mapNotNull null
            val date = d.getString("date") ?: return@mapNotNull null
            ProductionRow(loom, date, (d.getLong("sarees") ?: 0L).toInt())
        }

        val batchSnap = col.whereLessThanOrEqualTo("date", end).get().await()
        val batches = batchSnap.documents.mapNotNull { d ->
            d.toObject(PolishingBatch::class.java)?.copy(id = d.id)
        }

        val payments = HashMap<String, List<MaterialPayment>>()
        val collections = HashMap<String, List<PolishCollection>>()
        for (b in batches) {
            payments[b.id] = col.document(b.id).collection("payments").get().await()
                .documents.mapNotNull { d ->
                    d.toObject(MaterialPayment::class.java)?.copy(id = d.id)
                }
            collections[b.id] = col.document(b.id).collection("collections").get().await()
                .documents.mapNotNull { d ->
                    d.toObject(PolishCollection::class.java)?.copy(id = d.id)
                }
        }
        ReportRaw(production, batches, payments, collections)
    }
}