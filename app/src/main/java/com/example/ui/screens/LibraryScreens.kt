package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.MediaItemEntity
import com.example.data.local.PlaylistWithMedia
import com.example.data.model.SortOrder
import com.example.data.preferences.ListDensity
import com.example.playback.PlaybackUiState
import com.example.ui.components.ImportActionStrip
import com.example.ui.components.MediaListRowCard
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.VideoFeatureCard
import com.example.ui.util.formatDurationMs
import com.example.ui.viewmodel.LibraryFilter
import com.example.ui.viewmodel.MediaLibraryUiState

@Composable
fun LibraryHomeScreen(
    uiState: MediaLibraryUiState,
    playbackState: PlaybackUiState,
    onPickVideos: () -> Unit,
    onPickVideoFiles: () -> Unit,
    onPickAudio: () -> Unit,
    onPickFolder: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelect: (LibraryFilter) -> Unit,
    onSortOrderSelect: (SortOrder) -> Unit,
    onToggleTheme: () -> Unit,
    onPlayItem: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onRequestAddToPlaylist: (MediaItemEntity) -> Unit,
    onRemoveItem: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var sortExpanded by remember { mutableStateOf(false) }
    val compactMode = uiState.preferences.listDensity == ListDensity.COMPACT

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactMode) 10.dp else 16.dp)
    ) {
        item {
            if (uiState.preferences.showHeroBanner) {
                StudioHeroHeader(
                    tagline = uiState.preferences.customBannerTagline,
                    videoCount = uiState.videos.size,
                    audioCount = uiState.audioTracks.size,
                    isDarkTheme = !uiState.preferences.themePreset.isLight,
                    sortOrder = uiState.preferences.sortOrder,
                    sortExpanded = sortExpanded,
                    onToggleSortMenu = { sortExpanded = !sortExpanded },
                    onSortSelect = {
                        sortExpanded = false
                        onSortOrderSelect(it)
                    },
                    onToggleTheme = onToggleTheme
                )
            } else {
                CompactLibraryHeader(
                    videoCount = uiState.videos.size,
                    audioCount = uiState.audioTracks.size,
                    isDarkTheme = !uiState.preferences.themePreset.isLight,
                    sortOrder = uiState.preferences.sortOrder,
                    sortExpanded = sortExpanded,
                    onToggleSortMenu = { sortExpanded = !sortExpanded },
                    onSortSelect = {
                        sortExpanded = false
                        onSortOrderSelect(it)
                    },
                    onToggleTheme = onToggleTheme
                )
            }
        }

        if (uiState.isImporting) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }

        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "পরিষ্কার করুন")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("search_input")
            )
        }

        item {
            ImportActionStrip(
                onPickVideos = onPickVideos,
                onPickVideoFiles = onPickVideoFiles,
                onPickAudio = onPickAudio,
                onPickFolder = onPickFolder,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (uiState.recentlyPlayed.isNotEmpty() && uiState.searchQuery.isBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.continue_playing),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.recentlyPlayed, key = { "recent_${it.uriString}" }) { item ->
                            RecentMediaPillCard(
                                item = item,
                                onClick = {
                                    val queue = if (item.mediaType == com.example.data.model.MediaType.AUDIO) {
                                        uiState.audioTracks
                                    } else {
                                        uiState.videos
                                    }
                                    onPlayItem(item, queue)
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chips = listOf(
                    LibraryFilter.ALL to "সব (${uiState.allMedia.size})",
                    LibraryFilter.VIDEO to "ভিডিও (${uiState.videos.size})",
                    LibraryFilter.AUDIO to "অডিও (${uiState.audioTracks.size})",
                    LibraryFilter.FAVORITES to "পছন্দ (${uiState.favorites.size})"
                )
                items(chips) { (filter, label) ->
                    FilterChip(
                        selected = uiState.activeFilter == filter,
                        onClick = { onFilterSelect(filter) },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (uiState.filteredAllMedia.isEmpty()) {
            item {
                EmptyLibraryCard(
                    hasAnyMedia = uiState.allMedia.isNotEmpty(),
                    onPickVideos = onPickVideos,
                    onPickAudio = onPickAudio,
                    onPickFolder = onPickFolder,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(uiState.filteredAllMedia, key = { it.uriString }) { item ->
                val isCurrent = playbackState.currentItem?.uriString == item.uriString
                MediaListRowCard(
                    item = item,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && playbackState.isPlaying,
                    onClick = {
                        val queue = when (uiState.activeFilter) {
                            LibraryFilter.ALL -> if (item.mediaType == com.example.data.model.MediaType.AUDIO) {
                                uiState.audioTracks
                            } else {
                                uiState.videos
                            }
                            else -> uiState.filteredAllMedia
                        }
                        onPlayItem(item, queue)
                    },
                    onToggleFavorite = { onToggleFavorite(item) },
                    onAddToPlaylist = { onRequestAddToPlaylist(item) },
                    onRemove = { onRemoveItem(item) },
                    compactMode = compactMode,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactLibraryHeader(
    videoCount: Int,
    audioCount: Int,
    isDarkTheme: Boolean,
    sortOrder: SortOrder,
    sortExpanded: Boolean,
    onToggleSortMenu: () -> Unit,
    onSortSelect: (SortOrder) -> Unit,
    onToggleTheme: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "$videoCount ভিডিও  •  $audioCount অডিও",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row {
            Box {
                IconButton(onClick = onToggleSortMenu) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "সাজান")
                }
                SortMenuDropdown(sortExpanded, sortOrder, onToggleSortMenu, onSortSelect)
            }
            IconButton(onClick = onToggleTheme) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "থিম পরিবর্তন"
                )
            }
        }
    }
}

@Composable
private fun SortMenuDropdown(
    expanded: Boolean,
    sortOrder: SortOrder,
    onDismiss: () -> Unit,
    onSortSelect: (SortOrder) -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(if (sortOrder == SortOrder.RECENT_ADDED) "✓ সাম্প্রতিক যোগ" else "সাম্প্রতিক যোগ") },
            onClick = { onSortSelect(SortOrder.RECENT_ADDED) }
        )
        DropdownMenuItem(
            text = { Text(if (sortOrder == SortOrder.TITLE_ASC) "✓ নাম অনুযায়ী (A-Z)" else "নাম অনুযায়ী (A-Z)") },
            onClick = { onSortSelect(SortOrder.TITLE_ASC) }
        )
        DropdownMenuItem(
            text = { Text(if (sortOrder == SortOrder.DURATION_DESC) "✓ সময় অনুযায়ী" else "সময় অনুযায়ী") },
            onClick = { onSortSelect(SortOrder.DURATION_DESC) }
        )
    }
}

@Composable
private fun StudioHeroHeader(
    tagline: String,
    videoCount: Int,
    audioCount: Int,
    isDarkTheme: Boolean,
    sortOrder: SortOrder,
    sortExpanded: Boolean,
    onToggleSortMenu: () -> Unit,
    onSortSelect: (SortOrder) -> Unit,
    onToggleTheme: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_studio_banner)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(MaterialTheme.shapes.large)
    ) {
        AsyncImage(
            model = R.drawable.img_studio_banner,
            contentDescription = "MX PLAYER স্টুডিও ব্যানার",
            placeholder = previewPainter,
            error = previewPainter,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 7.5f),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF090C14).copy(alpha = 0.88f),
                            Color(0xFF090C14).copy(alpha = 0.45f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .matchParentSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "$videoCount ভিডিও  •  $audioCount অডিও",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
                Row {
                    Box {
                        IconButton(
                            onClick = onToggleSortMenu,
                            modifier = Modifier.testTag("sort_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "সাজান",
                                tint = Color.White
                            )
                        }
                        SortMenuDropdown(sortExpanded, sortOrder, onToggleSortMenu, onSortSelect)
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "থিম পরিবর্তন",
                            tint = Color.White
                        )
                    }
                }
            }
            Text(
                text = tagline,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun RecentMediaPillCard(
    item: MediaItemEntity,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.width(164.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                MediaThumbnail(item = item, modifier = Modifier.fillMaxSize())
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (item.lastPositionMs > 0L) {
                    "${formatDurationMs(item.lastPositionMs)} / ${formatDurationMs(item.durationMs)}"
                } else {
                    formatDurationMs(item.durationMs)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun VideosScreen(
    videos: List<MediaItemEntity>,
    playbackState: PlaybackUiState,
    isExpandedScreen: Boolean,
    onPickVideos: () -> Unit,
    onPickVideoFiles: () -> Unit,
    onPlayItem: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onRequestAddToPlaylist: (MediaItemEntity) -> Unit,
    onRemoveItem: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.nav_videos),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "${videos.size}টি ভিডিও সংরক্ষিত",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPickVideoFiles) {
                    Text("ফাইল")
                }
                Button(
                    onClick = onPickVideos,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("যোগ")
                }
            }
        }

        if (videos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptySectionPrompt(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "কোনো ভিডিও যোগ করা হয়নি",
                    subtitle = "আপনার ফোনের গ্যালারি বা ফোল্ডার থেকে ভিডিও বেছে নিন",
                    buttonLabel = stringResource(R.string.action_add_video),
                    onAction = onPickVideos
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isExpandedScreen) 2 else 1),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(videos, key = { it.uriString }) { video ->
                    val isCurrent = playbackState.currentItem?.uriString == video.uriString
                    VideoFeatureCard(
                        item = video,
                        isCurrentlyPlaying = isCurrent && playbackState.isPlaying,
                        onClick = { onPlayItem(video, videos) },
                        onToggleFavorite = { onToggleFavorite(video) },
                        onAddToPlaylist = { onRequestAddToPlaylist(video) },
                        onRemove = { onRemoveItem(video) }
                    )
                }
            }
        }
    }
}

@Composable
fun AudioScreen(
    audioTracks: List<MediaItemEntity>,
    playbackState: PlaybackUiState,
    compactMode: Boolean,
    onPickAudio: () -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onPlayItem: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onRequestAddToPlaylist: (MediaItemEntity) -> Unit,
    onRemoveItem: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.nav_audio),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "${audioTracks.size}টি অডিও ট্র্যাক",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onPickAudio) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("যোগ")
            }
        }

        if (audioTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptySectionPrompt(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "কোনো অডিও ট্র্যাক নেই",
                    subtitle = "MP3, M4A, FLAC বা ভয়েস রেকর্ডিং বেছে নিন এবং ব্যাকগ্রাউন্ডে শুনুন",
                    buttonLabel = stringResource(R.string.action_add_audio),
                    onAction = onPickAudio
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onPlayAll(false) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.play_all))
                }
                OutlinedButton(
                    onClick = { onPlayAll(true) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.shuffle_play))
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(audioTracks, key = { it.uriString }) { track ->
                    val isCurrent = playbackState.currentItem?.uriString == track.uriString
                    MediaListRowCard(
                        item = track,
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && playbackState.isPlaying,
                        onClick = { onPlayItem(track, audioTracks) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onRequestAddToPlaylist(track) },
                        onRemove = { onRemoveItem(track) },
                        compactMode = compactMode
                    )
                }
            }
        }
    }
}

@Composable
fun PlaylistsScreen(
    favorites: List<MediaItemEntity>,
    playlists: List<PlaylistWithMedia>,
    playbackState: PlaybackUiState,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onPlayItem: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onRequestAddToPlaylist: (MediaItemEntity) -> Unit,
    onRemoveItem: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }

    val selectedPlaylist = playlists.firstOrNull { it.playlist.id == selectedPlaylistId }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(stringResource(R.string.create_playlist)) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("প্লেলিস্টের নাম") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        onCreatePlaylist(newPlaylistName.trim())
                        newPlaylistName = ""
                        showCreateDialog = false
                    }
                }) {
                    Text("তৈরি করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.nav_playlists),
                    style = MaterialTheme.typography.headlineMedium
                )
                Button(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("নতুন")
                }
            }
        }

        // Favorites summary card
        item {
            Surface(
                onClick = {
                    if (favorites.isNotEmpty()) {
                        onPlayItem(favorites.first(), favorites)
                    }
                },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.favorites),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${favorites.size}টি পছন্দের মিডিয়া",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (favorites.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "পছন্দ চালান",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        if (playlists.isEmpty()) {
            item {
                EmptySectionPrompt(
                    icon = Icons.Rounded.QueueMusic,
                    title = "কোনো কাস্টম প্লেলিস্ট নেই",
                    subtitle = "আপনার প্রিয় গান ও ভিডিও একসাথে সাজিয়ে রাখতে প্লেলিস্ট তৈরি করুন",
                    buttonLabel = stringResource(R.string.create_playlist),
                    onAction = { showCreateDialog = true }
                )
            }
        } else {
            items(playlists, key = { it.playlist.id }) { pw ->
                val isSelected = selectedPlaylistId == pw.playlist.id
                Surface(
                    onClick = {
                        selectedPlaylistId = if (isSelected) null else pw.playlist.id
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pw.playlist.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${pw.items.size}টি মিডিয়া",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (pw.items.isNotEmpty()) {
                            IconButton(onClick = { onPlayItem(pw.items.first(), pw.items) }) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "প্লেলিস্ট চালান",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = { onDeletePlaylist(pw.playlist.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "প্লেলিস্ট মুছুন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (selectedPlaylist != null && selectedPlaylist.items.isNotEmpty()) {
            item {
                Text(
                    text = "${selectedPlaylist.playlist.name} — ট্র্যাক সমূহ",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(selectedPlaylist.items, key = { "pl_${selectedPlaylist.playlist.id}_${it.uriString}" }) { item ->
                val isCurrent = playbackState.currentItem?.uriString == item.uriString
                MediaListRowCard(
                    item = item,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && playbackState.isPlaying,
                    onClick = { onPlayItem(item, selectedPlaylist.items) },
                    onToggleFavorite = { onToggleFavorite(item) },
                    onAddToPlaylist = { onRequestAddToPlaylist(item) },
                    onRemove = { onRemoveFromPlaylist(selectedPlaylist.playlist.id, item.uriString) }
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    hasAnyMedia: Boolean,
    onPickVideos: () -> Unit,
    onPickAudio: () -> Unit,
    onPickFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = if (hasAnyMedia) "কোনো ফলাফল পাওয়া যায়নি" else stringResource(R.string.empty_library_title),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = if (hasAnyMedia) "অন্য শব্দ দিয়ে খুঁজুন বা ফিল্টার পরিবর্তন করুন" else stringResource(R.string.empty_library_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasAnyMedia) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onPickVideos) {
                        Text("ভিডিও বেছে নিন")
                    }
                    OutlinedButton(onClick = onPickAudio) {
                        Text("অডিও বেছে নিন")
                    }
                }
                TextButton(onClick = onPickFolder) {
                    Text("অথবা একটি পুরো ফোল্ডার স্ক্যান করুন")
                }
            }
        }
    }
}

@Composable
private fun EmptySectionPrompt(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    buttonLabel: String,
    onAction: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Button(onClick = onAction) {
            Text(buttonLabel)
        }
    }
}

@Composable
fun UnifiedLibraryScreen(
    uiState: MediaLibraryUiState,
    playbackState: PlaybackUiState,
    isExpandedScreen: Boolean,
    onPickVideos: () -> Unit,
    onPickVideoFiles: () -> Unit,
    onPickAudio: () -> Unit,
    onPlayAllAudio: (Boolean) -> Unit,
    onPlayItem: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onRequestAddToPlaylist: (MediaItemEntity) -> Unit,
    onRemoveItem: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showVideosTab by remember { mutableStateOf(true) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = showVideosTab,
                onClick = { showVideosTab = true },
                label = { Text("ভিডিও (${uiState.videos.size})") },
                leadingIcon = {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = !showVideosTab,
                onClick = { showVideosTab = false },
                label = { Text("অডিও (${uiState.audioTracks.size})") },
                leadingIcon = {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (showVideosTab) {
            VideosScreen(
                videos = uiState.videos,
                playbackState = playbackState,
                isExpandedScreen = isExpandedScreen,
                onPickVideos = onPickVideos,
                onPickVideoFiles = onPickVideoFiles,
                onPlayItem = onPlayItem,
                onToggleFavorite = onToggleFavorite,
                onRequestAddToPlaylist = onRequestAddToPlaylist,
                onRemoveItem = onRemoveItem
            )
        } else {
            AudioScreen(
                audioTracks = uiState.audioTracks,
                playbackState = playbackState,
                compactMode = uiState.preferences.listDensity == ListDensity.COMPACT,
                onPickAudio = onPickAudio,
                onPlayAll = onPlayAllAudio,
                onPlayItem = onPlayItem,
                onToggleFavorite = onToggleFavorite,
                onRequestAddToPlaylist = onRequestAddToPlaylist,
                onRemoveItem = onRemoveItem
            )
        }
    }
}
