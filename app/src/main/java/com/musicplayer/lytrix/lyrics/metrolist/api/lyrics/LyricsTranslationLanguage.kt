package com.musicplayer.lytrix.lyrics.metrolist.api.lyrics

import java.util.Locale

internal fun lyricsTranslationTargetLanguage(preferred: String = "en"): String =
    preferred.trim().lowercase(Locale.ROOT).ifBlank { "en" }

internal fun lyricsTranslationLanguageMatches(candidate: String?, target: String): Boolean {
    if (candidate.isNullOrBlank() || target.isBlank()) return false
    val c = candidate.trim().lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
    val t = target.trim().lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
    return c == t
}
