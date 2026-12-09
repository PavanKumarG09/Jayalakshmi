
package com.example.jayalakshmi.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.ByteArrayOutputStream

data class LoomCalcEntry(
    val id: String = "",
    val loom: Int = 0,
    val date: String = "",
    val particulars: String = "",
    val expression: String = "",
    val photo: String = "",
    val recordedBy: String = "",
    val createdAt: Long = 0L,
    val editedBy: String = "",
    val updatedAt: Long = 0L
) {
    val lastChangedAt: Long
        get() = if (updatedAt > 0L) updatedAt else createdAt

    val lastChangedBy: String
        get() = if (editedBy.isNotBlank()) editedBy else recordedBy
}

object LoomCalculationRepository {

    private const val COL = "loomCalculations"
    private const val MAX_PHOTO_BYTES = 400_000

    private val db get() = FirebaseFirestore.getInstance()

    // Observe all loom entries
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
                    photo = d.getString("photo") ?: "",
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

    // Compress and convert photo to Base64
    private fun compressPhoto(context: Context, uri: Uri): String? {

        return try {
            val resolver = context.contentResolver

            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }

            var sample = 1

            while (
                bounds.outWidth / sample > 1000 ||
                bounds.outHeight / sample > 1000
            ) {
                sample *= 2
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
            }

            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return null

            val orientation = resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            val correctedBitmap = if (degrees != 0f) {
                val matrix = Matrix().apply {
                    postRotate(degrees)
                }

                Bitmap.createBitmap(
                    bitmap,
                    0,
                    0,
                    bitmap.width,
                    bitmap.height,
                    matrix,
                    true
                )
            } else {
                bitmap
            }

            var quality = 75
            var bytes: ByteArray

            do {
                val output = ByteArrayOutputStream()
                correctedBitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    quality,
                    output
                )
                bytes = output.toByteArray()
                quality -= 10
            } while (bytes.size > MAX_PHOTO_BYTES && quality >= 35)

            if (correctedBitmap !== bitmap) correctedBitmap.recycle()
            bitmap.recycle()

            if (bytes.size > MAX_PHOTO_BYTES) return null

            Base64.encodeToString(bytes, Base64.NO_WRAP)

        } catch (e: Exception) {
            null
        }
    }

    // Add entry
    fun addEntry(
        context: Context,
        loom: Int,
        date: String,
        particulars: String,
        data: String,
        photoUri: Uri?,
        by: String,
        onDone: (Boolean) -> Unit
    ) {

        fun write(photo: String) {

            val entry = hashMapOf(
                "loom" to loom,
                "date" to date,
                "particulars" to particulars.trim(),
                "expression" to data,
                "photo" to photo,
                "recordedBy" to by,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.collection(COL)
                .add(entry)
                .addOnSuccessListener {
                    onDone(true)
                }
                .addOnFailureListener {
                    onDone(false)
                }
        }

        if (photoUri == null) {
            write("")
        } else {
            val photo = compressPhoto(context, photoUri)

            if (photo == null) {
                onDone(false)
            } else {
                write(photo)
            }
        }
    }

    // Update entry
    fun updateEntry(
        context: Context,
        existing: LoomCalcEntry,
        date: String,
        particulars: String,
        data: String,
        newPhotoUri: Uri?,
        removePhoto: Boolean,
        by: String,
        onDone: (Boolean) -> Unit
    ) {

        fun write(photo: String) {

            db.collection(COL)
                .document(existing.id)
                .update(
                    mapOf(
                        "date" to date,
                        "particulars" to particulars.trim(),
                        "expression" to data,
                        "photo" to photo,
                        "editedBy" to by,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .addOnSuccessListener {
                    onDone(true)
                }
                .addOnFailureListener {
                    onDone(false)
                }
        }

        when {
            newPhotoUri != null -> {
                val photo = compressPhoto(context, newPhotoUri)

                if (photo == null) {
                    onDone(false)
                } else {
                    write(photo)
                }
            }

            removePhoto -> write("")

            else -> write(existing.photo)
        }
    }

    // Delete entry
    fun deleteEntry(
        entry: LoomCalcEntry,
        onDone: (Boolean) -> Unit
    ) {
        db.collection(COL)
            .document(entry.id)
            .delete()
            .addOnSuccessListener {
                onDone(true)
            }
            .addOnFailureListener {
                onDone(false)
            }
    }
}
