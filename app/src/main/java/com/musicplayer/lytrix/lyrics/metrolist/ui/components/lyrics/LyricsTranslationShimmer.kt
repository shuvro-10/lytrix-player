package com.musicplayer.lytrix.lyrics.metrolist.ui.components.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
internal fun rememberTranslationShimmer(enabled: Boolean): State<Float>? = null

internal fun Modifier.lyricsTranslationShimmer(
    phase: State<Float>?,
    color: Color,
): Modifier = this
