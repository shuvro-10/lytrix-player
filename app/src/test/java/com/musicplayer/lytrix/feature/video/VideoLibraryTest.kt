package com.musicplayer.lytrix.feature.video

import com.musicplayer.lytrix.model.Video
import com.musicplayer.lytrix.ui.VideosViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoLibraryTest {

    private fun sampleVideo(
        id: Long,
        title: String,
        durationMs: Long,
        sizeBytes: Long,
        dateModified: Long,
        width: Int = 1920,
        height: Int = 1080,
        folderPath: String = "/storage/emulated/0/Movies",
        folderName: String = "Movies",
    ) = Video(
        id = id,
        title = title,
        durationText = VideosViewModel.formatDuration(durationMs),
        sizeText = VideosViewModel.formatSize(sizeBytes),
        path = "$folderPath/$title.mp4",
        uriString = "content://media/external/video/media/$id",
        dateModified = dateModified,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        width = width,
        height = height,
        folderPath = folderPath,
        folderName = folderName,
    )

    @Test
    fun formatDuration_handlesMinutesAndHours() {
        assertEquals("00:45", VideosViewModel.formatDuration(45_000L))
        assertEquals("09:59", VideosViewModel.formatDuration(599_000L))
        assertEquals("10:00", VideosViewModel.formatDuration(600_000L))
        assertEquals("1:05:09", VideosViewModel.formatDuration(3_909_000L))
    }

    @Test
    fun resolutionBadge_mapsStandardDimensions() {
        assertEquals("4K", sampleVideo(1, "a", 1000, 100, 1, 3840, 2160).resolutionBadge)
        assertEquals("1080p", sampleVideo(2, "b", 1000, 100, 1, 1920, 1080).resolutionBadge)
        assertEquals("720p", sampleVideo(3, "c", 1000, 100, 1, 720, 1280).resolutionBadge)
        assertEquals("480p", sampleVideo(4, "d", 1000, 100, 1, 854, 480).resolutionBadge)
    }

    @Test
    fun filterAndSort_sortsDurationNumericallyAndGroupsFolders() {
        val v1 = sampleVideo(1, "Short", 599_000L, 200L, 10, folderPath = "/a", folderName = "Camera")
        val v2 = sampleVideo(2, "Long", 3_700_000L, 700L, 20, folderPath = "/b", folderName = "Movies")
        val v3 = sampleVideo(3, "Medium", 600_000L, 300L, 15, folderPath = "/a", folderName = "Camera")

        val byDurationDesc = VideosViewModel.filterAndSort(
            listOf(v1, v2, v3),
            query = "",
            sortField = VideoSortField.DURATION,
            ascending = false,
        )
        assertEquals(listOf("Long", "Medium", "Short"), byDurationDesc.map { it.title })

        val foldersBySize = VideosViewModel.groupIntoFolders(
            listOf(v1, v2, v3),
            sortField = VideoSortField.SIZE,
            ascending = false,
        )
        assertEquals(listOf("Movies", "Camera"), foldersBySize.map { it.folderName })
        assertEquals(2, foldersBySize.last().videoCount)
    }

    @Test
    fun resumeEntry_meaningfulThresholdMatchesExpectation() {
        assertFalse(VideoResumeEntry(positionMs = 1_500L, durationMs = 120_000L, updatedAtMs = 1L).isMeaningful)
        assertTrue(VideoResumeEntry(positionMs = 30_000L, durationMs = 120_000L, updatedAtMs = 1L).isMeaningful)
        assertFalse(VideoResumeEntry(positionMs = 118_000L, durationMs = 120_000L, updatedAtMs = 1L).isMeaningful)
        // Short clip with only 1 second left must NOT stay in Continue watching
        assertFalse(VideoResumeEntry(positionMs = 19_000L, durationMs = 20_000L, updatedAtMs = 1L).isMeaningful)
    }

    @Test
    fun resolveFolderName_mapsRootZeroToInternalStorage() {
        assertEquals("Internal storage", VideosViewModel.resolveFolderName("0", "/storage/emulated/0"))
        assertEquals("Internal storage", VideosViewModel.resolveFolderName("", "/storage/emulated/0"))
        assertEquals("Movies", VideosViewModel.resolveFolderName("Movies", "/storage/emulated/0/Movies"))
    }
}
