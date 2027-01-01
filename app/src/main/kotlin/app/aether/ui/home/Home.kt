@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.aether.ui.home

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.RuntimeShader
import android.os.Build
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import app.aether.R
import app.aether.core.designsystem.art.edgeRefraction
import app.aether.core.designsystem.art.gentleEdgeRefraction
import app.aether.core.designsystem.component.FolderFile
import app.aether.core.designsystem.component.GlassPill
import app.aether.core.designsystem.component.Loading
import app.aether.core.designsystem.component.Notice
import app.aether.core.designsystem.component.SectionHeading
import app.aether.core.designsystem.component.Txt
import app.aether.core.designsystem.glass.LocalReduceMotion
import app.aether.core.designsystem.theme.Motion
import app.aether.core.designsystem.theme.Space
import app.aether.core.designsystem.theme.Type
import app.aether.core.designsystem.theme.retained
import app.aether.core.designsystem.theme.separate
import app.aether.core.model.Artwork
import app.aether.core.model.Feed
import app.aether.core.model.FeedFilter
import app.aether.core.model.FeedSection
import app.aether.core.model.Outcome
import app.aether.core.model.PageToken
import app.aether.core.model.SectionStyle
import app.aether.core.model.songCount
import app.aether.ui.DockHeight
import app.aether.ui.FolderLink
import app.aether.ui.FolderPreview
import app.aether.ui.LocalActions
import app.aether.ui.LocalArrival
import app.aether.ui.LocalRoomsHidden
import app.aether.ui.Route
import app.aether.ui.Tab
import app.aether.ui.common.Colophon
import app.aether.ui.common.DockClearance
import app.aether.ui.common.Load
import app.aether.ui.common.LocalContainer
import app.aether.ui.common.SectionBlock
import app.aether.ui.common.rememberLoad
import app.aether.ui.common.rememberPageListState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.max

// Exact palette for the Home background & bloom wave.
private val BloomHighlight = Color(0xFFF78E8E)
private val BloomCrimson = Color(0xFFDB1126)
private val BloomRuby = Color(0xFFBF2F35)
private val BloomDeepRed = Color(0xFF881119)
private val BloomMaroon = Color(0xFF560E12)
private val BloomOxblood = Color(0xFF2C0A0E)
private val BloomBlack = Color(0xFF000000)

// Native video dimensions (raw/bloom.mp4 and raw/loop.mp4).
private const val BloomWidth = 720f
private const val BloomHeight = 1280f
private const val BloomDurationFallbackMs = 4_400L
private const val CrossfadeMs = 700
private const val BloomWaveDurationMs = 2_000

/** What Home has loaded past its first page, and the first page it continues ([anchor], its first section's name). */
private class HomeMore(val anchor: String?, val sections: List<FeedSection>, val next: PageToken?)

private fun sectionKey(section: FeedSection): String = "s:${section.title}:${section.items.firstOrNull()?.title}"

/**
 * AGSL shader for the Home backdrop (API 33+):
 * - Deep maroon-to-black base using #560E12, #2C0A0E, #000000 with soft smoky #881119 light.
 * - Single expanding red bloom wave (#F78E8E -> #DB1126 -> #BF2F35 -> #881119) radiating once
 *   from the flower's center as it opens (~2 s), then settling smoothly into the deep gradient.
 * - Subtle film grain / triangular dither to eliminate 8-bit banding.
 */
private const val HOME_BLOOM_BG_AGSL = """
uniform float2 iResolution;
uniform float2 iCenter;
uniform float iTime;
uniform float iWave;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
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

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    float2 r = float2(0.80, 0.60);
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = float2(p.x * r.x - p.y * r.y, p.x * r.y + p.y * r.x) * 2.02 + float2(11.3, 27.1);
        a *= 0.5;
    }
    return v;
}

half4 main(float2 fragCoord) {
    float2 res = max(iResolution, float2(1.0));
    float2 uv = fragCoord / res;
    float aspect = res.x / res.y;

    float3 cHighlight = float3(0.969, 0.557, 0.557); // #F78E8E
    float3 cCrimson   = float3(0.859, 0.067, 0.149); // #DB1126
    float3 cRuby      = float3(0.749, 0.184, 0.208); // #BF2F35
    float3 cDeepRed   = float3(0.533, 0.067, 0.098); // #881119
    float3 cMaroon    = float3(0.337, 0.055, 0.071); // #560E12
    float3 cOxblood   = float3(0.173, 0.039, 0.055); // #2C0A0E
    float3 cBlack     = float3(0.000, 0.000, 0.000); // #000000

    // Soft aspect-corrected coordinates around the flower center.
    float2 rel = (uv - iCenter) * float2(aspect, 1.0);
    float dist = length(rel);

    // Subtle domain-warped smoky drift for atmospheric depth.
    float2 p = float2(uv.x * aspect, uv.y) * 2.15;
    float2 q = float2(
        fbm(p + float2(iTime * 0.035, -iTime * 0.025)),
        fbm(p + float2(4.2, 1.7) + float2(-iTime * 0.028, iTime * 0.022))
    );
    float smoke = fbm(p + 1.8 * q + float2(0.0, -iTime * 0.018));
    float softSmoke = smoothstep(0.22, 0.86, smoke);

    // Deep settled maroon-to-black backdrop.
    float vGrad = smoothstep(0.0, 1.0, uv.y);
    float3 col = mix(cMaroon, cOxblood, smoothstep(0.0, 0.62, vGrad));
    col = mix(col, cBlack, smoothstep(0.32, 1.02, vGrad));

    // Ambient smoky light pool behind the masthead & upper shelves.
    float upperGlow = exp(-dist * 1.65) * (0.42 + 0.58 * softSmoke);
    col = mix(col, cDeepRed, clamp(upperGlow * 0.72, 0.0, 1.0));
    col = mix(col, cMaroon, clamp((1.0 - smoothstep(0.0, 0.72, uv.y)) * softSmoke * 0.34, 0.0, 1.0));

    // Deepen corners very gently so text and glass capsules pop cleanly.
    float edgeDark = smoothstep(0.38, 1.25, dist);
    col = mix(col, cBlack, edgeDark * 0.36);

    // Single outward red bloom wave as the flower opens (~2 s).
    if (iWave > 0.001 && iWave < 0.999) {
        float eased = 1.0 - pow(1.0 - iWave, 2.35);
        float waveR = eased * max(aspect, 1.0) * 1.38;
        float width = 0.24 + 0.18 * iWave;
        float ringDist = (dist - waveR) / width;
        float waveBell = exp(-ringDist * ringDist * 1.9);
        float wake = (1.0 - smoothstep(0.0, max(waveR, 0.01), dist)) * (1.0 - iWave);
        float env = smoothstep(0.0, 0.08, iWave) * (1.0 - smoothstep(0.58, 1.0, iWave));

        // Perturb crest slightly with smoke so it flows organically.
        float crest = clamp(waveBell * (0.72 + 0.48 * softSmoke), 0.0, 1.0);
        float coreBand = exp(-ringDist * ringDist * 7.5) * (0.78 + 0.35 * softSmoke);

        float3 waveCol = mix(cDeepRed, cRuby, clamp(crest * 1.15, 0.0, 1.0));
        waveCol = mix(waveCol, cCrimson, clamp(crest * 1.35 - 0.15, 0.0, 1.0));
        waveCol = mix(waveCol, cHighlight, clamp(coreBand * 0.58, 0.0, 1.0));

        float wakeStrength = clamp(wake * 0.42 * (0.65 + 0.55 * softSmoke), 0.0, 0.55);
        col = mix(col, mix(cDeepRed, cRuby, 0.45), wakeStrength);
        col = 1.0 - (1.0 - col) * (1.0 - waveCol * clamp(crest * env * 0.92, 0.0, 0.92));
    }

    // Fine monochromatic film grain + anti-banding dither.
    float g1 = hash21(fragCoord + float2(fract(iTime) * 37.0, fract(iTime) * 17.0));
    float g2 = hash21(fragCoord * 1.31 + float2(13.7, 91.3));
    float dither = (g1 + g2 - 1.0) * 0.012;
    col = clamp(col + dither, 0.0, 1.0);

    return half4(col, 1.0);
}
"""

/** Listen: the day's music, as an editorial front page. */
@Composable
fun HomeScreen() {
    val container = LocalContainer.current
    val actions = LocalActions.current
    val source = container.sources.primary
    var filterTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var filters by remember { mutableStateOf(container.catalog.peek<List<FeedFilter>>("home:filters").orEmpty()) }
    val filter = filters.firstOrNull { it.title == filterTitle }
    val key = "home:${filterTitle ?: ""}"
    val (load, retry) = rememberLoad(key) { if (filter == null) source.home() else source.filter(filter) }
    var more by remember(key) { mutableStateOf(container.catalog.peek<HomeMore>("$key:more")) }
    val recent by container.library.recent(12).collectAsStateWithLifecycle(emptyList())
    val playlists by container.library.playlistsWithPreview().collectAsStateWithLifecycle(emptyList())

    val feed = (load as? Load.Ready<Feed>)?.value
    LaunchedEffect(feed) {
        if (feed == null) return@LaunchedEffect
        val anchor = feed.sections.firstOrNull()?.title
        if (more?.anchor != anchor) {
            more = HomeMore(anchor, emptyList(), feed.next).also { container.catalog.put("$key:more", it) }
        }
        if (feed.filters.isNotEmpty()) {
            filters = feed.filters
            container.catalog.put("home:filters", feed.filters)
        }
    }

    val list = rememberPageListState()
    val arrival = LocalArrival.current
    DisposableEffect(list) {
        arrival.homeScroll = { if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset else null }
        onDispose { arrival.homeScroll = null }
    }

    val reduce = LocalReduceMotion.current
    val roomsHidden = LocalRoomsHidden.current
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed by lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val bgActive = !roomsHidden() && resumed.isAtLeast(Lifecycle.State.RESUMED)

    // playedOnce survives screen rotation (rememberSaveable) so rotation doesn't replay the intro.
    // A fresh launch or swipe-away starts with playedOnce = false (reopenTick = 0 -> replays).
    // Returning from Home/Recents fires ON_STOP (without isChangingConfigurations) -> ON_START
    // increments reopenTick so both the bloom video and red wave replay together.
    var playedOnce by rememberSaveable { mutableStateOf(false) }
    var reopenTick by remember { mutableIntStateOf(if (playedOnce) -1 else 0) }
    DisposableEffect(lifecycle, context) {
        var stoppedInBackground = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    val changingConfig = context.findActivity()?.isChangingConfigurations == true
                    if (!changingConfig) stoppedInBackground = true
                }
                Lifecycle.Event.ON_START -> {
                    if (stoppedInBackground) {
                        stoppedInBackground = false
                        reopenTick = if (reopenTick < 0) 1 else reopenTick + 1
                    }
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    // Single bloom wave played once per fresh launch / reopen (~2 s). With Reduce Motion on, stays settled.
    val wave = remember { Animatable(if (reduce || reopenTick < 0) 1f else 0f) }
    LaunchedEffect(reopenTick, reduce) {
        if (reduce || reopenTick < 0) {
            wave.snapTo(1f)
            return@LaunchedEffect
        }
        playedOnce = true
        wave.snapTo(0f)
        wave.animateTo(1f, tween(BloomWaveDurationMs, easing = FastOutSlowInEasing))
    }

    Box(Modifier.fillMaxSize()) {
        HomeBloomBackground(
            wave = { wave.value },
            active = bgActive && !reduce,
            modifier = Modifier.fillMaxSize(),
        )

        LazyColumn(
            Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(bottom = 0.dp),
        ) {
            item(key = "masthead") {
                Masthead(
                    reopenTick = reopenTick,
                    modifier = Modifier.separate(),
                    onScreen = { list.firstVisibleItemIndex == 0 },
                )
            }
            item(key = "filters") {
                if (filters.isNotEmpty()) {
                    Filters(filters, filterTitle, onScreen = { list.firstVisibleItemIndex <= 1 }) { t ->
                        filterTitle = if (filterTitle == t) null else t
                    }
                }
            }
            item(key = "phone") { if (filterTitle == null) app.aether.ui.library.OfflineShelves() }
            when (load) {
                Load.Loading -> item(key = "loading") { Loading(Modifier.padding(top = 40.dp)) }
                is Load.Failed -> item(key = "failed") { Notice(load.title, load.body, action = "Try again", onAction = retry) }
                is Load.Ready -> {
                    item(key = "recent") {
                        if (filterTitle == null && recent.isNotEmpty()) {
                            SectionBlock(FeedSection("Recently played", recent, strapline = "From your listening", style = SectionStyle.CAROUSEL))
                        }
                    }
                    item(key = "yours") {
                        if (filterTitle == null && playlists.isNotEmpty()) {
                            Column(Modifier.separate().fillMaxWidth().padding(top = 52.dp)) {
                                SectionHeading("Your playlists", strapline = "Kept by you", onMore = { actions.nav.select(Tab.Library) })
                                Spacer(Modifier.height(18.dp))
                                val rowState = rememberLazyListState()
                                LazyRow(
                                    state = rowState,
                                    modifier = Modifier.fillMaxWidth().gentleEdgeRefraction(rowState),
                                    contentPadding = PaddingValues(horizontal = Space.edge, vertical = 22.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    items(playlists, key = { it.id }) { p ->
                                        FolderLink(
                                            FolderPreview("folder:local:${p.id}", p.title, songCount(p.count), p.preview.firstOrNull()?.artwork ?: Artwork.None, p.preview.map { FolderFile(it.title, it.artwork) }),
                                            Route.LocalPlaylist(p.id),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    val sections = (load.value.sections + more?.sections.orEmpty()).distinctBy(::sectionKey)
                    items(sections, key = ::sectionKey) { SectionBlock(it) }
                    item(key = "tail") {
                        val m = more
                        val token = m?.next
                        if (m == null || token != null) {
                            if (m != null && token != null) LaunchedEffect(token) {
                                val r = source.homeMore(token)
                                val after = if (r is Outcome.Ok) HomeMore(m.anchor, m.sections + r.value.sections, r.value.next) else HomeMore(m.anchor, m.sections, null)
                                more = after
                                container.catalog.put("$key:more", after)
                            }
                            Loading(Modifier.padding(top = 48.dp, bottom = DockClearance))
                        } else {
                            Colophon()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen red, maroon, and black atmospheric backdrop behind Home.
 * Uses AGSL with smoky light and anti-banding dither on Android 13+; layered Compose gradients below.
 */
@Composable
private fun HomeBloomBackground(wave: () -> Float, active: Boolean, modifier: Modifier = Modifier) {
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(HOME_BLOOM_BG_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val brush = remember(shader) { shader?.let { ShaderBrush(it) } }
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(active, shader != null) {
        if (!active || shader == null) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            time += dt
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && brush != null) {
        val bgLayer = rememberGraphicsLayer()
        Canvas(modifier.background(BloomBlack)) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            val scale = 0.35f
            val lowW = (size.width * scale).toInt().coerceAtLeast(1)
            val lowH = (size.height * scale).toInt().coerceAtLeast(1)
            bgLayer.record(size = androidx.compose.ui.unit.IntSize(lowW, lowH)) {
                shader.setFloatUniform("iResolution", lowW.toFloat(), lowH.toFloat())
                shader.setFloatUniform("iCenter", 0.5f, 0.30f)
                shader.setFloatUniform("iTime", time)
                shader.setFloatUniform("iWave", wave().coerceIn(0f, 1f))
                drawRect(brush = brush, size = androidx.compose.ui.geometry.Size(lowW.toFloat(), lowH.toFloat()))
            }
            val invX = size.width / lowW.toFloat()
            val invY = size.height / lowH.toFloat()
            drawContext.canvas.save()
            drawContext.canvas.scale(invX, invY)
            drawLayer(bgLayer)
            drawContext.canvas.restore()
        }
    } else {
        // Below Android 13: layered maroon-to-black Compose gradients + single expanding red bloom wave.
        Canvas(modifier.background(BloomBlack)) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            val center = Offset(w * 0.5f, h * 0.30f)
            drawRect(
                brush = Brush.verticalGradient(
                    0f to BloomMaroon,
                    0.46f to BloomOxblood,
                    1f to BloomBlack,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    0f to BloomDeepRed.copy(alpha = 0.62f),
                    0.52f to BloomMaroon.copy(alpha = 0.32f),
                    1f to Color.Transparent,
                    center = center,
                    radius = max(w, h) * 0.78f,
                ),
            )
            val p = wave().coerceIn(0f, 1f)
            if (p in 0.001f..0.999f) {
                val eased = 1f - Math.pow((1f - p).toDouble(), 2.35).toFloat()
                val fade = (p / 0.08f).coerceIn(0f, 1f) * (1f - ((p - 0.58f) / 0.42f).coerceIn(0f, 1f))
                val r = (max(w, h) * (0.14f + 1.25f * eased)).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to BloomDeepRed.copy(alpha = 0.32f * fade),
                        0.48f to BloomRuby.copy(alpha = 0.48f * fade),
                        0.72f to BloomCrimson.copy(alpha = 0.68f * fade),
                        0.86f to BloomHighlight.copy(alpha = 0.52f * fade),
                        1f to Color.Transparent,
                        center = center,
                        radius = r,
                    ),
                    radius = r,
                    center = center,
                    blendMode = BlendMode.Screen,
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun createMutedVideoPlayer(context: Context, rawRes: Int, repeat: Boolean): ExoPlayer =
    ExoPlayer.Builder(context).build().apply {
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            /* handleAudioFocus = */ false,
        )
        trackSelectionParameters = trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            .build()
        setMediaItem(MediaItem.fromUri("android.resource://${context.packageName}/$rawRes"))
        repeatMode = if (repeat) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        volume = 0f
        prepare()
    }

/**
 * The front page's masthead: plays bloom.mp4 once (center-cropped red flower), then crossfades
 * smoothly (~700 ms, no black frame) into preloaded loop.mp4 (full-width uncropped glitch head,
 * screen-blended into the maroon/black backdrop with top and bottom edges feathered).
 * Replays on fresh launch and on reopen after ON_STOP (driven by [reopenTick]), not on rotation,
 * tab switches, scrolling, closing Now Playing, or pulling down the notification shade.
 * With Reduce Motion enabled, displays a still frame with no playback or wave.
 */
@Composable
private fun Masthead(reopenTick: Int, modifier: Modifier = Modifier, onScreen: () -> Boolean) {
    val reduce = LocalReduceMotion.current
    val context = LocalContext.current
    val roomsHidden = LocalRoomsHidden.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed by lifecycle.currentStateFlow.collectAsStateWithLifecycle()

    val bloomPlayer = remember { createMutedVideoPlayer(context, R.raw.bloom, repeat = false) }
    val loopPlayer = remember { createMutedVideoPlayer(context, R.raw.loop, repeat = true) }

    var loopFirstFrame by remember { mutableStateOf(false) }
    var bloomFirstFrame by remember { mutableStateOf(false) }
    var bloomEnded by remember { mutableStateOf(false) }
    val startSettled = reduce || reopenTick < 0
    var inLoop by remember { mutableStateOf(startSettled) }
    var crossfading by remember { mutableStateOf(false) }
    var transitionStarted by remember { mutableStateOf(startSettled) }

    val bloomAlpha = remember { Animatable(0f) }
    val loopAlpha = remember { Animatable(if (startSettled) 1f else 0f) }

    val shouldPlay = !reduce && onScreen() && !roomsHidden() && resumed.isAtLeast(Lifecycle.State.RESUMED)

    // Register listeners and ensure clean release on dispose.
    DisposableEffect(bloomPlayer, loopPlayer) {
        val bloomListener = object : Player.Listener {
            override fun onRenderedFirstFrame() { bloomFirstFrame = true }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) bloomEnded = true
            }
        }
        val loopListener = object : Player.Listener {
            override fun onRenderedFirstFrame() { loopFirstFrame = true }
        }
        bloomPlayer.addListener(bloomListener)
        loopPlayer.addListener(loopListener)
        onDispose {
            bloomPlayer.removeListener(bloomListener)
            loopPlayer.removeListener(loopListener)
            bloomPlayer.release()
            loopPlayer.release()
        }
    }

    // Keep playback strictly paused when off screen, covered by Now Playing, or backgrounded.
    DisposableEffect(lifecycle, shouldPlay, inLoop, crossfading, reduce) {
        fun syncPlayback(isStarted: Boolean) {
            val active = !reduce && isStarted && onScreen() && !roomsHidden()
            bloomPlayer.playWhenReady = active && !inLoop
            loopPlayer.playWhenReady = active && (inLoop || crossfading)
        }
        syncPlayback(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> syncPlayback(true)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    bloomPlayer.playWhenReady = false
                    loopPlayer.playWhenReady = false
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    // Also react immediately when scroll or Now Playing cover state flips.
    LaunchedEffect(shouldPlay, inLoop, crossfading, reduce) {
        bloomPlayer.playWhenReady = shouldPlay && !inLoop
        loopPlayer.playWhenReady = shouldPlay && (inLoop || crossfading)
    }

    // Single replay coordinator keyed on (reopenTick, reduce):
    // - On fresh launch (0) or reopen after ON_STOP (1, 2, ...): resets state, seeks both players to 0,
    //   fades bloom in immediately (never waits indefinitely for a repeat onRenderedFirstFrame),
    //   and crossfades smoothly into loop.mp4 ~700 ms before bloom ends.
    // - On rotation (reopenTick == -1) or Reduce Motion: stays settled on loop.mp4.
    LaunchedEffect(reopenTick, reduce) {
        if (reduce) {
            inLoop = true
            transitionStarted = true
            crossfading = false
            bloomPlayer.playWhenReady = false
            loopPlayer.playWhenReady = false
            bloomAlpha.snapTo(0f)
            loopAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        if (reopenTick < 0) {
            inLoop = true
            transitionStarted = true
            crossfading = false
            bloomAlpha.snapTo(0f)
            loopAlpha.snapTo(1f)
            bloomPlayer.playWhenReady = false
            loopPlayer.playWhenReady = shouldPlay
            return@LaunchedEffect
        }

        // Reset both players and all transition flags for a clean replay.
        bloomEnded = false
        inLoop = false
        crossfading = false
        transitionStarted = false
        bloomAlpha.snapTo(0f)
        loopAlpha.snapTo(0f)
        loopPlayer.playWhenReady = false
        loopPlayer.seekTo(0L)
        bloomPlayer.seekTo(0L)
        bloomPlayer.playWhenReady = shouldPlay

        // On first ever launch, wait briefly for bloom's first frame (max 450 ms) so there's no flash.
        // On reopens, fade in immediately — ExoPlayer may not re-fire onRenderedFirstFrame after seekTo(0).
        if (!bloomFirstFrame) {
            kotlinx.coroutines.withTimeoutOrNull(450L) {
                snapshotFlow { bloomFirstFrame }.first { it }
            }
        }
        launch {
            bloomAlpha.animateTo(1f, tween(360, easing = Motion.Editorial))
        }

        // Wait until ~700 ms before bloom ends (or STATE_ENDED), with a wall-clock safety cap so
        // it never gets stuck even if playback pauses briefly or duration is unset.
        val startMs = android.os.SystemClock.elapsedRealtime()
        while (!bloomEnded) {
            val dur = bloomPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: BloomDurationFallbackMs
            val triggerAt = (dur - CrossfadeMs).coerceAtLeast(100L)
            if (bloomPlayer.currentPosition >= triggerAt) break
            if (android.os.SystemClock.elapsedRealtime() - startMs > BloomDurationFallbackMs + 2_000L && bloomPlayer.playbackState == Player.STATE_ENDED) break
            delay(40L)
        }

        transitionStarted = true
        crossfading = true
        loopPlayer.playWhenReady = !reduce && onScreen() && !roomsHidden() && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        if (!loopFirstFrame) {
            kotlinx.coroutines.withTimeoutOrNull(450L) {
                snapshotFlow { loopFirstFrame }.first { it }
            }
        }
        launch {
            loopAlpha.animateTo(1f, tween(CrossfadeMs, easing = FastOutSlowInEasing))
        }
        bloomAlpha.animateTo(0f, tween(CrossfadeMs, easing = LinearEasing))
        inLoop = true
        crossfading = false
        bloomPlayer.playWhenReady = false
    }

    val window = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val foot = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding() + DockHeight + RibbonHeight + 12.dp
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height((window - foot).coerceIn(480.dp, 760.dp))
            .clipToBounds(),
    ) {
        val boxW = maxWidth
        val boxH = maxHeight

        // 1) bloom.mp4 — center-cropped to fill the Masthead.
        if (!inLoop || bloomAlpha.value > 0.002f) {
            val scale = max(boxW.value / BloomWidth, boxH.value / BloomHeight)
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = bloomAlpha.value },
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { c ->
                        TextureView(c).also { bloomPlayer.setVideoTextureView(it) }
                    },
                    modifier = Modifier.requiredSize((BloomWidth * scale).dp, (BloomHeight * scale).dp),
                )
            }
        }

        // 2) loop.mp4 — full width, uncropped (1:1), feathered top & bottom, Screen-blended into the backdrop.
        // Feathers draw pure black inside the Screen-blended GraphicsLayer so both the video's own
        // black square and its top/bottom edges dissolve cleanly into the maroon-black gradient.
        val loopLayer = rememberGraphicsLayer()
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .align(Alignment.Center)
                .drawWithContent {
                    loopLayer.blendMode = BlendMode.Screen
                    loopLayer.alpha = loopAlpha.value
                    loopLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(loopLayer)
                },
        ) {
            AndroidView(
                factory = { c ->
                    TextureView(c).also { loopPlayer.setVideoTextureView(it) }
                },
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black,
                            0.18f to Color.Transparent,
                            0.82f to Color.Transparent,
                            1f to Color.Black,
                        ),
                    ),
            )
        }

        // Soft bottom readability scrim so "Listen" and the byline always read cleanly.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.22f),
                        0.32f to Color.Transparent,
                        0.68f to Color.Black.copy(alpha = 0.34f),
                        0.88f to Color.Black.copy(alpha = 0.62f),
                        1f to Color.Black.copy(alpha = 0.35f),
                    ),
                ),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
        ) {
            Txt(
                "Listen",
                Type.Monument.copy(fontSize = Type.Monument.fontSize * 1.35f, lineHeight = Type.Monument.lineHeight * 1.35f),
                align = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Txt(
                "(made by-Samaresh.Dev)",
                Type.Monument.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 1.4.sp,
                ),
                align = TextAlign.Center,
                modifier = Modifier.alpha(0.76f),
            )
        }
    }
}

/**
 * Moods and activities as glass capsules, the chosen one lit, on a ribbon that drifts by itself,
 * round and round (the list repeats), slowly enough to read as it passes. A touch stops it at once,
 * and it can be pushed by hand; a moment after you let go, and after any flick has run out, it eases
 * back into its drift, and keeps going for as long as you can see it. It holds still when reduced
 * motion is asked for; scrolled out of sight, under Now Playing or in another room, it asks for no
 * frames at all.
 */
@Composable
private fun Filters(filters: List<FeedFilter>, selected: String?, onScreen: () -> Boolean, onSelect: (String) -> Unit) {
    val count = filters.size
    val state = rememberLazyListState(initialFirstVisibleItemIndex = count * Laps / 2)
    val reduce = LocalReduceMotion.current
    val density = LocalDensity.current
    var touching by remember { mutableStateOf(false) }
    val roomsHidden = LocalRoomsHidden.current
    val slide = remember { mutableFloatStateOf(0f) }
    val slack = with(density) { 56.dp.toPx() }
    if (!reduce && count > 1) LaunchedEffect(count) {
        val speed = with(density) { 18.dp.toPx() }
        while (true) {
            snapshotFlow { !roomsHidden() && onScreen() }.first { it }
            var pace = 0f
            var resumeAt = 0L
            var then = withFrameNanos { it }
            while (!roomsHidden() && onScreen()) {
                val now = withFrameNanos { it }
                val dt = ((now - then) / 1e9f).coerceIn(0f, 0.05f)
                then = now
                if (touching || state.isScrollInProgress) {
                    pace = 0f
                    resumeAt = now + DriftPauseNanos
                } else if (now >= resumeAt) {
                    pace += (1f - pace) * (1f - kotlin.math.exp(-dt / 0.45f))
                    slide.floatValue += speed * dt * pace
                    if (slide.floatValue >= slack) {
                        val whole = slide.floatValue.toInt()
                        state.dispatchRawDelta(whole.toFloat())
                        slide.floatValue -= whole
                    }
                }
            }
        }
    }
    LazyRow(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touching = true
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                    } while (event.changes.any { it.pressed })
                    touching = false
                }
            }
            .edgeRefraction(state, liftFraction = 0.1f)
            .layout { measurable, constraints ->
                val wide = constraints.maxWidth + slack.toInt() + 1
                val placeable = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
                layout(constraints.maxWidth, placeable.height) {
                    placeable.placeWithLayer(0, 0) { translationX = -slide.floatValue }
                }
            },
        contentPadding = PaddingValues(horizontal = Space.edge, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(count * Laps, key = { it }) { i ->
            val f = filters[i % count]
            GlassPill(f.title, onClick = { onSelect(f.title) }, lit = f.title == selected, modifier = Modifier.retained())
        }
    }
}

/** How tall the ribbon stands, its capsules and the room left around them. */
private val RibbonHeight = 58.dp

/** How many times the ribbon's list repeats: enough that no one reaches either end. */
private const val Laps = 2000

/** The ribbon waits this long after a touch, or a flick's end, before drifting on. */
private const val DriftPauseNanos = 1_600_000_000L
