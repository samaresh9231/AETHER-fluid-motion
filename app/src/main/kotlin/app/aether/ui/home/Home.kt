@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.aether.ui.home

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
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
import app.aether.ui.LocalBloomWave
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max
import kotlin.math.roundToInt

// Both bloom.mp4 (4.4 s) and bloom_loop.mp4 (4.38 s) share the same 720x1280 framing.
private const val VideoWidth = 720f
private const val VideoHeight = 1280f
private const val BloomFallbackDurationMs = 4_400L

// Hand-off from bloom.mp4 into bloom_loop.mp4.
private const val LoopPreloadAtMs = 2_400L
private const val LoopStartOffsetMs = 2_753L
private const val CrossfadeMs = 500

// App-wide wave window synced directly to bloom.mp4's playback position.
private const val WaveStartMs = 1_500L
private const val WavePeakMs = 2_600L
private const val WaveEndMs = 3_500L

// Permanent feathered red-maroon gradient extending past top (status bar) and bottom (ribbon/list).
private val FeatherDp = 120.dp

/** What Home has loaded past its first page, and the first page it continues ([anchor], its first section's name). */
private class HomeMore(val anchor: String?, val sections: List<FeedSection>, val next: PageToken?)

private fun sectionKey(section: FeedSection): String = "s:${section.title}:${section.items.firstOrNull()?.title}"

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

    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // playedOnce survives screen rotation (rememberSaveable) so rotation doesn't replay bloom.mp4.
    // Fresh launch or swipe-away starts with playedOnce = false (reopenTick = 0 -> plays).
    // Returning from Home/Recents fires ON_STOP (without isChangingConfigurations) -> ON_START
    // increments reopenTick so bloom.mp4 and the single app-wide wave replay together.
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

    // Plain black everywhere outside the video section's permanent feathered gradient.
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(bottom = 0.dp),
        ) {
            item(key = "masthead") {
                Masthead(
                    reopenTick = reopenTick,
                    onIntroStarted = { playedOnce = true },
                    modifier = Modifier.separate().zIndex(-1f),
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun createMutedRawPlayer(context: Context, rawRes: Int, repeat: Boolean, startAtMs: Long = 0L): ExoPlayer =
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
        if (startAtMs > 0L) seekTo(startAtMs)
        prepare()
    }

/**
 * Generates a small dithered vertical gradient strip once: #881119 (~25% opacity) fading through
 * #2C0A0E to #000000 at both top and bottom feathered edges. Zero shaders, blur, or animation.
 */
private fun buildFeatheredGradientStrip(height: Int = 256): ImageBitmap {
    val width = 4
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        val v = y.toFloat() / (height - 1).coerceAtLeast(1)
        val strength = when {
            v < 0.20f -> smooth01(v / 0.20f)
            v <= 0.66f -> 1f
            else -> 1f - smooth01((v - 0.66f) / 0.34f)
        }
        val rBase = if (strength < 0.45f) {
            lerpF(0f, 0x2C.toFloat(), strength / 0.45f)
        } else {
            lerpF(0x2C.toFloat(), 0x88 * 0.25f + 0x2C * 0.75f, (strength - 0.45f) / 0.55f)
        }
        val gBase = if (strength < 0.45f) {
            lerpF(0f, 0x0A.toFloat(), strength / 0.45f)
        } else {
            lerpF(0x0A.toFloat(), 0x11 * 0.25f + 0x0A * 0.75f, (strength - 0.45f) / 0.55f)
        }
        val bBase = if (strength < 0.45f) {
            lerpF(0f, 0x0E.toFloat(), strength / 0.45f)
        } else {
            lerpF(0x0E.toFloat(), 0x19 * 0.25f + 0x0E * 0.75f, (strength - 0.45f) / 0.55f)
        }
        val alpha = (strength * 255f).roundToInt().coerceIn(0, 255)
        for (x in 0 until width) {
            val hash = (((x * 374761393) + (y * 668265263)) xor ((y * 1274126177))) and 0xFF
            val dither = (hash / 255f - 0.5f) * 1.4f
            val r = (rBase + dither).roundToInt().coerceIn(0, 255)
            val g = (gBase + dither).roundToInt().coerceIn(0, 255)
            val b = (bBase + dither).roundToInt().coerceIn(0, 255)
            pixels[y * width + x] = (alpha shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun smooth01(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

/**
 * The front page's masthead:
 * - On fresh launch or return after ON_STOP (driven by [reopenTick]): plays bloom.mp4 once,
 *   preloads bloom_loop.mp4 seeked to 2.75 s before bloom ends, crossfades smoothly over 500 ms
 *   starting 500 ms before the end with no black frame or position jump, then releases bloomPlayer
 *   so only bloom_loop.mp4 stays alive looping from 0 s forever.
 * - Keeps the same crop, scale, and position for both 720x1280 clips (aligned flower centers).
 * - Syncs one app-wide soft red wave (`LocalBloomWave`) to bloom.mp4's position (1.5 s -> 3.5 s).
 * - Keeps a permanent, static, dithered red-maroon gradient feathered 120 dp past top & bottom.
 * - With Reduce Motion on, shows the last-frame WebP still only, with no players and no wave.
 */
@Composable
private fun Masthead(
    reopenTick: Int,
    onIntroStarted: () -> Unit,
    modifier: Modifier = Modifier,
    onScreen: () -> Boolean,
) {
    val reduce = LocalReduceMotion.current
    val context = LocalContext.current
    val roomsHidden = LocalRoomsHidden.current
    val bloomWave = LocalBloomWave.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed by lifecycle.currentStateFlow.collectAsStateWithLifecycle()

    // Only decoded and used when Reduce Motion is enabled.
    val reduceFrame by produceState<ImageBitmap?>(null, reduce, context) {
        if (!reduce) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.bloom_last_frame)?.asImageBitmap()
            }.getOrNull()
        }
    }

    // Build the small static feathered gradient strip once off the main thread.
    val featherStrip by produceState<ImageBitmap?>(null) {
        value = withContext(Dispatchers.Default) { buildFeatheredGradientStrip() }
    }

    var bloomPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var loopPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var showBloom by remember { mutableStateOf(false) }
    var showLoop by remember { mutableStateOf(false) }
    val bloomAlpha = remember { Animatable(0f) }
    val loopAlpha = remember { Animatable(0f) }

    val shouldPlay = !reduce && onScreen() && !roomsHidden() && resumed.isAtLeast(Lifecycle.State.RESUMED)

    // Keep whichever player(s) are alive strictly paused when off screen, covered, or backgrounded.
    DisposableEffect(bloomPlayer, loopPlayer, lifecycle, reduce) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                    val active = !reduce && onScreen() && !roomsHidden()
                    bloomPlayer?.playWhenReady = active && showBloom
                    loopPlayer?.playWhenReady = active && showLoop
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    bloomPlayer?.playWhenReady = false
                    loopPlayer?.playWhenReady = false
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    // Ensure players are always released when Masthead leaves composition.
    DisposableEffect(Unit) {
        onDispose {
            bloomPlayer?.release()
            loopPlayer?.release()
            bloomPlayer = null
            loopPlayer = null
        }
    }

    // React immediately when scrolling off screen or when Now Playing opens/closes.
    LaunchedEffect(bloomPlayer, loopPlayer, shouldPlay, showBloom, showLoop) {
        bloomPlayer?.playWhenReady = shouldPlay && showBloom
        loopPlayer?.playWhenReady = shouldPlay && showLoop
    }

    // Main playback coordinator:
    // - Reduce Motion: release any players, show still WebP only, no wave.
    // - Rotation (reopenTick < 0): skip bloom replay, keep only bloom_loop.mp4 playing.
    // - Fresh launch / reopen after ON_STOP: play bloom.mp4 once -> preload bloom_loop at 2.75 s
    //   -> 500 ms crossfade starting 500 ms before bloom ends -> release bloomPlayer.
    LaunchedEffect(reopenTick, reduce) {
        bloomPlayer?.release()
        bloomPlayer = null
        bloomWave?.active = false
        bloomWave?.alpha = 0f

        if (reduce) {
            loopPlayer?.release()
            loopPlayer = null
            showBloom = false
            showLoop = false
            bloomAlpha.snapTo(0f)
            loopAlpha.snapTo(0f)
            return@LaunchedEffect
        }

        if (reopenTick < 0) {
            // Rotation: jump straight to bloom_loop.mp4 without replaying bloom or wave.
            val loop = loopPlayer ?: createMutedRawPlayer(context, R.raw.bloom_loop, repeat = true, startAtMs = 0L).also {
                loopPlayer = it
            }
            showBloom = false
            showLoop = true
            bloomAlpha.snapTo(0f)
            loopAlpha.snapTo(1f)
            loop.playWhenReady = !reduce && onScreen() && !roomsHidden() && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            return@LaunchedEffect
        }

        // Fresh launch or reopen after ON_STOP: release any old loop player so only bloom runs initially.
        loopPlayer?.release()
        loopPlayer = null
        onIntroStarted()

        val bloom = createMutedRawPlayer(context, R.raw.bloom, repeat = false, startAtMs = 0L)
        var bloomEnded = false
        var bloomFirstFrame = false
        val bloomListener = object : Player.Listener {
            override fun onRenderedFirstFrame() { bloomFirstFrame = true }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) bloomEnded = true
            }
        }
        bloom.addListener(bloomListener)
        bloomPlayer = bloom
        showBloom = true
        showLoop = false
        bloomAlpha.snapTo(1f)
        loopAlpha.snapTo(0f)
        bloom.playWhenReady = !reduce && onScreen() && !roomsHidden() && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

        // Wait briefly for bloom's first frame (max 450 ms) so there's no flash.
        withTimeoutOrNull(450L) { snapshotFlow { bloomFirstFrame }.first { it } }

        var preloadedLoop: ExoPlayer? = null
        var loopFirstFrame = false
        var loopListener: Player.Listener? = null
        var waveDone = false
        val startedAtMs = SystemClock.elapsedRealtime()

        while (!bloomEnded) {
            val pos = bloom.currentPosition.coerceAtLeast(0L)
            val dur = bloom.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: BloomFallbackDurationMs

            // Drive the single app-wide wave strictly in draw phase (1.5 s -> 2.6 s peak -> 3.5 s).
            if (bloomWave != null && !waveDone) {
                when {
                    pos < WaveStartMs -> {
                        if (bloomWave.active) {
                            bloomWave.active = false
                            bloomWave.alpha = 0f
                        }
                    }
                    pos in WaveStartMs..WaveEndMs -> {
                        val t = (pos - WaveStartMs).toFloat() / (WaveEndMs - WaveStartMs).toFloat()
                        val peakT = (WavePeakMs - WaveStartMs).toFloat() / (WaveEndMs - WaveStartMs).toFloat()
                        val alpha = if (t < peakT) {
                            smooth01(t / peakT)
                        } else {
                            1f - smooth01((t - peakT) / (1f - peakT))
                        }
                        val eased = 1f - (1f - t) * (1f - t)
                        bloomWave.active = true
                        bloomWave.scale = 0.18f + 2.95f * eased
                        bloomWave.alpha = alpha * 0.62f
                    }
                    else -> {
                        bloomWave.active = false
                        bloomWave.alpha = 0f
                        waveDone = true
                    }
                }
            }

            // Preload bloom_loop.mp4 seeked to 2.75 s before bloom ends.
            if (preloadedLoop == null && pos >= LoopPreloadAtMs) {
                val loop = createMutedRawPlayer(context, R.raw.bloom_loop, repeat = true, startAtMs = LoopStartOffsetMs)
                val listener = object : Player.Listener {
                    override fun onRenderedFirstFrame() { loopFirstFrame = true }
                }
                loop.addListener(listener)
                preloadedLoop = loop
                loopListener = listener
                loopPlayer = loop
                // Pause right after preparing so it holds its exact 2.75 s frame until crossfade begins.
                loop.playWhenReady = false
            }

            // Begin 500 ms crossfade 500 ms before bloom ends.
            val triggerAt = (dur - CrossfadeMs).coerceAtLeast(100L)
            if (pos >= triggerAt) break
            if (SystemClock.elapsedRealtime() - startedAtMs > BloomFallbackDurationMs + 2_500L && bloom.playbackState == Player.STATE_ENDED) break
            delay(16L)
        }

        // Ensure wave is gone once intro reaches the crossfade tail.
        if (bloomWave != null) {
            bloomWave.active = false
            bloomWave.alpha = 0f
        }

        // Ensure bloom_loop player exists even if bloom ended early.
        val loop = preloadedLoop ?: createMutedRawPlayer(context, R.raw.bloom_loop, repeat = true, startAtMs = LoopStartOffsetMs).also {
            val listener = object : Player.Listener {
                override fun onRenderedFirstFrame() { loopFirstFrame = true }
            }
            it.addListener(listener)
            loopListener = listener
            loopPlayer = it
        }

        showLoop = true
        loop.playWhenReady = !reduce && onScreen() && !roomsHidden() && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        // Wait briefly for loop's first rendered frame so there is no black flash during crossfade.
        if (!loopFirstFrame) {
            withTimeoutOrNull(450L) { snapshotFlow { loopFirstFrame }.first { it } }
        }

        // 500 ms crossfade from bloom.mp4 into bloom_loop.mp4 (starting at 2.75 s).
        launch {
            loopAlpha.animateTo(1f, tween(CrossfadeMs, easing = FastOutSlowInEasing))
        }
        bloomAlpha.animateTo(0f, tween(CrossfadeMs, easing = LinearEasing))

        // Release bloom player immediately after crossfade so only one player remains active.
        showBloom = false
        bloom.removeListener(bloomListener)
        bloom.release()
        if (bloomPlayer === bloom) bloomPlayer = null
        loopListener?.let { loop.removeListener(it) }
    }

    val window = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val foot = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding() + DockHeight + RibbonHeight + 12.dp
    val density = LocalDensity.current
    val featherPx = with(density) { FeatherDp.roundToPx() }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height((window - foot).coerceIn(480.dp, 760.dp))
            .onGloballyPositioned { coords ->
                if (bloomWave != null) {
                    val pos = coords.positionInRoot()
                    val w = coords.size.width.toFloat()
                    val h = coords.size.height.toFloat()
                    // Glowing heart of the flower in both bloom & bloom_loop (~0.517, 0.479).
                    bloomWave.center = Offset(pos.x + w * 0.517f, pos.y + h * 0.479f)
                }
            },
    ) {
        val boxW = maxWidth
        val boxH = maxHeight
        val scale = max(boxW.value / VideoWidth, boxH.value / VideoHeight)

        // Permanent static red-maroon feathered gradient extending 120 dp past top & bottom.
        // Drawn once from a small dithered bitmap: scrolls with Masthead, never blocks touches,
        // and sits behind the ribbon and first list section (zIndex -1f on Masthead item).
        featherStrip?.let { strip ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val extraHeight = (constraints.maxHeight + featherPx * 2).coerceAtLeast(1)
                        val placeable = measurable.measure(constraints.copy(minHeight = extraHeight, maxHeight = extraHeight))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.placeRelative(0, -featherPx)
                        }
                    }
                    .drawBehind {
                        drawImage(
                            image = strip,
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                        )
                    },
            )
        }

        // Clipped video/still stage with identical crop, scale, and position for both clips.
        Box(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
            if (reduce) {
                reduceFrame?.let { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                // 1) bloom_loop.mp4 underneath (fades in during the 500 ms crossfade).
                val lp = loopPlayer
                if (showLoop && lp != null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = loopAlpha.value },
                        contentAlignment = Alignment.Center,
                    ) {
                        AndroidView(
                            factory = { c -> TextureView(c).also { lp.setVideoTextureView(it) } },
                            modifier = Modifier.requiredSize((VideoWidth * scale).dp, (VideoHeight * scale).dp),
                        )
                    }
                }

                // 2) bloom.mp4 on top (plays once, fades out over 500 ms, then released).
                val bp = bloomPlayer
                if (showBloom && bp != null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = bloomAlpha.value },
                        contentAlignment = Alignment.Center,
                    ) {
                        AndroidView(
                            factory = { c -> TextureView(c).also { bp.setVideoTextureView(it) } },
                            modifier = Modifier.requiredSize((VideoWidth * scale).dp, (VideoHeight * scale).dp),
                        )
                    }
                }
            }

            // Soft edge vignette fading cleanly to black at the bottom so "Listen" & byline pop.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.24f),
                            0.28f to Color.Transparent,
                            0.68f to Color.Black.copy(alpha = 0.40f),
                            0.90f to Color.Black.copy(alpha = 0.78f),
                            1f to Color.Black,
                        ),
                    ),
            )
        }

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
