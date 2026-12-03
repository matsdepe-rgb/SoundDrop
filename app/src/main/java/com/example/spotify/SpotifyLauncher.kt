package com.example.spotify

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

object SpotifyLauncher {

  private const val SPOTIFY_PACKAGE = "com.spotify.music"

  fun isSpotifyInstalled(context: Context): Boolean {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
          SPOTIFY_PACKAGE,
          PackageManager.PackageInfoFlags.of(0L),
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(SPOTIFY_PACKAGE, 0)
      }
      true
    }.getOrDefault(false)
  }

  /**
   * Opens Spotify directly to Your Library / Local Files where newly indexed MP3s appear,
   * falling back to launching Spotify's main screen or Play Store if not installed.
   */
  fun openSpotifyLocalFiles(context: Context): Boolean {
    val candidateUris = listOf(
      "spotify:app:local-files",
      "spotify:collection:tracks",
      "spotify:",
    )
    for (deepLink in candidateUris) {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).apply {
        setPackage(SPOTIFY_PACKAGE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
        return true
      }
    }

    val launchIntent = context.packageManager.getLaunchIntentForPackage(SPOTIFY_PACKAGE)?.apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (launchIntent != null) {
      context.startActivity(launchIntent)
      return true
    }

    // Fallback to Google Play Store listing for Spotify
    val marketIntent = Intent(
      Intent.ACTION_VIEW,
      Uri.parse("market://details?id=$SPOTIFY_PACKAGE"),
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val webPlayIntent = Intent(
      Intent.ACTION_VIEW,
      Uri.parse("https://play.google.com/store/apps/details?id=$SPOTIFY_PACKAGE"),
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
      if (marketIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(marketIntent)
      } else {
        context.startActivity(webPlayIntent)
      }
      false
    }.getOrDefault(false)
  }

  fun shareAudioFile(context: Context, uri: Uri, title: String, isMp3: Boolean) {
    val mime = if (isMp3) "audio/mpeg" else "audio/mp4"
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = mime
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, title)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, "Share $title").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
  }
}
