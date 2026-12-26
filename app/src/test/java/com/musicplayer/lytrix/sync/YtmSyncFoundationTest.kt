package com.musicplayer.lytrix.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.musicplayer.lytrix.innertube.models.Artist
import com.musicplayer.lytrix.innertube.models.ArtistItem
import com.musicplayer.lytrix.innertube.models.BrowseEndpoint
import com.musicplayer.lytrix.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs
import com.musicplayer.lytrix.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig
import com.musicplayer.lytrix.innertube.models.MusicTwoRowItemRenderer
import com.musicplayer.lytrix.innertube.models.NavigationEndpoint
import com.musicplayer.lytrix.innertube.models.PlaylistItem
import com.musicplayer.lytrix.innertube.models.Run
import com.musicplayer.lytrix.innertube.models.Runs
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.innertube.models.Thumbnail
import com.musicplayer.lytrix.innertube.models.ThumbnailRenderer
import com.musicplayer.lytrix.innertube.models.Thumbnails
import com.musicplayer.lytrix.innertube.pages.LibraryPage
import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YtmSyncFoundationTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        YtmDeletionTracker.resetInMemoryForTest()
        YtmDeletionTracker.clear(context)
        YtmOutbox.clearForAccount(context)
        YtmSyncState.clear()
        runBlocking {
            YoutubePreferencesManager(context).clearAuthData()
        }
        listOf(
            "online_liked_songs",
            "subscribed_artists_prefs",
            "online_playlists_meta",
            "online_albums_meta",
            "online_podcasts_meta",
            "playlist_covers",
            "playlist_time",
            "playlist_source",
            "playlist_ids",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun libraryPage_parsesLibraryArtistTwoRowRenderer_andNormalizesMplaId() {
        val renderer = MusicTwoRowItemRenderer(
            title = Runs(listOf(Run("Arijit Singh", null))),
            subtitle = Runs(listOf(Run("Artist", null))),
            subtitleBadges = null,
            menu = null,
            thumbnailRenderer = ThumbnailRenderer(
                musicThumbnailRenderer = ThumbnailRenderer.MusicThumbnailRenderer(
                    thumbnail = Thumbnails(listOf(Thumbnail("https://example.com/arijit.jpg", 226, 226))),
                ),
            ),
            navigationEndpoint = NavigationEndpoint(
                browseEndpoint = BrowseEndpoint(
                    browseId = "MPLAUC1234567890",
                    browseEndpointContextSupportedConfigs = BrowseEndpointContextSupportedConfigs(
                        browseEndpointContextMusicConfig = BrowseEndpointContextMusicConfig(
                            pageType = BrowseEndpointContextMusicConfig.MUSIC_PAGE_TYPE_LIBRARY_ARTIST,
                        ),
                    ),
                ),
            ),
            thumbnailOverlay = null,
        )

        assertTrue(renderer.isArtist)
        val parsed = LibraryPage.fromMusicTwoRowItemRenderer(renderer) as? ArtistItem
        assertEquals("UC1234567890", parsed?.id)
        assertEquals("Arijit Singh", parsed?.title)
        assertEquals("https://example.com/arijit.jpg", parsed?.thumbnail)
    }

    @Test
    fun deletionTracker_suppressesWithinWindow_andExpiresAfterTenMinutes() {
        val start = 1_000_000L
        YtmDeletionTracker.trackDeletedPlaylist(context, "VLPL_abc", nowMs = start)

        assertTrue(YtmDeletionTracker.isDeleted(context, YtmDeletionTracker.playlistKey("PL_abc"), nowMs = start + 60_000L))
        assertFalse(
            YtmDeletionTracker.isDeleted(
                context,
                YtmDeletionTracker.playlistKey("PL_abc"),
                nowMs = start + YtmDeletionTracker.DELETION_SUPPRESSION_TIMEOUT_MILLIS + 1L,
            ),
        )
    }

    @Test
    fun outbox_deduplicatesOpposingAndSupersededOps_andFlushesSafely() = runBlocking {
        val account = "sync_id|0"
        YtmOutbox.enqueue(context, account, YtmOutboxOpType.LIKE_SONG, "vid1", nowMs = 100L)
        YtmOutbox.enqueue(context, account, YtmOutboxOpType.UNLIKE_SONG, "vid1", nowMs = 200L)
        assertEquals(1, YtmOutbox.pendingCount(context, account))
        assertEquals(YtmOutboxOpType.UNLIKE_SONG, YtmOutbox.pendingEntries(context, account).single().type)

        YtmOutbox.enqueue(context, account, YtmOutboxOpType.RENAME_PLAYLIST, "PL1", extraText = "New Name", nowMs = 300L)
        YtmOutbox.enqueue(context, account, YtmOutboxOpType.DELETE_PLAYLIST, "PL1", nowMs = 400L)
        val entries = YtmOutbox.pendingEntries(context, account)
        assertEquals(2, entries.size)
        assertTrue(entries.any { it.type == YtmOutboxOpType.DELETE_PLAYLIST && it.targetId == "PL1" })

        val executed = mutableListOf<YtmOutboxOpType>()
        // First flush hits IOException on the 2nd item -> pauses without dropping it
        val partialCount = YtmOutbox.flush(
            context = context,
            expectedAccountKey = account,
            isOnline = { true },
            hasSession = { true },
            executor = { entry ->
                if (entry.type == YtmOutboxOpType.DELETE_PLAYLIST) {
                    Result.failure(IOException("offline"))
                } else {
                    executed += entry.type
                    Result.success(Unit)
                }
            },
        )
        assertEquals(1, partialCount)
        assertEquals(1, YtmOutbox.pendingCount(context, account))

        // Next flush completes cleanly
        val secondCount = YtmOutbox.flush(
            context = context,
            expectedAccountKey = account,
            isOnline = { true },
            hasSession = { true },
            executor = { entry ->
                executed += entry.type
                Result.success(Unit)
            },
        )
        assertEquals(1, secondCount)
        assertEquals(0, YtmOutbox.pendingCount(context, account))
        assertEquals(listOf(YtmOutboxOpType.UNLIKE_SONG, YtmOutboxOpType.DELETE_PLAYLIST), executed)
    }

    @Test
    fun syncManager_preservesPreLoginSaves_appliesTtl_andRestoresPreLoginOnLogout() = runBlocking {
        // 1. User liked song "local_and_ytm" BEFORE logging in (no isYtmSync flag)
        val likedPrefs = context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
        val preLoginJson = JSONObject().apply {
            put("id", "local_and_ytm")
            put("name", "Pre-Login Song")
            put("artist", "Artist")
            put("imageUrl", "")
        }
        likedPrefs.edit()
            .putStringSet("liked_ids", setOf("local_and_ytm"))
            .putString("song_data_local_and_ytm", preLoginJson.toString())
            .commit()

        // 2. Save Google auth & enable sync
        val prefMgr = YoutubePreferencesManager(context)
        prefMgr.saveAuthData(
            cookie = "SAPISID=test",
            visitorData = "Cgt123",
            dataSyncId = "ds_1",
            authUser = "0",
            accountName = "Tester",
            accountEmail = "tester@example.com",
            accountChannelHandle = "@tester",
        )
        prefMgr.setYtmSync(true)

        var fetchCount = 0
        val fetcher = YoutubeSyncManager.LibraryCategoryFetcher { browseId ->
            fetchCount++
            when (browseId) {
                "FEmusic_liked_videos" -> Result.success(
                    listOf(
                        SongItem(
                            id = "local_and_ytm",
                            title = "Pre-Login Song",
                            artists = listOf(Artist("Artist", "UC1")),
                            thumbnail = "https://img/1.jpg",
                            explicit = false,
                        ),
                        SongItem(
                            id = "remote_only",
                            title = "Remote Song",
                            artists = listOf(Artist("Artist 2", "UC2")),
                            thumbnail = "https://img/2.jpg",
                            explicit = false,
                        ),
                    ),
                )
                "FEmusic_liked_playlists" -> Result.success(
                    listOf(
                        PlaylistItem(
                            id = "PL_sync",
                            title = "My YTM Mix",
                            author = Artist("Me", null),
                            songCountText = "12 songs",
                            thumbnail = "https://img/pl.jpg",
                            playEndpoint = null,
                            shuffleEndpoint = null,
                            radioEndpoint = null,
                            isEditable = true,
                        ),
                    ),
                )
                "FEmusic_library_corpus_artists" -> Result.success(
                    listOf(
                        ArtistItem(
                            id = "UC999",
                            title = "Synced Artist",
                            thumbnail = "https://img/art.jpg",
                            shuffleEndpoint = null,
                            radioEndpoint = null,
                        ),
                    ),
                )
                else -> Result.success(emptyList())
            }
        }

        val synced = YoutubeSyncManager.syncAllInternal(
            context = context,
            force = false,
            hasSession = { true },
            fetcher = fetcher,
            outboxFlush = { 0 },
            nowMs = 1_000_000L,
        )
        assertTrue(synced)
        assertEquals(6, fetchCount)

        // Verify liked songs, playlist lazy metadata, and artist arrived
        val likedIdsAfter = likedPrefs.getStringSet("liked_ids", emptySet()) ?: emptySet()
        assertTrue("local_and_ytm" in likedIdsAfter)
        assertTrue("remote_only" in likedIdsAfter)
        assertTrue(JSONObject(likedPrefs.getString("song_data_local_and_ytm", "{}")!!).optBoolean("wasSavedLocally"))

        val artistPrefs = context.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)
        assertTrue("UC999" in (artistPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()))

        val plMeta = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
        assertTrue("My YTM Mix" in (plMeta.getStringSet("names", emptySet()) ?: emptySet()))
        assertEquals(12, plMeta.getInt("count_My YTM Mix", 0))
        assertTrue(plMeta.getBoolean("editable_My YTM Mix", false))

        // 3. Calling syncAll within 5-min TTL skips remote fetch
        val skippedByTtl = YoutubeSyncManager.syncAllInternal(
            context = context,
            force = false,
            hasSession = { true },
            fetcher = fetcher,
            outboxFlush = { 0 },
            nowMs = 1_060_000L,
        )
        assertFalse(skippedByTtl)
        assertEquals(6, fetchCount)

        // 3b. Turning Auto-sync OFF pauses sync WITHOUT clearing cached YTM items (Meld/Metrolist style)
        prefMgr.setYtmSync(false)
        val pausedResult = YoutubeSyncManager.syncAllInternal(
            context = context,
            force = true,
            hasSession = { true },
            fetcher = fetcher,
            outboxFlush = { 0 },
            playbackFlush = { 0 },
            nowMs = 1_500_000L,
        )
        assertFalse(pausedResult)
        assertEquals(6, fetchCount)
        assertTrue("remote_only" in (likedPrefs.getStringSet("liked_ids", emptySet()) ?: emptySet()))
        assertTrue("My YTM Mix" in (plMeta.getStringSet("names", emptySet()) ?: emptySet()))

        // 4. Logout / clearYtmSyncData preserves pre-login song while removing remote-only items
        YoutubeSyncManager.clearYtmSyncData(context)
        val likedAfterLogout = likedPrefs.getStringSet("liked_ids", emptySet()) ?: emptySet()
        assertEquals(setOf("local_and_ytm"), likedAfterLogout)
        assertFalse(JSONObject(likedPrefs.getString("song_data_local_and_ytm", "{}")!!).optBoolean("isYtmSync", false))
        assertTrue((artistPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()).isEmpty())
        assertTrue((plMeta.getStringSet("names", emptySet()) ?: emptySet()).isEmpty())
    }
}
