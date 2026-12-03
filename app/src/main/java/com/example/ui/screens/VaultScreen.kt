package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioPlayerManager
import com.example.data.local.SavedTrackEntity
import com.example.ui.components.AudioPreviewBar
import com.example.ui.components.VinylCoverArt
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatFileSize

@Composable
fun VaultScreen(
  tracks: List<SavedTrackEntity>,
  playback: AudioPlayerManager.PlaybackState,
  onTogglePlay: (SavedTrackEntity) -> Unit,
  onSeek: (Long) -> Unit,
  onUpdateTrackTags: (SavedTrackEntity, String, String, String, Uri?) -> Unit,
  onShareTrack: (SavedTrackEntity) -> Unit,
  onDeleteTrack: (SavedTrackEntity) -> Unit,
  onOpenSpotify: () -> Unit,
  onNavigateToExtract: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var editingTrack by remember { mutableStateOf<SavedTrackEntity?>(null) }
  var deletingTrack by remember { mutableStateOf<SavedTrackEntity?>(null) }

  val filteredTracks = remember(tracks, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) tracks
    else tracks.filter {
      it.title.lowercase().contains(q) ||
        it.artist.lowercase().contains(q) ||
        it.album.lowercase().contains(q)
    }
  }

  val activeTrack = remember(tracks, playback.activeKey) {
    tracks.firstOrNull { "saved_${it.id}" == playback.activeKey }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "Audio Vault",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "${tracks.size} tagged tracks in Music/SoundDrop",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.secondary,
        )
      }
      OutlinedButton(
        onClick = onOpenSpotify,
        modifier = Modifier
          .height(44.dp)
          .testTag("vault_open_spotify_button"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(
          Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Spotify")
      }
    }

    if (tracks.isNotEmpty()) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search title, creator, or album") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("vault_search_input"),
      )
    }

    if (tracks.isEmpty()) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(22.dp)),
        ) {
          Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_studio_banner_1796322520211),
              contentDescription = "Empty vault illustration",
              modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(14.dp)),
              contentScale = ContentScale.Crop,
            )
            Text(
              text = stringResource(R.string.empty_vault_title),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.empty_vault_body),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = onNavigateToExtract,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("empty_vault_extract_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text("Extract a TikTok Sound")
            }
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filteredTracks, key = { it.id }) { track ->
          val isPlayingThis = playback.activeKey == "saved_${track.id}" && playback.isPlaying
          VaultTrackCard(
            track = track,
            isPlaying = isPlayingThis,
            onTogglePlay = { onTogglePlay(track) },
            onEdit = { editingTrack = track },
            onShare = { onShareTrack(track) },
            onDelete = { deletingTrack = track },
          )
        }
      }
    }

    if (activeTrack != null) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Now Playing: ${activeTrack.title} — ${activeTrack.artist}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.secondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        AudioPreviewBar(
          isPlaying = playback.isPlaying,
          positionMs = playback.positionMs,
          durationMs = playback.durationMs.takeIf { it > 0L } ?: activeTrack.durationMs,
          onTogglePlay = { onTogglePlay(activeTrack) },
          onSeek = onSeek,
          playButtonTag = "vault_mini_play_button",
        )
      }
    }
  }

  editingTrack?.let { track ->
    EditTagsSheet(
      track = track,
      onDismiss = { editingTrack = null },
      onSave = { title, artist, album, coverUri ->
        onUpdateTrackTags(track, title, artist, album, coverUri)
        editingTrack = null
      },
    )
  }

  deletingTrack?.let { track ->
    AlertDialog(
      onDismissRequest = { deletingTrack = null },
      title = { Text("Delete MP3?") },
      text = { Text("Remove \"${track.title}\" from SoundDrop and your device's Music/SoundDrop folder?") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteTrack(track)
            deletingTrack = null
          },
        ) {
          Text("Delete", color = MaterialTheme.colorScheme.tertiary)
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingTrack = null }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun VaultTrackCard(
  track: SavedTrackEntity,
  isPlaying: Boolean,
  onTogglePlay: () -> Unit,
  onEdit: () -> Unit,
  onShare: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
      .testTag("vault_track_card_${track.id}"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      VinylCoverArt(
        coverBytes = null,
        coverFilePath = track.coverFilePath,
        size = 64.dp,
        showVinylPeek = false,
      )

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = track.artist,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.secondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = buildString {
            append(if (track.isMp3) "MP3" else "M4A")
            if (track.durationMs > 0L) append(" • ${formatDurationMs(track.durationMs)}")
            append(" • ${formatFileSize(track.sizeBytes)}")
          },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        FilledIconButton(
          onClick = onTogglePlay,
          colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          ),
          modifier = Modifier
            .size(48.dp)
            .testTag("vault_play_${track.id}"),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPlaying) "Pause ${track.title}" else "Play ${track.title}",
          )
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
          Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = "Edit tags for ${track.title}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
          Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = "Share ${track.title}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Delete ${track.title}",
            tint = MaterialTheme.colorScheme.tertiary,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTagsSheet(
  track: SavedTrackEntity,
  onDismiss: () -> Unit,
  onSave: (String, String, String, Uri?) -> Unit,
) {
  var title by remember(track.id) { mutableStateOf(track.title) }
  var artist by remember(track.id) { mutableStateOf(track.artist) }
  var album by remember(track.id) { mutableStateOf(track.album) }
  var pickedCoverUri by remember(track.id) { mutableStateOf<Uri?>(null) }

  val coverPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) pickedCoverUri = uri
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Edit MP3 ID3v2.3 Tags",
        style = MaterialTheme.typography.titleLarge,
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        VinylCoverArt(
          coverBytes = null,
          coverFilePath = track.coverFilePath,
          size = 76.dp,
          showVinylPeek = false,
          onClickEdit = {
            coverPicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
        )
        Column {
          Text(
            text = if (pickedCoverUri != null) "New cover selected" else "Tap cover to swap art",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary,
          )
          Text(
            text = "Updates APIC cover frame directly inside the MP3 file.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Song Title") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = artist,
        onValueChange = { artist = it },
        label = { Text("Creator / Artist") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = album,
        onValueChange = { album = it },
        label = { Text("Album") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Button(
        onClick = { onSave(title, artist, album, pickedCoverUri) },
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text(stringResource(R.string.action_update_tags))
      }
    }
  }
}
