package com.example.downloads

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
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
import com.example.data.db.DownloadPriority
import com.example.data.db.DownloadStatus
import com.example.security.SafeBrowsingChecker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class DownloadLiveMetrics(
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long = -1L,
    val formattedSpeed: String = "--",
    val formattedEta: String = "--"
)

class NovaDownloadManager(
    private val context: Context,
    private val repository: BrowserDataRepository,
    private val safeBrowsingChecker: SafeBrowsingChecker = SafeBrowsingChecker()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val notificationManager: NotificationManager by lazy {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private val _liveMetrics = MutableStateFlow<Map<Long, DownloadLiveMetrics>>(emptyMap())
    val liveMetrics: StateFlow<Map<Long, DownloadLiveMetrics>> = _liveMetrics.asStateFlow()

    @Volatile
    var maxConcurrentDownloads: Int = 2

    @Volatile
    var wifiOnlyMode: Boolean = false
        set(value) {
            field = value
            if (value && !isOnUnmeteredWifi()) {
                pauseActiveDownloadsForWifi()
            } else if (value && isOnUnmeteredWifi()) {
                resumeWifiPendingDownloads()
            }
        }

    @Volatile
    var customTreeUri: String = ""

    @Volatile
    var customFolderLabel: String = "Downloads (Public)"

    init {
        scope.launch {
            ensureNotificationChannel()
            registerNetworkCallback()
            reconcileStaleDownloadsOnStartup()
        }
    }

    private fun registerNetworkCallback() {
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    val isWifiOrUnmetered = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                    if (wifiOnlyMode) {
                        if (isWifiOrUnmetered) {
                            resumeWifiPendingDownloads()
                        } else {
                            pauseActiveDownloadsForWifi()
                        }
                    }
                }

                override fun onLost(network: Network) {
                    if (wifiOnlyMode && !isOnUnmeteredWifi()) {
                        pauseActiveDownloadsForWifi()
                    }
                }
            })
        }
    }

    private fun reconcileStaleDownloadsOnStartup() {
        scope.launch {
            try {
                val stale = repository.getDownloadsByStatus(DownloadStatus.RUNNING.name)
                stale.forEach { entity ->
                    repository.updateDownload(
                        entity.copy(
                            status = DownloadStatus.PAUSED.name,
                            errorMessage = "Interrupted by app shutdown"
                        )
                    )
                }
                dispatchQueue()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Ignore if backing database was already closed (e.g., process teardown or test cleanup)
            }
        }
    }

    private fun pauseActiveDownloadsForWifi() {
        scope.launch {
            activeJobs.keys.forEach { id ->
                val entity = repository.getDownloadById(id)
                if (entity != null && entity.status == DownloadStatus.RUNNING.name) {
                    activeJobs[id]?.cancel()
                    activeJobs.remove(id)
                    repository.updateDownload(
                        entity.copy(
                            status = DownloadStatus.PAUSED.name,
                            errorMessage = "Waiting for Wi-Fi connection"
                        )
                    )
                    updateNotification(entity, ongoing = false)
                }
            }
        }
    }

    private fun resumeWifiPendingDownloads() {
        scope.launch {
            val paused = repository.getDownloadsByStatus(DownloadStatus.PAUSED.name)
            paused.filter { it.errorMessage?.contains("Wi-Fi", ignoreCase = true) == true }.forEach {
                repository.updateDownload(
                    it.copy(
                        status = DownloadStatus.PENDING.name,
                        errorMessage = null
                    )
                )
            }
            dispatchQueue()
        }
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
        contentLength: Long = -1L,
        priority: DownloadPriority = DownloadPriority.NORMAL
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
            // Prevent duplicate downloads if identical URL is currently pending or running
            val existing = repository.findExistingDownloadByUrl(url)
            if (existing != null && (existing.status == DownloadStatus.RUNNING.name || existing.status == DownloadStatus.PENDING.name)) {
                return@launch
            }

            val shouldPauseForWifi = wifiOnlyMode && !isOnUnmeteredWifi()
            val stagingFile = resolveUniqueFile(getStagingDirectory(), "${System.currentTimeMillis()}_$initialName.part")
            repository.insertDownload(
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
                    safetyWarning = warning,
                    priority = priority.value,
                    retryCount = 0
                )
            )

            if (!shouldPauseForWifi) {
                dispatchQueue()
            }
        }
    }

    fun dispatchQueue() {
        scope.launch {
            if (wifiOnlyMode && !isOnUnmeteredWifi()) {
                return@launch
            }
            val activeCount = activeJobs.size
            val availableSlots = (maxConcurrentDownloads - activeCount).coerceAtLeast(0)
            if (availableSlots <= 0) return@launch

            val pendingDownloads = repository.getDownloadsByStatus(DownloadStatus.PENDING.name)
            val candidates = pendingDownloads.filter { !activeJobs.containsKey(it.id) }.take(availableSlots)
            candidates.forEach { entity ->
                startOrResume(entity.id, userAgent = null)
            }
        }
    }

    fun pauseDownload(downloadId: Long) {
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        _liveMetrics.update { it - downloadId }
        scope.launch {
            val existing = repository.getDownloadById(downloadId) ?: return@launch
            if (existing.status == DownloadStatus.RUNNING.name || existing.status == DownloadStatus.PENDING.name) {
                val updated = existing.copy(status = DownloadStatus.PAUSED.name)
                repository.updateDownload(updated)
                updateNotification(updated, ongoing = false)
            }
            dispatchQueue()
        }
    }

    fun resumeDownload(downloadId: Long) {
        scope.launch {
            val existing = repository.getDownloadById(downloadId) ?: return@launch
            if (wifiOnlyMode && !isOnUnmeteredWifi()) {
                repository.updateDownload(
                    existing.copy(
                        status = DownloadStatus.PAUSED.name,
                        errorMessage = "Waiting for Wi-Fi connection"
                    )
                )
                return@launch
            }
            repository.updateDownload(
                existing.copy(
                    status = DownloadStatus.PENDING.name,
                    errorMessage = null
                )
            )
            dispatchQueue()
        }
    }

    fun retryDownload(downloadId: Long) {
        scope.launch {
            val existing = repository.getDownloadById(downloadId) ?: return@launch
            repository.updateDownload(
                existing.copy(
                    status = DownloadStatus.PENDING.name,
                    errorMessage = null,
                    retryCount = 0
                )
            )
            dispatchQueue()
        }
    }

    fun setDownloadPriority(downloadId: Long, priority: DownloadPriority) {
        scope.launch {
            repository.updateDownloadPriority(downloadId, priority.value)
            dispatchQueue()
        }
    }

    fun cancelDownload(downloadId: Long) {
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        _liveMetrics.update { it - downloadId }
        scope.launch {
            val existing = repository.getDownloadById(downloadId) ?: return@launch
            if (!existing.filePath.startsWith("content://")) {
                runCatching { File(existing.filePath).delete() }
            }
            repository.updateDownload(existing.copy(status = DownloadStatus.CANCELLED.name))
            notificationManager.cancel(NOTIF_BASE_ID + downloadId.toInt())
            dispatchQueue()
        }
    }

    fun removeDownload(downloadId: Long, deleteFileFromDisk: Boolean = false) {
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        _liveMetrics.update { it - downloadId }
        scope.launch {
            val existing = repository.getDownloadById(downloadId) ?: return@launch
            if (deleteFileFromDisk) {
                if (existing.filePath.startsWith("content://")) {
                    runCatching {
                        context.contentResolver.delete(Uri.parse(existing.filePath), null, null)
                    }
                } else if (existing.filePath.isNotBlank()) {
                    runCatching { File(existing.filePath).delete() }
                }
            }
            repository.deleteDownload(existing.id)
            notificationManager.cancel(NOTIF_BASE_ID + downloadId.toInt())
            dispatchQueue()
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

                val job = coroutineContext[Job]
                fun executeDownloadCall(rangeOffset: Long, etag: String?, lastModified: String?): okhttp3.Response {
                    val requestBuilder = Request.Builder().url(entity.url)
                    if (!userAgent.isNullOrBlank()) {
                        requestBuilder.header("User-Agent", userAgent)
                    }
                    if (rangeOffset > 0L) {
                        requestBuilder.header("Range", "bytes=$rangeOffset-")
                        val strongEtag = etag?.trim()?.takeIf { it.isNotEmpty() && !it.startsWith("W/", ignoreCase = true) }
                        val formattedEtag = strongEtag?.let { if (it.startsWith("\"") && it.endsWith("\"")) it else "\"$it\"" }
                        when {
                            !formattedEtag.isNullOrBlank() -> requestBuilder.header("If-Range", formattedEtag)
                            !lastModified.isNullOrBlank() -> requestBuilder.header("If-Range", lastModified)
                        }
                    }
                    val call = client.newCall(requestBuilder.build())
                    val cancelHandle = job?.invokeOnCompletion { cause ->
                        if (cause != null) runCatching { call.cancel() }
                    }
                    return try {
                        call.execute()
                    } catch (t: Throwable) {
                        cancelHandle?.dispose()
                        throw t
                    }
                }

                var response = executeDownloadCall(existingBytes, current.etag, current.lastModified)
                if (response.code == 416 && existingBytes > 0L) {
                    response.close()
                    existingBytes = 0L
                    runCatching { stagingFile.delete() }
                    response = executeDownloadCall(0L, null, null)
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
                    val contentRangeStart = res.header("Content-Range")
                        ?.let { Regex("""bytes\s+(\d+)-""", RegexOption.IGNORE_CASE).find(it)?.groupValues?.getOrNull(1)?.toLongOrNull() }
                    val rangeMatchesOffset = !isPartial || contentRangeStart == null || contentRangeStart == existingBytes
                    var appendMode = isPartial && existingBytes > 0L && rangeMatchesOffset
                    // Graceful fallback: If server sent 200 OK or mismatched 206 start offset, restart from 0
                    if ((!isPartial || !rangeMatchesOffset) && existingBytes > 0L) {
                        appendMode = false
                        existingBytes = 0L
                        runCatching { stagingFile.delete() }
                    }

                    val respEtag = res.header("ETag")?.trim()
                    val respLastModified = res.header("Last-Modified")

                    val body = res.body ?: throw IllegalStateException("Empty response body")
                    val contentLen = body.contentLength()
                    val totalSize = when {
                        appendMode && contentLen > 0 -> existingBytes + contentLen
                        contentLen > 0 -> contentLen
                        else -> current.totalBytes
                    }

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
                            supportsResume = serverSupportsRanges,
                            etag = respEtag ?: current.etag,
                            lastModified = respLastModified ?: current.lastModified
                        )
                    } else {
                        current = current.copy(
                            totalBytes = totalSize,
                            downloadedBytes = existingBytes,
                            supportsResume = serverSupportsRanges,
                            etag = respEtag ?: current.etag,
                            lastModified = respLastModified ?: current.lastModified
                        )
                    }
                    repository.updateDownload(current)

                    var smoothedSpeed = 0.0
                    var lastSpeedCalcTime = System.currentTimeMillis()
                    var bytesAtLastSpeedCalc = if (appendMode) existingBytes else 0L

                    body.byteStream().use { input ->
                        FileOutputStream(stagingFile, appendMode).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var bytesWritten = if (appendMode) existingBytes else 0L
                            var lastUpdateAt = 0L

                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                currentCoroutineContext().ensureActive()
                                output.write(buffer, 0, read)
                                bytesWritten += read

                                val now = System.currentTimeMillis()
                                val timeDelta = now - lastSpeedCalcTime
                                if (timeDelta >= 500L) {
                                    val bytesDelta = bytesWritten - bytesAtLastSpeedCalc
                                    val instantSpeed = (bytesDelta * 1000.0) / timeDelta
                                    smoothedSpeed = if (smoothedSpeed <= 0.0) instantSpeed else (0.7 * smoothedSpeed + 0.3 * instantSpeed)
                                    lastSpeedCalcTime = now
                                    bytesAtLastSpeedCalc = bytesWritten

                                    val speedBytesPerSec = smoothedSpeed.toLong().coerceAtLeast(0L)
                                    val remainingBytes = if (totalSize > 0L) (totalSize - bytesWritten).coerceAtLeast(0L) else -1L
                                    val etaSeconds = if (remainingBytes > 0L && speedBytesPerSec > 0L) {
                                        remainingBytes / speedBytesPerSec
                                    } else -1L

                                    _liveMetrics.update {
                                        it + (downloadId to DownloadLiveMetrics(
                                            speedBytesPerSec = speedBytesPerSec,
                                            etaSeconds = etaSeconds,
                                            formattedSpeed = formatSpeed(speedBytesPerSec),
                                            formattedEta = formatEta(etaSeconds)
                                        ))
                                    }
                                }

                                if (now - lastUpdateAt > 500L) {
                                    lastUpdateAt = now
                                    current = current.copy(downloadedBytes = bytesWritten)
                                    repository.updateDownload(current)
                                    updateNotification(current, ongoing = true)
                                }
                            }
                            output.flush()
                        }
                    }

                    currentCoroutineContext().ensureActive()
                    _liveMetrics.update { it - downloadId }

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
                _liveMetrics.update { it - downloadId }
                throw e
            } catch (e: Exception) {
                _liveMetrics.update { it - downloadId }
                handleDownloadError(current, e)
            } finally {
                activeJobs.remove(downloadId)
                dispatchQueue()
            }
        }
        activeJobs[downloadId] = job
        job.start()
    }

    private suspend fun handleDownloadError(entity: DownloadEntity, exception: Exception) {
        val isRecoverable = exception is IOException ||
            exception is SocketTimeoutException ||
            exception is UnknownHostException

        if (isRecoverable && entity.retryCount < 3) {
            val nextRetry = entity.retryCount + 1
            val backoffMs = (1L shl nextRetry) * 1000L
            val retrying = entity.copy(
                status = DownloadStatus.PENDING.name,
                retryCount = nextRetry,
                errorMessage = "Network glitch. Auto-retrying ($nextRetry/3)..."
            )
            repository.updateDownload(retrying)
            updateNotification(retrying, ongoing = false)
            delay(backoffMs)
            dispatchQueue()
        } else {
            val failed = entity.copy(
                status = DownloadStatus.FAILED.name,
                errorMessage = exception.localizedMessage ?: "Download error"
            )
            repository.updateDownload(failed)
            updateNotification(failed, ongoing = false)
        }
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

        fun formatSpeed(bytesPerSec: Long): String {
            return when {
                bytesPerSec <= 0L -> "--"
                bytesPerSec < 1024L -> "$bytesPerSec B/s"
                bytesPerSec < 1024L * 1024L -> "${bytesPerSec / 1024L} KB/s"
                else -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / (1024.0 * 1024.0))
            }
        }

        fun formatEta(seconds: Long): String {
            return when {
                seconds <= 0L -> "--"
                seconds < 60L -> "${seconds}s"
                seconds < 3600L -> "${seconds / 60L}m ${seconds % 60L}s"
                else -> "${seconds / 3600L}h ${(seconds % 3600L) / 60L}m"
            }
        }
    }
}
