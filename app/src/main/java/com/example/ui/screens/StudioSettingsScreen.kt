package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.prefs.StudioPreferences

@Composable
fun StudioSettingsScreen(
  preferences: StudioPreferences,
  isSpotifyInstalled: Boolean,
  onSetAutoSaveOnShare: (Boolean) -> Unit,
  onSetPreferHandleAsArtist: (Boolean) -> Unit,
  onSetDefaultAlbumName: (String) -> Unit,
  onOpenSpotify: () -> Unit,
  onShowSpotifyGuide: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var albumInput by remember(preferences.defaultAlbumName) {
    mutableStateOf(preferences.defaultAlbumName)
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Column {
      Text(
        text = "Studio Preferences",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = "Configure ID3 tagging & Spotify Local Files workflow",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.secondary,
      )
    }

    // Extraction & ID3 Settings
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        SettingSwitchRow(
          title = "Auto-save when shared from TikTok",
          subtitle = "Immediately embeds cover art & creator tags and writes the MP3 to Music/SoundDrop when launched from the Share Sheet.",
          checked = preferences.autoSaveOnShare,
          onCheckedChange = onSetAutoSaveOnShare,
          testTag = "autosave_switch",
        )

        SettingSwitchRow(
          title = "Use @handle as Artist tag",
          subtitle = "Insert @username instead of the creator's display name into the MP3 TPE1 Artist frame.",
          checked = preferences.preferHandleAsArtist,
          onCheckedChange = onSetPreferHandleAsArtist,
          testTag = "handle_artist_switch",
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = albumInput,
            onValueChange = { albumInput = it },
            label = { Text("Default Album Tag (TALB)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("default_album_input"),
          )
          OutlinedButton(
            onClick = { onSetDefaultAlbumName(albumInput) },
            enabled = albumInput.trim().isNotEmpty() && albumInput.trim() != preferences.defaultAlbumName,
            modifier = Modifier
              .align(Alignment.End)
              .height(44.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text("Apply Album Tag")
          }
        }
      }
    }

    // Spotify Local Files Card
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Spotify Local Files Sync",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = if (isSpotifyInstalled) {
            "Spotify is installed. Enable \"Show audio files from this device\" in Spotify Settings → Local Files, then tap + on any track to add it to Liked Songs."
          } else {
            "Spotify was not detected on this device. Saved MP3s in Music/SoundDrop still carry full ID3v2.3 cover art and creator metadata for any music player."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onShowSpotifyGuide,
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(
              Icons.Outlined.HelpOutline,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Setup Steps")
          }
          Button(
            onClick = onOpenSpotify,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("settings_open_spotify_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Open Spotify")
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
