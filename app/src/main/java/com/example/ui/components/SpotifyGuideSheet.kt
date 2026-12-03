package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyGuideSheet(
  onDismiss: () -> Unit,
  onOpenSpotify: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.spotify_guide_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(R.string.spotify_guide_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      GuideStepRow(
        step = "1",
        icon = Icons.Filled.Settings,
        title = "Enable Local Files in Spotify",
        description = "Open Spotify → Settings and privacy → Apps and devices (or Local Files) → turn ON \"Show audio files from this device\".",
      )

      GuideStepRow(
        step = "2",
        icon = Icons.Filled.FolderOpen,
        title = "Open Local Files in Your Library",
        description = "SoundDrop saves every tagged MP3 directly into Music/SoundDrop with its cover art and creator artist tag embedded.",
      )

      GuideStepRow(
        step = "3",
        icon = Icons.Filled.Favorite,
        title = "Tap + to Save to Liked Songs",
        description = "In Spotify's Local Files list, tap the + button beside your extracted TikTok sound to add it to Liked Songs or playlists.",
      )

      Spacer(modifier = Modifier.height(4.dp))

      Button(
        onClick = {
          onDismiss()
          onOpenSpotify()
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("guide_open_spotify_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.action_open_spotify))
      }
    }
  }
}

@Composable
private fun GuideStepRow(
  step: String,
  icon: ImageVector,
  title: String,
  description: String,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape,
        modifier = Modifier.size(36.dp),
      ) {
        BoxStepContent(step = step, icon = icon)
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun BoxStepContent(step: String, icon: ImageVector) {
  androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
    Icon(
      imageVector = icon,
      contentDescription = "Step $step",
      tint = MaterialTheme.colorScheme.onPrimaryContainer,
      modifier = Modifier.size(18.dp),
    )
  }
}
