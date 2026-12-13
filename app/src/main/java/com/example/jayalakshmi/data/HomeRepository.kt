package com.example.jayalakshmi.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

data class HomeProdRow(val loom: Int, val date: String, val sarees: Int)
data class HomeMatRow(val date: String, val total: Long, val paid: Long)
data class HomePolRow(
    val date: String,
    val qty: Int,
    val collected: Int,
    val ready: Boolean,
    val total: Long,
    val paid: Long
)

data class HomeOverview(
    val producedToday: Int = 0,
    val producedTodayByLoom: List<Int> = List(6) { 0 },
    val designs: Int = 0,
    val atPolishing: Int = 0,
    val readyForCollection: Int = 0,
    val materialExpenseToday: Long = 0L,
    val materialDues: Long = 0L,
    val polishingExpenseToday: Long = 0L,
    val polishingDues: Long = 0L
)

/**
 * Reads the saved records of each module (read-only) and keeps them live.
 * If a collection is missing or not readable, it simply counts as empty.
 */
class HomeRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun <T> observe(
        collection: String,
        convert: (DocumentSnapshot) -> T?
    ): Flow<List<T>> = callbackFlow<List<T>> {
        val reg = db.collection(collection).addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            trySend(snap?.documents?.mapNotNull(convert) ?: emptyList())
        }
        awaitClose { reg.remove() }
    }

    fun production(): Flow<List<HomeProdRow>> = observe("loomEntries") { d ->
        val loom = d.getLong("loomNumber")?.toInt()
        val date = d.getString("date")
        if (loom == null || date == null) null
        else HomeProdRow(loom, date, (d.getLong("sarees") ?: 0L).toInt())
    }

    fun materials(): Flow<List<HomeMatRow>> = observe("materialPurchases") { d ->
        HomeMatRow(
            date = d.getString("date") ?: "",
            total = d.getLong("totalAmount") ?: 0L,
            paid = d.getLong("paidAmount") ?: 0L
        )
    }

    fun polishing(): Flow<List<HomePolRow>> = observe("polishingBatches") { d ->
        HomePolRow(
            date = d.getString("date") ?: "",
            qty = (d.getLong("quantity") ?: 0L).toInt(),
            collected = (d.getLong("collectedQty") ?: 0L).toInt(),
            ready = d.getBoolean("ready") ?: false,
            total = d.getLong("totalAmount") ?: 0L,
            paid = d.getLong("paidAmount") ?: 0L
        )
    }

    /** Number of saree designs in the catalogue (collection "sarees"). */
    fun designCount(): Flow<Int> = observe("sarees") { it.id }.map { it.size }
}

/** Pure calculation: daily figures use [today], dues use all records. */
fun buildHomeOverview(
    prod: List<HomeProdRow>,
    mats: List<HomeMatRow>,
    pols: List<HomePolRow>,
    designs: Int,
    today: LocalDate,
    loomCount: Int
): HomeOverview {
    val d = today.toString()
    val todays = prod.filter { it.date == d }
    val byLoom = (1..loomCount).map { loom ->
        todays.filter { it.loom == loom }.sumOf { it.sarees }
    }
    fun left(p: HomePolRow) = (p.qty - p.collected).coerceAtLeast(0)

    return HomeOverview(
        producedToday = todays.sumOf { it.sarees },   // all looms together
        producedTodayByLoom = byLoom,
        designs = designs,
        atPolishing = pols.filter { !it.ready }.sumOf { left(it) },
        readyForCollection = pols.filter { it.ready }.sumOf { left(it) },
        materialExpenseToday = mats.filter { it.date == d }.sumOf { it.total },
        materialDues = mats.sumOf { (it.total - it.paid).coerceAtLeast(0L) },
        polishingExpenseToday = pols.filter { it.date == d }.sumOf { it.total },
        polishingDues = pols.sumOf { (it.total - it.paid).coerceAtLeast(0L) }
    )
}