package com.musicplayer.lytrix.ui.screens.library

import com.musicplayer.lytrix.model.JioSaavnSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoverLibraryMathTest {

    @Test
    fun `auto collections show on All and Playlists only when spotifyOnly is false`() {
        assertTrue(DiscoverLibraryMath.shouldShowAutoCollections(null, spotifyOnly = false))
        assertTrue(DiscoverLibraryMath.shouldShowAutoCollections(DiscoverLibraryFilter.PLAYLISTS, spotifyOnly = false))
        assertFalse(DiscoverLibraryMath.shouldShowAutoCollections(null, spotifyOnly = true))
        assertFalse(DiscoverLibraryMath.shouldShowAutoCollections(DiscoverLibraryFilter.ALBUMS, spotifyOnly = false))
    }

    @Test
    fun `spotify liked card shows when connected on All, Playlists, or spotifyOnly Songs`() {
        assertFalse(DiscoverLibraryMath.shouldShowSpotifyLikedCard(false, null, false))
        assertTrue(DiscoverLibraryMath.shouldShowSpotifyLikedCard(true, null, false))
        assertTrue(DiscoverLibraryMath.shouldShowSpotifyLikedCard(true, DiscoverLibraryFilter.PLAYLISTS, false))
        assertFalse(DiscoverLibraryMath.shouldShowSpotifyLikedCard(true, DiscoverLibraryFilter.SONGS, false))
        assertTrue(DiscoverLibraryMath.shouldShowSpotifyLikedCard(true, DiscoverLibraryFilter.SONGS, true))
    }

    @Test
    fun `collections keep pinned first and obey spotifyOnly and ascending descending name sort`() {
        val items = listOf(
            DiscoverCollectionEntry("Zebra", "", 10, "YouTube", 300L, isAlbum = false, isPinned = false),
            DiscoverCollectionEntry("Alpha Spotify", "", 5, "Spotify", 100L, isAlbum = false, isPinned = false),
            DiscoverCollectionEntry("Pinned Mix", "", 20, "Spotify", 200L, isAlbum = false, isPinned = true),
        )

        val ascAll = DiscoverLibraryMath.filterAndSortCollections(
            items = items,
            query = "",
            spotifyOnly = false,
            sort = DiscoverLibrarySort.NAME,
            ascending = true,
        )
        assertEquals(listOf("Pinned Mix", "Alpha Spotify", "Zebra"), ascAll.map { it.name })

        val descSpotify = DiscoverLibraryMath.filterAndSortCollections(
            items = items,
            query = "",
            spotifyOnly = true,
            sort = DiscoverLibrarySort.NAME,
            ascending = false,
        )
        assertEquals(listOf("Pinned Mix", "Alpha Spotify"), descSpotify.map { it.name })
    }

    @Test
    fun `songs filter supports spotifyOnly, search query, and asc desc sorting`() {
        val liked = listOf(
            JioSaavnSong("yt_1", "Beta", "Zed", "https://yt.img/1.jpg", ""),
            JioSaavnSong("s_1", "Alpha", "Amy", "https://c.saavncdn.com/1.jpg", ""),
        )
        val spotify = listOf(
            JioSaavnSong("spotify_1", "Gamma", "Ben", "https://i.scdn.co/1.jpg", ""),
        )

        val spotifyOnlyResult = DiscoverLibraryMath.filterAndSortSongs(
            likedSongs = liked,
            downloadedSongs = emptyList(),
            spotifyLikedSongs = spotify,
            sourceFilter = "All Songs",
            spotifyOnly = true,
            query = "",
            sort = DiscoverLibrarySort.NAME,
            ascending = true,
        )
        assertEquals(listOf("Gamma"), spotifyOnlyResult.map { it.name })

        val artistAsc = DiscoverLibraryMath.filterAndSortSongs(
            likedSongs = liked,
            downloadedSongs = emptyList(),
            spotifyLikedSongs = spotify,
            sourceFilter = "All Songs",
            spotifyOnly = false,
            query = "",
            sort = DiscoverLibrarySort.ARTIST,
            ascending = true,
        )
        assertEquals(listOf("Alpha", "Gamma", "Beta"), artistAsc.map { it.name })
    }

    @Test
    fun `recently played sort orders Spotify and YouTube collections together by lastPlayedTimeMs`() {
        val items = listOf(
            DiscoverCollectionEntry("YT Old", "", 10, "YouTube", 500L, isAlbum = false, lastPlayedTimeMs = 1_000L),
            DiscoverCollectionEntry("Spotify Played Now", "", 25, "Spotify", 100L, isAlbum = false, lastPlayedTimeMs = 9_000L),
            DiscoverCollectionEntry("YT Mid", "", 15, "YouTube", 200L, isAlbum = false, lastPlayedTimeMs = 5_000L),
        )
        val desc = DiscoverLibraryMath.filterAndSortCollections(
            items = items,
            query = "",
            spotifyOnly = false,
            sort = DiscoverLibrarySort.RECENTLY_PLAYED,
            ascending = false,
        )
        assertEquals(listOf("Spotify Played Now", "YT Mid", "YT Old"), desc.map { it.name })
    }
}
