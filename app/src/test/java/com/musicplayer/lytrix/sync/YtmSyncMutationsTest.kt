package com.musicplayer.lytrix.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.innertube.models.Artist
import com.musicplayer.lytrix.innertube.models.PlaylistItem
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
class YtmSyncMutationsTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        YouTube.cookie = null
        YtmDeletionTracker.resetInMemoryForTest()
        YtmDeletionTracker.clear(context)
        YtmOutbox.clearForAccount(context)
        YtmSyncState.clear()
        runBlocking {
            YoutubePreferencesManager(context).clearAuthData()
        }
        listOf(
            "online_liked_songs",
            "online_playlists_meta",
            "online_pl_Test Mix",
            "playlist_source",
            "playlist_ids",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun isSyncableYouTubeTrack_distinguishesYouTubeFromSpotifyJioSaavnAndLocal() {
        assertTrue(YtmSyncMutations.isSyncableYouTubeTrack("dQw4w9WgXcQ"))
        assertTrue(YtmSyncMutations.isSyncableYouTubeTrack("3xMHXmedL5R", "https://i.ytimg.com/vi/3xMHXmedL5R/hq720.jpg"))
        assertFalse(YtmSyncMutations.isSyncableYouTubeTrack("spotify_3xMHXmedL5Rvfxmiar9Ryv"))
        assertFalse(YtmSyncMutations.isSyncableYouTubeTrack("kL9x2aBc", "https://c.saavncdn.com/abc.jpg"))
        assertFalse(YtmSyncMutations.isSyncableYouTubeTrack("dQw4w9WgXcQ", "https://c.saavncdn.com/abc.jpg"))
        assertFalse(YtmSyncMutations.isSyncableYouTubeTrack("dQw4w9WgXcQ", "", "https://aac.saavncdn.com/track.mp4"))
        assertFalse(YtmSyncMutations.isSyncableYouTubeTrack("100001234"))
    }

    @Test
    fun syncSongLike_skipsWhenSignedOut_andQueuesOutboxWhenSignedInAndNetworkUnavailable() = runBlocking {
        // 1. Signed out -> does nothing
        assertFalse(YtmSyncMutations.syncSongLike(context, "dQw4w9WgXcQ", liked = true))
        assertEquals(0, YtmOutbox.pendingCount(context))

        // 2. Signed in + ytmSync ON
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
        YouTube.cookie = "SAPISID=test"

        // Save song entry locally first (mirrors toggleFavorite flow)
        context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
            .edit()
            .putString(
                "song_data_dQw4w9WgXcQ",
                JSONObject().apply {
                    put("id", "dQw4w9WgXcQ")
                    put("name", "Never Gonna Give You Up")
                }.toString(),
            )
            .commit()

        // Simulated offline failure -> queues into outbox + marks isYtmSync without hitting live network
        YtmSyncMutations.syncSongLikeInternal(context, "dQw4w9WgXcQ", liked = true) { _, _ ->
            Result.failure(IOException("offline"))
        }
        val rawLiked = context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
            .getString("song_data_dQw4w9WgXcQ", "{}")!!
        assertTrue(JSONObject(rawLiked).optBoolean("isYtmSync"))
        assertEquals(1, YtmOutbox.pendingCount(context, prefMgr.currentAccountKey()))

        // Unliking records deletion suppression and replaces queued LIKE with UNLIKE
        YtmSyncMutations.syncSongLikeInternal(context, "dQw4w9WgXcQ", liked = false) { _, _ ->
            Result.failure(IOException("offline"))
        }
        assertTrue(YtmDeletionTracker.isDeleted(context, YtmDeletionTracker.songKey("dQw4w9WgXcQ")))
        val queuedOp = YtmOutbox.pendingEntries(context, prefMgr.currentAccountKey()).single()
        assertEquals(YtmOutboxOpType.UNLIKE_SONG, queuedOp.type)
    }

    @Test
    fun deleteCollection_suppressesImmediateRemoteResurrection() = runBlocking {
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
        YouTube.cookie = "SAPISID=test"

        YtmSyncMutations.deleteOrUnsaveYouTubeCollectionInternal(
            context = context,
            collectionId = "PL_deleted",
            isAlbum = false,
            isOwnerEditablePlaylist = true,
            remoteCallOverride = { Result.failure(IOException("offline")) },
        )
        assertTrue(YtmDeletionTracker.isDeleted(context, YtmDeletionTracker.playlistKey("PL_deleted")))

        // Concurrent remote sync still returns PL_deleted -> must NOT resurrect it
        YoutubeSyncManager.syncAllInternal(
            context = context,
            force = true,
            hasSession = { true },
            fetcher = { browseId ->
                if (browseId == "FEmusic_liked_playlists") {
                    Result.success(
                        listOf(
                            PlaylistItem(
                                id = "PL_deleted",
                                title = "Deleted Mix",
                                author = Artist("Me", null),
                                songCountText = "5 songs",
                                thumbnail = "",
                                playEndpoint = null,
                                shuffleEndpoint = null,
                                radioEndpoint = null,
                                isEditable = true,
                            ),
                        ),
                    )
                } else {
                    Result.success(emptyList())
                }
            },
            outboxFlush = { 0 },
            nowMs = System.currentTimeMillis(),
        )

        val plNames = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
            .getStringSet("names", emptySet())
            .orEmpty()
        assertFalse("Deleted Mix" in plNames)
    }

    @Test
    fun removeSongFromYouTubePlaylist_removesMatchedEntryAndUpdatesCount() = runBlocking {
        val plSongs = context.getSharedPreferences("online_pl_Test Mix", Context.MODE_PRIVATE)
        plSongs.edit()
            .putString(
                "song_vidA_setA",
                JSONObject().apply {
                    put("id", "vidA")
                    put("name", "Song A")
                    put("setVideoId", "setA")
                    put("order_index", 0)
                }.toString(),
            )
            .putString(
                "song_vidB_setB",
                JSONObject().apply {
                    put("id", "vidB")
                    put("name", "Song B")
                    put("setVideoId", "setB")
                    put("order_index", 1)
                }.toString(),
            )
            .commit()

        YtmSyncMutations.removeSongFromYouTubePlaylist(
            context = context,
            playlistName = "Test Mix",
            playlistId = "PL_test",
            songId = "vidA",
        )

        assertFalse(plSongs.contains("song_vidA_setA"))
        assertTrue(plSongs.contains("song_vidB_setB"))
        assertEquals(
            1,
            context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE).getInt("count_Test Mix", -1),
        )
    }

    @Test
    fun isSyncableYouTubePodcastId_acceptsYouTubeOnly_andSkipsAppleSpotifySaavn() {
        assertTrue(YtmSyncMutations.isSyncableYouTubePodcastId("MPSPPL12345"))
        assertTrue(YtmSyncMutations.isSyncableYouTubePodcastId("PLabcdef12345"))
        assertTrue(YtmSyncMutations.isSyncableYouTubePodcastId("VLPLabcdef12345"))
        assertTrue(YtmSyncMutations.isSyncableYouTubePodcastId("OLAK5uy_abc"))
        assertFalse(YtmSyncMutations.isSyncableYouTubePodcastId("1548604447")) // Apple podcast numeric ID
        assertFalse(YtmSyncMutations.isSyncableYouTubePodcastId("spotify_1234"))
        assertFalse(YtmSyncMutations.isSyncableYouTubePodcastId("saavn_5678"))
        assertFalse(YtmSyncMutations.isSyncableYouTubePodcastId(""))
    }

    @Test
    fun syncAll_pullsOptionalPodcastChannels_andLogoutPreservesAppleChannels() = runBlocking {
        val podChanPrefs = context.getSharedPreferences("subscribed_podcast_channels_prefs", Context.MODE_PRIVATE)
        podChanPrefs.edit()
            .putStringSet("subscribed_ids", setOf("apple_pod_123"))
            .putString("channel_data_apple_pod_123", JSONObject().put("id", "apple_pod_123").put("name", "Apple Show").toString())
            .commit()

        val prefMgr = YoutubePreferencesManager(context)
        prefMgr.saveAuthData(
            cookie = "SAPISID=test",
            visitorData = "Cgt123",
            dataSyncId = "ds_pod",
            authUser = "0",
            accountName = "Tester",
            accountEmail = "tester@example.com",
            accountChannelHandle = "@tester",
        )
        prefMgr.setYtmSync(true)

        val ytPodChan = com.musicplayer.lytrix.innertube.models.ArtistItem(
            id = "UCPODCAST999",
            title = "YT Pod Channel",
            thumbnail = "https://img/pod.jpg",
            shuffleEndpoint = null,
            radioEndpoint = null,
        )

        // Optional podcast channels endpoint succeeds
        val ok = YoutubeSyncManager.syncAllInternal(
            context = context,
            force = true,
            hasSession = { true },
            fetcher = { browseId ->
                if (browseId == "FEmusic_library_non_music_audio_channels_list") Result.success(listOf(ytPodChan))
                else Result.success(emptyList())
            },
            outboxFlush = { 0 },
            playbackFlush = { 0 },
            nowMs = 1_000_000L,
        )
        assertTrue(ok)
        val afterSync = podChanPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()
        assertTrue("apple_pod_123" in afterSync)
        assertTrue("UCPODCAST999" in afterSync)

        // Optional podcast channels endpoint failing must NOT fail overall library sync
        val okWithOptionalFailure = YoutubeSyncManager.syncAllInternal(
            context = context,
            force = true,
            hasSession = { true },
            fetcher = { browseId ->
                if (browseId == "FEmusic_library_non_music_audio_channels_list") Result.failure(IOException("unsupported"))
                else Result.success(emptyList())
            },
            outboxFlush = { 0 },
            playbackFlush = { 0 },
            nowMs = 2_000_000L,
        )
        assertTrue(okWithOptionalFailure)

        // Logout clears YT podcast channel while preserving Apple/RSS channel
        YoutubeSyncManager.clearYtmSyncData(context)
        val afterLogout = podChanPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()
        assertEquals(setOf("apple_pod_123"), afterLogout)
    }
}
