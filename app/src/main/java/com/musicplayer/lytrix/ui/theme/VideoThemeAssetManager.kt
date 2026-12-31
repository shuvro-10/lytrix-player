package com.musicplayer.lytrix.ui.theme

import android.content.Context
import android.util.Log
import androidx.compose.ui.graphics.Color
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class VideoSceneAsset(
    val id: String,
    val name: String,
    val subtitle: String,
    val fileName: String?, // null for "Solid Default"
    val previewRelPath: String?,
    val approxSizeMb: Float,
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color,
    val accentDot: Color,
    val secondaryGlow: Color,
) {
    val requiresDownload: Boolean get() = !fileName.isNullOrBlank()
}

data class FloatingThemeAsset(
    val id: String,
    val name: String,
    val badge: String,
    val description: String,
    val previewRelPath: String,
)

sealed class ThemeDownloadState {
    data object NotDownloaded : ThemeDownloadState()
    data class Downloading(val progress: Float) : ThemeDownloadState()
    data object Downloaded : ThemeDownloadState()
    data class Error(val message: String) : ThemeDownloadState()
}

/**
 * Pure URL resolution helpers (unit-tested).
 */
object VideoThemeAssetUrls {
    const val DEFAULT_CDN_BASE = "https://cdn.jsdelivr.net/gh/shuvro-10/lytrix-premium-themes@main/"
    const val DEFAULT_RAW_BASE = "https://raw.githubusercontent.com/shuvro-10/lytrix-premium-themes/main/"

    fun normalizeBaseUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) return null
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    fun candidateUrls(relativePath: String, remoteOverrideBase: String? = null): List<String> {
        val cleanRel = relativePath.trimStart('/')
        if (cleanRel.isBlank()) return emptyList()
        val bases = buildList {
            normalizeBaseUrl(remoteOverrideBase)?.let { add(it) }
            add(DEFAULT_CDN_BASE)
            add(DEFAULT_RAW_BASE)
        }.distinct()
        return bases.map { "$it$cleanRel" }
    }
}

/**
 * Manages remote preview URLs and on-demand downloading + local offline caching of
 * Lytrix's animated MP4 video themes from `shuvro-10/lytrix-premium-themes`.
 *
 * Firebase RTDB live override (optional):
 *   `app_config/themes/assets_base_url` -> String (e.g. custom CDN or repo mirror)
 */
object VideoThemeAssetManager {
    private const val TAG = "VideoThemeAssets"
    private const val PREFS_NAME = "lytrix_video_theme_assets"
    private const val KEY_REMOTE_BASE_URL = "remote_base_url"
    private const val THEMES_DIR = "video_themes"
    private const val MIN_VALID_MP4_BYTES = 16_384L

    val scenes: List<VideoSceneAsset> = listOf(
        VideoSceneAsset(
            id = "solid_default",
            name = "Solid Default",
            subtitle = "Clean adaptive backdrop",
            fileName = null,
            previewRelPath = null,
            approxSizeMb = 0f,
            topColor = Color(0xFF1B2436),
            midColor = Color(0xFF121622),
            bottomColor = Color(0xFF0A0C12),
            accentDot = Color(0xFF60A5FA),
            secondaryGlow = Color(0xFF38BDF8),
        ),
        VideoSceneAsset(
            id = "cyber_city",
            name = "Cyber City",
            subtitle = "Neon skyline backdrop",
            fileName = "video_cyber_city.mp4",
            previewRelPath = "previews/scenes/cyber_city.jpg",
            approxSizeMb = 1.03f,
            topColor = Color(0xFF4A148C),
            midColor = Color(0xFF24094F),
            bottomColor = Color(0xFF100026),
            accentDot = Color(0xFFE040FB),
            secondaryGlow = Color(0xFF00E5FF),
        ),
        VideoSceneAsset(
            id = "campside_rain",
            name = "Campside Rain",
            subtitle = "Cozy campfire drizzle",
            fileName = "video_campside_rain.mp4",
            previewRelPath = "previews/scenes/campside_rain.jpg",
            approxSizeMb = 1.00f,
            topColor = Color(0xFF065F46),
            midColor = Color(0xFF063B2F),
            bottomColor = Color(0xFF071A16),
            accentDot = Color(0xFF34D399),
            secondaryGlow = Color(0xFFFBBF24),
        ),
        VideoSceneAsset(
            id = "cat_rain",
            name = "Cat Rain",
            subtitle = "Window rain ambience",
            fileName = "video_cat_rain.mp4",
            previewRelPath = "previews/scenes/cat_rain.jpg",
            approxSizeMb = 1.13f,
            topColor = Color(0xFF1E3A8A),
            midColor = Color(0xFF132252),
            bottomColor = Color(0xFF091024),
            accentDot = Color(0xFF60A5FA),
            secondaryGlow = Color(0xFFA78BFA),
        ),
        VideoSceneAsset(
            id = "cartoon_walk",
            name = "Cartoon Walk",
            subtitle = "Warm sunset stroll",
            fileName = "video_cartoon_walk.mp4",
            previewRelPath = "previews/scenes/cartoon_walk.jpg",
            approxSizeMb = 8.60f,
            topColor = Color(0xFFB45309),
            midColor = Color(0xFF6D2E0A),
            bottomColor = Color(0xFF1D1008),
            accentDot = Color(0xFFFBBF24),
            secondaryGlow = Color(0xFFFB7185),
        ),
        VideoSceneAsset(
            id = "summer_home",
            name = "Summer Home",
            subtitle = "Pastel evening glow",
            fileName = "video_summer_home.mp4",
            previewRelPath = "previews/scenes/summer_home.jpg",
            approxSizeMb = 2.25f,
            topColor = Color(0xFF9D174D),
            midColor = Color(0xFF561334),
            bottomColor = Color(0xFF1C0915),
            accentDot = Color(0xFFF472B6),
            secondaryGlow = Color(0xFF38BDF8),
        ),
        VideoSceneAsset(
            id = "summer_village",
            name = "Summer Village",
            subtitle = "Golden coast twilight",
            fileName = "video_summer_village.mp4",
            previewRelPath = "previews/scenes/summer_village.jpg",
            approxSizeMb = 1.44f,
            topColor = Color(0xFFC2410C),
            midColor = Color(0xFF6C240E),
            bottomColor = Color(0xFF1E0F09),
            accentDot = Color(0xFFFF8A4C),
            secondaryGlow = Color(0xFFFDE047),
        ),
        VideoSceneAsset(
            id = "snowy_home",
            name = "Snowy Home",
            subtitle = "Soft winter snowfall",
            fileName = "video_snowy_home.mp4",
            previewRelPath = "previews/scenes/snowy_home.jpg",
            approxSizeMb = 1.97f,
            topColor = Color(0xFF0369A1),
            midColor = Color(0xFF0A3A5C),
            bottomColor = Color(0xFF071A2B),
            accentDot = Color(0xFF7DD3FC),
            secondaryGlow = Color(0xFFE0F2FE),
        ),
    )

    val floatingThemes: List<FloatingThemeAsset> = listOf(
        FloatingThemeAsset(
            id = "classic",
            name = "None (Classic)",
            badge = "Clean dark pill",
            description = "Minimalist monochrome pill with zero visual clutter",
            previewRelPath = "previews/floating/classic.jpg",
        ),
        FloatingThemeAsset(
            id = "cartoon",
            name = "Cartoon",
            badge = "Animated character",
            description = "Playful colorful pill with animated companion",
            previewRelPath = "previews/floating/cartoon.jpg",
        ),
        FloatingThemeAsset(
            id = "ocean_wave",
            name = "Ocean Wave",
            badge = "Deep cyan waves",
            description = "Fluid aquatic cyan wave motion across the bar",
            previewRelPath = "previews/floating/ocean_wave.jpg",
        ),
        FloatingThemeAsset(
            id = "neon_gradient",
            name = "Neon Gradient",
            badge = "Violet pink glow",
            description = "Vibrant synthwave violet-magenta ambient gradient",
            previewRelPath = "previews/floating/neon_gradient.jpg",
        ),
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val _downloadStates = MutableStateFlow<Map<String, ThemeDownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, ThemeDownloadState>> = _downloadStates.asStateFlow()

    private val _remoteBaseUrl = MutableStateFlow<String?>(null)
    val remoteBaseUrl: StateFlow<String?> = _remoteBaseUrl.asStateFlow()

    private val activeJobs = mutableMapOf<String, Job>()

    @Volatile
    private var remoteConfigAttached = false

    fun sceneByName(name: String): VideoSceneAsset? =
        scenes.firstOrNull { it.name.equals(name, ignoreCase = true) }

    fun ensureInitialized(context: Context) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cachedBase = VideoThemeAssetUrls.normalizeBaseUrl(prefs.getString(KEY_REMOTE_BASE_URL, null))
        if (cachedBase != null && _remoteBaseUrl.value == null) {
            _remoteBaseUrl.value = cachedBase
        }
        refreshLocalStates(appCtx)

        if (!remoteConfigAttached) {
            remoteConfigAttached = true
            runCatching {
                FirebaseDatabase.getInstance().reference
                    .child("app_config").child("themes").child("assets_base_url")
                    .addValueEventListener(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            val url = VideoThemeAssetUrls.normalizeBaseUrl(snapshot.getValue(String::class.java))
                            _remoteBaseUrl.value = url
                            prefs.edit().apply {
                                if (url != null) putString(KEY_REMOTE_BASE_URL, url)
                                else remove(KEY_REMOTE_BASE_URL)
                            }.apply()
                        }

                        override fun onCancelled(error: DatabaseError) {
                            Log.w(TAG, "Firebase themes config cancelled: ${error.message}")
                        }
                    })
            }
        }
    }

    private fun themesDir(context: Context): File =
        File(context.applicationContext.filesDir, THEMES_DIR).apply { if (!exists()) mkdirs() }

    fun getLocalVideoFile(context: Context, themeName: String): File? {
        val asset = sceneByName(themeName) ?: return null
        val fileName = asset.fileName ?: return null
        val file = File(themesDir(context), fileName)
        return if (file.exists() && file.length() >= MIN_VALID_MP4_BYTES) file else null
    }

    fun isDownloaded(context: Context, themeName: String): Boolean {
        val asset = sceneByName(themeName) ?: return false
        if (!asset.requiresDownload) return true
        return getLocalVideoFile(context, themeName) != null
    }

    fun totalDownloadedBytes(context: Context): Long {
        val dir = themesDir(context)
        return dir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp4") }?.sumOf { it.length() } ?: 0L
    }

    fun refreshLocalStates(context: Context) {
        val appCtx = context.applicationContext
        _downloadStates.update { current ->
            val next = current.toMutableMap()
            scenes.forEach { scene ->
                if (!scene.requiresDownload) {
                    next[scene.name] = ThemeDownloadState.Downloaded
                } else {
                    val cur = next[scene.name]
                    if (cur !is ThemeDownloadState.Downloading) {
                        next[scene.name] = if (getLocalVideoFile(appCtx, scene.name) != null) {
                            ThemeDownloadState.Downloaded
                        } else {
                            ThemeDownloadState.NotDownloaded
                        }
                    }
                }
            }
            next
        }
    }

    fun previewUrlsFor(relPath: String?): List<String> {
        if (relPath.isNullOrBlank()) return emptyList()
        return VideoThemeAssetUrls.candidateUrls(relPath, _remoteBaseUrl.value)
    }

    fun downloadTheme(
        context: Context,
        themeName: String,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val appCtx = context.applicationContext
        val asset = sceneByName(themeName) ?: run {
            onComplete(false)
            return
        }
        val fileName = asset.fileName
        if (fileName.isNullOrBlank()) {
            onComplete(true)
            return
        }
        if (getLocalVideoFile(appCtx, themeName) != null) {
            _downloadStates.update { it + (themeName to ThemeDownloadState.Downloaded) }
            onComplete(true)
            return
        }

        synchronized(activeJobs) {
            if (activeJobs[themeName]?.isActive == true) return
            val job = scope.launch {
                _downloadStates.update { it + (themeName to ThemeDownloadState.Downloading(0f)) }
                val targetFile = File(themesDir(appCtx), fileName)
                val tempFile = File(themesDir(appCtx), "$fileName.tmp")
                val urls = VideoThemeAssetUrls.candidateUrls("videos/$fileName", _remoteBaseUrl.value)
                var success = false
                var lastErr = "Download failed"

                for (url in urls) {
                    try {
                        if (tempFile.exists()) tempFile.delete()
                        val req = Request.Builder().url(url).build()
                        httpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) {
                                lastErr = "HTTP ${resp.code}"
                                return@use
                            }
                            val body = resp.body
                            val contentLength = body.contentLength()
                            var downloaded = 0L
                            var lastEmitMs = 0L
                            body.byteStream().use { input ->
                                FileOutputStream(tempFile).use { output ->
                                    val buffer = ByteArray(16 * 1024)
                                    while (true) {
                                        val read = input.read(buffer)
                                        if (read == -1) break
                                        output.write(buffer, 0, read)
                                        downloaded += read
                                        val now = System.currentTimeMillis()
                                        if (contentLength > 0L && now - lastEmitMs >= 80L) {
                                            lastEmitMs = now
                                            val frac = (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 0.99f)
                                            _downloadStates.update { it + (themeName to ThemeDownloadState.Downloading(frac)) }
                                        }
                                    }
                                    output.flush()
                                }
                            }
                            if (tempFile.length() >= MIN_VALID_MP4_BYTES) {
                                if (targetFile.exists()) targetFile.delete()
                                if (tempFile.renameTo(targetFile)) {
                                    success = true
                                } else {
                                    tempFile.copyTo(targetFile, overwrite = true)
                                    tempFile.delete()
                                    success = targetFile.length() >= MIN_VALID_MP4_BYTES
                                }
                            } else {
                                lastErr = "Incomplete file"
                                tempFile.delete()
                            }
                        }
                        if (success) break
                    } catch (ce: CancellationException) {
                        tempFile.delete()
                        throw ce
                    } catch (e: Exception) {
                        lastErr = e.localizedMessage ?: "Network error"
                        tempFile.delete()
                        Log.w(TAG, "Failed downloading $themeName from $url: $lastErr")
                    }
                }

                if (success) {
                    _downloadStates.update { it + (themeName to ThemeDownloadState.Downloaded) }
                    withContext(Dispatchers.Main) { onComplete(true) }
                } else {
                    _downloadStates.update { it + (themeName to ThemeDownloadState.Error(lastErr)) }
                    withContext(Dispatchers.Main) { onComplete(false) }
                }
            }
            activeJobs[themeName] = job
        }
    }

    fun deleteDownloadedTheme(context: Context, themeName: String): Boolean {
        val asset = sceneByName(themeName) ?: return false
        val fileName = asset.fileName ?: return false
        synchronized(activeJobs) {
            activeJobs.remove(themeName)?.cancel()
        }
        val file = File(themesDir(context), fileName)
        val tmp = File(themesDir(context), "$fileName.tmp")
        if (tmp.exists()) tmp.delete()
        val deleted = !file.exists() || file.delete()
        _downloadStates.update { it + (themeName to ThemeDownloadState.NotDownloaded) }
        return deleted
    }
}
