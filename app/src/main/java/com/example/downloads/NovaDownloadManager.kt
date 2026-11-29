package com.example.downloads

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.db.BrowserDataRepository
import com.example.data.db.DownloadCategory
import com.example.data.db.DownloadEntity
import com.example.data.db.DownloadStatus
import com.example.security.SafeBrowsingChecker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class NovaDownloadManager(
    private val context: Context,
    private val repository: BrowserDataRepository,
    private val safeBrowsingChecker: SafeBrowsingChecker = SafeBrowsingChecker()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @Volatile
    var wifiOnlyMode: Boolean = false

    @Volatile
    var customTreeUri: String = ""

    @Volatile
    var customFolderLabel: String = "Downloads (Public)"

    init {
        ensureNotificationChannel()
    }

    fun updateStoragePreference(treeUri: String, folderLabel: String) {
        customTreeUri = treeUri.trim()
        customFolderLabel = if (customTreeUri.isBlank()) {
            "Downloads (Public)"
        } else {
            folderLabel.ifBlank { "Custom Folder" }
        }
    }

    fun currentLocationSummary(): String {
        return if (customTreeUri.isBlank()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "Android Public Downloads / NOVA"
            } else {
                getFallbackDownloadsDirectory().absolutePath
            }
        } else {
            "Custom Folder: $customFolderLabel"
        }
    }

    fun hasCustomFolderAccess(): Boolean {
        val uriStr = customTreeUri
        if (uriStr.isBlank()) return true
        val parsed = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return false
        return context.contentResolver.persistedUriPermissions.any {
            it.uri == parsed && it.isWritePermission
        }
    }

    fun getStagingDirectory(): File {
        val dir = File(context.filesDir, "download_staging")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getDownloadsDirectory(): File = getFallbackDownloadsDirectory()

    private fun getFallbackDownloadsDirectory(): File {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val publicDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "NOVA"
            )
            if ((publicDir.exists() || publicDir.mkdirs()) && publicDir.canWrite()) {
                return publicDir
            }
        }
        val appDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "downloads")
        if (!appDir.exists()) appDir.mkdirs()
        return appDir
    }

    fun calculateStorageUsageBytes(records: List<DownloadEntity> = emptyList()): Long {
        val stagingBytes = getStagingDirectory().listFiles()
            ?.filter { it.isFile }
            ?.sumOf { it.length() } ?: 0L

        if (records.isNotEmpty()) {
            val recordedCompleted = records
                .filter { it.status == DownloadStatus.COMPLETED.name }
                .sumOf { entity ->
                    if (entity.filePath.startsWith("content://")) {
                        entity.downloadedBytes.coerceAtLeast(entity.totalBytes.coerceAtLeast(0L))
                    } else {
                        val f = File(entity.filePath)
                        if (f.exists()) f.length() else 0L
                    }
                }
            return recordedCompleted + stagingBytes
        }

        val localDirBytes = getFallbackDownloadsDirectory().listFiles()
            ?.filter { it.isFile }
            ?.sumOf { it.length() } ?: 0L
        return localDirBytes + stagingBytes
    }

    fun categorizeFile(fileName: String, mimeType: String?): DownloadCategory =
        DownloadFileResolver.categorizeFile(fileName, mimeType)

    fun isOnUnmeteredWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    fun enqueueDownload(
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null,
        contentLength: Long = -1L
    ) {
        val resolvedMeta = DownloadFileResolver.resolveMetadata(
            url = url,
            contentDisposition = contentDisposition,
            mimeType = mimeType
        )
        val initialName = resolvedMeta.fileName
        val resolvedMime = resolvedMeta.mimeType
        val category = resolvedMeta.category
        val warning = safeBrowsingChecker.assessDownloadSafety(initialName, url, resolvedMime)

        scope.launch {
            val shouldPauseForWifi = wifiOnlyMode && !isOnUnmeteredWifi()
            val stagingFile = resolveUniqueFile(getStagingDirectory(), "${System.currentTimeMillis()}_$initialName.part")
            val id = repository.insertDownload(
                DownloadEntity(
                    fileName = initialName,
                    url = url,
                    mimeType = resolvedMime,
                    totalBytes = contentLength,
                    downloadedBytes = 0L,
                    status = if (shouldPauseForWifi) DownloadStatus.PAUSED.name else DownloadStatus.PENDING.name,
                    filePath = stagingFile.absolutePath,
                    errorMessage = if (shouldPauseForWifi) "Waiting for Wi-Fi connection" else null,
                    category = category.name,
                    supportsResume = false,
                    safetyWarning = warning
                )
            )
            if (!shouldPauseForWifi) {
                startOrResume(id, userAgent)
            }
        }
    }

    fun pauseDownload(downloadId: Long) {
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        scope.launch {
            val existing = repository.getDownloadById(downloadId) ?: return@launch
            if (existing.status == DownloadStatus.RUNNING.name || existing.status == DownloadStatus.PENDING.name) {
                val updated = existing.copy(status = DownloadStatus.PAUSED.name)
                repository.updateDownload(updated)
                updateNotification(updated, ongoing = false)
            }
        }
    }

    fun resumeDownload(downloadId: Long) {
        if (wifiOnlyMode && !isOnUnmeteredWifi()) {
            scope.launch {
                val existing = repository.getDownloadById(downloadId) ?: return@launch
                repository.updateDownload(
                    existing.copy(
                        status = DownloadStatus.PAUSED.name,
                        errorMessage = "Waiting for Wi-Fi connection"
                    )
                )
            }
            return
        }
        startOrResume(downloadId, userAgent = null)
    }

    fun cancelDownload(downloadId: Long) {
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        scope.launch {
            val existing = repository.getDownloadById(downloadId) ?: return@launch
            if (!existing.filePath.startsWith("content://")) {
                runCatching { File(existing.filePath).delete() }
            }
            repository.updateDownload(existing.copy(status = DownloadStatus.CANCELLED.name))
            notificationManager.cancel(NOTIF_BASE_ID + downloadId.toInt())
        }
    }

    private fun startOrResume(downloadId: Long, userAgent: String?) {
        activeJobs[downloadId]?.cancel()
        val job = scope.launch(start = CoroutineStart.LAZY) {
            val entity = repository.getDownloadById(downloadId) ?: return@launch
            val stagingFile = if (entity.filePath.startsWith("content://") || entity.filePath.isBlank()) {
                resolveUniqueFile(getStagingDirectory(), "${entity.id}_${sanitizeFileName(entity.fileName)}.part")
            } else {
                File(entity.filePath).also { it.parentFile?.mkdirs() }
            }

            var existingBytes = if (stagingFile.exists() && entity.supportsResume) stagingFile.length() else 0L

            var current = entity.copy(
                status = DownloadStatus.RUNNING.name,
                downloadedBytes = existingBytes,
                filePath = stagingFile.absolutePath,
                errorMessage = null
            )
            repository.updateDownload(current)
            updateNotification(current, ongoing = true)

            try {
                if (entity.url.startsWith("data:", ignoreCase = true)) {
                    saveDataUriDownload(current, stagingFile)
                    return@launch
                }
                if (!entity.url.startsWith("http://", ignoreCase = true) &&
                    !entity.url.startsWith("https://", ignoreCase = true)
                ) {
                    val failed = current.copy(
                        status = DownloadStatus.FAILED.name,
                        errorMessage = "Unsupported download URL scheme"
                    )
                    repository.updateDownload(failed)
                    updateNotification(failed, ongoing = false)
                    return@launch
                }

                fun executeDownloadCall(rangeOffset: Long): okhttp3.Response {
                    val requestBuilder = Request.Builder().url(entity.url)
                    if (!userAgent.isNullOrBlank()) {
                        requestBuilder.header("User-Agent", userAgent)
                    }
                    if (rangeOffset > 0L) {
                        requestBuilder.header("Range", "bytes=$rangeOffset-")
                    }
                    return client.newCall(requestBuilder.build()).execute()
                }

                var response = executeDownloadCall(existingBytes)
                if (response.code == 416 && existingBytes > 0L) {
                    response.close()
                    existingBytes = 0L
                    runCatching { stagingFile.delete() }
                    response = executeDownloadCall(0L)
                }

                response.use { res ->
                    if (!res.isSuccessful && res.code != 206) {
                        val failed = current.copy(
                            status = DownloadStatus.FAILED.name,
                            errorMessage = "HTTP ${res.code}"
                        )
                        repository.updateDownload(failed)
                        updateNotification(failed, ongoing = false)
                        return@launch
                    }

                    val serverSupportsRanges = res.code == 206 ||
                        res.header("Accept-Ranges").orEmpty().contains("bytes", ignoreCase = true)

                    val isPartial = res.code == 206
                    val appendMode = isPartial && existingBytes > 0L
                    val body = res.body ?: throw IllegalStateException("Empty response body")
                    val contentLen = body.contentLength()
                    val totalSize = when {
                        appendMode && contentLen > 0 -> existingBytes + contentLen
                        contentLen > 0 -> contentLen
                        else -> current.totalBytes
                    }

                    // Re-resolve filename and MIME from final redirected URL and response headers
                    val finalUrl = res.request.url.toString()
                    val respDisposition = res.header("Content-Disposition")
                    val respContentType = res.header("Content-Type") ?: body.contentType()?.toString()
                    if (!appendMode) {
                        val headerResolved = DownloadFileResolver.resolveMetadata(
                            url = finalUrl,
                            contentDisposition = respDisposition,
                            mimeType = if (!respContentType.isNullOrBlank()) respContentType else current.mimeType
                        )
                        val preferHeaderName = !respDisposition.isNullOrBlank() ||
                            current.fileName.endsWith(".bin", ignoreCase = true) ||
                            DownloadFileResolver.extractExtension(current.fileName).isEmpty() ||
                            (DownloadFileResolver.extractExtension(headerResolved.fileName) != "bin" &&
                                DownloadFileResolver.extractExtension(current.fileName) == "bin")
                        val updatedName = if (preferHeaderName) headerResolved.fileName else current.fileName
                        val updatedMime = DownloadFileResolver.mimeTypeForFileName(updatedName, headerResolved.mimeType)
                        val updatedCat = categorizeFile(updatedName, updatedMime)
                        val updatedWarn = safeBrowsingChecker.assessDownloadSafety(updatedName, finalUrl, updatedMime)
                        current = current.copy(
                            fileName = updatedName,
                            mimeType = updatedMime,
                            category = updatedCat.name,
                            safetyWarning = updatedWarn,
                            totalBytes = totalSize,
                            downloadedBytes = 0L,
                            supportsResume = serverSupportsRanges
                        )
                    } else {
                        current = current.copy(
                            totalBytes = totalSize,
                            downloadedBytes = existingBytes,
                            supportsResume = serverSupportsRanges
                        )
                    }
                    repository.updateDownload(current)

                    body.byteStream().use { input ->
                        FileOutputStream(stagingFile, appendMode).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var bytesWritten = if (appendMode) existingBytes else 0L
                            var lastUpdateAt = 0L

                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                bytesWritten += read

                                val now = System.currentTimeMillis()
                                if (now - lastUpdateAt > 400L) {
                                    lastUpdateAt = now
                                    current = current.copy(downloadedBytes = bytesWritten)
                                    repository.updateDownload(current)
                                    updateNotification(current, ongoing = true)
                                }
                            }
                            output.flush()
                        }
                    }

                    // Inspect actual downloaded bytes / ZIP container before finalizing name & MIME
                    val actualBytesWritten = stagingFile.length().coerceAtLeast(0L)
                    val verifiedMeta = DownloadFileResolver.inspectFileSignatureAndUpgrade(
                        file = stagingFile,
                        currentName = current.fileName,
                        currentMime = current.mimeType
                    )
                    val verifiedWarning = safeBrowsingChecker.assessDownloadSafety(
                        verifiedMeta.fileName,
                        finalUrl,
                        verifiedMeta.mimeType
                    )
                    val digest = computeSha256(stagingFile)
                    val published = publishStagingFile(
                        stagingFile = stagingFile,
                        desiredName = verifiedMeta.fileName,
                        mimeType = verifiedMeta.mimeType
                    ).getOrThrow()

                    current = current.copy(
                        fileName = published.finalName,
                        mimeType = verifiedMeta.mimeType,
                        category = verifiedMeta.category.name,
                        safetyWarning = verifiedWarning,
                        filePath = published.uriOrPath,
                        downloadedBytes = actualBytesWritten,
                        totalBytes = if (totalSize <= 0L) actualBytesWritten else totalSize,
                        status = DownloadStatus.COMPLETED.name,
                        sha256 = digest,
                        errorMessage = null
                    )
                    repository.updateDownload(current)
                    updateNotification(current, ongoing = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val failed = current.copy(
                    status = DownloadStatus.FAILED.name,
                    errorMessage = e.localizedMessage ?: "Download error"
                )
                repository.updateDownload(failed)
                updateNotification(failed, ongoing = false)
            } finally {
                activeJobs.remove(downloadId)
            }
        }
        activeJobs[downloadId] = job
        job.start()
    }

    private suspend fun saveDataUriDownload(entity: DownloadEntity, stagingFile: File) {
        val commaIdx = entity.url.indexOf(',')
        if (commaIdx < 0) {
            val failed = entity.copy(status = DownloadStatus.FAILED.name, errorMessage = "Invalid data URI")
            repository.updateDownload(failed)
            updateNotification(failed, ongoing = false)
            return
        }
        val meta = entity.url.substring(5, commaIdx)
        val payload = entity.url.substring(commaIdx + 1)
        val bytes = if (meta.contains(";base64", ignoreCase = true)) {
            android.util.Base64.decode(payload, android.util.Base64.DEFAULT)
        } else {
            Uri.decode(payload).toByteArray(Charsets.UTF_8)
        }
        FileOutputStream(stagingFile, false).use { it.write(bytes) }
        val digest = computeSha256(stagingFile)
        val published = publishStagingFile(stagingFile, entity.fileName, entity.mimeType).getOrElse { err ->
            val failed = entity.copy(
                status = DownloadStatus.FAILED.name,
                errorMessage = err.localizedMessage ?: "Storage write error"
            )
            repository.updateDownload(failed)
            updateNotification(failed, ongoing = false)
            return
        }
        val completed = entity.copy(
            fileName = published.finalName,
            filePath = published.uriOrPath,
            totalBytes = bytes.size.toLong(),
            downloadedBytes = bytes.size.toLong(),
            status = DownloadStatus.COMPLETED.name,
            sha256 = digest,
            errorMessage = null
        )
        repository.updateDownload(completed)
        updateNotification(completed, ongoing = false)
    }

    private data class PublishedFile(val uriOrPath: String, val finalName: String)

    private fun publishStagingFile(stagingFile: File, desiredName: String, mimeType: String): Result<PublishedFile> {
        val safeName = sanitizeFileName(desiredName)
        val resolvedMime = DownloadFileResolver.mimeTypeForFileName(safeName, mimeType)

        // 1. User-selected SAF folder
        val treeUriStr = customTreeUri
        if (treeUriStr.isNotBlank()) {
            return runCatching {
                val treeUri = Uri.parse(treeUriStr)
                val resolver = context.contentResolver
                val hasPerm = resolver.persistedUriPermissions.any { it.uri == treeUri && it.isWritePermission }
                if (!hasPerm) {
                    error("Custom download folder permission was revoked. Re-select a folder in Settings -> Downloads.")
                }
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                val destUri = DocumentsContract.createDocument(resolver, parentDocUri, resolvedMime, safeName)
                    ?: error("Could not create file in selected download folder.")
                try {
                    resolver.openOutputStream(destUri, "w")?.use { out ->
                        FileInputStream(stagingFile).use { input -> input.copyTo(out) }
                    } ?: error("Unable to open output stream for selected folder.")
                    runCatching { stagingFile.delete() }
                    PublishedFile(destUri.toString(), safeName)
                } catch (t: Throwable) {
                    runCatching { DocumentsContract.deleteDocument(resolver, destUri) }
                    throw t
                }
            }
        }

        // 2. Default public Downloads via MediaStore.Downloads on API 29+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val mediaResult = runCatching {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/NOVA")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("MediaStore insert returned null")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(stagingFile).use { input -> input.copyTo(out) }
                    } ?: error("Unable to open MediaStore stream")
                    val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                    resolver.update(uri, done, null, null)
                    runCatching { stagingFile.delete() }
                    PublishedFile(uri.toString(), safeName)
                } catch (t: Throwable) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw t
                }
            }
            if (mediaResult.isSuccess) return mediaResult
        }

        // 3. Fallback (API 24-28 public Downloads or sandbox fallback)
        return runCatching {
            val destFile = resolveUniqueFile(getFallbackDownloadsDirectory(), safeName)
            FileInputStream(stagingFile).use { input ->
                FileOutputStream(destFile, false).use { output ->
                    input.copyTo(output)
                }
            }
            runCatching { stagingFile.delete() }
            PublishedFile(destFile.absolutePath, destFile.name)
        }
    }

    private fun computeSha256(file: File): String? {
        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buf = ByteArray(8192)
                var read = fis.read(buf)
                while (read != -1) {
                    md.update(buf, 0, read)
                    read = fis.read(buf)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }.take(16)
        }.getOrNull()
    }

    fun openDownloadedFile(download: DownloadEntity): Result<Unit> {
        return runCatching {
            val uri = resolveShareableUri(download)
            val ext = DownloadFileResolver.extractExtension(download.fileName)
            val resolvedMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: DownloadFileResolver.mimeTypeForFileName(download.fileName, download.mimeType)

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, resolvedMime)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open ${download.fileName}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    fun shareDownloadedFile(download: DownloadEntity): Result<Unit> {
        return runCatching {
            val uri = resolveShareableUri(download)
            val ext = DownloadFileResolver.extractExtension(download.fileName)
            val resolvedMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: DownloadFileResolver.mimeTypeForFileName(download.fileName, download.mimeType)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = resolvedMime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Share ${download.fileName}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    private fun resolveShareableUri(download: DownloadEntity): Uri {
        val raw = download.filePath
        if (raw.startsWith("content://")) {
            val uri = Uri.parse(raw)
            // Verify URI is still readable
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { }
                ?: error("Downloaded file is no longer accessible.")
            return uri
        }
        val file = File(raw)
        require(file.exists()) { "Downloaded file no longer exists on disk." }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun sanitizeFileName(raw: String): String =
        DownloadFileResolver.sanitizeFileName(raw).ifBlank { "download_${System.currentTimeMillis()}" }

    private fun resolveUniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var index = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_$index$ext")
            index++
        }
        return candidate
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "NOVA Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows progress and completion for downloaded files"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(entity: DownloadEntity, ongoing: Boolean) {
        val status = runCatching { DownloadStatus.valueOf(entity.status) }.getOrNull()
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(entity.fileName)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)

        when (status) {
            DownloadStatus.RUNNING -> {
                if (entity.totalBytes > 0L) {
                    val pct = ((entity.downloadedBytes * 100L) / entity.totalBytes).toInt().coerceIn(0, 100)
                    builder.setProgress(100, pct, false)
                    builder.setContentText("Downloading • $pct%")
                } else {
                    builder.setProgress(0, 0, true)
                    builder.setContentText("Downloading...")
                }
            }

            DownloadStatus.PAUSED -> {
                builder.setProgress(0, 0, false)
                builder.setContentText(entity.errorMessage ?: "Paused")
            }

            DownloadStatus.COMPLETED -> {
                builder.setProgress(0, 0, false)
                builder.setContentText("Download complete")
            }

            DownloadStatus.FAILED -> {
                builder.setProgress(0, 0, false)
                builder.setContentText("Download failed: ${entity.errorMessage ?: "Error"}")
            }

            else -> {
                builder.setContentText("Queued")
            }
        }

        runCatching {
            notificationManager.notify(NOTIF_BASE_ID + entity.id.toInt(), builder.build())
        }
    }

    companion object {
        private const val CHANNEL_ID = "nova_downloads_channel"
        private const val NOTIF_BASE_ID = 4100
    }
}
