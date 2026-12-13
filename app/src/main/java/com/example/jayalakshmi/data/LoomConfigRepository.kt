package com.example.jayalakshmi.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** The number of looms (Loom 1..N), saved in Firestore: settings/looms { count }. */
class LoomConfigRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    companion object {
        const val DEFAULT_COUNT = 6
        const val MAX_COUNT = 50
    }

    private val ref = db.collection("settings").document("looms")

    private fun friendly(e: Throwable): String {
        var t: Throwable? = e
        while (t != null) {
            if (t is IllegalStateException) return t.message ?: "Could not save"
            t = t.cause
        }
        val m = e.message ?: ""
        return when {
            m.contains("PERMISSION_DENIED", true) -> "You are not allowed to change looms"
            m.contains("UNAVAILABLE", true) -> "No internet connection"
            m.isBlank() -> "Could not save"
            else -> m
        }
    }

    /** Live loom count. Falls back to 6 until a loom has been added. */
    fun observeCount(): Flow<Int> = callbackFlow {
        val reg = ref.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(DEFAULT_COUNT)
                return@addSnapshotListener
            }
            val c = snap?.getLong("count")?.toInt() ?: DEFAULT_COUNT
            trySend(c.coerceIn(1, MAX_COUNT))
        }
        awaitClose { reg.remove() }
    }

    suspend fun addLoom(userName: String): Result<Int> = try {
        var result = 0
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val current = snap.getLong("count")?.toInt() ?: DEFAULT_COUNT
            if (current >= MAX_COUNT) {
                throw IllegalStateException("You can have at most $MAX_COUNT looms")
            }
            result = current + 1
            tx.set(
                ref,
                mapOf(
                    "count" to result,
                    "updatedBy" to userName,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            Unit
        }.await()
        Result.success(result)
    } catch (e: Exception) {
        Result.failure(IllegalStateException(friendly(e)))
    }

    /** Removes the last loom, only if it has no production entries. */
    suspend fun removeLoom(userName: String): Result<Int> = try {
        val current = (ref.get().await().getLong("count") ?: DEFAULT_COUNT.toLong()).toInt()
        if (current <= 1) throw IllegalStateException("At least one loom is required")

        val used = db.collection("loomEntries")
            .whereEqualTo("loomNumber", current)
            .limit(1)
            .get()
            .await()
        if (!used.isEmpty) {
            throw IllegalStateException("Loom $current has production entries and cannot be removed")
        }

        var result = 0
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val c = snap.getLong("count")?.toInt() ?: DEFAULT_COUNT
            if (c != current) throw IllegalStateException("Looms changed. Please try again")
            result = c - 1
            tx.set(
                ref,
                mapOf(
                    "count" to result,
                    "updatedBy" to userName,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            Unit
        }.await()
        Result.success(result)
    } catch (e: Exception) {
        Result.failure(IllegalStateException(friendly(e)))
    }
}