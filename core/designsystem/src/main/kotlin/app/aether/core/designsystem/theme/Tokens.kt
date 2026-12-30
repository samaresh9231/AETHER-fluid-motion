package app.aether.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sign

/**
 * Black is the room; white is precious. Most type is grey, and only what matters most is full
 * white. Artwork brings the only colour.
 */
object Ink {
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)

    /** Secondary type: artists, details. */
    val Grey = Color(0xFF9A9A9A)

    /** Tertiary type: timestamps, counts, straplines. */
    val Dim = Color(0xFF5E5E5E)

    /** Faint: disabled decorative marks only (never readable text or placeholders). */
    val Faint = Color(0xFF3A3A3A)

    /** Raised surfaces: a sheet, a skeleton. */
    val Charcoal = Color(0xFF0D0D0D)
    val Coal = Color(0xFF161616)

    /** Hairlines and edges: white at a whisper. */
    val Hairline = Color(0x1AFFFFFF)
    val Edge = Color(0x33FFFFFF)

    /** Glass tint over what it floats on. */
    val GlassTint = Color(0x52000000)

    /** The one colour AETHER owns: the red of the dial's hand, and nothing else. */
    val Signal = Color(0xFFFF3B30)
}

/** App appearance choice persisted in Settings. */
enum class Appearance(val key: String) {
    Light("light"),
    Dark("dark"),
    System("system"),
    ;

    companion object {
        fun fromKey(key: String?): Appearance = entries.firstOrNull { it.key == key } ?: Dark
    }
}

/**
 * Semantic theme tokens for AETHER. [DarkColors] mirrors [Ink] identically so dark mode is
 * completely unchanged. [LightColors] provides a solid warm-white gallery palette with WCAG AA
 * contrast (>= 4.5:1) for all readable text roles.
 */
@Immutable
data class AetherColors(
    val isLight: Boolean,
    val ground: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    /** Decorative disabled lines/marks only — never use for placeholders or readable text. */
    val disabledDecor: Color,
    val hairline: Color,
    val edge: Color,
    val shadow: Color,
    val glassTint: Color,
    val signal: Color,
    /** Original metallic gold for bold headings and important display letters. */
    val gold: Color,
    /** Ink dot colour for halftone artwork (white on black in dark mode, dark ink on paper in light mode). */
    val halftoneInk: Color,
) {
    /**
     * Maps legacy dark-mode [Ink] text/icon constants onto semantic light-mode roles when light
     * theme is active so un-redesigned shared screens remain WCAG AA readable. In dark mode every
     * colour passes through untouched.
     */
    fun resolveInk(requested: Color): Color = if (!isLight) requested else when {
        requested.red == 1f && requested.green == 1f && requested.blue == 1f -> textPrimary.copy(alpha = requested.alpha)
        requested.red == Ink.Grey.red && requested.green == Ink.Grey.green && requested.blue == Ink.Grey.blue -> textSecondary.copy(alpha = requested.alpha)
        requested.red == Ink.Dim.red && requested.green == Ink.Dim.green && requested.blue == Ink.Dim.blue -> textTertiary.copy(alpha = requested.alpha)
        requested.red == Ink.Faint.red && requested.green == Ink.Faint.green && requested.blue == Ink.Faint.blue -> textTertiary.copy(alpha = requested.alpha)
        requested.red == Ink.Signal.red && requested.green == Ink.Signal.green && requested.blue == Ink.Signal.blue -> signal.copy(alpha = requested.alpha)
        else -> requested
    }
}

val DarkColors = AetherColors(
    isLight = false,
    ground = Ink.Black,
    surface = Ink.Charcoal,
    surfaceMuted = Ink.Coal,
    textPrimary = Ink.White,
    textSecondary = Ink.Grey,
    textTertiary = Ink.Dim,
    disabledDecor = Ink.Faint,
    hairline = Ink.Hairline,
    edge = Ink.Edge,
    shadow = Color(0x66000000),
    glassTint = Ink.GlassTint,
    signal = Ink.Signal,
    gold = Color(0xFFD4AF37),          // classic metallic gold (~9.9:1 on #000000)
    halftoneInk = Ink.White,
)

val LightColors = AetherColors(
    isLight = true,
    ground = Color(0xFFF3F2EE),          // warm off-white so pure white cards pop clearly
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFEBEAE4),
    textPrimary = Color(0xFF111111),     // ~16.9:1 on #F3F2EE
    textSecondary = Color(0xFF575753),   // ~6.5:1 on #F3F2EE
    textTertiary = Color(0xFF6A6A65),    // ~4.9:1 on #F3F2EE (placeholders & metadata)
    disabledDecor = Color(0xFFD0CFC8),   // decorative/non-text only
    hairline = Color(0x14000000),        // 8% black
    edge = Color(0x24000000),            // 14% black
    shadow = Color(0x1A000000),          // 10% black wide ambient shadow
    glassTint = Color(0xFFFFFFFF),       // solid white (no transparency/frost in light mode)
    signal = Color(0xFFB42318),          // ~5.9:1 on #F3F2EE (WCAG AA)
    gold = Color(0xFF7D5E16),            // ~5.4:1 on #F3F2EE (WCAG AA burnished gold)
    halftoneInk = Color(0xFF141412),
)

val LocalAetherColors = staticCompositionLocalOf { DarkColors }

/** Spacing on a 4 dp grid. */
object Space {
    val xxs = 4.dp
    val xs = 8.dp
    val s = 12.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
    val xxxl = 72.dp

    /** The one distance between the screen's edge and anything on it. Everywhere. */
    val edge = 20.dp
    val gutter = edge
}

/** Motion: slow in, gentle out; springs that settle without a bounce you'd notice. */
object Motion {
    val Editorial = CubicBezierEasing(0.22f, 0.61f, 0.36f, 1f)
    val Glide = CubicBezierEasing(0.33f, 0f, 0.1f, 1f)
    val Sink = CubicBezierEasing(0.55f, 0f, 0.75f, 0.35f)

    const val Short = 220
    const val Medium = 420
    const val Long = 760

    /** Glass under a finger: soft, quick to answer, settles in under half a second. */
    fun <T> liquid() = spring<T>(dampingRatio = 0.62f, stiffness = 420f)
    fun <T> settle() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    /*
     * Fluid motion as Apple describes it ("Designing Fluid Interfaces", WWDC18). A spring is named by
     * its response (the seconds one undamped swing would take) and its damping (the fraction of
     * critical: 1 settles without a bounce, less overshoots). Compose's spring is the same
     * closed-form oscillator, so this only converts: stiffness = (2 pi / response)^2, mass 1. It
     * keeps its velocity when interrupted, and runs the same at 60, 90 and 120 Hz.
     */
    fun <T> fluid(response: Float, damping: Float, threshold: T? = null) =
        spring(dampingRatio = damping, stiffness = (2f * PI.toFloat() / response).let { it * it }, visibilityThreshold = threshold)

    /** Quick, with a cushion: a selection landing, a key coming back. */
    fun <T> snappy(threshold: T? = null) = fluid(0.38f, 0.82f, threshold)

    /** The default: pages, sheets, anything that travels. No bounce. */
    fun <T> fluid(threshold: T? = null) = fluid(0.5f, 1f, threshold)

    /** Alive: the Dynamic Island's give. */
    fun <T> bouncy(threshold: T? = null) = fluid(0.52f, 0.72f, threshold)

    /**
     * Where a flick would carry something if it were let go and slowed as iOS slows a scroll: from
     * [position], at [velocity] (per second), losing [rate] of its speed each millisecond. The
     * resting place nearest to this is where it should land.
     */
    fun project(position: Float, velocity: Float, rate: Float = 0.99f): Float = position + velocity / 1000f * rate / (1f - rate)

    /**
     * Resistance past an edge, as iOS gives it: the further past, the less each extra pixel moves it
     * ([overshoot] dragged past, along a [dimension], with Apple's coefficient [c]).
     */
    fun rubberBand(overshoot: Float, dimension: Float, c: Float = 0.55f): Float {
        val x = abs(overshoot)
        return sign(overshoot) * (x * dimension * c) / (dimension + c * x)
    }
}
