package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioPlayerManager
import com.example.ui.ExtractionStage
import com.example.ui.SoundDropUiState
import com.example.ui.TrackDraft
import com.example.ui.components.AudioPreviewBar
import com.example.ui.components.VinylCoverArt
import com.example.ui.components.formatFileSize

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtractScreen(
  uiState: SoundDropUiState,
  onUrlChanged: (String) -> Unit,
  onExtractClick: () -> Unit,
  onPickLocalVideo: (android.net.Uri) -> Unit,
  onReplaceCover: (android.net.Uri) -> Unit,
  onDraftMetadataChanged: (String, String, String) -> Unit,
  onSwapArtistFormat: () -> Unit,
  onTogglePlayDraft: (TrackDraft) -> Unit,
  onSeekAudio: (Long) -> Unit,
  onSaveOrUpdate: (Boolean) -> Unit,
  onOpenSpotify: () -> Unit,
  onShowSpotifyGuide: () -> Unit,
  onDismissBanner: () -> Unit,
  onClearDraft: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  val videoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) onPickLocalVideo(uri)
  }

  val coverPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) onReplaceCover(uri)
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top Studio Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.GraphicEq,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "TikTok Audio → Tagged MP3",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }

      AssistChip(
        onClick = onShowSpotifyGuide,
        label = { Text("Spotify Guide") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.HelpOutline,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        modifier = Modifier.testTag("spotify_guide_button"),
      )
    }

    // Studio Hero Banner
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(148.dp)
        .clip(RoundedCornerShape(22.dp))
        .border(
          1.dp,
          MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
          RoundedCornerShape(22.dp),
        ),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_studio_banner_1796322520211),
        contentDescription = "SoundDrop studio vinyl banner",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              listOf(
                MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                MaterialTheme.colorScheme.background.copy(alpha = 0.58f),
                Color.Transparent,
              ),
            ),
          ),
      )
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.hero_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.hero_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TagPill("ID3v2.3 MP3")
          TagPill("APIC Cover")
          TagPill("Creator Tag")
        }
      }
    }

    // Link Input & Extraction Dock
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(20.dp),
      tonalElevation = 2.dp,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = uiState.urlInput,
          onValueChange = onUrlChanged,
          label = { Text("TikTok video link") },
          placeholder = { Text(stringResource(R.string.paste_hint)) },
          singleLine = true,
          trailingIcon = {
            if (uiState.urlInput.isNotEmpty()) {
              IconButton(onClick = onClearDraft) {
                Icon(Icons.Filled.Clear, contentDescription = "Clear link")
              }
            } else {
              IconButton(
                onClick = {
                  val clipboard =
                    context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                  val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()
                  if (!clipText.isNullOrBlank()) {
                    onUrlChanged(clipText)
                  }
                },
                modifier = Modifier.testTag("paste_button"),
              ) {
                Icon(Icons.Filled.ContentPaste, contentDescription = "Paste link")
              }
            }
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("tiktok_url_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onExtractClick,
            enabled = uiState.extractionStage !is ExtractionStage.Extracting &&
              uiState.extractionStage !is ExtractionStage.Saving,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("extract_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_extract))
          }

          OutlinedButton(
            onClick = {
              videoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
              )
            },
            enabled = uiState.extractionStage !is ExtractionStage.Extracting &&
              uiState.extractionStage !is ExtractionStage.Saving,
            modifier = Modifier
              .height(48.dp)
              .testTag("pick_video_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.VideoFile,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_pick_video))
          }
        }
      }
    }

    // Dynamic Stage Card
    AnimatedVisibility(
      visible = uiState.extractionStage !is ExtractionStage.Idle,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      when (val stage = uiState.extractionStage) {
        is ExtractionStage.Idle -> Unit
        is ExtractionStage.Extracting -> {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp,
                  color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                  text = stage.stepMessage,
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              LinearProgressIndicator(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
              )
            }
          }
        }

        is ExtractionStage.Error -> {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Extraction failed",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              Text(
                text = stage.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f),
              )
            }
          }
        }

        is ExtractionStage.Saving -> {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
              Text(
                text = "Embedding ID3v2.3 cover art & saving MP3…",
                style = MaterialTheme.typography.titleSmall,
              )
            }
          }
        }

        is ExtractionStage.Ready -> {
          TrackStudioDraftCard(
            draft = stage.draft,
            playback = uiState.playback,
            onPickCover = {
              coverPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            onMetadataChanged = onDraftMetadataChanged,
            onSwapArtistFormat = onSwapArtistFormat,
            onTogglePlay = { onTogglePlayDraft(stage.draft) },
            onSeek = onSeekAudio,
            onSaveOrUpdate = onSaveOrUpdate,
            onOpenSpotify = onOpenSpotify,
          )
        }
      }
    }

    // One-time quick Spotify tip banner
    if (!uiState.preferences.hasDismissedSpotifyBanner) {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Share directly from TikTok",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "In TikTok, tap Share → scroll the app row to More (⋯) → SoundDrop. Your MP3 is tagged with cover art & creator name and saved to Music/SoundDrop for Spotify Local Files.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(onClick = onShowSpotifyGuide) {
              Text("How Spotify Local Files works")
            }
            TextButton(onClick = onDismissBanner) {
              Text("Got it")
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackStudioDraftCard(
  draft: TrackDraft,
  playback: AudioPlayerManager.PlaybackState,
  onPickCover: () -> Unit,
  onMetadataChanged: (String, String, String) -> Unit,
  onSwapArtistFormat: () -> Unit,
  onTogglePlay: () -> Unit,
  onSeek: (Long) -> Unit,
  onSaveOrUpdate: (Boolean) -> Unit,
  onOpenSpotify: () -> Unit,
) {
  val isActiveTrack = playback.activeKey == draft.draftKey
  val isSaved = draft.savedTrack != null

  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(22.dp),
    tonalElevation = 4.dp,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(22.dp)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (isSaved) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Saved to ${draft.savedTrack?.relativePath}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Ready in Spotify → Your Library → Local Files",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
              )
            }
          }
        }
      }

      // Cover art + ID3 frame badges
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        VinylCoverArt(
          coverBytes = draft.coverArtBytes,
          size = 102.dp,
          showVinylPeek = true,
          onClickEdit = onPickCover,
          modifier = Modifier.testTag("draft_cover_art"),
        )
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = draft.title.ifBlank { "Untitled Sound" },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = draft.artist.ifBlank { "TikTok Creator" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            TagPill(if (draft.isMp3) "MP3 • ID3v2.3" else "M4A")
            TagPill(formatFileSize(draft.rawAudioBytes.size.toLong()))
            if (draft.coverArtBytes != null) {
              TagPill("APIC Cover")
            }
          }
        }
      }

      // In-app Audio Preview Bar
      AudioPreviewBar(
        isPlaying = isActiveTrack && playback.isPlaying,
        positionMs = if (isActiveTrack) playback.positionMs else 0L,
        durationMs = if (isActiveTrack && playback.durationMs > 0L) playback.durationMs else draft.durationMs,
        onTogglePlay = onTogglePlay,
        onSeek = onSeek,
      )

      // Editable ID3 Tag Fields
      OutlinedTextField(
        value = draft.title,
        onValueChange = { onMetadataChanged(it, draft.artist, draft.album) },
        label = { Text("Song Title (TIT2)") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("draft_title_input"),
      )

      OutlinedTextField(
        value = draft.artist,
        onValueChange = { onMetadataChanged(draft.title, it, draft.album) },
        label = { Text("Creator / Artist (TPE1)") },
        singleLine = true,
        trailingIcon = {
          if (draft.creatorHandle.isNotBlank() && draft.creatorDisplayName.isNotBlank() &&
            draft.creatorHandle != draft.creatorDisplayName
          ) {
            IconButton(
              onClick = onSwapArtistFormat,
              modifier = Modifier.testTag("swap_artist_format_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.AlternateEmail,
                contentDescription = "Toggle display name or @handle",
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
          }
        },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("draft_artist_input"),
      )

      OutlinedTextField(
        value = draft.album,
        onValueChange = { onMetadataChanged(draft.title, draft.artist, it) },
        label = { Text("Album Tag (TALB)") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("draft_album_input"),
      )

      // Primary Save / Spotify Action Row
      if (isSaved) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { onSaveOrUpdate(false) },
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("update_tags_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save Tags")
          }
          Button(
            onClick = onOpenSpotify,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("open_spotify_button"),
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
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { onSaveOrUpdate(true) },
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("save_and_open_spotify_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_save_spotify))
          }
          OutlinedButton(
            onClick = { onSaveOrUpdate(false) },
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = MaterialTheme.colorScheme.secondary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("save_mp3_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_save_only))
          }
        }
      }
    }
  }
}

@Composable
private fun TagPill(text: String) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(8.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.secondary,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}
