package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.update.GitHubUpdateManager
import com.example.update.UpdateState
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GitHubUpdateManagerTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `version comparison handles build numbers and semver tiebreaker`() {
        assertTrue(GitHubUpdateManager.isRemoteNewer(35, "3.1.3", 34, "3.1.3"))
        assertFalse(GitHubUpdateManager.isRemoteNewer(33, "3.2.0", 34, "3.1.3"))
        assertTrue(GitHubUpdateManager.isRemoteNewer(34, "3.1.4", 34, "3.1.3"))
        assertFalse(GitHubUpdateManager.isRemoteNewer(34, "3.1.3", 34, "3.1.3"))
        assertTrue(GitHubUpdateManager.isRemoteNewer(0, "v3.1.10", 34, "3.1.3"))
        assertFalse(GitHubUpdateManager.isRemoteNewer(0, "v3.1.3", 34, "3.1.3"))
    }

    @Test
    fun `parseReleaseJson prioritizes versioned NOVA-Browser apk and extracts checksum URL`() {
        val json = JSONObject(
            """
            {
              "tag_name": "v3.2.0",
              "name": "NOVA Browser v3.2.0 (Build 38)",
              "body": "### What's New\n- Faster tab switching\n- In-app updater",
              "published_at": "2026-12-01T10:00:00Z",
              "prerelease": false,
              "html_url": "https://github.com/zzxxzzxxzx/Nova/releases/tag/v3.2.0",
              "assets": [
                {
                  "name": "NOVA-Browser-v3.2.0.apk.sha256",
                  "browser_download_url": "https://github.com/zzxxzzxxzx/Nova/releases/download/v3.2.0/NOVA-Browser-v3.2.0.apk.sha256",
                  "size": 92
                },
                {
                  "name": "NOVA-Browser-latest.apk",
                  "browser_download_url": "https://github.com/zzxxzzxxzx/Nova/releases/download/v3.2.0/NOVA-Browser-latest.apk",
                  "size": 18000000
                },
                {
                  "name": "NOVA-Browser-v3.2.0.apk",
                  "browser_download_url": "https://github.com/zzxxzzxxzx/Nova/releases/download/v3.2.0/NOVA-Browser-v3.2.0.apk",
                  "size": 18000000
                }
              ]
            }
            """.trimIndent()
        )

        val release = GitHubUpdateManager.parseReleaseJson(json)
        assertNotNull(release)
        assertEquals("v3.2.0", release!!.tagName)
        assertEquals("3.2.0", release.versionName)
        assertEquals(38, release.buildNumber)
        assertEquals("NOVA-Browser-v3.2.0.apk", release.apkAssetName)
        assertEquals(18000000L, release.apkSizeBytes)
        assertEquals(
            "https://github.com/zzxxzzxxzx/Nova/releases/download/v3.2.0/NOVA-Browser-v3.2.0.apk.sha256",
            release.checksumAssetUrl
        )
    }

    @Test
    fun `checkForUpdates falls back to latest-build pre-release when latest returns 404`() = runTest {
        val requestedUrls = mutableListOf<String>()
        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                requestedUrls.add(req.url.toString())
                assertEquals(GitHubUpdateManager.USER_AGENT, req.header("User-Agent"))
                when (req.url.toString()) {
                    GitHubUpdateManager.LATEST_RELEASE_URL -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(404)
                        .message("Not Found")
                        .body("{\"message\":\"Not Found\"}".toResponseBody("application/json".toMediaType()))
                        .build()

                    GitHubUpdateManager.FALLBACK_PRE_RELEASE_URL -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(
                            """
                            {
                              "tag_name": "latest-build",
                              "name": "NOVA Browser v3.2.1 (Build 40)",
                              "body": "Pre-release build with fixes",
                              "published_at": "2026-12-06T08:00:00Z",
                              "prerelease": true,
                              "assets": [
                                {
                                  "name": "NOVA-Browser-v3.2.1.apk",
                                  "browser_download_url": "https://objects.githubusercontent.com/nova/NOVA-Browser-v3.2.1.apk",
                                  "size": 16
                                }
                              ]
                            }
                            """.trimIndent().toResponseBody("application/json".toMediaType())
                        )
                        .build()

                    else -> error("Unexpected URL: ${req.url}")
                }
            }
            .build()

        val manager = GitHubUpdateManager(
            context = context,
            clientProvider = { mockClient },
            currentVersionCode = 34,
            currentVersionName = "3.1.3",
            apkSignatureVerifier = { true }
        )

        val state = manager.checkForUpdates()
        assertEquals(
            listOf(
                GitHubUpdateManager.LATEST_RELEASE_URL,
                GitHubUpdateManager.FALLBACK_PRE_RELEASE_URL
            ),
            requestedUrls
        )
        assertTrue(state is UpdateState.Available)
        val available = state as UpdateState.Available
        assertEquals(40, available.release.buildNumber)
        assertEquals("3.2.1", available.release.versionName)
        assertTrue(available.release.isPreRelease)
    }

    @Test
    fun `downloadUpdate cleans stale files validates ZIP header and transitions to ReadyToInstall`() = runTest {
        val validApkBytes = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00, 0x08, 0x00)
        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Length", validApkBytes.size.toString())
                    .body(validApkBytes.toResponseBody("application/octet-stream".toMediaType()))
                    .build()
            }
            .build()

        val updatesDir = File(context.cacheDir, GitHubUpdateManager.UPDATES_CACHE_DIR).apply { mkdirs() }
        val staleFile = File(updatesDir, "stale-old.apk").apply { writeText("stale") }
        assertTrue(staleFile.exists())

        val manager = GitHubUpdateManager(
            context = context,
            clientProvider = { mockClient },
            currentVersionCode = 34,
            currentVersionName = "3.1.3",
            apkSignatureVerifier = { true }
        )

        val release = GitHubUpdateManager.parseReleaseJson(
            JSONObject(
                """
                {
                  "tag_name": "v3.2.0",
                  "name": "NOVA Browser v3.2.0 (Build 39)",
                  "body": "Release notes",
                  "assets": [
                    {
                      "name": "NOVA-Browser-latest.apk",
                      "browser_download_url": "https://objects.githubusercontent.com/nova/NOVA-Browser-latest.apk",
                      "size": ${validApkBytes.size}
                    }
                  ]
                }
                """.trimIndent()
            )
        )!!

        val result = manager.downloadUpdate(release)
        assertFalse(staleFile.exists())
        assertTrue(result is UpdateState.ReadyToInstall)
        val ready = result as UpdateState.ReadyToInstall
        assertTrue(ready.apkFile.exists())
        assertEquals(GitHubUpdateManager.UPDATE_APK_FILE_NAME, ready.apkFile.name)
        assertTrue(GitHubUpdateManager.hasValidApkMagicHeader(ready.apkFile))
    }

    @Test
    fun `downloadUpdate rejects invalid APK magic header`() = runTest {
        val corruptBytes = "not-a-zip-file".toByteArray()
        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Length", corruptBytes.size.toString())
                    .body(corruptBytes.toResponseBody("application/octet-stream".toMediaType()))
                    .build()
            }
            .build()

        val manager = GitHubUpdateManager(
            context = context,
            clientProvider = { mockClient },
            currentVersionCode = 34,
            currentVersionName = "3.1.3",
            apkSignatureVerifier = { true }
        )

        val release = GitHubUpdateManager.parseReleaseJson(
            JSONObject(
                """
                {
                  "tag_name": "v3.2.0",
                  "name": "NOVA Browser v3.2.0 (Build 39)",
                  "body": "Release notes",
                  "assets": [
                    {
                      "name": "NOVA-Browser-latest.apk",
                      "browser_download_url": "https://objects.githubusercontent.com/nova/NOVA-Browser-latest.apk",
                      "size": ${corruptBytes.size}
                    }
                  ]
                }
                """.trimIndent()
            )
        )!!

        val result = manager.downloadUpdate(release)
        assertTrue(result is UpdateState.Error)
        val apkFile = File(File(context.cacheDir, GitHubUpdateManager.UPDATES_CACHE_DIR), GitHubUpdateManager.UPDATE_APK_FILE_NAME)
        assertFalse(apkFile.exists())
    }

    @Test
    fun `downloadUpdate rejects SHA-256 checksum mismatch and removes file`() = runTest {
        val validApkBytes = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00, 0x08, 0x00)
        val wrongDigest = "0".repeat(64)
        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                when (req.url.toString()) {
                    "https://objects.githubusercontent.com/nova/NOVA-Browser-v3.2.0.apk" -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Length", validApkBytes.size.toString())
                        .body(validApkBytes.toResponseBody("application/octet-stream".toMediaType()))
                        .build()
                    "https://objects.githubusercontent.com/nova/NOVA-Browser-v3.2.0.apk.sha256" -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body("$wrongDigest  NOVA-Browser-v3.2.0.apk\n".toResponseBody("text/plain".toMediaType()))
                        .build()
                    else -> error("Unexpected URL: ${req.url}")
                }
            }
            .build()

        val manager = GitHubUpdateManager(
            context = context,
            clientProvider = { mockClient },
            currentVersionCode = 34,
            currentVersionName = "3.1.3",
            apkSignatureVerifier = { true }
        )
        val release = GitHubUpdateManager.parseReleaseJson(
            JSONObject(
                """
                {
                  "tag_name": "v3.2.0",
                  "name": "NOVA Browser v3.2.0 (Build 39)",
                  "body": "Release notes",
                  "assets": [
                    {
                      "name": "NOVA-Browser-v3.2.0.apk",
                      "browser_download_url": "https://objects.githubusercontent.com/nova/NOVA-Browser-v3.2.0.apk",
                      "size": ${validApkBytes.size}
                    },
                    {
                      "name": "NOVA-Browser-v3.2.0.apk.sha256",
                      "browser_download_url": "https://objects.githubusercontent.com/nova/NOVA-Browser-v3.2.0.apk.sha256",
                      "size": 90
                    }
                  ]
                }
                """.trimIndent()
            )
        )!!

        val result = manager.downloadUpdate(release)
        assertTrue(result is UpdateState.Error)
        assertTrue((result as UpdateState.Error).message.contains("SHA-256"))
        val apkFile = File(File(context.cacheDir, GitHubUpdateManager.UPDATES_CACHE_DIR), GitHubUpdateManager.UPDATE_APK_FILE_NAME)
        assertFalse(apkFile.exists())
    }

    @Test
    fun `downloadUpdate rejects APK when signing certificate verification fails`() = runTest {
        val validApkBytes = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00, 0x08, 0x00)
        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Length", validApkBytes.size.toString())
                    .body(validApkBytes.toResponseBody("application/octet-stream".toMediaType()))
                    .build()
            }
            .build()

        val manager = GitHubUpdateManager(
            context = context,
            clientProvider = { mockClient },
            currentVersionCode = 34,
            currentVersionName = "3.1.3",
            apkSignatureVerifier = { false }
        )
        val release = GitHubUpdateManager.parseReleaseJson(
            JSONObject(
                """
                {
                  "tag_name": "v3.2.0",
                  "name": "NOVA Browser v3.2.0 (Build 39)",
                  "body": "Release notes",
                  "assets": [
                    {
                      "name": "NOVA-Browser-v3.2.0.apk",
                      "browser_download_url": "https://objects.githubusercontent.com/nova/NOVA-Browser-v3.2.0.apk",
                      "size": ${validApkBytes.size}
                    }
                  ]
                }
                """.trimIndent()
            )
        )!!

        val result = manager.downloadUpdate(release)
        assertTrue(result is UpdateState.Error)
        assertTrue((result as UpdateState.Error).message.contains("signing certificate", ignoreCase = true))
        val apkFile = File(File(context.cacheDir, GitHubUpdateManager.UPDATES_CACHE_DIR), GitHubUpdateManager.UPDATE_APK_FILE_NAME)
        assertFalse(apkFile.exists())
    }
}
