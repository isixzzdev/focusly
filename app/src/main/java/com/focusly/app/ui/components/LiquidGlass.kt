package com.focusly.app.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.focusly.app.ui.theme.DarkCard
import com.focusly.app.ui.theme.DarkSurface
import com.focusly.app.ui.theme.ElectricPurple
import com.focusly.app.ui.theme.Lavender
import com.focusly.app.ui.theme.LightLavender
import com.focusly.app.ui.theme.LocalIsDarkTheme
import com.focusly.app.ui.theme.PrimaryPurple

/**
 * Reusable Liquid Glass surface with layered gradient sheen, soft border highlight,
 * ambient shadow, and accessible contrast fallback for Android 8-11 devices where
 * RenderEffect blur is unavailable.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    contentPadding: PaddingValues = PaddingValues(18.dp),
    glowColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val bgBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                DarkCard.copy(alpha = if (supportsNativeBlur) 0.78f else 0.92f),
                DarkSurface.copy(alpha = if (supportsNativeBlur) 0.68f else 0.88f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (supportsNativeBlur) 0.82f else 0.94f),
                LightLavender.copy(alpha = if (supportsNativeBlur) 0.56f else 0.82f)
            )
        )
    }

    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                Lavender.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                Lavender.copy(alpha = 0.45f),
                Color.White.copy(alpha = 0.55f)
            )
        )
    }

    val shadowSpot = glowColor ?: if (isDark) PrimaryPurple.copy(alpha = 0.35f) else PrimaryPurple.copy(alpha = 0.18f)

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 12.dp else 10.dp,
                shape = shape,
                ambientColor = shadowSpot,
                spotColor = shadowSpot
            )
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(1.2.dp, borderBrush), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Accent purple gradient hero card for primary focus metrics, AI tutor CTA, or active timers.
 */
@Composable
fun GradientHeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    colors: List<Color> = listOf(PrimaryPurple, ElectricPurple, Color(0xFFA980FA)),
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = PrimaryPurple.copy(alpha = 0.45f),
                spotColor = ElectricPurple.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(Brush.linearGradient(colors = colors))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.10f))
                ),
                shape = shape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Pill badge styled with subtle translucent tint.
 */
@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    tint: Color = PrimaryPurple,
    cornerRadius: Dp = 50.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bg = tint.copy(alpha = if (isDark) 0.24f else 0.14f)
    val borderColor = tint.copy(alpha = if (isDark) 0.45f else 0.26f)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = bg,
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(modifier = Modifier.padding(contentPadding), content = content)
    }
}
