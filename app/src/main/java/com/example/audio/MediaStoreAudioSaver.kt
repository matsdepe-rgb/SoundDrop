package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Saves and updates tagged MP3/M4A files in the public Music/SoundDrop directory via MediaStore
 * so Android's MediaScanner and Spotify Local Files discover them immediately with cover art and ID3 tags.
 */
object MediaStoreAudioSaver {

  data class SavedAudioResult(
    val mediaStoreUri: Uri,
    val displayFileName: String,
    val relativePath: String,
    val sizeBytes: Long,
  )

  suspend fun saveToPublicMusic(
    context: Context,
    audioBytes: ByteArray,
    isMp3: Boolean,
    title: String,
    artist: String,
    album: String,
    durationMs: Long,
  ): SavedAudioResult = withContext(Dispatchers.IO) {
    val ext = if (isMp3) "mp3" else "m4a"
    val mimeType = if (isMp3) "audio/mpeg" else "audio/mp4"
    val baseName = TikTokUrlParser.sanitizeFileName("$artist - $title")
    val fileName = "$baseName.$ext"
    val relativeDir = "${Environment.DIRECTORY_MUSIC}/SoundDrop"

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
        put(MediaStore.Audio.Media.RELATIVE_PATH, relativeDir)
        put(MediaStore.Audio.Media.IS_MUSIC, 1)
        put(MediaStore.Audio.Media.TITLE, title)
        put(MediaStore.Audio.Media.ARTIST, artist)
        put(MediaStore.Audio.Media.ALBUM, album)
        if (durationMs > 0L) {
          put(MediaStore.Audio.Media.DURATION, durationMs)
        }
        put(MediaStore.Audio.Media.IS_PENDING, 1)
      }

      val resolver = context.contentResolver
      val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
        ?: throw IllegalStateException("Unable to create MediaStore entry for $fileName")

      try {
        resolver.openOutputStream(uri, "wt")?.use { out ->
          out.write(audioBytes)
          out.flush()
        } ?: throw IllegalStateException("Unable to open output stream for $uri")

        val publishValues = ContentValues().apply {
          put(MediaStore.Audio.Media.IS_PENDING, 0)
        }
        resolver.update(uri, publishValues, null, null)

        SavedAudioResult(
          mediaStoreUri = uri,
          displayFileName = fileName,
          relativePath = "$relativeDir/$fileName",
          sizeBytes = audioBytes.size.toLong(),
        )
      } catch (e: Exception) {
        runCatching { resolver.delete(uri, null, null) }
        throw e
      }
    } else {
      @Suppress("DEPRECATION")
      val musicDir = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
        "SoundDrop",
      )
      if (!musicDir.exists()) musicDir.mkdirs()
      val outFile = File(musicDir, fileName)
      outFile.writeBytes(audioBytes)

      MediaScannerConnection.scanFile(
        context,
        arrayOf(outFile.absolutePath),
        arrayOf(mimeType),
        null,
      )

      SavedAudioResult(
        mediaStoreUri = Uri.fromFile(outFile),
        displayFileName = fileName,
        relativePath = outFile.absolutePath,
        sizeBytes = audioBytes.size.toLong(),
      )
    }
  }

  suspend fun updateExistingTrackTags(
    context: Context,
    mediaStoreUri: Uri,
    updatedAudioBytes: ByteArray,
    title: String,
    artist: String,
    album: String,
  ): Boolean = withContext(Dispatchers.IO) {
    runCatching {
      val resolver = context.contentResolver
      if (mediaStoreUri.scheme == "file") {
        val file = File(requireNotNull(mediaStoreUri.path))
        file.writeBytes(updatedAudioBytes)
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("audio/mpeg"), null)
        return@withContext true
      }

      resolver.openOutputStream(mediaStoreUri, "wt")?.use { out ->
        out.write(updatedAudioBytes)
        out.flush()
      } ?: return@withContext false

      val values = ContentValues().apply {
        put(MediaStore.Audio.Media.TITLE, title)
        put(MediaStore.Audio.Media.ARTIST, artist)
        put(MediaStore.Audio.Media.ALBUM, album)
      }
      resolver.update(mediaStoreUri, values, null, null)
      true
    }.getOrDefault(false)
  }

  suspend fun readBytesFromUri(context: Context, uri: Uri): ByteArray? =
    withContext(Dispatchers.IO) {
      runCatching {
        if (uri.scheme == "file") {
          File(requireNotNull(uri.path)).readBytes()
        } else {
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }
      }.getOrNull()
    }

  suspend fun deleteFromMediaStore(context: Context, uri: Uri) =
    withContext(Dispatchers.IO) {
      runCatching {
        if (uri.scheme == "file") {
          File(requireNotNull(uri.path)).delete()
        } else {
          context.contentResolver.delete(uri, null, null)
        }
      }
    }
}
