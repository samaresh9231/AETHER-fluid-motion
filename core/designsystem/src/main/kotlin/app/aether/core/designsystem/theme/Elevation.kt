package app.aether.core.designsystem.theme

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Semantic elevation levels for light mode raised surfaces. */
enum class ElevationLevel { Low, Medium, High }

/** One soft shadow layer. */
@Immutable
data class ShadowLayer(
    val blur: Dp,
    val offsetY: Dp,
    val color: Color,
)

/** Two-layer shadow pairing a tight contact shadow with a wide soft ambient shadow. */
@Immutable
data class ShadowStyle(
    val tight: ShadowLayer,
    val wide: ShadowLayer,
)

/** Central shadow tokens (light mode only — dark mode stays untouched). */
object AetherElevation {
    /** Buttons, pills, and filter chips. */
    val Low = ShadowStyle(
        tight = ShadowLayer(blur = 2.dp, offsetY = 1.dp, color = Color(0x14000000)),
        wide = ShadowLayer(blur = 12.dp, offsetY = 4.dp, color = Color(0x14000000)),
    )

    /** Cards, folders, and content panels. */
    val Medium = ShadowStyle(
        tight = ShadowLayer(blur = 2.dp, offsetY = 1.dp, color = Color(0x14000000)),
        wide = ShadowLayer(blur = 20.dp, offsetY = 6.dp, color = Color(0x17000000)),
    )

    /** Mini player, bottom navigation bar, and floating sheets. */
    val High = ShadowStyle(
        tight = ShadowLayer(blur = 2.dp, offsetY = 1.dp, color = Color(0x14000000)),
        wide = ShadowLayer(blur = 24.dp, offsetY = 8.dp, color = Color(0x1A000000)),
    )

    fun of(level: ElevationLevel): ShadowStyle = when (level) {
        ElevationLevel.Low -> Low
        ElevationLevel.Medium -> Medium
        ElevationLevel.High -> High
    }
}

/**
 * Draws light-mode two-layer soft shadows (tight contact + wide ambient) behind [shape].
 * When [press] is provided (0..1), the shadow smoothly shrinks so pressed buttons sink into the
 * warm off-white page. Completely skipped in dark mode so dark mode stays pixel-identical.
 */
fun Modifier.layeredShadow(
    shape: Shape,
    level: ElevationLevel = ElevationLevel.Medium,
    press: (() -> Float)? = null,
): Modifier = composed {
    if (!LocalAetherColors.current.isLight) return@composed this
    val style = AetherElevation.of(level)
    drawWithCache {
        val composePath = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
        val androidPath = composePath.asAndroidPath()
        val tightBlurPx = style.tight.blur.toPx().coerceAtLeast(0.5f)
        val wideBlurPx = style.wide.blur.toPx().coerceAtLeast(0.5f)
        val tightOffsetPx = style.tight.offsetY.toPx()
        val wideOffsetPx = style.wide.offsetY.toPx()
        val tightColor = style.tight.color.toArgb()
        val wideColor = style.wide.color.toArgb()
        val tightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isDither = true
            color = tightColor
            maskFilter = BlurMaskFilter(tightBlurPx, BlurMaskFilter.Blur.NORMAL)
        }
        val widePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isDither = true
            color = wideColor
            maskFilter = BlurMaskFilter(wideBlurPx, BlurMaskFilter.Blur.NORMAL)
        }
        val tightAlphaBase = android.graphics.Color.alpha(tightColor)
        val wideAlphaBase = android.graphics.Color.alpha(wideColor)
        onDrawBehind {
            val p = (press?.invoke() ?: 0f).coerceIn(0f, 1f)
            val sink = 1f - 0.58f * p
            tightPaint.alpha = (tightAlphaBase * (1f - 0.25f * p)).toInt().coerceIn(0, 255)
            widePaint.alpha = (wideAlphaBase * sink).toInt().coerceIn(0, 255)
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                native.save()
                native.translate(0f, wideOffsetPx * sink)
                native.drawPath(androidPath, widePaint)
                native.restore()

                native.save()
                native.translate(0f, tightOffsetPx * sink)
                native.drawPath(androidPath, tightPaint)
                native.restore()
            }
        }
    }
}
