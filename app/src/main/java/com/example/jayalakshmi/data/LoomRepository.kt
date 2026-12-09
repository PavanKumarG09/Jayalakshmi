package com.example.jayalakshmi.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class LoomRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val col = db.collection("loomEntries")

    /** Live list of all entries. Updates automatically on any change. */
    fun observeAll(): Flow<List<LoomEntry>> = callbackFlow {
        val reg = col.addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { d ->
                d.toObject(LoomEntry::class.java)?.copy(id = d.id)
            } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    /**
     * Saves one day's entry. If the same loom + date already exists,
     * it is updated instead (no duplicates).
     * Returns true if an existing entry was updated, false if new.
     */
    suspend fun save(
        loomNumber: Int,
        date: String,
        sarees: Int,
        userName: String
    ): Result<Boolean> = try {
        val id = LoomEntry.makeId(loomNumber, date)
        val ref = col.document(id)
        val existed = db.runTransaction { tx ->
            val snap = tx.get(ref)
            val now = System.currentTimeMillis()
            if (snap.exists()) {
                tx.update(
                    ref,
                    mapOf(
                        "sarees" to sarees,
                        "updatedBy" to userName,
                        "updatedAt" to now
                    )
                )
                true
            } else {
                tx.set(
                    ref,
                    LoomEntry(
                        id = id,
                        loomNumber = loomNumber,
                        date = date,
                        sarees = sarees,
                        createdBy = userName,
                        createdAt = now,
                        updatedBy = userName,
                        updatedAt = now
                    )
                )
                false
            }
        }.await()
        Result.success(existed)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Deletes exactly one entry document (by its real Firestore document ID).
     * Other looms and other dates are not touched.
     */
    suspend fun delete(entryId: String): Result<Unit> = try {
        col.document(entryId).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}