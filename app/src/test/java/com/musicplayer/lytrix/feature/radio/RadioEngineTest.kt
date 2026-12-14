package com.musicplayer.lytrix.feature.radio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioEngineTest {

    private fun sampleStation(
        uuid: String = "a1b2c3d4-0000-4000-8000-000000000001",
        name: String = "Radio Foorti",
        streamUrl: String = "https://stream.example.com/live.aac",
        resolvedStreamUrl: String = "",
        codec: String = "AAC",
        bitrate: Int = 128,
        votes: Int = 500,
        clicks: Int = 1200,
        lastCheckOk: Boolean = true,
        countryCode: String = "BD",
        tags: List<String> = listOf("pop", "hits")
    ) = RadioStation(
        uuid = uuid,
        name = name,
        streamUrl = streamUrl,
        resolvedStreamUrl = resolvedStreamUrl,
        faviconUrl = "https://stream.example.com/logo.png",
        homepageUrl = "https://stream.example.com",
        country = "Bangladesh",
        countryCode = countryCode,
        language = "Bengali",
        tags = tags,
        codec = codec,
        bitrateKbps = bitrate,
        votes = votes,
        clickCount = clicks,
        lastCheckOk = lastCheckOk
    )

    @Test
    fun toLytrixSong_usesStrictlyNegativeCollisionProofIdAndRadioMetadata() {
        val st1 = sampleStation(uuid = "uuid-one")
        val st2 = sampleStation(uuid = "uuid-two")
        val song1 = st1.toLytrixSong()
        val song2 = st2.toLytrixSong()
        assertTrue(song1.id <= -1_000_000_001L)
        assertTrue(song2.id <= -1_000_000_001L)
        assertTrue(song1.id != song2.id)
        assertEquals(LIVE_RADIO_FILE_PATH, song1.filePath)
        assertEquals(LIVE_RADIO_MEDIA_TYPE, song1.mediaType)
        assertEquals("https://stream.example.com/live.aac", song1.uriString)
    }

    @Test
    fun radioUrlPolicy_allowsPublicHttpAndHttpsAndBlocksUnsafeHosts() {
        assertTrue(RadioUrlPolicy.isAllowed("https://stream.radio.com:8443/live.mp3"))
        assertTrue(RadioUrlPolicy.isAllowed("http://icecast.example.org:8000/stream"))
        assertFalse(RadioUrlPolicy.isAllowed("http://localhost:8000/stream"))
        assertFalse(RadioUrlPolicy.isAllowed("http://127.0.0.1:8000/stream"))
        assertFalse(RadioUrlPolicy.isAllowed("http://192.168.1.50/radio"))
        assertFalse(RadioUrlPolicy.isAllowed("http://10.0.0.5/radio"))
        assertFalse(RadioUrlPolicy.isAllowed("file:///sdcard/song.mp3"))
    }

    @Test
    fun filterAndRankRadioStations_dropsBrokenAndDuplicateStreams() {
        val broken = sampleStation(uuid = "broken-1", lastCheckOk = false, streamUrl = "https://dead.example.com/1")
        val dupA = sampleStation(uuid = "dup-1", votes = 50, streamUrl = "https://same.example.com/live")
        val dupB = sampleStation(uuid = "dup-2", votes = 900, streamUrl = "https://same.example.com/live/")
        val lowBitrate = sampleStation(
            uuid = "low-1",
            name = "Dhaka Low FM",
            votes = 10,
            bitrate = 24,
            codec = "UNKNOWN",
            streamUrl = "http://low.example.com/s",
        )

        val ranked = filterAndRankRadioStations(listOf(broken, dupA, lowBitrate, dupB))
        assertEquals(listOf("dup-2", "low-1"), ranked.map { it.uuid })

        val sameNameDiffHostA = sampleStation(
            uuid = "quran-1",
            name = "AL-QURAN BANGLA",
            votes = 100,
            streamUrl = "https://host1.example.com/stream",
        )
        val sameNameDiffHostB = sampleStation(
            uuid = "quran-2",
            name = "Al-Quran Bangla",
            votes = 300,
            streamUrl = "https://host2.example.org/radio",
        )
        val dedupedByName = filterAndRankRadioStations(listOf(sameNameDiffHostA, sameNameDiffHostB))
        assertEquals(listOf("quran-2"), dedupedByName.map { it.uuid })
    }

    @Test
    fun liveRadioPlaylistStreamUrl_parsesM3uAndPlsWithoutBreakingHls() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1,Example FM
            https://cdn.example.com/mount/radio.aac
        """.trimIndent()
        assertEquals(
            "https://cdn.example.com/mount/radio.aac",
            liveRadioPlaylistStreamUrl(m3u, "https://cdn.example.com/listen.m3u")
        )

        val pls = """
            [playlist]
            NumberOfEntries=1
            File1=http://live.example.org:8000/stream
            Title1=Example FM
        """.trimIndent()
        assertEquals(
            "http://live.example.org:8000/stream",
            liveRadioPlaylistStreamUrl(pls, "https://example.org/tunein.pls")
        )

        val hls = "#EXTM3U\n#EXT-X-VERSION:3\nchunklist.m3u8"
        assertNull(liveRadioPlaylistStreamUrl(hls, "https://example.org/master.m3u8"))
    }

    @Test
    fun parseRadioPlaylist_extractsCustomEntriesFromM3uAndPls() {
        val m3uText = """
            #EXTM3U
            #EXTINF:-1 tvg-logo="https://example.com/logo.png",Dhaka FM 90.4
            https://dhaka.example.com/live
        """.trimIndent()
        val parsedM3u = parseRadioPlaylist(m3uText)
        assertEquals(1, parsedM3u.size)
        assertEquals("Dhaka FM 90.4", parsedM3u[0].name)
        assertEquals("https://example.com/logo.png", parsedM3u[0].imageUrl)

        val plsText = "[playlist]\nFile1=http://radio.example.net/stream\nTitle1=Net Radio"
        val parsedPls = parseRadioPlaylist(plsText)
        assertEquals(1, parsedPls.size)
        assertEquals("Net Radio", parsedPls[0].name)
    }

    @Test
    fun liveRadioNowPlaying_handlesStationEchoAndTrackMetadata() {
        assertEquals(
            "",
            liveRadioNowPlaying(liveRadioStreamMetadata("Radio Foorti", ""), "Radio Foorti")
        )
        assertEquals(
            "Atif Aslam - Tera Hone Laga Hoon",
            liveRadioNowPlaying(liveRadioStreamMetadata("Atif Aslam - Tera Hone Laga Hoon", ""), "Radio Foorti")
        )
        assertEquals(
            "Advertisement",
            liveRadioNowPlaying(liveRadioStreamMetadata("Ad", "insertionType='preroll'"), "Radio Foorti")
        )
    }
}
