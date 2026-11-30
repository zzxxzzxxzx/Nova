package com.example.browser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class OmniboxSuggestion(
    val text: String,
    val url: String? = null,
    val isHistoryOrBookmark: Boolean = false
)

class SearchSuggestionsClient {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(2, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    suspend fun fetchWebSuggestions(query: String): List<String> {
        if (query.trim().length < 2) return emptyList()
        return withContext(Dispatchers.IO) {
            try {
                val encoded = URLEncoder.encode(query.trim(), "UTF-8")
                val url = "https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded"
                require(url.startsWith("https://"))
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "NOVA-Browser/1.0")
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    val body = resp.body?.string().orEmpty()
                    val root = JSONArray(body)
                    if (root.length() < 2) return@withContext emptyList()
                    val arr = root.getJSONArray(1)
                    (0 until minOf(arr.length(), 6)).map { idx -> arr.getString(idx) }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
