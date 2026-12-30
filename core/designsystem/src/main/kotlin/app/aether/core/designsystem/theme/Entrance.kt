package app.aether.core.designsystem.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aether.core.designsystem.glass.LocalReduceMotion
import kotlinx.coroutines.delay

/**
 * Continuous, critically damped editorial entrance used across sections and cards: glides
 * [offset] into place on AETHER's fluid spring with no overshoot, respecting [LocalReduceMotion].
 */
fun Modifier.editorialEnter(
    delayMillis: Int = 0,
    offset: Dp = 14.dp,
    initialAlpha: Float = 0.08f,
    initialScale: Float = 0.99f,
): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduce) 1f else 0f) }
    val offsetPx = with(LocalDensity.current) { offset.toPx() }
    LaunchedEffect(reduce) {
        if (reduce) {
            progress.snapTo(1f)
        } else {
            if (delayMillis > 0) delay(delayMillis.toLong())
            progress.animateTo(1f, Motion.fluid(response = 0.68f, damping = 0.96f))
        }
    }
    graphicsLayer {
        val p = progress.value
        alpha = initialAlpha + (1f - initialAlpha) * p
        translationY = (1f - p) * offsetPx
        val s = initialScale + (1f - initialScale) * p
        scaleX = s
        scaleY = s
    }
}

/**
 * Continuous scroll-linked parallax and optional fade for hero artwork and editorial headers.
 * Respects [LocalReduceMotion].
 */
fun Modifier.fluidParallax(
    scrollOffset: () -> Int,
    factor: Float = 0.28f,
    fadeDistancePx: Float = 0f,
): Modifier = composed {
    val reduce = LocalReduceMotion.current
    graphicsLayer {
        if (!reduce) {
            val y = scrollOffset().coerceAtLeast(0).toFloat()
            translationY = y * factor
            if (fadeDistancePx > 0f) {
                alpha = (1f - (y / fadeDistancePx)).coerceIn(0f, 1f)
            }
        }
    }
}
