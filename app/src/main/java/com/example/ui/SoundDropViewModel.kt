package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlayerManager
import com.example.audio.CoverArtProcessor
import com.example.audio.LocalVideoAudioExtractor
import com.example.audio.TikTokExtractorService
import com.example.audio.TikTokUrlParser
import com.example.data.TrackRepository
import com.example.data.local.SavedTrackEntity
import com.example.data.local.SoundDropDatabase
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.StudioPreferences
import com.example.spotify.SpotifyLauncher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrackDraft(
  val draftKey: String,
  val sourceUrl: String,
  val title: String,
  val artist: String,
  val album: String,
  val creatorDisplayName: String,
  val creatorHandle: String,
  val durationMs: Long,
  val rawAudioBytes: ByteArray,
  val isMp3: Boolean,
  val coverArtBytes: ByteArray?,
  val savedTrack: SavedTrackEntity? = null,
) {
  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is TrackDraft) return false
    return draftKey == other.draftKey &&
      sourceUrl == other.sourceUrl &&
      title == other.title &&
      artist == other.artist &&
      album == other.album &&
      creatorDisplayName == other.creatorDisplayName &&
      creatorHandle == other.creatorHandle &&
      durationMs == other.durationMs &&
      isMp3 == other.isMp3 &&
      rawAudioBytes.contentEquals(other.rawAudioBytes) &&
      ((coverArtBytes == null && other.coverArtBytes == null) ||
        (coverArtBytes != null && other.coverArtBytes != null &&
          coverArtBytes.contentEquals(other.coverArtBytes))) &&
      savedTrack == other.savedTrack
  }

  override fun hashCode(): Int {
    var result = draftKey.hashCode()
    result = 31 * result + title.hashCode()
    result = 31 * result + artist.hashCode()
    result = 31 * result + album.hashCode()
    result = 31 * result + (savedTrack?.hashCode() ?: 0)
    return result
  }
}

sealed class ExtractionStage {
  data object Idle : ExtractionStage()
  data class Extracting(val stepMessage: String) : ExtractionStage()
  data class Ready(val draft: TrackDraft) : ExtractionStage()
  data class Saving(val draft: TrackDraft) : ExtractionStage()
  data class Error(val message: String) : ExtractionStage()
}

data class SoundDropUiState(
  val urlInput: String = "",
  val extractionStage: ExtractionStage = ExtractionStage.Idle,
  val savedTracks: List<SavedTrackEntity> = emptyList(),
  val preferences: StudioPreferences = StudioPreferences(),
  val playback: AudioPlayerManager.PlaybackState = AudioPlayerManager.PlaybackState(),
  val showSpotifyGuide: Boolean = false,
  val isSpotifyInstalled: Boolean = false,
  val snackbarMessage: String? = null,
)

class SoundDropViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val db = SoundDropDatabase.getInstance(appContext)
  private val trackRepository = TrackRepository(appContext, db.savedTrackDao())
  private val prefsRepository = PreferencesRepository(appContext)
  private val extractorService = TikTokExtractorService(appContext)
  private val playerManager = AudioPlayerManager(appContext, viewModelScope)

  private val _uiState = MutableStateFlow(
    SoundDropUiState(
      isSpotifyInstalled = SpotifyLauncher.isSpotifyInstalled(appContext),
    ),
  )
  val uiState: StateFlow<SoundDropUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      trackRepository.savedTracks.collect { tracks ->
        _uiState.update { it.copy(savedTracks = tracks) }
      }
    }
    viewModelScope.launch {
      prefsRepository.preferences.collect { prefs ->
        _uiState.update { it.copy(preferences = prefs) }
      }
    }
    viewModelScope.launch {
      playerManager.state.collect { playback ->
        _uiState.update { it.copy(playback = playback) }
      }
    }
  }

  fun onUrlInputChanged(value: String) {
    _uiState.update { it.copy(urlInput = value) }
  }

  fun onIncomingSharedText(sharedText: String) {
    val cleanUrl = TikTokUrlParser.extractTikTokUrl(sharedText)
    if (cleanUrl != null) {
      _uiState.update { it.copy(urlInput = cleanUrl) }
      extractFromLink(rawInput = cleanUrl, isFromShareSheet = true)
    } else {
      _uiState.update {
        it.copy(
          urlInput = sharedText,
          extractionStage = ExtractionStage.Error(
            "Shared text didn't contain a recognized TikTok link.",
          ),
        )
      }
    }
  }

  fun onIncomingSharedVideo(videoUri: Uri) {
    extractFromLocalVideo(videoUri, isFromShareSheet = true)
  }

  fun extractFromInput() {
    extractFromLink(rawInput = _uiState.value.urlInput, isFromShareSheet = false)
  }

  private fun extractFromLink(rawInput: String, isFromShareSheet: Boolean) {
    if (rawInput.isBlank()) {
      _uiState.update {
        it.copy(extractionStage = ExtractionStage.Error("Paste or share a TikTok link first."))
      }
      return
    }
    playerManager.stop()
    viewModelScope.launch {
      val prefs = prefsRepository.preferences.first()
      _uiState.update {
        it.copy(extractionStage = ExtractionStage.Extracting("Resolving TikTok link…"))
      }
      runCatching {
        extractorService.extractFromUrl(
          rawInput = rawInput,
          preferHandleAsArtist = prefs.preferHandleAsArtist,
          defaultAlbum = prefs.defaultAlbumName,
          onStageUpdate = { stageMsg ->
            _uiState.update {
              it.copy(extractionStage = ExtractionStage.Extracting(stageMsg))
            }
          },
        )
      }.onSuccess { extracted ->
        val artist = if (prefs.preferHandleAsArtist) {
          extracted.creatorHandle.ifBlank { extracted.creatorDisplayName }
        } else {
          extracted.creatorDisplayName.ifBlank { extracted.creatorHandle }
        }
        val draft = TrackDraft(
          draftKey = "draft_${System.currentTimeMillis()}",
          sourceUrl = extracted.canonicalUrl,
          title = extracted.title,
          artist = artist,
          album = extracted.album,
          creatorDisplayName = extracted.creatorDisplayName,
          creatorHandle = extracted.creatorHandle,
          durationMs = extracted.durationMs,
          rawAudioBytes = extracted.audioBytes,
          isMp3 = extracted.isMp3,
          coverArtBytes = extracted.coverArtBytes,
        )

        if (isFromShareSheet && prefs.autoSaveOnShare) {
          persistDraft(draft, openSpotifyAfter = false)
        } else {
          _uiState.update { it.copy(extractionStage = ExtractionStage.Ready(draft)) }
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            extractionStage = ExtractionStage.Error(
              err.message ?: "Unable to extract audio from this link.",
            ),
          )
        }
      }
    }
  }

  fun extractFromLocalVideo(videoUri: Uri, isFromShareSheet: Boolean = false) {
    playerManager.stop()
    viewModelScope.launch {
      val prefs = prefsRepository.preferences.first()
      _uiState.update {
        it.copy(extractionStage = ExtractionStage.Extracting("Extracting audio & cover frame…"))
      }
      runCatching {
        LocalVideoAudioExtractor.extractFromUri(appContext, videoUri)
      }.onSuccess { extracted ->
        val draft = TrackDraft(
          draftKey = "video_${System.currentTimeMillis()}",
          sourceUrl = "local-video",
          title = extracted.title,
          artist = extracted.artist,
          album = prefs.defaultAlbumName,
          creatorDisplayName = extracted.artist,
          creatorHandle = extracted.artist,
          durationMs = extracted.durationMs,
          rawAudioBytes = extracted.audioBytes,
          isMp3 = extracted.isMp3,
          coverArtBytes = extracted.coverArtBytes,
        )
        if (isFromShareSheet && prefs.autoSaveOnShare) {
          persistDraft(draft, openSpotifyAfter = false)
        } else {
          _uiState.update { it.copy(extractionStage = ExtractionStage.Ready(draft)) }
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            extractionStage = ExtractionStage.Error(
              err.message ?: "Could not extract audio from this video.",
            ),
          )
        }
      }
    }
  }

  fun updateDraftMetadata(title: String, artist: String, album: String) {
    val currentStage = _uiState.value.extractionStage
    val draft = when (currentStage) {
      is ExtractionStage.Ready -> currentStage.draft
      else -> return
    }
    _uiState.update {
      it.copy(
        extractionStage = ExtractionStage.Ready(
          draft.copy(title = title, artist = artist, album = album),
        ),
      )
    }
  }

  fun swapArtistFormatOnDraft() {
    val currentStage = _uiState.value.extractionStage
    if (currentStage !is ExtractionStage.Ready) return
    val draft = currentStage.draft
    val nextArtist = if (draft.artist == draft.creatorHandle && draft.creatorDisplayName.isNotBlank()) {
      draft.creatorDisplayName
    } else if (draft.creatorHandle.isNotBlank()) {
      draft.creatorHandle
    } else {
      draft.artist
    }
    _uiState.update {
      it.copy(extractionStage = ExtractionStage.Ready(draft.copy(artist = nextArtist)))
    }
  }

  fun replaceDraftCover(imageUri: Uri) {
    val currentStage = _uiState.value.extractionStage
    if (currentStage !is ExtractionStage.Ready) return
    val draft = currentStage.draft
    viewModelScope.launch {
      val coverBytes = CoverArtProcessor.loadAndNormalizeFromUri(appContext, imageUri)
      if (coverBytes != null) {
        val updatedDraft = draft.copy(coverArtBytes = coverBytes)
        val saved = updatedDraft.savedTrack
        if (saved != null) {
          val updatedEntity = trackRepository.retagExistingTrack(
            track = saved,
            newTitle = updatedDraft.title,
            newArtist = updatedDraft.artist,
            newAlbum = updatedDraft.album,
            newCoverArtBytes = coverBytes,
          )
          _uiState.update {
            it.copy(
              extractionStage = ExtractionStage.Ready(
                updatedDraft.copy(savedTrack = updatedEntity),
              ),
              snackbarMessage = "Updated embedded MP3 cover art",
            )
          }
        } else {
          _uiState.update {
            it.copy(extractionStage = ExtractionStage.Ready(updatedDraft))
          }
        }
      }
    }
  }

  fun saveOrUpdateDraft(openSpotifyAfter: Boolean) {
    val currentStage = _uiState.value.extractionStage
    if (currentStage !is ExtractionStage.Ready) return
    val draft = currentStage.draft

    viewModelScope.launch {
      if (draft.savedTrack != null) {
        _uiState.update { it.copy(extractionStage = ExtractionStage.Saving(draft)) }
        runCatching {
          trackRepository.retagExistingTrack(
            track = draft.savedTrack,
            newTitle = draft.title,
            newArtist = draft.artist,
            newAlbum = draft.album,
            newCoverArtBytes = draft.coverArtBytes,
          )
        }.onSuccess { updatedEntity ->
          _uiState.update {
            it.copy(
              extractionStage = ExtractionStage.Ready(draft.copy(savedTrack = updatedEntity)),
              snackbarMessage = "Updated ID3 tags & cover art in ${updatedEntity.relativePath}",
            )
          }
          if (openSpotifyAfter) openSpotifyLocalFiles()
        }.onFailure { err ->
          _uiState.update {
            it.copy(
              extractionStage = ExtractionStage.Ready(draft),
              snackbarMessage = err.message ?: "Failed to update tags",
            )
          }
        }
      } else {
        persistDraft(draft, openSpotifyAfter = openSpotifyAfter)
      }
    }
  }

  private suspend fun persistDraft(draft: TrackDraft, openSpotifyAfter: Boolean) {
    _uiState.update { it.copy(extractionStage = ExtractionStage.Saving(draft)) }
    runCatching {
      trackRepository.saveTaggedTrack(
        rawAudioBytes = draft.rawAudioBytes,
        isMp3 = draft.isMp3,
        title = draft.title,
        artist = draft.artist,
        album = draft.album,
        creatorHandle = draft.creatorHandle,
        sourceUrl = draft.sourceUrl,
        durationMs = draft.durationMs,
        coverArtBytes = draft.coverArtBytes,
      )
    }.onSuccess { savedEntity ->
      _uiState.update {
        it.copy(
          extractionStage = ExtractionStage.Ready(draft.copy(savedTrack = savedEntity)),
          snackbarMessage = "Saved MP3 with cover & artist tags to Music/SoundDrop",
        )
      }
      if (openSpotifyAfter) openSpotifyLocalFiles()
    }.onFailure { err ->
      _uiState.update {
        it.copy(
          extractionStage = ExtractionStage.Ready(draft),
          snackbarMessage = err.message ?: "Failed to save MP3 file",
        )
      }
    }
  }

  fun togglePlayDraft(draft: TrackDraft) {
    playerManager.togglePlayBytes(draft.draftKey, draft.rawAudioBytes, draft.isMp3)
  }

  fun togglePlaySavedTrack(track: SavedTrackEntity) {
    playerManager.togglePlayUri("saved_${track.id}", Uri.parse(track.mediaStoreUri))
  }

  fun seekAudio(positionMs: Long) {
    playerManager.seekTo(positionMs)
  }

  fun stopPlayback() {
    playerManager.stop()
  }

  fun updateSavedTrackTags(
    track: SavedTrackEntity,
    title: String,
    artist: String,
    album: String,
    newCoverUri: Uri?,
  ) {
    viewModelScope.launch {
      val coverBytes = newCoverUri?.let {
        CoverArtProcessor.loadAndNormalizeFromUri(appContext, it)
      }
      runCatching {
        trackRepository.retagExistingTrack(
          track = track,
          newTitle = title,
          newArtist = artist,
          newAlbum = album,
          newCoverArtBytes = coverBytes,
        )
      }.onSuccess {
        _uiState.update { it.copy(snackbarMessage = "ID3 tags updated on MP3 file") }
      }.onFailure { err ->
        _uiState.update { it.copy(snackbarMessage = err.message ?: "Could not update tags") }
      }
    }
  }

  fun deleteSavedTrack(track: SavedTrackEntity) {
    if (_uiState.value.playback.activeKey == "saved_${track.id}") {
      playerManager.stop()
    }
    viewModelScope.launch {
      trackRepository.deleteTrack(track)
      _uiState.update { it.copy(snackbarMessage = "Removed ${track.title}") }
    }
  }

  fun openSpotifyLocalFiles() {
    val launched = SpotifyLauncher.openSpotifyLocalFiles(appContext)
    if (!launched) {
      _uiState.update {
        it.copy(snackbarMessage = "Install Spotify to import Local Files into Liked Songs")
      }
    }
  }

  fun shareSavedTrack(track: SavedTrackEntity) {
    SpotifyLauncher.shareAudioFile(
      context = appContext,
      uri = Uri.parse(track.mediaStoreUri),
      title = "${track.artist} - ${track.title}",
      isMp3 = track.isMp3,
    )
  }

  fun setSpotifyGuideVisible(visible: Boolean) {
    _uiState.update { it.copy(showSpotifyGuide = visible) }
  }

  fun setAutoSaveOnShare(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setAutoSaveOnShare(enabled) }
  }

  fun setPreferHandleAsArtist(preferHandle: Boolean) {
    viewModelScope.launch { prefsRepository.setPreferHandleAsArtist(preferHandle) }
  }

  fun setDefaultAlbumName(album: String) {
    viewModelScope.launch { prefsRepository.setDefaultAlbumName(album) }
  }

  fun dismissSpotifyBanner() {
    viewModelScope.launch { prefsRepository.setDismissedSpotifyBanner(true) }
  }

  fun clearDraft() {
    playerManager.stop()
    _uiState.update { it.copy(urlInput = "", extractionStage = ExtractionStage.Idle) }
  }

  fun consumeSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  override fun onCleared() {
    super.onCleared()
    playerManager.stop()
  }
}
