/*
 * Lytrix Player (2026) — minimal Android shims for verbatim Metrolist lyrics engine port
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */

package com.musicplayer.lytrix.lyrics.metrolist.model

enum class LyricsProvider {
    AUTO,
    BETTERLYRICS,
    KUGOU,
    LRCLIB,
    LRCRED,
    LYPRIO,
    PAXSENIX,
    SIMPMUSIC,
    UNISON,
    LIMUSIC,
    USER,
    YOUTUBE,
    YOUTUBESUBTITLE,
}

data class LyricsTranslationProgress(
    val lines: Set<Int> = emptySet(),
    val backgroundLines: Set<Int> = emptySet(),
) {
    val isTranslating: Boolean get() = lines.isNotEmpty() || backgroundLines.isNotEmpty()
}
