package com.musicplayer.lytrix

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.musicplayer.lytrix.update.AppUpdateManager
import com.musicplayer.lytrix.update.AppUpdateState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppUpdateAndPrefsTest {

    @Test
    fun parseReleasesAtom_extractsTagBodyAndPublishedDate() {
        val sampleAtom = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom" xml:lang="en-US">
              <title>Release notes from lytrix-player</title>
              <entry>
                <id>tag:github.com,2008:Repository/1467494903/1.0.3</id>
                <updated>2026-11-25T16:29:30Z</updated>
                <link rel="alternate" type="text/html" href="https://github.com/shuvro-10/lytrix-player/releases/tag/1.0.3"/>
                <title>Lytrix Player v1.0.3</title>
                <content type="html">&lt;p&gt;Bug fixes and improvements&lt;/p&gt;</content>
              </entry>
            </feed>
        """.trimIndent()

        val releases = AppUpdateManager.parseReleasesAtom(sampleAtom)
        assertEquals(1, releases.size)
        val r = releases.first()
        assertEquals("1.0.3", r.tagName)
        assertEquals("1.0.3", r.version)
        assertEquals("Lytrix Player v1.0.3", r.name)
        assertEquals("2026-11-25T16:29:30Z", r.publishedAt)
        assertEquals("https://github.com/shuvro-10/lytrix-player/releases/tag/1.0.3", r.htmlUrl)
        assertTrue(r.isPublishedStable)
        assertTrue(r.body.orEmpty().contains("Bug fixes and improvements"))
    }

    @Test
    fun parseExpandedAssetsHtml_extractsApkDigestAndSize() {
        val sampleHtml = """
            <ul>
              <li class="Box-row">
                <a href="/shuvro-10/lytrix-player/releases/download/1.0.3/Lytrix-v1.0.3-arm64.apk">Lytrix-v1.0.3-arm64.apk</a>
                <span>sha256:e8b54400534fce9365e0100155b342297478662c7924404db340b89ac2924f59</span>
                <span>36.6 MB</span>
              </li>
              <li class="Box-row">
                <a href="/shuvro-10/lytrix-player/archive/refs/tags/1.0.3.zip">Source code</a>
              </li>
            </ul>
        """.trimIndent()

        val assets = AppUpdateManager.parseExpandedAssetsHtml(sampleHtml)
        assertEquals(1, assets.size)
        val asset = assets.first()
        assertEquals("Lytrix-v1.0.3-arm64.apk", asset.name)
        assertEquals("https://github.com/shuvro-10/lytrix-player/releases/download/1.0.3/Lytrix-v1.0.3-arm64.apk", asset.downloadUrl)
        assertEquals("sha256:e8b54400534fce9365e0100155b342297478662c7924404db340b89ac2924f59", asset.digest)
        assertTrue(asset.size > 35_000_000L)
    }

    @Test
    fun checkIfDue_respectsCooldownAndSkipsNetworkCall() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val now = System.currentTimeMillis()
        context.getSharedPreferences("lytrix_update_preferences", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .putLong("last_check_attempt_timestamp", now - 60_000L)
            .putLong("last_check_timestamp", now - 60_000L)
            .apply()

        val result = AppUpdateManager.checkIfDue(context, notify = false)
        assertNull(result)
        assertTrue(AppUpdateManager.state.value is AppUpdateState.UpToDate)
    }
}
