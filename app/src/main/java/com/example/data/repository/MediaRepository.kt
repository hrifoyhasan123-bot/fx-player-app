package com.example.data.repository

import android.net.Uri
import com.example.data.importer.LocalMediaImporter
import com.example.data.local.MediaDao
import com.example.data.local.MediaItemEntity
import com.example.data.local.PlaylistDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistMediaCrossRef
import com.example.data.local.PlaylistWithMedia
import kotlinx.coroutines.flow.Flow
import java.io.File

class MediaRepository(
    private val mediaDao: MediaDao,
    private val playlistDao: PlaylistDao,
    private val importer: LocalMediaImporter
) {
    val allMedia: Flow<List<MediaItemEntity>> = mediaDao.observeAllMedia()
    val videos: Flow<List<MediaItemEntity>> = mediaDao.observeVideos()
    val audioTracks: Flow<List<MediaItemEntity>> = mediaDao.observeAudio()
    val favorites: Flow<List<MediaItemEntity>> = mediaDao.observeFavorites()
    val recentlyPlayed: Flow<List<MediaItemEntity>> = mediaDao.observeRecentlyPlayed()
    val playlists: Flow<List<PlaylistWithMedia>> = playlistDao.observePlaylistsWithMedia()

    suspend fun importUris(uris: List<Uri>): List<MediaItemEntity> {
        if (uris.isEmpty()) return emptyList()
        val extracted = importer.extractMediaItems(uris)
        if (extracted.isNotEmpty()) {
            mediaDao.insertAllIgnore(extracted)
        }
        return extracted
    }

    suspend fun importSingleExternalUri(uri: Uri): MediaItemEntity? {
        val existing = mediaDao.getByUri(uri.toString())
        if (existing != null) return existing
        val extracted = importer.extractMediaItems(listOf(uri))
        if (extracted.isNotEmpty()) {
            mediaDao.insertAllIgnore(extracted)
        }
        return extracted.firstOrNull()
    }

    suspend fun importFolderTree(treeUri: Uri): Int {
        val extracted = importer.scanFolderTree(treeUri)
        if (extracted.isNotEmpty()) {
            mediaDao.insertAllIgnore(extracted)
        }
        return extracted.size
    }

    suspend fun toggleFavorite(uriString: String, currentFavorite: Boolean) {
        mediaDao.updateFavorite(uriString, !currentFavorite)
    }

    suspend fun updatePlaybackProgress(uriString: String, positionMs: Long) {
        mediaDao.updatePlaybackProgress(
            uriString = uriString,
            positionMs = positionMs,
            playedAt = System.currentTimeMillis()
        )
    }

    suspend fun removeMediaItem(item: MediaItemEntity) {
        mediaDao.deleteByUri(item.uriString)
        item.thumbnailPath?.let { path ->
            runCatching { File(path).delete() }
        }
    }

    suspend fun createPlaylist(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return playlistDao.insertPlaylist(PlaylistEntity(name = trimmed))
    }

    suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addMediaToPlaylist(playlistId: Long, uriString: String) {
        playlistDao.addMediaToPlaylist(
            PlaylistMediaCrossRef(playlistId = playlistId, uriString = uriString)
        )
    }

    suspend fun removeMediaFromPlaylist(playlistId: Long, uriString: String) {
        playlistDao.removeMediaFromPlaylist(playlistId, uriString)
    }
}
