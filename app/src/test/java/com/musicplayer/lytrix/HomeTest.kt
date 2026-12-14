package com.musicplayer.lytrix

import org.junit.Assert.assertEquals
import org.junit.Test
import com.musicplayer.lytrix.innertube.CounterpartPositionMap
import com.musicplayer.lytrix.innertube.CounterpartSegment

class HomeTest {
    @Test
    fun testCounterpartMapping() {
        // Beat It intro offset: 21,607 ms
        val introOffsetMs = 21607L
        val audioDurationMs = 258000L
        val posMap = CounterpartPositionMap(
            listOf(CounterpartSegment(0L, introOffsetMs, audioDurationMs))
        )

        // 1. Audio 50s -> Video 71.607s
        val audioPos = 50000L
        val videoPos = posMap.mapPosition(audioPos)
        assertEquals(71607L, videoPos)

        // 2. Video 71.607s -> Audio 50s (Reversed)
        val reversedMap = posMap.reversed()
        val mappedBackAudioPos = reversedMap.mapPosition(videoPos)
        assertEquals(50000L, mappedBackAudioPos)

        // 3. Video before intro (10s) -> Audio 0s
        val introVideoPos = 10000L
        val mappedIntroAudio = reversedMap.mapPosition(introVideoPos)
        assertEquals(0L, mappedIntroAudio)
    }

    @Test
    fun testChandSifarishMatcherResolution() {
        val officialQuery = com.musicplayer.lytrix.innertube.MusicVideoMatcher.buildVideoSearchQuery(
            title = "Chand Sifarish",
            artistNames = listOf("Shaan", "Kailash Kher"),
            includeOfficial = true
        )
        assertEquals("chand sifarish Shaan Kailash Kher official video", officialQuery)

        val ugcEndpoint = com.musicplayer.lytrix.innertube.models.WatchEndpoint(
            videoId = "Lz2Xw7NSm8I",
            watchEndpointMusicSupportedConfigs = com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs(
                com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig(
                    com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.MUSIC_VIDEO_TYPE_UGC
                )
            ),
        )
        val omvEndpoint = com.musicplayer.lytrix.innertube.models.WatchEndpoint(
            videoId = "zWEOx7TSM6I",
            watchEndpointMusicSupportedConfigs = com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs(
                com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig(
                    com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.MUSIC_VIDEO_TYPE_OMV
                )
            ),
        )
        val liveConcertClip = com.musicplayer.lytrix.innertube.models.SongItem(
            id = "Lz2Xw7NSm8I",
            title = "Chand Sifarish (Live Performance)",
            artists = listOf(com.musicplayer.lytrix.innertube.models.Artist(name = "Shaan", id = null)),
            duration = 147,
            thumbnail = "https://i.ytimg.com/vi/Lz2Xw7NSm8I/hqdefault.jpg",
            endpoint = ugcEndpoint,
        )
        val officialVideo = com.musicplayer.lytrix.innertube.models.SongItem(
            id = "zWEOx7TSM6I",
            title = "Chand Sifarish | Official Video | Fanaa | Shaan, Kailash Kher",
            artists = listOf(
                com.musicplayer.lytrix.innertube.models.Artist(name = "Shaan", id = null),
                com.musicplayer.lytrix.innertube.models.Artist(name = "Kailash Kher", id = null),
            ),
            duration = 277,
            thumbnail = "https://i.ytimg.com/vi/zWEOx7TSM6I/hqdefault.jpg",
            endpoint = omvEndpoint,
        )

        val bestMatch = com.musicplayer.lytrix.innertube.MusicVideoMatcher.findBestMatch(
            trackTitle = "Chand Sifarish",
            trackArtistNames = listOf("Shaan", "Kailash Kher"),
            trackDurationSec = 275L,
            candidates = listOf(liveConcertClip, officialVideo),
        )

        org.junit.Assert.assertNotNull(bestMatch)
        org.junit.Assert.assertNotEquals("Lz2Xw7NSm8I", bestMatch?.id)
        org.junit.Assert.assertEquals("zWEOx7TSM6I", bestMatch?.id)
    }
}



