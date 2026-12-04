package com.example.jayalakshmi.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class LoomCalcEntry(
    val id: String = "",
    val loom: Int = 0,
    val date: String = "",
    val particulars: String = "",
    val expression: String = "",
    val totalPaise: Long = 0L,
    val recordedBy: String = "",
    val createdAt: Long = 0L,
    val editedBy: String = "",
    val updatedAt: Long = 0L
)

object LoomCalculationRepository {
    private const val COL = "loomCalculations"
    private val db get() = FirebaseFirestore.getInstance()

    /** Live list of every loom's calculation entries. Each entry carries its loom number (1 to 6). */
    fun observeAll(): Flow<List<LoomCalcEntry>> = callbackFlow {
        val reg = db.collection(COL).addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { d ->
                val loom = (d.getLong("loom") ?: return@mapNotNull null).toInt()
                val date = d.getString("date") ?: return@mapNotNull null
                LoomCalcEntry(
                    id = d.id,
                    loom = loom,
                    date = date,
                    particulars = d.getString("particulars") ?: "",
                    expression = d.getString("expression") ?: "",
                    totalPaise = d.getLong("totalPaise") ?: 0L,
                    recordedBy = d.getString("recordedBy") ?: "",
                    createdAt = d.getTimestamp(
                        "createdAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()?.time ?: 0L,
                    editedBy = d.getString("editedBy") ?: "",
                    updatedAt = d.getTimestamp(
                        "updatedAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()?.time ?: 0L
                )
            } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun addEntry(
        loom: Int,
        date: String,
        particulars: String,
        expression: String,
        totalPaise: Long,
        by: String,
        onDone: (Boolean) -> Unit
    ) {
        db.collection(COL).add(
            hashMapOf(
                "loom" to loom,
                "date" to date,
                "particulars" to particulars.trim(),
                "expression" to expression,
                "totalPaise" to totalPaise,
                "recordedBy" to by,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    /** Changes date, item name, expression and total of an existing entry. Loom and original creator stay as they were. */
    fun updateEntry(
        id: String,
        date: String,
        particulars: String,
        expression: String,
        totalPaise: Long,
        by: String,
        onDone: (Boolean) -> Unit
    ) {
        db.collection(COL).document(id).update(
            mapOf(
                "date" to date,
                "particulars" to particulars.trim(),
                "expression" to expression,
                "totalPaise" to totalPaise,
                "editedBy" to by,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    fun deleteEntry(id: String, onDone: (Boolean) -> Unit) {
        db.collection(COL).document(id).delete()
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }
}