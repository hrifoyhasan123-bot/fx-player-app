package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.MediaItemEntity
import com.example.data.repository.MediaRepository
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackUiState(
    val isConnected: Boolean = false,
    val currentItem: MediaItemEntity? = null,
    val queue: List<MediaItemEntity> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val playbackState: Int = Player.STATE_IDLE,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val isMuted: Boolean = false,
    val sleepTimerRemainingSeconds: Long? = null,
    val errorMessage: String? = null
)

class PlaybackControllerManager(
    private val context: Context,
    private val mediaRepository: MediaRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val _playerFlow = MutableStateFlow<Player?>(null)
    val playerFlow: StateFlow<Player?> = _playerFlow.asStateFlow()

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var queueLookup: Map<String, MediaItemEntity> = emptyMap()
    private var lastSavedPositionAtMs = 0L
    private var pendingPlayRequest: PendingPlayRequest? = null
    private var pendingPlaybackSpeed: Float? = null

    private data class PendingPlayRequest(
        val items: List<MediaItemEntity>,
        val startIndex: Int,
        val resumeFromSavedPosition: Boolean
    )

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            _uiState.update {
                it.copy(
                    errorMessage = "মিডিয়া ফাইলটি চালানো যায়নি (${error.errorCodeName})"
                )
            }
        }
    }

    fun initialize() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    _playerFlow.value = controller
                    _uiState.update { it.copy(isConnected = true) }
                    pendingPlaybackSpeed?.let { speed ->
                        controller.playbackParameters = PlaybackParameters(speed)
                        pendingPlaybackSpeed = null
                    }
                    val pending = pendingPlayRequest
                    if (pending != null) {
                        pendingPlayRequest = null
                        playMedia(
                            items = pending.items,
                            startIndex = pending.startIndex,
                            resumeFromSavedPosition = pending.resumeFromSavedPosition
                        )
                    } else {
                        syncFromPlayer(controller)
                    }
                    startPositionTicker()
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playMedia(
        items: List<MediaItemEntity>,
        startIndex: Int,
        resumeFromSavedPosition: Boolean = true
    ) {
        if (items.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, items.lastIndex)
        val controller = mediaController ?: run {
            pendingPlayRequest = PendingPlayRequest(items, safeIndex, resumeFromSavedPosition)
            _uiState.update {
                it.copy(
                    queue = items,
                    currentIndex = safeIndex,
                    currentItem = items[safeIndex],
                    errorMessage = null
                )
            }
            initialize()
            return
        }

        queueLookup = items.associateBy { it.uriString }
        val mediaItems = items.map { it.toMedia3Item() }
        val targetItem = items[safeIndex]
        val isLongMedia = targetItem.mediaType == com.example.data.model.MediaType.VIDEO ||
            targetItem.durationMs > 600_000L
        val startPos = if (resumeFromSavedPosition &&
            isLongMedia &&
            targetItem.lastPositionMs > 2_000L &&
            (targetItem.durationMs <= 0L || targetItem.lastPositionMs < targetItem.durationMs - 3_000L)
        ) {
            targetItem.lastPositionMs
        } else {
            0L
        }

        controller.setMediaItems(mediaItems, safeIndex, startPos)
        controller.prepare()
        controller.play()

        _uiState.update {
            it.copy(
                queue = items,
                currentIndex = safeIndex,
                currentItem = targetItem,
                errorMessage = null
            )
        }
        scope.launch {
            mediaRepository.updatePlaybackProgress(targetItem.uriString, startPos)
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.playbackState == Player.STATE_ENDED) {
            controller.seekTo(0L)
            controller.play()
        } else if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun pausePlayback() {
        mediaController?.pause()
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        syncFromPlayer(controller)
    }

    fun seekBy(deltaMs: Long) {
        val controller = mediaController ?: return
        val duration = controller.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        val target = (controller.currentPosition + deltaMs).coerceIn(0L, duration)
        controller.seekTo(target)
        syncFromPlayer(controller)
    }

    fun seekToNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        }
    }

    fun seekToPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 4_000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekTo(index, 0L)
            controller.play()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val controller = mediaController
        if (controller == null) {
            pendingPlaybackSpeed = speed
            _uiState.update { it.copy(playbackSpeed = speed) }
            return
        }
        controller.playbackParameters = PlaybackParameters(speed)
        _uiState.update { it.copy(playbackSpeed = speed) }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun toggleMute() {
        val controller = mediaController ?: return
        val currentlyMuted = controller.volume == 0f
        controller.volume = if (currentlyMuted) 1f else 0f
        _uiState.update { it.copy(isMuted = !currentlyMuted) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingSeconds = null) }
            return
        }
        val totalSeconds = minutes * 60L
        _uiState.update { it.copy(sleepTimerRemainingSeconds = totalSeconds) }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining--
                _uiState.update { it.copy(sleepTimerRemainingSeconds = remaining) }
            }
            if (isActive && remaining == 0L) {
                mediaController?.pause()
                _uiState.update { it.copy(sleepTimerRemainingSeconds = null) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun updateCachedItemMetadata(updated: MediaItemEntity) {
        queueLookup = queueLookup + (updated.uriString to updated)
        _uiState.update { state ->
            val updatedQueue = state.queue.map {
                if (it.uriString == updated.uriString) updated else it
            }
            val updatedCurrent = if (state.currentItem?.uriString == updated.uriString) {
                updated
            } else {
                state.currentItem
            }
            state.copy(queue = updatedQueue, currentItem = updatedCurrent)
        }
    }

    private fun syncFromPlayer(player: Player) {
        val mediaId = player.currentMediaItem?.mediaId
        val matchedItem = mediaId?.let { queueLookup[it] } ?: _uiState.value.currentItem
        val duration = player.duration.takeIf { it > 0L } ?: matchedItem?.durationMs ?: 0L

        _uiState.update { state ->
            state.copy(
                currentItem = matchedItem,
                currentIndex = player.currentMediaItemIndex,
                isPlaying = player.isPlaying,
                playbackState = player.playbackState,
                currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                playbackSpeed = player.playbackParameters.speed,
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode,
                isMuted = player.volume == 0f
            )
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L }
                        ?: _uiState.value.currentItem?.durationMs ?: 0L
                    _uiState.update {
                        it.copy(
                            currentPositionMs = pos,
                            durationMs = dur,
                            isPlaying = controller.isPlaying
                        )
                    }
                    val now = System.currentTimeMillis()
                    val currentId = controller.currentMediaItem?.mediaId
                    if (controller.isPlaying && currentId != null && now - lastSavedPositionAtMs >= 3_000L) {
                        lastSavedPositionAtMs = now
                        mediaRepository.updatePlaybackProgress(currentId, pos)
                    }
                }
                delay(400L)
            }
        }
    }

    private fun MediaItemEntity.toMedia3Item(): MediaItem {
        val artworkUri = thumbnailPath?.let { path ->
            val file = File(path)
            if (file.exists()) Uri.fromFile(file) else null
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist ?: subtitle)
            .setAlbumTitle(album)
            .apply { if (artworkUri != null) setArtworkUri(artworkUri) }
            .build()

        return MediaItem.Builder()
            .setMediaId(uriString)
            .setUri(Uri.parse(uriString))
            .setMimeType(mimeType)
            .setMediaMetadata(metadata)
            .build()
    }

    fun release() {
        positionTickerJob?.cancel()
        sleepTimerJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
