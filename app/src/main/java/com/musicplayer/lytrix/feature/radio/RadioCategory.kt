package com.musicplayer.lytrix.feature.radio

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Nightlife
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SpatialAudio
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Nightlife
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SpatialAudio
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector

enum class RadioCategory(val apiTag: String?, val displayName: String) {
    Popular(null, "Popular"),
    Music("music", "Music"),
    Pop("pop", "Pop"),
    Rock("rock", "Rock"),
    HipHop("hip hop", "Hip Hop"),
    Electronic("electronic", "Electronic"),
    Dance("dance", "Dance"),
    Chill("chillout", "Chill"),
    Jazz("jazz", "Jazz"),
    Classical("classical", "Classical"),
    News("news", "News"),
    Talk("talk", "Talk"),
    Sport("sports", "Sport"),
    Local("local", "Local"),
    Worldwide(null, "Worldwide");

    fun outlinedIcon(): ImageVector = when (this) {
        Popular -> Icons.Outlined.Whatshot
        Music -> Icons.Outlined.MusicNote
        Pop -> Icons.Outlined.AutoAwesome
        Rock -> Icons.Outlined.GraphicEq
        HipHop -> Icons.Outlined.Mic
        Electronic -> Icons.Outlined.Radio
        Dance -> Icons.Outlined.Nightlife
        Chill -> Icons.Outlined.Headphones
        Jazz -> Icons.Outlined.SpatialAudio
        Classical -> Icons.Outlined.Piano
        News -> Icons.Outlined.Newspaper
        Talk -> Icons.Outlined.RecordVoiceOver
        Sport -> Icons.Outlined.DirectionsRun
        Local -> Icons.Outlined.Place
        Worldwide -> Icons.Outlined.Public
    }

    fun filledIcon(): ImageVector = when (this) {
        Popular -> Icons.Filled.Whatshot
        Music -> Icons.Filled.MusicNote
        Pop -> Icons.Filled.AutoAwesome
        Rock -> Icons.Filled.GraphicEq
        HipHop -> Icons.Filled.Mic
        Electronic -> Icons.Filled.Radio
        Dance -> Icons.Filled.Nightlife
        Chill -> Icons.Filled.Headphones
        Jazz -> Icons.Filled.SpatialAudio
        Classical -> Icons.Filled.Piano
        News -> Icons.Filled.Newspaper
        Talk -> Icons.Filled.RecordVoiceOver
        Sport -> Icons.Filled.DirectionsRun
        Local -> Icons.Filled.Place
        Worldwide -> Icons.Filled.Public
    }
}
