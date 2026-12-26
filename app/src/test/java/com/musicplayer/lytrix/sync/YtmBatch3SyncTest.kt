package com.musicplayer.lytrix.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager
import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager
import com.musicplayer.lytrix.ui.generateBackupData
import com.musicplayer.lytrix.ui.mergeBackupData
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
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
class YtmBatch3SyncTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        YouTube.cookie = null
        YtmDeletionTracker.resetInMemoryForTest()
        YtmDeletionTracker.clear(context)
        YtmOutbox.clearForAccount(context)
        YtmSyncState.clear()
        YtmSyncState.dismissExpiredSessionNotice()
        runBlocking {
            YoutubePreferencesManager(context).clearAuthData()
            val privacy = PrivacyPreferencesManager(context)
            privacy.setPauseListenHistory(false)
            privacy.setQueueYouTubeHistoryWhenOffline(true)
        }
        listOf(
            "ytm_playback_reports_prefs",
            "online_liked_songs",
            "online_playlists_meta",
            "online_albums_meta",
            "online_podcasts_meta",
            "playlist_source",
            "playlist_ids",
            "playlist_covers",
            "playlist_time",
            "subscribed_artists_prefs",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    private suspend fun signInTestUser(): String {
        val prefMgr = YoutubePreferencesManager(context)
        prefMgr.saveAuthData(
            cookie = "SAPISID=test_cookie",
            visitorData = "Cgt123",
            dataSyncId = "ds_batch3",
            authUser = "0",
            accountName = "Tester",
            accountEmail = "tester@example.com",
            accountChannelHandle = "@tester",
        )
        prefMgr.setYtmSync(true)
        YouTube.cookie = "SAPISID=test_cookie"
        return prefMgr.currentAccountKey()
    }

    @Test
    fun playbackReportStore_respectsPrivacyGuards_queuesOfflineAndFlushes() = runBlocking {
        // 1. Signed out -> skipped, nothing queued
        assertFalse(
            YtmPlaybackReportStore.recordOrEnqueuePlaybackInternal(
                context = context,
                videoId = "dQw4w9WgXcQ",
                playlistId = null,
                playbackUrl = "https://s.youtube.com/api/stats/playback?v=dQw4w9WgXcQ",
                hasSession = { false },
            ),
        )
        assertEquals(0, YtmPlaybackReportStore.pendingCount(context))

        val accountKey = signInTestUser()

        // 2. Podcast / Audiobook / Show -> NEVER reported or queued
        assertFalse(
            YtmPlaybackReportStore.recordOrEnqueuePlaybackInternal(
                context = context,
                videoId = "dQw4w9WgXcQ",
                playlistId = null,
                playbackUrl = "https://s.youtube.com/api/stats/playback?v=dQw4w9WgXcQ",
                isShowOrLocal = true,
                hasSession = { true },
            ),
        )
        assertEquals(0, YtmPlaybackReportStore.pendingCount(context))

        // 3. Pause online listen history -> NEVER reported or queued
        PrivacyPreferencesManager(context).setPauseListenHistory(true)
        assertFalse(
            YtmPlaybackReportStore.recordOrEnqueuePlaybackInternal(
                context = context,
                videoId = "dQw4w9WgXcQ",
                playlistId = null,
                playbackUrl = "https://s.youtube.com/api/stats/playback?v=dQw4w9WgXcQ",
                hasSession = { true },
            ),
        )
        assertEquals(0, YtmPlaybackReportStore.pendingCount(context))
        PrivacyPreferencesManager(context).setPauseListenHistory(false)

        // 4. Transport failure with offline queueing enabled -> queued under accountKey
        val now = 1_000_000L
        assertFalse(
            YtmPlaybackReportStore.recordOrEnqueuePlaybackInternal(
                context = context,
                videoId = "dQw4w9WgXcQ",
                playlistId = "PL123",
                playbackUrl = "https://s.youtube.com/api/stats/playback?v=dQw4w9WgXcQ",
                hasSession = { true },
                reporter = { _, _ -> Result.failure(IOException("offline")) },
                nowMs = now,
            ),
        )
        assertEquals(1, YtmPlaybackReportStore.pendingCount(context, accountKey))

        // 5. Offline queueing disabled -> does NOT enqueue
        PrivacyPreferencesManager(context).setQueueYouTubeHistoryWhenOffline(false)
        assertFalse(
            YtmPlaybackReportStore.recordOrEnqueuePlaybackInternal(
                context = context,
                videoId = "3xMHXmedL5R",
                playlistId = null,
                playbackUrl = "https://s.youtube.com/api/stats/playback?v=3xMHXmedL5R",
                hasSession = { true },
                reporter = { _, _ -> Result.failure(IOException("offline")) },
                nowMs = now,
            ),
        )
        assertEquals(1, YtmPlaybackReportStore.pendingCount(context, accountKey))

        // 6. Flush after backoff elapses -> succeeds and drains queue
        val flushedUrls = mutableListOf<String>()
        val flushedCount = YtmPlaybackReportStore.flushInternal(
            context = context,
            accountKey = accountKey,
            hasSession = { true },
            reporter = { _, url ->
                flushedUrls += url
                Result.success(Unit)
            },
            nowMs = now + 60_000L,
        )
        assertEquals(1, flushedCount)
        assertEquals(listOf("https://s.youtube.com/api/stats/playback?v=dQw4w9WgXcQ"), flushedUrls)
        assertEquals(0, YtmPlaybackReportStore.pendingCount(context, accountKey))
    }

    @Test
    fun backupGenerationAndMerge_excludesRemoteYtmSync_preservesPreLoginAndCustom() = runBlocking {
        val likedPrefs = context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
        likedPrefs.edit()
            .putStringSet("liked_ids", setOf("remoteSong11", "preLogin111", "wasLocal111", "spotify_abc"))
            .putString("song_data_remoteSong11", JSONObject().put("id", "remoteSong11").put("isYtmSync", true).toString())
            .putString("song_data_preLogin111", JSONObject().put("id", "preLogin111").toString())
            .putString(
                "song_data_wasLocal111",
                JSONObject().put("id", "wasLocal111").put("isYtmSync", true).put("wasSavedLocally", true).toString(),
            )
            .putString("song_data_spotify_abc", JSONObject().put("id", "spotify_abc").toString())
            .commit()

        val sourcePrefs = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        sourcePrefs.edit()
            .putString("Remote YTM Pl", "Playlist • YouTube Sync")
            .putString("PreLogin YT Pl", "Playlist • YouTube")
            .putString("My Mixed Custom", "Custom")
            .putString("Spotify Pl", "Spotify")
            .commit()

        context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
            .edit()
            .putStringSet("names", setOf("Remote YTM Pl", "PreLogin YT Pl", "My Mixed Custom", "Spotify Pl"))
            .commit()

        context.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)
            .edit()
            .putStringSet("subscribed_ids", setOf("UC_REMOTE", "UC_PRELOGIN"))
            .putString("artist_data_UC_REMOTE", JSONObject().put("id", "UC_REMOTE").put("isYtmSync", true).toString())
            .putString("artist_data_UC_PRELOGIN", JSONObject().put("id", "UC_PRELOGIN").toString())
            .commit()

        val backup = generateBackupData(context, includeRoom = false)

        // Liked songs check
        val exportedLiked = backup.getJSONObject("online_liked_songs").getJSONArray("liked_ids")
        val exportedLikedSet = (0 until exportedLiked.length()).map { exportedLiked.getString(it) }.toSet()
        assertFalse(exportedLikedSet.contains("remoteSong11"))
        assertFalse(exportedLikedSet.contains("spotify_abc"))
        assertTrue(exportedLikedSet.contains("preLogin111"))
        assertTrue(exportedLikedSet.contains("wasLocal111"))
        // wasSavedLocally item must be normalized without isYtmSync so signed-out restore treats it cleanly
        val restoredWasLocal = JSONObject(backup.getJSONObject("online_liked_songs").getString("song_data_wasLocal111"))
        assertFalse(restoredWasLocal.has("isYtmSync"))
        assertFalse(restoredWasLocal.has("wasSavedLocally"))

        // Playlists check
        val exportedPl = backup.getJSONObject("online_playlists_meta").getJSONArray("names")
        val exportedPlSet = (0 until exportedPl.length()).map { exportedPl.getString(it) }.toSet()
        assertFalse(exportedPlSet.contains("Remote YTM Pl"))
        assertFalse(exportedPlSet.contains("Spotify Pl"))
        assertTrue(exportedPlSet.contains("PreLogin YT Pl"))
        assertTrue(exportedPlSet.contains("My Mixed Custom"))

        // Subscribed artists check
        val exportedArtists = backup.getJSONObject("subscribed_artists_prefs").getJSONArray("subscribed_ids")
        val exportedArtistsSet = (0 until exportedArtists.length()).map { exportedArtists.getString(it) }.toSet()
        assertFalse(exportedArtistsSet.contains("UC_REMOTE"))
        assertTrue(exportedArtistsSet.contains("UC_PRELOGIN"))

        // Merge check: legacy cloud backup containing remote-only YTM item should be filtered during merge
        val legacyCloud = JSONObject().apply {
            put(
                "online_liked_songs",
                JSONObject().apply {
                    put("liked_ids", JSONArray(listOf("legacyCloudRemote")))
                    put("song_data_legacyCloudRemote", JSONObject().put("id", "legacyCloudRemote").put("isYtmSync", true).toString())
                },
            )
            put("playlist_source", JSONObject().put("Legacy Sync Pl", "Playlist • YouTube Sync"))
            put("online_playlists_meta", JSONObject().put("names", JSONArray(listOf("Legacy Sync Pl"))))
        }
        val merged = mergeBackupData(backup, legacyCloud)
        val mergedLiked = merged.getJSONObject("online_liked_songs").getJSONArray("liked_ids")
        val mergedLikedSet = (0 until mergedLiked.length()).map { mergedLiked.getString(it) }.toSet()
        assertFalse(mergedLikedSet.contains("legacyCloudRemote"))
        assertTrue(mergedLikedSet.contains("preLogin111"))
        val mergedPls = merged.getJSONObject("online_playlists_meta").getJSONArray("names")
        val mergedPlSet = (0 until mergedPls.length()).map { mergedPls.getString(it) }.toSet()
        assertFalse(mergedPlSet.contains("Legacy Sync Pl"))
        assertTrue(mergedPlSet.contains("My Mixed Custom"))
    }

    @Test
    fun preLoginMigration_countsEligibleItems_pushesAndStopsCleanlyOnNetworkFailure() = runBlocking {
        signInTestUser()

        // Pre-login liked YouTube song + already-synced song + JioSaavn song
        context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE).edit()
            .putStringSet("liked_ids", setOf("dQw4w9WgXcQ", "3xMHXmedL5R", "jioSaavn12"))
            .putString("song_data_dQw4w9WgXcQ", JSONObject().put("id", "dQw4w9WgXcQ").toString())
            .putString("song_data_3xMHXmedL5R", JSONObject().put("id", "3xMHXmedL5R").put("isYtmSync", true).toString())
            .putString(
                "song_data_jioSaavn12",
                JSONObject().put("id", "jioSaavn12").put("imageUrl", "https://c.saavncdn.com/a.jpg").toString(),
            )
            .commit()

        // Pre-login YouTube playlist vs Custom mixed playlist
        context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE).edit()
            .putStringSet("names", setOf("PreLogin Mix", "Custom Mixed"))
            .commit()
        context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit()
            .putString("PreLogin Mix", "Playlist • YouTube")
            .putString("Custom Mixed", "Custom")
            .commit()
        context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE).edit()
            .putString("PreLogin Mix", "VLPLxyz123")
            .putString("Custom Mixed", "custom_1")
            .commit()

        val summary = YtmPreLoginMigration.summarize(context)
        assertEquals(listOf("dQw4w9WgXcQ"), summary.songIds)
        assertEquals(listOf("PreLogin Mix"), summary.playlistNames)
        assertEquals(2, summary.totalCount)

        // First push attempt: song succeeds, playlist hits transport error -> partial safe stop
        val partialResult = YtmPreLoginMigration.pushPreLoginItemsInternal(
            context = context,
            callbacks = object : YtmPreLoginMigration.MigrationCallbacks {
                override suspend fun likeSong(songId: String) = Result.success(Unit)
                override suspend fun likeCollection(collectionId: String) = Result.failure<Unit>(IOException("timeout"))
                override suspend fun resolveArtistChannelId(artistId: String) = ""
                override suspend fun subscribeArtist(channelId: String) = Result.success(Unit)
            },
            hasSession = { true },
            delayMs = 0L,
        )
        assertEquals(1, partialResult.syncedSongs)
        assertEquals(0, partialResult.syncedCollections)
        assertTrue(partialResult.abortedByTransportError)

        // Song is now marked synced, while playlist still remains pending pre-login
        val afterSummary = YtmPreLoginMigration.summarize(context)
        assertEquals(emptyList<String>(), afterSummary.songIds)
        assertEquals(listOf("PreLogin Mix"), afterSummary.playlistNames)

        // Retry when online: completes remaining playlist (normalized VL prefix stripped)
        var capturedPlaylistId = ""
        val finalResult = YtmPreLoginMigration.pushPreLoginItemsInternal(
            context = context,
            callbacks = object : YtmPreLoginMigration.MigrationCallbacks {
                override suspend fun likeSong(songId: String) = Result.success(Unit)
                override suspend fun likeCollection(collectionId: String): Result<Unit> {
                    capturedPlaylistId = collectionId
                    return Result.success(Unit)
                }
                override suspend fun resolveArtistChannelId(artistId: String) = ""
                override suspend fun subscribeArtist(channelId: String) = Result.success(Unit)
            },
            hasSession = { true },
            delayMs = 0L,
        )
        assertEquals("PLxyz123", capturedPlaylistId)
        assertEquals(1, finalResult.syncedCollections)
        assertEquals(0, YtmPreLoginMigration.summarize(context).totalCount)
        assertEquals(
            "Playlist • YouTube Sync",
            context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).getString("PreLogin Mix", ""),
        )
    }

    @Test
    fun playbackReportStore_resolvesAuthenticatedTrackingUrlWhenHintMissing_andCachesPerTrack() = runBlocking {
        signInTestUser()
        var resolveCalls = 0
        val reported = mutableListOf<String>()

        val ok1 = YtmPlaybackReportStore.recordOrEnqueuePlaybackInternal(
            context = context,
            videoId = "abc123def45",
            playlistId = null,
            playbackUrl = null, // simulates cached song / NewPipe / missing InnerTubeX tracking URL
            hasSession = { true },
            trackingUrlResolver = { vid, _ ->
                resolveCalls++
                "https://s.youtube.com/api/stats/playback?v=$vid&auth=1"
            },
            reporter = { _, url ->
                reported += url
                Result.success(Unit)
            },
            nowMs = 2_000_000L,
        )
        val ok2 = YtmPlaybackReportStore.recordOrEnqueuePlaybackInternal(
            context = context,
            videoId = "abc123def45",
            playlistId = null,
            playbackUrl = null,
            hasSession = { true },
            trackingUrlResolver = { vid, _ ->
                resolveCalls++
                "https://s.youtube.com/api/stats/playback?v=$vid&auth=2"
            },
            reporter = { _, url ->
                reported += url
                Result.success(Unit)
            },
            nowMs = 2_010_000L,
        )

        assertTrue(ok1)
        assertTrue(ok2)
        assertEquals(1, resolveCalls)
        assertEquals(
            listOf(
                "https://s.youtube.com/api/stats/playback?v=abc123def45&auth=1",
                "https://s.youtube.com/api/stats/playback?v=abc123def45&auth=1",
            ),
            reported,
        )
    }

    @Test
    fun syncAll_withForegroundTtl_pullsRemotePlaylistRemovalAfterUnsaveOnYtm() = runBlocking {
        signInTestUser()
        val plItem = com.musicplayer.lytrix.innertube.models.PlaylistItem(
            id = "PL_TEST_UNSAVE",
            title = "Roadtrip Vibes",
            author = com.musicplayer.lytrix.innertube.models.Artist("YouTube", null),
            songCountText = "12 songs",
            thumbnail = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            playEndpoint = null,
            shuffleEndpoint = null,
            radioEndpoint = null,
            isEditable = false,
        )

        // Initial pull saves the playlist under "Playlist • YouTube Sync"
        val firstOk = YoutubeSyncManager.syncAllInternal(
            context = context,
            force = true,
            hasSession = { true },
            fetcher = { browseId ->
                if (browseId == "FEmusic_liked_playlists") Result.success(listOf(plItem))
                else Result.success(emptyList())
            },
            outboxFlush = { 0 },
            playbackFlush = { 0 },
            nowMs = 1_000_000L,
        )
        assertTrue(firstOk)
        assertTrue(
            context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
                .getStringSet("names", emptySet())
                ?.contains("Roadtrip Vibes") == true,
        )

        // Within 5s (< 30s foreground TTL): skipped
        val skipped = YoutubeSyncManager.syncAllInternal(
            context = context,
            force = false,
            ttlMillis = YoutubeSyncManager.FOREGROUND_REFRESH_TTL_MILLIS,
            hasSession = { true },
            fetcher = { Result.success(emptyList()) },
            outboxFlush = { 0 },
            playbackFlush = { 0 },
            nowMs = 1_005_000L,
        )
        assertFalse(skipped)

        // After 35s (> 30s foreground TTL): user returned from YTM app where playlist was unsaved -> removed locally
        val secondOk = YoutubeSyncManager.syncAllInternal(
            context = context,
            force = false,
            ttlMillis = YoutubeSyncManager.FOREGROUND_REFRESH_TTL_MILLIS,
            hasSession = { true },
            fetcher = { Result.success(emptyList()) },
            outboxFlush = { 0 },
            playbackFlush = { 0 },
            nowMs = 1_035_000L,
        )
        assertTrue(secondOk)
        assertFalse(
            context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
                .getStringSet("names", emptySet())
                ?.contains("Roadtrip Vibes") == true,
        )
    }

    @Test
    fun preLoginMigration_resolvesAlbumBrowseIdToPlaylistId_andSkipsDynamicRadios() = runBlocking {
        signInTestUser()
        context.getSharedPreferences("online_albums_meta", Context.MODE_PRIVATE).edit()
            .putStringSet("names", setOf("Classic Album"))
            .commit()
        context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE).edit()
            .putStringSet("names", setOf("Auto Radio"))
            .commit()
        context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit()
            .putString("Classic Album", "Album • YouTube")
            .putString("Auto Radio", "Playlist")
            .commit()
        context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE).edit()
            .putString("Classic Album", "MPREb_testAlbumBrowse")
            .putString("Auto Radio", "RDAMVMdQw4w9WgXcQ")
            .commit()

        val summary = YtmPreLoginMigration.summarize(context)
        assertEquals(listOf("Classic Album"), summary.albumNames)
        assertEquals(emptyList<String>(), summary.playlistNames)

        var likedCollectionId = ""
        val result = YtmPreLoginMigration.pushPreLoginItemsInternal(
            context = context,
            callbacks = object : YtmPreLoginMigration.MigrationCallbacks {
                override suspend fun likeSong(songId: String) = Result.success(Unit)
                override suspend fun likeCollection(collectionId: String): Result<Unit> {
                    likedCollectionId = collectionId
                    return Result.success(Unit)
                }
                override suspend fun resolveAlbumPlaylistId(browseId: String): String? =
                    if (browseId == "MPREb_testAlbumBrowse") "OLAK5uy_resolved123" else null
                override suspend fun resolveArtistChannelId(artistId: String) = ""
                override suspend fun subscribeArtist(channelId: String) = Result.success(Unit)
            },
            hasSession = { true },
            delayMs = 0L,
        )

        assertEquals(1, result.syncedCollections)
        assertEquals(0, result.failedCount)
        assertEquals("OLAK5uy_resolved123", likedCollectionId)
        assertEquals(
            "Album • YouTube Sync",
            context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).getString("Classic Album", ""),
        )
    }
}
