package com.musicplayer.lytrix.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoThemeAssetUrlsTest {

    @Test
    fun normalizeBaseUrl_addsTrailingSlashAndRejectsInvalidSchemes() {
        assertEquals(
            "https://example.com/themes/",
            VideoThemeAssetUrls.normalizeBaseUrl("  https://example.com/themes  "),
        )
        assertEquals(
            "https://example.com/themes/",
            VideoThemeAssetUrls.normalizeBaseUrl("https://example.com/themes/"),
        )
        assertNull(VideoThemeAssetUrls.normalizeBaseUrl("ftp://example.com/themes"))
        assertNull(VideoThemeAssetUrls.normalizeBaseUrl(""))
        assertNull(VideoThemeAssetUrls.normalizeBaseUrl(null))
    }

    @Test
    fun candidateUrls_ordersOverrideThenCdnThenRawAndDeduplicates() {
        val urls = VideoThemeAssetUrls.candidateUrls(
            relativePath = "/videos/video_cyber_city.mp4",
            remoteOverrideBase = "https://mirror.example.com/lytrix",
        )
        assertEquals(
            listOf(
                "https://mirror.example.com/lytrix/videos/video_cyber_city.mp4",
                "${VideoThemeAssetUrls.DEFAULT_CDN_BASE}videos/video_cyber_city.mp4",
                "${VideoThemeAssetUrls.DEFAULT_RAW_BASE}videos/video_cyber_city.mp4",
            ),
            urls,
        )
    }

    @Test
    fun catalogHasAllSevenDownloadableScenesAndFourFloatingThemes() {
        val downloadable = VideoThemeAssetManager.scenes.filter { it.requiresDownload }
        assertEquals(7, downloadable.size)
        assertEquals(4, VideoThemeAssetManager.floatingThemes.size)
        assertTrue(downloadable.all { it.fileName!!.endsWith(".mp4") && it.previewRelPath!!.endsWith(".jpg") })
    }
}
