package com.example

import com.example.data.db.DownloadCategory
import com.example.downloads.DownloadFileResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DownloadFileResolverTest {

    @Test
    fun `resolves RFC 5987 and quoted Content-Disposition filenames accurately`() {
        val rfc5987 = DownloadFileResolver.resolveMetadata(
            url = "https://cdn.example.com/dl?id=12345",
            contentDisposition = """attachment; filename="fallback.bin"; filename*=UTF-8''my%20app%20release.apk""",
            mimeType = "application/octet-stream"
        )
        assertEquals("my app release.apk", rfc5987.fileName)
        assertEquals("application/vnd.android.package-archive", rfc5987.mimeType)
        assertEquals(DownloadCategory.APPLICATIONS, rfc5987.category)

        val quoted = DownloadFileResolver.resolveMetadata(
            url = "https://cdn.example.com/get",
            contentDisposition = """attachment; filename="Quarterly Report.pdf"""",
            mimeType = "application/octet-stream"
        )
        assertEquals("Quarterly Report.pdf", quoted.fileName)
        assertEquals("application/pdf", quoted.mimeType)
        assertEquals(DownloadCategory.DOCUMENTS, quoted.category)
    }

    @Test
    fun `extracts query filenames and prevents spurious bin or double extensions`() {
        val fromQuery = DownloadFileResolver.resolveMetadata(
            url = "https://files.example.org/download?token=xyz&filename=report.pdf",
            contentDisposition = null,
            mimeType = "application/octet-stream"
        )
        assertEquals("report.pdf", fromQuery.fileName)
        assertEquals("application/pdf", fromQuery.mimeType)
        assertEquals(DownloadCategory.DOCUMENTS, fromQuery.category)

        val strippedBin = DownloadFileResolver.resolveMetadata(
            url = "https://files.example.org/nova-browser.apk.bin",
            contentDisposition = null,
            mimeType = "application/octet-stream"
        )
        assertEquals("nova-browser.apk", strippedBin.fileName)
        assertEquals("application/vnd.android.package-archive", strippedBin.mimeType)
        assertEquals(DownloadCategory.APPLICATIONS, strippedBin.category)

        val dedupedDoubleExt = DownloadFileResolver.resolveMetadata(
            url = "https://files.example.org/handbook.pdf.pdf",
            contentDisposition = null,
            mimeType = "application/pdf"
        )
        assertEquals("handbook.pdf", dedupedDoubleExt.fileName)

        val mimeUpgradeFromGenericUrl = DownloadFileResolver.resolveMetadata(
            url = "https://files.example.org/download",
            contentDisposition = null,
            mimeType = "application/vnd.android.package-archive",
            fallbackTimestamp = 123456L
        )
        assertEquals("download_123456.apk", mimeUpgradeFromGenericUrl.fileName)
        assertFalse(mimeUpgradeFromGenericUrl.fileName.endsWith(".bin"))
        assertEquals(DownloadCategory.APPLICATIONS, mimeUpgradeFromGenericUrl.category)
    }

    @Test
    fun `supports common applications documents archives images audio video and web extensions`() {
        val cases = listOf(
            "app.apk" to DownloadCategory.APPLICATIONS,
            "bundle.xapk" to DownloadCategory.APPLICATIONS,
            "split.apks" to DownloadCategory.APPLICATIONS,
            "release.aab" to DownloadCategory.APPLICATIONS,
            "spec.pdf" to DownloadCategory.DOCUMENTS,
            "notes.docx" to DownloadCategory.DOCUMENTS,
            "sheet.xlsx" to DownloadCategory.DOCUMENTS,
            "slides.pptx" to DownloadCategory.DOCUMENTS,
            "data.csv" to DownloadCategory.DOCUMENTS,
            "readme.md" to DownloadCategory.DOCUMENTS,
            "book.epub" to DownloadCategory.DOCUMENTS,
            "archive.zip" to DownloadCategory.ARCHIVES,
            "backup.7z" to DownloadCategory.ARCHIVES,
            "pack.tar.gz" to DownloadCategory.ARCHIVES,
            "photo.webp" to DownloadCategory.IMAGES,
            "camera.heic" to DownloadCategory.IMAGES,
            "vector.svg" to DownloadCategory.IMAGES,
            "track.flac" to DownloadCategory.MEDIA,
            "podcast.m4a" to DownloadCategory.MEDIA,
            "clip.mp4" to DownloadCategory.MEDIA,
            "movie.mkv" to DownloadCategory.MEDIA,
            "config.json" to DownloadCategory.OTHER,
            "index.html" to DownloadCategory.OTHER
        )

        cases.forEach { (name, expectedCategory) ->
            val resolved = DownloadFileResolver.resolveMetadata(
                url = "https://cdn.example.org/$name",
                contentDisposition = null,
                mimeType = "application/octet-stream"
            )
            assertEquals("Category mismatch for $name", expectedCategory, resolved.category)
            assertFalse("Must not resolve $name to .bin", resolved.fileName.endsWith(".bin"))
        }
    }

    @Test
    fun `inspects zip containers and magic bytes to detect apk xapk apks aab zip pdf and html`() {
        val tempDir = java.nio.file.Files.createTempDirectory("dl_resolver_test").toFile()
        try {
            // APK container: ZIP with AndroidManifest.xml
            val apkZip = File(tempDir, "download_1.bin")
            writeZip(apkZip, listOf("AndroidManifest.xml", "classes.dex"))
            val apkMeta = DownloadFileResolver.inspectFileSignatureAndUpgrade(
                apkZip,
                "download_1.bin",
                "application/octet-stream"
            )
            assertEquals("download_1.apk", apkMeta.fileName)
            assertEquals(DownloadCategory.APPLICATIONS, apkMeta.category)

            // XAPK container: manifest.json + nested .apk
            val xapkZip = File(tempDir, "download_2.bin")
            writeZip(xapkZip, listOf("manifest.json", "com.example.apk"))
            val xapkMeta = DownloadFileResolver.inspectFileSignatureAndUpgrade(
                xapkZip,
                "download_2.bin",
                "application/octet-stream"
            )
            assertEquals("download_2.xapk", xapkMeta.fileName)
            assertEquals(DownloadCategory.APPLICATIONS, xapkMeta.category)

            // APKS container: toc.pb + base.apk
            val apksZip = File(tempDir, "download_3.bin")
            writeZip(apksZip, listOf("toc.pb", "splits/base-master.apk"))
            val apksMeta = DownloadFileResolver.inspectFileSignatureAndUpgrade(
                apksZip,
                "download_3.bin",
                "application/octet-stream"
            )
            assertEquals("download_3.apks", apksMeta.fileName)
            assertEquals(DownloadCategory.APPLICATIONS, apksMeta.category)

            // AAB container: BundleConfig.pb + base/manifest/AndroidManifest.xml
            val aabZip = File(tempDir, "download_4.bin")
            writeZip(aabZip, listOf("BundleConfig.pb", "base/manifest/AndroidManifest.xml"))
            val aabMeta = DownloadFileResolver.inspectFileSignatureAndUpgrade(
                aabZip,
                "download_4.bin",
                "application/octet-stream"
            )
            assertEquals("download_4.aab", aabMeta.fileName)
            assertEquals(DownloadCategory.APPLICATIONS, aabMeta.category)

            // Plain ZIP
            val plainZip = File(tempDir, "archive_5.bin")
            writeZip(plainZip, listOf("README.txt"))
            val zipMeta = DownloadFileResolver.inspectFileSignatureAndUpgrade(
                plainZip,
                "archive_5.bin",
                "application/octet-stream"
            )
            assertEquals("archive_5.zip", zipMeta.fileName)
            assertEquals(DownloadCategory.ARCHIVES, zipMeta.category)

            // HTML error page masquerading as .apk -> corrected back to .html / OTHER
            val htmlFakeApk = File(tempDir, "fake.apk")
            htmlFakeApk.writeText("<!DOCTYPE html><html><body>404 Not Found</body></html>")
            val htmlMeta = DownloadFileResolver.inspectFileSignatureAndUpgrade(
                htmlFakeApk,
                "fake.apk",
                "application/vnd.android.package-archive"
            )
            assertEquals("fake.html", htmlMeta.fileName)
            assertEquals(DownloadCategory.OTHER, htmlMeta.category)

            // %PDF- magic header -> upgraded from .bin to .pdf
            val pdfBin = File(tempDir, "doc.bin")
            pdfBin.writeBytes("%PDF-1.7\n...".toByteArray())
            val pdfMeta = DownloadFileResolver.inspectFileSignatureAndUpgrade(
                pdfBin,
                "doc.bin",
                "application/octet-stream"
            )
            assertEquals("doc.pdf", pdfMeta.fileName)
            assertEquals(DownloadCategory.DOCUMENTS, pdfMeta.category)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun writeZip(file: File, entryNames: List<String>) {
        ZipOutputStream(FileOutputStream(file)).use { zos ->
            entryNames.forEach { name ->
                zos.putNextEntry(ZipEntry(name))
                zos.write("test".toByteArray())
                zos.closeEntry()
            }
        }
    }
}
