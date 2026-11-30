package com.example.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

enum class ImageSearchProvider(val displayName: String, val searchEngineUrl: String) {
    GOOGLE("Google Images", "https://www.google.com/search?tbm=isch&q="),
    BING("Bing Images", "https://www.bing.com/images/search?q="),
    DUCKDUCKGO("DuckDuckGo Images", "https://duckduckgo.com/?iax=images&ia=images&q=")
}

enum class ReverseSearchProvider(val displayName: String) {
    GOOGLE_LENS("Google Lens"),
    BING_VISUAL("Bing Visual Search"),
    YANDEX("Yandex Images"),
    TINEYE("TinEye")
}

object ImageSearchEngine {

    const val DISCLOSURE_NOTICE =
        "Selected images will be sent to the external search provider according to their service terms and privacy policy."

    fun buildQuerySearchUrl(provider: ImageSearchProvider, query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return provider.searchEngineUrl + encoded
    }

    fun buildReverseSearchByUrl(provider: ReverseSearchProvider, imageUrl: String): String {
        val encoded = URLEncoder.encode(imageUrl.trim(), "UTF-8")
        return when (provider) {
            ReverseSearchProvider.GOOGLE_LENS -> "https://lens.google.com/uploadbyurl?url=$encoded"
            ReverseSearchProvider.BING_VISUAL -> "https://www.bing.com/images/searchbyimage?cbir=sbi&imgurl=$encoded"
            ReverseSearchProvider.YANDEX -> "https://yandex.com/images/search?rpt=imageview&url=$encoded"
            ReverseSearchProvider.TINEYE -> "https://tineye.com/search?url=$encoded"
        }
    }

    fun buildProviderUploadLandingUrl(provider: ReverseSearchProvider): String {
        return when (provider) {
            ReverseSearchProvider.GOOGLE_LENS -> "https://lens.google.com/"
            ReverseSearchProvider.BING_VISUAL -> "https://www.bing.com/visualsearch"
            ReverseSearchProvider.YANDEX -> "https://yandex.com/images/"
            ReverseSearchProvider.TINEYE -> "https://tineye.com/"
        }
    }

    suspend fun scaleAndCompressImage(context: Context, imageUri: Uri, maxDimension: Int = 1280, quality: Int = 85): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cacheDir = File(context.cacheDir, "image_search_cache").also { if (!it.exists()) it.mkdirs() }
                val targetFile = File(cacheDir, "search_upload_${System.currentTimeMillis()}.jpg")

                // Step 1: Decode bounds to calculate sample size
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(imageUri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, boundsOpts)
                } ?: error("Unable to open image stream")

                val origWidth = boundsOpts.outWidth
                val origHeight = boundsOpts.outHeight
                require(origWidth > 0 && origHeight > 0) { "Invalid image dimensions" }

                var inSampleSize = 1
                val maxOrig = maxOf(origWidth, origHeight)
                while (maxOrig / (inSampleSize * 2) >= maxDimension) {
                    inSampleSize *= 2
                }

                // Step 2: Decode bitmap with calculated sample size
                val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
                val sampledBitmap = context.contentResolver.openInputStream(imageUri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, decodeOpts)
                } ?: error("Failed to decode sampled image")

                // Step 3: Exact scaling if still larger than maxDimension
                val currentMax = maxOf(sampledBitmap.width, sampledBitmap.height)
                val finalBitmap = if (currentMax > maxDimension) {
                    val scale = maxDimension.toFloat() / currentMax.toFloat()
                    val targetW = (sampledBitmap.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (sampledBitmap.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(sampledBitmap, targetW, targetH, true).also {
                        if (it != sampledBitmap) sampledBitmap.recycle()
                    }
                } else {
                    sampledBitmap
                }

                // Step 4: Compress to JPEG
                FileOutputStream(targetFile).use { out ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(50, 100), out)
                }
                finalBitmap.recycle()

                targetFile
            }
        }
}
