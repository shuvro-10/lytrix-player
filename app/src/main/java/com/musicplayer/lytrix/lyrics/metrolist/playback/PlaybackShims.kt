/*
 * Lytrix Player (2026) — minimal Android shims for verbatim Metrolist lyrics engine port
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */

package com.musicplayer.lytrix.lyrics.metrolist.playback

data class PlaybackSeekSource(
    val source: String,
    val metadata: Map<String, String> = emptyMap(),
)

enum class PlaybackEventKind {
    INFO,
    DEBUG,
    PLAYER,
}

object PlaybackEventLog {
    fun debug(kind: PlaybackEventKind = PlaybackEventKind.DEBUG, tag: String = "", message: String = "", videoId: String? = null, details: Map<String, String> = emptyMap()) = Unit
    fun debug(message: String) = Unit
    fun debug(tag: String, message: () -> String) = Unit
    fun debug(kind: PlaybackEventKind, tag: String = "", videoId: String? = null, details: Map<String, Any?> = emptyMap(), message: () -> String) = Unit
}
