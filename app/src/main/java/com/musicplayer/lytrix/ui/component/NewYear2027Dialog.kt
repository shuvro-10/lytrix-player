package com.musicplayer.lytrix.ui.component

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.musicplayer.lytrix.BuildConfig
import com.musicplayer.lytrix.R
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object NewYear2027PopupPolicy {
    private const val PREFS_NAME = "app_preferences"
    private const val KEY_SHOWN = "new_year_2027_popup_shown"

    /**
     * Active from Dec 31, 2026 through Jan 15, 2027 so New Year update/install users
     * see it cleanly, while installs later in the year are not interrupted.
     */
    fun isWithinWindow(year: Int, month1Based: Int, dayOfMonth: Int): Boolean {
        if (year == 2026 && month1Based == 12 && dayOfMonth == 31) return true
        if (year == 2027 && month1Based == 1 && dayOfMonth in 1..15) return true
        return false
    }

    fun isWithinWindow(calendar: Calendar = Calendar.getInstance()): Boolean =
        isWithinWindow(
            year = calendar.get(Calendar.YEAR),
            month1Based = calendar.get(Calendar.MONTH) + 1,
            dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
        )

    fun shouldShow(context: Context, calendar: Calendar = Calendar.getInstance()): Boolean {
        if (!isWithinWindow(calendar)) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return !prefs.getBoolean(KEY_SHOWN, false)
    }

    fun markShown(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_SHOWN, true).apply()
    }
}

@Composable
fun NewYear2027Dialog(
    onDismiss: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "new_year_2027_celebration")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "fireworks_pulse",
    )

    val gold = Color(0xFFFDE68A)
    val warmGold = Color(0xFFFBBF24)
    val skyBlue = Color(0xFF8CD3FF)
    val deepNavy = Color(0xFF0C1524)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(32.dp),
            color = deepNavy,
            tonalElevation = 0.dp,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Animated minimalist golden & icy-cyan fireworks header backdrop
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .align(Alignment.TopCenter),
                ) {
                    val w = size.width
                    val h = size.height

                    // Soft warm gold + icy blue celebration halo behind the app logo
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(warmGold.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(w * 0.36f, h * 0.28f),
                            radius = w * 0.56f,
                        ),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(skyBlue.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(w * 0.68f, h * 0.32f),
                            radius = w * 0.52f,
                        ),
                    )

                    fun drawFireworkBurst(
                        cx: Float,
                        cy: Float,
                        maxR: Float,
                        phaseOffset: Float,
                        rayCount: Int,
                        color: Color,
                    ) {
                        val p = (pulse + phaseOffset) % 1f
                        val scale = 0.45f + 0.55f * sin(p * PI.toFloat())
                        val alpha = (0.28f + 0.50f * sin(p * PI.toFloat())).coerceIn(0f, 0.85f)
                        val inner = maxR * 0.26f * scale
                        val outer = maxR * scale
                        for (i in 0 until rayCount) {
                            val angle = (i.toFloat() / rayCount) * (2f * PI.toFloat())
                            val ca = cos(angle)
                            val sa = sin(angle)
                            drawLine(
                                color = color.copy(alpha = alpha),
                                start = Offset(cx + ca * inner, cy + sa * inner),
                                end = Offset(cx + ca * outer, cy + sa * outer),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    // 4 delicate starburst fireworks framing the real app logo
                    drawFireworkBurst(w * 0.20f, h * 0.26f, 34.dp.toPx(), 0.00f, 14, gold)
                    drawFireworkBurst(w * 0.80f, h * 0.22f, 32.dp.toPx(), 0.35f, 14, skyBlue)
                    drawFireworkBurst(w * 0.10f, h * 0.62f, 22.dp.toPx(), 0.62f, 12, skyBlue)
                    drawFireworkBurst(w * 0.90f, h * 0.56f, 25.dp.toPx(), 0.18f, 12, gold)

                    // Tiny festive sparkle dots
                    val sparkles = listOf(
                        Triple(0.37f, 0.12f, gold),
                        Triple(0.62f, 0.10f, skyBlue),
                        Triple(0.28f, 0.54f, gold),
                        Triple(0.73f, 0.52f, skyBlue),
                        Triple(0.15f, 0.82f, gold),
                        Triple(0.86f, 0.80f, gold),
                    )
                    sparkles.forEachIndexed { idx, (xn, yn, col) ->
                        val twinkle = 0.35f + 0.65f * sin(((pulse * 2f + idx * 0.19f) % 1f) * PI.toFloat())
                        drawCircle(
                            color = col.copy(alpha = 0.72f * twinkle),
                            radius = (1.8f + (idx % 2) * 0.8f).dp.toPx(),
                            center = Offset(w * xn, h * yn),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(6.dp))

                    // Real Lytrix Player App Logo (R.drawable.app_icon) with soft glow container
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        warmGold.copy(alpha = 0.25f),
                                        skyBlue.copy(alpha = 0.25f),
                                    )
                                )
                            )
                            .padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_icon),
                            contentDescription = "Lytrix Player",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp)),
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Version Pill
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f),
                    ) {
                        Text(
                            text = "LYTRIX v${BuildConfig.VERSION_NAME}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            color = Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Happy New Year",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = "2027",
                        style = TextStyle(
                            fontSize = 48.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(gold, warmGold, skyBlue),
                            ),
                        ),
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "Wishing you a year filled with great music, peace, and unforgettable moments. Enjoy the fresh New Year update!",
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(18.dp))

                    // 2 Real v1.0.5 Feature Highlight Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        NewYearHighlightPill(
                            icon = Icons.Rounded.AcUnit,
                            iconTint = skyBlue,
                            label = "Interactive Snowfall",
                        )
                        NewYearHighlightPill(
                            icon = Icons.Rounded.Explore,
                            iconTint = gold,
                            label = "Faster Online Hub",
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = skyBlue,
                            contentColor = Color(0xFF041A2C),
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(
                            text = "Let's Go 2027",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewYearHighlightPill(
    icon: ImageVector,
    iconTint: Color,
    label: String,
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.08f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 1,
            )
        }
    }
}
