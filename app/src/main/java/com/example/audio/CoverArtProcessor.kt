package com.example.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Normalizes cover artwork into a crisp square-cropped JPEG (max 800x800)
 * suitable for ID3v2.3 APIC embedding and Spotify Local Files display.
 */
object CoverArtProcessor {

  private const val MAX_COVER_DIMENSION = 800
  private const val JPEG_QUALITY = 90

  fun normalizeToSquareJpeg(rawImageBytes: ByteArray): ByteArray? {
    val decoded = BitmapFactory.decodeByteArray(rawImageBytes, 0, rawImageBytes.size) ?: return null
    return encodeSquareJpeg(decoded)
  }

  suspend fun loadAndNormalizeFromUri(context: Context, uri: Uri): ByteArray? =
    withContext(Dispatchers.IO) {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        val decoded = BitmapFactory.decodeStream(stream) ?: return@withContext null
        encodeSquareJpeg(decoded)
      }
    }

  fun encodeSquareJpeg(bitmap: Bitmap): ByteArray {
    val size = min(bitmap.width, bitmap.height)
    val left = (bitmap.width - size) / 2
    val top = (bitmap.height - size) / 2
    val square =
      if (left == 0 && top == 0 && bitmap.width == bitmap.height) {
        bitmap
      } else {
        Bitmap.createBitmap(bitmap, left, top, size, size)
      }

    val scaled =
      if (square.width > MAX_COVER_DIMENSION) {
        Bitmap.createScaledBitmap(square, MAX_COVER_DIMENSION, MAX_COVER_DIMENSION, true)
      } else {
        square
      }

    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
    if (scaled !== square && scaled !== bitmap) scaled.recycle()
    if (square !== bitmap) square.recycle()
    return out.toByteArray()
  }
}
