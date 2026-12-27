package com.musicplayer.lytrix.innertube.pages

import com.musicplayer.lytrix.innertube.models.AlbumItem
import com.musicplayer.lytrix.innertube.models.AlbumReleaseType
import com.musicplayer.lytrix.innertube.models.Artist
import com.musicplayer.lytrix.innertube.models.ArtistItem
import com.musicplayer.lytrix.innertube.models.BrowseEndpoint
import com.musicplayer.lytrix.innertube.models.EpisodeItem
import com.musicplayer.lytrix.innertube.models.NavigationEndpoint
import com.musicplayer.lytrix.innertube.models.PlaylistItem
import com.musicplayer.lytrix.innertube.models.PodcastItem
import com.musicplayer.lytrix.innertube.models.Run
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.innertube.models.WatchEndpoint
import com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs
import com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig
import com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_OMV
import com.musicplayer.lytrix.innertube.models.YTItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchSummaryAndAlbumTypeTest {

    private fun song(id: String, title: String, isVideo: Boolean = false) = SongItem(
        id = id,
        title = title,
        artists = listOf(Artist("Maanu", "UC1")),
        thumbnail = "https://img/t.jpg",
        endpoint = if (isVideo) {
            WatchEndpoint(
                videoId = id,
                watchEndpointMusicSupportedConfigs = WatchEndpointMusicSupportedConfigs(
                    watchEndpointMusicConfig = WatchEndpointMusicConfig(
                        musicVideoType = MUSIC_VIDEO_TYPE_OMV,
                    ),
                ),
            )
        } else {
            WatchEndpoint(videoId = id)
        },
    )

    private fun album(id: String, type: AlbumReleaseType = AlbumReleaseType.ALBUM) = AlbumItem(
        browseId = id,
        playlistId = "OLAK_$id",
        title = "Album $id",
        artists = listOf(Artist("Dream Reverb", "UC2")),
        year = 2026,
        thumbnail = "https://img/a.jpg",
        releaseType = type,
    )

    @Test
    fun parseAlbumReleaseType_detectsSingleEpAndAlbum() {
        val singleGroups = listOf(
            listOf(Run(text = "Single", navigationEndpoint = null)),
            listOf(Run(text = "Dream Reverb", navigationEndpoint = NavigationEndpoint(browseEndpoint = BrowseEndpoint(browseId = "UC1")))),
            listOf(Run(text = "2026", navigationEndpoint = null)),
        )
        assertEquals(AlbumReleaseType.SINGLE, parseAlbumReleaseType(singleGroups))

        val epGroups = listOf(
            listOf(Run(text = "EP", navigationEndpoint = null)),
            listOf(Run(text = "Some Artist", navigationEndpoint = null)),
            listOf(Run(text = "2025", navigationEndpoint = null)),
        )
        assertEquals(AlbumReleaseType.EP, parseAlbumReleaseType(epGroups))

        val albumGroups = listOf(
            listOf(Run(text = "Album", navigationEndpoint = null)),
            listOf(Run(text = "Some Artist", navigationEndpoint = null)),
            listOf(Run(text = "2024", navigationEndpoint = null)),
        )
        assertEquals(AlbumReleaseType.ALBUM, parseAlbumReleaseType(albumGroups))

        // Artist named "Single" with a browseEndpoint must NOT trigger SINGLE releaseType
        val falsePositive = listOf(
            listOf(Run(text = "Single", navigationEndpoint = NavigationEndpoint(browseEndpoint = BrowseEndpoint(browseId = "UC9")))),
            listOf(Run(text = "2024", navigationEndpoint = null)),
        )
        assertEquals(AlbumReleaseType.ALBUM, parseAlbumReleaseType(falsePositive))
    }

    @Test
    fun buildOrderedSummaries_keepsOnlyCardShelfInTopResultsAndGroupsCategoriesInMetrolistOrder() {
        val topCard = song("top1", "Jhol")
        val flatSong = song("s1", "Jhol (Acoustic)")
        val flatVideo = song("v1", "Jhol AMV", isVideo = true)
        val flatSingle = album("a1", AlbumReleaseType.SINGLE)
        val flatArtist = ArtistItem(id = "art1", title = "Maanu", thumbnail = "https://img/art.jpg", shuffleEndpoint = null, radioEndpoint = null)
        val flatPlaylist = PlaylistItem(id = "pl1", title = "Pakistani Pop", author = Artist("YouTube Music", null), songCountText = "121 songs", thumbnail = "https://img/pl.jpg", playEndpoint = null, shuffleEndpoint = null, radioEndpoint = null)
        val flatPodcast = PodcastItem(id = "MPSP1", title = "Melodious Quran", author = Artist("Lofi Quran", null), thumbnail = "https://img/pod.jpg")
        val flatEpisode = EpisodeItem(id = "ep1", title = "Ep 1", author = Artist("Host", null), thumbnail = "https://img/ep.jpg")
        val flatProfile = ArtistItem(id = "prof1", title = "Random User", thumbnail = "https://img/u.jpg", shuffleEndpoint = null, radioEndpoint = null, isProfile = true)

        val allItems: List<Pair<YTItem, String?>> = listOf(
            topCard to "Top result",
            flatEpisode to "Episode",
            flatPodcast to "Podcast",
            flatPlaylist to "Playlist",
            flatArtist to "Artist",
            flatSingle to "Single",
            flatVideo to "Video",
            flatSong to "Song",
            flatProfile to "Profile",
        )

        val apiShelves = listOf(
            SearchSummary("Profiles", listOf(flatProfile)),
            SearchSummary("Community playlists", listOf(flatPlaylist, PlaylistItem(id = "pl2", title = "Chill I-Pop", author = Artist("YouTube Music", null), songCountText = "77 songs", thumbnail = null, playEndpoint = null, shuffleEndpoint = null, radioEndpoint = null))),
        )

        val summaries = SearchSummaryPage.buildOrderedSummaries(allItems, apiShelves)
        assertEquals(
            listOf("Top results", "Songs", "Videos", "Albums", "Artists", "Playlists", "Podcasts", "Episodes"),
            summaries.map { it.title },
        )
        assertTrue(summaries.first().isTopResult)
        assertEquals(listOf("top1"), summaries.first().items.map { it.id })
        // Duplicate playlist pl1 merged once, pl2 appended
        assertEquals(listOf("pl1", "pl2"), summaries.first { it.title == "Playlists" }.items.map { it.id })
    }

    @Test
    fun buildOrderedSummaries_infersCategoriesWhenLabelsMissing() {
        val unlabeled: List<Pair<YTItem, String?>> = listOf(
            song("v1", "MV", isVideo = true) to null,
            song("s1", "Audio") to null,
            album("a1", AlbumReleaseType.EP) to null,
        )
        val summaries = SearchSummaryPage.buildOrderedSummaries(unlabeled, emptyList())
        assertEquals(listOf("Songs", "Videos", "Albums"), summaries.map { it.title })
    }
}
