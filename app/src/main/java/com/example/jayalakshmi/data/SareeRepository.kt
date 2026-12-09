package com.example.jayalakshmi.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class SareeRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val col = db.collection("sarees")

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

    /** Live list of sarees of ONE category only. */
    fun observeSarees(categoryKey: String): Flow<List<Saree>> = callbackFlow {
        val reg = col.whereEqualTo("category", categoryKey)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(Saree::class.java)?.copy(id = d.id)
                } ?: emptyList()
                trySend(list.sortedByDescending { it.createdAt })
            }
        awaitClose { reg.remove() }
    }

    suspend fun addSaree(
        categoryKey: String,
        name: String,
        price: Long,
        stock: Int,
        photo: String,
        userName: String
    ): Result<Unit> = attempt {
        if (SareeCategory.fromKey(categoryKey) == null) {
            throw IllegalStateException("Unknown saree type")
        }
        if (name.isBlank()) throw IllegalStateException("Enter the saree name")
        if (price <= 0L) throw IllegalStateException("Enter the price")
        if (stock < 0) throw IllegalStateException("Stock cannot be negative")
        if (photo.length > MAX_PHOTO_CHARS) throw IllegalStateException("Photo is too large")

        val ref = col.document()
        val now = System.currentTimeMillis()
        ref.set(
            Saree(
                id = ref.id,
                category = categoryKey,
                name = name.trim(),
                price = price,
                stock = stock,
                photo = photo,
                createdBy = userName,
                createdAt = now,
                updatedBy = userName,
                updatedAt = now
            )
        ).await()
        Unit
    }

    /** photo = null keeps the old photo. The saree type can never be changed. */
    suspend fun updateSaree(
        id: String,
        name: String,
        price: Long,
        stock: Int,
        photo: String?,
        userName: String
    ): Result<Unit> = attempt {
        if (name.isBlank()) throw IllegalStateException("Enter the saree name")
        if (price <= 0L) throw IllegalStateException("Enter the price")
        if (stock < 0) throw IllegalStateException("Stock cannot be negative")
        if (photo != null && photo.length > MAX_PHOTO_CHARS) {
            throw IllegalStateException("Photo is too large")
        }
        val changes = HashMap<String, Any>()
        changes["name"] = name.trim()
        changes["price"] = price
        changes["stock"] = stock
        changes["updatedBy"] = userName
        changes["updatedAt"] = System.currentTimeMillis()
        if (photo != null) changes["photo"] = photo

        col.document(id).update(changes).await()
        Unit
    }

    /** Permanently deletes ONE saree document by its id. */
    suspend fun deleteSaree(id: String): Result<Unit> = attempt {
        if (id.isBlank()) throw IllegalStateException("Saree not found")
        col.document(id).delete().await()
        Unit
    }
}