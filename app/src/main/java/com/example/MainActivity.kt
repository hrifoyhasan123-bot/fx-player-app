package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QueueMusic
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.MediaItemEntity
import com.example.data.model.MediaType
import com.example.ui.components.AddToPlaylistBottomSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.navigation.AudioPlayerRoute
import com.example.ui.navigation.EqualizerRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.PlaylistsRoute
import com.example.ui.navigation.ThemeStudioRoute
import com.example.ui.navigation.VideoPlayerRoute
import com.example.ui.screens.AudioPlayerScreen
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.LibraryHomeScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.UnifiedLibraryScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.ArtworkPaletteExtractor
import com.example.ui.theme.FXPlayerTheme
import com.example.ui.theme.StudioBackdropContainer
import com.example.ui.viewmodel.MediaLibraryViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val externalOpenUriFlow = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        val appContainer = (application as SurOChobiApp).container

        setContent {
            val viewModel: MediaLibraryViewModel = viewModel(
                factory = MediaLibraryViewModel.Factory(
                    mediaRepository = appContainer.mediaRepository,
                    preferencesRepository = appContainer.userPreferencesRepository,
                    playbackManager = appContainer.playbackControllerManager
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val playbackState by appContainer.playbackControllerManager.uiState.collectAsStateWithLifecycle()
            val player by appContainer.playbackControllerManager.playerFlow.collectAsStateWithLifecycle()
            val externalUri by externalOpenUriFlow.collectAsStateWithLifecycle()

            var dynamicTrackTint by remember { mutableStateOf<Color?>(null) }
            LaunchedEffect(
                playbackState.currentItem?.thumbnailPath,
                uiState.preferences.dynamicTrackAccentTint
            ) {
                dynamicTrackTint = if (uiState.preferences.dynamicTrackAccentTint) {
                    ArtworkPaletteExtractor.extractVibrantAccent(playbackState.currentItem?.thumbnailPath)
                } else {
                    null
                }
            }

            FXPlayerTheme(
                themePreset = uiState.preferences.themePreset,
                useCustomAccentColor = uiState.preferences.useCustomAccentColor,
                customAccentHue = uiState.preferences.customAccentHue,
                dynamicTrackTint = dynamicTrackTint,
                surfaceStyle = uiState.preferences.surfaceStyle,
                cornerRadiusDp = uiState.preferences.cardCornerRadiusDp,
                cardOpacityPercent = uiState.preferences.cardOpacityPercent,
                fontPreset = uiState.preferences.fontPreset,
                textScale = uiState.preferences.textScale,
                showFormatBadges = uiState.preferences.showFormatBadges
            ) {
                StudioBackdropContainer {
                    FXPlayerRoot(
                        viewModel = viewModel,
                        uiState = uiState,
                        playbackState = playbackState,
                        player = player,
                        playbackManager = appContainer.playbackControllerManager,
                        externalOpenUri = externalUri,
                        onConsumeExternalUri = { externalOpenUriFlow.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                externalOpenUriFlow.value = uri
            }
        }
    }
}

private data class TopLevelDestination<T : Any>(
    val route: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun FXPlayerRoot(
    viewModel: MediaLibraryViewModel,
    uiState: com.example.ui.viewmodel.MediaLibraryUiState,
    playbackState: com.example.playback.PlaybackUiState,
    player: androidx.media3.common.Player?,
    playbackManager: com.example.playback.PlaybackControllerManager,
    externalOpenUri: Uri?,
    onConsumeExternalUri: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var playlistTargetItem by remember { mutableStateOf<MediaItemEntity?>(null) }

    val videoPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importMediaUris(uris) { singleVideo ->
                viewModel.playItem(singleVideo, listOf(singleVideo))
                navController.navigate(VideoPlayerRoute)
            }
        }
    }

    val videoDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importMediaUris(uris)
        }
    }

    val audioDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importMediaUris(uris)
        }
    }

    val folderTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        treeUri?.let { viewModel.importFolder(it) }
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(externalOpenUri) {
        externalOpenUri?.let { uri ->
            viewModel.handleExternalMediaUri(uri) { item ->
                if (item.mediaType == MediaType.VIDEO) {
                    navController.navigate(VideoPlayerRoute)
                } else {
                    navController.navigate(AudioPlayerRoute)
                }
            }
            onConsumeExternalUri()
        }
    }

    val onPickVideos = {
        videoPhotoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    val onPickVideoFiles = {
        videoDocumentPicker.launch(arrayOf("video/*"))
    }
    val onPickAudio = {
        audioDocumentPicker.launch(arrayOf("audio/*"))
    }
    val onPickFolder = {
        folderTreePicker.launch(null)
    }

    val openMediaAndPlay: (MediaItemEntity, List<MediaItemEntity>) -> Unit = { item, queue ->
        viewModel.playItem(item, queue)
        if (item.mediaType == MediaType.VIDEO) {
            navController.navigate(VideoPlayerRoute)
        } else {
            navController.navigate(AudioPlayerRoute)
        }
    }

    val isFullPlayerScreen = currentDestination?.hasRoute<VideoPlayerRoute>() == true ||
        currentDestination?.hasRoute<AudioPlayerRoute>() == true

    val topDestinations = remember {
        listOf(
            TopLevelDestination(
                route = HomeRoute,
                label = "Home",
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home"
            ),
            TopLevelDestination(
                route = LibraryRoute,
                label = "Library",
                selectedIcon = Icons.Rounded.LibraryMusic,
                unselectedIcon = Icons.Outlined.LibraryMusic,
                testTag = "nav_library"
            ),
            TopLevelDestination(
                route = EqualizerRoute,
                label = "EQ",
                selectedIcon = Icons.Rounded.GraphicEq,
                unselectedIcon = Icons.Outlined.GraphicEq,
                testTag = "nav_eq"
            ),
            TopLevelDestination(
                route = PlaylistsRoute,
                label = "Lists",
                selectedIcon = Icons.Rounded.QueueMusic,
                unselectedIcon = Icons.Outlined.QueueMusic,
                testTag = "nav_playlists"
            ),
            TopLevelDestination(
                route = ThemeStudioRoute,
                label = "Theme",
                selectedIcon = Icons.Rounded.Palette,
                unselectedIcon = Icons.Outlined.Palette,
                testTag = "nav_theme"
            )
        )
    }

    val navigateTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = if (isFullPlayerScreen) {
                WindowInsets(0, 0, 0, 0)
            } else {
                WindowInsets.safeDrawing
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isFullPlayerScreen && !isExpandedScreen) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (playbackState.currentItem != null) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                onOpenPlayer = {
                                    val target = if (playbackState.currentItem.mediaType == MediaType.VIDEO) {
                                        VideoPlayerRoute
                                    } else {
                                        AudioPlayerRoute
                                    }
                                    navController.navigate(target)
                                },
                                onPrevious = { playbackManager.seekToPrevious() },
                                onTogglePlayPause = { playbackManager.togglePlayPause() },
                                onNext = { playbackManager.seekToNext() }
                            )
                        }
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        ) {
                            topDestinations.forEach { dest ->
                                val selected = currentDestination?.hasRoute(dest.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!isFullPlayerScreen && isExpandedScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentDestination?.hasRoute(dest.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute
                    ) {
                        composable<HomeRoute> {
                            LibraryHomeScreen(
                                uiState = uiState,
                                playbackState = playbackState,
                                onPickVideos = onPickVideos,
                                onPickVideoFiles = onPickVideoFiles,
                                onPickAudio = onPickAudio,
                                onPickFolder = onPickFolder,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onFilterSelect = viewModel::setFilter,
                                onSortOrderSelect = viewModel::setSortOrder,
                                onToggleTheme = viewModel::toggleLightDarkShortcut,
                                onPlayItem = openMediaAndPlay,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRequestAddToPlaylist = { playlistTargetItem = it },
                                onRemoveItem = viewModel::removeFromLibrary
                            )
                        }

                        composable<LibraryRoute> {
                            UnifiedLibraryScreen(
                                uiState = uiState,
                                playbackState = playbackState,
                                isExpandedScreen = isExpandedScreen,
                                onPickVideos = onPickVideos,
                                onPickVideoFiles = onPickVideoFiles,
                                onPickAudio = onPickAudio,
                                onPlayAllAudio = { shuffled ->
                                    viewModel.playAll(uiState.audioTracks, shuffled)
                                    if (uiState.audioTracks.isNotEmpty()) {
                                        navController.navigate(AudioPlayerRoute)
                                    }
                                },
                                onPlayItem = openMediaAndPlay,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRequestAddToPlaylist = { playlistTargetItem = it },
                                onRemoveItem = viewModel::removeFromLibrary
                            )
                        }

                        composable<EqualizerRoute> {
                            EqualizerScreen(
                                preferences = uiState.preferences,
                                onSetEqPreset = viewModel::setEqPreset,
                                onSetEqBandDb = viewModel::setEqBandDb,
                                onSetBassBoost = viewModel::setBassBoostStrength,
                                onSetPlaybackSpeed = viewModel::setDefaultPlaybackSpeed
                            )
                        }

                        composable<PlaylistsRoute> {
                            PlaylistsScreen(
                                favorites = uiState.favorites,
                                playlists = uiState.playlists,
                                playbackState = playbackState,
                                onCreatePlaylist = viewModel::createPlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onRemoveFromPlaylist = viewModel::removeMediaFromPlaylist,
                                onPlayItem = openMediaAndPlay,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRequestAddToPlaylist = { playlistTargetItem = it },
                                onRemoveItem = viewModel::removeFromLibrary
                            )
                        }

                        composable<ThemeStudioRoute> {
                            CustomizeScreen(
                                preferences = uiState.preferences,
                                currentMediaItem = playbackState.currentItem,
                                onSetThemePreset = viewModel::setThemePreset,
                                onSetUseCustomAccent = viewModel::setUseCustomAccentColor,
                                onSetCustomAccentHue = viewModel::setCustomAccentHue,
                                onSetDynamicTrackTint = viewModel::setDynamicTrackAccentTint,
                                onSetSurfaceStyle = viewModel::setSurfaceStyle,
                                onSetCardCornerRadiusDp = viewModel::setCardCornerRadiusDp,
                                onSetCardOpacityPercent = viewModel::setCardOpacityPercent,
                                onSetFontPreset = viewModel::setFontPreset,
                                onSetTextScale = viewModel::setTextScale,
                                onSetShowFormatBadges = viewModel::setShowFormatBadges,
                                onSetListDensity = viewModel::setListDensity,
                                onSetShowHeroBanner = viewModel::setShowHeroBanner,
                                onSetCustomTagline = viewModel::setCustomBannerTagline,
                                onSetDefaultSpeed = viewModel::setDefaultPlaybackSpeed,
                                onSetSeekIntervalSec = viewModel::setSeekIntervalSeconds,
                                onSetControlsAutoHideSec = viewModel::setControlsAutoHideSeconds,
                                onSetDefaultZoomCrop = viewModel::setDefaultVideoZoomCrop,
                                onSetBackgroundAudio = viewModel::setBackgroundAudioForVideo,
                                onSetAudioArtworkStyle = viewModel::setAudioArtworkStyle,
                                onSetVisualizerAnimation = viewModel::setEnableVisualizerAnimation,
                                onResetAll = viewModel::resetAllCustomization
                            )
                        }

                        composable<VideoPlayerRoute> {
                            VideoPlayerScreen(
                                player = player,
                                playbackState = playbackState,
                                seekIntervalSeconds = uiState.preferences.seekIntervalSeconds,
                                controlsAutoHideSeconds = uiState.preferences.controlsAutoHideSeconds,
                                defaultZoomCrop = uiState.preferences.defaultVideoZoomCrop,
                                defaultBackgroundAudio = uiState.preferences.backgroundAudioForVideo,
                                onTogglePlayPause = { playbackManager.togglePlayPause() },
                                onSeekTo = { playbackManager.seekTo(it) },
                                onSeekBy = { playbackManager.seekBy(it) },
                                onNext = { playbackManager.seekToNext() },
                                onPrevious = { playbackManager.seekToPrevious() },
                                onSetSpeed = { playbackManager.setPlaybackSpeed(it) },
                                onToggleMute = { playbackManager.toggleMute() },
                                onPauseIfNotBackground = { keepAudio ->
                                    if (!keepAudio) {
                                        playbackManager.pausePlayback()
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<AudioPlayerRoute> {
                            AudioPlayerScreen(
                                playbackState = playbackState,
                                artworkStyle = uiState.preferences.audioArtworkStyle,
                                enableVisualizer = uiState.preferences.enableVisualizerAnimation,
                                onTogglePlayPause = { playbackManager.togglePlayPause() },
                                onSeekTo = { playbackManager.seekTo(it) },
                                onNext = { playbackManager.seekToNext() },
                                onPrevious = { playbackManager.seekToPrevious() },
                                onToggleShuffle = { playbackManager.toggleShuffle() },
                                onCycleRepeat = { playbackManager.cycleRepeatMode() },
                                onSetSpeed = { playbackManager.setPlaybackSpeed(it) },
                                onSetSleepTimer = { playbackManager.setSleepTimer(it) },
                                onJumpToQueueIndex = { playbackManager.jumpToQueueIndex(it) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenEqSettings = {
                                    navController.popBackStack()
                                    navigateTab(EqualizerRoute)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    if (!isFullPlayerScreen && isExpandedScreen && playbackState.currentItem != null) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onOpenPlayer = {
                                val target = if (playbackState.currentItem.mediaType == MediaType.VIDEO) {
                                    VideoPlayerRoute
                                } else {
                                    AudioPlayerRoute
                                }
                                navController.navigate(target)
                            },
                            onPrevious = { playbackManager.seekToPrevious() },
                            onTogglePlayPause = { playbackManager.togglePlayPause() },
                            onNext = { playbackManager.seekToNext() },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                        )
                    }
                }
            }
        }
    }

    playlistTargetItem?.let { item ->
        AddToPlaylistBottomSheet(
            targetItem = item,
            playlists = uiState.playlists,
            onDismiss = { playlistTargetItem = null },
            onSelectPlaylist = { playlistId ->
                viewModel.addMediaToPlaylist(playlistId, item.uriString)
                playlistTargetItem = null
            },
            onCreateAndAdd = { name ->
                scope.launch {
                    val id = (navController.context.applicationContext as SurOChobiApp)
                        .container.mediaRepository.createPlaylist(name)
                    if (id > 0L) {
                        viewModel.addMediaToPlaylist(id, item.uriString)
                    }
                    playlistTargetItem = null
                }
            }
        )
    }
}
