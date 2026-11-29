package com.example.ui.wallpaper

import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object WallpaperImageUtils {

    const val MAX_DIMENSION_PX = 2160
    const val MAX_IMPORT_BYTES = 48L * 1024L * 1024L

    fun computeSampleSize(width: Int, height: Int, maxDim: Int = MAX_DIMENSION_PX): Int {
        if (width <= 0 || height <= 0 || maxDim <= 0) return 1
        var sampleSize = 1
        while (width / sampleSize > maxDim || height / sampleSize > maxDim) {
            sampleSize *= 2
        }
        return sampleSize
    }

    fun computeScaledDimensions(width: Int, height: Int, maxDim: Int = MAX_DIMENSION_PX): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return 1 to 1
        val longest = max(width, height)
        if (longest <= maxDim) return width to height
        val scale = maxDim.toFloat() / longest.toFloat()
        return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
    }

    fun isRejectedNonImageMime(mimeType: String?): Boolean {
        val norm = mimeType.orEmpty().substringBefore(';').trim().lowercase(Locale.US)
        if (norm.isBlank() || norm == "application/octet-stream" || norm == "*/*") return false
        return !norm.startsWith("image/")
    }

    fun sniffImageFormat(header: ByteArray, length: Int = header.size): String? {
        if (length < 4) return null
        // JPEG
        if (header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) {
            return "jpeg"
        }
        // PNG
        if (length >= 8 &&
            header[0] == 0x89.toByte() && header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()
        ) {
            return "png"
        }
        // GIF
        if (length >= 6 &&
            header[0] == 'G'.code.toByte() && header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() && header[3] == '8'.code.toByte()
        ) {
            return "gif"
        }
        // WEBP: RIFF....WEBP
        if (length >= 12 &&
            header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() && header[3] == 'F'.toByte() &&
            header[8] == 'W'.code.toByte() && header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() && header[11] == 'P'.toByte()
        ) {
            return "webp"
        }
        // BMP
        if (header[0] == 'B'.code.toByte() && header[1] == 'M'.code.toByte()) {
            return "bmp"
        }
        // HEIC/HEIF/AVIF (ISO BMFF `....ftypheic`/`ftypheix`/`ftypmif1`/`ftypavif`)
        if (length >= 12 &&
            header[4] == 'f'.code.toByte() && header[5] == 't'.code.toByte() &&
            header[6] == 'y'.code.toByte() && header[7] == 'p'.toByte()
        ) {
            val brand = String(header, 8, 4, Charsets.US_ASCII).lowercase(Locale.US)
            if (brand in setOf("heic", "heix", "hevc", "mif1", "msf1", "avif")) {
                return "heic"
            }
        }
        return null
    }
}
