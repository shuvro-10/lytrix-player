package com.musicplayer.lytrix.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.materialkolor.PaletteStyle

/**
 * MaterialKolor palette flavors exposed in Appearance Settings.
 */
enum class ThemePaletteStyle(
    val key: String,
    val label: String,
    val description: String,
    val materialKolorStyle: PaletteStyle,
) {
    TONAL_SPOT("TONAL_SPOT", "Tonal Spot", "Balanced Material 3 default", PaletteStyle.TonalSpot),
    VIBRANT("VIBRANT", "Vibrant", "Rich, punchy color accents", PaletteStyle.Vibrant),
    EXPRESSIVE("EXPRESSIVE", "Expressive", "Bold, playful M3 Expressive tones", PaletteStyle.Expressive),
    NEUTRAL("NEUTRAL", "Neutral", "Subtle, calm low-saturation surfaces", PaletteStyle.Neutral),
    MONOCHROME("MONOCHROME", "Monochrome", "Minimal grayscale contrast", PaletteStyle.Monochrome),
    ;

    companion object {
        fun fromKey(key: String?): ThemePaletteStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: TONAL_SPOT
    }
}

/**
 * Unified MiniPlayer layout styles (shared across Offline & Online playback).
 */
enum class MiniPlayerStyle(
    val key: String,
    val label: String,
    val subtitle: String,
) {
    EXPRESSIVE("EXPRESSIVE", "Expressive", "Pill bar with scalloped artwork & wavy ring"),
    MODERN("MODERN", "Modern", "Rounded bar with circular wavy progress"),
    CLASSIC("CLASSIC", "Classic", "Compact bar with square art & slim bottom bar"),
    ;

    companion object {
        fun fromKey(key: String?): MiniPlayerStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MODERN
    }
}

/**
 * Unified MiniPlayer background treatments (solves song-color sync for both Offline & Online).
 */
enum class MiniPlayerBackground(
    val key: String,
    val label: String,
    val subtitle: String,
) {
    THEMED("THEMED", "Themed", "Matches app theme, never shifts with song"),
    GRADIENT("GRADIENT", "Song Gradient", "Dynamic radial colors from song artwork"),
    BLURRED_ARTWORK("BLURRED_ARTWORK", "Blurred Artwork", "Softly blurred song cover background"),
    SOLID_BLACK("SOLID_BLACK", "Solid Black", "True AMOLED pitch-black container"),
    ;

    /** True when white foreground text should always be used regardless of app Light/Dark mode. */
    val usesDarkSurface: Boolean
        get() = this != THEMED

    companion object {
        fun fromKey(key: String?): MiniPlayerBackground =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GRADIENT
    }
}

/**
 * Action buttons configurable and reorderable in MiniPlayer Settings.
 */
enum class MiniPlayerButton(
    val key: String,
    val label: String,
) {
    PREVIOUS("PREVIOUS", "Previous"),
    PLAY_PAUSE("PLAY_PAUSE", "Play / Pause"),
    NEXT("NEXT", "Next"),
    LIKE("LIKE", "Favorite"),
    PLAYLIST("PLAYLIST", "Add to playlist"),
    ;

    companion object {
        const val MAX_BUTTONS = 4
        const val EMPTY_TOKEN = "NONE"

        val DEFAULT_BUTTONS: List<MiniPlayerButton> = listOf(PREVIOUS, PLAY_PAUSE, NEXT)
        val DEFAULT_SERIALIZED: String = serialize(DEFAULT_BUTTONS)

        fun parse(raw: String?): List<MiniPlayerButton> {
            if (raw == null || raw.isBlank()) return DEFAULT_BUTTONS
            if (raw.trim().equals(EMPTY_TOKEN, ignoreCase = true)) return emptyList()
            return raw.split(',')
                .mapNotNull { token ->
                    val cleaned = token.trim()
                    entries.firstOrNull { it.key.equals(cleaned, ignoreCase = true) }
                }
                .distinct()
                .take(MAX_BUTTONS)
        }

        fun serialize(buttons: List<MiniPlayerButton>): String {
            val sanitized = buttons.distinct().take(MAX_BUTTONS)
            return if (sanitized.isEmpty()) EMPTY_TOKEN else sanitized.joinToString(",") { it.key }
        }
    }
}

/**
 * Pure math helpers for Appearance & MiniPlayer interactions (covered by JVM unit tests).
 */
object AppearanceMath {
    /**
     * Converts a 0..100 sensitivity percent into a horizontal drag threshold in pixels.
     * Higher sensitivity = smaller threshold (easier swipe). At 50%, returns ~1.0x basePx.
     */
    fun computeSwipeThresholdPx(baseThresholdPx: Float, sensitivityPercent: Int): Float {
        val clamped = sensitivityPercent.coerceIn(0, 100)
        val factor = (150f - clamped) / 100f // 0 -> 1.5x, 50 -> 1.0x, 100 -> 0.5x
        return (baseThresholdPx * factor).coerceAtLeast(32f)
    }

    fun clampSliderThicknessDp(value: Int): Int = value.coerceIn(2, 10)
}

enum class DefaultStartTab(
    val key: String,
    val label: String,
    val subtitle: String,
) {
    OFFLINE("OFFLINE", "Offline Library", "Open on your local device songs"),
    ONLINE("ONLINE", "Online Music", "Open on YouTube, Spotify & Radio"),
    ;

    companion object {
        fun fromKey(key: String?): DefaultStartTab =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OFFLINE
    }
}

/**
 * Snapshot of all Appearance & MiniPlayer preferences exposed via [LocalAppearanceSettings].
 */
data class AppearanceSettingsState(
    val paletteStyle: ThemePaletteStyle = ThemePaletteStyle.TONAL_SPOT,
    val miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.MODERN,
    val miniPlayerBackground: MiniPlayerBackground = MiniPlayerBackground.GRADIENT,
    val miniPlayerButtons: List<MiniPlayerButton> = MiniPlayerButton.DEFAULT_BUTTONS,
    val miniPlayerCookieArtwork: Boolean = true,
    val miniPlayerShapeMotion: Boolean = true,
    val miniPlayerShowProgress: Boolean = true,
    val miniPlayerArtworkPlayback: Boolean = false,
    val multilineSongTitles: Boolean = false,
    val swipeToChangeTrack: Boolean = true,
    val swipeSensitivity: Int = 50,
    val hapticsEnabled: Boolean = true,
    val sliderTrackThicknessDp: Int = 4,
    val defaultStartTab: DefaultStartTab = DefaultStartTab.OFFLINE,
)

val LocalAppearanceSettings = staticCompositionLocalOf { AppearanceSettingsState() }
