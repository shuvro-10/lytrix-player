/*
 * Lytrix Player (2026) — minimal Android shims for verbatim Metrolist lyrics engine port
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */

package com.musicplayer.lytrix.lyrics.metrolist.utils

import android.graphics.BitmapShader
import android.graphics.Shader.TileMode
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlin.time.TimeSource

const val isDesktop: Boolean = false
const val pacesLyricsFrames: Boolean = false

val WHITESPACE_REGEX: Regex = Regex("""\s+""")

fun ImageBitmap.markPixelsImmutable() = Unit

// Exact copy of Metrolist CoilImageBitmap.android.kt
fun ImageBitmap.filteredImageShader(): Shader? =
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            BitmapShader(asAndroidBitmap(), TileMode.CLAMP, TileMode.CLAMP).apply {
                filterMode = BitmapShader.FILTER_MODE_LINEAR
            }
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> null
        else -> BitmapShader(asAndroidBitmap(), TileMode.CLAMP, TileMode.CLAMP)
    }

fun containsJapaneseKanji(text: String): Boolean =
    text.any { ch ->
        val code = ch.code
        code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF
    }

object MusicVideoMatcher {
    fun normalizeTitle(raw: String): String = raw.trim().lowercase().replace(WHITESPACE_REGEX, " ")
    fun normalizeName(raw: String): String = raw.trim().lowercase().replace(WHITESPACE_REGEX, " ")
    fun levenshteinSimilarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val tmp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
                prev = tmp
            }
        }
        return 1.0 - (dp[b.length].toDouble() / maxOf(a.length, b.length).toDouble())
    }
}

val playbackAnimationOrigin: TimeSource.Monotonic.ValueTimeMark = TimeSource.Monotonic.markNow()

fun playbackAnimationDelayMillis(elapsedMs: Long, intervalMs: Long): Long {
    val rem = elapsedMs % intervalMs
    return (intervalMs - rem).coerceIn(1L, intervalMs)
}
