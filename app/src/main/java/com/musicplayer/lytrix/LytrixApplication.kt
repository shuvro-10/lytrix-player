package com.musicplayer.lytrix

import android.app.Application
import android.content.Context
import android.os.Build
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.musicplayer.lytrix.storage.StoragePreferences
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.NewPipe

class LytrixApplication : Application(), ImageLoaderFactory {
    companion object {
        lateinit var instance: LytrixApplication
            private set

        fun instanceOrNull(): LytrixApplication? = if (::instance.isInitialized) instance else null

        fun buildImageLoader(context: Context): ImageLoader {
            val appContext = context.applicationContext
            val imageHttpClient = OkHttpClient.Builder()
                .dispatcher(
                    Dispatcher().apply {
                        maxRequests = 64
                        maxRequestsPerHost = 20
                    },
                )
                .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()

            val imageCacheLimitMb = StoragePreferences.getImageCacheLimitMb(appContext)
            val builder = ImageLoader.Builder(appContext)
                .okHttpClient(imageHttpClient)
                .components {
                    add(com.musicplayer.lytrix.utils.ArtworkSizingInterceptor())
                    add(com.musicplayer.lytrix.utils.VideoArtworkFallbackInterceptor())
                    add(VideoFrameDecoder.Factory())
                    if (Build.VERSION.SDK_INT >= 28) {
                        add(ImageDecoderDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                }
                .memoryCache { MemoryCache.Builder(appContext).maxSizePercent(0.25).build() }
                .respectCacheHeaders(false)

            if (imageCacheLimitMb <= 0) {
                builder.diskCachePolicy(CachePolicy.DISABLED)
                builder.diskCache(null)
            } else {
                builder.diskCache {
                    DiskCache.Builder()
                        .directory(appContext.cacheDir.resolve("image_cache"))
                        .maxSizeBytes(imageCacheLimitMb.toLong() * 1024L * 1024L)
                        .build()
                }
            }
            return builder.build()
        }

        fun rebuildImageLoader(context: Context) {
            runCatching {
                Coil.setImageLoader(buildImageLoader(context.applicationContext))
            }
        }
    }

    override fun newImageLoader(): ImageLoader = buildImageLoader(this)

    private fun isCrashProcess(): Boolean {
        val processName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getProcessName()
        } else {
            runCatching {
                java.io.File("/proc/self/cmdline").readText().trim('\u0000', ' ', '\n', '\r')
            }.getOrDefault("")
        }
        return processName.endsWith(":crash")
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        if (isCrashProcess()) return

        val crashReportingEnabled = com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager.isCrashReportingEnabled(this)
        com.musicplayer.lytrix.crash.CrashHandler.syncCrashlyticsCollection(crashReportingEnabled)
        if (crashReportingEnabled) {
            com.musicplayer.lytrix.crash.CrashHandler.install(this)
        }

        // Plant Timber DebugTree only in debug builds
        if (BuildConfig.DEBUG) {
            timber.log.Timber.plant(timber.log.Timber.DebugTree())
        }

        // 🔥 আমাদের বানানো Proxy/DoH Downloader দিয়ে NewPipe চালু করা হলো
        NewPipe.init(com.musicplayer.lytrix.innertube.pages.NewPipeDownloaderImpl())

        // Global initialization so OkHttpDownloader / MusicAlarmService / Wrapped can resolve safely before PlaybackService
        runCatching { com.musicplayer.lytrix.utils.cipher.CipherDeobfuscator.initialize(this) }
        runCatching { com.musicplayer.lytrix.utils.InnerTubeXPlayer.initialize(this) }

        // Initialize Spotify preferences cache
        com.musicplayer.lytrix.spotify.SpotifyPreferencesManager.getInstance(this)
        runCatching { com.musicplayer.lytrix.appicon.AppIconManager.ensureValidLauncherAlias(this) }

        // Spotify GQL hashes sync
        CoroutineScope(Dispatchers.IO).launch {
            com.musicplayer.lytrix.spotify.sync.SpotifyHashSync.sync(this@LytrixApplication)
        }

        // Phase 6 background schedulers: Music Alarms, Scheduled Auto-Backup, Artist New Releases
        runCatching { com.musicplayer.lytrix.alarm.MusicAlarmScheduler.rescheduleAll(this) }
        runCatching { com.musicplayer.lytrix.backup.ScheduledBackupManager.rescheduleIfEnabled(this) }
        if (com.musicplayer.lytrix.sync.NewReleaseChecker.isEnabled(this)) {
            runCatching { com.musicplayer.lytrix.sync.NewReleaseChecker.schedulePeriodicChecks(this) }
            val lastCheck = com.musicplayer.lytrix.sync.NewReleaseChecker.getLastCheckMs(this)
            if (System.currentTimeMillis() - lastCheck > 12 * 3600_000L) {
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching { com.musicplayer.lytrix.sync.NewReleaseChecker.checkForNewReleases(this@LytrixApplication, pushNotification = true) }
                }
            }
        }
    }
}
