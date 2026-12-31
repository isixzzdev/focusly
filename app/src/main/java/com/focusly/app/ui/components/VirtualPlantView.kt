package com.focusly.app.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.focusly.app.ui.theme.Lavender
import com.focusly.app.ui.theme.LocalReduceMotion
import com.focusly.app.ui.theme.MintAccent
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccent
import com.focusly.app.ui.theme.PinkAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple

/**
 * Custom animated Canvas Virtual Study Plant with 6 joyful growth stages:
 * 1. Seed, 2. Small Sprout, 3. Young Plant, 4. Growing Plant, 5. Mature Plant, 6. Flowering Plant.
 * Supports decorative pot/environment themes unlocked as students earn XP.
 */
@Composable
fun VirtualPlantView(
    stage: Int,
    environmentTheme: String = "LAVENDER",
    modifier: Modifier = Modifier,
    size: Dp = 150.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val sway = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "plantSway")
        val value by transition.animateFloat(
            initialValue = -3.2f,
            targetValue = 3.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(3200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "swayAngle"
        )
        value
    }

    val potColors = when (environmentTheme.uppercase()) {
        "SAKURA" -> listOf(Color(0xFFF6C2DC), Color(0xFFD884AE))
        "MINT" -> listOf(Color(0xFFA6E6D1), Color(0xFF4BB591))
        "STARLIGHT" -> listOf(Color(0xFFA9C8FF), Color(0xFF5D7FE0))
        else -> listOf(Color(0xFFC5ACFF), PrimaryPurple)
    }

    val clampedStage = stage.coerceIn(1, 6)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f

        // Soft glowing aura behind the plant
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Lavender.copy(alpha = 0.36f), Color.Transparent),
                center = Offset(cx, h * 0.48f),
                radius = w * 0.45f
            ),
            center = Offset(cx, h * 0.48f),
            radius = w * 0.45f
        )

        // Pot body
        val potTop = h * 0.68f
        val potH = h * 0.25f
        val potWTop = w * 0.46f
        val potWBot = w * 0.34f
        val potPath = Path().apply {
            moveTo(cx - potWTop / 2f, potTop)
            lineTo(cx + potWTop / 2f, potTop)
            lineTo(cx + potWBot / 2f, potTop + potH)
            lineTo(cx - potWBot / 2f, potTop + potH)
            close()
        }
        drawPath(
            path = potPath,
            brush = Brush.linearGradient(potColors, Offset(cx - potWTop / 2f, potTop), Offset(cx + potWTop / 2f, potTop + potH))
        )
        // Pot rim
        drawRoundRect(
            color = potColors.first(),
            topLeft = Offset(cx - potWTop * 0.56f, potTop - h * 0.045f),
            size = Size(potWTop * 1.12f, h * 0.07f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        // Soil
        drawOval(
            color = Color(0xFF5C423B),
            topLeft = Offset(cx - potWTop * 0.42f, potTop - h * 0.03f),
            size = Size(potWTop * 0.84f, h * 0.045f)
        )

        val stemBase = Offset(cx, potTop - h * 0.01f)

        rotate(degrees = sway, pivot = stemBase) {
            when (clampedStage) {
                1 -> {
                    // Stage 1: Cute cozy seed peeking from soil
                    drawOval(
                        brush = Brush.radialGradient(listOf(Color(0xFFE0B47C), Color(0xFFA06C3A))),
                        topLeft = Offset(cx - w * 0.07f, stemBase.y - h * 0.08f),
                        size = Size(w * 0.14f, h * 0.10f)
                    )
                    drawCircle(color = MintAccent.copy(alpha = 0.85f), radius = w * 0.02f, center = Offset(cx, stemBase.y - h * 0.12f))
                }
                else -> {
                    val stemHeight = when (clampedStage) {
                        2 -> h * 0.16f
                        3 -> h * 0.25f
                        4 -> h * 0.33f
                        5 -> h * 0.40f
                        else -> h * 0.44f
                    }
                    val topY = stemBase.y - stemHeight
                    // Main stem
                    drawLine(
                        brush = Brush.verticalGradient(listOf(MintAccent, MintAccentDeep)),
                        start = stemBase,
                        end = Offset(cx, topY),
                        strokeWidth = w * 0.038f,
                        cap = StrokeCap.Round
                    )

                    fun drawLeaf(anchor: Offset, length: Float, angle: Float, color: Color = MintAccentDeep) {
                        rotate(degrees = angle, pivot = anchor) {
                            val leafPath = Path().apply {
                                moveTo(anchor.x, anchor.y)
                                cubicTo(
                                    anchor.x - length * 0.45f, anchor.y - length * 0.35f,
                                    anchor.x - length * 0.30f, anchor.y - length * 0.95f,
                                    anchor.x, anchor.y - length
                                )
                                cubicTo(
                                    anchor.x + length * 0.30f, anchor.y - length * 0.95f,
                                    anchor.x + length * 0.45f, anchor.y - length * 0.35f,
                                    anchor.x, anchor.y
                                )
                                close()
                            }
                            drawPath(
                                leafPath,
                                brush = Brush.linearGradient(listOf(MintAccent, color))
                            )
                        }
                    }

                    // Bottom pair (stages 2+)
                    drawLeaf(Offset(cx, stemBase.y - stemHeight * 0.45f), w * 0.16f, -52f)
                    drawLeaf(Offset(cx, stemBase.y - stemHeight * 0.45f), w * 0.16f, 52f)

                    if (clampedStage >= 3) {
                        drawLeaf(Offset(cx, stemBase.y - stemHeight * 0.72f), w * 0.18f, -44f, Color(0xFF288D6D))
                        drawLeaf(Offset(cx, stemBase.y - stemHeight * 0.72f), w * 0.18f, 44f, Color(0xFF288D6D))
                    }
                    if (clampedStage >= 4) {
                        drawLeaf(Offset(cx, stemBase.y - stemHeight * 0.92f), w * 0.17f, -26f)
                        drawLeaf(Offset(cx, stemBase.y - stemHeight * 0.92f), w * 0.17f, 26f)
                    }
                    if (clampedStage >= 5) {
                        drawLeaf(Offset(cx, stemBase.y - stemHeight * 0.25f), w * 0.20f, -68f, Color(0xFF1F7A5D))
                        drawLeaf(Offset(cx, stemBase.y - stemHeight * 0.25f), w * 0.20f, 68f, Color(0xFF1F7A5D))
                        // Ready bud
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color.White, PinkAccent)),
                            radius = w * 0.055f,
                            center = Offset(cx, topY - w * 0.03f)
                        )
                    }
                    if (clampedStage == 6) {
                        // Radiant pastel blossom!
                        val center = Offset(cx, topY - w * 0.03f)
                        for (i in 0 until 6) {
                            rotate(degrees = i * 60f, pivot = center) {
                                drawOval(
                                    brush = Brush.verticalGradient(listOf(PinkAccent, PinkAccentDeep.copy(alpha = 0.85f))),
                                    topLeft = Offset(center.x - w * 0.055f, center.y - w * 0.135f),
                                    size = Size(w * 0.11f, w * 0.12f)
                                )
                            }
                        }
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0xFFFFF4C2), Color(0xFFFFC971))),
                            radius = w * 0.055f,
                            center = center
                        )
                        // Floating sparkle dots around flowering plant
                        drawCircle(Color.White.copy(alpha = 0.9f), radius = w * 0.018f, center = Offset(cx - w * 0.22f, topY - w * 0.05f))
                        drawCircle(Lavender, radius = w * 0.016f, center = Offset(cx + w * 0.24f, topY + w * 0.02f))
                    }
                }
            }
        }
    }
}
