/*
 * Metrolist Project (C) 2026 — ported for Lytrix Player
 * Licensed under GNU General Public License v3.0 | See git history for contributors
 */

package com.musicplayer.lytrix.ui.display

import android.app.Activity
import android.os.Build
import android.view.Display
import com.musicplayer.lytrix.data.preferences.AndroidRefreshRateMode
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun Activity.supportedRefreshRatesLabel(): String {
    val display = window?.decorView?.display ?: return "Unknown"
    val rates = display.supportedModes
        .map { it.refreshRate.roundToInt() }
        .distinct()
        .sorted()
    return if (rates.isEmpty()) "Unknown" else rates.joinToString(" / ") { "$it Hz" }
}

internal fun Activity.applyRefreshRatePreference(mode: AndroidRefreshRateMode) {
    val display = window?.decorView?.display ?: return
    val currentMode = display.mode
    val sameResolutionModes = display.supportedModes.filter {
        it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight
    }.ifEmpty { display.supportedModes.toList() }
    val supportedRates = sameResolutionModes.map { it.refreshRate }

    val requestedRate =
        when (mode) {
            AndroidRefreshRateMode.SYSTEM -> 0f
            AndroidRefreshRateMode.MAXIMUM -> supportedRates.maxOrNull() ?: 0f
            AndroidRefreshRateMode.HZ_90 -> resolveRate(90f, supportedRates)
            AndroidRefreshRateMode.HZ_120 -> resolveRate(120f, supportedRates)
            AndroidRefreshRateMode.HZ_144 -> resolveRate(144f, supportedRates)
            AndroidRefreshRateMode.HZ_165 -> resolveRate(165f, supportedRates)
            AndroidRefreshRateMode.HZ_185 -> resolveRate(185f, supportedRates)
        }

    val targetModeId = if (mode == AndroidRefreshRateMode.SYSTEM || requestedRate <= 0f) {
        0
    } else {
        bestDisplayModeForRate(sameResolutionModes, requestedRate)?.modeId ?: 0
    }

    val windowAttributes = window.attributes
    var changed = false
    if (windowAttributes.preferredRefreshRate != requestedRate) {
        windowAttributes.preferredRefreshRate = requestedRate
        changed = true
    }
    if (windowAttributes.preferredDisplayModeId != targetModeId) {
        windowAttributes.preferredDisplayModeId = targetModeId
        changed = true
    }
    if (changed) {
        window.attributes = windowAttributes
    }
}

private fun bestDisplayModeForRate(
    modes: List<Display.Mode>,
    requestedRate: Float,
): Display.Mode? = modes.minByOrNull { abs(it.refreshRate - requestedRate) }

private fun resolveRate(
    requestedRate: Float,
    supportedRates: List<Float>,
): Float =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        requestedRate
    } else {
        supportedRates.minByOrNull { abs(it - requestedRate) } ?: 0f
    }
