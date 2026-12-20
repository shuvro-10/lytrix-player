package com.musicplayer.lytrix.storage

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.test.core.app.ApplicationProvider
import com.musicplayer.lytrix.LytrixApplication
import com.musicplayer.lytrix.spotify.canvas.CanvasVideoPlayerManager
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

@kotlin.OptIn(coil.annotation.ExperimentalCoilApi::class)
@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StorageCacheManagerTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        SongAudioCacheManager.release()
        CanvasVideoPlayerManager.clearDiskCache(context)
        StoragePreferences.setSongCacheLimitMb(context, StoragePreferences.DEFAULT_SONG_CACHE_MB)
        StoragePreferences.setImageCacheLimitMb(context, StoragePreferences.DEFAULT_IMAGE_CACHE_MB)
        StoragePreferences.setCanvasCacheLimitMb(context, StoragePreferences.DEFAULT_CANVAS_CACHE_MB)
    }

    @After
    fun tearDown() {
        SongAudioCacheManager.release()
        CanvasVideoPlayerManager.clearDiskCache(context)
    }

    @Test
    fun songCacheDisabledWhenLimitIsZero() {
        StoragePreferences.setSongCacheLimitMb(context, 0)
        assertFalse(StoragePreferences.isSongCacheEnabled(context))
        assertNull(SongAudioCacheManager.getOrCreateCache(context))

        StoragePreferences.setSongCacheLimitMb(context, 512)
        assertTrue(StoragePreferences.isSongCacheEnabled(context))
        assertNotNull(SongAudioCacheManager.getOrCreateCache(context))
    }

    @Test
    fun limitLabelsAndSizesFormatCleanly() {
        assertEquals("Disabled", StoragePreferences.formatLimitLabel(0))
        assertEquals("Unlimited", StoragePreferences.formatLimitLabel(StoragePreferences.UNLIMITED_MB))
        assertEquals("256 MB", StoragePreferences.formatLimitLabel(256))
        assertEquals("2 GB", StoragePreferences.formatLimitLabel(2048))
        assertEquals("0 B", StoragePreferences.formatSize(0L))
        assertEquals("1.0 MB", StoragePreferences.formatSize(1024L * 1024L))
    }

    @Test
    fun cacheableRulesProtectLocalFilesAndLiveRadio() {
        val youtubeSpec = DataSpec.Builder()
            .setUri(Uri.parse("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
            .build()
        val saavnSpec = DataSpec.Builder()
            .setUri(Uri.parse("https://aac.saavncdn.com/123/abcd_320.mp4"))
            .build()
        val localFileSpec = DataSpec.Builder()
            .setUri(Uri.parse("file:///storage/emulated/0/Music/track.mp3"))
            .build()
        val contentUriSpec = DataSpec.Builder()
            .setUri(Uri.parse("content://media/external/audio/media/42"))
            .build()
        val hlsRadioSpec = DataSpec.Builder()
            .setUri(Uri.parse("https://stream.example.org/radio/live.m3u8?token=1"))
            .build()
        val plsRadioSpec = DataSpec.Builder()
            .setUri(Uri.parse("http://radio.example.org/listen.pls"))
            .build()
        val taggedRadioSpec = DataSpec.Builder()
            .setUri(Uri.parse("https://radio.example.org/stream"))
            .setKey("nocache_radio_99")
            .build()

        assertTrue(SongAudioCacheManager.isCacheableDataSpec(youtubeSpec))
        assertTrue(SongAudioCacheManager.isCacheableDataSpec(saavnSpec))
        assertFalse(SongAudioCacheManager.isCacheableDataSpec(localFileSpec))
        assertFalse(SongAudioCacheManager.isCacheableDataSpec(contentUriSpec))
        assertFalse(SongAudioCacheManager.isCacheableDataSpec(hlsRadioSpec))
        assertFalse(SongAudioCacheManager.isCacheableDataSpec(plsRadioSpec))
        assertFalse(SongAudioCacheManager.isCacheableDataSpec(taggedRadioSpec))
    }

    @Test
    fun cacheKeysNormalizeYouTubeJioSaavnAndRadioCorrectly() {
        val ytWatch = SongAudioCacheManager.customCacheKeyForSong(
            uriString = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            filePath = "ONLINE_LYTRIX",
            mediaType = null,
            songId = 1L,
            originalId = "dQw4w9WgXcQ",
        )
        val ytShort = SongAudioCacheManager.resolveCacheKey(
            DataSpec.Builder().setUri(Uri.parse("https://youtu.be/dQw4w9WgXcQ")).build(),
        )
        val saavnKey = SongAudioCacheManager.customCacheKeyForSong(
            uriString = "https://aac.saavncdn.com/001/test_320.mp4",
            filePath = "ONLINE",
            mediaType = null,
            songId = 2L,
            originalId = "saavn123",
        )
        val radioKey = SongAudioCacheManager.customCacheKeyForSong(
            uriString = "https://stream.radio.org/live",
            filePath = "ONLINE_RADIO",
            mediaType = "RADIO",
            songId = 3L,
            originalId = "uuid-3",
        )
        val localKey = SongAudioCacheManager.customCacheKeyForSong(
            uriString = "file:///storage/emulated/0/Music/song.mp3",
            filePath = "/storage/emulated/0/Music/song.mp3",
            mediaType = null,
            songId = 4L,
            originalId = null,
        )

        assertEquals("yt_dQw4w9WgXcQ", ytWatch)
        assertEquals("yt_dQw4w9WgXcQ", ytShort)
        assertEquals("saavn_saavn123", saavnKey)
        assertEquals("nocache_radio_3", radioKey)
        assertNull(localKey)
    }

    @Test
    fun imageLoaderRespectsZeroDisableLimitAndPositiveLimit() {
        StoragePreferences.setImageCacheLimitMb(context, 0)
        val disabledLoader = LytrixApplication.buildImageLoader(context)
        assertNull(disabledLoader.diskCache)

        StoragePreferences.setImageCacheLimitMb(context, 256)
        val enabledLoader = LytrixApplication.buildImageLoader(context)
        assertNotNull(enabledLoader.diskCache)
        assertEquals(256L * 1024L * 1024L, enabledLoader.diskCache?.maxSize)
    }

    @Test
    fun canvasFactoryBypassesSimpleCacheWhenDisabled() {
        StoragePreferences.setCanvasCacheLimitMb(context, 0)
        val bypassedFactory = CanvasVideoPlayerManager.getCacheDataSourceFactory(context)
        assertFalse(bypassedFactory is CacheDataSource.Factory)

        StoragePreferences.setCanvasCacheLimitMb(context, 100)
        val cachedFactory = CanvasVideoPlayerManager.getCacheDataSourceFactory(context)
        assertTrue(cachedFactory is CacheDataSource.Factory)
    }

    @Test
    fun clearAllDownloadsRemovesFilesAndMetadataPrefs() {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)!!
        if (!dir.exists()) dir.mkdirs()
        val dummyMp3 = File(dir, "sample_1.mp3").apply { writeBytes(ByteArray(256)) }
        val dummyCover = File(dir, "sample_1_cover.jpg").apply { writeBytes(ByteArray(128)) }

        context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE)
            .edit().putString("song_1", """{"id":"1"}""").commit()
        context.getSharedPreferences("downloaded_audiobooks_meta", Context.MODE_PRIVATE)
            .edit().putString("song_2", """{"id":"2"}""").commit()

        val summaryBefore = SongAudioCacheManager.getDownloadsSummary(context)
        assertTrue(summaryBefore.fileCount >= 2)
        assertTrue(summaryBefore.totalBytes >= 384L)

        val deletedCount = SongAudioCacheManager.clearAllDownloads(context)
        assertTrue(deletedCount >= 2)
        assertFalse(dummyMp3.exists())
        assertFalse(dummyCover.exists())
        assertTrue(context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE).all.isEmpty())
        assertTrue(context.getSharedPreferences("downloaded_audiobooks_meta", Context.MODE_PRIVATE).all.isEmpty())
    }
}
