package com.example.security

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AdBlockFilterSource(
    val id: String,
    val title: String,
    val kind: AdBlockFilterKind,
    val url: String
)

data class AdBlockFilterRefreshResult(
    val lists: List<ParsedAdBlockFilterList>,
    val updatedListIds: Set<String>,
    val errors: Map<String, String>
)

class AdBlockFilterListRepository(context: Context) {
    private val cacheDirectory = File(context.applicationContext.filesDir, "adblock_filters")

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(false)
        .build()

    suspend fun loadCached(customUrl: String): List<ParsedAdBlockFilterList> = withContext(Dispatchers.IO) {
        sources(customUrl).mapNotNull { source ->
            val cache = AtomicFile(cacheFile(source.id))
            val bytes = try {
                cache.openRead().use { input -> readBounded(input, MAX_CACHED_BYTES) }
            } catch (_: IOException) {
                return@mapNotNull null
            }
            val saved = bytes.toString(Charsets.UTF_8)
            val header = saved.substringBefore('\n').removeSuffix("\r")
            if (header != cacheHeader(source.url)) return@mapNotNull null
            val content = saved.substringAfter('\n', "")
            val parsed = AdBlockFilterParser.parse(source.id, source.kind, content, source.url)
            parsed.takeIf { it.rules.isNotEmpty() }
        }
    }

    suspend fun refresh(
        customUrl: String,
        lastKnownGoodLists: List<ParsedAdBlockFilterList>
    ): AdBlockFilterRefreshResult = withContext(Dispatchers.IO) {
        val sources = sources(customUrl)
        val sourceUrls = sources.associate { it.id to it.url }
        val previous = lastKnownGoodLists
            .filter { sourceUrls[it.id] == it.sourceUrl }
            .associateBy { it.id }
            .toMutableMap()
        val updated = LinkedHashSet<String>()
        val errors = LinkedHashMap<String, String>()

        for (source in sources) {
            try {
                if (source.url.length > MAX_URL_LENGTH) {
                    throw IOException("The list URL exceeds the 2,048 character limit")
                }
                val url = source.url.toHttpUrlOrNull()
                    ?: throw IOException("The list URL is invalid")
                if (url.scheme != "https" || url.username.isNotEmpty() || url.password.isNotEmpty()) {
                    throw IOException("Filter lists must use HTTPS and cannot include credentials")
                }
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "text/plain, text/*;q=0.9, */*;q=0.1")
                    .header("User-Agent", "NOVA-Browser-AdBlock/1")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("Server returned HTTP ${response.code}")
                    if (response.request.url.scheme != "https") throw IOException("The list redirected away from HTTPS")
                    val body = response.body ?: throw IOException("The list response was empty")
                    if (body.contentLength() > MAX_LIST_BYTES) throw IOException("The list exceeds the 5 MiB limit")
                    val bytes = body.byteStream().use { readBounded(it, MAX_LIST_BYTES) }
                    val content = bytes.toString(Charsets.UTF_8)
                    if (content.isBlank() || looksLikeHtml(content)) {
                        throw IOException("The response is not a plain-text filter list")
                    }
                    val parsed = AdBlockFilterParser.parse(source.id, source.kind, content, source.url)
                    if (parsed.rules.isEmpty()) throw IOException("No supported filter rules were found")
                    writeAtomically(source, content)
                    previous[source.id] = parsed
                    updated += source.id
                }
            } catch (error: IOException) {
                errors[source.id] = error.message ?: "Network or file error"
            } catch (error: IllegalArgumentException) {
                errors[source.id] = error.message ?: "Invalid list URL"
            }
        }
        AdBlockFilterRefreshResult(previous.values.toList(), updated, errors)
    }

    private fun sources(customUrl: String): List<AdBlockFilterSource> = buildList {
        addAll(BUILT_IN_SOURCES)
        val custom = customUrl.trim()
        if (custom.isNotEmpty()) {
            add(AdBlockFilterSource("custom", "Custom", AdBlockFilterKind.ADS, custom))
        }
    }

    private fun writeAtomically(source: AdBlockFilterSource, content: String) {
        if (!cacheDirectory.exists() && !cacheDirectory.mkdirs()) {
            throw IOException("Could not create filter cache directory")
        }
        val atomicFile = AtomicFile(cacheFile(source.id))
        val stream = atomicFile.startWrite()
        try {
            stream.write(cacheHeader(source.url).toByteArray(Charsets.UTF_8))
            stream.write('\n'.code)
            stream.write(content.toByteArray(Charsets.UTF_8))
            atomicFile.finishWrite(stream)
        } catch (error: IOException) {
            atomicFile.failWrite(stream)
            throw error
        }
    }

    private fun cacheFile(id: String): File = File(cacheDirectory, "$id.txt")

    private fun cacheHeader(url: String): String = "! NOVA-FILTER-URL: $url"

    private fun readBounded(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream(minOf(maxBytes, 64 * 1024))
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) throw IOException("The list exceeds the 5 MiB limit")
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun looksLikeHtml(content: String): Boolean {
        val prefix = content.trimStart().take(256).lowercase()
        return prefix.startsWith("<!doctype html") || prefix.startsWith("<html") ||
            prefix.startsWith("<head") || prefix.startsWith("<body")
    }

    companion object {
        const val MAX_LIST_BYTES = 5 * 1024 * 1024
        private const val MAX_URL_LENGTH = 2_048
        private const val MAX_CACHED_BYTES = MAX_LIST_BYTES + MAX_URL_LENGTH + 64
        val BUILT_IN_SOURCES = listOf(
            AdBlockFilterSource(
                "easylist",
                "EasyList",
                AdBlockFilterKind.ADS,
                "https://easylist.to/easylist/easylist.txt"
            ),
            AdBlockFilterSource(
                "easyprivacy",
                "EasyPrivacy",
                AdBlockFilterKind.TRACKERS,
                "https://easylist.to/easylist/easyprivacy.txt"
            )
        )
    }
}
