package com.musicplayer.lytrix.lyrics.metrolist.ui.utils

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect



@Composable
fun Modifier.queueVerticalBlur(
    blurHeight: Dp,
    maxRadius: Dp,
    enabled: Boolean,
): Modifier {
    if (!enabled) return this

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        return queueVerticalBlurTiramisu(blurHeight, maxRadius)
    }

    return this
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.queueVerticalBlurTiramisu(
    blurHeight: Dp,
    maxRadius: Dp,
): Modifier {
    val density = LocalDensity.current
    val shaderH = remember { runCatching { RuntimeShader(PROGRESSIVE_BLUR_H_SKSL) }.getOrNull() }
    val shaderV = remember { runCatching { RuntimeShader(PROGRESSIVE_BLUR_V_SKSL) }.getOrNull() }

    if (shaderH == null || shaderV == null) {
        return this
    }

    val effect = remember(shaderH, shaderV) { ProgressiveBlurEffect(shaderH, shaderV, "startY", "endY") }
    return this.graphicsLayer {
        val w = size.width
        val h = size.height
        if (w > 0f && h > 0f) {
            val blurHeightPx = with(density) { blurHeight.toPx() }
            renderEffect =
                effect.get(
                    with(density) { maxRadius.toPx() },
                    w,
                    h,
                    (h - blurHeightPx).coerceAtLeast(0f),
                    h - with(density) { 6.dp.toPx() },
                )
        }
    }
}

@Composable
fun Modifier.artworkHorizontalProgressiveBlur(
    leftStartFraction: Float,
    leftEndFraction: Float,
    rightStartFraction: Float,
    rightEndFraction: Float,
    maxRadius: Dp,
    enabled: Boolean,
): Modifier {
    if (!enabled) return this

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        return artworkHorizontalProgressiveBlurTiramisu(
            leftStartFraction,
            leftEndFraction,
            rightStartFraction,
            rightEndFraction,
            maxRadius,
        )
    }

    return this
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.artworkHorizontalProgressiveBlurTiramisu(
    leftStartFraction: Float,
    leftEndFraction: Float,
    rightStartFraction: Float,
    rightEndFraction: Float,
    maxRadius: Dp,
): Modifier {
    val density = LocalDensity.current
    val shaderH = remember { runCatching { RuntimeShader(PROGRESSIVE_BLUR_HORIZONTAL_H_SKSL) }.getOrNull() }
    val shaderV = remember { runCatching { RuntimeShader(PROGRESSIVE_BLUR_HORIZONTAL_V_SKSL) }.getOrNull() }

    if (shaderH == null || shaderV == null) {
        return this
    }

    val effect =
        remember(shaderH, shaderV) { ProgressiveBlurEffect(shaderH, shaderV, "leftStartX", "leftEndX", "rightStartX", "rightEndX") }
    return this.graphicsLayer {
        val w = size.width
        val h = size.height
        if (w > 0f && h > 0f) {
            renderEffect =
                effect.get(
                    with(density) { maxRadius.toPx() },
                    w,
                    h,
                    w * leftStartFraction,
                    w * leftEndFraction,
                    w * rightStartFraction,
                    w * rightEndFraction,
                )
        }
    }
}

@Composable
fun Modifier.artworkVerticalProgressiveBlur(
    topStartFraction: () -> Float,
    topEndFraction: () -> Float,
    bottomStartFraction: () -> Float,
    bottomEndFraction: () -> Float,
    maxRadius: Dp,
    enabled: Boolean,
): Modifier {
    if (!enabled) return this

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        return artworkVerticalProgressiveBlurTiramisu(
            topStartFraction,
            topEndFraction,
            bottomStartFraction,
            bottomEndFraction,
            maxRadius,
        )
    }

    return this
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.artworkVerticalProgressiveBlurTiramisu(
    topStartFraction: () -> Float,
    topEndFraction: () -> Float,
    bottomStartFraction: () -> Float,
    bottomEndFraction: () -> Float,
    maxRadius: Dp,
): Modifier {
    val density = LocalDensity.current
    val shaderH = remember { runCatching { RuntimeShader(PROGRESSIVE_BLUR_VERTICAL_H_SKSL) }.getOrNull() }
    val shaderV = remember { runCatching { RuntimeShader(PROGRESSIVE_BLUR_VERTICAL_V_SKSL) }.getOrNull() }

    if (shaderH == null || shaderV == null) {
        return this
    }

    val effect =
        remember(shaderH, shaderV) { ProgressiveBlurEffect(shaderH, shaderV, "topStartY", "topEndY", "bottomStartY", "bottomEndY") }
    return this.graphicsLayer {
        val w = size.width
        val h = size.height
        if (w > 0f && h > 0f) {
            renderEffect =
                effect.get(
                    with(density) { maxRadius.toPx() },
                    w,
                    h,
                    h * topStartFraction(),
                    h * topEndFraction(),
                    h * bottomStartFraction(),
                    h * bottomEndFraction(),
                )
        }
    }
}

/** Rebuilds the two-pass shader effect only when its uniforms change; layer updates can repeat the same values. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class ProgressiveBlurEffect(
    private val shaderH: RuntimeShader,
    private val shaderV: RuntimeShader,
    private vararg val edgeUniforms: String,
) {
    private val uniforms = FloatArray(3 + edgeUniforms.size) { Float.NaN }
    private var effect: ComposeRenderEffect? = null

    fun get(
        radiusPx: Float,
        width: Float,
        height: Float,
        vararg edges: Float,
    ): ComposeRenderEffect {
        val values = floatArrayOf(radiusPx, width, height, *edges)
        effect?.let { if (values.contentEquals(uniforms)) return it }
        values.copyInto(uniforms)
        for (shader in arrayOf(shaderH, shaderV)) {
            shader.setFloatUniform("blurRadius", radiusPx)
            shader.setFloatUniform("crop", 0f, 0f, width, height)
            edgeUniforms.forEachIndexed { index, name -> shader.setFloatUniform(name, edges[index]) }
        }
        return RenderEffect
            .createChainEffect(
                RenderEffect.createRuntimeShaderEffect(shaderV, "content"),
                RenderEffect.createRuntimeShaderEffect(shaderH, "content"),
            ).asComposeRenderEffect()
            .also { effect = it }
    }
}
