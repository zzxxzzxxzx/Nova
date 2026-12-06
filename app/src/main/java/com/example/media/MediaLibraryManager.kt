package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.util.LruCache
import com.example.data.db.BrowserDataRepository
import com.example.data.db.DownloadCategory
import com.example.data.db.DownloadEntity
import com.example.downloads.DownloadFileResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MediaItem(
    val id: Long,
    val fileName: String,
    val filePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val formattedSize: String,
    val category: DownloadCategory,
    val createdAt: Long,
    val formattedDate: String,
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Long = 0L,
    val formattedDuration: String = "",
    val sha256: String? = null
)

class MediaLibraryManager(
    private val context: Context,
    private val repository: BrowserDataRepository
) {
    private val thumbnailCache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    suspend fun loadMediaItems(downloads: List<DownloadEntity>): List<MediaItem> = withContext(Dispatchers.IO) {
        val completed = downloads.filter { it.status == "COMPLETED" && it.filePath.isNotBlank() }
        completed.map { entity ->
            val cat = runCatching { DownloadCategory.valueOf(entity.category) }.getOrDefault(
                DownloadFileResolver.categorizeFile(entity.fileName, entity.mimeType)
            )
            val size = if (entity.totalBytes > 0) entity.totalBytes else entity.downloadedBytes
            val dateStr = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()).format(Date(entity.createdAt))

            var width = 0
            var height = 0
            var durationMs = 0L

            val isImage = cat == DownloadCategory.IMAGES || entity.mimeType.startsWith("image/")
            val isVideoOrAudio = cat == DownloadCategory.MEDIA || entity.mimeType.startsWith("video/") || entity.mimeType.startsWith("audio/")

            if (isImage && !entity.filePath.startsWith("content://")) {
                val f = File(entity.filePath)
                if (f.exists()) {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(f.absolutePath, opts)
                    width = opts.outWidth.coerceAtLeast(0)
                    height = opts.outHeight.coerceAtLeast(0)
                }
            } else if (isVideoOrAudio) {
                val retriever = MediaMetadataRetriever()
                try {
                    if (entity.filePath.startsWith("content://")) {
                        retriever.setDataSource(context, Uri.parse(entity.filePath))
                    } else {
                        val f = File(entity.filePath)
                        if (f.exists()) retriever.setDataSource(f.absolutePath)
                    }
                    val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    durationMs = durStr?.toLongOrNull() ?: 0L
                    if (entity.mimeType.startsWith("video/")) {
                        width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                        height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    }
                } catch (_: Throwable) {
                } finally {
                    runCatching { retriever.release() }
                }
            }

            MediaItem(
                id = entity.id,
                fileName = entity.fileName,
                filePath = entity.filePath,
                mimeType = entity.mimeType,
                sizeBytes = size,
                formattedSize = formatFileSize(size),
                category = cat,
                createdAt = entity.createdAt,
                formattedDate = dateStr,
                width = width,
                height = height,
                durationMs = durationMs,
                formattedDuration = formatDuration(durationMs),
                sha256 = entity.sha256
            )
        }
    }

    suspend fun getThumbnail(item: MediaItem): Bitmap? = withContext(Dispatchers.IO) {
        val cached = thumbnailCache.get(item.filePath)
        if (cached != null) return@withContext cached

        val isImage = item.category == DownloadCategory.IMAGES || item.mimeType.startsWith("image/")
        val isVideo = item.mimeType.startsWith("video/")
        val isAudio = item.mimeType.startsWith("audio/")

        val bitmap: Bitmap? = when {
            isImage -> {
                if (!item.filePath.startsWith("content://")) {
                    val f = File(item.filePath)
                    if (f.exists()) {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeFile(f.absolutePath, opts)
                    } else null
                } else {
                    runCatching {
                        context.contentResolver.openInputStream(Uri.parse(item.filePath))?.use { input ->
                            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                            BitmapFactory.decodeStream(input, null, opts)
                        }
                    }.getOrNull()
                }
            }
            isVideo -> {
                val retriever = MediaMetadataRetriever()
                try {
                    if (item.filePath.startsWith("content://")) {
                        retriever.setDataSource(context, Uri.parse(item.filePath))
                    } else {
                        retriever.setDataSource(item.filePath)
                    }
                    retriever.getFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } catch (_: Throwable) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
            isAudio -> {
                val retriever = MediaMetadataRetriever()
                try {
                    if (item.filePath.startsWith("content://")) {
                        retriever.setDataSource(context, Uri.parse(item.filePath))
                    } else {
                        retriever.setDataSource(item.filePath)
                    }
                    val art = retriever.embeddedPicture
                    if (art != null) {
                        BitmapFactory.decodeByteArray(art, 0, art.size)
                    } else null
                } catch (_: Throwable) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
            else -> null
        }

        if (bitmap != null) {
            thumbnailCache.put(item.filePath, bitmap)
        }
        bitmap
    }

    suspend fun renameMediaFile(item: MediaItem, newName: String): Result<MediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val sanitized = DownloadFileResolver.sanitizeFileName(newName).ifBlank { item.fileName }
            var updatedPath = item.filePath

            if (item.filePath.startsWith("content://")) {
                val uri = Uri.parse(item.filePath)
                if (DocumentsContract.isDocumentUri(context, uri)) {
                    val renamedUri = DocumentsContract.renameDocument(context.contentResolver, uri, sanitized)
                    if (renamedUri != null) updatedPath = renamedUri.toString()
                }
            } else {
                val currentFile = File(item.filePath)
                if (currentFile.exists()) {
                    val targetFile = File(currentFile.parentFile, sanitized)
                    if (currentFile.renameTo(targetFile)) {
                        updatedPath = targetFile.absolutePath
                    }
                }
            }

            val existingEntity = repository.getDownloadById(item.id) ?: error("Download record not found")
            val updatedEntity = existingEntity.copy(
                fileName = sanitized,
                filePath = updatedPath
            )
            repository.updateDownload(updatedEntity)
            item.copy(fileName = sanitized, filePath = updatedPath)
        }
    }

    suspend fun deleteMediaFile(item: MediaItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            thumbnailCache.remove(item.filePath)
            if (item.filePath.startsWith("content://")) {
                context.contentResolver.delete(Uri.parse(item.filePath), null, null)
            } else {
                val file = File(item.filePath)
                if (file.exists()) file.delete()
            }
            repository.deleteDownload(item.id)
        }
    }

    companion object {
        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
            return String.format(Locale.US, "%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
        }

        fun formatDuration(ms: Long): String {
            if (ms <= 0L) return ""
            val totalSeconds = ms / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            val hours = minutes / 60
            return if (hours > 0) {
                String.format(Locale.US, "%d:%02d:%02d", hours, minutes % 60, seconds)
            } else {
                String.format(Locale.US, "%d:%02d", minutes, seconds)
            }
        }
    }
}
