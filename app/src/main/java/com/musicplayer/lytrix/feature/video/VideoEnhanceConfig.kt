package com.musicplayer.lytrix.feature.video

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Matches Nosved Player's Smart Enhance modes (Off / Default / Custom)
 * plus optional one-tap cinematic presets.
 */
enum class VideoEnhancePreset(val label: String) {
    OFF("Off"),
    DEFAULT("Default"),
    VIVID("Vivid"),
    CINEMA("Cinema"),
    WARM("Warm"),
    COOL("Cool"),
    NIGHT("Night"),
    CRISP("Crisp"),
    CUSTOM("Custom"),
}

enum class VideoAspectMode(val label: String) {
    FIT("Fit"),
    CROP("Crop"),
    STRETCH("Stretch"),
    ORIGINAL("100%"),
}

enum class VideoOrientationMode(val label: String) {
    AUTO("Auto"),
    LANDSCAPE("Landscape"),
    PORTRAIT("Portrait"),
}

/**
 * Real-time visual enhancement configuration using Nosved Player's exact -100..+100 integer scale.
 * Default mode mirrors Nosved's VisualEffectsController (Saturation +25, Contrast +8, Gamma +3).
 * Applied via GPU RenderEffect ColorMatrix on TextureView (Android 12+) with zero APK bloat.
 */
data class VideoEnhanceConfig(
    val preset: VideoEnhancePreset = VideoEnhancePreset.OFF,
    val saturation: Int = 0,   // -100 .. +100
    val contrast: Int = 0,     // -100 .. +100
    val brightness: Int = 0,   // -100 .. +100
    val gamma: Int = 0,        // -100 .. +100
    val hue: Int = 0,          // -100 .. +100
) {
    val effectiveSaturation: Int
        get() = when (preset) {
            VideoEnhancePreset.OFF -> 0
            VideoEnhancePreset.DEFAULT -> DEFAULT_SATURATION
            else -> saturation
        }

    val effectiveContrast: Int
        get() = when (preset) {
            VideoEnhancePreset.OFF -> 0
            VideoEnhancePreset.DEFAULT -> DEFAULT_CONTRAST
            else -> contrast
        }

    val effectiveBrightness: Int
        get() = when (preset) {
            VideoEnhancePreset.OFF -> 0
            VideoEnhancePreset.DEFAULT -> DEFAULT_BRIGHTNESS
            else -> brightness
        }

    val effectiveGamma: Int
        get() = when (preset) {
            VideoEnhancePreset.OFF -> 0
            VideoEnhancePreset.DEFAULT -> DEFAULT_GAMMA
            else -> gamma
        }

    val effectiveHue: Int
        get() = when (preset) {
            VideoEnhancePreset.OFF -> 0
            VideoEnhancePreset.DEFAULT -> DEFAULT_HUE
            else -> hue
        }

    val isNeutral: Boolean
        get() = preset == VideoEnhancePreset.OFF ||
            (effectiveSaturation == 0 &&
                effectiveContrast == 0 &&
                effectiveBrightness == 0 &&
                effectiveGamma == 0 &&
                effectiveHue == 0)

    companion object {
        // Exact Nosved VisualEffectsController EnhanceMode.DEFAULT values
        const val DEFAULT_SATURATION = 25
        const val DEFAULT_CONTRAST = 8
        const val DEFAULT_BRIGHTNESS = 0
        const val DEFAULT_GAMMA = 3
        const val DEFAULT_HUE = 0

        fun forPreset(preset: VideoEnhancePreset): VideoEnhanceConfig = when (preset) {
            VideoEnhancePreset.OFF -> VideoEnhanceConfig(VideoEnhancePreset.OFF)
            VideoEnhancePreset.DEFAULT -> VideoEnhanceConfig(
                preset = VideoEnhancePreset.DEFAULT,
                saturation = DEFAULT_SATURATION,
                contrast = DEFAULT_CONTRAST,
                brightness = DEFAULT_BRIGHTNESS,
                gamma = DEFAULT_GAMMA,
                hue = DEFAULT_HUE,
            )
            VideoEnhancePreset.VIVID -> VideoEnhanceConfig(
                preset = VideoEnhancePreset.VIVID,
                saturation = 38,
                contrast = 16,
                brightness = 4,
                gamma = 5,
                hue = 0,
            )
            VideoEnhancePreset.CINEMA -> VideoEnhanceConfig(
                preset = VideoEnhancePreset.CINEMA,
                saturation = -8,
                contrast = 18,
                brightness = -4,
                gamma = -5,
                hue = -3,
            )
            VideoEnhancePreset.WARM -> VideoEnhanceConfig(
                preset = VideoEnhancePreset.WARM,
                saturation = 12,
                contrast = 6,
                brightness = 3,
                gamma = 3,
                hue = -8,
            )
            VideoEnhancePreset.COOL -> VideoEnhanceConfig(
                preset = VideoEnhancePreset.COOL,
                saturation = 8,
                contrast = 8,
                brightness = 2,
                gamma = 3,
                hue = 9,
            )
            VideoEnhancePreset.NIGHT -> VideoEnhanceConfig(
                preset = VideoEnhancePreset.NIGHT,
                saturation = -5,
                contrast = 10,
                brightness = 24,
                gamma = 26,
                hue = 0,
            )
            VideoEnhancePreset.CRISP -> VideoEnhanceConfig(
                preset = VideoEnhancePreset.CRISP,
                saturation = 14,
                contrast = 28,
                brightness = 3,
                gamma = 6,
                hue = 0,
            )
            VideoEnhancePreset.CUSTOM -> VideoEnhanceConfig(
                preset = VideoEnhancePreset.CUSTOM,
                saturation = DEFAULT_SATURATION,
                contrast = DEFAULT_CONTRAST,
                brightness = DEFAULT_BRIGHTNESS,
                gamma = DEFAULT_GAMMA,
                hue = DEFAULT_HUE,
            )
        }

        /**
         * Builds a 4x5 row-major Android ColorMatrix float array (20 floats) from Nosved's
         * -100..+100 integer parameters.
         */
        fun buildColorMatrixValues(config: VideoEnhanceConfig): FloatArray {
            val sat = (1f + config.effectiveSaturation.coerceIn(-100, 100) / 100f).coerceIn(0f, 2f)
            val con = (1f + config.effectiveContrast.coerceIn(-100, 100) * 0.008f).coerceIn(0.35f, 1.9f)
            val brightShift = (config.effectiveBrightness.coerceIn(-100, 100) / 100f) * 110f
            val gamNorm = config.effectiveGamma.coerceIn(-100, 100) / 100f
            val hueRad = (config.effectiveHue.coerceIn(-100, 100) / 100f) * PI.toFloat()

            // 1. Saturation matrix (Rec.709 luminance weights)
            val invSat = 1f - sat
            val rw = 0.2126f * invSat
            val gw = 0.7152f * invSat
            val bw = 0.0722f * invSat
            val satM = floatArrayOf(
                rw + sat, gw, bw, 0f, 0f,
                rw, gw + sat, bw, 0f, 0f,
                rw, gw, bw + sat, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )

            // 2. Hue rotation matrix
            val cosH = cos(hueRad)
            val sinH = sin(hueRad)
            val hueM = floatArrayOf(
                0.213f + cosH * 0.787f - sinH * 0.213f,
                0.715f - cosH * 0.715f - sinH * 0.715f,
                0.072f - cosH * 0.072f + sinH * 0.928f,
                0f, 0f,
                0.213f - cosH * 0.213f + sinH * 0.143f,
                0.715f + cosH * 0.285f + sinH * 0.140f,
                0.072f - cosH * 0.072f - sinH * 0.283f,
                0f, 0f,
                0.213f - cosH * 0.213f - sinH * 0.787f,
                0.715f - cosH * 0.715f + sinH * 0.715f,
                0.072f + cosH * 0.928f + sinH * 0.072f,
                0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )

            // 3. Contrast + Gamma lift + Brightness
            val gammaGain = 1f + gamNorm * 0.28f
            val gammaLift = gamNorm * 24f
            val scale = con * gammaGain
            val translate = (-0.5f * con + 0.5f) * 255f + brightShift + gammaLift
            val cbM = floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            )

            return multiply4x5(cbM, multiply4x5(hueM, satM))
        }

        /** Maps Smart Audio Boost percentage (100%..200%) to LoudnessEnhancer gain in millibels (0..1200 mB). */
        fun boostPercentToMillibels(boostPercent: Int): Int {
            val clamped = boostPercent.coerceIn(100, 200)
            return (clamped - 100) * 12
        }

        private fun multiply4x5(a: FloatArray, b: FloatArray): FloatArray {
            val out = FloatArray(20)
            for (row in 0..3) {
                val r = row * 5
                for (col in 0..3) {
                    out[r + col] =
                        a[r] * b[col] +
                        a[r + 1] * b[5 + col] +
                        a[r + 2] * b[10 + col] +
                        a[r + 3] * b[15 + col]
                }
                out[r + 4] =
                    a[r] * b[4] +
                    a[r + 1] * b[9] +
                    a[r + 2] * b[14] +
                    a[r + 3] * b[19] +
                    a[r + 4]
            }
            return out
        }
    }
}
