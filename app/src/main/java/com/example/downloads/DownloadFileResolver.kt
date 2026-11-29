package com.example.downloads

import com.example.data.db.DownloadCategory
import java.io.File
import java.io.FileInputStream
import java.net.URI
import java.net.URLDecoder
import java.util.Locale
import java.util.zip.ZipInputStream

data class ResolvedDownloadMetadata(
    val fileName: String,
    val mimeType: String,
    val category: DownloadCategory
)

object DownloadFileResolver {

    private val APP_EXTENSIONS = setOf("apk", "xapk", "apks", "aab")
    private val DOC_EXTENSIONS = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
        "txt", "rtf", "csv", "md", "epub"
    )
    private val ARCHIVE_EXTENSIONS = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz")
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "svg", "heic")
    private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "wav", "ogg", "flac")
    private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "webm", "mov", "avi", "3gp")
    private val WEB_OTHER_EXTENSIONS = setOf("json", "xml", "html", "css", "js", "bin")

    val ALL_KNOWN_EXTENSIONS: Set<String> = APP_EXTENSIONS + DOC_EXTENSIONS +
        ARCHIVE_EXTENSIONS + IMAGE_EXTENSIONS + AUDIO_EXTENSIONS + VIDEO_EXTENSIONS +
        setOf("json", "xml", "html", "htm", "css", "js", "jar")

    private val GENERIC_PATH_SEGMENTS = setOf(
        "download", "downloads", "dl", "file", "files", "get", "fetch",
        "export", "attachment", "media", "asset", "assets", "latest", "release"
    )

    private val EXTENSION_TO_MIME: Map<String, String> = mapOf(
        // Applications
        "apk" to "application/vnd.android.package-archive",
        "xapk" to "application/vnd.android.xapk",
        "apks" to "application/vnd.android.apks",
        "aab" to "application/vnd.android.aab",
        // Documents
        "pdf" to "application/pdf",
        "doc" to "application/msword",
        "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "xls" to "application/vnd.ms-excel",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "ppt" to "application/vnd.ms-powerpoint",
        "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "txt" to "text/plain",
        "rtf" to "application/rtf",
        "csv" to "text/csv",
        "md" to "text/markdown",
        "epub" to "application/epub+zip",
        // Archives
        "zip" to "application/zip",
        "rar" to "application/vnd.rar",
        "7z" to "application/x-7z-compressed",
        "tar" to "application/x-tar",
        "gz" to "application/gzip",
        "bz2" to "application/x-bzip2",
        "xz" to "application/x-xz",
        // Images
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "png" to "image/png",
        "webp" to "image/webp",
        "gif" to "image/gif",
        "bmp" to "image/bmp",
        "svg" to "image/svg+xml",
        "heic" to "image/heic",
        // Audio
        "mp3" to "audio/mpeg",
        "m4a" to "audio/mp4",
        "aac" to "audio/aac",
        "wav" to "audio/wav",
        "ogg" to "audio/ogg",
        "flac" to "audio/flac",
        // Video
        "mp4" to "video/mp4",
        "mkv" to "video/x-matroska",
        "webm" to "video/webm",
        "mov" to "video/quicktime",
        "avi" to "video/x-msvideo",
        "3gp" to "video/3gpp",
        // Web / Other
        "json" to "application/json",
        "xml" to "application/xml",
        "html" to "text/html",
        "htm" to "text/html",
        "css" to "text/css",
        "js" to "application/javascript",
        "bin" to "application/octet-stream"
    )

    private val MIME_TO_EXTENSION: Map<String, String> = mapOf(
        // Applications
        "application/vnd.android.package-archive" to "apk",
        "application/apk" to "apk",
        "application/x-apk" to "apk",
        "application/vnd.android.xapk" to "xapk",
        "application/xapk-package-archive" to "xapk",
        "application/vnd.android.apks" to "apks",
        "application/apks" to "apks",
        "application/vnd.android.aab" to "aab",
        // Documents
        "application/pdf" to "pdf",
        "application/msword" to "doc",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document" to "docx",
        "application/vnd.ms-excel" to "xls",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" to "xlsx",
        "application/vnd.ms-powerpoint" to "ppt",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation" to "pptx",
        "text/plain" to "txt",
        "application/rtf" to "rtf",
        "text/rtf" to "rtf",
        "text/csv" to "csv",
        "application/csv" to "csv",
        "text/markdown" to "md",
        "text/x-markdown" to "md",
        "application/epub+zip" to "epub",
        // Archives
        "application/zip" to "zip",
        "application/x-zip-compressed" to "zip",
        "application/x-zip" to "zip",
        "application/vnd.rar" to "rar",
        "application/x-rar-compressed" to "rar",
        "application/x-7z-compressed" to "7z",
        "application/x-tar" to "tar",
        "application/gzip" to "gz",
        "application/x-gzip" to "gz",
        "application/x-bzip2" to "bz2",
        "application/x-xz" to "xz",
        // Images
        "image/jpeg" to "jpg",
        "image/jpg" to "jpg",
        "image/png" to "png",
        "image/webp" to "webp",
        "image/gif" to "gif",
        "image/bmp" to "bmp",
        "image/x-ms-bmp" to "bmp",
        "image/svg+xml" to "svg",
        "image/heic" to "heic",
        "image/heif" to "heic",
        // Audio
        "audio/mpeg" to "mp3",
        "audio/mp3" to "mp3",
        "audio/mp4" to "m4a",
        "audio/x-m4a" to "m4a",
        "audio/aac" to "aac",
        "audio/wav" to "wav",
        "audio/x-wav" to "wav",
        "audio/ogg" to "ogg",
        "application/ogg" to "ogg",
        "audio/flac" to "flac",
        "audio/x-flac" to "flac",
        // Video
        "video/mp4" to "mp4",
        "video/x-matroska" to "mkv",
        "video/webm" to "webm",
        "video/quicktime" to "mov",
        "video/x-msvideo" to "avi",
        "video/3gpp" to "3gp",
        // Web / Other
        "application/json" to "json",
        "text/json" to "json",
        "application/xml" to "xml",
        "text/xml" to "xml",
        "text/html" to "html",
        "application/xhtml+xml" to "html",
        "text/css" to "css",
        "application/javascript" to "js",
        "text/javascript" to "js"
    )

    fun normalizeMimeType(rawMime: String?): String {
        val cleaned = rawMime.orEmpty()
            .substringBefore(';')
            .trim()
            .lowercase(Locale.US)
        return cleaned.ifBlank { "application/octet-stream" }
    }

    fun isGenericBinaryMime(mime: String?): Boolean {
        val m = normalizeMimeType(mime)
        return m == "application/octet-stream" ||
            m == "binary/octet-stream" ||
            m == "application/download" ||
            m == "application/x-download" ||
            m == "application/force-download"
    }

    fun extensionFromMime(mimeType: String?): String? {
        val norm = normalizeMimeType(mimeType)
        return MIME_TO_EXTENSION[norm]
    }

    fun mimeTypeForFileName(fileName: String, fallbackMime: String? = null): String {
        val ext = extractExtension(fileName)
        if (ext.isNotEmpty()) {
            EXTENSION_TO_MIME[ext]?.let { mapped ->
                if (!(ext == "bin" && !fallbackMime.isNullOrBlank() && !isGenericBinaryMime(fallbackMime))) {
                    return mapped
                }
            }
        }
        val normFallback = normalizeMimeType(fallbackMime)
        return if (normFallback.isNotBlank()) normFallback else "application/octet-stream"
    }

    fun categorizeFile(fileName: String, mimeType: String?): DownloadCategory {
        val ext = extractExtension(fileName)
        val mime = normalizeMimeType(mimeType)
        return when {
            ext in APP_EXTENSIONS || mime == "application/vnd.android.package-archive" ||
                mime.contains("android.package-archive") || mime.contains("xapk") || mime.contains("apks") ->
                DownloadCategory.APPLICATIONS

            ext in DOC_EXTENSIONS || mime == "application/pdf" ||
                mime.contains("wordprocessingml") || mime.contains("spreadsheetml") ||
                mime.contains("presentationml") || mime.contains("msword") ||
                mime.contains("ms-excel") || mime.contains("ms-powerpoint") ||
                mime.contains("epub") || mime == "text/plain" || mime == "text/csv" ||
                mime == "text/markdown" || mime == "application/rtf" || mime == "text/rtf" ->
                DownloadCategory.DOCUMENTS

            ext in ARCHIVE_EXTENSIONS || mime == "application/zip" ||
                mime.contains("compressed") || mime.contains("rar") ||
                mime.contains("7z") || mime.contains("tar") || mime.contains("gzip") ||
                mime.contains("bzip2") || mime.contains("xz") ->
                DownloadCategory.ARCHIVES

            ext in IMAGE_EXTENSIONS || mime.startsWith("image/") ->
                DownloadCategory.IMAGES

            ext in AUDIO_EXTENSIONS || ext in VIDEO_EXTENSIONS ||
                mime.startsWith("audio/") || mime.startsWith("video/") ->
                DownloadCategory.MEDIA

            else -> DownloadCategory.OTHER
        }
    }

    /**
     * Resolves filename, MIME type, and category according to strict priority:
     * 1. Content-Disposition (RFC 5987 `filename*=` then `filename=`)
     * 2. URL path or query filename parameter
     * 3. MIME-derived extension
     * 4. Safe fallback (`download_<ts>.<ext>` or `.bin` only if unidentifiable)
     */
    fun resolveMetadata(
        url: String,
        contentDisposition: String? = null,
        mimeType: String? = null,
        fallbackTimestamp: Long = System.currentTimeMillis()
    ): ResolvedDownloadMetadata {
        val normMime = normalizeMimeType(mimeType)
        val mimeExt = extensionFromMime(normMime)

        val dispositionName = parseContentDispositionFileName(contentDisposition)
        val urlCandidate = if (dispositionName == null) extractFileNameFromUrl(url) else null

        var candidate = dispositionName ?: urlCandidate
        if (candidate.isNullOrBlank()) {
            val ext = mimeExt ?: "bin"
            candidate = "download_$fallbackTimestamp.$ext"
        }

        candidate = cleanAndNormalizeExtension(candidate, mimeExt, normMime)
        val finalMime = resolveBestMime(candidate, normMime)
        val category = categorizeFile(candidate, finalMime)
        return ResolvedDownloadMetadata(
            fileName = candidate,
            mimeType = finalMime,
            category = category
        )
    }

    /**
     * Parses RFC 6266 / RFC 5987 Content-Disposition headers cleanly:
     * Supports `filename*=UTF-8''my%20app.apk`, `filename="my app.apk"`, `filename=my_app.apk`.
     */
    fun parseContentDispositionFileName(contentDisposition: String?): String? {
        if (contentDisposition.isNullOrBlank()) return null

        // Priority A: RFC 5987 filename*=charset'lang'encoded_value
        val extParamRegex = Regex(
            pattern = """filename\*\s*=\s*(?:"([^"]+)"|([^;\r\n]+))""",
            options = setOf(RegexOption.IGNORE_CASE)
        )
        extParamRegex.find(contentDisposition)?.let { match ->
            val rawVal = (match.groupValues[1].ifBlank { match.groupValues[2] }).trim()
            val decoded = decodeRfc5987Value(rawVal)
            val sanitized = sanitizeFileName(decoded)
            if (sanitized.isNotBlank()) return sanitized
        }

        // Priority B: Standard filename=
        val stdParamRegex = Regex(
            pattern = """filename\s*=\s*(?:"([^"]*)"|([^;\r\n]+))""",
            options = setOf(RegexOption.IGNORE_CASE)
        )
        stdParamRegex.find(contentDisposition)?.let { match ->
            val rawVal = (match.groupValues[1].ifBlank { match.groupValues[2] }).trim()
            val decoded = safeUrlDecode(rawVal)
            val sanitized = sanitizeFileName(decoded)
            if (sanitized.isNotBlank()) return sanitized
        }

        return null
    }

    fun extractFileNameFromUrl(url: String): String? {
        if (url.isBlank() || url.startsWith("data:", ignoreCase = true)) return null
        val uri = runCatching { URI(url) }.getOrNull()

        // Check path last segment
        val path = uri?.rawPath ?: url.substringBefore('?').substringBefore('#')
        val lastSeg = path.trimEnd('/').substringAfterLast('/', "")
        val decodedSeg = safeUrlDecode(lastSeg).let { sanitizeFileName(it) }
        val segExt = extractExtension(decodedSeg)

        if (decodedSeg.isNotBlank() &&
            (segExt.isNotEmpty() || decodedSeg.lowercase(Locale.US) !in GENERIC_PATH_SEGMENTS)
        ) {
            return decodedSeg
        }

        // Check query parameters like ?filename=foo.apk, ?file=bar.pdf, ?name=baz.zip
        val rawQuery = uri?.rawQuery ?: url.substringAfter('?', "").substringBefore('#')
        if (rawQuery.isNotBlank()) {
            val filenameKeys = setOf("filename", "file", "name", "download", "attachment", "title")
            rawQuery.split('&').forEach { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    val k = pair.substring(0, eq).lowercase(Locale.US)
                    val v = safeUrlDecode(pair.substring(eq + 1))
                    if (k in filenameKeys && v.isNotBlank()) {
                        val cleaned = sanitizeFileName(v.substringAfterLast('/'))
                        if (cleaned.isNotBlank() && extractExtension(cleaned).isNotEmpty()) {
                            return cleaned
                        }
                    }
                }
            }
        }

        return decodedSeg.takeIf { it.isNotBlank() && it.lowercase(Locale.US) !in GENERIC_PATH_SEGMENTS }
    }

    /**
     * Prevents spurious `.bin` / double extensions and applies MIME-based extension if missing.
     */
    fun cleanAndNormalizeExtension(
        rawFileName: String,
        mimeExtension: String?,
        rawMime: String?
    ): String {
        var name = sanitizeFileName(rawFileName).ifBlank { "download" }

        // Strip trailing spurious .bin if preceded by a real known extension (e.g., app.apk.bin -> app.apk)
        if (name.lowercase(Locale.US).endsWith(".bin")) {
            val withoutBin = name.dropLast(4)
            val innerExt = extractExtension(withoutBin)
            if (innerExt in ALL_KNOWN_EXTENSIONS) {
                name = withoutBin
            } else if (!mimeExtension.isNullOrBlank() && mimeExtension != "bin") {
                name = "$withoutBin.$mimeExtension"
            }
        }

        // Prevent identical double extensions (e.g., app.apk.apk -> app.apk, report.pdf.pdf -> report.pdf)
        val ext = extractExtension(name)
        if (ext.isNotEmpty()) {
            val stem = name.dropLast(ext.length + 1)
            val stemExt = extractExtension(stem)
            if (stemExt == ext) {
                name = stem
            }
        }

        val currentExt = extractExtension(name)
        if (currentExt.isEmpty()) {
            val targetExt = mimeExtension?.takeIf { it.isNotBlank() } ?: "bin"
            name = "$name.$targetExt"
        } else if (currentExt == "bin" && !mimeExtension.isNullOrBlank() && mimeExtension != "bin") {
            name = name.dropLast(4) + ".$mimeExtension"
        } else if (rawMime?.contains("android.package-archive", ignoreCase = true) == true &&
            currentExt !in APP_EXTENSIONS && currentExt !in ARCHIVE_EXTENSIONS
        ) {
            // If server clearly sent APK MIME type and URL gave e.g. `.php` or `.action`, use `.apk`
            val base = name.substringBeforeLast('.')
            name = "$base.apk"
        }

        return name
    }

    private fun resolveBestMime(fileName: String, reportedMime: String): String {
        val ext = extractExtension(fileName)
        val mapped = EXTENSION_TO_MIME[ext]
        return when {
            ext in APP_EXTENSIONS && mapped != null -> mapped
            isGenericBinaryMime(reportedMime) && mapped != null -> mapped
            mapped != null && reportedMime == "text/plain" && ext in setOf("csv", "md", "json", "css", "js") -> mapped
            isGenericBinaryMime(reportedMime) -> "application/octet-stream"
            reportedMime.isNotBlank() -> reportedMime
            mapped != null -> mapped
            else -> "application/octet-stream"
        }
    }

    /**
     * Inspects downloaded staging file magic bytes and ZIP entries before publishing to storage.
     * - Confirms `.apk` ONLY if ZIP contains `AndroidManifest.xml` (prevents HTML error pages or generic blobs masquerading as APKs).
     * - Detects `.xapk`, `.apks`, `.aab`, `.zip`, `.pdf`, images, archives when initially resolved as `.bin` or missing extension.
     */
    fun inspectFileSignatureAndUpgrade(
        file: File,
        currentName: String,
        currentMime: String
    ): ResolvedDownloadMetadata {
        if (!file.exists() || file.length() <= 0L) {
            return ResolvedDownloadMetadata(
                fileName = currentName,
                mimeType = resolveBestMime(currentName, currentMime),
                category = categorizeFile(currentName, currentMime)
            )
        }

        val header = ByteArray(512)
        val readCount = runCatching {
            FileInputStream(file).use { fis -> fis.read(header) }
        }.getOrDefault(0).coerceAtLeast(0)

        val currentExt = extractExtension(currentName)

        // Check ZIP / Android package container magic bytes: PK\x03\x04
        if (readCount >= 4 &&
            header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()
        ) {
            val zipKind = inspectZipContainer(file)
            val upgradedExt = when (zipKind) {
                ZipContainerKind.APK -> "apk"
                ZipContainerKind.XAPK -> "xapk"
                ZipContainerKind.APKS -> "apks"
                ZipContainerKind.AAB -> "aab"
                ZipContainerKind.PLAIN_ZIP -> {
                    when {
                        currentExt == "bin" || currentExt.isEmpty() -> "zip"
                        currentExt in setOf("docx", "xlsx", "pptx", "epub", "zip", "jar", "apk", "xapk", "apks", "aab") -> currentExt
                        else -> "zip"
                    }
                }
            }
            val finalName = replaceOrAppendExtension(currentName, upgradedExt, onlyWhenUnknownOrApp = zipKind != ZipContainerKind.PLAIN_ZIP)
            val finalMime = mimeTypeForFileName(finalName, currentMime)
            return ResolvedDownloadMetadata(finalName, finalMime, categorizeFile(finalName, finalMime))
        }

        // Detect non-ZIP magic bytes
        val magicExt = detectMagicExtension(header, readCount)
        if (magicExt != null) {
            val shouldReplace = currentExt.isEmpty() ||
                currentExt == "bin" ||
                (magicExt == "html" && currentExt in APP_EXTENSIONS) // Server returned HTML error page for an APK URL!
            if (shouldReplace) {
                val upgradedName = replaceExtension(currentName, magicExt)
                val upgradedMime = mimeTypeForFileName(upgradedName, null)
                return ResolvedDownloadMetadata(
                    fileName = upgradedName,
                    mimeType = upgradedMime,
                    category = categorizeFile(upgradedName, upgradedMime)
                )
            }
        }

        val normMime = resolveBestMime(currentName, currentMime)
        return ResolvedDownloadMetadata(
            fileName = currentName,
            mimeType = normMime,
            category = categorizeFile(currentName, normMime)
        )
    }

    private enum class ZipContainerKind {
        APK, XAPK, APKS, AAB, PLAIN_ZIP
    }

    private fun inspectZipContainer(file: File): ZipContainerKind {
        var hasAndroidManifest = false
        var hasManifestJson = false
        var hasNestedApk = false
        var hasTocPb = false
        var hasBundleConfigPb = false
        var hasBaseBundleManifest = false

        runCatching {
            ZipInputStream(FileInputStream(file).buffered()).use { zis ->
                var entriesScanned = 0
                while (entriesScanned < 4096) {
                    val entry = zis.nextEntry ?: break
                    entriesScanned++
                    val name = entry.name
                    when {
                        name == "AndroidManifest.xml" -> {
                            hasAndroidManifest = true
                            return@use
                        }
                        name.equals("manifest.json", ignoreCase = true) -> hasManifestJson = true
                        name.endsWith(".apk", ignoreCase = true) -> hasNestedApk = true
                        name == "toc.pb" -> hasTocPb = true
                        name == "BundleConfig.pb" -> hasBundleConfigPb = true
                        name == "base/manifest/AndroidManifest.xml" -> hasBaseBundleManifest = true
                    }
                    zis.closeEntry()
                }
            }
        }

        return when {
            hasAndroidManifest -> ZipContainerKind.APK
            hasBundleConfigPb && hasBaseBundleManifest -> ZipContainerKind.AAB
            hasManifestJson && hasNestedApk -> ZipContainerKind.XAPK
            hasTocPb || hasNestedApk -> ZipContainerKind.APKS
            else -> ZipContainerKind.PLAIN_ZIP
        }
    }

    private fun detectMagicExtension(header: ByteArray, len: Int): String? {
        if (len < 4) return null
        // %PDF-
        if (header[0] == 0x25.toByte() && header[1] == 0x50.toByte() &&
            header[2] == 0x44.toByte() && header[3] == 0x46.toByte()
        ) return "pdf"

        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (len >= 8 && header[0] == 0x89.toByte() && header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()
        ) return "png"

        // JPEG: FF D8 FF
        if (header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) {
            return "jpg"
        }

        // GIF87a / GIF89a
        if (len >= 6 && header[0] == 'G'.code.toByte() && header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() && header[3] == '8'.code.toByte()
        ) return "gif"

        // WEBP: RIFF....WEBP
        if (len >= 12 && header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() && header[3] == 'F'.code.toByte() &&
            header[8] == 'W'.code.toByte() && header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() && header[11] == 'P'.code.toByte()
        ) return "webp"

        // RAR: Rar!
        if (header[0] == 'R'.code.toByte() && header[1] == 'a'.code.toByte() &&
            header[2] == 'r'.code.toByte() && header[3] == '!'.code.toByte()
        ) return "rar"

        // 7z: 37 7A BC AF 27 1C
        if (len >= 6 && header[0] == 0x37.toByte() && header[1] == 0x7A.toByte() &&
            header[2] == 0xBC.toByte() && header[3] == 0xAF.toByte()
        ) return "7z"

        // GZIP: 1F 8B
        if (header[0] == 0x1F.toByte() && header[1] == 0x8B.toByte()) return "gz"

        // BMP: BM
        if (header[0] == 'B'.code.toByte() && header[1] == 'M'.code.toByte()) return "bmp"

        // HTML text response
        val prefix = String(header, 0, len.coerceAtMost(256), Charsets.UTF_8)
            .trimStart()
            .lowercase(Locale.US)
        if (prefix.startsWith("<!doctype html") || prefix.startsWith("<html")) return "html"
        if (prefix.startsWith("<svg")) return "svg"

        return null
    }

    private fun replaceOrAppendExtension(
        fileName: String,
        newExt: String,
        onlyWhenUnknownOrApp: Boolean
    ): String {
        val currentExt = extractExtension(fileName)
        if (currentExt == newExt) return fileName
        return when {
            currentExt.isEmpty() -> "$fileName.$newExt"
            currentExt == "bin" -> replaceExtension(fileName, newExt)
            onlyWhenUnknownOrApp && (currentExt in APP_EXTENSIONS || currentExt == "zip") ->
                replaceExtension(fileName, newExt)
            else -> fileName
        }
    }

    private fun replaceExtension(fileName: String, newExt: String): String {
        val dot = fileName.lastIndexOf('.')
        val stem = if (dot > 0) fileName.substring(0, dot) else fileName
        return "$stem.$newExt"
    }

    fun extractExtension(fileName: String): String {
        val trimmed = fileName.trim()
        val dot = trimmed.lastIndexOf('.')
        if (dot <= 0 || dot == trimmed.lastIndex) return ""
        return trimmed.substring(dot + 1).lowercase(Locale.US)
    }

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("""[/\\:*?"<>|\r\n\t]"""), "_")
            .trim('.')
            .trim()
        return cleaned.take(180)
    }

    private fun decodeRfc5987Value(raw: String): String {
        val firstQuote = raw.indexOf('\'')
        val secondQuote = if (firstQuote >= 0) raw.indexOf('\'', firstQuote + 1) else -1
        return if (firstQuote >= 0 && secondQuote > firstQuote) {
            val charsetName = raw.substring(0, firstQuote).ifBlank { "UTF-8" }
            val encoded = raw.substring(secondQuote + 1)
            runCatching {
                URLDecoder.decode(encoded.replace("+", "%2B"), charsetName)
            }.getOrElse { safeUrlDecode(encoded) }
        } else {
            safeUrlDecode(raw)
        }
    }

    private fun safeUrlDecode(value: String): String {
        return runCatching {
            URLDecoder.decode(value.replace("+", "%20"), "UTF-8")
        }.getOrDefault(value)
    }
}
