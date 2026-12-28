package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val body: String,
    val publishedAt: String,
    val versionName: String,
    val buildNumber: Int,
    val apkDownloadUrl: String,
    val apkAssetName: String,
    val apkSizeBytes: Long,
    val isPreRelease: Boolean = false,
    val htmlUrl: String = "",
    val expectedSha256: String = "",
    val checksumAssetUrl: String = ""
)

sealed class UpdateState {
    data object Idle : UpdateState()
    data object Checking : UpdateState()
    data class Available(val release: GitHubReleaseInfo) : UpdateState()
    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : UpdateState()
    data class Downloading(
        val release: GitHubReleaseInfo,
        val progress: Float,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : UpdateState()
    data class ReadyToInstall(
        val release: GitHubReleaseInfo,
        val apkFile: File
    ) : UpdateState()
    data class Error(
        val message: String,
        val release: GitHubReleaseInfo? = null
    ) : UpdateState()
}

class GitHubUpdateManager(
    private val context: Context,
    private val clientProvider: () -> OkHttpClient = { sharedClient },
    private val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    private val currentVersionName: String = BuildConfig.VERSION_NAME,
    private val apkSignatureVerifier: (File) -> Boolean = { apkFile ->
        verifyApkSigningCertificate(context, apkFile)
    }
) {
    private val client: OkHttpClient by lazy { clientProvider() }
    private val operationMutex = Mutex()

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    suspend fun checkForUpdates(): UpdateState = operationMutex.withLock {
        val current = _state.value
        if (current is UpdateState.Downloading) {
            return current
        }

        _state.value = UpdateState.Checking
        val result = withContext(Dispatchers.IO) {
            fetchLatestReleaseInternal()
        }
        _state.value = result
        return result
    }

    suspend fun downloadUpdate(release: GitHubReleaseInfo): UpdateState = operationMutex.withLock {
        val updatesDir = File(context.cacheDir, UPDATES_CACHE_DIR)
        val apkFile = File(updatesDir, UPDATE_APK_FILE_NAME)

        // Reuse already-verified APK if it matches expected size, header, and signing certificate
        if (apkFile.exists() &&
            apkFile.length() > 0L &&
            (release.apkSizeBytes <= 0L || apkFile.length() == release.apkSizeBytes) &&
            hasValidApkMagicHeader(apkFile) &&
            apkSignatureVerifier(apkFile)
        ) {
            val ready = UpdateState.ReadyToInstall(release = release, apkFile = apkFile)
            _state.value = ready
            return ready
        }

        _state.value = UpdateState.Downloading(
            release = release,
            progress = 0f,
            bytesDownloaded = 0L,
            totalBytes = release.apkSizeBytes.coerceAtLeast(0L)
        )

        val result = try {
            withContext(Dispatchers.IO) {
                downloadApkInternal(release, updatesDir, apkFile)
            }
        } catch (ce: CancellationException) {
            runCatching { apkFile.delete() }
            _state.value = UpdateState.Available(release)
            throw ce
        } catch (e: Exception) {
            runCatching { apkFile.delete() }
            UpdateState.Error(
                message = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Failed to download update package.",
                release = release
            )
        }

        _state.value = result
        return result
    }

    fun resetErrorOrIdle() {
        val current = _state.value
        if (current is UpdateState.Error && current.release != null) {
            _state.value = UpdateState.Available(current.release)
        } else if (current is UpdateState.Error || current is UpdateState.UpToDate) {
            _state.value = UpdateState.Idle
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )
    }

    fun createInstallApkIntent(apkFile: File): Intent {
        val authority = "${context.packageName}.fileprovider"
        val apkUri = FileProvider.getUriForFile(context, authority, apkFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchInstaller(
        apkFile: File,
        onNeedUnknownSourcesPermission: (Intent) -> Unit
    ): Result<Boolean> {
        if (!apkFile.exists() || apkFile.length() <= 0L || !hasValidApkMagicHeader(apkFile)) {
            return Result.failure(IOException("Update APK file is missing or corrupted."))
        }
        if (!apkSignatureVerifier(apkFile)) {
            return Result.failure(SecurityException("Update APK signature does not match this installation."))
        }
        if (!canRequestPackageInstalls()) {
            onNeedUnknownSourcesPermission(createUnknownSourcesSettingsIntent())
            return Result.success(false)
        }
        return runCatching {
            val installIntent = createInstallApkIntent(apkFile)
            context.startActivity(installIntent)
            true
        }
    }

    private fun fetchLatestReleaseInternal(): UpdateState {
        return try {
            val releaseJson = fetchReleaseJson(LATEST_RELEASE_URL)
                ?: fetchReleaseJson(FALLBACK_PRE_RELEASE_URL)
                ?: return UpdateState.Error("No published GitHub releases were found for NOVA Browser.")

            val release = parseReleaseJson(releaseJson)
                ?: return UpdateState.Error("Latest release does not contain a downloadable APK asset.")

            val isNewer = isRemoteNewer(
                remoteBuild = release.buildNumber,
                remoteVersionName = release.versionName,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName
            )

            if (isNewer) {
                UpdateState.Available(release)
            } else {
                UpdateState.UpToDate(
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: IOException) {
            UpdateState.Error(
                message = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Network error while checking for updates."
            )
        } catch (e: Exception) {
            UpdateState.Error(
                message = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to parse release information."
            )
        }
    }

    private fun fetchReleaseJson(url: String): JSONObject? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", GITHUB_ACCEPT_HEADER)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 404) {
                return null
            }
            if (response.code == 403 || response.code == 429) {
                throw IOException("GitHub API rate limit reached. Please try again later.")
            }
            if (!response.isSuccessful) {
                throw IOException("Update server returned HTTP ${response.code}.")
            }
            val bodyString = response.body?.string()?.takeIf { it.isNotBlank() }
                ?: throw IOException("Empty response from GitHub Releases API.")
            return JSONObject(bodyString)
        }
    }

    private suspend fun downloadApkInternal(
        release: GitHubReleaseInfo,
        updatesDir: File,
        apkFile: File
    ): UpdateState {
        if (!release.apkDownloadUrl.startsWith("https://", ignoreCase = true)) {
            return UpdateState.Error(
                message = "Refused insecure download URL.",
                release = release
            )
        }

        // Clean up any stale files in cache/updates before starting a new download
        if (updatesDir.exists()) {
            updatesDir.listFiles()?.forEach { stale ->
                runCatching { stale.deleteRecursively() }
            }
        } else if (!updatesDir.mkdirs() && !updatesDir.exists()) {
            return UpdateState.Error(
                message = "Unable to create update cache directory.",
                release = release
            )
        }

        val request = Request.Builder()
            .url(release.apkDownloadUrl)
            .header("Accept", "application/octet-stream")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                return UpdateState.Error(
                    message = "Download failed (HTTP ${response.code}).",
                    release = release
                )
            }
            val body = response.body ?: return UpdateState.Error(
                message = "Download response was empty.",
                release = release
            )

            val contentLength = body.contentLength()
            val totalBytes = when {
                contentLength > 0L -> contentLength
                release.apkSizeBytes > 0L -> release.apkSizeBytes
                else -> -1L
            }

            var bytesDownloaded = 0L
            var lastEmitTimeMs = 0L
            var lastEmitBytes = 0L
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)

            body.byteStream().use { input ->
                FileOutputStream(apkFile).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        bytesDownloaded += read

                        val now = System.currentTimeMillis()
                        val byteDelta = bytesDownloaded - lastEmitBytes
                        if (now - lastEmitTimeMs >= PROGRESS_EMIT_INTERVAL_MS || byteDelta >= PROGRESS_EMIT_BYTE_STEP) {
                            lastEmitTimeMs = now
                            lastEmitBytes = bytesDownloaded
                            val progress = if (totalBytes > 0L) {
                                (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            _state.value = UpdateState.Downloading(
                                release = release,
                                progress = progress,
                                bytesDownloaded = bytesDownloaded,
                                totalBytes = totalBytes.coerceAtLeast(0L)
                            )
                        }
                    }
                    output.flush()
                }
            }

            // Emit final 100% progress before validation
            _state.value = UpdateState.Downloading(
                release = release,
                progress = 1f,
                bytesDownloaded = bytesDownloaded,
                totalBytes = if (totalBytes > 0L) totalBytes else bytesDownloaded
            )

            if (!apkFile.exists() || apkFile.length() <= 0L) {
                runCatching { apkFile.delete() }
                return UpdateState.Error(
                    message = "Downloaded APK file is empty.",
                    release = release
                )
            }

            if (totalBytes > 0L && apkFile.length() < totalBytes) {
                runCatching { apkFile.delete() }
                return UpdateState.Error(
                    message = "Download interrupted before completion. Please retry.",
                    release = release
                )
            }

            if (!hasValidApkMagicHeader(apkFile)) {
                runCatching { apkFile.delete() }
                return UpdateState.Error(
                    message = "Downloaded file failed APK integrity check.",
                    release = release
                )
            }

            val expectedDigest = resolveExpectedSha256(release)
            if (expectedDigest != null) {
                val actualDigest = computeFileSha256(apkFile)
                if (!actualDigest.equals(expectedDigest, ignoreCase = true)) {
                    runCatching { apkFile.delete() }
                    return UpdateState.Error(
                        message = "Downloaded APK failed SHA-256 checksum verification.",
                        release = release
                    )
                }
            }

            if (!apkSignatureVerifier(apkFile)) {
                runCatching { apkFile.delete() }
                return UpdateState.Error(
                    message = "Downloaded APK signing certificate does not match the installed app.",
                    release = release
                )
            }

            return UpdateState.ReadyToInstall(
                release = release,
                apkFile = apkFile
            )
        }
    }

    private fun resolveExpectedSha256(release: GitHubReleaseInfo): String? {
        if (release.expectedSha256.isNotBlank()) return release.expectedSha256.trim().lowercase()
        val checksumUrl = release.checksumAssetUrl
        if (checksumUrl.isBlank() || !checksumUrl.startsWith("https://", ignoreCase = true)) return null
        return runCatching {
            val req = Request.Builder()
                .url(checksumUrl)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val text = resp.body?.string().orEmpty()
                parseSha256FromText(text, release.apkAssetName)
            }
        }.getOrNull()
    }

    companion object {
        const val REPO_OWNER = "zzxxzzxxzx"
        const val REPO_NAME = "Nova"
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        const val FALLBACK_PRE_RELEASE_URL =
            "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/tags/latest-build"
        const val GITHUB_ACCEPT_HEADER = "application/vnd.github+json"
        const val USER_AGENT = "NOVA-Browser-Android"
        const val UPDATES_CACHE_DIR = "updates"
        const val UPDATE_APK_FILE_NAME = "NOVA-Browser-update.apk"
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        const val PREFERRED_APK_ASSET_NAME = "NOVA-Browser-v"
        const val LEGACY_APK_ASSET_NAME = "NOVA-Browser-latest.apk"
        const val AUTO_CHECK_INTERVAL_MILLIS = 12L * 60L * 60L * 1000L

        private const val PROGRESS_EMIT_INTERVAL_MS = 100L
        private const val PROGRESS_EMIT_BYTE_STEP = 64L * 1024L

        private val BUILD_NUMBER_REGEX = Regex("""(?i)\bBuild[\s#_-]*(\d+)\b""")
        private val SEMVER_REGEX = Regex("""v?(\d+(?:\.\d+){1,3})""")
        private val SHA256_REGEX = Regex("""\b([a-fA-F0-9]{64})\b""")

        private val sharedClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }

        fun parseReleaseJson(json: JSONObject): GitHubReleaseInfo? {
            val tagName = json.optString("tag_name", "").trim()
            val releaseName = json.optString("name", "").trim().ifBlank { tagName }
            val body = json.optString("body", "").trim()
            val publishedAt = json.optString("published_at", "").trim()
            val isPreRelease = json.optBoolean("prerelease", false)
            val htmlUrl = json.optString("html_url", "").trim()

            val assets = json.optJSONArray("assets") ?: JSONArray()
            val selectedAsset = selectApkAsset(assets) ?: return null

            val assetName = selectedAsset.optString("name", "").trim()
            val downloadUrl = selectedAsset.optString("browser_download_url", "").trim()
            val sizeBytes = selectedAsset.optLong("size", 0L).coerceAtLeast(0L)
            if (downloadUrl.isBlank()) return null

            val buildNumber = extractBuildNumber(releaseName, body, tagName)
            val versionName = extractVersionName(tagName, releaseName, body).ifBlank {
                tagName.removePrefix("v").removePrefix("V").ifBlank { releaseName }
            }
            val checksumAssetUrl = selectChecksumAssetUrl(assets, assetName)
            val inlineDigest = parseSha256FromText(body, assetName).orEmpty()

            return GitHubReleaseInfo(
                tagName = tagName,
                releaseName = releaseName,
                body = body,
                publishedAt = publishedAt,
                versionName = versionName,
                buildNumber = buildNumber,
                apkDownloadUrl = downloadUrl,
                apkAssetName = assetName,
                apkSizeBytes = sizeBytes,
                isPreRelease = isPreRelease,
                htmlUrl = htmlUrl,
                expectedSha256 = inlineDigest,
                checksumAssetUrl = checksumAssetUrl
            )
        }

        private fun selectApkAsset(assets: JSONArray): JSONObject? {
            val apkAssets = mutableListOf<JSONObject>()
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "").trim()
                val url = asset.optString("browser_download_url", "").trim()
                if (name.endsWith(".apk", ignoreCase = true) &&
                    url.startsWith("https://", ignoreCase = true)
                ) {
                    apkAssets.add(asset)
                }
            }
            if (apkAssets.isEmpty()) return null

            return apkAssets.firstOrNull {
                it.optString("name", "").startsWith(PREFERRED_APK_ASSET_NAME, ignoreCase = true)
            } ?: apkAssets.firstOrNull {
                it.optString("name", "").equals(LEGACY_APK_ASSET_NAME, ignoreCase = true)
            } ?: apkAssets.firstOrNull {
                it.optString("name", "").startsWith("NOVA-Browser", ignoreCase = true)
            } ?: apkAssets.first()
        }

        private fun selectChecksumAssetUrl(assets: JSONArray, apkAssetName: String): String {
            val expectedExact = "$apkAssetName.sha256"
            var fallbackUrl = ""
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "").trim()
                val url = asset.optString("browser_download_url", "").trim()
                if (!url.startsWith("https://", ignoreCase = true)) continue
                if (name.equals(expectedExact, ignoreCase = true)) {
                    return url
                }
                if (fallbackUrl.isBlank() &&
                    (name.endsWith(".sha256", ignoreCase = true) ||
                        name.equals("checksums.txt", ignoreCase = true))
                ) {
                    fallbackUrl = url
                }
            }
            return fallbackUrl
        }

        fun parseSha256FromText(text: String, expectedFileName: String? = null): String? {
            if (text.isBlank()) return null
            val lines = text.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
            if (!expectedFileName.isNullOrBlank()) {
                for (line in lines) {
                    if (line.contains(expectedFileName, ignoreCase = true)) {
                        SHA256_REGEX.find(line)?.groupValues?.getOrNull(1)?.let {
                            return it.lowercase()
                        }
                    }
                }
            }
            return if (lines.size == 1) {
                SHA256_REGEX.find(lines.first())?.groupValues?.getOrNull(1)?.lowercase()
            } else {
                null
            }
        }

        fun computeFileSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        fun verifyApkSigningCertificate(context: Context, apkFile: File): Boolean {
            if (!apkFile.exists() || apkFile.length() <= 0L) return false
            return runCatching {
                val pm = context.packageManager
                val installedCerts = getSigningCertDigests(pm, context.packageName, isArchive = false)
                if (installedCerts.isEmpty()) return@runCatching false
                val archiveCerts = getSigningCertDigests(pm, apkFile.absolutePath, isArchive = true)
                archiveCerts.isNotEmpty() && installedCerts == archiveCerts
            }.getOrDefault(false)
        }

        @Suppress("DEPRECATION")
        private fun getSigningCertDigests(
            pm: PackageManager,
            target: String,
            isArchive: Boolean
        ): Set<String> {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val pkgInfo = if (isArchive) {
                pm.getPackageArchiveInfo(target, flags)
            } else {
                pm.getPackageInfo(target, flags)
            } ?: return emptySet()

            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pkgInfo.signingInfo ?: return emptySet()
                if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
            } else {
                pkgInfo.signatures
            } ?: return emptySet()

            val md = MessageDigest.getInstance("SHA-256")
            return signatures.map { sig ->
                md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
            }.toSet()
        }

        fun extractBuildNumber(
            releaseName: String,
            body: String,
            tagName: String
        ): Int {
            for (candidate in listOf(releaseName, body, tagName)) {
                val match = BUILD_NUMBER_REGEX.find(candidate)
                val parsed = match?.groupValues?.getOrNull(1)?.toIntOrNull()
                if (parsed != null && parsed > 0) return parsed
            }
            return 0
        }

        fun extractVersionName(
            tagName: String,
            releaseName: String,
            body: String
        ): String {
            for (candidate in listOf(tagName, releaseName, body)) {
                val match = SEMVER_REGEX.find(candidate)
                val parsed = match?.groupValues?.getOrNull(1)?.trim()
                if (!parsed.isNullOrBlank()) return parsed
            }
            return ""
        }

        fun isRemoteNewer(
            remoteBuild: Int,
            remoteVersionName: String,
            currentVersionCode: Int,
            currentVersionName: String
        ): Boolean {
            return if (remoteBuild > 0) {
                when {
                    remoteBuild > currentVersionCode -> true
                    remoteBuild < currentVersionCode -> false
                    else -> compareSemanticVersions(remoteVersionName, currentVersionName) > 0
                }
            } else {
                compareSemanticVersions(remoteVersionName, currentVersionName) > 0
            }
        }

        fun compareSemanticVersions(remote: String, current: String): Int {
            val remoteParts = parseSemverParts(remote)
            val currentParts = parseSemverParts(current)
            if (remoteParts.isEmpty() && currentParts.isEmpty()) return 0
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r.compareTo(c)
            }
            return 0
        }

        private fun parseSemverParts(raw: String): List<Int> {
            val cleaned = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
            if (cleaned.isBlank()) return emptyList()
            val match = SEMVER_REGEX.find(cleaned)?.groupValues?.getOrNull(1) ?: return emptyList()
            return match.split('.').mapNotNull { it.toIntOrNull() }
        }

        fun hasValidApkMagicHeader(file: File): Boolean {
            if (!file.exists() || file.length() < 4L) return false
            return runCatching {
                val header = ByteArray(4)
                FileInputStream(file).use { input ->
                    val read = input.read(header)
                    read == 4 &&
                        header[0] == 0x50.toByte() &&
                        header[1] == 0x4B.toByte() &&
                        header[2] == 0x03.toByte() &&
                        header[3] == 0x04.toByte()
                }
            }.getOrDefault(false)
        }

        fun formatMegabytes(bytes: Long): String {
            if (bytes <= 0L) return "0.0 MB"
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            return String.format(java.util.Locale.US, "%.1f MB", mb)
        }
    }
}
