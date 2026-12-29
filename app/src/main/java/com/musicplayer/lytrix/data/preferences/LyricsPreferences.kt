package com.musicplayer.lytrix.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.musicplayer.lytrix.utils.LyricsFetcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

enum class LyricsTextAlignOption(val prefValue: String, val label: String) {
    LEFT("LEFT", "Left"),
    CENTER("CENTER", "Center"),
    RIGHT("RIGHT", "Right");

    companion object {
        fun fromPref(raw: String?): LyricsTextAlignOption =
            entries.firstOrNull { it.prefValue.equals(raw, ignoreCase = true) } ?: LEFT
    }
}

enum class LyricsSpacingOption(val extraSp: Int, val label: String) {
    COMPACT(6, "Compact"),
    NORMAL(10, "Normal"),
    RELAXED(16, "Relaxed");

    companion object {
        fun fromExtraSp(value: Int): LyricsSpacingOption =
            entries.firstOrNull { it.extraSp == value } ?: NORMAL
    }
}

data class LyricsConfig(
    val textAlign: LyricsTextAlignOption = LyricsTextAlignOption.LEFT,
    val activeTextAlign: LyricsTextAlignOption = LyricsTextAlignOption.LEFT,
    val fontSizeSp: Int = 26,
    val lineSpacing: LyricsSpacingOption = LyricsSpacingOption.NORMAL,
    val useBlurEffect: Boolean = true,
    val clickToSeek: Boolean = true,
    val autoScroll: Boolean = true,
    val showProviderBadge: Boolean = true,
    val animationStyle: String = "Apple",
    val respectAgentPositioning: Boolean = true,
    val globalOffsetMs: Int = 0,
    val autoRomanize: Boolean = false,
    val romanizeKorean: Boolean = true,
    val romanizeJapanese: Boolean = true,
    val romanizeChinese: Boolean = true,
    val romanizeHindi: Boolean = true,
    val romanizeBengali: Boolean = true,
    val romanizePunjabi: Boolean = true,
    val romanizeCyrillic: Boolean = true,
    val romanizeArabic: Boolean = true,
    val providerOrder: List<String> = LyricsFetcher.PROVIDER_NAMES,
    val disabledProviders: Set<String> = emptySet(),
)

/**
 * Pure helper for normalizing provider ordering & disabling without dropping new providers
 * added in future app updates.
 */
object LyricsProviderOrderMath {
    fun normalizeOrder(saved: List<String>, defaults: List<String>): List<String> {
        val validSaved = saved.filter { it in defaults }.distinct()
        val missing = defaults.filter { it !in validSaved }
        return validSaved + missing
    }

    fun move(list: List<String>, provider: String, direction: Int): List<String> {
        val idx = list.indexOf(provider)
        if (idx == -1) return list
        val target = idx + direction
        if (target !in list.indices) return list
        val mutable = list.toMutableList()
        val tmp = mutable[idx]
        mutable[idx] = mutable[target]
        mutable[target] = tmp
        return mutable
    }

    fun activeProviders(order: List<String>, disabled: Set<String>): List<String> {
        val enabled = order.filter { it !in disabled }
        return enabled.ifEmpty { order }
    }
}

/**
 * Reactive store for Metrolist-style Lyrics Customization, Romanization, and Provider settings.
 * Reuses `app_preferences` and the existing `auto_romanize_lyrics` key for seamless compatibility.
 */
object LyricsPreferences {
    private const val PREFS_NAME = "app_preferences"

    const val KEY_TEXT_ALIGN = "lyrics_text_align"
    const val KEY_ACTIVE_TEXT_ALIGN = "lyrics_active_text_align"
    const val KEY_FONT_SIZE_SP = "lyrics_font_size_sp"
    const val KEY_LINE_SPACING_EXTRA_SP = "lyrics_line_spacing_extra_sp"
    const val KEY_USE_BLUR = "lyrics_use_blur_effect"
    const val KEY_CLICK_TO_SEEK = "lyrics_click_to_seek"
    const val KEY_AUTO_SCROLL = "lyrics_auto_scroll"
    const val KEY_SHOW_PROVIDER_BADGE = "lyrics_show_provider_badge"
    const val KEY_ANIMATION_STYLE = "lyrics_animation_style"
    const val KEY_RESPECT_AGENT_POSITIONING = "lyrics_respect_agent_positioning"
    const val KEY_GLOBAL_OFFSET_MS = "lyrics_global_offset_ms"

    // Reuses existing key already read by LyricsSection.kt
    const val KEY_AUTO_ROMANIZE = "auto_romanize_lyrics"
    const val KEY_ROM_KOREAN = "lyrics_rom_korean"
    const val KEY_ROM_JAPANESE = "lyrics_rom_japanese"
    const val KEY_ROM_CHINESE = "lyrics_rom_chinese"
    const val KEY_ROM_HINDI = "lyrics_rom_hindi"
    const val KEY_ROM_BENGALI = "lyrics_rom_bengali"
    const val KEY_ROM_PUNJABI = "lyrics_rom_punjabi"
    const val KEY_ROM_CYRILLIC = "lyrics_rom_cyrillic"
    const val KEY_ROM_ARABIC = "lyrics_rom_arabic"

    const val KEY_PROVIDER_ORDER = "lyrics_provider_order_json"
    const val KEY_DISABLED_PROVIDERS = "lyrics_disabled_providers"

    @Volatile
    private var stateFlow: MutableStateFlow<LyricsConfig>? = null
    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(context: Context): LyricsConfig {
        val sp = prefs(context)
        val savedOrder = parseOrder(sp.getString(KEY_PROVIDER_ORDER, null))
        val order = LyricsProviderOrderMath.normalizeOrder(savedOrder, LyricsFetcher.PROVIDER_NAMES)
        val disabled = sp.getStringSet(KEY_DISABLED_PROVIDERS, emptySet())?.toSet().orEmpty()
        return LyricsConfig(
            textAlign = LyricsTextAlignOption.fromPref(sp.getString(KEY_TEXT_ALIGN, null)),
            activeTextAlign = LyricsTextAlignOption.fromPref(sp.getString(KEY_ACTIVE_TEXT_ALIGN, sp.getString(KEY_TEXT_ALIGN, null))),
            fontSizeSp = sp.getInt(KEY_FONT_SIZE_SP, 26).coerceIn(20, 34),
            lineSpacing = LyricsSpacingOption.fromExtraSp(sp.getInt(KEY_LINE_SPACING_EXTRA_SP, 10)),
            useBlurEffect = sp.getBoolean(KEY_USE_BLUR, true),
            clickToSeek = sp.getBoolean(KEY_CLICK_TO_SEEK, true),
            autoScroll = sp.getBoolean(KEY_AUTO_SCROLL, true),
            showProviderBadge = sp.getBoolean(KEY_SHOW_PROVIDER_BADGE, true),
            animationStyle = sp.getString(KEY_ANIMATION_STYLE, "Apple").orEmpty().ifBlank { "Apple" },
            respectAgentPositioning = sp.getBoolean(KEY_RESPECT_AGENT_POSITIONING, true),
            globalOffsetMs = sp.getInt(KEY_GLOBAL_OFFSET_MS, 0).coerceIn(-2000, 2000),
            autoRomanize = sp.getBoolean(KEY_AUTO_ROMANIZE, false),
            romanizeKorean = sp.getBoolean(KEY_ROM_KOREAN, true),
            romanizeJapanese = sp.getBoolean(KEY_ROM_JAPANESE, true),
            romanizeChinese = sp.getBoolean(KEY_ROM_CHINESE, true),
            romanizeHindi = sp.getBoolean(KEY_ROM_HINDI, true),
            romanizeBengali = sp.getBoolean(KEY_ROM_BENGALI, true),
            romanizePunjabi = sp.getBoolean(KEY_ROM_PUNJABI, true),
            romanizeCyrillic = sp.getBoolean(KEY_ROM_CYRILLIC, true),
            romanizeArabic = sp.getBoolean(KEY_ROM_ARABIC, true),
            providerOrder = order,
            disabledProviders = disabled,
        )
    }

    fun observe(context: Context): StateFlow<LyricsConfig> {
        stateFlow?.let { return it }
        return synchronized(this) {
            stateFlow?.let { return@synchronized it }
            val appCtx = context.applicationContext
            val sp = prefs(appCtx)
            val flow = MutableStateFlow(read(appCtx))
            val l = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == null || key.startsWith("lyrics_") || key == KEY_AUTO_ROMANIZE) {
                    flow.value = read(appCtx)
                }
            }
            listener = l
            sp.registerOnSharedPreferenceChangeListener(l)
            stateFlow = flow
            flow
        }.asStateFlow()
    }

    fun setBoolean(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(key, value).apply()
        stateFlow?.value = read(context)
    }

    fun setTextAlign(context: Context, align: LyricsTextAlignOption) {
        prefs(context).edit().putString(KEY_TEXT_ALIGN, align.prefValue).apply()
        stateFlow?.value = read(context)
    }

    fun setActiveTextAlign(context: Context, align: LyricsTextAlignOption) {
        prefs(context).edit().putString(KEY_ACTIVE_TEXT_ALIGN, align.prefValue).apply()
        stateFlow?.value = read(context)
    }

    fun setFontSizeSp(context: Context, sizeSp: Int) {
        prefs(context).edit().putInt(KEY_FONT_SIZE_SP, sizeSp.coerceIn(20, 34)).apply()
        stateFlow?.value = read(context)
    }

    fun setLineSpacing(context: Context, spacing: LyricsSpacingOption) {
        prefs(context).edit().putInt(KEY_LINE_SPACING_EXTRA_SP, spacing.extraSp).apply()
        stateFlow?.value = read(context)
    }

    fun setAnimationStyle(context: Context, styleId: String) {
        prefs(context).edit().putString(KEY_ANIMATION_STYLE, styleId).apply()
        stateFlow?.value = read(context)
    }

    fun setGlobalOffsetMs(context: Context, offsetMs: Int) {
        prefs(context).edit().putInt(KEY_GLOBAL_OFFSET_MS, offsetMs.coerceIn(-2000, 2000)).apply()
        stateFlow?.value = read(context)
    }

    fun setProviderEnabled(context: Context, provider: String, enabled: Boolean) {
        val sp = prefs(context)
        val current = sp.getStringSet(KEY_DISABLED_PROVIDERS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (enabled) {
            current.remove(provider)
        } else {
            val activeCount = LyricsFetcher.PROVIDER_NAMES.count { it !in current }
            if (activeCount <= 1 && provider !in current) return
            current.add(provider)
        }
        sp.edit().putStringSet(KEY_DISABLED_PROVIDERS, current).apply()
        stateFlow?.value = read(context)
    }

    fun moveProvider(context: Context, provider: String, direction: Int) {
        val current = read(context).providerOrder
        val updated = LyricsProviderOrderMath.move(current, provider, direction)
        val json = JSONArray().apply { updated.forEach { put(it) } }.toString()
        prefs(context).edit().putString(KEY_PROVIDER_ORDER, json).apply()
        stateFlow?.value = read(context)
    }

    fun resetDisplayAndProviders(context: Context) {
        prefs(context).edit()
            .remove(KEY_TEXT_ALIGN)
            .remove(KEY_ACTIVE_TEXT_ALIGN)
            .remove(KEY_FONT_SIZE_SP)
            .remove(KEY_LINE_SPACING_EXTRA_SP)
            .remove(KEY_USE_BLUR)
            .remove(KEY_CLICK_TO_SEEK)
            .remove(KEY_AUTO_SCROLL)
            .remove(KEY_SHOW_PROVIDER_BADGE)
            .remove(KEY_ANIMATION_STYLE)
            .remove(KEY_RESPECT_AGENT_POSITIONING)
            .remove(KEY_GLOBAL_OFFSET_MS)
            .remove(KEY_PROVIDER_ORDER)
            .remove(KEY_DISABLED_PROVIDERS)
            .apply()
        stateFlow?.value = read(context)
    }

    private fun parseOrder(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }
}
