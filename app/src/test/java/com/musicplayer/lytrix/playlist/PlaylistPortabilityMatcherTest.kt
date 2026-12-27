package com.musicplayer.lytrix.playlist

import com.musicplayer.lytrix.innertube.models.Artist
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.spotify.match.CandidateKind
import com.musicplayer.lytrix.spotify.match.MatchCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistPortabilityMatcherTest {

    @Test
    fun selectsOriginalOverRemixSlowedKaraokeAndCover() {
        val track = PortableTrack(
            title = "Blinding Lights",
            artist = "The Weeknd",
            album = "After Hours",
            durationSec = 200
        )
        val candidates = listOf(
            MatchCandidate(
                id = "remix_1",
                title = "Blinding Lights (Slowed + Reverb)",
                artists = listOf("The Weeknd"),
                durationMs = 235_000L,
                kind = CandidateKind.SONG
            ),
            MatchCandidate(
                id = "karaoke_1",
                title = "Blinding Lights (Karaoke Version)",
                artists = listOf("Sing2Music"),
                durationMs = 200_000L,
                kind = CandidateKind.SONG
            ),
            MatchCandidate(
                id = "cover_1",
                title = "Blinding Lights (Acoustic Cover)",
                artists = listOf("Random Artist"),
                durationMs = 202_000L,
                kind = CandidateKind.SONG
            ),
            MatchCandidate(
                id = "orig_1",
                title = "Blinding Lights",
                artists = listOf("The Weeknd"),
                album = "After Hours",
                durationMs = 200_000L,
                kind = CandidateKind.SONG
            )
        )

        val picked = PlaylistPortabilityManager.selectBestCandidate(track, candidates)
        assertNotNull(picked)
        assertEquals("orig_1", picked?.id)
    }

    @Test
    fun rejectsWrongArtistOrLargeDurationMismatch() {
        val track = PortableTrack(
            title = "Tum Hi Ho",
            artist = "Arijit Singh",
            durationSec = 262
        )
        val candidates = listOf(
            MatchCandidate(
                id = "wrong_artist",
                title = "Tum Hi Ho",
                artists = listOf("Unknown Cover Band"),
                durationMs = 262_000L,
                kind = CandidateKind.SONG
            ),
            MatchCandidate(
                id = "too_long",
                title = "Tum Hi Ho",
                artists = listOf("Arijit Singh"),
                durationMs = 360_000L,
                kind = CandidateKind.SONG
            )
        )

        val picked = PlaylistPortabilityManager.selectBestCandidate(track, candidates)
        assertNull(picked)
    }

    @Test
    fun matchesOriginalWhenImportDurationIsUnknown() {
        val track = PortableTrack(
            title = "Kesariya",
            artist = "Arijit Singh",
            durationSec = 0
        )
        val candidates = listOf(
            MatchCandidate(
                id = "remix_k",
                title = "Kesariya (DJ Remix)",
                artists = listOf("Arijit Singh"),
                durationMs = 240_000L,
                kind = CandidateKind.SONG
            ),
            MatchCandidate(
                id = "orig_k",
                title = "Kesariya",
                artists = listOf("Pritam, Arijit Singh"),
                durationMs = 268_000L,
                kind = CandidateKind.SONG
            )
        )

        val picked = PlaylistPortabilityManager.selectBestCandidate(track, candidates)
        assertEquals("orig_k", picked?.id)
    }

    @Test
    fun selectBestImportMatchMapsSongItemDurationSecondsAndPrefersOriginal() {
        val track = PortableTrack(
            title = "Apna Bana Le",
            artist = "Arijit Singh",
            durationSec = 261
        )
        val items = listOf(
            SongItem(
                id = "sped_up",
                title = "Apna Bana Le (Sped Up)",
                artists = listOf(Artist(name = "Arijit Singh", id = "a1")),
                duration = 215,
                thumbnail = "https://example.com/1.jpg"
            ),
            SongItem(
                id = "exact_orig",
                title = "Apna Bana Le",
                artists = listOf(Artist(name = "Sachin-Jigar", id = "a2"), Artist(name = "Arijit Singh", id = "a1")),
                duration = 261,
                thumbnail = "https://example.com/2.jpg"
            )
        )

        val picked = PlaylistPortabilityManager.selectBestImportMatch(track, items)
        assertEquals("exact_orig", picked?.id)
    }

    @Test
    fun parseCsvSupportsSpotifyExportifyArtistNamesAndDurationMs() {
        val csv = """
            Track URI,Track Name,Artist Name(s),Album Name,Duration (ms)
            spotify:track:abc123,"Believer","Imagine Dragons","Evolve",204347
        """.trimIndent()

        val tracks = PlaylistPortabilityManager.parseCsv(csv)
        assertEquals(1, tracks.size)
        assertEquals("Believer", tracks[0].title)
        assertEquals("Imagine Dragons", tracks[0].artist)
        assertEquals("Evolve", tracks[0].album)
        assertEquals(204, tracks[0].durationSec)
    }

    @Test
    fun findMatchingLocalSongDoesNotMatchDifferentArtistByTitleOnly() {
        val local = listOf(
            PlaylistPortabilityManager.LocalAudioCandidate(
                id = 1L,
                title = "Believer",
                artist = "Completely Different Band",
                album = "Other",
                durationSec = 200,
                path = "/storage/emulated/0/Music/believer.mp3"
            )
        )
        val track = PortableTrack(title = "Believer", artist = "Imagine Dragons", durationSec = 204)
        assertNull(PlaylistPortabilityManager.findMatchingLocalSong(local, track))
    }
}
