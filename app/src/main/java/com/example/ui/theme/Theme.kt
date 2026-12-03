package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
  primary = EmeraldPrimary,
  onPrimary = EmeraldOnPrimary,
  primaryContainer = EmeraldContainer,
  onPrimaryContainer = EmeraldOnContainer,
  secondary = CyanSecondary,
  onSecondary = CyanOnSecondary,
  secondaryContainer = CyanContainer,
  onSecondaryContainer = CyanOnContainer,
  tertiary = CoralTertiary,
  onTertiary = CoralOnTertiary,
  tertiaryContainer = CoralContainer,
  onTertiaryContainer = CoralOnContainer,
  background = ObsidianBg,
  onBackground = TextPrimary,
  surface = StudioSurface,
  onSurface = TextPrimary,
  surfaceVariant = StudioSurfaceVariant,
  onSurfaceVariant = TextSecondary,
  surfaceContainerHighest = StudioSurfaceHigh,
  outline = StudioOutline,
  outlineVariant = StudioOutline.copy(alpha = 0.5f),
)

private val StudioLightColorScheme = lightColorScheme(
  primary = LightEmeraldPrimary,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFD2F7DE),
  onPrimaryContainer = Color(0xFF042912),
  secondary = LightCyanSecondary,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFCFF4F7),
  onSecondaryContainer = Color(0xFF00292D),
  tertiary = CoralTertiary,
  onTertiary = Color.White,
  background = LightBg,
  onBackground = LightTextPrimary,
  surface = LightSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightTextSecondary,
  outline = Color(0xFFC5CEE0),
)

private val StudioShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SoundDropTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = StudioShapes,
    content = content,
  )
}
