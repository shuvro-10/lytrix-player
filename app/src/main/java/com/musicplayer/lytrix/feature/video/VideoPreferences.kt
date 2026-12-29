package com.musicplayer.lytrix.feature.video

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class VideoViewMode {
    FOLDERS,
    ALL_VIDEOS,
}

enum class VideoLayoutMode {
    LIST,
    GRID,
}

enum class VideoSortField(val label: String) {
    DATE("Date"),
    TITLE("Title"),
    DURATION("Duration"),
    SIZE("Size"),
}

enum class VideoSubtitleFont(val label: String) {
    DEFAULT("Default"),
    SANS("Sans"),
    SERIF("Serif"),
    MONOSPACE("Mono"),
}

enum class VideoSubtitleEdge(val label: String) {
    OUTLINE("Outline"),
    DROP_SHADOW("Shadow"),
    NONE("None"),
}

data class VideoResumeEntry(
    val positionMs: Long,
    val durationMs: Long,
    val updatedAtMs: Long,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val remainingMs: Long
        get() = (durationMs - positionMs).coerceAtLeast(0L)

    val isMeaningful: Boolean
        get() = positionMs >= 3_000L && progressFraction in 0.01f..0.95f && remainingMs >= 5_000L
}

data class VideoLibraryConfig(
    val viewMode: VideoViewMode = VideoViewMode.FOLDERS,
    val layoutMode: VideoLayoutMode = VideoLayoutMode.LIST,
    val sortField: VideoSortField = VideoSortField.DATE,
    val sortAscending: Boolean = false,
    val resumePositions: Map<String, VideoResumeEntry> = emptyMap(),
    val enhanceConfig: VideoEnhanceConfig = VideoEnhanceConfig(),
    val audioBoostPercent: Int = 100,
    val seekSeconds: Int = 10,
    val autoPlayNext: Boolean = true,
    val subtitleDelayMs: Long = 0L,
    val subtitleTextScale: Float = 1.0f,
    val subtitleTextColor: Int = 0xFFFFFFFF.toInt(),
    val subtitleBgColor: Int = 0x44000000,
    val subtitleFont: VideoSubtitleFont = VideoSubtitleFont.DEFAULT,
    val subtitleBold: Boolean = false,
    val subtitleEdge: VideoSubtitleEdge = VideoSubtitleEdge.OUTLINE,
    val subtitleBottomPaddingFraction: Float = 0.08f,
    val aspectMode: VideoAspectMode = VideoAspectMode.FIT,
    val orientationMode: VideoOrientationMode = VideoOrientationMode.AUTO,
)

/**
 * Clean reactive preferences store for the redesigned local Videos library & player.
 * Keeps resume positions and browse/layout options in one dedicated SharedPreferences file.
 */
object VideoPreferences {
    private const val PREFS_NAME = "lytrix_video_prefs"
    private const val KEY_VIEW_MODE = "view_mode"
    private const val KEY_LAYOUT_MODE = "layout_mode"
    private const val KEY_SORT_FIELD = "sort_field"
    private const val KEY_SORT_ASC = "sort_asc"
    private const val KEY_RESUME_MAP = "resume_positions_json"
    private const val KEY_ENHANCE_JSON = "enhance_config_json"
    private const val KEY_AUDIO_BOOST = "audio_boost_percent"
    private const val KEY_SEEK_SECONDS = "seek_seconds"
    private const val KEY_AUTO_PLAY_NEXT = "auto_play_next"
    private const val KEY_SUB_DELAY_MS = "subtitle_delay_ms"
    private const val KEY_SUB_SCALE = "subtitle_text_scale"
    private const val KEY_SUB_TEXT_COLOR = "subtitle_text_color"
    private const val KEY_SUB_BG_COLOR = "subtitle_bg_color"
    private const val KEY_SUB_FONT = "subtitle_font"
    private const val KEY_SUB_BOLD = "subtitle_bold"
    private const val KEY_SUB_EDGE = "subtitle_edge"
    private const val KEY_SUB_BOTTOM_PAD = "subtitle_bottom_pad"
    private const val KEY_ASPECT_MODE = "aspect_mode"
    private const val KEY_ORIENTATION_MODE = "orientation_mode"
    private const val MAX_RESUME_ENTRIES = 120

    @Volatile
    private var stateFlow: MutableStateFlow<VideoLibraryConfig>? = null

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun observe(context: Context): StateFlow<VideoLibraryConfig> {
        stateFlow?.let { return it }
        synchronized(this) {
            stateFlow?.let { return it }
            return MutableStateFlow(read(context)).also { stateFlow = it }.asStateFlow()
        }
    }

    fun read(context: Context): VideoLibraryConfig {
        val sp = prefs(context)
        val viewMode = runCatching {
            VideoViewMode.valueOf(sp.getString(KEY_VIEW_MODE, VideoViewMode.FOLDERS.name) ?: VideoViewMode.FOLDERS.name)
        }.getOrDefault(VideoViewMode.FOLDERS)
        val layoutMode = runCatching {
            VideoLayoutMode.valueOf(sp.getString(KEY_LAYOUT_MODE, VideoLayoutMode.LIST.name) ?: VideoLayoutMode.LIST.name)
        }.getOrDefault(VideoLayoutMode.LIST)
        val sortField = runCatching {
            VideoSortField.valueOf(sp.getString(KEY_SORT_FIELD, VideoSortField.DATE.name) ?: VideoSortField.DATE.name)
        }.getOrDefault(VideoSortField.DATE)
        val sortAsc = sp.getBoolean(KEY_SORT_ASC, false)
        val resumeMap = parseResumeMap(sp.getString(KEY_RESUME_MAP, null))
        val enhance = parseEnhanceConfig(sp.getString(KEY_ENHANCE_JSON, null))
        val aspectMode = runCatching {
            VideoAspectMode.valueOf(sp.getString(KEY_ASPECT_MODE, VideoAspectMode.FIT.name) ?: VideoAspectMode.FIT.name)
        }.getOrDefault(VideoAspectMode.FIT)
        val orientationMode = runCatching {
            VideoOrientationMode.valueOf(
                sp.getString(KEY_ORIENTATION_MODE, VideoOrientationMode.AUTO.name) ?: VideoOrientationMode.AUTO.name,
            )
        }.getOrDefault(VideoOrientationMode.AUTO)
        val subtitleFont = runCatching {
            VideoSubtitleFont.valueOf(sp.getString(KEY_SUB_FONT, VideoSubtitleFont.DEFAULT.name) ?: VideoSubtitleFont.DEFAULT.name)
        }.getOrDefault(VideoSubtitleFont.DEFAULT)
        val subtitleEdge = runCatching {
            VideoSubtitleEdge.valueOf(sp.getString(KEY_SUB_EDGE, VideoSubtitleEdge.OUTLINE.name) ?: VideoSubtitleEdge.OUTLINE.name)
        }.getOrDefault(VideoSubtitleEdge.OUTLINE)
        return VideoLibraryConfig(
            viewMode = viewMode,
            layoutMode = layoutMode,
            sortField = sortField,
            sortAscending = sortAsc,
            resumePositions = resumeMap,
            enhanceConfig = enhance,
            audioBoostPercent = sp.getInt(KEY_AUDIO_BOOST, 100).coerceIn(100, 200),
            seekSeconds = sp.getInt(KEY_SEEK_SECONDS, 10).coerceIn(5, 30),
            autoPlayNext = sp.getBoolean(KEY_AUTO_PLAY_NEXT, true),
            subtitleDelayMs = sp.getLong(KEY_SUB_DELAY_MS, 0L).coerceIn(-10_000L, 10_000L),
            subtitleTextScale = sp.getFloat(KEY_SUB_SCALE, 1.0f).coerceIn(0.6f, 2.0f),
            subtitleTextColor = sp.getInt(KEY_SUB_TEXT_COLOR, 0xFFFFFFFF.toInt()),
            subtitleBgColor = sp.getInt(KEY_SUB_BG_COLOR, 0x44000000).let {
                if (it == 0x66000000) 0x44000000 else it
            },
            subtitleFont = subtitleFont,
            subtitleBold = sp.getBoolean(KEY_SUB_BOLD, false),
            subtitleEdge = subtitleEdge,
            subtitleBottomPaddingFraction = sp.getFloat(KEY_SUB_BOTTOM_PAD, 0.08f).coerceIn(0.04f, 0.32f),
            aspectMode = aspectMode,
            orientationMode = orientationMode,
        )
    }

    fun setViewMode(context: Context, mode: VideoViewMode) {
        prefs(context).edit().putString(KEY_VIEW_MODE, mode.name).apply()
        publish(context)
    }

    fun setLayoutMode(context: Context, mode: VideoLayoutMode) {
        prefs(context).edit().putString(KEY_LAYOUT_MODE, mode.name).apply()
        publish(context)
    }

    fun setSort(context: Context, field: VideoSortField, ascending: Boolean) {
        prefs(context).edit()
            .putString(KEY_SORT_FIELD, field.name)
            .putBoolean(KEY_SORT_ASC, ascending)
            .apply()
        publish(context)
    }

    fun saveResumePosition(context: Context, uriString: String, positionMs: Long, durationMs: Long) {
        if (uriString.isBlank() || durationMs <= 0L) return
        val current = read(context).resumePositions.toMutableMap()
        val fraction = positionMs.toFloat() / durationMs.toFloat()
        val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
        if (positionMs < 3_000L || fraction >= 0.95f || remainingMs < 5_000L) {
            current.remove(uriString)
        } else {
            current[uriString] = VideoResumeEntry(
                positionMs = positionMs.coerceIn(0L, durationMs),
                durationMs = durationMs,
                updatedAtMs = System.currentTimeMillis(),
            )
        }
        val trimmed = current.entries
            .sortedByDescending { it.value.updatedAtMs }
            .take(MAX_RESUME_ENTRIES)
        val json = JSONObject()
        trimmed.forEach { (uri, entry) ->
            json.put(
                uri,
                JSONObject()
                    .put("p", entry.positionMs)
                    .put("d", entry.durationMs)
                    .put("t", entry.updatedAtMs),
            )
        }
        prefs(context).edit().putString(KEY_RESUME_MAP, json.toString()).apply()
        publish(context)
    }

    fun clearResumePosition(context: Context, uriString: String) {
        if (uriString.isBlank()) return
        val current = read(context).resumePositions
        if (!current.containsKey(uriString)) return
        val next = current.toMutableMap().apply { remove(uriString) }
        val json = JSONObject()
        next.forEach { (uri, entry) ->
            json.put(
                uri,
                JSONObject()
                    .put("p", entry.positionMs)
                    .put("d", entry.durationMs)
                    .put("t", entry.updatedAtMs),
            )
        }
        prefs(context).edit().putString(KEY_RESUME_MAP, json.toString()).apply()
        publish(context)
    }

    fun clearAllResumePositions(context: Context) {
        prefs(context).edit().remove(KEY_RESUME_MAP).apply()
        publish(context)
    }

    fun setEnhanceConfig(context: Context, config: VideoEnhanceConfig) {
        val json = JSONObject()
            .put("v", 2)
            .put("preset", config.preset.name)
            .put("s", config.saturation)
            .put("c", config.contrast)
            .put("b", config.brightness)
            .put("g", config.gamma)
            .put("h", config.hue)
        prefs(context).edit().putString(KEY_ENHANCE_JSON, json.toString()).apply()
        publish(context)
    }

    fun setAudioBoostPercent(context: Context, percent: Int) {
        prefs(context).edit().putInt(KEY_AUDIO_BOOST, percent.coerceIn(100, 200)).apply()
        publish(context)
    }

    fun setSeekSeconds(context: Context, seconds: Int) {
        prefs(context).edit().putInt(KEY_SEEK_SECONDS, seconds.coerceIn(5, 30)).apply()
        publish(context)
    }

    fun setAutoPlayNext(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_PLAY_NEXT, enabled).apply()
        publish(context)
    }

    fun setSubtitleDelayMs(context: Context, delayMs: Long) {
        prefs(context).edit().putLong(KEY_SUB_DELAY_MS, delayMs.coerceIn(-10_000L, 10_000L)).apply()
        publish(context)
    }

    fun setSubtitleStyle(
        context: Context,
        scale: Float,
        textColor: Int,
        bgColor: Int,
        font: VideoSubtitleFont = read(context).subtitleFont,
        bold: Boolean = read(context).subtitleBold,
        edge: VideoSubtitleEdge = read(context).subtitleEdge,
        bottomPaddingFraction: Float = read(context).subtitleBottomPaddingFraction,
    ) {
        prefs(context).edit()
            .putFloat(KEY_SUB_SCALE, scale.coerceIn(0.6f, 2.0f))
            .putInt(KEY_SUB_TEXT_COLOR, textColor)
            .putInt(KEY_SUB_BG_COLOR, bgColor)
            .putString(KEY_SUB_FONT, font.name)
            .putBoolean(KEY_SUB_BOLD, bold)
            .putString(KEY_SUB_EDGE, edge.name)
            .putFloat(KEY_SUB_BOTTOM_PAD, bottomPaddingFraction.coerceIn(0.04f, 0.32f))
            .apply()
        publish(context)
    }

    fun resetSubtitleStyle(context: Context) {
        setSubtitleStyle(
            context = context,
            scale = 1.0f,
            textColor = 0xFFFFFFFF.toInt(),
            bgColor = 0x44000000,
            font = VideoSubtitleFont.DEFAULT,
            bold = false,
            edge = VideoSubtitleEdge.OUTLINE,
            bottomPaddingFraction = 0.08f,
        )
    }

    fun setAspectMode(context: Context, mode: VideoAspectMode) {
        prefs(context).edit().putString(KEY_ASPECT_MODE, mode.name).apply()
        publish(context)
    }

    fun setOrientationMode(context: Context, mode: VideoOrientationMode) {
        prefs(context).edit().putString(KEY_ORIENTATION_MODE, mode.name).apply()
        publish(context)
    }

    private fun parseEnhanceConfig(raw: String?): VideoEnhanceConfig {
        if (raw.isNullOrBlank()) return VideoEnhanceConfig()
        return runCatching {
            val obj = JSONObject(raw)
            if (obj.optInt("v", 1) < 2) return VideoEnhanceConfig()
            val preset = runCatching {
                VideoEnhancePreset.valueOf(obj.optString("preset", VideoEnhancePreset.OFF.name))
            }.getOrDefault(VideoEnhancePreset.OFF)
            VideoEnhanceConfig(
                preset = preset,
                saturation = obj.optInt("s", 0).coerceIn(-100, 100),
                contrast = obj.optInt("c", 0).coerceIn(-100, 100),
                brightness = obj.optInt("b", 0).coerceIn(-100, 100),
                gamma = obj.optInt("g", 0).coerceIn(-100, 100),
                hue = obj.optInt("h", 0).coerceIn(-100, 100),
            )
        }.getOrDefault(VideoEnhanceConfig())
    }

    private fun publish(context: Context) {
        stateFlow?.value = read(context)
    }

    internal fun parseResumeMap(raw: String?): Map<String, VideoResumeEntry> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<String, VideoResumeEntry>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val uri = keys.next()
                val entry = obj.optJSONObject(uri) ?: continue
                val pos = entry.optLong("p", 0L)
                val dur = entry.optLong("d", 0L)
                val ts = entry.optLong("t", 0L)
                if (dur > 0L && pos >= 0L) {
                    result[uri] = VideoResumeEntry(positionMs = pos, durationMs = dur, updatedAtMs = ts)
                }
            }
            result
        }.getOrDefault(emptyMap())
    }
}
