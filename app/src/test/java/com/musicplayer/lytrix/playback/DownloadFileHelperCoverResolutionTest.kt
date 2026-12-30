package com.musicplayer.lytrix.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DownloadFileHelperCoverResolutionTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun offlineTrack_prefersLocalSiblingCover_overRemoteHttpUrl() {
        val dir = tempFolder.newFolder("Music")
        val audioFile = File(dir, "Amplifier_uuCFRaFWjwY.mp3").apply { writeBytes(ByteArray(32) { 1 }) }
        val coverFile = File(dir, "Amplifier_uuCFRaFWjwY_cover.jpg").apply { writeBytes(ByteArray(64) { 2 }) }

        val resolved = DownloadFileHelper.resolvePreferredArtworkModel(
            customArtUri = "https://i.ytimg.com/vi/uuCFRaFWjwY/maxresdefault.jpg",
            audioUriString = "file://${audioFile.absolutePath}",
            isOfflineTrack = true,
            isRadioStream = false,
            originalId = "uuCFRaFWjwY",
            fallbackId = "12345",
            title = "Amplifier",
            localCoverResolver = { _, _ -> null },
        )

        assertTrue("Expected local File cover, got $resolved", resolved is File)
        assertEquals(coverFile.canonicalPath, (resolved as File).canonicalPath)
    }

    @Test
    fun onlineQueuedDownloadedTrack_prefersResolvedLocalCover_overRemoteHttpUrl() {
        val dir = tempFolder.newFolder("MusicResolved")
        val coverFile = File(dir, "Chaleya_spotify_abc_cover.jpg").apply { writeBytes(ByteArray(48) { 3 }) }

        val resolved = DownloadFileHelper.resolvePreferredArtworkModel(
            customArtUri = "https://i.scdn.co/image/ab67616d0000b273xyz",
            audioUriString = "https://www.youtube.com/watch?v=abc123",
            isOfflineTrack = false,
            isRadioStream = false,
            originalId = "spotify_abc",
            fallbackId = "999",
            title = "Chaleya",
            localCoverResolver = { id, _ -> if (id == "spotify_abc") coverFile else null },
        )

        assertTrue("Expected local File cover, got $resolved", resolved is File)
        assertEquals(coverFile.canonicalPath, (resolved as File).canonicalPath)
    }

    @Test
    fun explicitGalleryFileOverride_winsOverDownloadedCover() {
        val dir = tempFolder.newFolder("MusicOverride")
        val audioFile = File(dir, "Amplifier_uuCFRaFWjwY.mp3").apply { writeBytes(ByteArray(16) { 1 }) }
        File(dir, "Amplifier_uuCFRaFWjwY_cover.jpg").apply { writeBytes(ByteArray(64) { 2 }) }
        val customGalleryCover = File(dir, "custom_gallery_cover.jpg").apply { writeBytes(ByteArray(32) { 9 }) }
        val customUri = "file://${customGalleryCover.absolutePath}"

        val resolved = DownloadFileHelper.resolvePreferredArtworkModel(
            customArtUri = customUri,
            audioUriString = "file://${audioFile.absolutePath}",
            isOfflineTrack = true,
            isRadioStream = false,
            originalId = "uuCFRaFWjwY",
            fallbackId = "12345",
            title = "Amplifier",
            localCoverResolver = { _, _ -> null },
        )

        assertEquals(customUri, resolved)
    }

    @Test
    fun missingLocalCover_fallsBackToRemoteHttpUrl() {
        val remoteUrl = "https://i.ytimg.com/vi/missing123/hqdefault.jpg"
        val resolved = DownloadFileHelper.resolvePreferredArtworkModel(
            customArtUri = remoteUrl,
            audioUriString = "https://www.youtube.com/watch?v=missing123",
            isOfflineTrack = false,
            isRadioStream = false,
            originalId = "missing123",
            fallbackId = "555",
            title = "Unknown Track",
            localCoverResolver = { _, _ -> null },
        )

        assertEquals(remoteUrl, resolved)
    }

    @Test
    fun radioStream_neverUsesLocalDownloadedCoverLookup() {
        val dir = tempFolder.newFolder("Radio")
        val unrelatedCover = File(dir, "Radio_cover.jpg").apply { writeBytes(ByteArray(32) { 4 }) }
        val radioLogo = "https://radio.example.com/logo.png"

        val resolved = DownloadFileHelper.resolvePreferredArtworkModel(
            customArtUri = radioLogo,
            audioUriString = "https://stream.example.com/live.mp3",
            isOfflineTrack = false,
            isRadioStream = true,
            originalId = "radio_1",
            fallbackId = "1",
            title = "Radio",
            localCoverResolver = { _, _ -> unrelatedCover },
        )

        assertEquals(radioLogo, resolved)
    }

    @Test
    fun localMp3WithoutCover_returnsNullForEmbeddedArtFallback() {
        val dir = tempFolder.newFolder("Local")
        val audioFile = File(dir, "plain_local_song.mp3").apply { writeBytes(ByteArray(16) { 1 }) }

        val resolved = DownloadFileHelper.resolvePreferredArtworkModel(
            customArtUri = null,
            audioUriString = "file://${audioFile.absolutePath}",
            isOfflineTrack = false,
            isRadioStream = false,
            originalId = null,
            fallbackId = "42",
            title = "Plain Song",
            localCoverResolver = { _, _ -> null },
        )

        assertNull(resolved)
    }
}
