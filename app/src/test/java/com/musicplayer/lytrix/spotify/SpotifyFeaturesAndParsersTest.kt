package com.musicplayer.lytrix.spotify

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpotifyFeaturesAndParsersTest {

    @Test
    fun manualVersionOverride_persistsAndClearsCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val spotifyId = "spotify_track123"
        SpotifyTrackResolver.clearManualOverride(context, spotifyId)
        assertFalse(SpotifyTrackResolver.isManuallyOverridden(context, spotifyId))
        assertNull(SpotifyTrackResolver.getCurrentMatchId(context, spotifyId))

        SpotifyTrackResolver.saveManualOverride(context, spotifyId, "dQw4w9WgXcQ")
        assertTrue(SpotifyTrackResolver.isManuallyOverridden(context, spotifyId))
        assertEquals("dQw4w9WgXcQ", SpotifyTrackResolver.getCurrentMatchId(context, spotifyId))

        SpotifyTrackResolver.clearManualOverride(context, spotifyId)
        assertFalse(SpotifyTrackResolver.isManuallyOverridden(context, spotifyId))
        assertNull(SpotifyTrackResolver.getCurrentMatchId(context, spotifyId))
    }

    @Test
    fun extractYouTubeVideoId_handlesUrlsAndRawIds() {
        assertEquals("dQw4w9WgXcQ", SpotifyTrackResolver.extractYouTubeVideoId("dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", SpotifyTrackResolver.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RD123"))
        assertEquals("dQw4w9WgXcQ", SpotifyTrackResolver.extractYouTubeVideoId("https://music.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", SpotifyTrackResolver.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=abc"))
        assertEquals("dQw4w9WgXcQ", SpotifyTrackResolver.extractYouTubeVideoId("https://youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", SpotifyTrackResolver.extractYouTubeVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertNull(SpotifyTrackResolver.extractYouTubeVideoId(""))
        assertNull(SpotifyTrackResolver.extractYouTubeVideoId("https://example.com/not-youtube"))
    }

    @Test
    fun parseHomeFeedJson_parsesCompactAndRegularShelves() {
        val sampleJson = JSONObject(
            """
            {
              "data": {
                "home": {
                  "sectionContainer": {
                    "sections": {
                      "items": [
                        {
                          "uri": "spotify:section:shortcuts",
                          "data": {
                            "__typename": "HomeShortsSectionData",
                            "title": { "transformedLabel": "Shortcuts" }
                          },
                          "sectionItems": {
                            "items": [
                              {
                                "uri": "spotify:user:me:collection",
                                "content": {
                                  "uri": "spotify:user:me:collection",
                                  "data": {
                                    "__typename": "PseudoPlaylist",
                                    "name": "Liked Songs"
                                  }
                                }
                              },
                              {
                                "uri": "spotify:playlist:pl123",
                                "content": {
                                  "uri": "spotify:playlist:pl123",
                                  "data": {
                                    "__typename": "Playlist",
                                    "name": "Night Drive",
                                    "ownerV2": { "data": { "name": "Spotify" } },
                                    "images": { "items": [{ "sources": [{ "url": "https://i.scdn.co/image/pl", "width": 300, "height": 300 }] }] }
                                  }
                                }
                              }
                            ]
                          }
                        },
                        {
                          "uri": "spotify:section:made_for_you",
                          "data": {
                            "__typename": "HomeGenericSectionData",
                            "title": { "transformedLabel": "Made For You" }
                          },
                          "sectionItems": {
                            "items": [
                              {
                                "uri": "spotify:album:alb123",
                                "content": {
                                  "uri": "spotify:album:alb123",
                                  "data": {
                                    "__typename": "Album",
                                    "name": "Midnight",
                                    "artists": { "items": [{ "profile": { "name": "The Artist" } }] },
                                    "coverArt": { "sources": [{ "url": "https://i.scdn.co/image/alb", "width": 640, "height": 640 }] }
                                  }
                                }
                              }
                            ]
                          }
                        }
                      ]
                    }
                  }
                }
              }
            }
            """.trimIndent(),
        )

        val shelves = SpotifyRepository.parseHomeFeedJson(sampleJson)
        assertEquals(2, shelves.size)

        assertTrue(shelves[0].isCompactGrid)
        assertEquals("Shortcuts", shelves[0].title)
        assertEquals(2, shelves[0].items.size)
        assertEquals("liked_songs", shelves[0].items[0].id)
        assertEquals("Night Drive", shelves[0].items[1].title)

        assertFalse(shelves[1].isCompactGrid)
        assertEquals("Made For You", shelves[1].title)
        assertEquals(SpotifyCardType.ALBUM, shelves[1].items[0].type)
        assertEquals("The Artist", shelves[1].items[0].subtitle)
    }

    @Test
    fun parseSearchDesktopJson_parsesTracksAlbumsArtistsPlaylists() {
        val sampleJson = JSONObject(
            """
            {
              "data": {
                "searchV2": {
                  "tracksV2": {
                    "items": [
                      {
                        "item": {
                          "uri": "spotify:track:trk1",
                          "data": {
                            "name": "Blinding Lights",
                            "artists": { "items": [{ "profile": { "name": "The Weeknd" } }] },
                            "albumOfTrack": { "coverArt": { "sources": [{ "url": "https://i.scdn.co/image/t1" }] } }
                          }
                        }
                      }
                    ]
                  },
                  "albumsV2": {
                    "items": [
                      {
                        "uri": "spotify:album:a1",
                        "data": {
                          "name": "After Hours",
                          "artists": { "items": [{ "profile": { "name": "The Weeknd" } }] },
                          "coverArt": { "sources": [{ "url": "https://i.scdn.co/image/a1", "width": 300, "height": 300 }] }
                        }
                      }
                    ]
                  },
                  "artists": {
                    "items": [
                      {
                        "uri": "spotify:artist:ar1",
                        "data": {
                          "profile": { "name": "The Weeknd" },
                          "visuals": { "avatarImage": { "sources": [{ "url": "https://i.scdn.co/image/ar1", "width": 300, "height": 300 }] } }
                        }
                      }
                    ]
                  },
                  "playlists": {
                    "items": [
                      {
                        "uri": "spotify:playlist:p1",
                        "data": {
                          "name": "This Is The Weeknd",
                          "ownerV2": { "data": { "name": "Spotify" } },
                          "images": { "items": [{ "sources": [{ "url": "https://i.scdn.co/image/p1", "width": 300, "height": 300 }] }] }
                        }
                      }
                    ]
                  }
                }
              }
            }
            """.trimIndent(),
        )

        val catalog = SpotifyRepository.parseSearchDesktopJson(sampleJson)
        assertFalse(catalog.isEmpty)
        assertEquals(1, catalog.tracks.size)
        assertEquals("spotify_trk1", catalog.tracks[0].id)
        assertEquals("Blinding Lights", catalog.tracks[0].name)
        assertEquals(1, catalog.albums.size)
        assertEquals("After Hours", catalog.albums[0].title)
        assertEquals(1, catalog.artists.size)
        assertEquals(SpotifyCardType.ARTIST, catalog.artists[0].type)
        assertEquals(1, catalog.playlists.size)
        assertEquals("This Is The Weeknd", catalog.playlists[0].title)
    }

    @Test
    fun selectBestYouTubeMatch_prefersOriginalAndPenalizesVariants() {
        val candidates = listOf(
            SpotifyYoutubeCandidate("slow1", "Apna Bana Le (Slowed + Reverb)", "Lofi Channel", 240, ""),
            SpotifyYoutubeCandidate("cov1", "Apna Bana Le Cover", "Random Singer", 210, ""),
            SpotifyYoutubeCandidate("orig1", "Apna Bana Le", "Arijit Singh, Sachin-Jigar", 261, ""),
        )
        val picked = SpotifyTrackResolver.selectBestYouTubeMatch(
            title = "Apna Bana Le",
            artist = "Arijit Singh, Sachin-Jigar",
            candidates = candidates,
        )
        assertEquals("orig1", picked?.id)
    }

    @Test
    fun parseSearchDesktopJson_picksHighestResolutionArtworkUrl() {
        val sampleJson = JSONObject(
            """
            {
              "data": {
                "searchV2": {
                  "tracksV2": {
                    "items": [
                      {
                        "item": {
                          "uri": "spotify:track:hd1",
                          "data": {
                            "name": "Chaleya",
                            "artists": { "items": [{ "profile": { "name": "Arijit Singh" } }] },
                            "albumOfTrack": {
                              "uri": "spotify:album:alb99",
                              "name": "Jawan",
                              "coverArt": {
                                "sources": [
                                  { "url": "https://i.scdn.co/image/small300", "width": 300, "height": 300 },
                                  { "url": "https://i.scdn.co/image/tiny64", "width": 64, "height": 64 },
                                  { "url": "https://i.scdn.co/image/hd640", "width": 640, "height": 640 }
                                ]
                              }
                            }
                          }
                        }
                      }
                    ]
                  }
                }
              }
            }
            """.trimIndent(),
        )

        val catalog = SpotifyRepository.parseSearchDesktopJson(sampleJson)
        assertEquals(1, catalog.tracks.size)
        assertEquals("https://i.scdn.co/image/hd640", catalog.tracks[0].imageUrl)
        assertEquals("spotify_album_alb99", catalog.tracks[0].albumId)
        assertEquals("Jawan", catalog.tracks[0].albumName)
    }

    @Test
    fun applyExploreRowOrderAndVisibility_reordersAndFiltersHiddenRows() {
        val dummyCard = SpotifyCatalogCard("1", "Card", "Sub", "", SpotifyCardType.PLAYLIST)
        val shelves = listOf(
            SpotifyHomeShelf("sec_a", "Shortcuts", true, listOf(dummyCard)),
            SpotifyHomeShelf("sec_b", "New releases", false, listOf(dummyCard)),
            SpotifyHomeShelf("sec_c", "Your mixes", false, listOf(dummyCard)),
        )
        val ordered = SpotifyRepository.applyExploreRowOrderAndVisibility(
            shelves = shelves,
            savedOrder = listOf("sec_c", "sec_a", "sec_b"),
            hiddenRows = setOf("sec_b"),
        )
        assertEquals(listOf("sec_c", "sec_a"), ordered.map { it.id })
    }

    @Test
    fun parseGqlTrack_ignoresEpisodesAndDetectsUnplayableTracks() {
        val episodeObj = JSONObject("""{"name":"Podcast Ep","artists":{"items":[]}}""")
        assertNull(
            SpotifyRepository.parseGqlTrack(
                trackData = episodeObj,
                uriOverride = "spotify:episode:ep123",
            ),
        )

        val unplayableObj = JSONObject(
            """
            {
              "name": "Unavailable Song",
              "playability": { "playable": false },
              "artists": { "items": [{ "profile": { "name": "Some Artist" } }] }
            }
            """.trimIndent(),
        )
        val parsed = SpotifyRepository.parseGqlTrack(
            trackData = unplayableObj,
            uriOverride = "spotify:track:unp99",
        )
        assertEquals("spotify_unp99", parsed?.id)
        assertFalse(SpotifyRepository.isGqlTrackPlayable(unplayableObj))
    }

    @Test
    fun selectBestYouTubeMatch_rejectsUnrelatedCandidatesAsMissing() {
        val candidates = listOf(
            SpotifyYoutubeCandidate("bad1", "Completely Different Song", "Random Creator", 190, ""),
            SpotifyYoutubeCandidate("bad2", "Cooking Recipe Vlog", "Kitchen Studio", 420, ""),
        )
        val picked = SpotifyTrackResolver.selectBestYouTubeMatch(
            title = "Secret Rare Track",
            artist = "Obscure Indie Artist",
            candidates = candidates,
        )
        assertNull(picked)
    }

    @Test
    fun selectBestYouTubeMatch_rejectsSameArtistWrongSong() {
        val candidates = listOf(
            SpotifyYoutubeCandidate("wrong1", "Kesariya", "Arijit Singh", 250, ""),
            SpotifyYoutubeCandidate("wrong2", "Hawayein", "Arijit Singh, Pritam", 290, ""),
        )
        val picked = SpotifyTrackResolver.selectBestYouTubeMatch(
            title = "Rare Unreleased Ballad",
            artist = "Arijit Singh",
            candidates = candidates,
        )
        assertNull(picked)
    }

    @Test
    fun matcherVersion_invalidatesLegacyAutoMatchAndMissingFlag_whilePreservingManualOverride() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("spotify_yt_matches", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val staleAutoId = "legacyTrack123"
        val manualTrackId = "manualTrack456"
        val currentAutoId = "currentTrack789"

        // Simulate legacy unversioned auto-match + legacy missing flag
        prefs.edit()
            .putString(staleAutoId, "oldBadYtId11")
            .putBoolean("missing_staleMissing1", true)
            // Current-version auto-match
            .putString(currentAutoId, "validYtId222")
            .putInt("ver_$currentAutoId", SpotifyTrackResolver.MATCHER_VERSION)
            .commit()

        SpotifyTrackResolver.saveManualOverride(context, manualTrackId, "manualYtId33")
        // Simulate missing version key on manual override edge case
        prefs.edit().remove("ver_$manualTrackId").commit()

        assertNull(SpotifyTrackResolver.getCurrentMatchId(context, staleAutoId))
        assertFalse(SpotifyTrackResolver.isKnownMissingOnYouTube(context, "staleMissing1"))
        assertTrue(SpotifyTrackResolver.collectMissingOnYouTubeIds(context, listOf("spotify_staleMissing1")).isEmpty())
        assertEquals("validYtId222", SpotifyTrackResolver.getCurrentMatchId(context, currentAutoId))
        assertEquals("manualYtId33", SpotifyTrackResolver.getCurrentMatchId(context, "spotify_$manualTrackId"))
    }

    @Test
    fun meldTrackMatcher_rejectsDurationMismatchAndVersionMarkers_andBuildsSearchPlan() {
        val query = com.musicplayer.lytrix.spotify.match.MatchQuery(
            title = "Zaalima (From \"Raees\")",
            artists = listOf("Arijit Singh", "Harshdeep Kaur"),
            durationMs = 299_000L,
        )
        val plan = com.musicplayer.lytrix.spotify.match.buildSearchPlan(query, includeIsrc = false)
            .filter { it.scope == com.musicplayer.lytrix.spotify.match.SearchScope.SONGS }
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.all { it.scope == com.musicplayer.lytrix.spotify.match.SearchScope.SONGS })

        // > 45s duration mismatch rejected even with identical title & artist
        val wrongDuration = com.musicplayer.lytrix.spotify.match.MatchCandidate(
            id = "badDur11111",
            title = "Zaalima",
            artists = listOf("Arijit Singh", "Harshdeep Kaur"),
            durationMs = 420_000L,
        )
        assertNull(com.musicplayer.lytrix.spotify.match.TrackMatcher.best(query, listOf(wrongDuration)))

        // One-sided Karaoke/Slowed rejected
        val karaoke = com.musicplayer.lytrix.spotify.match.MatchCandidate(
            id = "badKar11111",
            title = "Zaalima (Karaoke Version)",
            artists = listOf("Arijit Singh"),
            durationMs = 299_000L,
        )
        assertNull(com.musicplayer.lytrix.spotify.match.TrackMatcher.best(query, listOf(karaoke)))

        // Exact matching audio accepted with HIGH confidence
        val exact = com.musicplayer.lytrix.spotify.match.MatchCandidate(
            id = "goodId11111",
            title = "Zaalima",
            artists = listOf("Arijit Singh", "Harshdeep Kaur"),
            durationMs = 298_000L,
        )
        val picked = com.musicplayer.lytrix.spotify.match.TrackMatcher.best(query, listOf(wrongDuration, karaoke, exact))
        assertEquals("goodId11111", picked?.candidate?.id)
        assertEquals(com.musicplayer.lytrix.spotify.match.MatchConfidence.HIGH, picked?.score?.confidence)
    }

    @Test
    fun missingTrackCache_respectsSevenDayTtl() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("spotify_yt_matches", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val now = System.currentTimeMillis()
        val eightDaysAgo = now - (8L * 24L * 60L * 60L * 1000L)
        prefs.edit()
            .putBoolean("missing_freshMiss", true)
            .putLong("missing_ts_freshMiss", now)
            .putInt("ver_freshMiss", SpotifyTrackResolver.MATCHER_VERSION)
            .putBoolean("missing_expiredMiss", true)
            .putLong("missing_ts_expiredMiss", eightDaysAgo)
            .putInt("ver_expiredMiss", SpotifyTrackResolver.MATCHER_VERSION)
            .commit()

        assertTrue(SpotifyTrackResolver.isKnownMissingOnYouTube(context, "spotify_freshMiss"))
        assertFalse(SpotifyTrackResolver.isKnownMissingOnYouTube(context, "spotify_expiredMiss"))
    }

    @Test
    fun ytMusicTrack_preservesExplicitBadgeFlag() {
        val explicitSong = com.musicplayer.lytrix.ui.PlayerViewModel.YtMusicTrack(
            id = "yt1",
            title = "Explicit Song",
            artist = "Artist",
            thumbnailUrl = "",
            explicit = true,
        )
        val cleanSong = com.musicplayer.lytrix.ui.PlayerViewModel.YtMusicTrack(
            id = "yt2",
            title = "Clean Song",
            artist = "Artist",
            thumbnailUrl = "",
        )
        assertTrue(explicitSong.explicit)
        assertFalse(cleanSong.explicit)
    }

    @Test
    fun spotifyPlainText_stripsMarkupAndDecodesEntitiesWhilePreservingHearts() {
        val raw = "Check out <a href=\"spotify:playlist:123\">Top Hits</a> &amp; more<br/>Love &lt;3 &#x27;26"
        assertEquals("Check out Top Hits & more\nLove <3 '26", SpotifyRepository.spotifyPlainText(raw))
        assertEquals("Keep <3 intact", SpotifyRepository.spotifyPlainText("Keep <3 intact"))
    }

    @Test
    fun collectMissingOnYouTubeIds_doesNotBlockSpotifyUnplayableTracks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tracks = listOf(
            com.musicplayer.lytrix.model.JioSaavnSong("spotify_removed1", "Old Hit", "Artist", "", ""),
        )
        val missing = SpotifyRepository.collectMissingOnYouTubeIds(
            context = context,
            tracks = tracks,
            unplayableIds = setOf("spotify_removed1"),
        )
        assertFalse("spotify_removed1" in missing)
    }

    @Test
    fun spotifyHashSync_rejectsStaleRegistryOlderThanBundled() {
        val staleJson = """
            {
              "schema_version": 1,
              "last_updated": "2025-01-01T00:00:00Z",
              "operations": {
                "fetchPlaylist": {
                  "hash": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
                }
              }
            }
        """.trimIndent()
        val applied = com.musicplayer.lytrix.spotify.sync.SpotifyHashSync.parseAndApply(
            staleJson,
            com.musicplayer.lytrix.spotify.sync.SpotifyHashProvider.HashSource.CACHED,
        )
        assertFalse(applied)
    }
}
