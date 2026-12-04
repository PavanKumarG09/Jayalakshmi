package com.example.jayalakshmi.presentation.sarees

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import com.example.jayalakshmi.data.MAX_PHOTO_CHARS
import java.io.ByteArrayOutputStream

/** Picks, shrinks and converts a photo to base64 text for Firebase. */
object PhotoUtil {
    private const val MAX_SIDE = 700

    fun fromUri(context: Context, uri: Uri): String? = try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: throw IllegalStateException("Cannot read photo")
        val rotation = try {
            resolver.openInputStream(uri)?.use { readRotation(it) } ?: 0
        } catch (e: Exception) {
            0
        }
        encode(rotate(bmp, rotation))
    } catch (e: Exception) {
        null
    }

    fun fromBitmap(bmp: Bitmap): String? = try {
        encode(bmp)
    } catch (e: Exception) {
        null
    }

    fun toBitmap(base64: String): Bitmap? = try {
        if (base64.isBlank()) {
            null
        } else {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    } catch (e: Exception) {
        null
    }

    private fun readRotation(stream: java.io.InputStream): Int {
        val exif = ExifInterface(stream)
        return when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }

    private fun rotate(bmp: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bmp
        val m = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    private fun encode(src: Bitmap): String? {
        val scale = MAX_SIDE.toFloat() / maxOf(src.width, src.height)
        val bmp = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                src, (src.width * scale).toInt(), (src.height * scale).toInt(), true
            )
        } else {
            src
        }
        var quality = 75
        while (quality >= 35) {
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val text = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (text.length <= MAX_PHOTO_CHARS) return text
            quality -= 10
        }
        return null
    }
}