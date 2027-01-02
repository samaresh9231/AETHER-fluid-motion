package app.aether

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import app.aether.core.designsystem.theme.Motion
import app.aether.player.LiveLevels
import kotlin.math.max

/** The whole screen as the skin of a speaker: it bulges, and each bass hit sends a ring through it. */
private const val SpeakerShader = """
uniform shader content;
uniform float2 size;
uniform float amp;
uniform float punch;
uniform float wave;

half4 main(float2 p) {
    float2 centre = size * float2(0.5, 0.45);
    float2 d = p - centre;
    float r = max(length(d), 0.001);
    float2 dir = d / r;
    float u = size.x;

    float bulge = 1.0 - amp * (0.22 + 0.22 * punch) * exp(-pow(r / (u * 0.45), 2.0));
    float x = (r - wave * u * 1.5) / (u * 0.12);
    float ring = exp(-x * x) * amp * (1.0 - wave);
    float at = r * bulge + ring * u * 0.06 * sin(x * 3.0);
    float split = u * 0.018 * amp * (0.25 * punch + ring);

    half4 mid = content.eval(centre + dir * at);
    half red = content.eval(centre + dir * (at - split)).r;
    half blue = content.eval(centre + dir * (at + split)).b;
    float light = 1.0 + 0.45 * ring * cos(x * 3.0);
    return half4(half3(red, mid.g, blue) * light, mid.a);
}
"""

/**
 * Bends everything under it while [shown], harder the louder [loudness] (0 to 1) is.
 * [position] is where the song is, for its bass.
 */
@RequiresApi(33)
@Composable
fun speakerGlass(shown: Boolean, loudness: Float, position: () -> Long): Modifier {
    val fade = animateFloatAsState(if (shown) 1f else 0f, Motion.snappy<Float>(), label = "glassFade")
    val level = animateFloatAsState(loudness, Motion.snappy<Float>(), label = "glassLevel")
    val active by remember { derivedStateOf { fade.value > 0.01f } }
    val on = shown || active
    var punch by remember { mutableFloatStateOf(0f) }
    var wave by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(on) {
        if (!on) return@LaunchedEffect
        val watch = LiveLevels.watch()
        try {
            var usual = 0f
            var last = withFrameNanos { it }
            wave = 0f
            while (true) {
                val now = withFrameNanos { it }
                val step = (now - last) / 1_000_000_000f
                last = now
                val bass = max(0f, LiveLevels.bass(position()))
                usual = usual * 0.92f + bass * 0.08f
                val hit = ((bass - usual) * 4f).coerceIn(0f, 1f)
                // A new ring on a hard hit, once the last one is most of the way out.
                if (hit > 0.5f && wave > 0.6f) wave = 0f
                punch = max(hit, punch * 0.85f)
                wave = (wave + step * 1.8f).coerceAtMost(1f)
            }
        } finally {
            watch.close()
        }
    }

    if (!on) return Modifier
    val shader = remember { RuntimeShader(SpeakerShader) }
    return Modifier.graphicsLayer {
        if (size.width <= 0f) return@graphicsLayer
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("amp", (0.15f + 0.85f * level.value) * fade.value.coerceIn(0f, 1f))
        shader.setFloatUniform("punch", punch)
        shader.setFloatUniform("wave", wave)
        renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}
