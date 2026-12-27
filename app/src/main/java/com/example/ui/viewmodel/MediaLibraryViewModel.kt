package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MediaItemEntity
import com.example.data.local.PlaylistWithMedia
import com.example.data.model.MediaType
import com.example.data.model.SortOrder
import com.example.data.preferences.AudioArtworkStyle
import com.example.data.preferences.EqPreset
import com.example.data.preferences.FontPreset
import com.example.data.preferences.ListDensity
import com.example.data.preferences.StudioThemePreset
import com.example.data.preferences.SurfaceStyle
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MediaRepository
import com.example.playback.PlaybackControllerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryFilter {
    ALL,
    VIDEO,
    AUDIO,
    FAVORITES
}

data class MediaLibraryUiState(
    val allMedia: List<MediaItemEntity> = emptyList(),
    val filteredAllMedia: List<MediaItemEntity> = emptyList(),
    val videos: List<MediaItemEntity> = emptyList(),
    val audioTracks: List<MediaItemEntity> = emptyList(),
    val favorites: List<MediaItemEntity> = emptyList(),
    val recentlyPlayed: List<MediaItemEntity> = emptyList(),
    val playlists: List<PlaylistWithMedia> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: LibraryFilter = LibraryFilter.ALL,
    val preferences: UserPreferences = UserPreferences(),
    val isImporting: Boolean = false,
    val statusMessage: String? = null
)

class MediaLibraryViewModel(
    private val mediaRepository: MediaRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val playbackManager: PlaybackControllerManager
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val activeFilter = MutableStateFlow(LibraryFilter.ALL)
    private val isImporting = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    private val mediaFlows = combine(
        mediaRepository.allMedia,
        mediaRepository.videos,
        mediaRepository.audioTracks,
        mediaRepository.favorites,
        mediaRepository.recentlyPlayed
    ) { all, videos, audio, favs, recent ->
        MediaCollections(all, videos, audio, favs, recent)
    }

    val uiState: StateFlow<MediaLibraryUiState> = combine(
        mediaFlows,
        mediaRepository.playlists,
        searchQuery,
        activeFilter,
        preferencesRepository.preferencesFlow,
        isImporting,
        statusMessage
    ) { values ->
        val collections = values[0] as MediaCollections
        @Suppress("UNCHECKED_CAST")
        val playlists = values[1] as List<PlaylistWithMedia>
        val query = values[2] as String
        val filter = values[3] as LibraryFilter
        val prefs = values[4] as UserPreferences
        val importing = values[5] as Boolean
        val message = values[6] as String?

        val sortedVideos = sortItems(filterByQuery(collections.videos, query), prefs.sortOrder)
        val sortedAudio = sortItems(filterByQuery(collections.audio, query), prefs.sortOrder)
        val baseAll = when (filter) {
            LibraryFilter.ALL -> collections.all
            LibraryFilter.VIDEO -> collections.videos
            LibraryFilter.AUDIO -> collections.audio
            LibraryFilter.FAVORITES -> collections.favorites
        }
        val filteredAll = sortItems(filterByQuery(baseAll, query), prefs.sortOrder)

        MediaLibraryUiState(
            allMedia = collections.all,
            filteredAllMedia = filteredAll,
            videos = sortedVideos,
            audioTracks = sortedAudio,
            favorites = collections.favorites,
            recentlyPlayed = collections.recent,
            playlists = playlists,
            searchQuery = query,
            activeFilter = filter,
            preferences = prefs,
            isImporting = importing,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MediaLibraryUiState()
    )

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setFilter(filter: LibraryFilter) {
        activeFilter.value = filter
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { preferencesRepository.setSortOrder(order) }
    }

    fun toggleLightDarkShortcut() {
        viewModelScope.launch {
            val current = uiState.value.preferences.themePreset
            val next = if (current.isLight) {
                StudioThemePreset.OBSIDIAN_GOLD
            } else {
                StudioThemePreset.MINIMAL_DAYLIGHT
            }
            preferencesRepository.setThemePreset(next)
        }
    }

    fun setThemePreset(preset: StudioThemePreset) {
        viewModelScope.launch { preferencesRepository.setThemePreset(preset) }
    }

    fun setUseCustomAccentColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseCustomAccentColor(enabled) }
    }

    fun setCustomAccentHue(hue: Float) {
        viewModelScope.launch { preferencesRepository.setCustomAccentHue(hue) }
    }

    fun setDynamicTrackAccentTint(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicTrackAccentTint(enabled) }
    }

    fun setSurfaceStyle(style: SurfaceStyle) {
        viewModelScope.launch { preferencesRepository.setSurfaceStyle(style) }
    }

    fun setCardCornerRadiusDp(dp: Int) {
        viewModelScope.launch { preferencesRepository.setCardCornerRadiusDp(dp) }
    }

    fun setCardOpacityPercent(percent: Int) {
        viewModelScope.launch { preferencesRepository.setCardOpacityPercent(percent) }
    }

    fun setFontPreset(preset: FontPreset) {
        viewModelScope.launch { preferencesRepository.setFontPreset(preset) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { preferencesRepository.setTextScale(scale) }
    }

    fun setShowFormatBadges(show: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowFormatBadges(show) }
    }

    fun setListDensity(density: ListDensity) {
        viewModelScope.launch { preferencesRepository.setListDensity(density) }
    }

    fun setShowHeroBanner(show: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowHeroBanner(show) }
    }

    fun setCustomBannerTagline(tagline: String) {
        viewModelScope.launch { preferencesRepository.setCustomBannerTagline(tagline) }
    }

    fun setDefaultPlaybackSpeed(speed: Float) {
        viewModelScope.launch {
            preferencesRepository.setPlaybackSpeed(speed)
            playbackManager.setPlaybackSpeed(speed)
        }
    }

    fun setSeekIntervalSeconds(seconds: Int) {
        viewModelScope.launch { preferencesRepository.setSeekIntervalSeconds(seconds) }
    }

    fun setControlsAutoHideSeconds(seconds: Int) {
        viewModelScope.launch { preferencesRepository.setControlsAutoHideSeconds(seconds) }
    }

    fun setDefaultVideoZoomCrop(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDefaultVideoZoomCrop(enabled) }
    }

    fun setBackgroundAudioForVideo(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setBackgroundAudioForVideo(enabled) }
    }

    fun setAudioArtworkStyle(style: AudioArtworkStyle) {
        viewModelScope.launch { preferencesRepository.setAudioArtworkStyle(style) }
    }

    fun setEnableVisualizerAnimation(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setEnableVisualizerAnimation(enabled) }
    }

    fun setEqPreset(preset: EqPreset) {
        viewModelScope.launch { preferencesRepository.setEqPreset(preset) }
    }

    fun setEqBandDb(bandIndex: Int, db: Int) {
        viewModelScope.launch { preferencesRepository.setEqBandDb(bandIndex, db) }
    }

    fun setBassBoostStrength(strength: Int) {
        viewModelScope.launch { preferencesRepository.setBassBoostStrength(strength) }
    }

    fun resetAllCustomization() {
        viewModelScope.launch {
            preferencesRepository.resetAll()
            playbackManager.setPlaybackSpeed(1.0f)
            statusMessage.value = "সব কাস্টমাইজেশন ডিফল্টে রিসেট করা হয়েছে"
        }
    }

    fun importMediaUris(uris: List<Uri>, onFirstVideoReady: ((MediaItemEntity) -> Unit)? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isImporting.value = true
            val added = mediaRepository.importUris(uris)
            isImporting.value = false
            statusMessage.value = if (added.isNotEmpty()) {
                "${added.size}টি মিডিয়া ফাইল লাইব্রেরিতে যোগ হয়েছে"
            } else {
                "কোনো সমর্থিত ভিডিও বা অডিও ফাইল পাওয়া যায়নি"
            }
            if (added.size == 1 && added.first().mediaType == MediaType.VIDEO) {
                onFirstVideoReady?.invoke(added.first())
            }
        }
    }

    fun importFolder(treeUri: Uri) {
        viewModelScope.launch {
            isImporting.value = true
            val count = mediaRepository.importFolderTree(treeUri)
            isImporting.value = false
            statusMessage.value = if (count > 0) {
                "ফোল্ডার থেকে ${count}টি ফাইল যোগ হয়েছে"
            } else {
                "এই ফোল্ডারে কোনো ভিডিও বা অডিও পাওয়া যায়নি"
            }
        }
    }

    fun handleExternalMediaUri(uri: Uri, onLoaded: (MediaItemEntity) -> Unit) {
        viewModelScope.launch {
            isImporting.value = true
            val item = mediaRepository.importSingleExternalUri(uri)
            isImporting.value = false
            if (item != null) {
                val queue = if (item.mediaType == MediaType.AUDIO) {
                    listOf(item) + uiState.value.audioTracks.filter { it.uriString != item.uriString }
                } else {
                    listOf(item) + uiState.value.videos.filter { it.uriString != item.uriString }
                }
                playbackManager.playMedia(queue, 0, resumeFromSavedPosition = true)
                onLoaded(item)
            } else {
                statusMessage.value = "ফাইলটি প্লে করা যায়নি"
            }
        }
    }

    fun playItem(item: MediaItemEntity, queue: List<MediaItemEntity>) {
        val list = if (item.mediaType == MediaType.AUDIO) {
            val allAudio = uiState.value.audioTracks
            val isDedicatedAudioQueue = queue.size > 1 && queue.all { it.mediaType == MediaType.AUDIO }
            when {
                isDedicatedAudioQueue -> queue
                allAudio.isNotEmpty() -> {
                    if (allAudio.any { it.uriString == item.uriString }) {
                        allAudio
                    } else {
                        listOf(item) + allAudio
                    }
                }
                else -> queue.ifEmpty { listOf(item) }
            }
        } else {
            queue.ifEmpty { listOf(item) }
        }
        val index = list.indexOfFirst { it.uriString == item.uriString }.coerceAtLeast(0)
        playbackManager.playMedia(list, index, resumeFromSavedPosition = true)
        playbackManager.setPlaybackSpeed(uiState.value.preferences.defaultPlaybackSpeed)
    }

    fun playAll(items: List<MediaItemEntity>, shuffled: Boolean = false) {
        if (items.isEmpty()) return
        val queue = if (shuffled) items.shuffled() else items
        playbackManager.playMedia(queue, 0, resumeFromSavedPosition = false)
        playbackManager.setPlaybackSpeed(uiState.value.preferences.defaultPlaybackSpeed)
    }

    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch {
            val nextFav = !item.isFavorite
            mediaRepository.toggleFavorite(item.uriString, item.isFavorite)
            playbackManager.updateCachedItemMetadata(item.copy(isFavorite = nextFav))
        }
    }

    fun removeFromLibrary(item: MediaItemEntity) {
        viewModelScope.launch {
            mediaRepository.removeMediaItem(item)
            statusMessage.value = "\"${item.title}\" লাইব্রেরি থেকে সরানো হয়েছে"
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            val id = mediaRepository.createPlaylist(name)
            if (id > 0L) {
                statusMessage.value = "\"$name\" প্লেলিস্ট তৈরি হয়েছে"
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            mediaRepository.deletePlaylist(playlistId)
            statusMessage.value = "প্লেলিস্ট মুছে ফেলা হয়েছে"
        }
    }

    fun addMediaToPlaylist(playlistId: Long, uriString: String) {
        viewModelScope.launch {
            mediaRepository.addMediaToPlaylist(playlistId, uriString)
            statusMessage.value = "প্লেলিস্টে যোগ করা হয়েছে"
        }
    }

    fun removeMediaFromPlaylist(playlistId: Long, uriString: String) {
        viewModelScope.launch {
            mediaRepository.removeMediaFromPlaylist(playlistId, uriString)
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    private fun filterByQuery(items: List<MediaItemEntity>, query: String): List<MediaItemEntity> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return items
        return items.filter { item ->
            item.title.contains(trimmed, ignoreCase = true) ||
                item.subtitle.contains(trimmed, ignoreCase = true) ||
                (item.artist?.contains(trimmed, ignoreCase = true) == true) ||
                (item.album?.contains(trimmed, ignoreCase = true) == true)
        }
    }

    private fun sortItems(items: List<MediaItemEntity>, sortOrder: SortOrder): List<MediaItemEntity> {
        return when (sortOrder) {
            SortOrder.RECENT_ADDED -> items.sortedByDescending { it.addedAt }
            SortOrder.TITLE_ASC -> items.sortedBy { it.title.lowercase() }
            SortOrder.DURATION_DESC -> items.sortedByDescending { it.durationMs }
        }
    }

    private data class MediaCollections(
        val all: List<MediaItemEntity>,
        val videos: List<MediaItemEntity>,
        val audio: List<MediaItemEntity>,
        val favorites: List<MediaItemEntity>,
        val recent: List<MediaItemEntity>
    )

    class Factory(
        private val mediaRepository: MediaRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val playbackManager: PlaybackControllerManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MediaLibraryViewModel(mediaRepository, preferencesRepository, playbackManager) as T
        }
    }
}
