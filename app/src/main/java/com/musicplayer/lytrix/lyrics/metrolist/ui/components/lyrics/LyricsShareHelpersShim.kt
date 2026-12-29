package com.musicplayer.lytrix.lyrics.metrolist.ui.components.lyrics

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.musicplayer.lytrix.lyrics.metrolist.model.LyricsEntry

internal const val LYRICS_SHARE_LINE_LIMIT = 5

internal fun toggleLyricsShareLine(selected: Set<Int>, index: Int): Set<Int> {
    if (index in selected) return selected - index
    if (selected.size >= LYRICS_SHARE_LINE_LIMIT) return selected
    return selected + index
}

internal fun selectedLyricsText(lines: List<LyricsEntry>, selected: Set<Int>): String =
    selected.sorted().mapNotNull { lines.getOrNull(it)?.text?.takeIf(String::isNotBlank) }.joinToString("\n")

internal fun lyricsPaletteTextColor(
    scheme: ColorScheme,
    lightText: Boolean,
): Color =
    if (lightText) {
        if (scheme.primaryFixed.luminance() >= scheme.onPrimaryFixed.luminance()) scheme.primaryFixed else scheme.onPrimaryFixed
    } else {
        scheme.onPrimaryFixedVariant
    }
