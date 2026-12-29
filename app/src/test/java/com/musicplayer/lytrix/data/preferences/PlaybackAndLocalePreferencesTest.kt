package com.musicplayer.lytrix.data.preferences

import com.musicplayer.lytrix.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class PlaybackAndLocalePreferencesTest {

    @Test
    fun pauseOnMute_pausesWhenMutedWhilePlaying_andResumesOnUnmute() {
        val controller = PauseOnMuteController()
        var pauses = 0
        var resumes = 0

        controller.reset(muted = false)
        controller.onVolumeChanged(muted = true, enabled = true, playing = true, pause = { pauses++ }, resume = { resumes++ })
        assertEquals(1, pauses)
        assertEquals(0, resumes)
        assertTrue(controller.isPausedByMute.value)

        controller.onVolumeChanged(muted = false, enabled = true, playing = false, pause = { pauses++ }, resume = { resumes++ })
        assertEquals(1, pauses)
        assertEquals(1, resumes)
        assertFalse(controller.isPausedByMute.value)
    }

    @Test
    fun pauseOnMute_cancelsResumeWhenUserResumesManually() {
        val controller = PauseOnMuteController()
        var resumes = 0

        controller.reset(muted = false)
        controller.onVolumeChanged(muted = true, enabled = true, playing = true, pause = {}, resume = { resumes++ })
        controller.cancelResume()
        controller.onVolumeChanged(muted = false, enabled = true, playing = false, pause = {}, resume = { resumes++ })
        assertEquals(0, resumes)
    }

    @Test
    fun queueDeduplication_keepsCurrentAndRemovesOlderDuplicate() {
        fun song(id: String) = Song(
            id = id.hashCode().toLong(),
            title = id,
            artist = "Artist",
            album = "Album",
            duration = 1000L,
            uriString = "https://www.youtube.com/watch?v=$id",
            filePath = "ONLINE_LYTRIX",
            originalId = id,
        )

        val existing = listOf(song("a"), song("b"), song("c"), song("d"))
        val plan = QueueDeduplicationHelper.plan(
            existing = existing,
            currentIndex = 2, // playing "c"
            incoming = listOf(song("a"), song("c"), song("e"), song("a")),
        )

        assertEquals(listOf(0), plan.indicesToRemove)
        assertEquals(listOf("a", "e"), plan.filteredAdditions.map { it.originalId })
        assertEquals(1, plan.adjustedCurrentIndex)
    }

    @Test
    fun resolveContentLocale_respectsSystemAndOverrides() {
        val system = Locale.Builder().setLanguage("bn").setRegion("BD").build()
        val sysResolved = PlaybackAndLocalePreferences.resolveContentLocale("SYSTEM", "SYSTEM", system)
        assertEquals("BD", sysResolved.gl)
        assertEquals("bn-BD", sysResolved.hl)

        val overrideResolved = PlaybackAndLocalePreferences.resolveContentLocale("en", "US", system)
        assertEquals("US", overrideResolved.gl)
        assertEquals("en", overrideResolved.hl)
    }

    @Test
    fun contentFilter_hidesExplicitShortAndBlockedArtists() {
        val cfg = PlaybackAndLocaleConfig(
            hideExplicit = true,
            hideShortSongs = true,
            minSongDurationSeconds = 45,
            blockedArtists = listOf("Bad Artist"),
        )
        assertTrue(ContentFilterHelper.shouldHideTrack(artist = "Someone", explicit = true, durationMs = 180_000L, config = cfg))
        assertTrue(ContentFilterHelper.shouldHideTrack(artist = "Someone", explicit = false, durationMs = 30_000L, config = cfg))
        assertTrue(ContentFilterHelper.shouldHideTrack(artist = "Feat. Bad Artist", explicit = false, durationMs = 180_000L, config = cfg))
        assertFalse(ContentFilterHelper.shouldHideTrack(artist = "Good Artist", explicit = false, durationMs = 180_000L, config = cfg))
        assertFalse(ContentFilterHelper.shouldHideTrack(artist = "Good Artist", explicit = false, durationMs = 0L, config = cfg))
    }

    @Test
    fun contentFilter_blocksByArtistIdEvenWhenDisplayNameDiffers() {
        val cfg = PlaybackAndLocaleConfig(
            blockedArtistEntries = listOf(BlockedArtistEntry(id = "UC1234567890", name = "Post Malone")),
        )
        assertTrue(
            ContentFilterHelper.shouldHideTrack(
                artist = "পোস্ট ম্যালোন",
                explicit = false,
                config = cfg,
                artistId = "UC1234567890",
            ),
        )
        assertFalse(
            ContentFilterHelper.shouldHideTrack(
                artist = "Charlie Puth",
                explicit = false,
                config = cfg,
                artistId = "UC9999999999",
            ),
        )
    }
}
