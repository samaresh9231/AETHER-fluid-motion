package app.aether.ui.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.aether.ui.LocalRoomsHidden
import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aether.core.designsystem.art.ArtTreatment
import app.aether.core.designsystem.art.TreatedArtwork
import app.aether.core.designsystem.component.Glyph
import app.aether.core.designsystem.component.IconAction
import app.aether.core.designsystem.component.LocalHaptics
import app.aether.core.designsystem.component.Txt
import app.aether.core.designsystem.glass.GlassWeight
import app.aether.core.designsystem.glass.LocalReduceMotion
import app.aether.core.designsystem.glass.liquidGlass
import app.aether.core.designsystem.glass.liquidTouch
import app.aether.core.designsystem.glass.rememberLiquidState
import app.aether.core.designsystem.motion.anchor
import app.aether.core.designsystem.theme.Corners
import app.aether.core.designsystem.theme.FluidSpring
import app.aether.core.designsystem.theme.Motion
import app.aether.core.designsystem.theme.Ink
import app.aether.core.designsystem.theme.Type
import app.aether.core.model.PlaybackState
import app.aether.core.model.PlaybackStatus
import app.aether.core.model.Track
import app.aether.player.LiveLevels
import app.aether.player.cast.CastController
import app.aether.ui.LocalActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// Tuning for the song-change outward smoke burst
private const val SONG_CHANGE_BURST_MS = 1400

/**
 * The song that's playing, wherever you are: a capsule of glass above the rooms. Tap or lift it to
 * open Now Playing (its play and next keys only do what they say); a hairline of light along its
 * foot is where the song has got to. Now Playing grows out of it ([PlayerWindow]), so it says where
 * it and its cover are. [face] draws only what's written on it (no glass, no cover, nothing to
 * touch): the island's copy of it, riding the island's top edge for the first moment of the way.
 */
@Composable
fun MiniPlayer(state: PlaybackState, onOpen: () -> Unit, modifier: Modifier = Modifier, face: Boolean = false) {
    val track = state.current ?: return
    val actions = LocalActions.current
    val haptics = LocalHaptics.current
    val reduceMotion = LocalReduceMotion.current
    val liquid = rememberLiquidState()
    val position = actions.playback.position.collectAsStateWithLifecycle()
    val duration = state.durationMs
    val smokePalette = if (face) DefaultMiniSmokePalette else rememberMiniSmokePalette(track)

    // Song-change outward smoke burst state (fires only when switching to a different track)
    var lastTrackId by remember { mutableStateOf(track.id) }
    val burstProgress = remember { Animatable(1f) }
    var burstSeed by remember { mutableFloatStateOf(1f) }
    val burstShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(MINI_SONG_CHANGE_BURST_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    LaunchedEffect(track.id, face, reduceMotion) {
        if (face || reduceMotion) {
            lastTrackId = track.id
            burstProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (lastTrackId != track.id) {
            lastTrackId = track.id
            burstSeed += 7.31f
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = SONG_CHANGE_BURST_MS, easing = LinearEasing),
            )
        }
    }

    // Energy, all on springs: a sideways flick skips, the cover kicks, the new name slides in.
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    val kick = remember { Animatable(0f) }
    val arrive = remember { Animatable(1f) }
    var from by remember { mutableFloatStateOf(1f) }
    var seenId by remember { mutableStateOf(track.id) }
    var seenPlaying by remember { mutableStateOf(state.isPlaying) }

    LaunchedEffect(track.id) {
        if (seenId == track.id) return@LaunchedEffect
        seenId = track.id
        if (face || reduceMotion) return@LaunchedEffect
        arrive.snapTo(0f)
        launch { kick.animateTo(0f, Motion.bouncy(), initialVelocity = 3.6f) }
        arrive.animateTo(1f, Motion.bouncy())
        from = 1f
    }
    LaunchedEffect(state.isPlaying) {
        if (seenPlaying == state.isPlaying) return@LaunchedEffect
        seenPlaying = state.isPlaying
        if (!face && !reduceMotion) kick.animateTo(0f, Motion.bouncy(), initialVelocity = 2f)
    }

    // What the music is doing right now, 0 to 1: written by the smoke's clock, read while drawing.
    val bass = remember { mutableFloatStateOf(0f) }
    val loudness = remember { mutableFloatStateOf(0f) }

    // Internal smoke flare synced to the first phase of the outward burst
    val burstVal = burstProgress.value
    val burstSurge = if (!face && burstVal < 0.72f) {
        sin((burstVal / 0.72f).coerceIn(0f, 1f) * PI.toFloat()).pow(1.4f)
    } else {
        0f
    }

    val plasma = if (face) Modifier else rememberPlasmaRing(track.id, state.isPlaying, reduceMotion, smokePalette)

    Box(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .then(
                if (face) Modifier else Modifier
                    // Placed BEFORE liquidGlass so the song-change smoke escapes freely outside the pill
                    .drawWithContent {
                        val p = burstProgress.value
                        val bursting = !reduceMotion && p < 0.998f
                        if (bursting) {
                            drawSongChangeSmokeBurst(
                                progress = p,
                                seed = burstSeed,
                                palette = smokePalette,
                                shader = burstShader,
                                foregroundPass = false,
                            )
                        }
                        drawContent()
                        if (bursting && p < 0.85f) {
                            drawSongChangeSmokeBurst(
                                progress = p,
                                seed = burstSeed,
                                palette = smokePalette,
                                shader = burstShader,
                                foregroundPass = true,
                            )
                        }
                    }
                    // Plasma ring, drawn over and around the pill; takes no touches.
                    .then(plasma)
                    .anchor(actions.anchors, PillKey)
                    .semantics { contentDescription = "Now playing: ${track.title}, ${track.artistLine}. Open" }
                    .liquidGlass(Corners.Pill, GlassWeight.Control, liquid)
                    .liquidTouch(liquid, reduceMotion, childrenFirst = true) { onOpen() }
                    .pointerInput(Unit) { detectVerticalDragGestures { _, dy -> if (dy < -12) onOpen() } },
            ),
    ) {
        // Tightly contained, audio-reactive volumetric smoke rising inside the glass pill
        if (!face) {
            MiniPlayerSmokeLayer(
                position = position,
                durationMs = duration,
                // Bit-perfect goes round the meter, and a TV plays elsewhere: nothing to read.
                now = {
                    if (state.bitPerfect || CastController.state.value.casting) null else actions.playback.positionNow()
                },
                bass = bass,
                loudness = loudness,
                playing = state.isPlaying,
                burstSurge = burstSurge,
                palette = smokePalette,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(Corners.Pill),
            )
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp)
                .align(Alignment.Center)
                .then(
                    if (face) Modifier else Modifier
                        // Before the layer that moves it, so the finger is read from where the row rests.
                        .pointerInput(Unit) {
                            val tracker = VelocityTracker()
                            var raw = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { tracker.resetTracking(); raw = drag.value },
                                onDragEnd = {
                                    val v = tracker.calculateVelocity().x
                                    val landing = FluidSpring.project(raw, v)
                                    if (abs(landing) > size.width * 0.3f) {
                                        haptics.strong()
                                        if (landing > 0) {
                                            from = -1f
                                            actions.playback.previous()
                                        } else {
                                            from = 1f
                                            actions.playback.next()
                                        }
                                    }
                                    scope.launch { drag.animateTo(0f, Motion.bouncy(), initialVelocity = v) }
                                },
                                onDragCancel = { scope.launch { drag.animateTo(0f, Motion.bouncy()) } },
                            ) { change, dx ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                raw += dx
                                scope.launch { drag.snapTo(raw) }
                            }
                        }
                        .graphicsLayer {
                            translationX = FluidSpring.rubberBand(drag.value, size.width.coerceAtLeast(1f)) * 0.6f
                        },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (face) Spacer(Modifier.size(44.dp))
            else TreatedArtwork(
                track.artwork,
                ArtTreatment.Original,
                Modifier
                    .size(44.dp)
                    .anchor(actions.anchors, PillArtKey)
                    .graphicsLayer {
                        val k = 1f + kick.value + 0.09f * bass.floatValue
                        scaleX = k
                        scaleY = k
                    }
                    .clip(Corners.Pill),
                sizeHintPx = 160,
            )
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier
                    .weight(1f)
                    .graphicsLayer {
                        translationX = (1f - arrive.value) * 32.dp.toPx() * from
                        alpha = arrive.value.coerceIn(0f, 1f)
                    },
            ) {
                app.aether.core.designsystem.component.MarkedLine(track.title, track.explicit, Type.TitleSmall)
                Txt(
                    if (state.status == PlaybackStatus.ERROR) state.error ?: "" else track.artistLine,
                    Type.Meta,
                    color = Ink.Grey,
                    maxLines = 1,
                )
            }
            IconAction(
                if (state.isPlaying || state.status == PlaybackStatus.BUFFERING || state.status == PlaybackStatus.LOADING) Glyph.Pause else Glyph.Play,
                if (state.isPlaying) "Pause" else "Play",
                { if (!face) { haptics.strong(); actions.playback.toggle() } },
            )
            IconAction(Glyph.Next, "Next", { if (!face) { haptics.strong(); actions.playback.next() } })
        }

        // The position is read while drawing: a tick redraws this hairline and nothing else.
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .align(Alignment.BottomCenter)
                .padding(horizontal = 22.dp),
        ) {
            val y = size.height - 1.dp.toPx()
            val fraction = if (duration > 0) (position.value.toFloat() / duration).coerceIn(0f, 1f) else 0f
            val endX = size.width * fraction

            drawLine(
                color = Ink.White.copy(alpha = 0.12f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )

            if (endX > 0.5f) {
                if (!face) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                smokePalette.secondary.copy(alpha = 0.35f),
                                smokePalette.primary.copy(alpha = 0.58f),
                                smokePalette.highlight.copy(alpha = 0.78f),
                            ),
                            startX = 0f,
                            endX = endX.coerceAtLeast(1f),
                        ),
                        start = Offset(0f, y),
                        end = Offset(endX, y),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawLine(
                    brush = if (face) {
                        Brush.horizontalGradient(listOf(Ink.White.copy(alpha = 0.8f), Ink.White.copy(alpha = 0.8f)))
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(
                                smokePalette.primary.copy(alpha = 0.88f),
                                smokePalette.highlight.copy(alpha = 0.96f),
                                Color.White.copy(alpha = 0.98f),
                            ),
                            startX = 0f,
                            endX = endX.coerceAtLeast(1f),
                        )
                    },
                    start = Offset(0f, y),
                    end = Offset(endX, y),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                if (!face) {
                    // A lit head where the song has got to.
                    drawCircle(smokePalette.primary.copy(alpha = 0.32f), (5f + 4f * bass.floatValue).dp.toPx(), Offset(endX, y))
                    drawCircle(smokePalette.highlight, 2.dp.toPx(), Offset(endX, y))
                }
            }
        }
    }
}

// ---------- Song-Change Outward Smoke Burst (Spreads Outside the Pill) ----------

private const val MINI_SONG_CHANGE_BURST_AGSL = """
uniform float2 iPillSize;
uniform float iProgress;
uniform float iSeed;
uniform float iForeground;
uniform float3 iColor1;
uniform float3 iColor2;
uniform float3 iColor3;

float2 rot(float2 p) {
    return float2(p.x * 0.80 - p.y * 0.60, p.x * 0.60 + p.y * 0.80);
}

float hash21(float2 p) {
    p = fract(p * float2(127.1, 311.7));
    p += dot(p, p + 34.23);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm5(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        v += a * noise(p);
        p = rot(p) * 2.04 + float2(13.7, 29.3);
        a *= 0.5;
    }
    return v;
}

float fbm3(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 3; i++) {
        v += a * noise(p);
        p = rot(p) * 2.02 + float2(7.1, 19.4);
        a *= 0.5;
    }
    return v;
}

float ridgedFbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        float n = 1.0 - abs(noise(p) * 2.0 - 1.0);
        v += a * n * n;
        p = rot(p) * 2.07 + float2(5.3, 14.9);
        a *= 0.5;
    }
    return v;
}

float burstField(float2 p, float t) {
    float2 q = float2(
        fbm3(p),
        fbm3(p + float2(4.9, 1.7))
    );
    float2 curl = float2(q.y - 0.5, -(q.x - 0.5)) * 1.25;
    float2 r = float2(
        fbm3(p + 2.15 * q + curl + float2(1.4, 8.1) + float2(0.24, 0.32) * t),
        fbm3(p + 2.15 * q - curl + float2(7.3, 2.2) + float2(-0.18, 0.28) * t)
    );
    float body = fbm5(p + 2.4 * r);
    float wisps = ridgedFbm(p * 1.85 + 1.5 * r + float2(0.0, t * 0.42));
    return clamp(body * 0.66 + wisps * 0.46 - 0.18, 0.0, 1.0);
}

half4 main(float2 fragCoord) {
    float w = max(iPillSize.x, 1.0);
    float h = max(iPillSize.y, 1.0);
    float r = h * 0.5;
    float p = clamp(iProgress, 0.0, 1.0);

    // Exact capsule SDF & outward normal around the mini player pill
    float2 spinePt = float2(clamp(fragCoord.x, r, max(w - r, r)), r);
    float2 outVec = fragCoord - spinePt;
    float distFromSpine = length(outVec);
    float sd = distFromSpine - r;
    float2 outDir = outVec / max(distFromSpine, 0.0001);

    // Fast initial release slowing into buoyant drifting smoke
    float easeOut = 1.0 - pow(1.0 - p, 2.55);

    // Spreads farthest upward above the pill, softly to the left/right, gently below
    float upBias = clamp(-outDir.y * 0.5 + 0.5, 0.0, 1.0);
    float maxReach = h * (0.44 + upBias * 1.38);
    float waveFront = max(maxReach * easeOut, 1.0);
    float outNorm = max(sd, 0.0) / waveFront;

    if (sd > waveFront * 1.22) {
        return half4(0.0);
    }

    // Foreground pass only draws delicate wisps venting right over the pill rim (keeps text crisp)
    if (iForeground > 0.5 && (sd < -r * 0.28 || sd > h * 0.52)) {
        return half4(0.0);
    }

    float2 uv = (fragCoord - float2(w * 0.5, r)) / h;
    float2 seedShift = float2(iSeed * 1.73, iSeed * 0.91);
    // Advect smoke outward along the capsule normal and upward with buoyancy
    float2 flowUv = uv * 1.32 - outDir * (easeOut * 1.48) + float2(0.0, p * 1.18) + seedShift;

    float t = p * 2.4 + iSeed * 0.35;
    float d = burstField(flowUv, t);
    // Volumetric self-shadowing backlit by the glowing pill perimeter
    float dBacklit = burstField(flowUv + outDir * 0.14, t);
    float selfLight = clamp((d - dBacklit) * 2.5 + 0.56, 0.0, 1.0);
    float density = pow(max(d, 0.0001), 1.22);

    float fadeIn = smoothstep(0.0, 0.11, p);
    float fadeOut = 1.0 - smoothstep(0.42, 1.0, p);
    float radialFade = (1.0 - smoothstep(0.24, 1.08, outNorm)) * exp(-outNorm * 0.85);
    float leadingBillow = exp(-pow((outNorm - 0.56) * 2.5, 2.0)) * (1.0 - p * 0.60);
    float rimGlow = exp(-max(sd, 0.0) / max(h * 0.22, 1.0)) * (1.0 - smoothstep(0.20, 0.72, p));

    float alpha;
    if (iForeground > 0.5) {
        // Subtle escaping wisps hugging the glass rim
        float rimBand = exp(-pow((sd - 2.0) / max(h * 0.24, 1.0), 2.0));
        float fgFade = 1.0 - smoothstep(0.18, 0.78, p);
        alpha = clamp(rimBand * density * fadeIn * fgFade * 0.34, 0.0, 0.34);
    } else {
        float emerge = smoothstep(-r * 0.55, 1.5, sd);
        float smokeBody = (radialFade * 0.82 + leadingBillow * 0.56) * (0.24 + 1.08 * density);
        alpha = clamp((smokeBody * 0.86 + rimGlow * 0.42 * (0.55 + 0.45 * d)) * fadeIn * fadeOut * emerge, 0.0, 0.88);
    }

    float3 shadowTint = iColor2 * 0.36;
    float3 midTint = mix(iColor2, iColor1, clamp(d * 1.28, 0.0, 1.0));
    float3 litTint = mix(midTint, iColor3, clamp(selfLight * 0.75 + rimGlow * 0.50, 0.0, 1.0));
    float3 volumetricRgb = mix(shadowTint, litTint, clamp(0.30 + selfLight * 0.70, 0.0, 1.0));
    float3 finalRgb = mix(volumetricRgb, mix(iColor3, float3(1.0), 0.38), clamp(rimGlow * 0.65, 0.0, 1.0));

    return half4(clamp(finalRgb, 0.0, 1.0) * alpha, alpha);
}
"""

private fun DrawScope.drawSongChangeSmokeBurst(
    progress: Float,
    seed: Float,
    palette: CoverMiniSmokePalette,
    shader: RuntimeShader?,
    foregroundPass: Boolean,
) {
    if (size.width <= 1f || size.height <= 1f) return
    val p = progress.coerceIn(0f, 1f)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
        val padX = 54.dp.toPx()
        val padTop = 122.dp.toPx()
        val padBottom = 38.dp.toPx()

        shader.setFloatUniform("iPillSize", size.width, size.height)
        shader.setFloatUniform("iProgress", p)
        shader.setFloatUniform("iSeed", seed)
        shader.setFloatUniform("iForeground", if (foregroundPass) 1f else 0f)
        shader.setFloatUniform("iColor1", palette.primary.red, palette.primary.green, palette.primary.blue)
        shader.setFloatUniform("iColor2", palette.secondary.red, palette.secondary.green, palette.secondary.blue)
        shader.setFloatUniform("iColor3", palette.highlight.red, palette.highlight.green, palette.highlight.blue)

        drawRect(
            brush = ShaderBrush(shader),
            topLeft = Offset(-padX, -padTop),
            size = Size(size.width + padX * 2f, size.height + padTop + padBottom),
        )
    } else if (!foregroundPass) {
        // Organic expanding smoke puffs fallback for Android 12 and below
        val easeOut = 1f - (1f - p).pow(2.4f)
        val fadeIn = (p / 0.14f).coerceIn(0f, 1f)
        val fadeOut = (1f - ((p - 0.40f) / 0.60f).coerceIn(0f, 1f))
        val envelope = fadeIn * fadeOut
        if (envelope <= 0.005f) return

        val puffCount = 12
        val halfH = size.height * 0.5f
        for (i in 0 until puffCount) {
            val t = i.toFloat() / (puffCount - 1).coerceAtLeast(1)
            val baseX = size.width * (0.04f + 0.92f * t)
            val angle = PI.toFloat() * (1.06f - 1.12f * t) + sin(seed + i * 1.9f) * 0.18f
            val upReach = (44f + 56f * sin(t * PI.toFloat()).coerceAtLeast(0.2f)).dp.toPx()
            val sideReach = 36.dp.toPx()

            val cx = baseX + cos(angle) * sideReach * easeOut + sin(p * 3.5f + i * 1.4f) * 9.dp.toPx()
            val cy = halfH - sin(angle).coerceAtLeast(-0.25f) * upReach * easeOut - 18.dp.toPx() * p
            val radius = (22f + 26f * easeOut + (i % 3) * 6f).dp.toPx().coerceAtLeast(1f)
            val col = if (i % 2 == 0) palette.primary else palette.secondary
            val peak = (0.36f * envelope).coerceIn(0f, 0.42f)

            scale(scaleX = 1.35f, scaleY = 0.92f, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.highlight.copy(alpha = peak * 0.72f),
                            col.copy(alpha = peak),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = radius,
                    ),
                    radius = radius,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

// ---------- Compact In-Pill Hyper-Realistic Volumetric Smoke Shader ----------

private const val MINI_VOLUMETRIC_SMOKE_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float iProgress;
uniform float iBass;
uniform float iLoudness;
uniform float iBurstSurge;
uniform float iInsetX;
uniform float3 iColor1;
uniform float3 iColor2;
uniform float3 iColor3;

float2 rot(float2 p) {
    return float2(p.x * 0.80 - p.y * 0.60, p.x * 0.60 + p.y * 0.80);
}

float hash21(float2 p) {
    p = fract(p * float2(127.1, 311.7));
    p += dot(p, p + 34.23);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm5(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        v += a * noise(p);
        p = rot(p) * 2.04 + float2(13.7, 29.3);
        a *= 0.5;
    }
    return v;
}

float fbm3(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 3; i++) {
        v += a * noise(p);
        p = rot(p) * 2.02 + float2(7.1, 19.4);
        a *= 0.5;
    }
    return v;
}

float ridgedFbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        float n = 1.0 - abs(noise(p) * 2.0 - 1.0);
        v += a * n * n;
        p = rot(p) * 2.07 + float2(5.3, 14.9);
        a *= 0.5;
    }
    return v;
}

float smokeField(float2 p, float t, float bassBoost) {
    float2 q = float2(
        fbm3(p),
        fbm3(p + float2(4.7, 1.9))
    );
    float2 curl = float2(q.y - 0.5, -(q.x - 0.5)) * (0.95 + bassBoost * 0.75);
    float2 r = float2(
        fbm3(p + 2.1 * q + curl + float2(1.3, 7.8) + float2(0.18, 0.26) * t),
        fbm3(p + 2.1 * q - curl + float2(6.9, 2.4) + float2(-0.14, 0.22) * t)
    );
    float body = fbm5(p + 2.35 * r);
    float filaments = ridgedFbm(p * 1.95 + 1.55 * r + float2(0.0, t * 0.34));
    return clamp(body * 0.68 + filaments * 0.44 - 0.20, 0.0, 1.0);
}

half4 main(float2 fragCoord) {
    float w = max(iResolution.x, 1.0);
    float h = max(iResolution.y, 1.0);

    float trackSpan = max(w - iInsetX * 2.0, 1.0);
    float trackX = (fragCoord.x - iInsetX) / trackSpan;
    float yUp = clamp(1.0 - fragCoord.y / h, 0.0, 1.0);

    float surge = clamp(iBurstSurge, 0.0, 1.0);
    float reach = 0.46 + iLoudness * 0.24 + iBass * 0.18 + surge * 0.54;
    float yNorm = yUp / max(reach, 0.01);
    if (yNorm >= 1.35 || (iProgress <= 0.002 && surge <= 0.005)) {
        return half4(0.0);
    }

    float leftEdge = smoothstep(-0.02, 0.03, trackX);
    float headSoft = 0.035 + yNorm * 0.065 + iBass * 0.03;
    float playedBase = leftEdge * (1.0 - smoothstep(iProgress - 0.015, iProgress + headSoft, trackX));
    // During a song change, smoke fills the full width of the pill before bursting out
    float playedMask = max(playedBase, surge * smoothstep(-0.08, 0.08, trackX) * (1.0 - smoothstep(0.92, 1.08, trackX)));

    float2 uv = float2((fragCoord.x - iInsetX) / h, yUp);
    float t = iTime;
    float2 flowUv = uv * float2(1.65, 2.25);
    flowUv.y -= t * (0.48 + iLoudness * 0.32 + iBass * 0.38 + surge * 0.55);
    flowUv.x -= t * 0.14;

    float d = smokeField(flowUv, t, iBass + surge * 0.55);
    float dLit = smokeField(flowUv + float2(0.0, 0.14), t, iBass + surge * 0.55);
    float selfLight = clamp((d - dLit) * 2.4 + 0.55, 0.0, 1.0);

    float density = pow(max(d, 0.0001), 1.28);

    float verticalFade = exp(-yNorm * (2.05 - iLoudness * 0.42 - surge * 0.85)) * (1.0 - smoothstep(0.72, 1.18, yNorm));
    float baseContact = smoothstep(0.0, 0.06, yUp);

    float tipDx = (trackX - iProgress) * (trackSpan / h);
    float tipDy = (yUp - 0.08 - iBass * 0.06) * 1.45;
    float tipDistSq = tipDx * tipDx + tipDy * tipDy;
    float tipBurst = exp(-tipDistSq * (5.2 - iBass * 2.0)) * (0.38 + iBass * 0.85) * smoothstep(0.0, 0.025, iProgress);

    float rimGlow = exp(-yUp * (12.0 - iBass * 4.2)) * playedMask * (0.42 + iLoudness * 0.32 + iBass * 0.45 + surge * 0.35);

    float energy = 0.62 + iLoudness * 0.38 + iBass * 0.52 + surge * 0.55;
    float smokeBody = playedMask * verticalFade * (0.28 + 1.08 * density) * energy;
    float totalAlpha = clamp((smokeBody * 0.72 + tipBurst * (0.35 + 0.65 * density) * 0.65 + rimGlow * 0.55) * (0.45 + 0.55 * baseContact), 0.0, 0.90);

    float3 shadowTint = iColor2 * 0.38;
    float3 midTint = mix(iColor2, iColor1, clamp(d * 1.25, 0.0, 1.0));
    float3 litTint = mix(midTint, iColor3, clamp(selfLight * 0.72 + (1.0 - yNorm) * 0.35, 0.0, 1.0));
    float3 volumetricRgb = mix(shadowTint, litTint, clamp(0.32 + selfLight * 0.68, 0.0, 1.0));

    float hotCore = clamp(rimGlow * 0.80 + tipBurst * 0.70, 0.0, 1.0);
    float3 finalRgb = mix(volumetricRgb, mix(iColor3, float3(1.0), 0.42), hotCore * 0.58);

    return half4(clamp(finalRgb, 0.0, 1.0) * totalAlpha, totalAlpha);
}
"""

@Composable
private fun MiniPlayerSmokeLayer(
    position: State<Long>,
    durationMs: Long,
    playing: Boolean,
    now: () -> Long?,
    bass: MutableFloatState,
    loudness: MutableFloatState,
    burstSurge: Float,
    palette: CoverMiniSmokePalette,
    modifier: Modifier = Modifier,
) {
    val reduce = LocalReduceMotion.current
    val readNow by rememberUpdatedState(now)
    val roomsHidden = LocalRoomsHidden.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed by lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val visible = !roomsHidden() && resumed.isAtLeast(Lifecycle.State.RESUMED)
    val active = playing && !reduce && visible

    DisposableEffect(active) {
        val watch = if (active) LiveLevels.watch() else null
        onDispose { watch?.close() }
    }

    var smokeClock by remember { mutableFloatStateOf(0f) }
    var smoothBass by bass
    var smoothLoudness by loudness

    val smokeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(MINI_VOLUMETRIC_SMOKE_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val smokeLayer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && smokeShader != null) rememberGraphicsLayer() else null

    LaunchedEffect(active) {
        if (!active) {
            if (visible && !reduce) {
                var last = withFrameNanos { it }
                while (smoothBass > 0.004f || smoothLoudness > 0.004f) {
                    val now = withFrameNanos { it }
                    val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    last = now
                    val decay = (1f - dt * 5.5f).coerceIn(0f, 1f)
                    smoothBass *= decay
                    smoothLoudness *= decay
                }
            }
            smoothBass = 0f
            smoothLoudness = 0f
            return@LaunchedEffect
        }

        var last = withFrameNanos { it }
        // The loudest recent bass, so a kick stands out in a quiet song as in a loud one.
        var peak = 0.05f
        while (true) {
            val frame = withFrameNanos { it }
            val dt = ((frame - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = frame

            val at = readNow()
            val low = if (at == null) -1f else LiveLevels.bass(at)
            val level = if (at == null) -1f else LiveLevels.loudness(at)
            // Nothing measured: the smoke rests rather than inventing a beat.
            peak = max(max(low, peak - dt * 0.08f), 0.05f)
            val punch = (low.coerceAtLeast(0f) / peak).coerceIn(0f, 1f)
            val targetBass = punch * punch * punch
            val targetLoudness = (level * 3.1f).coerceIn(0f, 1f)

            val bassLerp = if (targetBass > smoothBass) (dt * 18f) else (dt * 5.8f)
            val loudLerp = if (targetLoudness > smoothLoudness) (dt * 9f) else (dt * 3.8f)
            smoothBass += (targetBass - smoothBass) * bassLerp.coerceIn(0f, 1f)
            smoothLoudness += (targetLoudness - smoothLoudness) * loudLerp.coerceIn(0f, 1f)

            smokeClock += dt * (0.85f + smoothLoudness * 0.55f + smoothBass * 0.75f)
        }
    }

    Canvas(modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val fraction = if (durationMs > 0L) (position.value.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
        if (fraction <= 0.002f && burstSurge <= 0.005f) return@Canvas

        val insetPx = 22.dp.toPx()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && smokeShader != null && smokeLayer != null) {
            val s = 0.45f
            val lowW = (size.width * s).toInt().coerceAtLeast(1)
            val lowH = (size.height * s).toInt().coerceAtLeast(1)
            val sx = lowW.toFloat() / size.width
            smokeLayer.record(size = androidx.compose.ui.unit.IntSize(lowW, lowH)) {
                smokeShader.setFloatUniform("iResolution", lowW.toFloat(), lowH.toFloat())
                smokeShader.setFloatUniform("iTime", smokeClock)
                smokeShader.setFloatUniform("iProgress", fraction)
                smokeShader.setFloatUniform("iBass", smoothBass)
                smokeShader.setFloatUniform("iLoudness", smoothLoudness)
                smokeShader.setFloatUniform("iBurstSurge", burstSurge)
                smokeShader.setFloatUniform("iInsetX", insetPx * sx)
                smokeShader.setFloatUniform("iColor1", palette.primary.red, palette.primary.green, palette.primary.blue)
                smokeShader.setFloatUniform("iColor2", palette.secondary.red, palette.secondary.green, palette.secondary.blue)
                smokeShader.setFloatUniform("iColor3", palette.highlight.red, palette.highlight.green, palette.highlight.blue)
                drawRect(brush = ShaderBrush(smokeShader), size = Size(lowW.toFloat(), lowH.toFloat()))
            }
            drawContext.canvas.save()
            drawContext.canvas.scale(size.width / lowW.toFloat(), size.height / lowH.toFloat())
            drawLayer(smokeLayer)
            drawContext.canvas.restore()
        } else {
            val span = (size.width - insetPx * 2f).coerceAtLeast(1f)
            val playedX = insetPx + span * fraction
            val puffCount = 5
            for (i in 0 until puffCount) {
                val anchor = (i + 0.5f) / puffCount
                if (anchor > fraction + 0.08f && burstSurge <= 0.05f) continue
                val fade = max(((fraction - anchor + 0.12f) / 0.16f).coerceIn(0f, 1f), burstSurge)
                val phase = i * 1.47f
                val swayX = sin(smokeClock * 1.15f + phase) * 8.dp.toPx()
                val lift = (10f + smoothLoudness * 14f + smoothBass * 12f + burstSurge * 18f).dp.toPx()
                val cx = insetPx + span * anchor + swayX
                val cy = size.height - lift * (0.45f + 0.35f * ((sin(smokeClock * 0.9f + phase) + 1f) * 0.5f))
                val r = (18f + smoothBass * 10f + smoothLoudness * 8f + burstSurge * 12f).dp.toPx()
                val peak = (0.28f + smoothLoudness * 0.16f + smoothBass * 0.22f + burstSurge * 0.24f) * fade
                scale(scaleX = 1.65f, scaleY = 0.78f, pivot = Offset(cx, cy)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.highlight.copy(alpha = (peak * 0.75f).coerceIn(0f, 0.55f)),
                                palette.primary.copy(alpha = peak.coerceIn(0f, 0.48f)),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = r.coerceAtLeast(1f),
                        ),
                        radius = r.coerceAtLeast(1f),
                        center = Offset(cx, cy),
                    )
                }
            }
            val tipR = (16f + smoothBass * 12f).dp.toPx().coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.highlight.copy(alpha = (0.42f + smoothBass * 0.36f).coerceIn(0f, 0.80f)),
                        palette.primary.copy(alpha = (0.24f + smoothBass * 0.20f).coerceIn(0f, 0.50f)),
                        Color.Transparent,
                    ),
                    center = Offset(playedX, size.height - 2.dp.toPx()),
                    radius = tipR,
                ),
                radius = tipR,
                center = Offset(playedX, size.height - 2.dp.toPx()),
            )
        }
    }
}

// ---------- Cover-Art Palette Extraction for MiniPlayer ----------

private data class CoverMiniSmokePalette(
    val primary: Color,
    val secondary: Color,
    val highlight: Color,
)

private val DefaultMiniSmokePalette = CoverMiniSmokePalette(
    primary = Color(0xFFB8C4D8),
    secondary = Color(0xFF7B8AA3),
    highlight = Color(0xFFE6EDF7),
)

@Composable
private fun rememberMiniSmokePalette(track: Track): CoverMiniSmokePalette {
    val picture = app.aether.core.designsystem.art.rememberPicture(
        track.artwork.url(160),
        160,
    )
    var target by remember { mutableStateOf(DefaultMiniSmokePalette) }

    LaunchedEffect(track.id, picture) {
        val img = picture ?: return@LaunchedEffect
        val extracted = withContext(Dispatchers.Default) {
            runCatching { extractMiniSmokePalette(img.asAndroidBitmap()) }.getOrNull()
        }
        if (extracted != null) target = extracted
    }

    val c1 by animateColorAsState(target.primary, tween(520), label = "miniSmokePrimary")
    val c2 by animateColorAsState(target.secondary, tween(520), label = "miniSmokeSecondary")
    val c3 by animateColorAsState(target.highlight, tween(520), label = "miniSmokeHighlight")
    return CoverMiniSmokePalette(c1, c2, c3)
}

private fun extractMiniSmokePalette(source: Bitmap): CoverMiniSmokePalette {
    val needsCopy = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE
    val soft = if (needsCopy) {
        source.copy(Bitmap.Config.ARGB_8888, false) ?: return DefaultMiniSmokePalette
    } else {
        source
    }

    try {
        val w = soft.width
        val h = soft.height
        if (w <= 0 || h <= 0) return DefaultMiniSmokePalette

        val bucketCount = 24
        val weights = FloatArray(bucketCount)
        val sumR = FloatArray(bucketCount)
        val sumG = FloatArray(bucketCount)
        val sumB = FloatArray(bucketCount)

        val stepX = (w / 16).coerceAtLeast(1)
        val stepY = (h / 16).coerceAtLeast(1)
        var maxSat = 0f

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val argb = soft.getPixel(x, y)
                val r = ((argb shr 16) and 0xFF) / 255f
                val g = ((argb shr 8) and 0xFF) / 255f
                val b = (argb and 0xFF) / 255f
                val (hue, sat, value) = miniRgbToHsv(r, g, b)
                if (sat > maxSat) maxSat = sat

                if (value > 0.12f && (sat > 0.14f || value < 0.92f)) {
                    val bin = ((hue / 360f) * bucketCount).toInt().coerceIn(0, bucketCount - 1)
                    val satWeight = 0.25f + sat * sat * 3.4f
                    val valWeight = 1f - abs(value - 0.58f) * 0.7f
                    val weight = satWeight * valWeight.coerceAtLeast(0.15f)
                    weights[bin] += weight
                    sumR[bin] += r * weight
                    sumG[bin] += g * weight
                    sumB[bin] += b * weight
                }
                x += stepX
            }
            y += stepY
        }

        if (maxSat < 0.15f) return DefaultMiniSmokePalette

        val primaryBin = weights.indices.maxByOrNull { weights[it] } ?: return DefaultMiniSmokePalette
        if (weights[primaryBin] <= 0.001f) return DefaultMiniSmokePalette

        val pR = sumR[primaryBin] / weights[primaryBin]
        val pG = sumG[primaryBin] / weights[primaryBin]
        val pB = sumB[primaryBin] / weights[primaryBin]
        val primary = miniLiftColor(pR, pG, pB, minVal = 0.72f, maxVal = 0.96f, satBoost = 1.24f)

        var secondaryBin = -1
        var bestSecondaryWeight = 0f
        for (i in 0 until bucketCount) {
            val dist = min(abs(i - primaryBin), bucketCount - abs(i - primaryBin))
            if (dist >= 3 && weights[i] > bestSecondaryWeight) {
                bestSecondaryWeight = weights[i]
                secondaryBin = i
            }
        }

        val secondary = if (secondaryBin >= 0 && bestSecondaryWeight > weights[primaryBin] * 0.14f) {
            val sR = sumR[secondaryBin] / weights[secondaryBin]
            val sG = sumG[secondaryBin] / weights[secondaryBin]
            val sB = sumB[secondaryBin] / weights[secondaryBin]
            miniLiftColor(sR, sG, sB, minVal = 0.56f, maxVal = 0.86f, satBoost = 1.12f)
        } else {
            val (h0, s0, v0) = miniRgbToHsv(primary.red, primary.green, primary.blue)
            miniHsvToColor((h0 + 26f) % 360f, (s0 * 0.88f).coerceIn(0.28f, 0.90f), (v0 * 0.80f).coerceIn(0.46f, 0.84f))
        }

        val (hP, sP, _) = miniRgbToHsv(primary.red, primary.green, primary.blue)
        val highlight = miniHsvToColor(
            h = hP,
            s = (sP * 0.48f).coerceIn(0.14f, 0.55f),
            v = 0.98f,
        )

        return CoverMiniSmokePalette(primary = primary, secondary = secondary, highlight = highlight)
    } finally {
        if (needsCopy && soft !== source) soft.recycle()
    }
}

private fun miniLiftColor(
    r: Float,
    g: Float,
    b: Float,
    minVal: Float,
    maxVal: Float,
    satBoost: Float,
): Color {
    val (h, s, v) = miniRgbToHsv(r, g, b)
    val boostedSat = (s * satBoost).coerceIn(0.26f, 0.92f)
    val boostedVal = v.coerceIn(minVal, maxVal)
    return miniHsvToColor(h, boostedSat, boostedVal)
}

private fun miniRgbToHsv(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC
    val h = when {
        delta < 0.0001f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val s = if (maxC < 0.0001f) 0f else delta / maxC
    return Triple(h, s, maxC)
}

private fun miniHsvToColor(h: Float, s: Float, v: Float): Color {
    val c = v * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

/** The AETHER plasma ring: ignites on each new song in the cover's colours, flows while playing, rests when paused or hidden. */
@Composable
private fun rememberPlasmaRing(trackId: Any, playing: Boolean, reduce: Boolean, palette: CoverMiniSmokePalette): Modifier {
    val roomsHidden = LocalRoomsHidden.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed by lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val visible = !roomsHidden() && resumed.isAtLeast(Lifecycle.State.RESUMED)
    val energy by animateFloatAsState(if (playing) 1f else 0.35f, tween(650, easing = FastOutSlowInEasing), label = "plasma")
    val sweep = remember { Animatable(1f) }
    LaunchedEffect(trackId, reduce) {
        if (reduce) sweep.snapTo(1f) else {
            sweep.snapTo(0.05f)
            sweep.animateTo(1f, tween(1650, easing = FastOutSlowInEasing))
        }
    }
    val time = remember { mutableFloatStateOf(0f) }
    // No frames are requested while paused, hidden under Now Playing, backgrounded, or with reduced motion.
    LaunchedEffect(playing, reduce, visible) {
        var last = 0L
        while (playing && !reduce && visible) {
            withFrameNanos { now ->
                if (last != 0L) time.floatValue += ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
            }
        }
    }
    val shader = remember { if (Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(PLASMA_RING_AGSL) }.getOrNull() else null }
    return Modifier.drawWithContent {
        drawContent()
        if (size.width <= 1f || size.height <= 1f) return@drawWithContent
        if (Build.VERSION.SDK_INT >= 33 && shader != null) {
            val pad = 20.dp.toPx()
            inset(-pad) {
                shader.setFloatUniform("uResolution", size.width, size.height)
                shader.setFloatUniform("uTime", time.floatValue)
                shader.setFloatUniform("uSweep", sweep.value)
                shader.setFloatUniform("uEnergy", energy)
                shader.setFloatUniform("uPadding", pad)
                shader.setFloatUniform("uDensity", density)
                shader.setFloatUniform("uColor1", palette.primary.red, palette.primary.green, palette.primary.blue)
                shader.setFloatUniform("uColor2", palette.secondary.red, palette.secondary.green, palette.secondary.blue)
                shader.setFloatUniform("uColor3", palette.highlight.red, palette.highlight.green, palette.highlight.blue)
                drawRect(ShaderBrush(shader))
            }
        } else {
            drawRoundRect(
                Brush.horizontalGradient(listOf(palette.primary, palette.highlight, palette.secondary)),
                cornerRadius = CornerRadius(size.height / 2f),
                alpha = 0.8f * energy * sweep.value,
                style = Stroke(1.8.dp.toPx()),
            )
        }
    }
}

private const val PLASMA_RING_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float uSweep;
uniform float uEnergy;
uniform float uPadding;
uniform float uDensity;
uniform float3 uColor1;
uniform float3 uColor2;
uniform float3 uColor3;

float ring(float2 p, float2 b, float t) {
    float m = min(b.x, b.y);
    float a = atan(p.y / b.y, p.x / b.x);
    float2 q = abs(p) - b + float2(m);
    float d = min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - m;
    float wave = cos(4.0 * a + t * 0.9) * 0.06 + sin(2.0 * a - t * 0.6) * 0.035 + sin(3.0 * a + t * 1.4) * 0.025;
    return d + wave * m * (0.3 + 0.5 * uEnergy);
}

half4 main(float2 fragCoord) {
    float2 c = uResolution * 0.5;
    float2 p = fragCoord - c;
    float d = ring(p, c - float2(uPadding), uTime);
    float px = max(uDensity, 1.0);
    float top = atan(p.x, -p.y);
    float n = fract(top / 6.2831853 + 1.0);
    float behind = fract(uSweep - n + 1.0);
    float arc = mix(0.18, 1.0, uSweep);
    float mask = uSweep < 0.999 ? (1.0 - smoothstep(arc - 0.04, arc + 0.08, behind)) * smoothstep(0.0, 0.06, behind) : 1.0;
    float warm = 0.5 + 0.5 * sin(top - uTime * 0.95 + 0.45 * sin(top * 2.0 + uTime * 0.65));
    float split = (1.65 + 0.55 * sin(top * 2.0 - uTime * 2.2)) * px * cos(top - uTime * 0.8) * 0.55;
    float3 primaryArc = mix(uColor1, uColor3, warm * 0.55);
    float3 secondaryArc = mix(uColor2, uColor3, (1.0 - warm) * 0.45);
    float3 light = primaryArc * exp(-abs(d + split) / (1.15 * px)) * (0.75 + 0.75 * warm)
        + secondaryArc * exp(-abs(d - split) / (1.25 * px)) * (1.5 - 0.75 * warm)
        + mix(uColor3, float3(1.0), 0.35) * exp(-abs(d) / (0.72 * px)) * 0.5;
    light += mix(secondaryArc, primaryArc, smoothstep(0.2, 0.8, warm)) * (exp(-abs(d) / (6.0 * px)) * 0.4 + exp(-abs(d) / (13.0 * px)) * 0.25);
    // Dimmed inside the pill so the title and buttons stay readable.
    light *= mix(0.25, 1.0, smoothstep(-10.0 * px, 0.0, d)) * (0.55 + 0.65 * uEnergy) * mask;
    // Fades out before the edge of the drawn area.
    light *= 1.0 - smoothstep(uPadding * 0.5, uPadding * 0.95, d);
    light = light / (1.0 + 0.35 * light);
    float alpha = clamp(max(light.r, max(light.g, light.b)) * 1.15, 0.0, 1.0);
    return half4(min(light, float3(alpha)), alpha);
}
"""
