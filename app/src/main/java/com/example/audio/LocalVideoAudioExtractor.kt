package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer

/**
 * Extracts audio tracks and metadata/cover frames from local video files or downloaded MP4 streams.
 */
object LocalVideoAudioExtractor {

  data class VideoAudioExtraction(
    val audioBytes: ByteArray,
    val isMp3: Boolean,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val coverArtBytes: ByteArray?,
  )

  suspend fun extractFromUri(context: Context, uri: Uri): VideoAudioExtraction =
    withContext(Dispatchers.IO) {
      val retriever = MediaMetadataRetriever()
      var title = "TikTok Sound"
      var artist = "Creator"
      var durationMs = 0L
      var coverBytes: ByteArray? = null

      try {
        retriever.setDataSource(context, uri)
        title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
          ?.takeIf { it.isNotBlank() } ?: "Extracted Video Audio"
        artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
          ?.takeIf { it.isNotBlank() }
          ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_AUTHOR)
            ?.takeIf { it.isNotBlank() }
          ?: "TikTok Creator"
        durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
          ?.toLongOrNull() ?: 0L

        val embeddedPic = retriever.embeddedPicture
        coverBytes = if (embeddedPic != null) {
          CoverArtProcessor.normalizeToSquareJpeg(embeddedPic)
        } else {
          val frameTimeUs = if (durationMs > 1000L) 500_000L else 0L
          retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?.let { bitmap ->
              val encoded = CoverArtProcessor.encodeSquareJpeg(bitmap)
              bitmap.recycle()
              encoded
            }
        }
      } finally {
        runCatching { retriever.release() }
      }

      val extractor = MediaExtractor()
      try {
        extractor.setDataSource(context, uri, null)
        val result = extractAudioStream(context, extractor)
        VideoAudioExtraction(
          audioBytes = result.first,
          isMp3 = result.second,
          title = title,
          artist = artist,
          durationMs = durationMs,
          coverArtBytes = coverBytes,
        )
      } finally {
        runCatching { extractor.release() }
      }
    }

  suspend fun extractFromFile(context: Context, file: File): Pair<ByteArray, Boolean> =
    withContext(Dispatchers.IO) {
      val extractor = MediaExtractor()
      try {
        extractor.setDataSource(file.absolutePath)
        extractAudioStream(context, extractor)
      } finally {
        runCatching { extractor.release() }
      }
    }

  private fun extractAudioStream(
    context: Context,
    extractor: MediaExtractor,
  ): Pair<ByteArray, Boolean> {
    var audioTrackIndex = -1
    var audioFormat: MediaFormat? = null
    for (i in 0 until extractor.trackCount) {
      val format = extractor.getTrackFormat(i)
      val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
      if (mime.startsWith("audio/")) {
        audioTrackIndex = i
        audioFormat = format
        break
      }
    }
    require(audioTrackIndex >= 0 && audioFormat != null) {
      "No audio track found in the selected video."
    }

    val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()
    extractor.selectTrack(audioTrackIndex)

    // If the container carries raw MPEG audio frames (MP3), collect frames directly as MP3!
    if (mime == MediaFormat.MIMETYPE_AUDIO_MPEG) {
      val out = ByteArrayOutputStream()
      val buffer = ByteBuffer.allocate(256 * 1024)
      while (true) {
        val sampleSize = extractor.readSampleData(buffer, 0)
        if (sampleSize < 0) break
        val chunk = ByteArray(sampleSize)
        buffer.get(chunk)
        out.write(chunk)
        buffer.clear()
        extractor.advance()
      }
      return out.toByteArray() to true
    }

    // Otherwise mux the AAC/M4A audio track cleanly into an M4A container.
    val tempOut = File.createTempFile("sounddrop_mux_", ".m4a", context.cacheDir)
    try {
      val muxer = MediaMuxer(tempOut.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
      val muxTrack = muxer.addTrack(audioFormat)
      muxer.start()

      val buffer = ByteBuffer.allocate(512 * 1024)
      val bufferInfo = MediaCodec.BufferInfo()
      while (true) {
        val sampleSize = extractor.readSampleData(buffer, 0)
        if (sampleSize < 0) break
        bufferInfo.offset = 0
        bufferInfo.size = sampleSize
        bufferInfo.presentationTimeUs = extractor.sampleTime
        @Suppress("WrongConstant")
        bufferInfo.flags = extractor.sampleFlags
        muxer.writeSampleData(muxTrack, buffer, bufferInfo)
        buffer.clear()
        extractor.advance()
      }

      muxer.stop()
      muxer.release()
      return tempOut.readBytes() to false
    } finally {
      tempOut.delete()
    }
  }
}
