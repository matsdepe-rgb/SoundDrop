package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import java.util.Locale

fun formatDurationMs(durationMs: Long): String {
  if (durationMs <= 0L) return "0:00"
  val totalSeconds = (durationMs / 1000L).toInt()
  val minutes = totalSeconds / 60
  val seconds = totalSeconds % 60
  return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

fun formatFileSize(bytes: Long): String {
  if (bytes <= 0L) return "0 KB"
  val kb = bytes / 1024.0
  return if (kb < 1024.0) {
    String.format(Locale.US, "%.0f KB", kb)
  } else {
    String.format(Locale.US, "%.1f MB", kb / 1024.0)
  }
}

@Composable
fun VinylCoverArt(
  coverBytes: ByteArray?,
  coverFilePath: String? = null,
  size: Dp = 104.dp,
  showVinylPeek: Boolean = true,
  onClickEdit: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val bitmap = remember(coverBytes) {
    coverBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
  }
  val grooveColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
  val discBg = MaterialTheme.colorScheme.surfaceContainerHighest
  val centerAccent = MaterialTheme.colorScheme.primary

  Box(
    modifier = modifier.width(if (showVinylPeek) size + (size * 0.24f) else size),
    contentAlignment = Alignment.CenterStart,
  ) {
    if (showVinylPeek) {
      Canvas(
        modifier = Modifier
          .size(size * 0.88f)
          .align(Alignment.CenterEnd),
      ) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color = discBg, radius = radius, center = center)
        drawCircle(color = grooveColor, radius = radius * 0.84f, center = center, style = Stroke(width = 1.5f))
        drawCircle(color = grooveColor, radius = radius * 0.68f, center = center, style = Stroke(width = 1.5f))
        drawCircle(color = centerAccent, radius = radius * 0.28f, center = center)
        drawCircle(color = Color.Black, radius = radius * 0.08f, center = center)
      }
    }

    Box(
      modifier = Modifier
        .size(size)
        .clip(RoundedCornerShape(16.dp))
        .background(
          Brush.linearGradient(
            listOf(
              MaterialTheme.colorScheme.surfaceVariant,
              MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
          ),
        )
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        .then(
          if (onClickEdit != null) {
            Modifier.clickable(onClick = onClickEdit)
          } else {
            Modifier
          },
        ),
      contentAlignment = Alignment.Center,
    ) {
      when {
        bitmap != null -> {
          Image(
            bitmap = bitmap,
            contentDescription = "Extracted audio cover artwork",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
          )
        }
        !coverFilePath.isNullOrBlank() && File(coverFilePath).exists() -> {
          AsyncImage(
            model = File(coverFilePath),
            contentDescription = "Track cover artwork",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
          )
        }
        else -> {
          Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = "Default audio cover",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(size * 0.42f),
          )
        }
      }

      if (onClickEdit != null) {
        Surface(
          color = MaterialTheme.colorScheme.background.copy(alpha = 0.82f),
          shape = CircleShape,
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(6.dp)
            .size(28.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = "Change cover image",
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun AudioPreviewBar(
  isPlaying: Boolean,
  positionMs: Long,
  durationMs: Long,
  onTogglePlay: () -> Unit,
  onSeek: (Long) -> Unit,
  playButtonTag: String = "preview_play_button",
  modifier: Modifier = Modifier,
) {
  val effectiveDuration = durationMs.coerceAtLeast(1L).toFloat()
  val sliderPos = positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L)).toFloat()

  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
      FilledIconButton(
        onClick = onTogglePlay,
        colors = IconButtonDefaults.filledIconButtonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .size(48.dp)
          .testTag(playButtonTag),
      ) {
        Icon(
          imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
          contentDescription = if (isPlaying) "Pause audio preview" else "Play audio preview",
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Column(modifier = Modifier.weight(1f)) {
        Slider(
          value = sliderPos,
          onValueChange = { onSeek(it.toLong()) },
          valueRange = 0f..effectiveDuration,
          colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.secondary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
          ),
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .offset(y = (-6).dp)
            .padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = formatDurationMs(positionMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatDurationMs(durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
