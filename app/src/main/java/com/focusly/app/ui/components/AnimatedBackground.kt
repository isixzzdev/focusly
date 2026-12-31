package com.focusly.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.focusly.app.ui.theme.BlueAccent
import com.focusly.app.ui.theme.DarkBackground
import com.focusly.app.ui.theme.DarkSurface
import com.focusly.app.ui.theme.ElectricPurple
import com.focusly.app.ui.theme.Lavender
import com.focusly.app.ui.theme.LightBackground
import com.focusly.app.ui.theme.LightLavender
import com.focusly.app.ui.theme.LocalIsDarkTheme
import com.focusly.app.ui.theme.LocalReduceMotion
import com.focusly.app.ui.theme.MintAccent
import com.focusly.app.ui.theme.PinkAccent
import com.focusly.app.ui.theme.PrimaryPurple
import kotlin.math.cos
import kotlin.math.sin

private data class StarParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val phase: Float,
    val speed: Float,
    val color: Color
)

/**
 * Dreamy lavender / deep-violet aurora backdrop with subtle floating bokeh orbs and stars.
 * Respects Android reduced-motion accessibility settings automatically.
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    intense: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val reduceMotion = LocalReduceMotion.current

    val phase = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "aurora")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "auroraPhase"
        )
        value
    }

    val particles = remember(isDark) {
        listOf(
            StarParticle(0.12f, 0.14f, 4f, 0.2f, 1.1f, if (isDark) Lavender else PrimaryPurple),
            StarParticle(0.84f, 0.18f, 3.5f, 1.5f, 0.9f, MintAccent),
            StarParticle(0.28f, 0.34f, 3f, 2.4f, 1.3f, PinkAccent),
            StarParticle(0.74f, 0.42f, 5f, 0.9f, 0.8f, BlueAccent),
            StarParticle(0.18f, 0.68f, 3.2f, 3.1f, 1.0f, PinkAccent),
            StarParticle(0.88f, 0.72f, 4.2f, 4.0f, 1.2f, Lavender),
            StarParticle(0.52f, 0.24f, 2.8f, 5.1f, 0.7f, Color.White),
            StarParticle(0.45f, 0.82f, 3.4f, 2.0f, 1.0f, MintAccent)
        )
    }

    val baseBrush = when {
        intense -> Brush.verticalGradient(
            listOf(Color(0xFF4F2CA6), PrimaryPurple, ElectricPurple, Color(0xFF28174E))
        )
        isDark -> Brush.verticalGradient(
            listOf(DarkBackground, Color(0xFF17112E), DarkSurface, DarkBackground)
        )
        else -> Brush.verticalGradient(
            listOf(Color(0xFFF3EEFF), LightBackground, Color(0xFFFCFAFF), LightLavender.copy(alpha = 0.55f))
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val orb1 = Offset(
                x = w * (0.20f + 0.06f * sin(phase)),
                y = h * (0.14f + 0.04f * cos(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (intense) PinkAccent else Lavender).copy(alpha = if (isDark || intense) 0.28f else 0.40f),
                        Color.Transparent
                    ),
                    center = orb1,
                    radius = w * 0.55f
                ),
                center = orb1,
                radius = w * 0.55f
            )

            val orb2 = Offset(
                x = w * (0.85f + 0.05f * cos(phase)),
                y = h * (0.28f + 0.05f * sin(phase * 1.1f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BlueAccent.copy(alpha = if (isDark || intense) 0.22f else 0.32f),
                        Color.Transparent
                    ),
                    center = orb2,
                    radius = w * 0.52f
                ),
                center = orb2,
                radius = w * 0.52f
            )

            val orb3 = Offset(
                x = w * (0.35f + 0.07f * cos(phase * 0.8f)),
                y = h * (0.78f + 0.04f * sin(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MintAccent.copy(alpha = if (isDark || intense) 0.16f else 0.25f),
                        Color.Transparent
                    ),
                    center = orb3,
                    radius = w * 0.48f
                ),
                center = orb3,
                radius = w * 0.48f
            )

            particles.forEach { p ->
                val dx = sin(phase * p.speed + p.phase) * 18f
                val dy = cos(phase * p.speed + p.phase) * 24f
                val twinkle = 0.45f + 0.55f * ((sin(phase * 2f + p.phase) + 1f) / 2f)
                drawCircle(
                    color = p.color.copy(alpha = (if (intense) 0.72f else if (isDark) 0.45f else 0.32f) * twinkle),
                    radius = p.radius * density * 0.5f,
                    center = Offset(w * p.xFraction + dx, h * p.yFraction + dy)
                )
            }
        }
        content()
    }
}
