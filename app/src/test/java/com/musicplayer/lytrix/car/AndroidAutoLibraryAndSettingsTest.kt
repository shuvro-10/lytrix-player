package com.musicplayer.lytrix.car

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.test.core.app.ApplicationProvider
import com.musicplayer.lytrix.db.AppDatabase
import com.musicplayer.lytrix.db.PlaylistEntity
import com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH
import com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.service.NotificationLikeHelper
import com.musicplayer.lytrix.storage.SongAudioCacheManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidAutoLibraryAndSettingsTest {
    private lateinit var context: Context
    private lateinit var tempFiles: MutableList<File>

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempFiles = mutableListOf()
        context.getSharedPreferences("lytrix_android_auto_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        tempFiles.forEach { it.delete() }
        AppDatabase.getDatabase(context).close()
    }

    @Test
    fun settingsPersistAllFiveOptionsAndCapPinnedPlaylistsAtTen() {
        val overLimitPins = (1..14).map { idx ->
            AutomotivePinnedPlaylist(AutomotivePlaylistSource.ONLINE_SAVED, "Mix #$idx")
        } + AutomotivePinnedPlaylist(AutomotivePlaylistSource.ONLINE_SAVED, "Mix #1") // duplicate

        AndroidAutoSettings.setPinnedPlaylists(context, overLimitPins)
        AndroidAutoSettings.setQuickAddLocalTarget(context, AutomotiveQuickAddTarget.Local(12L))
        AndroidAutoSettings.setQuickAddOnlineTarget(context, AutomotiveQuickAddTarget.Online("Roadtrip"))
        AndroidAutoSettings.setPinnedPlaylistPlaybackMode(context, AutomotivePinnedPlaylistPlaybackMode.SHUFFLE)
        AndroidAutoSettings.setSongPlaybackMode(context, AutomotiveSongPlaybackMode.RADIO)
        AndroidAutoSettings.setVoiceSearchNameConflict(context, AutomotiveVoiceSearchNameConflict.PREFER_ARTIST)

        val reloaded = AndroidAutoSettings.getConfig(context)
        assertEquals(MAX_AUTOMOTIVE_PINNED_PLAYLISTS, reloaded.pinnedPlaylists.size)
        assertEquals("Mix #1", reloaded.pinnedPlaylists.first().id)
        assertEquals("Mix #10", reloaded.pinnedPlaylists.last().id)
        assertEquals(AutomotiveQuickAddTarget.Local(12L), reloaded.quickAddLocalTarget)
        assertEquals(AutomotiveQuickAddTarget.Online("Roadtrip"), reloaded.quickAddOnlineTarget)
        assertEquals(AutomotivePinnedPlaylistPlaybackMode.SHUFFLE, reloaded.pinnedPlaylistPlaybackMode)
        assertEquals(AutomotiveSongPlaybackMode.RADIO, reloaded.songPlaybackMode)
        assertEquals(AutomotiveVoiceSearchNameConflict.PREFER_ARTIST, reloaded.voiceSearchNameConflict)
    }

    @Test
    fun mediaIdsRoundTripSpecialCharactersAndShuffleRows() {
        val pin = AutomotivePinnedPlaylist(AutomotivePlaylistSource.ONLINE_SAVED, "Drive: Night & Rain")
        val encodedPin = AutomotiveMediaIds.pinnedPlaylist(pin)
        assertEquals(pin, AutomotiveMediaIds.parsePinnedPlaylist(encodedPin))

        val browseId = AutomotiveMediaIds.browseSong(
            parentId = encodedPin,
            index = 3,
            songKey = "yt:abc_123:extra",
        )
        val parsedBrowse = AutomotiveMediaIds.parseBrowseSong(browseId)
        assertNotNull(parsedBrowse)
        assertEquals(encodedPin, parsedBrowse!!.parentId)
        assertEquals(3, parsedBrowse.index)
        assertEquals("yt:abc_123:extra", parsedBrowse.songKey)

        val shuffleId = AutomotiveMediaIds.shuffleRow(AutomotiveMediaIds.LIKED_ONLINE)
        assertEquals(AutomotiveMediaIds.LIKED_ONLINE, AutomotiveMediaIds.parseShuffleParent(shuffleId))
    }

    @Test
    fun pagingHandlesBoundsAndOffsetsAccurately() {
        val list = (1..10).toList()
        assertEquals(listOf(1, 2, 3), AutomotivePaging.page(list, 0, 3))
        assertEquals(listOf(10), AutomotivePaging.page(list, 3, 3))
        assertEquals(emptyList<Int>(), AutomotivePaging.page(list, 4, 3))
        assertEquals(emptyList<Int>(), AutomotivePaging.page(list, -1, 3))
        assertEquals(emptyList<Int>(), AutomotivePaging.page(list, 0, 0))
    }

    @Test
    fun rootChildrenCapsAtChildLimitWithLibraryOverflow() = runBlocking {
        AndroidAutoSettings.setPinnedPlaylists(
            context,
            listOf(AutomotivePinnedPlaylist(AutomotivePlaylistSource.AUTO, AutomotiveAutoPlaylist.DOWNLOADED.id))
        )
        val library = AutomotiveMediaLibrary(context, isOnlineProvider = { true })
        val root = library.rootChildren(browsableOnly = true, childLimit = 4)
        assertEquals(4, root.size)
        assertEquals(AutomotiveMediaIds.PINNED_PLAYLISTS, root[0].mediaId)
        assertEquals(AutomotiveMediaIds.COLLECTIONS, root.last().mediaId)

        val libraryChildren = library.children(AutomotiveMediaIds.COLLECTIONS, page = 0, pageSize = 50)
        assertFalse(libraryChildren.any { it.mediaId == AutomotiveMediaIds.PINNED_PLAYLISTS })
        assertTrue(libraryChildren.any { it.mediaId == AutomotiveMediaIds.LIVE_RADIO })
        assertTrue(libraryChildren.any { it.mediaId == AutomotiveMediaIds.LIKED_ONLINE })
    }

    @Test
    fun offlineFilterKeepsLocalAndFileUrisWhileDroppingRemoteStreams() {
        val localFile = File(context.cacheDir, "aa_offline_test.mp3").apply {
            writeBytes(byteArrayOf(1, 2, 3))
            tempFiles.add(this)
        }
        val offlineSong = Song(
            id = 1L,
            title = "Offline",
            artist = "Artist",
            album = "Downloads",
            duration = 120_000L,
            uriString = "file://${localFile.absolutePath}",
            filePath = "OFFLINE",
            originalId = "ytOff123456",
        )
        val remoteYt = Song(
            id = 2L,
            title = "Online",
            artist = "Artist",
            album = "YT",
            duration = 120_000L,
            uriString = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            filePath = "ONLINE_LYTRIX",
            originalId = "dQw4w9WgXcQ",
        )
        val radio = Song(
            id = 3L,
            title = "FM",
            artist = "Radio",
            album = "Live Radio",
            duration = 0L,
            uriString = "https://stream.example.com/live.mp3",
            filePath = LIVE_RADIO_FILE_PATH,
            mediaType = LIVE_RADIO_MEDIA_TYPE,
            originalId = "rad-1",
        )
        val filtered = AutomotiveMediaLibrary.filterOfflineSongs(listOf(offlineSong, remoteYt, radio))
        assertEquals(listOf(offlineSong), filtered)
    }

    @Test
    fun playableMediaItemPreservesCacheKeyExtrasAndRoundTripsToSong() {
        val library = AutomotiveMediaLibrary(context, isOnlineProvider = { true })
        val ytSong = Song(
            id = 42L,
            title = "Night Drive",
            artist = "Synthwave",
            album = "Outrun",
            duration = 185_000L,
            uriString = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            albumArtUriString = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            filePath = "ONLINE_LYTRIX",
            originalId = "dQw4w9WgXcQ",
        )
        val mediaItem = library.toPlayableMediaItem(ytSong)
        assertEquals("yt_dQw4w9WgXcQ", mediaItem.localConfiguration?.customCacheKey)

        val restored = NotificationLikeHelper.songFromMediaItem(mediaItem)
        assertNotNull(restored)
        assertEquals(42L, restored!!.id)
        assertEquals("Night Drive", restored.title)
        assertEquals("dQw4w9WgXcQ", restored.originalId)
        assertEquals("ONLINE_LYTRIX", restored.filePath)

        val radioSong = Song(
            id = 99L,
            title = "BBC 1",
            artist = "UK",
            album = "Live Radio",
            duration = 0L,
            uriString = "https://radio.example.com/live",
            filePath = LIVE_RADIO_FILE_PATH,
            mediaType = LIVE_RADIO_MEDIA_TYPE,
            originalId = "bbc-1",
        )
        val radioItem = library.toPlayableMediaItem(radioSong)
        assertEquals("${SongAudioCacheManager.NO_CACHE_KEY_PREFIX}radio_99", radioItem.localConfiguration?.customCacheKey)
    }

    @Test
    fun pinnedPlaylistPlaybackModesAndSongQueuePoliciesWorkCorrectly() = runBlocking {
        // Seed an online playlist "Highway" with 3 tracks
        context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
            .edit().putStringSet("names", setOf("Highway")).commit()
        val plPrefs = context.getSharedPreferences("online_pl_Highway", Context.MODE_PRIVATE)
        listOf("vidA1111111", "vidB2222222", "vidC3333333").forEachIndexed { idx, vid ->
            plPrefs.edit().putString(
                vid,
                JSONObject()
                    .put("id", vid)
                    .put("title", "Song $idx")
                    .put("artist", "Driver $idx")
                    .put("downloadUrl", "https://www.youtube.com/watch?v=$vid")
                    .toString()
            ).commit()
        }

        val pin = AutomotivePinnedPlaylist(AutomotivePlaylistSource.ONLINE_SAVED, "Highway")
        AndroidAutoSettings.setPinnedPlaylists(context, listOf(pin))
        val library = AutomotiveMediaLibrary(context, isOnlineProvider = { true })

        // IN_ORDER pinned playlist click
        AndroidAutoSettings.setPinnedPlaylistPlaybackMode(context, AutomotivePinnedPlaylistPlaybackMode.IN_ORDER)
        val orderedQueue = library.resolveSetMediaItems(
            listOf(MediaItem.Builder().setMediaId(AutomotiveMediaIds.pinnedPlaylist(pin)).build()),
            startIndex = 0,
            random = Random(7),
        )
        assertNotNull(orderedQueue)
        assertEquals(3, orderedQueue!!.songs.size)
        assertEquals(0, orderedQueue.startIndex)
        assertFalse(orderedQueue.shuffle)

        // SHUFFLE pinned playlist click
        AndroidAutoSettings.setPinnedPlaylistPlaybackMode(context, AutomotivePinnedPlaylistPlaybackMode.SHUFFLE)
        val shuffledQueue = library.resolveSetMediaItems(
            listOf(MediaItem.Builder().setMediaId(AutomotiveMediaIds.pinnedPlaylist(pin)).build()),
            startIndex = 0,
            random = Random(7),
        )
        assertNotNull(shuffledQueue)
        assertEquals(3, shuffledQueue!!.songs.size)
        assertTrue(shuffledQueue.shuffle)

        // Song selection: QUEUE vs SINGLE_SONG
        val plFolderId = AutomotiveMediaIds.onlinePlaylist("Highway")
        val tracks = library.children(plFolderId, page = 0, pageSize = 20)
        // index 0 is shuffle row, index 1..3 are tracks
        assertEquals(4, tracks.size)
        val secondSongItem = tracks[2]

        AndroidAutoSettings.setSongPlaybackMode(context, AutomotiveSongPlaybackMode.QUEUE)
        val queuePlay = library.resolveSetMediaItems(listOf(secondSongItem), 0)
        assertEquals(3, queuePlay!!.songs.size)
        assertEquals(1, queuePlay.startIndex)

        AndroidAutoSettings.setSongPlaybackMode(context, AutomotiveSongPlaybackMode.SINGLE_SONG)
        val singlePlay = library.resolveSetMediaItems(listOf(secondSongItem), 0)
        assertEquals(1, singlePlay!!.songs.size)
        assertEquals("Song 1", singlePlay.songs.first().title)
    }

    @Test
    fun quickAddSavesTracksIntoOnlineAndLocalPlaylistsAndRejectsLiveRadio() = runBlocking {
        val library = AutomotiveMediaLibrary(context, isOnlineProvider = { true })

        // 1. Configure BOTH online and local quick-add targets at the same time
        context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
            .edit().putStringSet("names", setOf("QuickMix")).commit()
        val dao = AppDatabase.getDatabase(context).playlistDao()
        val plId = dao.insertPlaylist(PlaylistEntity(name = "Car Local", songCount = 0))
        AndroidAutoSettings.setQuickAddOnlineTarget(context, AutomotiveQuickAddTarget.Online("QuickMix"))
        AndroidAutoSettings.setQuickAddLocalTarget(context, AutomotiveQuickAddTarget.Local(plId))

        val onlineItem = library.toPlayableMediaItem(
            Song(
                id = 500L,
                title = "Midnight",
                artist = "M83",
                album = "HUWD",
                duration = 240_000L,
                uriString = "https://www.youtube.com/watch?v=m83vid12345",
                filePath = "ONLINE_LYTRIX",
                originalId = "m83vid12345",
            )
        )
        val onlineOutcome = library.quickAddMediaItemToConfiguredPlaylist(onlineItem)
        assertTrue(onlineOutcome.success)
        val savedJson = context.getSharedPreferences("online_pl_QuickMix", Context.MODE_PRIVATE)
            .getString("m83vid12345", null)
        assertNotNull(savedJson)
        assertEquals("Midnight", JSONObject(savedJson!!).getString("title"))

        // 2. Live radio rejected cleanly
        val radioItem = library.toPlayableMediaItem(
            Song(
                id = 501L,
                title = "Live FM",
                artist = "BD",
                album = "Live Radio",
                duration = 0L,
                uriString = "https://stream.example.com/fm",
                filePath = LIVE_RADIO_FILE_PATH,
                mediaType = LIVE_RADIO_MEDIA_TYPE,
                originalId = "fm-1",
            )
        )
        val radioOutcome = library.quickAddMediaItemToConfiguredPlaylist(radioItem)
        assertFalse(radioOutcome.success)

        // 3. Local song automatically routes to local Room target even while online target is also configured
        val localItem = library.toPlayableMediaItem(
            Song(
                id = 777L,
                title = "Local Beat",
                artist = "Producer",
                album = "Internal",
                duration = 180_000L,
                uriString = "content://media/external/audio/media/777",
                filePath = "/storage/emulated/0/Music/beat.mp3",
            )
        )
        val localOutcome = library.quickAddMediaItemToConfiguredPlaylist(localItem)
        assertTrue(localOutcome.success)
        val refs = dao.getPlaylistCrossRefs(plId).first()
        assertEquals(1, refs.size)
        assertEquals(777L, refs.first().songId)
        assertNull(dao.getPlaylistById(-999L))
    }

    @Test
    fun quickAddFiltersOutReadOnlyExternalPlaylistsAndRejectsReadOnlyWrites() = runBlocking {
        context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
            .edit().putStringSet("names", setOf("My Custom Mix", "JioSaavn Sad", "Spotify Top", "YT Mix")).commit()
        context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit()
            .putString("My Custom Mix", "Playlist")
            .putString("JioSaavn Sad", "JioSaavn")
            .putString("Spotify Top", "Spotify")
            .putString("YT Mix", "Playlist • YouTube Sync")
            .commit()

        val library = AutomotiveMediaLibrary(context, isOnlineProvider = { true })
        val options = library.getOnlineQuickAddOptions()
        assertEquals(listOf("My Custom Mix"), options.map { it.title })

        // Even if previously persisted to a read-only playlist, getConfig clears it & quickAdd rejects
        context.getSharedPreferences("lytrix_android_auto_prefs", Context.MODE_PRIVATE)
            .edit().putString("quick_add_online_playlist_target", "online:JioSaavn Sad").commit()
        assertNull(AndroidAutoSettings.getConfig(context).quickAddOnlineTarget)
    }
}
