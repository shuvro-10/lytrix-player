package com.musicplayer.lytrix.storage

import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheEvictor
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import coil.Coil
import com.musicplayer.lytrix.LytrixApplication
import com.musicplayer.lytrix.playback.DownloadFileHelper
import com.musicplayer.lytrix.playback.OkHttpDownloader
import com.musicplayer.lytrix.spotify.canvas.CanvasVideoPlayerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.security.MessageDigest
import kotlin.math.abs

object StoragePreferences {
    private const val PREFS_NAME = "storage_prefs"
    private const val KEY_SONG_CACHE_LIMIT_MB = "song_cache_limit_mb"
    private const val KEY_IMAGE_CACHE_LIMIT_MB = "image_cache_limit_mb"
    private const val KEY_CANVAS_CACHE_LIMIT_MB = "canvas_cache_limit_mb"

    const val DEFAULT_SONG_CACHE_MB = 512
    const val DEFAULT_IMAGE_CACHE_MB = 256
    const val DEFAULT_CANVAS_CACHE_MB = 100
    const val UNLIMITED_MB = -1

    /**
     * Preset cache tiers modeled after Metrolist (`0` = Disabled, `-1` = Unlimited).
     */
    val SONG_CACHE_LIMITS_MB = listOf(0, 128, 256, 512, 1024, 2048, 4096, 8192, 16384, UNLIMITED_MB)
    val IMAGE_CACHE_LIMITS_MB = listOf(0, 128, 256, 512, 1024, 2048, 4096, 8192)
    val CANVAS_CACHE_LIMITS_MB = listOf(0, 100, 256, 512, 1024, 2048)

    private val _storageChangedTick = MutableStateFlow(0)
    val storageChangedTick: StateFlow<Int> = _storageChangedTick.asStateFlow()

    fun notifyStorageChanged() {
        _storageChangedTick.value = _storageChangedTick.value + 1
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSongCacheLimitMb(context: Context): Int =
        prefs(context).getInt(KEY_SONG_CACHE_LIMIT_MB, DEFAULT_SONG_CACHE_MB)

    fun setSongCacheLimitMb(context: Context, limitMb: Int) {
        val coerced = if (limitMb in SONG_CACHE_LIMITS_MB) limitMb else DEFAULT_SONG_CACHE_MB
        prefs(context).edit().putInt(KEY_SONG_CACHE_LIMIT_MB, coerced).apply()
        SongAudioCacheManager.onSongCacheLimitUpdated(context, coerced)
        notifyStorageChanged()
    }

    fun isSongCacheEnabled(context: Context): Boolean = getSongCacheLimitMb(context) != 0

    fun getImageCacheLimitMb(context: Context): Int =
        prefs(context).getInt(KEY_IMAGE_CACHE_LIMIT_MB, DEFAULT_IMAGE_CACHE_MB)

    fun setImageCacheLimitMb(context: Context, limitMb: Int) {
        val coerced = if (limitMb in IMAGE_CACHE_LIMITS_MB) limitMb else DEFAULT_IMAGE_CACHE_MB
        prefs(context).edit().putInt(KEY_IMAGE_CACHE_LIMIT_MB, coerced).apply()
        LytrixApplication.rebuildImageLoader(context)
        notifyStorageChanged()
    }

    fun getCanvasCacheLimitMb(context: Context): Int =
        prefs(context).getInt(KEY_CANVAS_CACHE_LIMIT_MB, DEFAULT_CANVAS_CACHE_MB)

    fun setCanvasCacheLimitMb(context: Context, limitMb: Int) {
        val coerced = if (limitMb in CANVAS_CACHE_LIMITS_MB) limitMb else DEFAULT_CANVAS_CACHE_MB
        prefs(context).edit().putInt(KEY_CANVAS_CACHE_LIMIT_MB, coerced).apply()
        CanvasVideoPlayerManager.onCanvasCacheLimitUpdated(context, coerced)
        notifyStorageChanged()
    }

    fun formatLimitLabel(limitMb: Int): String = when {
        limitMb == 0 -> "Disabled"
        limitMb < 0 -> "Unlimited"
        limitMb >= 1024 -> {
            val gb = limitMb / 1024.0
            if (gb % 1.0 == 0.0) "${gb.toInt()} GB" else String.format(java.util.Locale.US, "%.1f GB", gb)
        }
        else -> "$limitMb MB"
    }

    fun formatSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f KB", safe / 1024.0)
            safe < 1024L * 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            else -> String.format(java.util.Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
        }
    }
}

data class DownloadsStorageSummary(
    val fileCount: Int,
    val songCount: Int,
    val totalBytes: Long,
)

data class StorageOverviewSnapshot(
    val downloads: DownloadsStorageSummary,
    val songCacheBytes: Long,
    val imageCacheBytes: Long,
    val canvasCacheBytes: Long,
    val deviceTotalBytes: Long,
    val deviceAvailableBytes: Long,
    val songCacheLimitMb: Int,
    val imageCacheLimitMb: Int,
    val canvasCacheLimitMb: Int,
    val songCachePath: String,
    val imageCachePath: String,
    val canvasCachePath: String,
    val downloadsPath: String,
)

@OptIn(UnstableApi::class)
object SongAudioCacheManager {
    private const val TAG = "SongAudioCache"
    private const val SONG_CACHE_DIR = "song_cache"
    private const val IMAGE_CACHE_DIR = "image_cache"
    private const val CANVAS_CACHE_DIR = "canvas_video_cache"
    const val NO_CACHE_KEY_PREFIX = "nocache_"

    private val LIVE_STREAM_EXTENSIONS = listOf(".m3u8", ".m3u", ".pls", ".mpd", ".xspf", ".asx")

    @Volatile
    private var songCache: SimpleCache? = null

    @Volatile
    private var databaseProvider: StandaloneDatabaseProvider? = null

    private fun songCacheDir(context: Context): File =
        File(context.applicationContext.cacheDir, SONG_CACHE_DIR)

    private fun imageCacheDir(context: Context): File =
        File(context.applicationContext.cacheDir, IMAGE_CACHE_DIR)

    private fun canvasCacheDir(context: Context): File =
        File(context.applicationContext.cacheDir, CANVAS_CACHE_DIR)

    @Synchronized
    fun getOrCreateCache(context: Context): SimpleCache? {
        val limitMb = StoragePreferences.getSongCacheLimitMb(context)
        if (limitMb == 0) return null
        songCache?.let { return it }

        val appContext = context.applicationContext
        val dir = songCacheDir(appContext)
        if (!dir.exists()) dir.mkdirs()

        val evictor: CacheEvictor = if (limitMb == StoragePreferences.UNLIMITED_MB) {
            NoOpCacheEvictor()
        } else {
            LeastRecentlyUsedCacheEvictor(limitMb.toLong() * 1024L * 1024L)
        }

        val dbProvider = databaseProvider ?: StandaloneDatabaseProvider(appContext).also {
            databaseProvider = it
        }

        return runCatching {
            SimpleCache(dir, evictor, dbProvider).also { songCache = it }
        }.onFailure { err ->
            Log.e(TAG, "Failed to open SimpleCache: ${err.message}", err)
        }.getOrNull()
    }

    @Synchronized
    fun getCachedResourceKeys(context: Context): Set<String> {
        val cache = getOrCreateCache(context) ?: return emptySet()
        return runCatching { cache.keys.toSet() }.getOrDefault(emptySet())
    }

    @Synchronized
    fun release() {
        runCatching { songCache?.release() }
        songCache = null
    }

    @Synchronized
    fun onSongCacheLimitUpdated(context: Context, newLimitMb: Int) {
        val active = songCache ?: return
        if (newLimitMb > 0) {
            val targetBytes = newLimitMb.toLong() * 1024L * 1024L
            trimCacheToMaxBytes(active, targetBytes)
        }
    }

    /**
     * Safely trims the oldest cached resources down to [maxBytes] even while [SimpleCache] is active.
     */
    @Synchronized
    fun trimCacheToMaxBytes(cache: SimpleCache, maxBytes: Long) {
        if (maxBytes <= 0L) return
        if (cache.cacheSpace <= maxBytes) return

        val entries = cache.keys.mapNotNull { key ->
            val spans = runCatching { cache.getCachedSpans(key) }.getOrNull().orEmpty()
            val lastTouch = spans.maxOfOrNull { it.lastTouchTimestamp } ?: 0L
            Triple(key, lastTouch, spans.sumOf { it.length })
        }.sortedBy { it.second }

        for ((key, _, _) in entries) {
            if (cache.cacheSpace <= maxBytes) break
            runCatching { cache.removeResource(key) }
        }
    }

    @Synchronized
    fun clearSongCache(context: Context): Long {
        val before = getSongCacheUsageBytes(context)
        val active = songCache
        if (active != null) {
            active.keys.toList().forEach { key ->
                runCatching { active.removeResource(key) }
            }
        } else {
            val appContext = context.applicationContext
            val dir = songCacheDir(appContext)
            if (dir.exists()) {
                val dbProvider = databaseProvider ?: StandaloneDatabaseProvider(appContext).also {
                    databaseProvider = it
                }
                runCatching { SimpleCache.delete(dir, dbProvider) }
                if (dir.exists()) {
                    runCatching { dir.deleteRecursively() }
                }
            }
        }
        StoragePreferences.notifyStorageChanged()
        return before
    }

    @kotlin.OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearImageCache(context: Context): Long {
        val before = getImageCacheUsageBytes(context)
        val appContext = context.applicationContext
        runCatching {
            val loader = Coil.imageLoader(appContext)
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }
        // Rebuild ImageLoader so any active policy/limit cleanly resets the cache folder.
        val dir = imageCacheDir(appContext)
        if (dir.exists() && StoragePreferences.getImageCacheLimitMb(appContext) == 0) {
            runCatching { dir.deleteRecursively() }
        }
        LytrixApplication.rebuildImageLoader(appContext)
        StoragePreferences.notifyStorageChanged()
        return before
    }

    fun clearCanvasCache(context: Context): Long {
        val before = getCanvasCacheUsageBytes(context)
        CanvasVideoPlayerManager.clearDiskCache(context.applicationContext)
        StoragePreferences.notifyStorageChanged()
        return before
    }

    fun getDownloadsSummary(context: Context): DownloadsStorageSummary {
        val appContext = context.applicationContext
        val dir = DownloadFileHelper.musicDir(appContext)
        var fileCount = 0
        var totalBytes = 0L
        if (dir != null && dir.exists()) {
            dir.walkTopDown().forEach { file ->
                if (file.isFile) {
                    fileCount++
                    totalBytes += file.length()
                }
            }
        }
        val metaCount = appContext.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE)
            .all.keys.count { it.startsWith("song_") }
        val abMetaCount = appContext.getSharedPreferences("downloaded_audiobooks_meta", Context.MODE_PRIVATE)
            .all.keys.count { it.startsWith("song_") }
        val songCount = (metaCount + abMetaCount).coerceAtLeast(
            dir?.listFiles()?.count { it.isFile && (it.extension.equals("mp3", true) || it.extension.equals("m4a", true) || it.extension.equals("ogg", true)) } ?: 0
        )
        return DownloadsStorageSummary(fileCount = fileCount, songCount = songCount, totalBytes = totalBytes)
    }

    fun clearAllDownloads(context: Context): Int {
        val appContext = context.applicationContext
        val activeIds = OkHttpDownloader.downloadTasks.value.keys.toList()
        activeIds.forEach { id ->
            runCatching { OkHttpDownloader.cancelDownload(id, appContext) }
        }
        var deletedCount = 0
        DownloadFileHelper.musicDir(appContext)?.let { dir ->
            if (dir.exists()) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile && file.delete()) {
                        deletedCount++
                    }
                }
            }
        }
        appContext.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE).edit().clear().apply()
        appContext.getSharedPreferences("downloaded_audiobooks_meta", Context.MODE_PRIVATE).edit().clear().apply()
        StoragePreferences.notifyStorageChanged()
        return deletedCount
    }

    fun getSongCacheUsageBytes(context: Context): Long {
        val active = songCache
        if (active != null) {
            return active.cacheSpace.coerceAtLeast(0L)
        }
        return directoryBytes(songCacheDir(context))
    }

    @kotlin.OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun getImageCacheUsageBytes(context: Context): Long =
        runCatching { Coil.imageLoader(context.applicationContext).diskCache?.size }.getOrNull()
            ?.coerceAtLeast(0L)
            ?: directoryBytes(imageCacheDir(context))

    fun getCanvasCacheUsageBytes(context: Context): Long =
        CanvasVideoPlayerManager.currentCacheSizeBytesOrNull()
            ?: directoryBytes(canvasCacheDir(context))

    fun collectOverview(context: Context): StorageOverviewSnapshot {
        val appContext = context.applicationContext
        val downloads = getDownloadsSummary(appContext)
        val songBytes = getSongCacheUsageBytes(appContext)
        val imageBytes = getImageCacheUsageBytes(appContext)
        val canvasBytes = getCanvasCacheUsageBytes(appContext)
        val (totalDevice, freeDevice) = runCatching {
            val stat = StatFs(appContext.cacheDir.absolutePath)
            stat.totalBytes to stat.availableBytes
        }.getOrDefault(0L to 0L)

        return StorageOverviewSnapshot(
            downloads = downloads,
            songCacheBytes = songBytes,
            imageCacheBytes = imageBytes,
            canvasCacheBytes = canvasBytes,
            deviceTotalBytes = totalDevice,
            deviceAvailableBytes = freeDevice,
            songCacheLimitMb = StoragePreferences.getSongCacheLimitMb(appContext),
            imageCacheLimitMb = StoragePreferences.getImageCacheLimitMb(appContext),
            canvasCacheLimitMb = StoragePreferences.getCanvasCacheLimitMb(appContext),
            songCachePath = songCacheDir(appContext).absolutePath,
            imageCachePath = imageCacheDir(appContext).absolutePath,
            canvasCachePath = canvasCacheDir(appContext).absolutePath,
            downloadsPath = DownloadFileHelper.musicDir(appContext)?.absolutePath
                ?: "${appContext.filesDir.absolutePath}/Music",
        )
    }

    fun extractYouTubeVideoId(uri: Uri?): String? {
        if (uri == null) return null
        val host = uri.host?.lowercase().orEmpty()
        val isYouTubeHost = host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be"
        if (!isYouTubeHost) return null
        return when {
            host == "youtu.be" -> uri.pathSegments.firstOrNull()?.takeIf { it.isNotBlank() }
            uri.path?.startsWith("/watch") == true -> uri.getQueryParameter("v")?.takeIf { it.isNotBlank() }
            uri.path?.startsWith("/shorts/") == true -> uri.pathSegments.getOrNull(1)?.takeIf { it.isNotBlank() }
            uri.path?.startsWith("/embed/") == true -> uri.pathSegments.getOrNull(1)?.takeIf { it.isNotBlank() }
            else -> null
        }
    }

    /**
     * Returns true only for finite cacheable audio URLs (YouTube, JioSaavn, Shows/Podcasts).
     * Local files (`file://`, `content://`), explicit `nocache_*` keys (Live Radio),
     * and live/segmented manifests (`.m3u`, `.m3u8`, `.pls`, `.mpd`) ALWAYS bypass SimpleCache.
     */
    fun isCacheableDataSpec(dataSpec: DataSpec): Boolean {
        val explicitKey = dataSpec.key
        if (!explicitKey.isNullOrBlank() && explicitKey.startsWith(NO_CACHE_KEY_PREFIX, ignoreCase = true)) {
            return false
        }
        val uri = dataSpec.uri
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "http" && scheme != "https") {
            return false
        }
        val uriLower = uri.toString().lowercase()
        val pathLower = uri.path?.lowercase().orEmpty()
        if (LIVE_STREAM_EXTENSIONS.any { ext -> pathLower.endsWith(ext) || uriLower.contains("$ext?") }) {
            return false
        }
        return true
    }

    fun resolveCacheKey(dataSpec: DataSpec): String {
        val explicitKey = dataSpec.key?.takeIf { it.isNotBlank() }
        if (explicitKey != null) return explicitKey

        val uri = dataSpec.uri
        extractYouTubeVideoId(uri)?.let { videoId ->
            return "yt_$videoId"
        }

        val host = uri.host?.lowercase().orEmpty()
        if (host.contains("saavncdn.com") || host.contains("jiosaavn.com")) {
            val stablePath = "${host}${uri.path.orEmpty()}"
            return "saavn_${shortHash(stablePath)}"
        }

        return "url_${shortHash(uri.toString())}"
    }

    /**
     * Derives an explicit `MediaItem.setCustomCacheKey(...)` for queued tracks so
     * Live Radio is always excluded (`nocache_*`) while YouTube & JioSaavn use stable IDs.
     */
    fun customCacheKeyForSong(
        uriString: String,
        filePath: String?,
        mediaType: String?,
        songId: Long,
        originalId: String?,
    ): String? {
        if (filePath == "ONLINE_RADIO" || mediaType.equals("RADIO", ignoreCase = true)) {
            return "${NO_CACHE_KEY_PREFIX}radio_$songId"
        }
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "http" && scheme != "https") {
            return null
        }
        val uriLower = uriString.lowercase()
        val pathLower = uri.path?.lowercase().orEmpty()
        if (LIVE_STREAM_EXTENSIONS.any { ext -> pathLower.endsWith(ext) || uriLower.contains("$ext?") }) {
            return "${NO_CACHE_KEY_PREFIX}stream_$songId"
        }
        extractYouTubeVideoId(uri)?.let { videoId ->
            return "yt_$videoId"
        }
        val host = uri.host?.lowercase().orEmpty()
        if ((host.contains("saavncdn.com") || host.contains("jiosaavn.com")) && !originalId.isNullOrBlank()) {
            return "saavn_${originalId.trim()}"
        }
        return null
    }

    fun evictResourceForError(context: Context, uri: Uri?, customKey: String?) {
        val active = songCache ?: return
        val candidateKeys = buildSet {
            if (!customKey.isNullOrBlank() && !customKey.startsWith(NO_CACHE_KEY_PREFIX, ignoreCase = true)) {
                add(customKey)
            }
            extractYouTubeVideoId(uri)?.let { add("yt_$it") }
            if (uri != null) {
                val dummySpec = DataSpec.Builder().setUri(uri).build()
                if (isCacheableDataSpec(dummySpec)) {
                    add(resolveCacheKey(dummySpec))
                }
            }
        }
        candidateKeys.forEach { key ->
            runCatching { active.removeResource(key) }
        }
    }

    fun wrapWithConditionalCache(
        context: Context,
        upstreamFactory: DataSource.Factory,
    ): DataSource.Factory {
        val appContext = context.applicationContext
        return ConditionalSongCacheDataSourceFactory(appContext, upstreamFactory)
    }

    private fun directoryBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { file ->
            if (file.isFile) total += file.length()
        }
        return total
    }

    private fun shortHash(input: String): String {
        return runCatching {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            bytes.take(12).joinToString("") { "%02x".format(it) }
        }.getOrElse { abs(input.hashCode()).toString(16) }
    }

    private class ConditionalSongCacheDataSourceFactory(
        private val appContext: Context,
        private val upstreamFactory: DataSource.Factory,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            return ConditionalSongCacheDataSource(appContext, upstreamFactory)
        }
    }

    private class ConditionalSongCacheDataSource(
        private val appContext: Context,
        private val upstreamFactory: DataSource.Factory,
    ) : DataSource {
        private val transferListeners = mutableListOf<TransferListener>()
        private var activeDataSource: DataSource? = null

        override fun addTransferListener(transferListener: TransferListener) {
            transferListeners += transferListener
            activeDataSource?.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val cache = if (StoragePreferences.isSongCacheEnabled(appContext) && isCacheableDataSpec(dataSpec)) {
                getOrCreateCache(appContext)
            } else {
                null
            }

            val delegate: DataSource = if (cache != null) {
                CacheDataSource.Factory()
                    .setCache(cache)
                    .setUpstreamDataSourceFactory(upstreamFactory)
                    .setCacheWriteDataSinkFactory(
                        CacheDataSink.Factory()
                            .setCache(cache)
                            .setFragmentSize(2L * 1024L * 1024L),
                    )
                    .setCacheKeyFactory { spec -> resolveCacheKey(spec) }
                    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                    .createDataSource()
            } else {
                upstreamFactory.createDataSource()
            }

            transferListeners.forEach { delegate.addTransferListener(it) }
            activeDataSource = delegate
            return delegate.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            val delegate = activeDataSource ?: return C.RESULT_END_OF_INPUT
            return delegate.read(buffer, offset, length)
        }

        override fun getUri(): Uri? = activeDataSource?.uri

        override fun getResponseHeaders(): Map<String, List<String>> =
            activeDataSource?.responseHeaders ?: emptyMap()

        override fun close() {
            try {
                activeDataSource?.close()
            } finally {
                activeDataSource = null
            }
        }
    }
}
