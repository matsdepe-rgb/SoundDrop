package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sounddrop_prefs")

data class StudioPreferences(
  val autoSaveOnShare: Boolean = true,
  val preferHandleAsArtist: Boolean = false,
  val defaultAlbumName: String = "TikTok Sounds",
  val hasDismissedSpotifyBanner: Boolean = false,
)

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val AUTO_SAVE_ON_SHARE = booleanPreferencesKey("auto_save_on_share")
    val PREFER_HANDLE_AS_ARTIST = booleanPreferencesKey("prefer_handle_as_artist")
    val DEFAULT_ALBUM_NAME = stringPreferencesKey("default_album_name")
    val DISMISSED_SPOTIFY_BANNER = booleanPreferencesKey("dismissed_spotify_banner")
  }

  val preferences: Flow<StudioPreferences> = context.dataStore.data.map { prefs ->
    StudioPreferences(
      autoSaveOnShare = prefs[Keys.AUTO_SAVE_ON_SHARE] ?: true,
      preferHandleAsArtist = prefs[Keys.PREFER_HANDLE_AS_ARTIST] ?: false,
      defaultAlbumName = prefs[Keys.DEFAULT_ALBUM_NAME] ?: "TikTok Sounds",
      hasDismissedSpotifyBanner = prefs[Keys.DISMISSED_SPOTIFY_BANNER] ?: false,
    )
  }

  suspend fun setAutoSaveOnShare(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_SAVE_ON_SHARE] = enabled }
  }

  suspend fun setPreferHandleAsArtist(preferHandle: Boolean) {
    context.dataStore.edit { it[Keys.PREFER_HANDLE_AS_ARTIST] = preferHandle }
  }

  suspend fun setDefaultAlbumName(albumName: String) {
    context.dataStore.edit { it[Keys.DEFAULT_ALBUM_NAME] = albumName.trim().ifBlank { "TikTok Sounds" } }
  }

  suspend fun setDismissedSpotifyBanner(dismissed: Boolean) {
    context.dataStore.edit { it[Keys.DISMISSED_SPOTIFY_BANNER] = dismissed }
  }
}
