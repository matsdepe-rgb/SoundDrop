package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.audio.TikTokUrlParser
import com.example.ui.SoundDropViewModel
import com.example.ui.components.SpotifyGuideSheet
import com.example.ui.screens.ExtractScreen
import com.example.ui.screens.StudioSettingsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.SoundDropTheme

private object Routes {
  const val EXTRACT = "extract"
  const val LIBRARY = "library"
  const val SETTINGS = "settings"
}

private data class NavDestinationItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

class MainActivity : ComponentActivity() {

  private val viewModel: SoundDropViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    if (savedInstanceState == null) {
      handleShareIntent(intent)
    }

    setContent {
      SoundDropTheme {
        SoundDropApp(viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleShareIntent(intent)
  }

  private fun handleShareIntent(intent: Intent?) {
    if (intent == null) return
    if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return

    when (intent.action) {
      Intent.ACTION_VIEW -> {
        val url = intent.dataString
        if (!url.isNullOrBlank()) {
          viewModel.onIncomingSharedText(url)
        }
      }

      Intent.ACTION_PROCESS_TEXT -> {
        val selected = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
        if (!selected.isNullOrBlank()) {
          viewModel.onIncomingSharedText(selected)
        }
      }

      Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> {
        // 1. Always inspect text payloads first (TikTok often attaches EXTRA_TEXT alongside thumbnail/media with */* or image/*)
        val textCandidates = buildList {
          intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.let(::add)
          intent.getStringExtra(Intent.EXTRA_SUBJECT)?.let(::add)
          intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
              clip.getItemAt(i)?.text?.toString()?.let(::add)
            }
          }
        }
        val matchedTikTokText = textCandidates.firstOrNull {
          TikTokUrlParser.extractTikTokUrl(it) != null
        }
        if (matchedTikTokText != null) {
          viewModel.onIncomingSharedText(matchedTikTokText)
          return
        }

        // 2. Otherwise inspect shared stream URIs for a video file
        val streamUri = extractVideoStreamUri(intent)
        if (streamUri != null) {
          viewModel.onIncomingSharedVideo(streamUri)
          return
        }

        // 3. Fallback: if any non-blank text was shared, pass it to show clear validation feedback
        val anyText = textCandidates.firstOrNull { it.isNotBlank() }
        if (anyText != null) {
          viewModel.onIncomingSharedText(anyText)
        }
      }
    }
  }

  private fun extractVideoStreamUri(intent: Intent): Uri? {
    val mime = intent.type.orEmpty()
    val uris = buildList {
      if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)?.let(::addAll)
        } else {
          @Suppress("DEPRECATION")
          intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let(::addAll)
        }
      } else {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)?.let(::add)
        } else {
          @Suppress("DEPRECATION")
          intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let(::add)
        }
      }
      intent.clipData?.let { clip ->
        for (i in 0 until clip.itemCount) {
          clip.getItemAt(i)?.uri?.let(::add)
        }
      }
    }

    return uris.firstOrNull { uri ->
      val resolvedMime = contentResolver.getType(uri) ?: mime
      resolvedMime.startsWith("video/") || uri.toString().endsWith(".mp4", ignoreCase = true)
    }
  }
}

@Composable
private fun SoundDropApp(viewModel: SoundDropViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: Routes.EXTRACT
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.consumeSnackbar()
  }

  val navItems = remember {
    listOf(
      NavDestinationItem(
        route = Routes.EXTRACT,
        labelRes = R.string.nav_extract,
        selectedIcon = Icons.Filled.Download,
        unselectedIcon = Icons.Outlined.Download,
        tag = "nav_extract",
      ),
      NavDestinationItem(
        route = Routes.LIBRARY,
        labelRes = R.string.nav_library,
        selectedIcon = Icons.Filled.LibraryMusic,
        unselectedIcon = Icons.Outlined.LibraryMusic,
        tag = "nav_library",
      ),
      NavDestinationItem(
        route = Routes.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        tag = "nav_settings",
      ),
    )
  }

  fun navigateTo(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            navItems.forEach { item ->
              val selected = currentRoute == item.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTo(item.route) },
                icon = {
                  NavItemIcon(
                    item = item,
                    selected = selected,
                    vaultCount = uiState.savedTracks.size,
                  )
                },
                label = { Text(stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.tag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            navItems.forEach { item ->
              val selected = currentRoute == item.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTo(item.route) },
                icon = {
                  NavItemIcon(
                    item = item,
                    selected = selected,
                    vaultCount = uiState.savedTracks.size,
                  )
                },
                label = { Text(stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.tag),
              )
            }
          }
        }

        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = Routes.EXTRACT,
            modifier = Modifier.widthIn(max = 680.dp),
          ) {
            composable(Routes.EXTRACT) {
              ExtractScreen(
                uiState = uiState,
                onUrlChanged = viewModel::onUrlInputChanged,
                onExtractClick = viewModel::extractFromInput,
                onPickLocalVideo = { uri -> viewModel.extractFromLocalVideo(uri) },
                onReplaceCover = viewModel::replaceDraftCover,
                onDraftMetadataChanged = viewModel::updateDraftMetadata,
                onSwapArtistFormat = viewModel::swapArtistFormatOnDraft,
                onTogglePlayDraft = viewModel::togglePlayDraft,
                onSeekAudio = viewModel::seekAudio,
                onSaveOrUpdate = viewModel::saveOrUpdateDraft,
                onOpenSpotify = viewModel::openSpotifyLocalFiles,
                onShowSpotifyGuide = { viewModel.setSpotifyGuideVisible(true) },
                onDismissBanner = viewModel::dismissSpotifyBanner,
                onClearDraft = viewModel::clearDraft,
              )
            }
            composable(Routes.LIBRARY) {
              VaultScreen(
                tracks = uiState.savedTracks,
                playback = uiState.playback,
                onTogglePlay = viewModel::togglePlaySavedTrack,
                onSeek = viewModel::seekAudio,
                onUpdateTrackTags = viewModel::updateSavedTrackTags,
                onShareTrack = viewModel::shareSavedTrack,
                onDeleteTrack = viewModel::deleteSavedTrack,
                onOpenSpotify = viewModel::openSpotifyLocalFiles,
                onNavigateToExtract = { navigateTo(Routes.EXTRACT) },
              )
            }
            composable(Routes.SETTINGS) {
              StudioSettingsScreen(
                preferences = uiState.preferences,
                isSpotifyInstalled = uiState.isSpotifyInstalled,
                onSetAutoSaveOnShare = viewModel::setAutoSaveOnShare,
                onSetPreferHandleAsArtist = viewModel::setPreferHandleAsArtist,
                onSetDefaultAlbumName = viewModel::setDefaultAlbumName,
                onOpenSpotify = viewModel::openSpotifyLocalFiles,
                onShowSpotifyGuide = { viewModel.setSpotifyGuideVisible(true) },
              )
            }
          }
        }
      }
    }
  }

  if (uiState.showSpotifyGuide) {
    SpotifyGuideSheet(
      onDismiss = { viewModel.setSpotifyGuideVisible(false) },
      onOpenSpotify = viewModel::openSpotifyLocalFiles,
    )
  }
}

@Composable
private fun NavItemIcon(
  item: NavDestinationItem,
  selected: Boolean,
  vaultCount: Int,
) {
  val icon = if (selected) item.selectedIcon else item.unselectedIcon
  if (item.route == Routes.LIBRARY && vaultCount > 0) {
    BadgedBox(
      badge = {
        Badge {
          Text(text = if (vaultCount > 99) "99+" else vaultCount.toString())
        }
      },
    ) {
      Icon(imageVector = icon, contentDescription = stringResource(item.labelRes))
    }
  } else {
    Icon(imageVector = icon, contentDescription = stringResource(item.labelRes))
  }
}
