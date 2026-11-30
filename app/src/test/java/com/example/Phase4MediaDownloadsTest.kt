package com.example

import com.example.browser.ImageSearchEngine
import com.example.browser.ImageSearchProvider
import com.example.browser.ReverseSearchProvider
import com.example.data.db.DownloadCategory
import com.example.data.db.DownloadPriority
import com.example.downloads.DownloadFileResolver
import com.example.media.MediaLibraryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4MediaDownloadsTest {

    @Test
    fun `image search query url builders encode query properly`() {
        val google = ImageSearchEngine.buildQuerySearchUrl(ImageSearchProvider.GOOGLE, "red panda")
        assertEquals("https://www.google.com/search?tbm=isch&q=red+panda", google)

        val bing = ImageSearchEngine.buildQuerySearchUrl(ImageSearchProvider.BING, "alpine lake")
        assertEquals("https://www.bing.com/images/search?q=alpine+lake", bing)

        val ddg = ImageSearchEngine.buildQuerySearchUrl(ImageSearchProvider.DUCKDUCKGO, "aurora")
        assertEquals("https://duckduckgo.com/?iax=images&ia=images&q=aurora", ddg)
    }

    @Test
    fun `reverse search url builders generate expected endpoints`() {
        val imgUrl = "https://example.com/photo.jpg"
        assertTrue(
            ImageSearchEngine.buildReverseSearchByUrl(ReverseSearchProvider.GOOGLE_LENS, imgUrl)
                .startsWith("https://lens.google.com/uploadbyurl?url=")
        )
        assertTrue(
            ImageSearchEngine.buildReverseSearchByUrl(ReverseSearchProvider.BING_VISUAL, imgUrl)
                .startsWith("https://www.bing.com/images/searchbyimage?cbir=sbi&imgurl=")
        )
        assertTrue(
            ImageSearchEngine.buildReverseSearchByUrl(ReverseSearchProvider.YANDEX, imgUrl)
                .startsWith("https://yandex.com/images/search?rpt=imageview&url=")
        )
        assertTrue(
            ImageSearchEngine.buildReverseSearchByUrl(ReverseSearchProvider.TINEYE, imgUrl)
                .startsWith("https://tineye.com/search?url=")
        )
    }

    @Test
    fun `download priority maps values and defaults safely to NORMAL`() {
        assertEquals(DownloadPriority.LOW, DownloadPriority.fromValue(0))
        assertEquals(DownloadPriority.NORMAL, DownloadPriority.fromValue(1))
        assertEquals(DownloadPriority.HIGH, DownloadPriority.fromValue(2))
        assertEquals(DownloadPriority.NORMAL, DownloadPriority.fromValue(99))
    }

    @Test
    fun `media library formatting helpers produce readable size and duration`() {
        assertEquals("0 B", MediaLibraryManager.formatFileSize(0L))
        assertEquals("1.5 KB", MediaLibraryManager.formatFileSize(1536L))
        assertEquals("", MediaLibraryManager.formatDuration(0L))
        assertEquals("1:05", MediaLibraryManager.formatDuration(65_000L))
        assertEquals("1:01:05", MediaLibraryManager.formatDuration(3_665_000L))
    }

    @Test
    fun `file categorizer groups media images and documents accurately`() {
        assertEquals(DownloadCategory.IMAGES, DownloadFileResolver.categorizeFile("wallpaper.webp", "image/webp"))
        assertEquals(DownloadCategory.MEDIA, DownloadFileResolver.categorizeFile("podcast.mp3", "audio/mpeg"))
        assertEquals(DownloadCategory.MEDIA, DownloadFileResolver.categorizeFile("clip.mp4", "video/mp4"))
        assertEquals(DownloadCategory.DOCUMENTS, DownloadFileResolver.categorizeFile("report.pdf", "application/pdf"))
    }
}
