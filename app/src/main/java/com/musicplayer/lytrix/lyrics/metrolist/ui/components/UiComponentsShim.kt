/*
 * Lytrix Player (2026) — minimal Android shims for verbatim Metrolist lyrics engine port
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */

package com.musicplayer.lytrix.lyrics.metrolist.ui.components

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

val LocalVisualWorkActive = compositionLocalOf<StateFlow<Boolean>> { MutableStateFlow(true) }

@Composable
fun ContainedLoadingIndicator(modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.85f),
        strokeWidth = 2.5.dp,
    )
}
