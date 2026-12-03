package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class AudioPlayerManager(
  private val context: Context,
  private val scope: CoroutineScope,
) {
  data class PlaybackState(
    val activeKey: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
  )

  private val _state = MutableStateFlow(PlaybackState())
  val state: StateFlow<PlaybackState> = _state.asStateFlow()

  private var mediaPlayer: MediaPlayer? = null
  private var tickerJob: Job? = null

  fun togglePlayBytes(key: String, audioBytes: ByteArray, isMp3: Boolean) {
    val current = _state.value
    if (current.activeKey == key && mediaPlayer != null) {
      togglePauseResume()
      return
    }
    val ext = if (isMp3) ".mp3" else ".m4a"
    val cacheFile = File(context.cacheDir, "preview_track$ext")
    cacheFile.writeBytes(audioBytes)
    startPlayback(key) { player ->
      player.setDataSource(cacheFile.absolutePath)
    }
  }

  fun togglePlayUri(key: String, uri: Uri) {
    val current = _state.value
    if (current.activeKey == key && mediaPlayer != null) {
      togglePauseResume()
      return
    }
    startPlayback(key) { player ->
      player.setDataSource(context, uri)
    }
  }

  fun seekTo(positionMs: Long) {
    val player = mediaPlayer ?: return
    val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
    player.seekTo(clamped.toInt())
    _state.value = _state.value.copy(positionMs = clamped)
  }

  fun stop() {
    tickerJob?.cancel()
    tickerJob = null
    runCatching {
      mediaPlayer?.stop()
      mediaPlayer?.release()
    }
    mediaPlayer = null
    _state.value = PlaybackState()
  }

  private fun togglePauseResume() {
    val player = mediaPlayer ?: return
    if (player.isPlaying) {
      player.pause()
      _state.value = _state.value.copy(isPlaying = false)
    } else {
      player.start()
      _state.value = _state.value.copy(isPlaying = true)
      startTicker()
    }
  }

  private fun startPlayback(key: String, configureSource: (MediaPlayer) -> Unit) {
    stop()
    val player = MediaPlayer()
    mediaPlayer = player
    runCatching {
      player.setAudioAttributes(
        AudioAttributes.Builder()
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .build(),
      )
      configureSource(player)
      player.setOnPreparedListener { prepared ->
        val duration = prepared.duration.toLong().coerceAtLeast(0L)
        prepared.start()
        _state.value = PlaybackState(
          activeKey = key,
          isPlaying = true,
          positionMs = 0L,
          durationMs = duration,
        )
        startTicker()
      }
      player.setOnCompletionListener {
        tickerJob?.cancel()
        _state.value = _state.value.copy(isPlaying = false, positionMs = 0L)
      }
      player.setOnErrorListener { _, _, _ ->
        stop()
        true
      }
      player.prepareAsync()
    }.onFailure {
      stop()
    }
  }

  private fun startTicker() {
    tickerJob?.cancel()
    tickerJob = scope.launch(Dispatchers.Main) {
      while (isActive) {
        val player = mediaPlayer ?: break
        if (player.isPlaying) {
          _state.value = _state.value.copy(
            positionMs = player.currentPosition.toLong().coerceAtLeast(0L),
            durationMs = player.duration.toLong().coerceAtLeast(0L),
          )
        }
        delay(150L)
      }
    }
  }
}
