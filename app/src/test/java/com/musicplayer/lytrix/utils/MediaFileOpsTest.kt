package com.musicplayer.lytrix.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaFileOpsTest {

    @Test
    fun sanitizeMediaFileName_removesForbiddenCharsAndDots() {
        assertEquals("My Song 2026", MediaFileOps.sanitizeMediaFileName("  My:Song/2026*?  "))
        assertEquals("", MediaFileOps.sanitizeMediaFileName("...///   "))
        assertEquals("আমার গান", MediaFileOps.sanitizeMediaFileName("  আমার গান  "))
    }

    @Test
    fun buildRenamedFileName_preservesExtensionWithoutDuplicating() {
        assertEquals("Amplifier.mp3", MediaFileOps.buildRenamedFileName("Amplifier", "/storage/emulated/0/Music/old.mp3"))
        assertEquals("Amplifier.mp3", MediaFileOps.buildRenamedFileName("Amplifier.mp3", "/storage/emulated/0/Music/old.mp3"))
        assertEquals("Movie.mkv", MediaFileOps.buildRenamedFileName("Movie", "clip.mkv"))
        assertEquals("NoExtTrack", MediaFileOps.buildRenamedFileName("NoExtTrack", "/storage/emulated/0/Music/noext"))
    }

    @Test
    fun stripExtensionIfMatching_onlyStripsSameExtension() {
        assertEquals("Amplifier", MediaFileOps.stripExtensionIfMatching("Amplifier.mp3", "old.mp3"))
        assertEquals("Amplifier.v2", MediaFileOps.stripExtensionIfMatching("Amplifier.v2", "old.mp3"))
    }

    @Test
    fun replaceFileNameInPath_keepsParentDirectory() {
        assertEquals(
            "/storage/emulated/0/Music/New Name.mp3",
            MediaFileOps.replaceFileNameInPath("/storage/emulated/0/Music/Old Name.mp3", "New Name.mp3"),
        )
        assertEquals(
            "New Name.mp3",
            MediaFileOps.replaceFileNameInPath("Old Name.mp3", "New Name.mp3"),
        )
    }

    @Test
    fun autoHiddenAudio_removedFromHiddenListOnceWhitelisted() {
        val songId = 101L
        val isAutoHidden = MediaFileOps.isSystemAutoHiddenAudio(durationMs = 15_000L, filePath = "/storage/emulated/0/Ringtones/beep.mp3")
        assertTrue(isAutoHidden)

        // Before unhide: appears in Hidden Files, NOT in Songs
        assertTrue(MediaFileOps.shouldShowInHiddenAudioList(songId, isAutoHidden, hiddenIds = emptySet(), whitelistIds = emptySet()))
        assertFalse(MediaFileOps.shouldIncludeInVisibleAudioList(songId, isAutoHidden, hiddenIds = emptySet(), whitelistIds = emptySet()))

        // After unhide (added to whitelist): removed from Hidden Files, visible in Songs
        assertFalse(MediaFileOps.shouldShowInHiddenAudioList(songId, isAutoHidden, hiddenIds = emptySet(), whitelistIds = setOf(songId)))
        assertTrue(MediaFileOps.shouldIncludeInVisibleAudioList(songId, isAutoHidden, hiddenIds = emptySet(), whitelistIds = setOf(songId)))

        // If user explicitly hides it again (hiddenIds contains songId, whitelist removed): appears in Hidden Files again
        assertTrue(MediaFileOps.shouldShowInHiddenAudioList(songId, isAutoHidden, hiddenIds = setOf(songId), whitelistIds = emptySet()))
        assertFalse(MediaFileOps.shouldIncludeInVisibleAudioList(songId, isAutoHidden, hiddenIds = setOf(songId), whitelistIds = emptySet()))
    }

    @Test
    fun normalizeMetadataAndDurations_handleUnknownsAndHoursCleanly() {
        assertEquals("Unknown Artist", MediaFileOps.normalizeArtistName("<unknown>"))
        assertEquals("Unknown Artist", MediaFileOps.normalizeArtistName("   "))
        assertEquals("Arijit Singh", MediaFileOps.normalizeArtistName("  Arijit Singh "))

        assertEquals("Unknown Album", MediaFileOps.normalizeAlbumName("<unknown>"))
        assertEquals("Internal storage", MediaFileOps.normalizeFolderName("/storage/emulated/0/song.mp3"))
        assertEquals("Downloads", MediaFileOps.normalizeFolderName("/storage/emulated/0/Downloads/song.mp3"))

        assertEquals("48 min", MediaFileOps.formatTotalDuration(48L * 60_000L))
        assertEquals("1 hr 22 min", MediaFileOps.formatTotalDuration(82L * 60_000L))
        assertEquals("2 hr", MediaFileOps.formatTotalDuration(120L * 60_000L))

        assertEquals("Arijit Singh", MediaFileOps.resolveAlbumArtistSummary(listOf("Arijit Singh", "arijit singh", "<unknown>")))
        assertEquals("Various Artists", MediaFileOps.resolveAlbumArtistSummary(listOf("Artist A", "Artist B", "Artist C")))
    }
}
