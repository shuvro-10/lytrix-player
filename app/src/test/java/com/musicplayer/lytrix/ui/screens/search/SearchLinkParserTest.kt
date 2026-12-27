package com.musicplayer.lytrix.ui.screens.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SearchLinkParserTest {

    @Test
    fun parsesYouTubeMusicWatchAndShortLinks() {
        val ytm = SearchLinkParser.parse("https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=abc123")
        assertNotNull(ytm)
        assertEquals(SearchLinkPlatform.YOUTUBE, ytm!!.platform)
        assertEquals(SearchLinkType.TRACK, ytm.type)
        assertEquals("dQw4w9WgXcQ", ytm.id)

        val short = SearchLinkParser.parse("Check this song https://youtu.be/abcDEF12345?t=10")
        assertNotNull(short)
        assertEquals(SearchLinkPlatform.YOUTUBE, short!!.platform)
        assertEquals(SearchLinkType.TRACK, short.type)
        assertEquals("abcDEF12345", short.id)

        val shorts = SearchLinkParser.parse("https://www.youtube.com/shorts/xyz789")
        assertNotNull(shorts)
        assertEquals(SearchLinkType.TRACK, shorts!!.type)
        assertEquals("xyz789", shorts.id)
    }

    @Test
    fun parsesYouTubePlaylistsAlbumsAndChannels() {
        val playlist = SearchLinkParser.parse("https://music.youtube.com/playlist?list=PL1234567890")
        assertNotNull(playlist)
        assertEquals(SearchLinkType.PLAYLIST, playlist!!.type)
        assertEquals("PL1234567890", playlist.id)

        val album = SearchLinkParser.parse("https://music.youtube.com/browse/MPREb_abcdef")
        assertNotNull(album)
        assertEquals(SearchLinkType.ALBUM, album!!.type)
        assertEquals("MPREb_abcdef", album.id)

        val artist = SearchLinkParser.parse("https://music.youtube.com/channel/UC1234567890")
        assertNotNull(artist)
        assertEquals(SearchLinkType.ARTIST, artist!!.type)
        assertEquals("UC1234567890", artist.id)
    }

    @Test
    fun parsesSpotifyUrlsAndUris() {
        val track = SearchLinkParser.parse("https://open.spotify.com/intl-en/track/3xMHXmedL5Rvfxmiar9Ryv?si=test")
        assertNotNull(track)
        assertEquals(SearchLinkPlatform.SPOTIFY, track!!.platform)
        assertEquals(SearchLinkType.TRACK, track.type)
        assertEquals("3xMHXmedL5Rvfxmiar9Ryv", track.id)

        val album = SearchLinkParser.parse("https://open.spotify.com/album/4aawyAB9vmqN3uQ7FjRGTy")
        assertNotNull(album)
        assertEquals(SearchLinkType.ALBUM, album!!.type)
        assertEquals("4aawyAB9vmqN3uQ7FjRGTy", album.id)

        val playlist = SearchLinkParser.parse("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M")
        assertNotNull(playlist)
        assertEquals(SearchLinkType.PLAYLIST, playlist!!.type)

        val uri = SearchLinkParser.parse("spotify:artist:4YRxDV8wJFPHPTeXepOstw")
        assertNotNull(uri)
        assertEquals(SearchLinkPlatform.SPOTIFY, uri!!.platform)
        assertEquals(SearchLinkType.ARTIST, uri.type)
        assertEquals("4YRxDV8wJFPHPTeXepOstw", uri.id)
    }

    @Test
    fun parsesAppleMusicTrackAlbumPlaylistAndArtist() {
        val song = SearchLinkParser.parse("https://music.apple.com/us/album/chaleya-from-jawan/1702527993?i=1702528000")
        assertNotNull(song)
        assertEquals(SearchLinkPlatform.APPLE_MUSIC, song!!.platform)
        assertEquals(SearchLinkType.TRACK, song.type)
        assertEquals("1702528000", song.id)
        assertEquals("chaleya from jawan", song.fallbackQuery)

        val album = SearchLinkParser.parse("https://music.apple.com/in/album/aashiqui-2/111222333")
        assertNotNull(album)
        assertEquals(SearchLinkType.ALBUM, album!!.type)
        assertEquals("111222333", album.id)

        val playlist = SearchLinkParser.parse("https://music.apple.com/us/playlist/todays-hits/pl.f4d106fed2bd41149aaacabb233eb5eb")
        assertNotNull(playlist)
        assertEquals(SearchLinkType.PLAYLIST, playlist!!.type)

        val artist = SearchLinkParser.parse("https://music.apple.com/us/artist/arijit-singh/484568188")
        assertNotNull(artist)
        assertEquals(SearchLinkType.ARTIST, artist!!.type)
        assertEquals("arijit singh", artist.fallbackQuery)
    }

    @Test
    fun returnsNullForRegularSearchQueries() {
        assertNull(SearchLinkParser.parse(""))
        assertNull(SearchLinkParser.parse("Tum Tak A R Rahman"))
        assertNull(SearchLinkParser.parse("https://example.com/music"))
    }
}
