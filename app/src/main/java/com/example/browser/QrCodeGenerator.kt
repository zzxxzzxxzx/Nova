package com.example.browser

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File
import java.io.FileOutputStream

data class QrCodeMatrix(
    val width: Int,
    val height: Int,
    val pixels: BooleanArray
) {
    fun get(x: Int, y: Int): Boolean = pixels[y * width + x]
}

object QrCodeGenerator {

    private const val MAX_QR_URL_LENGTH = 2048

    fun validateShareableUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Open an HTTP or HTTPS webpage to generate a QR code."))
        }
        if (trimmed.length > MAX_QR_URL_LENGTH) {
            return Result.failure(IllegalArgumentException("This URL is too long to encode reliably in a mobile QR code."))
        }
        val parsed = trimmed.toHttpUrlOrNull()
            ?: return Result.failure(IllegalArgumentException("Only valid HTTP and HTTPS web addresses can be shared as a QR code."))
        val scheme = parsed.scheme.lowercase()
        if ((scheme != "http" && scheme != "https") || parsed.host.isBlank()) {
            return Result.failure(IllegalArgumentException("Unsupported URL scheme for QR sharing."))
        }
        return Result.success(trimmed)
    }

    fun generateQrMatrix(
        content: String,
        sizePx: Int = 512,
        quietZoneModules: Int = 2
    ): Result<QrCodeMatrix> {
        val valid = validateShareableUrl(content).getOrElse { return Result.failure(it) }
        return runCatching {
            val safeSize = sizePx.coerceIn(128, 1024)
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to quietZoneModules.coerceIn(1, 4)
            )
            val bitMatrix = QRCodeWriter().encode(valid, BarcodeFormat.QR_CODE, safeSize, safeSize, hints)
            val w = bitMatrix.width
            val h = bitMatrix.height
            val bits = BooleanArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    bits[offset + x] = bitMatrix[x, y]
                }
            }
            QrCodeMatrix(width = w, height = h, pixels = bits)
        }
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 640,
        darkColor: Int = Color.BLACK,
        lightColor: Int = Color.WHITE
    ): Result<Bitmap> {
        val matrix = generateQrMatrix(content, sizePx).getOrElse { return Result.failure(it) }
        return runCatching {
            val intPixels = IntArray(matrix.width * matrix.height) { idx ->
                if (matrix.pixels[idx]) darkColor else lightColor
            }
            val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(intPixels, 0, matrix.width, 0, 0, matrix.width, matrix.height)
            bitmap
        }
    }

    fun saveQrBitmapToPictures(
        context: Context,
        bitmap: Bitmap,
        url: String
    ): Result<Uri> = runCatching {
        val host = BrowserUrlUtils.extractDisplayHost(url)
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { "page" }
            .take(32)
        val fileName = "NOVA_QR_${host}_${System.currentTimeMillis()}.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NOVA Browser")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create image entry in gallery.")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw IllegalStateException("Failed to encode QR PNG.")
                    }
                } ?: throw IllegalStateException("Unable to open image output stream.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            val targetDir = File(baseDir, "NOVA_QR").apply { mkdirs() }
            val outFile = File(targetDir, fileName)
            FileOutputStream(outFile).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IllegalStateException("Failed to encode QR PNG.")
                }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
    }

    fun createShareQrIntent(
        context: Context,
        bitmap: Bitmap,
        url: String,
        title: String
    ): Result<Intent> = runCatching {
        val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
        val shareFile = File(capturesDir, "nova_share_qr.png")
        FileOutputStream(shareFile).use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw IllegalStateException("Failed to encode QR PNG for sharing.")
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
        Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "QR Link from NOVA Browser" })
            putExtra(Intent.EXTRA_TEXT, url)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
