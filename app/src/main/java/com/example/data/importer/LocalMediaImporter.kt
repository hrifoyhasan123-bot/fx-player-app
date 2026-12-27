package com.example.data.importer

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.data.local.MediaItemEntity
import com.example.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class LocalMediaImporter(private val context: Context) {

    private val contentResolver: ContentResolver = context.contentResolver
    private val thumbnailsDir: File by lazy {
        File(context.filesDir, "thumbnails").apply { mkdirs() }
    }

    private val videoExtensions = setOf("mp4", "mkv", "webm", "mov", "avi", "m4v", "3gp", "ts")
    private val audioExtensions = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma", "amr")

    suspend fun extractMediaItems(uris: List<Uri>): List<MediaItemEntity> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri ->
            takePersistablePermissionQuietly(uri)
            extractSingleMedia(uri)
        }
    }

    suspend fun scanFolderTree(treeUri: Uri): List<MediaItemEntity> = withContext(Dispatchers.IO) {
        takePersistablePermissionQuietly(treeUri)
        val collectedUris = mutableListOf<Uri>()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        collectMediaUrisRecursively(
            treeUri = treeUri,
            parentDocumentId = rootDocId,
            depth = 0,
            maxDepth = 5,
            out = collectedUris
        )
        collectedUris.mapNotNull { extractSingleMedia(it) }
    }

    private fun takePersistablePermissionQuietly(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Photo Picker or temporary ACTION_VIEW grants may be ephemeral on some OS builds
        } catch (_: IllegalArgumentException) {
            // Non-persistable URI
        }
    }

    private fun collectMediaUrisRecursively(
        treeUri: Uri,
        parentDocumentId: String,
        depth: Int,
        maxDepth: Int,
        out: MutableList<Uri>
    ) {
        if (depth > maxDepth) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        runCatching {
            contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "" else ""

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        collectMediaUrisRecursively(treeUri, docId, depth + 1, maxDepth, out)
                    } else if (isSupportedMedia(mime, name)) {
                        out.add(DocumentsContract.buildDocumentUriUsingTree(treeUri, docId))
                    }
                }
            }
        }
    }

    private fun isSupportedMedia(mime: String, displayName: String): Boolean {
        if (mime.startsWith("video/") || mime.startsWith("audio/")) return true
        val ext = displayName.substringAfterLast('.', "").lowercase()
        return ext in videoExtensions || ext in audioExtensions
    }

    private fun extractSingleMedia(uri: Uri): MediaItemEntity? {
        val (rawDisplayName, sizeBytes) = queryDisplayNameAndSize(uri)
        val detectedMime = contentResolver.getType(uri).orEmpty()
        val ext = rawDisplayName.substringAfterLast('.', "").lowercase()

        val mediaType = when {
            detectedMime.startsWith("video/") -> MediaType.VIDEO
            detectedMime.startsWith("audio/") -> MediaType.AUDIO
            ext in videoExtensions -> MediaType.VIDEO
            ext in audioExtensions -> MediaType.AUDIO
            else -> return null
        }

        val mimeType = detectedMime.ifBlank {
            if (mediaType == MediaType.VIDEO) "video/*" else "audio/*"
        }

        val retriever = MediaMetadataRetriever()
        var durationMs = 0L
        var metaTitle: String? = null
        var artist: String? = null
        var album: String? = null
        var width = 0
        var height = 0
        var thumbnailPath: String? = null

        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotEmpty() }
            artist = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST))
                ?.trim()?.takeIf { it.isNotEmpty() }
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim()?.takeIf { it.isNotEmpty() }

            if (mediaType == MediaType.VIDEO) {
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
                thumbnailPath = extractAndSaveVideoThumbnail(uri, retriever, durationMs)
            } else {
                thumbnailPath = extractAndSaveAudioArtwork(uri, retriever)
            }
        } catch (_: Exception) {
            // Fallback gracefully to file display name if retriever cannot inspect metadata
        } finally {
            runCatching { retriever.release() }
        }

        val cleanFileName = rawDisplayName.substringBeforeLast('.').ifBlank { rawDisplayName }
        val finalTitle = metaTitle ?: cleanFileName.ifBlank {
            if (mediaType == MediaType.VIDEO) "ভিডিও ফাইল" else "অডিও ট্র্যাক"
        }
        val subtitle = when (mediaType) {
            MediaType.AUDIO -> listOfNotNull(artist, album).joinToString(" • ")
                .ifBlank { "লোকাল অডিও" }
            MediaType.VIDEO -> buildString {
                if (width > 0 && height > 0) append("${width}×${height}")
                if (ext.isNotEmpty()) {
                    if (isNotEmpty()) append(" • ")
                    append(ext.uppercase())
                }
                if (isEmpty()) append("লোকাল ভিডিও")
            }
        }

        return MediaItemEntity(
            uriString = uri.toString(),
            title = finalTitle,
            subtitle = subtitle,
            artist = artist,
            album = album,
            mediaType = mediaType,
            mimeType = mimeType,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            width = width,
            height = height,
            thumbnailPath = thumbnailPath
        )
    }

    private fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: ""
        var size = 0L
        runCatching {
            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) cursor.getString(nameIdx)?.let { name = it }
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    private fun extractAndSaveVideoThumbnail(
        uri: Uri,
        retriever: MediaMetadataRetriever,
        durationMs: Long
    ): String? {
        val targetUs = if (durationMs > 2000L) (durationMs * 250L) else 0L
        val bitmap: Bitmap = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    targetUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    640,
                    360
                )
            } else {
                retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
        } catch (_: Exception) {
            null
        } ?: return null

        return saveBitmapToThumbnails(uri, bitmap)
    }

    private fun extractAndSaveAudioArtwork(
        uri: Uri,
        retriever: MediaMetadataRetriever
    ): String? {
        val artBytes = runCatching { retriever.embeddedPicture }.getOrNull() ?: return null
        val bitmap = BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size) ?: return null
        return saveBitmapToThumbnails(uri, bitmap)
    }

    private fun saveBitmapToThumbnails(uri: Uri, bitmap: Bitmap): String? {
        val file = File(thumbnailsDir, "${sha256Short(uri.toString())}.jpg")
        return try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            bitmap.recycle()
            file.absolutePath
        } catch (_: Exception) {
            bitmap.recycle()
            null
        }
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
