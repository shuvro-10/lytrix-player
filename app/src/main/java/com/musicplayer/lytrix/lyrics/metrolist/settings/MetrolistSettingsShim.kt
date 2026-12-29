/*
 * Lytrix Player (2026) — minimal Android shims for verbatim Metrolist lyrics engine port
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */

@file:Suppress("ktlint:standard:no-wildcard-imports")

package com.musicplayer.lytrix.lyrics.metrolist.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.musicplayer.lytrix.data.preferences.LyricsConfig

enum class PlayerBackgroundStyle {
    DEFAULT,
    GRADIENT,
    BLUR,
    LIQUID,
}

/**
 * Snapshot-backed Compose state object mirroring Metrolist `Settings.shared` for the verbatim
 * `LyricsView` / `Lines` / `words/` engine. Kept in sync with Lytrix's [LyricsConfig].
 */
class Settings private constructor() {
    var globalLyricsOffsetMs by mutableIntStateOf(0)
    var isLyricsRomanizationActive by mutableStateOf(false)
    var lyricsActiveByRealTiming by mutableStateOf(true)
    var lyricsAlwaysShowBackgroundLines by mutableStateOf(true)
    var lyricsAnimationStyle by mutableStateOf("Apple")
    var lyricsAutoScroll by mutableStateOf(true)
    var lyricsClickToSeek by mutableStateOf(true)
    var lyricsLineSpacing by mutableFloatStateOf(1.0f)
    var lyricsNeutralColor by mutableStateOf(false)
    var lyricsPlusLighter by mutableStateOf(false)
    var lyricsProgressiveBlur by mutableStateOf(true)
    var lyricsRomanizeAsMain by mutableStateOf(false)
    var lyricsShowOriginalLyrics by mutableStateOf(true)
    var lyricsShowTranslations by mutableStateOf(true)
    var lyricsSyllableRomanizationEnabled by mutableStateOf(true)
    var lyricsTextPosition by mutableStateOf("LEFT")
    var lyricsTextSize by mutableFloatStateOf(26f)
    var playbackSpeed by mutableFloatStateOf(1f)
    var playerBackgroundStyle by mutableStateOf(PlayerBackgroundStyle.BLUR)
    var respectAgentPositioning by mutableStateOf(true)
    var onLyricsTextSizeChanged: ((Int) -> Unit)? = null

    fun applyConfig(cfg: LyricsConfig, animationStyle: String = lyricsAnimationStyle, respectAgents: Boolean = respectAgentPositioning, autoScroll: Boolean = cfg.autoScroll, showTranslations: Boolean = true, playbackSpeed: Float = 1f) {
        lyricsTextPosition = cfg.textAlign.prefValue
        lyricsTextSize = cfg.fontSizeSp.toFloat()
        lyricsLineSpacing = when (cfg.lineSpacing.extraSp) {
            6 -> 1.15f
            16 -> 1.45f
            else -> 1.28f
        }
        lyricsProgressiveBlur = cfg.useBlurEffect
        lyricsClickToSeek = cfg.clickToSeek
        lyricsAutoScroll = autoScroll
        globalLyricsOffsetMs = cfg.globalOffsetMs
        lyricsAnimationStyle = animationStyle
        respectAgentPositioning = respectAgents
        lyricsShowTranslations = showTranslations
        this.playbackSpeed = playbackSpeed
    }

    companion object {
        val shared: Settings = Settings()
    }
}

object LyricsTextSizeRange {
    const val MIN = 18f
    const val MAX = 40f
}

fun zoomedLyricsTextSize(current: Float, zoom: Float): Float =
    (current * zoom).coerceIn(LyricsTextSizeRange.MIN, LyricsTextSizeRange.MAX)
