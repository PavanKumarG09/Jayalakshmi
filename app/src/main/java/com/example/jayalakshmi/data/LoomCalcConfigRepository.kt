package com.example.jayalakshmi.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Loom count used by the Calculations "+ Add Loom" button.
 *
 * Uses the existing Firestore document settings/looms
 *   count: Int, updatedBy: String, updatedAt: Timestamp
 * which your published rules already allow (members only, +1 or -1 at a time).
 * If the document does not exist yet, the app has 6 looms.
 */
object LoomCalcConfigRepository {

    const val BASE_LOOMS = 6
    private const val MAX_LOOMS = 50

    private val doc
        get() = FirebaseFirestore.getInstance()
            .collection("settings")
            .document("looms")

    /** Live list of loom numbers: 1..count (never fewer than 6). */
    fun observeLooms(): Flow<List<Int>> = callbackFlow {
        val reg = doc.addSnapshotListener { snap, _ ->
            val count = (snap?.getLong("count")?.toInt() ?: BASE_LOOMS)
                .coerceIn(BASE_LOOMS, MAX_LOOMS)
            trySend((1..count).toList())
        }
        awaitClose { reg.remove() }
    }

    /**
     * Adds the next loom inside a transaction, so two phones tapping at the
     * same moment can never create the same loom twice. The Firestore rule
     * also only accepts count == current + 1.
     * Returns the new loom number, or null if it failed.
     */
    fun addNextLoom(userName: String, onDone: (Int?) -> Unit) {
        FirebaseFirestore.getInstance()
            .runTransaction { tx ->
                val current = tx.get(doc).getLong("count")?.toInt() ?: BASE_LOOMS
                check(current < MAX_LOOMS) { "Loom limit reached" }
                val next = current + 1
                tx.set(
                    doc,
                    mapOf(
                        "count" to next,
                        "updatedBy" to userName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                next
            }
            .addOnSuccessListener { onDone(it) }
            .addOnFailureListener { onDone(null) }
    }
}