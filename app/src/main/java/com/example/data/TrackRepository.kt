package com.example.data

import android.content.Context
import android.net.Uri
import com.example.audio.Id3TagWriter
import com.example.audio.MediaStoreAudioSaver
import com.example.data.local.SavedTrackDao
import com.example.data.local.SavedTrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class TrackRepository(
  private val context: Context,
  private val dao: SavedTrackDao,
) {
  val savedTracks: Flow<List<SavedTrackEntity>> = dao.observeAllTracks()

  suspend fun saveTaggedTrack(
    rawAudioBytes: ByteArray,
    isMp3: Boolean,
    title: String,
    artist: String,
    album: String,
    creatorHandle: String,
    sourceUrl: String,
    durationMs: Long,
    coverArtBytes: ByteArray?,
  ): SavedTrackEntity = withContext(Dispatchers.IO) {
    val cleanTitle = title.trim().ifBlank { "TikTok Sound" }
    val cleanArtist = artist.trim().ifBlank { "TikTok Creator" }
    val cleanAlbum = album.trim().ifBlank { "TikTok Sounds" }

    val taggedBytes = if (isMp3) {
      Id3TagWriter.writeId3v23(
        mp3Bytes = rawAudioBytes,
        metadata = Id3TagWriter.Metadata(
          title = cleanTitle,
          artist = cleanArtist,
          album = cleanAlbum,
          genre = "TikTok",
          comment = sourceUrl,
          coverArtBytes = coverArtBytes,
        ),
      )
    } else {
      rawAudioBytes
    }

    val mediaResult = MediaStoreAudioSaver.saveToPublicMusic(
      context = context,
      audioBytes = taggedBytes,
      isMp3 = isMp3,
      title = cleanTitle,
      artist = cleanArtist,
      album = cleanAlbum,
      durationMs = durationMs,
    )

    val coverPath = saveCoverThumbnail(coverArtBytes)

    val entity = SavedTrackEntity(
      title = cleanTitle,
      artist = cleanArtist,
      album = cleanAlbum,
      creatorHandle = creatorHandle,
      sourceUrl = sourceUrl,
      mediaStoreUri = mediaResult.mediaStoreUri.toString(),
      relativePath = mediaResult.relativePath,
      coverFilePath = coverPath,
      durationMs = durationMs,
      sizeBytes = mediaResult.sizeBytes,
      isMp3 = isMp3,
    )
    val rowId = dao.insert(entity)
    entity.copy(id = rowId)
  }

  suspend fun retagExistingTrack(
    track: SavedTrackEntity,
    newTitle: String,
    newArtist: String,
    newAlbum: String,
    newCoverArtBytes: ByteArray?,
  ): SavedTrackEntity = withContext(Dispatchers.IO) {
    val cleanTitle = newTitle.trim().ifBlank { track.title }
    val cleanArtist = newArtist.trim().ifBlank { track.artist }
    val cleanAlbum = newAlbum.trim().ifBlank { track.album }
    val uri = Uri.parse(track.mediaStoreUri)

    val existingCover = newCoverArtBytes ?: track.coverFilePath?.let { path ->
      runCatching { File(path).takeIf { it.exists() }?.readBytes() }.getOrNull()
    }

    var updatedSize = track.sizeBytes
    if (track.isMp3) {
      val currentBytes = MediaStoreAudioSaver.readBytesFromUri(context, uri)
      if (currentBytes != null) {
        val retagged = Id3TagWriter.writeId3v23(
          mp3Bytes = currentBytes,
          metadata = Id3TagWriter.Metadata(
            title = cleanTitle,
            artist = cleanArtist,
            album = cleanAlbum,
            genre = "TikTok",
            comment = track.sourceUrl,
            coverArtBytes = existingCover,
          ),
        )
        MediaStoreAudioSaver.updateExistingTrackTags(
          context = context,
          mediaStoreUri = uri,
          updatedAudioBytes = retagged,
          title = cleanTitle,
          artist = cleanArtist,
          album = cleanAlbum,
        )
        updatedSize = retagged.size.toLong()
      }
    }

    val updatedCoverPath = if (newCoverArtBytes != null) {
      track.coverFilePath?.let { runCatching { File(it).delete() } }
      saveCoverThumbnail(newCoverArtBytes)
    } else {
      track.coverFilePath
    }

    val updated = track.copy(
      title = cleanTitle,
      artist = cleanArtist,
      album = cleanAlbum,
      coverFilePath = updatedCoverPath,
      sizeBytes = updatedSize,
    )
    dao.update(updated)
    updated
  }

  suspend fun deleteTrack(track: SavedTrackEntity) = withContext(Dispatchers.IO) {
    MediaStoreAudioSaver.deleteFromMediaStore(context, Uri.parse(track.mediaStoreUri))
    track.coverFilePath?.let { path -> runCatching { File(path).delete() } }
    dao.deleteById(track.id)
  }

  private fun saveCoverThumbnail(coverBytes: ByteArray?): String? {
    if (coverBytes == null || coverBytes.isEmpty()) return null
    val coversDir = File(context.filesDir, "covers")
    if (!coversDir.exists()) coversDir.mkdirs()
    val coverFile = File(coversDir, "cover_${System.currentTimeMillis()}.jpg")
    coverFile.writeBytes(coverBytes)
    return coverFile.absolutePath
  }
}
