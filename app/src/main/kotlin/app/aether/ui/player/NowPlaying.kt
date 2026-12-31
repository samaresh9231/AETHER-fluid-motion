@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.aether.ui.player

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RuntimeShader
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aether.core.designsystem.art.ArtTreatment
import app.aether.core.designsystem.art.Pictures
import app.aether.core.designsystem.art.SoftArt
import app.aether.core.designsystem.art.TreatedArtwork
import app.aether.core.designsystem.component.ClockDial
import app.aether.core.designsystem.component.DragSheet
import app.aether.core.designsystem.component.DragState
import app.aether.core.designsystem.component.GlassCircle
import app.aether.core.designsystem.component.GlassPill
import app.aether.core.designsystem.component.Glyph
import app.aether.core.designsystem.component.Grabber
import app.aether.core.designsystem.component.GridDots
import app.aether.core.designsystem.component.Icon
import app.aether.core.designsystem.component.IconAction
import app.aether.core.designsystem.component.LocalHaptics
import app.aether.core.designsystem.component.Pull
import app.aether.core.designsystem.component.Strapline
import app.aether.core.designsystem.component.TrackRow
import app.aether.core.designsystem.component.Txt
import app.aether.core.designsystem.component.clock
import app.aether.core.designsystem.component.dragsOpen
import app.aether.core.designsystem.component.litDrop
import app.aether.core.designsystem.component.quietClick
import app.aether.core.designsystem.component.rememberDragState
import app.aether.core.designsystem.component.rememberSheetScroll
import app.aether.core.designsystem.glass.GlassHost
import app.aether.core.designsystem.glass.LocalReduceMotion
import app.aether.core.designsystem.theme.Corners
import app.aether.core.designsystem.theme.FluidSpring
import app.aether.core.designsystem.theme.Ink
import app.aether.core.designsystem.theme.Motion
import app.aether.core.designsystem.theme.Sans
import app.aether.core.designsystem.theme.Space
import app.aether.core.designsystem.theme.Type
import app.aether.core.designsystem.theme.retained
import app.aether.core.model.HeardFormat
import app.aether.core.model.Lyrics
import app.aether.core.model.Outcome
import app.aether.core.model.PlaybackState
import app.aether.core.model.PlaybackStatus
import app.aether.core.model.RepeatMode
import app.aether.core.model.Track
import app.aether.core.model.songCount
import app.aether.player.LiveLevels
import app.aether.player.cast.CastController
import app.aether.ui.LocalActions
import app.aether.ui.PrintPx
import app.aether.ui.Route
import app.aether.ui.common.Load
import app.aether.ui.common.LocalContainer
import app.aether.ui.common.rememberLoad
import app.aether.ui.lyrics.LyricsStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Now Playing, drawn around the cover (the sketch): the way out in the top corner and where you
 * are in the queue beside it; the print; the song's name; one capsule holding every control but
 * the transport; and at the foot, a half dial whose red hand is the song's progress, with the
 * previous and next keys standing on it either side of the time. Everything a thumb needs is in
 * the lower half. It follows the finger: pull it down to leave, pull the capsule up for what's next.
 */
@Composable
fun NowPlaying(
    player: DragState,
    onClose: () -> Unit,
    menu: (@Composable () -> Unit)? = null,
    window: PlayerWindow? = null,
) {
    val container = LocalContainer.current
    val actions = LocalActions.current
    val haptics = LocalHaptics.current
    val state by container.playback.state.collectAsStateWithLifecycle()
    val track = state.current ?: return

    // Now Playing stays made while it's closed: building it was most of its first frame (~55 ms), and
    // letting it all go most of its last (~50 ms). What moves by itself in it rests while it's closed,
    // and what it fetches (a film, a video, the words) waits until the opening flight lands so the
    // 120Hz transition never stalls on frame 1.
    val shown by remember { derivedStateOf { player.visible } }
    val moving by remember { derivedStateOf { player.value < 0.999f } }
    var landed by remember { mutableStateOf(false) }
    LaunchedEffect(shown, moving) {
        if (!shown) landed = false
        else if (!moving) landed = true
    }

    // Closed, the dial holds where it was: the song's place moves four times a second, and Now Playing
    // stays in the picture while it's closed, so a dial following it would be drawn again unseen.
    val position = container.playback.position.collectAsStateWithLifecycle()
    val dialPosition = remember(position) { HeldWhile(position) { player.visible } }
    val treatmentIndex by container.settings.artwork.collectAsStateWithLifecycle()
    val treatment = ArtTreatment.Cycle[treatmentIndex.mod(ArtTreatment.Cycle.size)]
    // The words laid across the cover (its tattoo): the listener can have the cover alone.
    val coverWords by container.settings.coverWords.collectAsStateWithLifecycle()
    // The cover's light behind it, or black with the cover's faint glow, as it was.
    val coverLight by container.settings.coverLight.collectAsStateWithLifecycle()
    val queueSheet = rememberDragState()
    // Where the music plays: this phone, or a TV on its Wi-Fi (the cast key, beside the video's).
    val castSheet = rememberDragState()
    val cast by CastController.state.collectAsStateWithLifecycle()
    val lyricsPane = rememberDragState(give = Pull.Give, flick = Pull.Flick)
    val songVideo by container.settings.songVideo.collectAsStateWithLifecycle()
    val films = remember { mutableStateListOf(FilmSlot(track)) }
    // One key, kept: on, a song has its cover and then the cover's film, and a music video plays as
    // itself (its cover's film only if the video can't be had); off, just the cover.
    val videos = remember { mutableStateListOf(VideoSlot(track)) }
    val morph = remember { CoverMorphState() }
    LaunchedEffect(track.id, morph.carrying) {
        // A change of song under Automix's dots: its film comes once they've landed.
        if (morph.carrying) return@LaunchedEffect
        if (films.lastOrNull()?.track?.id != track.id) {
            films.lastOrNull()?.leaving = true
            films += FilmSlot(track)
        }
        if (videos.lastOrNull()?.track?.id != track.id) {
            videos.lastOrNull()?.leaving = true
            videos += VideoSlot(track)
        }
    }
    val artAllowed by container.settings.artistArt.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val liked by container.library.isLiked(track.id).collectAsStateWithLifecycle(false)
    // Dynamic 3-tone smoke palette extracted directly from the playing track's cover artwork.
    // Exposed as draw-phase State<Color> holders so color transitions never recompose NowPlaying.
    val smokePalette = rememberCoverSmokePalette(track)
    // The same colours, richer, for the dial's smoke, glyph lighting, marks and glass.
    val dialColours = remember(smokePalette) {
        AnimatedSmokePalette(
            derivedStateOf { richColour(smokePalette.primary, 0.84f) },
            derivedStateOf { richColour(smokePalette.secondary, 0.84f) },
            derivedStateOf { richColour(smokePalette.highlight, 0.58f) },
        )
    }
    // Marvel Ten Rings song-change VFX: single draw-phase timeline driving background, thumbnail,
    // and foreground 3D rings in lockstep with zero per-frame recompositions.
    val reduceMotion = LocalReduceMotion.current
    var tenRingsTrigger by remember { mutableIntStateOf(0) }
    var tenRingsActive by remember { mutableStateOf(false) }
    var tenRingsDirection by remember { mutableIntStateOf(1) }
    val tenRingsProgress = remember { mutableFloatStateOf(0f) }
    var lastRingTrackId by remember { mutableStateOf(track.id.value) }
    var lastRingIndex by remember { mutableIntStateOf(state.index) }
    LaunchedEffect(track.id.value) {
        if (lastRingTrackId != track.id.value) {
            tenRingsDirection = if (state.index < lastRingIndex) -1 else 1
            lastRingTrackId = track.id.value
            lastRingIndex = state.index
            if (shown && !morph.carrying && !reduceMotion) {
                tenRingsTrigger++
                tenRingsActive = true
            }
        }
    }
    LaunchedEffect(tenRingsTrigger) {
        if (tenRingsTrigger == 0) return@LaunchedEffect
        tenRingsProgress.floatValue = 0f
        var impactFired = false
        val startNs = withFrameNanos { it }
        while (true) {
            val nowNs = withFrameNanos { it }
            val elapsedSec = (nowNs - startNs) / 1_000_000_000f
            val p = (elapsedSec / TenRingsDurationSec).coerceIn(0f, 1f)
            tenRingsProgress.floatValue = p
            if (!impactFired && p >= TenRingsImpactT) {
                impactFired = true
                haptics.strong()
            }
            if (p >= 1f) break
        }
        tenRingsProgress.floatValue = 0f
        tenRingsActive = false
    }
    // A video plays without lyrics: its sound runs to its own clock (an intro, a scene, a longer cut),
    // so words timed to the song drift from it, and a video's title finds other songs' words. Nothing
    // is asked for one; the key says so, and the words close if one comes on.
    val playingVideo = track.isVideo
    val lyrics = rememberLyrics(track, fetch = landed && !playingVideo)
    LaunchedEffect(playingVideo) { if (playingVideo && lyricsPane.visible) lyricsPane.hide() }
    // Closed, it comes back as it always has: no words and no Up next left open under it.
    LaunchedEffect(shown) {
        if (!shown) {
            lyricsPane.dismiss()
            queueSheet.dismiss()
            castSheet.dismiss()
        }
    }
    val insets = WindowInsets.systemBarsIgnoringVisibility.asPaddingValues()
    // Automix: where it will mix (on the dial), and its change of song (on the cover).
    val automixWindow = container.playback.automixWindow.collectAsStateWithLifecycle()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val top = insets.calculateTopPadding()
        val bottom = insets.calculateBottomPadding()
        val stage = remember(maxWidth, maxHeight, top, bottom) { Stage(maxWidth, maxHeight, top, bottom) }
        val screen = with(LocalDensity.current) { maxHeight.toPx() }
        SideEffect { lyricsPane.travelPx = screen }
        // While the words' page follows the song, a pull down anywhere on it takes the lyrics away;
        // once it's been turned by hand, the page is read back first.
        val lyricsFollowing = remember { mutableStateOf(true) }
        val lyricsScroll = rememberSheetScroll(lyricsPane, pullsFirst = { lyricsFollowing.value })
        BackHandler(enabled = lyricsPane.visible) { lyricsPane.hide() }
        // Under a sheet or the lyrics, the print stops its grain (it's hidden, and every grain frame
        // would have every piece of glass over it drawn again); under the lyrics, which cover the
        // screen, Now Playing isn't drawn at all.
        var scrubbing by remember { mutableStateOf(false) }
        val lyricsUp by remember { derivedStateOf { lyricsPane.value >= 0.999f } }
        // While it's being pulled too: the print's grain would have all its glass drawn again under the finger.
        val still = queueSheet.visible || castSheet.visible || lyricsPane.visible || menu != null || scrubbing || moving
        val hidden = { lyricsPane.value >= 0.999f && !lyricsPane.holding }
        // Growing out of the mini player ([window]): the window opens and shows what's in it, everything
        // standing where it stands at rest ([Growth]). Read while drawing, so nothing is composed again.
        val grown: (part: (Float) -> Float) -> Float = { part -> if (window == null) 1f else part(player.value) }
        val density = LocalDensity.current
        val printDrawing = rememberGraphicsLayer()
        val printFlying = { window != null && abs(player.value - 1f) > 0.0005f }
        // The cover as itself is square and whole; a print is 4:5.
        val printSpot = if (treatment == ArtTreatment.Original) stage.cover else stage.print
        GlassHost(
            Modifier.fillMaxSize(),
            // Its own black is drawn below (it fades in as the window grows): the plane itself is clear.
            ground = Color.Transparent,
            hideContent = hidden,
            content = {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = grown(Growth::ground) }.background(Color.Black))
                // The cover's light, far behind everything: BitChord's mesh of its colours (Apple Music's
                // backdrop) across the top, orbiting while the song plays, going out round the dial in the
                // film's own rings.
                // A song's film is the cover's light itself, in the same rings: the light gives way to it as
                // it comes up, and isn't drawn at all under one that's fully up.
                val filmCover = {
                    if (treatment != ArtTreatment.Original) 0f else {
                        val videoUp = (videos.maxOfOrNull { it.up.value } ?: 0f).coerceIn(0f, 1f)
                        val filmUp = films.maxOfOrNull { film ->
                            val video = videos.lastOrNull { it.track.id == film.track.id }
                            if (!film.track.isVideo || video?.failed == true) film.up.value else 0f
                        } ?: 0f
                        (filmUp * (1f - videoUp) * morph.veil.floatValue * grown(Growth::film)).coerceIn(0f, 1f)
                    }
                }
                if (coverLight) AmbientLight(
                    track.artwork,
                    fade = stage.filmFade,
                    frame = stage.filmFoot,
                    upcoming = state.queue.getOrNull(state.index + 1)?.artwork,
                    running = shown && state.isPlaying && !still && !lyricsUp,
                    // Under a music video the video is the motion: the light holds still, and the screen is
                    // drawn only as the video's frames come (measured: the video at its full rate, the
                    // light costing what no light would).
                    rests = { filmCover() >= 0.999f || videos.any { it.up.value > 0.002f } },
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = grown(Growth::ground) * (1f - filmCover()) },
                ) else {
                    // Black, as it was: a few dozen pixels of the cover, blurred once and cached, stretched
                    // over the screen, and gone to black down it.
                    SoftArt(track.artwork, Modifier.fillMaxSize().graphicsLayer { alpha = 0.34f * grown(Growth::ground) }, px = 32)
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = grown(Growth::ground) }
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.2f),
                                    0.5f to Color.Black.copy(alpha = 0.6f),
                                    1f to Color.Black,
                                ),
                            ),
                    )
                }
                // The cover as it is can move; a print of it stays a print. A music video plays as
                // itself instead, and only gives way to its film if it can't play.
                if (treatment == ArtTreatment.Original) films.toList().forEach { film ->
                    val video = videos.lastOrNull { it.track.id == film.track.id }
                    if (!film.track.isVideo || video?.failed == true) key(film) {
                        SongFilm(
                            film,
                            playing = state.isPlaying && !still && !lyricsUp && !morph.carrying,
                            ready = landed,
                            onGone = { films.remove(film) },
                            fade = stage.filmFade,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(stage.filmFoot)
                                .graphicsLayer {
                                    alpha = (1f - (videos.maxOfOrNull { it.up.value } ?: 0f).coerceIn(0f, 1f)) *
                                        morph.veil.floatValue * grown(Growth::film)
                                },
                        )
                    }
                }
                // A video, as itself, where the print stands: under a sheet or the lyrics it holds its picture.
                videos.toList().forEach { slot ->
                    key(slot) {
                        MusicVideo(
                            slot,
                            playing = state.isPlaying && !lyricsUp && !queueSheet.visible && shown,
                            allowed = landed,
                            onGone = { videos.remove(slot) },
                            onFailed = { actions.keep.note("This video won't play here, so its cover stays") },
                            modifier = Modifier.at(stage.screen).graphicsLayer { alpha = grown(Growth::film) },
                        )
                    }
                }
                // Cover-colored volumetric aurora with organic curling wisps rising strictly from the played arc of the dial.
                // Fades out during song change so it never clashes with the Ten Rings transition, then returns smoothly.
                val auroraShow = remember { Animatable(1f) }
                var auroraSong by remember { mutableStateOf(track.id.value) }
                LaunchedEffect(track.id.value) {
                    if (auroraSong != track.id.value) {
                        auroraSong = track.id.value
                        auroraShow.snapTo(0f)
                    }
                    if (auroraShow.value < 1f) {
                        kotlinx.coroutines.delay(2200)
                        auroraShow.animateTo(1f, tween(700))
                    }
                }
                if (shown && !lyricsUp) {
                    DialAuroraBackdrop(
                        position = dialPosition,
                        durationMs = state.durationMs,
                        dialRadius = stage.dialRadius,
                        dialPivotY = stage.dialPivotY,
                        palette = dialColours,
                        running = state.isPlaying && !still,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = grown(Growth::ground) * auroraShow.value },
                    )
                }
                // Reactive atmospheric background surge + inward/outward particle field during Ten Rings VFX.
                if (shown && !lyricsUp && tenRingsActive && !reduceMotion) {
                    TenRingsBackgroundReaction(
                        progress = { tenRingsProgress.floatValue },
                        direction = tenRingsDirection,
                        centerX = printSpot.x + printSpot.w / 2,
                        centerY = printSpot.y + printSpot.h / 2,
                        palette = dialColours,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = grown(Growth::ground) },
                    )
                }
                // Smoke behind the cover: woken only by the heaviest bass, then curling round it in real time.
                if (shown && !lyricsUp) {
                    CoverBassSmoke(
                        spot = printSpot,
                        palette = dialColours,
                        running = state.isPlaying && !still,
                        now = { if (state.bitPerfect || cast.casting) null else container.playback.positionNow() },
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            // Gone under a film or video, and while the Ten Rings have the stage.
                            val cover = maxOf(
                                films.maxOfOrNull { it.up.value } ?: 0f,
                                videos.maxOfOrNull { it.up.value } ?: 0f,
                            ).coerceIn(0f, 1f)
                            alpha = grown(Growth::ground) * (1f - cover) * auroraShow.value
                        },
                    )
                }
                Column(
                    Modifier.at(stage.heading).bloom(window, player),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top,
                ) {
                    Txt("Now playing", Type.Label, upper = true, modifier = Modifier.padding(top = 18.dp))
                    // On a TV, where it's playing says more than its place in the queue.
                    val on = cast.connectedName
                    if (on != null) Txt("On $on", Type.Meta, color = Ink.Grey, maxLines = 1)
                    else if (state.queue.size > 1) Txt("${state.index + 1} of ${state.queue.size}", Type.Meta, color = Ink.Grey)
                }
                Print(
                    track = track,
                    grain = !still,
                    filmUp = {
                        val film = if (treatment == ArtTreatment.Original) {
                            films.filter { f -> !f.track.isVideo || videos.any { it.track.id == f.track.id && it.failed } }
                                .maxOfOrNull { it.up.value } ?: 0f
                        } else 0f
                        val up = maxOf(film, videos.maxOfOrNull { it.up.value } ?: 0f)
                        // In flight the print is itself, whatever plays over it at rest: it gives way to the song's
                        // film or video over the last of the way in, as they come up ([Growth.film]), and comes
                        // back from under them over the first of the way out. Skipping player.value when no film/video
                        // is up avoids invalidating the recorded Print texture during flight.
                        if (up <= 0.0005f) 0f else if (window != null) up * Growth.film(player.value) else up
                    },
                    index = state.index,
                    treatment = treatment,
                    microtype = if (coverWords) microtype(track, state, lyrics) else emptyList(),
                    onSwipe = { dir -> haptics.strong(); if (dir > 0) actions.playback.previous() else actions.playback.next() },
                    onDoubleTap = {
                        haptics.strong()
                        if (!liked) scope.launch { container.library.setLiked(track, true) }
                    },
                    tint = { smokePalette.highlight },
                    veil = { morph.veil.floatValue },
                    instant = { morph.carrying },
                    modifier = Modifier
                        .at(printSpot)
                        .onPlaced { actions.keep.cover = it }
                        // Recorded into its GraphicsLayer only when Print's own content changes—never
                        // re-recorded per flight frame. The sibling Spacer below draws it at rest;
                        // FlyingPrint draws the exact same texture in flight.
                        .then(
                            if (window != null) Modifier.drawWithContent {
                                printDrawing.record { this@drawWithContent.drawContent() }
                            } else Modifier.tenRingsCoverReaction(
                                progress = { tenRingsProgress.floatValue },
                                direction = tenRingsDirection,
                                palette = dialColours,
                            ),
                        ),
                )
                if (window != null) {
                    Spacer(
                        Modifier
                            .at(printSpot)
                            .tenRingsCoverReaction(
                                progress = { tenRingsProgress.floatValue },
                                direction = tenRingsDirection,
                                palette = dialColours,
                            )
                            .drawBehind {
                                if (!printFlying()) drawLayer(printDrawing)
                            },
                    )
                }
                // Only once Now Playing has landed: its dots are made ahead and follow the music frame by frame.
                if (landed) CoverMorph(
                    blends = container.playback.automixBlend,
                    planned = container.playback.automixPlanned,
                    queue = state.queue,
                    currentId = track.id.value,
                    treatment = treatment,
                    state = morph,
                    modifier = Modifier.at(printSpot).graphicsLayer { alpha = grown(Growth::landed) },
                )
                Song(
                    track = track,
                    state = state,
                    moving = landed,
                    onArtist = { track.artists.firstOrNull { it.id != null }?.id?.let { actions.go(Route.Artist(it)) } },
                    onAlbum = { track.album?.id?.let { actions.go(Route.Album(it)) } },
                    tint = { smokePalette.highlight },
                    modifier = Modifier.at(stage.song).bloom(window, player),
                )
            },
            overlay = {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (hidden()) 0f else 1f }) {
                    // Its top, where it stands: it comes in once the island has room for it.
                    Box(Modifier.fillMaxSize().bloom(window, player)) {
                        // The grabber: Now Playing is pulled down to go, or touched here.
                        Grabber(player, Modifier.at(stage.grabber), touchHeight = stage.grabber.h)
                        // It takes the place of the room's back key, whose arrow turned to point down as this
                        // rose: it shows as it arrives, and leaves the same way.
                        // The keys stand over black, where live glass would have nothing to bend: they're the
                        // same glass drawn as on a page (its surface, its lit rim, the lens's edge), and cost
                        // nothing on each frame the screen draws.
                        GlassCircle(
                            Glyph.Down,
                            "Close",
                            onClose,
                            Modifier
                                .at(stage.close)
                                .tactilePress(pressedScale = 0.80f, glowColor = { smokePalette.highlight })
                                .graphicsLayer { if (window == null) alpha = ((player.value - 0.86f) / 0.14f).coerceIn(0f, 1f) },
                            backdrop = null,
                        )
                        // One key for the moving picture, kept: a song's film, or a music video itself.
                        run {
                            // A music video needs nothing else, nor does a cover from the community's index; Apple's
                            // films need the art from Apple's pages, and are said to when it's off.
                            GlassCircle(
                                Glyph.Video,
                                if (songVideo) "Video on" else "Video off",
                                {
                                    haptics.tick()
                                    container.settings.setSongVideo(!songVideo)
                                    if (!songVideo && !track.isVideo && !artAllowed) {
                                        actions.keep.note("Apple Music's films need Artist and album art in Settings")
                                    }
                                },
                                Modifier
                                    .at(stage.film)
                                    .tactilePress(pressedScale = 0.80f, glowColor = { smokePalette.highlight })
                                    .graphicsLayer { if (window == null) alpha = ((player.value - 0.86f) / 0.14f).coerceIn(0f, 1f) },
                                lit = songVideo,
                                backdrop = null,
                            )
                        }
                        // Cast: beside the video's key, lit while a TV plays (where Google Cast is on this phone at all).
                        if (cast.supported) GlassCircle(
                            Glyph.Cast,
                            cast.connectedName?.let { "Playing on $it" } ?: "Play on a TV",
                            {
                                haptics.tick()
                                castSheet.show()
                            },
                            Modifier
                                .at(stage.cast)
                                .tactilePress(pressedScale = 0.80f, glowColor = { smokePalette.highlight })
                                .graphicsLayer { if (window == null) alpha = ((player.value - 0.86f) / 0.14f).coerceIn(0f, 1f) },
                            lit = cast.casting,
                            backdrop = null,
                        )
                    }
                    // Its foot (the dial, the ring and the keys either side), where it stands, the same way.
                    Box(Modifier.fillMaxSize().bloom(window, player)) {
                        // Glass face and metal rim under the marks.
                        DialFace(
                            palette = dialColours,
                            dialRadius = stage.dialRadius,
                            dialPivotY = stage.dialPivotY,
                            modifier = Modifier.fillMaxSize(),
                        )
                        ClockDial(
                            position = dialPosition,
                            durationMs = state.durationMs,
                            playing = state.isPlaying,
                            onSeek = { actions.playback.seekTo(it) },
                            onScrubbing = { scrubbing = it },
                            running = !lyricsUp && shown,
                            window = { automixWindow.value?.let { it.start to it.end } },
                            modifier = Modifier.at(stage.dial),
                        )
                        // The music itself, rippling out from the hand between the marks and the keys.
                        LivingDial(
                            position = dialPosition,
                            durationMs = state.durationMs,
                            dialRadius = stage.dialRadius,
                            dialPivotY = stage.dialPivotY,
                            palette = dialColours,
                            running = shown && state.isPlaying && !still && !lyricsUp,
                            // Bit-perfect goes round the meter, and a TV plays elsewhere: nothing to read.
                            now = { if (state.bitPerfect || cast.casting) null else container.playback.positionNow() },
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Over the dial, so its keys always take the touch where the two meet.
                        RingControls(
                            stage = stage,
                            state = state,
                            liked = liked,
                            hasLyrics = !playingVideo && lyrics is Load.Ready && lyrics.value != null,
                            palette = smokePalette,
                            onLike = { scope.launch { container.library.setLiked(track, !liked) } },
                            onLyrics = { if (playingVideo) actions.keep.note("Videos play without lyrics") else lyricsPane.show() },
                            onQueue = { queueSheet.show() },
                            onMore = { actions.openMenu(track) },
                            pullUp = Modifier.dragsOpen(queueSheet),
                        )
                        GlassCircle(
                            Glyph.Previous,
                            "Previous",
                            { haptics.strong(); actions.playback.previous() },
                            Modifier
                                .at(stage.previous)
                                .tactilePress(pressedScale = 0.80f, nudgeX = (-3).dp, glowColor = { smokePalette.highlight }),
                            size = stage.key,
                            iconSize = 19.dp,
                            backdrop = null,
                        )
                        GlassCircle(
                            Glyph.Next,
                            "Next",
                            { haptics.strong(); actions.playback.next() },
                            Modifier
                                .at(stage.next)
                                .tactilePress(pressedScale = 0.80f, nudgeX = 3.dp, glowColor = { smokePalette.highlight }),
                            size = stage.key,
                            iconSize = 19.dp,
                            backdrop = null,
                        )
                        // Precision bottom glyph LED lighting in the cover's colours,
                        // pulsing with the music's beat (clean LED glow, no bottom smoke).
                        BottomGlyphLighting(
                            playing = state.isPlaying || state.status == PlaybackStatus.BUFFERING || state.status == PlaybackStatus.LOADING,
                            bottomInset = bottom,
                            palette = dialColours,
                            active = shown && !lyricsUp,
                            now = { if (state.bitPerfect || cast.casting) null else container.playback.positionNow() },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (window != null) {
                        val place = remember(printSpot, density) {
                            with(density) {
                                Rect(
                                    printSpot.x.toPx(),
                                    printSpot.y.toPx(),
                                    (printSpot.x + printSpot.w).toPx(),
                                    (printSpot.y + printSpot.h).toPx(),
                                )
                            }
                        }
                        val corner = remember(density) { with(density) { PrintCorner.toPx() } }
                        // The print in flight, over everything it passes (the song's lines, the ring), as the
                        // flying thing always is; then the pill's own cover over it, for the first moment.
                        FlyingPrint(window, printDrawing, place, corner, Modifier.fillMaxSize())
                        PillCover(track, window, print = place, corner = corner, modifier = Modifier.fillMaxSize())
                    }
                    // Ten Rings VFX overlay: only composed while animating (0% idle GPU/CPU).
                    if (tenRingsActive && !reduceMotion) {
                        TenRingsTransitionOverlay(
                            progress = { tenRingsProgress.floatValue },
                            direction = tenRingsDirection,
                            centerX = printSpot.x + printSpot.w / 2,
                            centerY = printSpot.y + printSpot.h / 2,
                            palette = dialColours,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    DragSheet(queueSheet) { QueueSheet(state) }
                    DragSheet(castSheet, height = 460.dp) { CastPicker(castSheet) }
                    menu?.invoke()
                }
                // The words, full screen over everything; they follow the finger down to go.
                if (lyricsPane.visible) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { translationY = (1f - lyricsPane.value.coerceIn(0f, 1f)) * screen }
                            .nestedScroll(lyricsScroll)
                            .dragsOpen(lyricsPane),
                    ) { LyricsStage(track, lyricsPane, lyricsFollowing) }
                }
            },
        )
    }
}

/**
 * Classy, non-consuming tactile press animation: spring scale depression, optional directional
 * nudge (for previous/next), luminous radial press aura, and a delicate hairline ring on release.
 */
@Composable
private fun Modifier.tactilePress(
    pressedScale: Float = 0.84f,
    nudgeX: Dp = 0.dp,
    glowColor: () -> Color = { Ink.White },
    glowAlpha: Float = 0.38f,
    showRipple: Boolean = true,
): Modifier {
    val reduce = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val press = remember { Animatable(0f) }
    val ripple = remember { Animatable(0f) }

    return this
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                if (!reduce) {
                    scope.launch { press.animateTo(1f, Motion.snappy()) }
                }
                do {
                    val event = awaitPointerEvent()
                } while (event.changes.any { it.pressed })
                if (!reduce) {
                    scope.launch { press.animateTo(0f, Motion.bouncy()) }
                    if (showRipple) {
                        scope.launch {
                            ripple.snapTo(0.01f)
                            ripple.animateTo(1f, tween(420, easing = Motion.Editorial))
                            ripple.snapTo(0f)
                        }
                    }
                }
            }
        }
        .graphicsLayer {
            val p = press.value
            if (p > 0.0005f) {
                val s = 1f - (1f - pressedScale) * p
                scaleX = s
                scaleY = s
                if (nudgeX != 0.dp) {
                    translationX = nudgeX.toPx() * p
                }
            }
        }
        .drawWithContent {
            val r = ripple.value
            val p = press.value
            if (p > 0.005f || r > 0.005f) {
                val c = glowColor()
                val maxR = size.maxDimension * 0.72f
                if (p > 0.005f) {
                    val auraR = (maxR * (0.75f + 0.25f * p)).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                c.copy(alpha = glowAlpha * p),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = auraR,
                        ),
                        radius = auraR,
                        center = center,
                    )
                }
                if (r > 0.005f) {
                    val fade = (1f - r) * (1f - r)
                    val ringR = (size.minDimension * 0.40f + size.minDimension * 0.46f * r).coerceAtLeast(1f)
                    drawCircle(
                        color = c.copy(alpha = 0.65f * fade),
                        radius = ringR,
                        center = center,
                        style = Stroke(width = (1.35.dp.toPx() * (1f - 0.5f * r)).coerceAtLeast(0.5f)),
                    )
                }
            }
            drawContent()
        }
}

/** A place on the screen: its top-left corner and its size. */
private class Spot(val x: Dp, val y: Dp, val w: Dp, val h: Dp)

private fun Modifier.at(spot: Spot): Modifier = this.offset(spot.x, spot.y).size(spot.w, spot.h)

/**
 * Where everything on Now Playing sits, worked out once from the screen: both planes (what glass
 * refracts, and the glass) are laid out from it, so they always agree. From the foot up: the dial,
 * the capsule, the song; the print takes what's left, at 4:5.
 */
private class Stage(w: Dp, h: Dp, top: Dp, bottom: Dp) {
    private val edge = Space.edge
    val close = Spot(edge, top + 6.dp, 44.dp, 44.dp)
    val film = Spot(w - edge - 44.dp, top + 6.dp, 44.dp, 44.dp)

    /** The cast key, beside the video's. */
    val cast = Spot(w - edge - 44.dp - 10.dp - 44.dp, top + 6.dp, 44.dp, 44.dp)

    /** Centred between the keys either side: as far in on the left as the two keys reach on the right. */
    val heading = Spot(edge + 108.dp, top + 2.dp, w - (edge + 108.dp) * 2, 52.dp)
    val grabber = Spot(w / 2 - 36.dp, top + 2.dp, 72.dp, 16.dp)
    private val radius = minOf((w - edge * 2) / 2, h * 0.2f)
    val dialRadius: Dp get() = radius
    val dial = Spot(w / 2 - radius - 14.dp, h - bottom - radius - 20.dp, (radius + 14.dp) * 2, radius + 20.dp)
    private val pivotY = h - bottom - 6.dp
    val dialPivotY: Dp get() = pivotY
    val key = 52.dp
    val previous = Spot(w / 2 - radius * 0.47f - key / 2, pivotY - 36.dp - key / 2, key, key)
    val next = Spot(w / 2 + radius * 0.47f - key / 2, pivotY - 36.dp - key / 2, key, key)

    /** The housing round the dial: a band just outside its marks, as far round as the screen allows. */
    val ringInner = radius + 18.dp
    val ringOuter = radius + 66.dp

    /** Where the band starts above the horizontal, either side (radians): its ends stay 10 dp in from the screen's. */
    val ringReach = acos(((w / 2 - 10.dp) / ringOuter).coerceIn(0f, 0.97f)).coerceAtLeast(0.3f)

    /** The housing's box: the screen's width, from just above the band down to the dial's pivot. */
    val ring = Spot(0.dp, pivotY - ringOuter - 10.dp, w, ringOuter + 10.dp)
    val song = Spot(edge, ring.y + 10.dp - 8.dp - 96.dp, w - edge * 2, 96.dp)

    /** A song's film goes in rings round the dial's own centre: gone by the song's name, whole 200 dp further out. */
    private val filmGone = pivotY - song.y - 8.dp
    val filmFade = FilmFade(pivotY, filmGone, filmGone + 200.dp)

    /** Far enough down for the last of those rings, at the screen's edges where it falls lowest. */
    val filmFoot = pivotY - sqrt((filmGone.value * filmGone.value - (w.value / 2f) * (w.value / 2f)).coerceAtLeast(0f)).dp
    val print: Spot

    /** Where a video plays: the screen's full width across the print's place, the picture fitted inside it. */
    val screen: Spot

    /**
     * The cover shown as itself ([ArtTreatment.Original]): square, the whole of it, as wide as the print and
     * where the print's middle is. Only the prints (mono, halftone, letters, dots) are cut to 4:5.
     */
    val cover: Spot

    init {
        val areaTop = close.y + close.h + 16.dp
        val areaH = (song.y - 8.dp - areaTop).coerceAtLeast(120.dp)
        val pw = minOf(w - 60.dp, areaH * 0.8f)
        val ph = pw * 1.25f
        print = Spot((w - pw) / 2, areaTop + (areaH - ph) / 2, pw, ph)
        screen = Spot(0.dp, print.y, w, ph)
        cover = Spot(print.x, print.y + (ph - pw) / 2, pw, pw)
    }
}

/**
 * The song's name as every name in AETHER is set (the grotesk's capitals, as on Listen and in the
 * mini player), on one line; what qualifies it ("From GTA VI: Original Score", "feat. King
 * Princess") in the serif, small and grey, beneath; who made it (a way to them); and what the
 * decoder measured. A line too long for the screen drifts slowly sideways, fading at its edges.
 */
@Composable
private fun Song(
    track: Track,
    state: PlaybackState,
    moving: Boolean,
    onArtist: () -> Unit,
    onAlbum: () -> Unit,
    modifier: Modifier,
    tint: () -> Color = { Ink.White },
) {
    val (name, aside) = remember(track.title) { splitTitle(track.title) }
    // Playing from one of the listener's own sources, an exact copy: said beside what the decoder measured.
    val served by LocalContainer.current.sources.served.collectAsStateWithLifecycle()
    val from = served[track.id]?.takeIf { it.isNotBlank() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Drift(
            Modifier.then(
                if (track.album?.id != null) {
                    Modifier
                        .tactilePress(pressedScale = 0.96f, glowColor = tint, glowAlpha = 0.10f, showRipple = false)
                        .quietClick(onAlbum)
                } else {
                    Modifier
                },
            ),
            moving,
        ) {
            app.aether.core.designsystem.component.MarkedLine(name, track.explicit, SongTitle)
        }
        if (aside != null) {
            Spacer(Modifier.height(2.dp))
            Drift(moving = moving) { Txt(aside, Type.Meta, color = Ink.Grey, maxLines = 1) }
        }
        Spacer(Modifier.height(5.dp))
        Drift(
            Modifier
                .tactilePress(pressedScale = 0.96f, glowColor = tint, glowAlpha = 0.10f, showRipple = false)
                .quietClick(onArtist),
            moving,
        ) { Txt(track.artistLine, Type.Body, color = Ink.Grey, maxLines = 1) }
        Spacer(Modifier.height(7.dp))
        when (state.status) {
            // The loader's dots only while they can be seen: closed, it would draw for no one.
            PlaybackStatus.LOADING, PlaybackStatus.BUFFERING -> if (moving) GridDots(size = 12.dp, grid = 3) else Spacer(Modifier.size(12.dp))
            PlaybackStatus.ERROR -> Txt(state.error ?: "Couldn't play", Type.Meta, color = Ink.Grey, align = TextAlign.Center, maxLines = 1)
            else -> {
                val measured = quality(state.heard)
                val route = if (state.bitPerfect) "Bit-perfect to ${state.outputDevice ?: "USB DAC"}" else null
                val source = from?.let { "From $it" }
                listOfNotNull(measured, route, source)
                    .joinToString("   ·   ")
                    .takeIf { it.isNotEmpty() }
                    ?.let { Txt(it, Type.Label, color = if (state.bitPerfect) Ink.White else Ink.Dim, upper = true, maxLines = 1) }
            }
        }
    }
}

/** The song's name on Now Playing: the caption capitals, a size up. */
private val SongTitle = Type.TitleSmall.copy(fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = 0.06.em)

/**
 * A title's own name, and what qualifies it: trailing brackets ("(feat. ...)", "[From ...]",
 * "- Remastered 2011") become a line of their own. Nothing is dropped; a title that is only
 * brackets stays whole.
 */
internal fun splitTitle(title: String): Pair<String, String?> {
    var name = title.trim()
    val asides = ArrayList<String>()
    while (true) {
        val m = Regex("""\s[(\[]([^()\[\]]+)[)\]]\s*$""").find(name) ?: break
        val rest = name.substring(0, m.range.first).trim()
        if (rest.isEmpty()) break
        asides.add(0, m.groupValues[1].trim())
        name = rest
    }
    val dash = Regex("""\s+-\s+((?:\d{4}\s+)?(?:Remaster(?:ed)?|Live|Radio Edit|Acoustic|Mono|Stereo)[^-]*)$""", RegexOption.IGNORE_CASE).find(name)
    if (dash != null && dash.range.first > 0) {
        asides.add(0, dash.groupValues[1].trim())
        name = name.substring(0, dash.range.first).trim()
    }
    return name to asides.takeIf { it.isNotEmpty() }?.joinToString("  ·  ")
}

/**
 * One line that drifts sideways when it's too long to show, slowly, pausing at the start, and
 * fades at the edges as it goes; a line that fits sits still and centred. Still with reduced motion,
 * and while Now Playing is closed ([moving] false): a marquee asks for every frame.
 */
@Composable
private fun Drift(modifier: Modifier = Modifier, moving: Boolean = true, content: @Composable () -> Unit) {
    val reduce = LocalReduceMotion.current || !moving
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val fade = 18.dp.toPx().coerceAtMost(size.width / 4f)
                val stop = if (size.width > 0f) (fade / size.width).coerceIn(0.001f, 0.49f) else 0.001f
                val fadeBrush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    stop to Color.Black,
                    1f - stop to Color.Black,
                    1f to Color.Transparent,
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(fadeBrush, blendMode = BlendMode.DstIn)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            if (reduce) Modifier.padding(horizontal = 18.dp)
            else Modifier.padding(horizontal = 18.dp).basicMarquee(
                iterations = Int.MAX_VALUE,
                initialDelayMillis = 1600,
                repeatDelayMillis = 2600,
                spacing = MarqueeSpacing(56.dp),
                velocity = 28.dp,
            ),
        ) { content() }
    }
}

/** One key on the housing. */
private class RingKey(
    val glyph: Glyph,
    val label: String,
    val on: Boolean = false,
    val dim: Boolean = false,
    val primary: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Every control but the transport, set round the dial on a housing like its own: two hairline arcs
 * just outside the marks, a hairline between each key as the dial has between its marks, and no
 * glass. Shuffle, like, the words, play, what's next, repeat, more, left to right over the top;
 * play at the crown in a faintly lit segment (clean icon, with no surrounding ring). A key that's
 * on is white with a point of light beneath it. Pull up on any key for what's next.
 */
@Composable
private fun RingControls(
    stage: Stage,
    state: PlaybackState,
    liked: Boolean,
    hasLyrics: Boolean,
    palette: AnimatedSmokePalette,
    onLike: () -> Unit,
    onLyrics: () -> Unit,
    onQueue: () -> Unit,
    onMore: () -> Unit,
    pullUp: Modifier,
) {
    val actions = LocalActions.current
    val reduce = LocalReduceMotion.current
    val playing = state.isPlaying || state.status == PlaybackStatus.BUFFERING || state.status == PlaybackStatus.LOADING
    val likePop = remember { Animatable(1f) }
    var prevLiked by remember { mutableStateOf(liked) }
    LaunchedEffect(liked) {
        if (liked && !prevLiked && !reduce) {
            likePop.snapTo(0.82f)
            likePop.animateTo(1.55f, Motion.snappy())
            likePop.animateTo(1f, Motion.bouncy())
        }
        prevLiked = liked
    }
    val keys = listOf(
        RingKey(Glyph.Shuffle, if (state.shuffle) "Shuffle on" else "Shuffle off", on = state.shuffle) { actions.playback.setShuffle(!state.shuffle) },
        RingKey(if (liked) Glyph.HeartFilled else Glyph.Heart, if (liked) "Liked" else "Like", on = liked, onClick = onLike),
        RingKey(Glyph.Lyrics, "Lyrics", dim = !hasLyrics, onClick = onLyrics),
        RingKey(if (playing) Glyph.Pause else Glyph.Play, if (playing) "Pause" else "Play", primary = true) { actions.playback.toggle() },
        RingKey(Glyph.Queue, "Up next", onClick = onQueue),
        RingKey(
            if (state.repeat == RepeatMode.ONE) Glyph.RepeatOne else Glyph.Repeat,
            when (state.repeat) {
                RepeatMode.OFF -> "Repeat off"
                RepeatMode.ALL -> "Repeat all"
                RepeatMode.ONE -> "Repeat one"
            },
            on = state.repeat != RepeatMode.OFF,
        ) { actions.playback.cycleRepeat() },
        RingKey(Glyph.More, "More", onClick = onMore),
    )
    val reach = stage.ringReach
    val slot = (PI.toFloat() - 2f * reach) / keys.size
    // Angles are measured from the right, upward, as on a dial; key i is centred at this one.
    fun angleOf(i: Int) = PI.toFloat() - reach - (i + 0.5f) * slot
    Box(Modifier.at(stage.ring)) {
        // The housing never moves: a picture of itself, kept.
        Canvas(Modifier.fillMaxSize().retained()) {
            val c = Offset(size.width / 2f, size.height)
            val ri = stage.ringInner.toPx()
            val ro = stage.ringOuter.toPx()
            val startDeg = -(180f - reach * 180f / PI.toFloat())
            val sweepDeg = 180f - 2f * reach * 180f / PI.toFloat()
            // The crown's segment, faintly lit, under play.
            val p = keys.indexOfFirst { it.primary }
            if (p >= 0) {
                val a0 = PI.toFloat() - reach - p * slot
                val a1 = a0 - slot
                val segment = Path().apply {
                    arcTo(Rect(c, ro), -a0 * 180f / PI.toFloat(), (a0 - a1) * 180f / PI.toFloat(), forceMoveTo = true)
                    arcTo(Rect(c, ri), -a1 * 180f / PI.toFloat(), -(a0 - a1) * 180f / PI.toFloat(), forceMoveTo = false)
                    close()
                }
                drawPath(segment, Ink.White.copy(alpha = 0.06f))
                drawArc(
                    Ink.White.copy(alpha = 0.5f),
                    -a0 * 180f / PI.toFloat(),
                    (a0 - a1) * 180f / PI.toFloat(),
                    false,
                    Offset(c.x - ro, c.y - ro),
                    Size(ro * 2, ro * 2),
                    style = Stroke(1.4.dp.toPx()),
                )
            }
            drawArc(
                Ink.White.copy(alpha = 0.16f),
                startDeg,
                sweepDeg,
                false,
                Offset(c.x - ro, c.y - ro),
                Size(ro * 2, ro * 2),
                style = Stroke(0.8.dp.toPx()),
            )
            drawArc(
                Ink.White.copy(alpha = 0.11f),
                startDeg,
                sweepDeg,
                false,
                Offset(c.x - ri, c.y - ri),
                Size(ri * 2, ri * 2),
                style = Stroke(0.8.dp.toPx()),
            )
            // A hairline between each key, and at either end, like the dial's marks.
            for (b in 0..keys.size) {
                val a = PI.toFloat() - reach - b * slot
                val dir = Offset(cos(a), -sin(a))
                val end = b == 0 || b == keys.size
                val inset = if (end) 0f else 7.dp.toPx()
                drawLine(
                    Ink.White.copy(alpha = if (end) 0.24f else 0.17f),
                    c + dir * (ri + inset),
                    c + dir * (ro - inset),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }
            // A point of light under each key that's on.
            keys.forEachIndexed { i, k ->
                if (k.on) {
                    val a = angleOf(i)
                    drawCircle(Ink.White, radius = 1.6.dp.toPx(), center = c + Offset(cos(a), -sin(a)) * (ri + 7.dp.toPx()))
                }
            }
        }
        val mid = (stage.ringInner + stage.ringOuter) / 2
        keys.forEachIndexed { i, k ->
            val a = angleOf(i)
            val isHeart = i == 1
            Box(
                Modifier
                    .offset(
                        x = stage.ring.w / 2 + mid * cos(a) - 24.dp,
                        y = stage.ring.h - mid * sin(a) - 24.dp,
                    )
                    .size(48.dp)
                    .semantics { role = Role.Button; contentDescription = k.label }
                    .tactilePress(
                        pressedScale = if (k.primary) 0.84f else 0.86f,
                        glowColor = { if (k.primary || k.on) palette.highlight else Ink.White },
                        glowAlpha = if (k.primary) 0.30f else 0.20f,
                        showRipple = !k.primary,
                    )
                    .clip(CircleShape)
                    .then(pullUp)
                    .quietClick(k.onClick),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.graphicsLayer {
                        if (isHeart) {
                            val s = likePop.value
                            scaleX = s
                            scaleY = s
                        }
                    },
                ) {
                    Icon(
                        k.glyph,
                        size = if (k.primary) 24.dp else 19.dp,
                        color = when {
                            k.primary || k.on -> Ink.White
                            k.dim -> Ink.Dim
                            else -> Ink.White.copy(alpha = 0.78f)
                        },
                    )
                }
            }
        }
    }
}

/**
 * The format the decoder measured, never what a source claimed, as Now Playing says it (and a TV
 * showing AETHER, which is sent the same words). Nothing when unknown.
 */
internal fun quality(heard: HeardFormat?): String? {
    heard ?: return null
    val parts = buildList {
        heard.codec?.let { add(it.replace("MP4A-LATM", "AAC").replace("MP4A", "AAC")) }
        if (heard.lossless && heard.bitDepth != null) add("${heard.bitDepth}-bit")
        heard.sampleRateHz?.let { add("%.1f kHz".format(java.util.Locale.US, it / 1000f).replace(".0 ", " ")) }
        if (!heard.lossless) heard.bitrateKbps?.let { add("$it kbps") }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString("   ")
}

/**
 * A print on the stack: its picture wiped in over those beneath, developing into its tones. Each
 * runs to its end by itself, so a second skip mid-way lays the next print over this one, wherever it
 * had got to, rather than jumping back.
 */
private class PrintSheet(val track: Track, arriving: Boolean, val fromAbove: Boolean) {
    val wipe = Animatable(if (arriving) 0f else 1f, visibilityThreshold = 0.0008f)
    val develop = Animatable(if (arriving) 1f else 0f)
    val developing: () -> Float = { develop.value }
}

/** How long a next print is waited for before the wipe starts without it (ms). */
private const val PrintWaitMs = 1800L

/** The print's corners (Corners.Medium's radius), where the pill's cover lands. */
private val PrintCorner = 16.dp

/**
 * A part of Now Playing coming into the island as it grows ([Growth.bloom]): fading up from a little
 * smaller than it stands, about its own middle, once there's room for it. At rest, as it is.
 */
private fun Modifier.bloom(window: PlayerWindow?, player: DragState): Modifier =
    if (window == null) this else graphicsLayer {
        val p = player.value
        if (p >= 0.9995f && p <= 1.0005f) return@graphicsLayer
        alpha = Growth.bloom(p)
        val k = Growth.bloomScale(p)
        scaleX = k
        scaleY = k
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }

/** [live]'s value while [on] says so; otherwise the last value read, without asking [live] (so nothing follows it). */
private class HeldWhile<T>(private val live: State<T>, private val on: () -> Boolean) : State<T> {
    private var last = live.value
    override val value: T get() = if (on()) live.value.also { last = it } else last
}

/**
 * The print flying between the pill's cover and its place as the window grows and shrinks
 * ([PrintFlight]): its own drawing ([drawing], kept where it stands), scaled and moved, and cut to the
 * shape it has on the way, the pill's circle at one end and its own corners at the other. Drawn over
 * everything it passes; at rest it's drawn where it stands instead, and this draws nothing.
 */
@Composable
private fun FlyingPrint(window: PlayerWindow, drawing: GraphicsLayer, place: Rect, corner: Float, modifier: Modifier) {
    val path = remember { Path() }
    Spacer(
        modifier.drawBehind {
            val f = window.frame() ?: return@drawBehind
            if (abs(f.p - 1f) <= 0.0005f) return@drawBehind
            val art = f.art ?: return@drawBehind
            val flight = PrintFlight.at(art, place, f.p, corner)
            path.reset()
            path.addRoundRect(androidx.compose.ui.geometry.RoundRect(flight.clip, CornerRadius(flight.radius)))
            translate(place.left + flight.dx, place.top + flight.dy) {
                scale(flight.scale, flight.scale, pivot = Offset(place.width / 2f, place.height / 2f)) {
                    clipPath(path) { drawLayer(drawing) }
                }
            }
        },
    )
}

/**
 * The pill's own cover, over the print as the print leaves the pill and as it comes back into it
 * ([Growth.pillCover]): the same picture the pill shows, whole, in the same circle, at the place the
 * print is flying from (read where it is, every frame). It gives way to the print in the first moment,
 * while both are small and moving, so a print in mono, halftone or dither takes over where it can't be
 * told apart, and never at the end, where the print lands as itself.
 */
@Composable
private fun PillCover(track: Track, window: PlayerWindow, print: Rect, corner: Float, modifier: Modifier) {
    val large = app.aether.core.designsystem.art.rememberPicture(track.artwork.url(PrintPx), PrintPx)
    val small = app.aether.core.designsystem.art.rememberPicture(track.artwork.url(PillCoverPx), PillCoverPx)
    val path = remember { Path() }
    Spacer(
        modifier.drawBehind {
            val f = window.frame() ?: return@drawBehind
            if (f.p >= 0.9995f) return@drawBehind
            val alpha = Growth.pillCover(f.p)
            if (alpha <= 0.002f) return@drawBehind
            val art = f.art ?: return@drawBehind
            // The pill's own picture first, so the first frames are the pill's cover exactly.
            val picture = small ?: large ?: return@drawBehind
            // Past open while the spring settles, it goes a little past the print and comes back: its cushion.
            val r = app.aether.core.designsystem.motion.Becoming.lerp(art, print, f.p)
            if (r.width < 1f || r.height < 1f) return@drawBehind
            val radius = app.aether.core.designsystem.motion.Becoming.lerp(art.height / 2f, corner, f.p.coerceIn(0f, 1f))
            // The picture's middle, as wide or as tall as this frame's shape needs: the circle's square
            // crop at the start, the print's 4:5 at the end.
            val pw = picture.width.toFloat()
            val ph = picture.height.toFloat()
            val scale = max(r.width / pw, r.height / ph)
            val sw = (r.width / scale).coerceAtMost(pw)
            val sh = (r.height / scale).coerceAtMost(ph)
            path.reset()
            path.addRoundRect(androidx.compose.ui.geometry.RoundRect(r, CornerRadius(radius)))
            clipPath(path) {
                drawImage(
                    picture,
                    srcOffset = IntOffset(((pw - sw) / 2f).roundToInt(), ((ph - sh) / 2f).roundToInt()),
                    srcSize = IntSize(sw.roundToInt(), sh.roundToInt()),
                    dstOffset = IntOffset(r.left.roundToInt(), r.top.roundToInt()),
                    dstSize = IntSize(r.width.roundToInt(), r.height.roundToInt()),
                    alpha = alpha,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium,
                )
            }
        },
    )
}

/** The mini player's cover is asked for at this size: the same picture in memory as the pill's own. */
private const val PillCoverPx = 160

/**
 * The print. The next cover rises from below, blown out like paper just out of the bath, and
 * develops into its tones (the Now Playing recording). It starts once its picture is in hand: a wipe
 * over a picture that hadn't arrived was a wipe of nothing, the transition that failed to show.
 * Nothing is written on it: the cover is the cover.
 */
@Composable
private fun Print(
    track: Track,
    grain: Boolean,
    filmUp: () -> Float,
    index: Int,
    treatment: ArtTreatment,
    microtype: List<String>,
    onSwipe: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onDoubleTap: () -> Unit = {},
    tint: () -> Color = { Ink.White },
    /* How much of it shows: Automix's dots stand in for it while they carry a change of song. */
    veil: () -> Float = { 1f },
    /* A change of song made under Automix's dots: the new cover is simply there. */
    instant: () -> Boolean = { false },
) {
    val reduce = LocalReduceMotion.current
    val swipe by rememberUpdatedState(onSwipe)
    val doubleTap by rememberUpdatedState(onDoubleTap)
    val punch = remember { Animatable(0f) }
    val context = LocalContext.current
    val sheets = remember { mutableStateListOf(PrintSheet(track, arriving = false, fromAbove = false)) }
    var lastIndex by remember { mutableIntStateOf(index) }
    val drag = remember { Animatable(0f) }
    // Subtle 3D touch tilt, press depth, and glass sheen tracking the finger.
    val touchPress = remember { Animatable(0f) }
    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }
    var sheenPos by remember { mutableStateOf(Offset.Zero) }
    // Double-tap editorial heart + expanding ring burst at the tap point.
    val likeBurst = remember { Animatable(0f) }
    var burstPos by remember { mutableStateOf(Offset.Unspecified) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(track.id) {
        if (sheets.last().track.id == track.id) return@LaunchedEffect
        // Going on, the next print rises from below; going back, the earlier one comes down from above.
        val fromAbove = index < lastIndex
        lastIndex = index
        if (reduce || instant()) {
            sheets.clear()
            sheets += PrintSheet(track, arriving = false, fromAbove = false)
            return@LaunchedEffect
        }
        withTimeoutOrNull(PrintWaitMs) { Pictures.fetch(context, track.artwork.url(PrintPx), PrintPx) }
        val sheet = PrintSheet(track, arriving = true, fromAbove = fromAbove)
        sheets += sheet
        while (sheets.size > 3) sheets.removeAt(0)
        // The cover kicks as the new one arrives.
        scope.launch {
            punch.snapTo(0f)
            punch.animateTo(1f, tween(110))
            punch.animateTo(0f, Motion.bouncy())
        }
        // In a scope of its own: the next skip doesn't stop this one.
        scope.launch {
            launch {
                sheet.wipe.animateTo(1f, Motion.fluid(0.55f, 0.86f, 0.0008f))
                // All of it is over those beneath: they're gone.
                val at = sheets.indexOf(sheet)
                if (at > 0) sheets.removeRange(0, at)
            }
            // Tone, not movement: it comes up at the darkroom's own pace.
            sheet.develop.animateTo(0f, tween(900, delayMillis = 150, easing = Motion.Editorial))
        }
    }

    Box(
        modifier
            .graphicsLayer {
                // The finger's pull, resisted as Apple's rubber band resists, so the print leans
                // rather than slides off.
                val pull = FluidSpring.rubberBand(drag.value, size.width.coerceAtLeast(1f))
                translationX = pull * 0.6f
                rotationZ = pull / 600f
                val p = touchPress.value
                val scale = 1f - 0.035f * p + 0.06f * punch.value
                scaleX = scale
                scaleY = scale
                if (!reduce) {
                    cameraDistance = 14f * density
                    rotationX = tiltX.value
                    rotationY = tiltY.value + (pull / 65f).coerceIn(-6f, 6f)
                }
                // It gives way to the song's film, and comes back when that goes; and to Automix's dots.
                alpha = (1f - filmUp().coerceIn(0f, 1f)) * veil()
                clip = true
                shape = Corners.Medium
            }
            // Non-consuming finger tracker for 3D glass tilt & specular sheen.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    sheenPos = down.position
                    if (!reduce) {
                        val nx = ((down.position.x / size.width.coerceAtLeast(1)) - 0.5f) * 2f
                        val ny = ((down.position.y / size.height.coerceAtLeast(1)) - 0.5f) * 2f
                        scope.launch { touchPress.animateTo(1f, Motion.snappy()) }
                        scope.launch { tiltX.animateTo((-ny * 8f).coerceIn(-9f, 9f), Motion.snappy()) }
                        scope.launch { tiltY.animateTo((nx * 8f).coerceIn(-9f, 9f), Motion.snappy()) }
                    }
                    do {
                        val event = awaitPointerEvent()
                        val active = event.changes.firstOrNull { it.pressed }
                        if (active != null && !reduce) {
                            sheenPos = active.position
                            val nx = ((active.position.x / size.width.coerceAtLeast(1)) - 0.5f) * 2f
                            val ny = ((active.position.y / size.height.coerceAtLeast(1)) - 0.5f) * 2f
                            scope.launch { tiltX.snapTo((-ny * 8f).coerceIn(-9f, 9f)) }
                            scope.launch { tiltY.snapTo((nx * 8f).coerceIn(-9f, 9f)) }
                        }
                    } while (event.changes.any { it.pressed })
                    if (!reduce) {
                        scope.launch { touchPress.animateTo(0f, Motion.bouncy()) }
                        scope.launch { tiltX.animateTo(0f, Motion.bouncy()) }
                        scope.launch { tiltY.animateTo(0f, Motion.bouncy()) }
                    }
                }
            }
            // Double-tap anywhere on the cover to like with a subtle burst.
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { pos ->
                        doubleTap()
                        if (!reduce) {
                            burstPos = pos
                            scope.launch {
                                likeBurst.snapTo(0.01f)
                                likeBurst.animateTo(1f, tween(620, easing = Motion.Editorial))
                                likeBurst.snapTo(0f)
                            }
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                // Sideways only: a vertical pull belongs to Now Playing itself.
                val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                var raw = 0f
                detectHorizontalDragGestures(
                    onDragStart = { tracker.resetTracking(); raw = drag.value },
                    onDragEnd = {
                        val v = tracker.calculateVelocity().x
                        // Where the flick would carry it decides, not just how far it was pulled.
                        val landing = FluidSpring.project(raw, v)
                        if (abs(landing) > size.width * 0.35f) swipe(if (landing > 0) 1 else -1)
                        scope.launch { drag.animateTo(0f, Motion.snappy(), initialVelocity = v) }
                    },
                    onDragCancel = { scope.launch { drag.animateTo(0f, Motion.snappy()) } },
                ) { change, dx ->
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    raw += dx
                    scope.launch { drag.snapTo(raw) }
                }
            },
    ) {
        sheets.forEach { sheet ->
            key(sheet) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1f + 0.035f * (1f - sheet.wipe.value)
                            transformOrigin = TransformOrigin(0.5f, if (sheet.fromAbove) 0f else 1f)
                        }
                        .drawWithContent {
                            val w = sheet.wipe.value
                            when {
                                w >= 0.999f -> drawContent()
                                sheet.fromAbove -> clipRect(bottom = size.height * w) { this@drawWithContent.drawContent() }
                                else -> clipRect(top = size.height * (1f - w)) { this@drawWithContent.drawContent() }
                            }
                        },
                ) {
                    // Only the top sheet's grain lives; a plain picture has none to keep alive.
                    val alive = grain && sheet === sheets.last() && treatment != ArtTreatment.Original
                    TreatedArtwork(
                        sheet.track.artwork,
                        treatment,
                        Modifier.fillMaxSize(),
                        sizeHintPx = PrintPx,
                        develop = sheet.developing,
                        animateGrain = alive,
                    )
                }
            }
        }
        Microtype(microtype, Modifier.fillMaxSize())
        // Specular touch sheen, luminous cover hairline, and double-tap halo ring.
        Spacer(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val accent = tint()
                    val p = touchPress.value
                    if (p > 0.005f) {
                        val r = (size.maxDimension * 0.65f).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f * p),
                                    accent.copy(alpha = 0.08f * p),
                                    Color.Transparent,
                                ),
                                center = sheenPos,
                                radius = r,
                            ),
                            radius = r,
                            center = sheenPos,
                        )
                    }
                    // Subtle museum-glass rim that brightens softly when held.
                    val cornerPx = PrintCorner.toPx()
                    val rimAlpha = 0.14f + 0.24f * p
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = rimAlpha),
                                accent.copy(alpha = rimAlpha * 0.45f),
                                Color.White.copy(alpha = rimAlpha * 0.35f),
                            ),
                        ),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = 0.85.dp.toPx()),
                    )
                    // Double-tap like halo at the tap location.
                    val b = likeBurst.value
                    if (b > 0.005f && burstPos != Offset.Unspecified) {
                        val fade = (1f - b) * (1f - b)
                        val haloR = (20.dp.toPx() + 68.dp.toPx() * b).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.36f * fade),
                                    Color.Transparent,
                                ),
                                center = burstPos,
                                radius = haloR,
                            ),
                            radius = haloR,
                            center = burstPos,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.62f * fade),
                            radius = haloR * 0.72f,
                            center = burstPos,
                            style = Stroke(width = (1.5.dp.toPx() * (1f - 0.6f * b)).coerceAtLeast(0.5f)),
                        )
                    }
                },
        )
        // Floating editorial heart icon on double-tap.
        val b = likeBurst.value
        if (b > 0.005f && burstPos != Offset.Unspecified) {
            val density = LocalDensity.current
            val heartScale = if (b < 0.28f) 0.55f + (b / 0.28f) * 0.65f else 1.2f - ((b - 0.28f) / 0.72f) * 0.25f
            val heartAlpha = if (b < 0.18f) b / 0.18f else ((1f - b) / 0.82f).coerceIn(0f, 1f)
            val liftPx = with(density) { (26.dp.toPx() * b) }
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (burstPos.x - 24.dp.toPx()).roundToInt(),
                            (burstPos.y - 24.dp.toPx() - liftPx).roundToInt(),
                        )
                    }
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = heartScale
                        scaleY = heartScale
                        alpha = heartAlpha
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Glyph.HeartFilled, size = 34.dp, color = Ink.White)
            }
        }
    }
}

private val MicroStyle = TextStyle(fontFamily = Sans, fontWeight = FontWeight.W600, fontSize = 6.5.sp, lineHeight = 8.sp, letterSpacing = 0.08.em)

/** The print's tattoo: capitals the size of a caption, laid across it in a loose grid. */
@Composable
private fun Microtype(lines: List<String>, modifier: Modifier) {
    if (lines.isEmpty()) return
    val color = Ink.White.copy(alpha = 0.86f)
    Box(modifier.padding(10.dp)) {
        Row(Modifier.fillMaxWidth().align(Alignment.TopCenter), horizontalArrangement = Arrangement.SpaceBetween) {
            lines.take(4).forEach { Txt(it, MicroStyle, color = color, upper = true, maxLines = 1, modifier = Modifier.width(72.dp)) }
        }
        Row(Modifier.fillMaxWidth().align(Alignment.Center).offset(y = 56.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            lines.drop(4).take(9).chunked(3).forEach { col ->
                Column(Modifier.width(84.dp)) { col.forEach { Txt(it, MicroStyle, color = color, upper = true, maxLines = 2) } }
            }
        }
        Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter), horizontalArrangement = Arrangement.SpaceBetween) {
            lines.takeLast(3).forEach { Txt(it, MicroStyle, color = color, upper = true, maxLines = 1, modifier = Modifier.width(96.dp)) }
        }
    }
}

/** What the tattoo says: the house and the song's place, its words where it has them, its name. */
private fun microtype(track: Track, state: PlaybackState, lyrics: Load<Lyrics?>): List<String> {
    val head = listOf("VoidBeat", "N\u00ba ${state.index + 1}", track.year?.toString() ?: (track.album?.title ?: ""), quality(state.heard)?.substringBefore("   ") ?: "")
    val words = (lyrics as? Load.Ready)?.value?.text?.lines()?.map { it.trim() }?.filter { it.isNotEmpty() && it.length < 40 }?.distinct()?.take(9)
    val middle = words ?: listOfNotNull(track.artistLine, track.album?.title, track.durationMs?.let { clock(it) }, track.plays, if (track.explicit) "Explicit" else null)
    val tail = listOf(track.title, track.artists.firstOrNull()?.name ?: "", track.durationMs?.let { clock(it) } ?: "")
    return head + middle.take(9).let { it + List((9 - it.size).coerceAtLeast(0)) { "" } } + tail
}

/** The song's words, from its source, kept for the session. Null when it has none. Asked for only when [fetch]. */
@Composable
fun rememberLyrics(track: Track, fetch: Boolean = true): Load<Lyrics?> {
    val container = LocalContainer.current
    val (load, _) = rememberLoad("lyrics:${track.id}", enabled = fetch) {
        val source = container.sources.of(track.id) ?: return@rememberLoad Outcome.Ok(null)
        when (val next = source.upNext(track)) {
            is Outcome.Ok -> next.value.lyrics?.let { source.lyrics(it) } ?: Outcome.Ok(null)
            is Outcome.Err -> Outcome.Ok(null)
        }
    }
    return load
}

/** A song in Up next as the list holds it: the song, its place in the queue, and a key that stays with it. */
private class QueueEntry(val track: Track, val index: Int, val key: String)

/**
 * Up next. Moving a song is BitChord's (its queue, PlayerQueue.kt): the song in hand is drawn over the
 * list where the finger holds it, placed from the finger alone, so nothing the list does underneath (a
 * swap, a relayout, a scroll) can move it. Its own row stays in the list unseen and trades places with
 * its neighbours the moment it's carried halfway over one, sent to the queue then and there, and they
 * slide aside to show where it will be. Held near the list's top or foot, the list scrolls on under it.
 */
@Composable
private fun QueueSheet(state: PlaybackState) {
    val actions = LocalActions.current
    val haptics = LocalHaptics.current
    val container = LocalContainer.current
    val list = rememberLazyListState()
    val first = state.index.coerceAtLeast(0)
    // A stable name for each queued song (its id, and which repeat of it this is), so a song keeps its
    // row while it's carried and while the queue moves round it.
    val entries = remember(state.queue, first) {
        val seen = HashMap<String, Int>()
        state.queue.drop(first).mapIndexed { i, t ->
            val n = seen.merge(t.id.value, 1, Int::plus)!!
            QueueEntry(t, first + i, "${t.id.value}#$n")
        }
    }
    // The song Automix is bringing in is already playing: it stays next, and nothing goes in front of it.
    val mixingIn by container.playback.automixIncoming.collectAsStateWithLifecycle()
    val heldNext = mixingIn != null && entries.getOrNull(1)?.track?.id?.value == mixingIn
    val movable = remember(entries, heldNext) { entries.drop(if (heldNext) 2 else 1) }
    val drag = rememberQueueDrag(list, movable) { from, to ->
        haptics.tick()
        actions.playback.move(from, to)
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.edge, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("Up next", Type.Display)
                Spacer(Modifier.height(6.dp))
                Strapline(songCount(state.upcoming.size))
            }
            if (state.upcoming.isNotEmpty()) GlassPill("Clear", icon = Glyph.Trash, onClick = { actions.playback.clearUpcoming() }, small = true)
        }
        Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = Space.edge), state = list) {
                itemsIndexed(entries, key = { _, e -> e.key }) { i, e ->
                    val isHeld = drag.held?.key == e.key
                    // Scrolled far enough to be let go of, the row takes its gesture with it: the move ends here.
                    if (isHeld) DisposableEffect(Unit) { onDispose { drag.end(e.key, settle = false) } }
                    val locked = i == 1 && heldNext
                    QueueRow(
                        track = e.track,
                        current = i == 0,
                        mixingIn = locked,
                        movable = i > 0 && !locked,
                        onPlay = { actions.playback.skipTo(e.index) },
                        onRemove = { actions.playback.remove(e.index) },
                        onDragStart = { if (drag.start(e.key)) haptics.strong() },
                        onDrag = drag::drag,
                        onDragEnd = { drag.end(e.key) },
                        modifier = if (isHeld) {
                            Modifier.alpha(0f)
                        } else {
                            Modifier.animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                                placementSpec = Motion.fluid(0.35f, 0.9f, IntOffset.VisibilityThreshold),
                            )
                        },
                    )
                }
            }
            // The song in hand, over the list where the finger holds it.
            drag.held?.let { held ->
                Box(Modifier.matchParentSize().padding(horizontal = Space.edge)) {
                    QueueRow(
                        track = held.track,
                        current = false,
                        mixingIn = false,
                        movable = true,
                        lifted = { drag.lift.value },
                        interactive = false,
                        onPlay = {},
                        onRemove = {},
                        modifier = Modifier.offset { IntOffset(0, drag.heldTop.roundToInt()) },
                    )
                }
            }
        }
    }
}

/**
 * How far in from either end of the list a carried song starts scrolling it, and how fast it scrolls
 * once it's right at the edge: about six rows a second (BitChord's numbers).
 */
private val QueueEdgeZone = 40.dp
private val QueueEdgeSpeed = 340.dp

/**
 * The pace, in pixels a second, to scroll the list at while a song spanning [top] to [bottom] is held
 * in a list showing [viewportStart] to [viewportEnd]: negative towards its start, positive towards its
 * end, nothing while it's clear of both. From a fifth of [speed] as it enters the [zone], so the list
 * visibly moves at once, up to all of it at the edge.
 */
internal fun edgeScrollSpeed(top: Float, bottom: Float, viewportStart: Int, viewportEnd: Int, zone: Float, speed: Float): Float {
    if (zone <= 0f) return 0f
    val intoStart = (viewportStart + zone) - top
    val intoEnd = bottom - (viewportEnd - zone)
    val reach = when {
        intoStart > 0f && intoEnd <= 0f -> -intoStart
        intoEnd > 0f && intoStart <= 0f -> intoEnd
        else -> return 0f
    }
    val ramp = speed * (0.2f + 0.8f * (abs(reach) / zone).coerceAtMost(1f))
    return if (reach < 0f) -ramp else ramp
}

@Composable
private fun rememberQueueDrag(
    list: androidx.compose.foundation.lazy.LazyListState,
    rows: List<QueueEntry>,
    onMove: (Int, Int) -> Unit,
): QueueDrag {
    val scope = rememberCoroutineScope()
    val drag = remember(list) { QueueDrag(list, scope) }
    drag.rows = rows
    drag.onMove = onMove
    with(LocalDensity.current) {
        drag.edgeZone = QueueEdgeZone.toPx()
        drag.edgeSpeed = QueueEdgeSpeed.toPx()
    }
    // Held near either edge, the song scrolls the list under itself. The finger stays put, so each
    // frame's scroll is settled as if the list had moved and the song hadn't: it trades places with
    // the rows going past on the same terms.
    val direction = drag.autoScrollDir
    LaunchedEffect(drag, direction) {
        if (direction == 0) return@LaunchedEffect
        list.scroll {
            var previous = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                // A dropped frame paid back in full lands as a lurch, so it isn't.
                val seconds = ((now - previous) / 1_000_000_000f).coerceAtMost(1f / 30f)
                previous = now
                if (scrollBy(drag.autoScrollSpeed * seconds) == 0f) break
                drag.scrolled()
            }
        }
    }
    return drag
}

/**
 * The one move Up next can have at a time (BitChord's QueueDrag). Everything turns on where the finger
 * holds the song's middle in the list's view; only the finger moves it. Swaps are read off the live
 * layout against it, each sent to the queue the moment the song crosses a neighbour, and the song itself
 * is drawn at [heldTop] over the list, never from its own row, which jumps a whole row the frame a swap
 * lands. Let go, it settles into its row on a spring.
 */
@androidx.compose.runtime.Stable
private class QueueDrag(
    private val list: androidx.compose.foundation.lazy.LazyListState,
    private val scope: kotlinx.coroutines.CoroutineScope,
) {
    var rows: List<QueueEntry> = emptyList()
    var onMove: (Int, Int) -> Unit = { _, _ -> }
    var edgeZone = 0f
    var edgeSpeed = 0f

    /** The song in hand; null at rest. */
    var held by mutableStateOf<QueueEntry?>(null)
        private set

    /** Where the song in hand is drawn: its top in the list's view, kept on screen. */
    var heldTop by mutableFloatStateOf(0f)
        private set

    /** How far it has lifted out of the list. */
    val lift = Animatable(0f)

    /** -1, 0 or 1: state, as it starts and stops the scrolling. */
    var autoScrollDir by mutableIntStateOf(0)
        private set

    /** Signed, pixels a second. Not state: only the scrolling reads it, once a frame. */
    var autoScrollSpeed = 0f
        private set

    private var heldCenter = 0f
    private var heldSize = 0

    /** Where the last swap sent will put the song, until the list shows it there. */
    private var awaiting: Int? = null
    private var landing: kotlinx.coroutines.Job? = null

    fun start(key: String): Boolean {
        if (held != null) return false
        val entry = rows.firstOrNull { it.key == key } ?: return false
        val item = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return false
        heldSize = item.size
        heldCenter = item.offset + item.size / 2f
        heldTop = item.offset.toFloat()
        awaiting = null
        held = entry
        scope.launch { lift.animateTo(1f, Motion.bouncy()) }
        return true
    }

    fun drag(deltaY: Float) = settle(deltaY)

    fun scrolled() = settle(0f)

    /** Let go: into its row on a spring, then the row shows again. [settle] false: gone at once. */
    fun end(key: String, settle: Boolean = true) {
        if (held?.key != key || landing?.isActive == true) return
        awaiting = null
        setAutoScroll(0f)
        val slot = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
        if (!settle || slot == null) {
            held = null
            scope.launch { lift.snapTo(0f) }
            return
        }
        landing = scope.launch {
            kotlinx.coroutines.coroutineScope {
                launch {
                    // Into its row as the row is now, every frame: a list still moving under it (a fling,
                    // a song arriving above) mustn't leave it landing where its row was when it was let go.
                    val glide = app.aether.core.designsystem.theme.FluidValue(heldTop, FluidSpring.Snappy)
                    var target = slot.offset.toFloat()
                    var last = withFrameNanos { it }
                    while (true) {
                        val now = withFrameNanos { it }
                        list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }?.let { target = it.offset.toFloat() }
                        glide.retarget(target)
                        heldTop = glide.step(((now - last) / 1e9f).coerceIn(0f, 1f / 30f))
                        last = now
                        if (glide.resting) break
                    }
                }
                launch { lift.animateTo(0f, Motion.snappy()) }
            }
            held = null
        }
    }

    private fun settle(deltaY: Float) {
        val key = held?.key ?: return
        if (landing?.isActive == true) return
        val rows = rows
        val info = list.layoutInfo
        val items = info.visibleItemsInfo
        val half = heldSize / 2f
        // Stopped at the ends of the songs it can trade with, where those are on screen.
        var center = heldCenter + deltaY
        rows.firstOrNull()?.let { f -> items.firstOrNull { it.key == f.key }?.let { center = center.coerceAtLeast(it.offset + half) } }
        rows.lastOrNull()?.let { l -> items.firstOrNull { it.key == l.key }?.let { center = center.coerceAtMost(it.offset + it.size - half) } }
        heldCenter = center
        val top = center - half
        val minTop = info.viewportStartOffset.toFloat()
        heldTop = top.coerceIn(minTop, (info.viewportEndOffset - heldSize).toFloat().coerceAtLeast(minTop))

        // Its row is out of view: nothing to swap against until the list brings it back.
        val dragged = items.firstOrNull { it.key == key } ?: return setAutoScroll(0f)
        aimAutoScroll(top, key)
        // A swap already sent but not laid out yet: deciding another off the old layout would send it twice.
        awaiting?.let {
            if (dragged.index != it) return
            awaiting = null
        }
        val target = items
            .filter { item -> item.key != key && rows.any { it.key == item.key } }
            .minByOrNull { abs(it.offset + it.size / 2f - center) }
            ?: return
        // Half a row of overlap a swap, so a song isn't traded back and forth over a pixel of travel.
        if (abs(center - (target.offset + target.size / 2f)) > target.size / 2f) return
        // The list keeps its place by its first visible row: move that one while there's list above it
        // and the whole list follows by a row. Wait for the scroll to bring the next one in.
        if (target.index == list.firstVisibleItemIndex && list.canScrollBackward) return
        val from = rows.firstOrNull { it.key == key }?.index ?: return
        val to = rows.firstOrNull { it.key == target.key }?.index ?: return
        onMove(from, to)
        awaiting = target.index
    }

    /** Only while there's a song that way to trade with, and list left to scroll. */
    private fun aimAutoScroll(top: Float, key: String) {
        val info = list.layoutInfo
        val speed = edgeScrollSpeed(top, top + heldSize, info.viewportStartOffset, info.viewportEndOffset, edgeZone, edgeSpeed)
        val blocked = when {
            speed < 0f -> rows.firstOrNull()?.key == key || !list.canScrollBackward
            speed > 0f -> rows.lastOrNull()?.key == key || !list.canScrollForward
            else -> true
        }
        setAutoScroll(if (blocked) 0f else speed)
    }

    private fun setAutoScroll(speed: Float) {
        autoScrollSpeed = speed
        val direction = when {
            speed > 0f -> 1
            speed < 0f -> -1
            else -> 0
        }
        if (autoScrollDir != direction) autoScrollDir = direction
    }
}

/**
 * One song in Up next: touched, it plays; its handle (three hairlines, as iOS draws its own) moves it,
 * and so does a long press anywhere on it. [lifted] is the copy drawn under the finger while it's carried.
 */
@Composable
private fun QueueRow(
    track: Track,
    current: Boolean,
    /* Automix is bringing this song in: it can't be moved or taken out until it plays. */
    mixingIn: Boolean,
    movable: Boolean,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    lifted: () -> Float = { 0f },
    /* False for the copy under the finger: the touch stays with the row in the list. */
    interactive: Boolean = true,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
) {
    val start by rememberUpdatedState(onDragStart)
    val move by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onDragEnd)
    val dragging = movable && interactive
    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                val l = lifted()
                val k = 1f + 0.035f * l
                scaleX = k
                scaleY = k
                shadowElevation = 16.dp.toPx() * l
                shape = Corners.Medium
                clip = false
                alpha = if (mixingIn) 0.55f else 1f
            }
            // Lifted, it's a card of its own: dark beneath, so the songs it passes over don't show
            // through, and lit at its rim as the selector is.
            .drawWithCache {
                val outline = Corners.Medium.createOutline(size, layoutDirection, this)
                onDrawBehind {
                    val l = lifted().coerceIn(0f, 1f)
                    if (l > 0.004f) drawOutline(outline, Color(0xFF151515).copy(alpha = 0.96f * l))
                }
            }
            .litDrop(Corners.Medium) { lifted() * 0.9f }
            .then(
                if (!dragging) Modifier else Modifier.pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { start() },
                        onDragEnd = { end() },
                        onDragCancel = { end() },
                    ) { change, amount ->
                        change.consume()
                        move(amount.y)
                    }
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).padding(start = 6.dp)) {
            TrackRow(track, onClick = if (interactive) onPlay else ({}), playing = current, trailing = {})
        }
        if (mixingIn) {
            // Already playing, rising under this song: it stays where it is until it's on.
            Strapline("Mixing in", Modifier.padding(end = 12.dp))
        } else if (!current) {
            IconAction(Glyph.Close, "Remove from queue", if (interactive) onRemove else ({}), size = 14.dp)
            Box(
                Modifier
                    .size(44.dp)
                    .semantics { contentDescription = "Move ${track.title}" }
                    .then(
                        if (!dragging) Modifier else Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start() },
                                onDragEnd = { end() },
                                onDragCancel = { end() },
                            ) { change, amount ->
                                change.consume()
                                move(amount.y)
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(18.dp, 12.dp)) {
                    val c = Ink.White.copy(alpha = if (lifted() > 0.5f) 0.95f else 0.45f)
                    val w = 1.2.dp.toPx()
                    for (k in 0..2) {
                        val yy = size.height * k / 2f
                        drawLine(c, Offset(0f, yy), Offset(size.width, yy), strokeWidth = w, cap = StrokeCap.Round)
                    }
                }
            }
        }
    }
}

// ---------- Dial Face ----------

/**
 * What the dial stands on: a soft shadow, a dark domed glass face, a brushed-metal rim lit from
 * above left, a recess round the time and one curved reflection. Still, so it's built once.
 */
@Composable
private fun DialFace(palette: AnimatedSmokePalette, dialRadius: Dp, dialPivotY: Dp, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val pivot = Offset(size.width / 2f, dialPivotY.toPx())
            val r = dialRadius.toPx()
            val face = r + 2.dp.toPx()
            val inner = r - 20.dp.toPx()

            fun arcTopLeft(radius: Float) = Offset(pivot.x - radius, pivot.y - radius)
            fun arcSize(radius: Float) = Size(radius * 2f, radius * 2f)

            val shadowR = (r + 26.dp.toPx()).coerceAtLeast(1f)
            val shadow = Brush.radialGradient(
                0f to Color.Black.copy(alpha = 0.70f),
                (face / shadowR).coerceIn(0.01f, 0.99f) to Color.Black.copy(alpha = 0.55f),
                1f to Color.Transparent,
                center = pivot,
                radius = shadowR,
            )
            val glass = Brush.radialGradient(
                0f to Color(0xF2050608),
                0.62f to Color(0xEB0C0E13),
                0.90f to Color(0xE6191C24),
                1f to Color(0xF2050608),
                center = pivot,
                radius = face.coerceAtLeast(1f),
            )
            // A sweep's half turn from 0.5 to 1 is the top half of the circle, left to right.
            val metal = Brush.sweepGradient(
                0.00f to Color(0xFF2A2D33),
                0.50f to Color(0xFF4A4E57),
                0.60f to Color(0xFFF4F6FA),
                0.68f to Color(0xFF585D68),
                0.75f to Color(0xFFC9CED8),
                0.84f to Color(0xFF33363E),
                0.93f to Color(0xFF9CA2AE),
                1.00f to Color(0xFF2A2D33),
                center = pivot,
            )
            val reflection = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                start = Offset(pivot.x - r * 0.7f, pivot.y - r * 0.8f),
                end = Offset(pivot.x + r * 0.2f, pivot.y - r * 0.3f),
            )
            val glareR = r - 24.dp.toPx()

            onDrawBehind {
                val spill = Brush.horizontalGradient(
                    listOf(palette.primary.copy(alpha = 0.65f), Color.Transparent, palette.secondary.copy(alpha = 0.65f)),
                    startX = pivot.x - r,
                    endX = pivot.x + r,
                )
                drawArc(shadow, 180f, 180f, useCenter = true, topLeft = arcTopLeft(shadowR), size = arcSize(shadowR))
                drawArc(glass, 180f, 180f, useCenter = true, topLeft = arcTopLeft(face), size = arcSize(face))
                // Coloured light from the aurora, caught just inside the rim.
                val spillR = face - 3.dp.toPx()
                drawArc(spill, 180f, 180f, false, arcTopLeft(spillR), arcSize(spillR), style = Stroke(5.dp.toPx()), alpha = 0.48f)
                // The recess: a dark groove with a lit lower lip.
                drawArc(Color.Black.copy(alpha = 0.85f), 180f, 180f, false, arcTopLeft(inner), arcSize(inner), style = Stroke(3.dp.toPx()))
                val lip = inner - 2.dp.toPx()
                drawArc(Color.White.copy(alpha = 0.09f), 180f, 180f, false, arcTopLeft(lip), arcSize(lip), style = Stroke(1.dp.toPx()))
                // Glass reflection.
                drawArc(reflection, 192f, 82f, false, arcTopLeft(glareR), arcSize(glareR), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
                // Rim.
                drawArc(metal, 180f, 180f, false, arcTopLeft(face), arcSize(face), style = Stroke(2.4.dp.toPx()))
            }
        },
    )
}

// ---------- Living Dial ----------

/** How many moments of the music the ripple remembers, at sixty a second. */
private const val RippleLength = 64

/** How many marks the ripple has round the half dial. */
private const val RippleMarks = 120

/**
 * A second ring of marks just outside the dial's, driven by the player's own meter: each beat leaves
 * the hand and travels round the dial both ways, in the cover's colour. Only what's measured is drawn:
 * where nothing is, or with reduced motion, there are no marks.
 */
@Composable
private fun LivingDial(
    position: State<Long>,
    durationMs: Long,
    dialRadius: Dp,
    dialPivotY: Dp,
    palette: AnimatedSmokePalette,
    running: Boolean,
    now: () -> Long?,
    modifier: Modifier = Modifier,
) {
    val reduce = LocalReduceMotion.current
    val readNow by rememberUpdatedState(now)
    val history = remember { FloatArray(RippleLength) }
    var newest by remember { mutableIntStateOf(0) }

    DisposableEffect(running, reduce) {
        val watch = if (running && !reduce) LiveLevels.watch() else null
        onDispose { watch?.close() }
    }

    LaunchedEffect(running, reduce) {
        if (!running || reduce) {
            history.fill(0f)
            newest++
            return@LaunchedEffect
        }
        // The loudest recent bass, so a kick stands out in a quiet song as in a loud one.
        var peak = 0.05f
        var last = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            // Sixty a second on any screen, so the ripple travels at one speed.
            if (frame - last < 15_000_000L) continue
            val dt = ((frame - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = frame
            val at = readNow()
            val low = if (at == null) -1f else LiveLevels.bass(at)
            val level = if (at == null) -1f else LiveLevels.loudness(at)
            peak = max(max(low, peak - dt * 0.08f), 0.05f)
            val punch = (low.coerceAtLeast(0f) / peak).coerceIn(0f, 1f)
            history[(newest + 1).mod(RippleLength)] =
                (punch * punch * punch * 0.75f + (level * 3.1f).coerceIn(0f, 1f) * 0.25f).coerceIn(0f, 1f)
            newest++
        }
    }

    Canvas(modifier) {
        val head = newest
        if (durationMs <= 0L) return@Canvas
        val pivot = Offset(size.width / 2f, dialPivotY.toPx())
        val inner = dialRadius.toPx() + 3.5.dp.toPx()
        // The housing's inner arc is 18 dp outside the marks: the longest ripple and its tip stop short of it.
        val reach = 12.dp.toPx()
        val hand = (position.value.toFloat() / durationMs).coerceIn(0f, 1f) * RippleMarks
        val low = palette.primary
        val high = palette.highlight
        // Between two remembered moments, so the wave slides along the marks and doesn't step.
        fun heard(ago: Float): Float {
            val whole = ago.toInt()
            val part = ago - whole
            val a = history[(head - whole).mod(RippleLength)]
            val b = history[(head - whole - 1).mod(RippleLength)]
            return a + (b - a) * part
        }
        for (i in 0..RippleMarks) {
            val distance = abs(i - hand)
            val ago = (distance * 0.5f).coerceAtMost(RippleLength - 6f)
            // Averaged over a few moments: a rounded swell with no single spikes.
            val wave = heard(ago) * 0.4f + heard(ago + 1f) * 0.3f + heard(ago + 2f) * 0.2f + heard(ago + 3f) * 0.1f
            val v = (wave * (1f - distance / (RippleMarks * 1.5f))).coerceIn(0f, 1f)
            val a = PI.toFloat() * (1f - i / RippleMarks.toFloat())
            val dir = Offset(cos(a), -sin(a))
            val tone = androidx.compose.ui.graphics.lerp(low, high, v)
            val played = if (i <= hand) 1f else 0.55f
            val end = inner + 1.dp.toPx() + reach * v
            drawLine(
                tone.copy(alpha = (0.22f + 0.70f * v) * played),
                pivot + dir * inner,
                pivot + dir * end,
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // A bead floating just off the taller marks.
            if (v > 0.12f) drawCircle(high.copy(alpha = v * played), 1.dp.toPx(), pivot + dir * (end + 2.5.dp.toPx()))
        }
    }
}

// ---------- Cover-Tinted Hyper-Realistic Volumetric Smoke ----------

private data class CoverSmokePalette(
    val primary: Color,
    val secondary: Color,
    val highlight: Color,
)

@androidx.compose.runtime.Stable
private class AnimatedSmokePalette(
    private val primaryState: State<Color>,
    private val secondaryState: State<Color>,
    private val highlightState: State<Color>,
) {
    val primary: Color get() = primaryState.value
    val secondary: Color get() = secondaryState.value
    val highlight: Color get() = highlightState.value
}

/** The cover's colour, deepened. Greys (a black and white cover) are left as they are. */
private fun richColour(c: Color, atLeast: Float): Color {
    val (h, sat, v) = rgbToHsv(c.red, c.green, c.blue)
    if (sat < 0.22f) return c
    return hsvToColor(h, max(sat * 1.38f, atLeast).coerceAtMost(1f), v.coerceIn(0.74f, 0.96f))
}

private val DefaultSmokePalette = CoverSmokePalette(
    primary = Color(0xFFB8C4D8),
    secondary = Color(0xFF7B8AA3),
    highlight = Color(0xFFE6EDF7),
)

@Composable
private fun rememberCoverSmokePalette(track: Track): AnimatedSmokePalette {
    val picture = app.aether.core.designsystem.art.rememberPicture(
        track.artwork.url(PillCoverPx),
        PillCoverPx,
    )
    var target by remember { mutableStateOf(DefaultSmokePalette) }

    LaunchedEffect(track.id, picture) {
        val img = picture ?: return@LaunchedEffect
        val extracted = withContext(Dispatchers.Default) {
            runCatching { extractSmokePaletteFromBitmap(img.asAndroidBitmap()) }.getOrNull()
        }
        if (extracted != null) target = extracted
    }

    val c1 = animateColorAsState(target.primary, tween(450), label = "smokePrimary")
    val c2 = animateColorAsState(target.secondary, tween(450), label = "smokeSecondary")
    val c3 = animateColorAsState(target.highlight, tween(450), label = "smokeHighlight")
    return remember(c1, c2, c3) { AnimatedSmokePalette(c1, c2, c3) }
}

private fun extractSmokePaletteFromBitmap(source: Bitmap): CoverSmokePalette {
    val needsCopy = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE
    val soft = if (needsCopy) {
        source.copy(Bitmap.Config.ARGB_8888, false) ?: return DefaultSmokePalette
    } else {
        source
    }

    try {
        val w = soft.width
        val h = soft.height
        if (w <= 0 || h <= 0) return DefaultSmokePalette

        // 24 hue buckets (15 degrees each) to locate vibrant dominant & secondary cover tones
        val bucketCount = 24
        val weights = FloatArray(bucketCount)
        val sumR = FloatArray(bucketCount)
        val sumG = FloatArray(bucketCount)
        val sumB = FloatArray(bucketCount)

        val stepX = (w / 18).coerceAtLeast(1)
        val stepY = (h / 18).coerceAtLeast(1)
        var maxSat = 0f

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val argb = soft.getPixel(x, y)
                val r = ((argb shr 16) and 0xFF) / 255f
                val g = ((argb shr 8) and 0xFF) / 255f
                val b = (argb and 0xFF) / 255f
                val (hue, sat, value) = rgbToHsv(r, g, b)
                if (sat > maxSat) maxSat = sat

                // Ignore near-black pixels and near-white blown highlights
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

        // Monochrome / B&W album cover -> silver atmospheric mist
        if (maxSat < 0.15f) return DefaultSmokePalette

        val primaryBin = weights.indices.maxByOrNull { weights[it] } ?: return DefaultSmokePalette
        if (weights[primaryBin] <= 0.001f) return DefaultSmokePalette

        val pR = sumR[primaryBin] / weights[primaryBin]
        val pG = sumG[primaryBin] / weights[primaryBin]
        val pB = sumB[primaryBin] / weights[primaryBin]
        val primary = liftSmokeColor(pR, pG, pB, minVal = 0.72f, maxVal = 0.96f, satBoost = 1.22f)

        // Pick a second distinct color bucket at least ~45 degrees away on the color wheel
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
            liftSmokeColor(sR, sG, sB, minVal = 0.58f, maxVal = 0.86f, satBoost = 1.12f)
        } else {
            val (h0, s0, v0) = rgbToHsv(primary.red, primary.green, primary.blue)
            hsvToColor((h0 + 28f) % 360f, (s0 * 0.88f).coerceIn(0.28f, 0.90f), (v0 * 0.82f).coerceIn(0.48f, 0.84f))
        }

        val (hP, sP, _) = rgbToHsv(primary.red, primary.green, primary.blue)
        val highlight = hsvToColor(
            h = hP,
            s = (sP * 0.52f).coerceIn(0.14f, 0.58f),
            v = 0.98f,
        )

        return CoverSmokePalette(primary = primary, secondary = secondary, highlight = highlight)
    } finally {
        if (needsCopy && soft !== source) soft.recycle()
    }
}

private fun liftSmokeColor(
    r: Float,
    g: Float,
    b: Float,
    minVal: Float,
    maxVal: Float,
    satBoost: Float,
): Color {
    val (h, s, v) = rgbToHsv(r, g, b)
    val boostedSat = (s * satBoost).coerceIn(0.26f, 0.92f)
    val boostedVal = v.coerceIn(minVal, maxVal)
    return hsvToColor(h, boostedSat, boostedVal)
}

private fun rgbToHsv(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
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

private fun hsvToColor(h: Float, s: Float, v: Float): Color {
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

/**
 * Cover-colored volumetric AGSL aurora shader rising strictly from the played portion of the dial arc:
 * - Luminous rim glow hugging the played arc up to the red needle without filling the whole background
 * - Multi-layered silky volumetric aurora curtains swept upward with graceful S-curves (no grass spikes)
 * - Divergence-free curl eddies generating random small organic spiral curls and delicate wispy tendrils
 * - Subtle shimmering stardust motes suspended inside the glowing aurora folds
 * - Colored dynamically from the playing track's extracted cover palette (primary, secondary, highlight)
 */
private const val DIAL_AURORA_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float iProgress;
uniform float2 iPivot;
uniform float iDialRadius;
uniform float3 iColor1;
uniform float3 iColor2;
uniform float3 iColor3;

float2 rot2(float2 p) {
    return float2(p.x * 0.80 - p.y * 0.60, p.x * 0.60 + p.y * 0.80);
}

float hash21(float2 p) {
    p = fract(p * float2(127.1, 311.7));
    p += dot(p, p + 34.53);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm4(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = rot2(p) * 2.03 + float2(13.7, 29.1);
        a *= 0.5;
    }
    return v;
}

float fbm3(float2 p) {
    float v = 0.0;
    float a = 0.52;
    for (int i = 0; i < 3; i++) {
        v += a * noise(p);
        p = rot2(p) * 2.06 + float2(7.3, 19.4);
        a *= 0.48;
    }
    return v;
}

// Divergence-free 2D curl vector: creates smooth spiral eddies and random small curls.
float2 curl2D(float2 p) {
    float e = 0.08;
    float n = fbm3(p);
    float dx = fbm3(p + float2(e, 0.0)) - n;
    float dy = fbm3(p + float2(0.0, e)) - n;
    return float2(dy, -dx) / e;
}

// Ridged silk fold helper: turns smooth warped noise into luminous, flowing aurora ribbons.
float silkFold(float2 p, float freq) {
    float w = sin(p.x * freq + fbm3(p * 1.45) * 4.2);
    float ridge = 1.0 - abs(w);
    return pow(max(ridge, 0.0001), 2.35);
}

half4 main(float2 fragCoord) {
    float2 d = fragCoord - iPivot;
    float dist = max(length(d), 0.001);
    float scale = max(min(iResolution.x, iResolution.y), 1.0);

    // Stay strictly outside the black dial interior and above the bottom baseline.
    float innerEdge = smoothstep(iDialRadius - scale * 0.010, iDialRadius + scale * 0.008, dist);
    float belowMask = 1.0 - smoothstep(0.0, scale * 0.065, fragCoord.y - iPivot.y);
    float geomMask = innerEdge * belowMask;
    if (geomMask <= 0.001) {
        return half4(0.0);
    }

    // Normalized height above the dial rim and angular progress along the half-dial (0 = left, 1 = right).
    float h = max(dist - iDialRadius, 0.0) / scale;
    if (h > 0.88) {
        return half4(0.0);
    }

    float arcT = clamp(atan(-d.y, -d.x) / 3.14159265, 0.0, 1.0);
    float hasProgress = smoothstep(0.0, 0.015, iProgress);

    // Crisp-yet-natural cutoff at the red needle; as ribbons rise higher they gently drift inward/upward.
    float needleDrift = sin(h * 4.5 - iTime * 0.55) * 0.018 * smoothstep(0.04, 0.45, h);
    float playedMask = (1.0 - smoothstep(iProgress - 0.035 + needleDrift, iProgress + 0.025 + needleDrift, arcT)) * hasProgress;
    // Slightly tighter mask for the bright rim core right at the dial edge.
    float rimPlayedMask = (1.0 - smoothstep(iProgress - 0.012, iProgress + 0.008, arcT)) * hasProgress;

    if (playedMask <= 0.001 && rimPlayedMask <= 0.001) {
        return half4(0.0);
    }

    // Hybrid upward-sweeping coordinates so aurora rises gracefully from the played arc instead of poking out like grass.
    float2 uv = d / scale;
    float rise = max(-uv.y, 0.0);
    float t = iTime * 0.36;

    // Macro S-curve flow that bends the volumetric veil gracefully upward.
    float2 baseCoord = float2(
        uv.x * 2.35 + sin(rise * 3.4 - t * 0.9) * 0.28,
        rise * 2.15 - t * 0.62
    );

    // Two-scale divergence-free curl advection for broad volumetric swells and small organic curls.
    float curlGrow = smoothstep(0.01, 0.34, h);
    float2 macroCurl = curl2D(baseCoord * 1.15 + float2(t * 0.14, -t * 0.22));
    float2 smallCurl = curl2D(baseCoord * 3.45 + macroCurl * 0.55 + float2(-t * 0.24, t * 0.18));
    float2 microCurl = curl2D(baseCoord * 6.80 + smallCurl * 0.42 + float2(t * 0.32, -t * 0.26));

    float2 warpedMain = baseCoord + macroCurl * (0.24 + 0.36 * curlGrow) + smallCurl * (0.06 + 0.13 * curlGrow);
    float2 warpedFine = baseCoord * 1.55 + macroCurl * 0.42 + smallCurl * (0.16 + 0.22 * curlGrow) + microCurl * (0.04 + 0.09 * curlGrow);

    // Localized vertical envelope: lush near the played arc, tapering cleanly before the album art.
    float bodyEnvelope = exp(-h * 3.15) * (1.0 - smoothstep(0.36, 0.78, h));
    float wispEnvelope = exp(-h * 2.45) * (1.0 - smoothstep(0.42, 0.84, h));

    // Layer 1: Soft volumetric aurora cloud body (gives fullness and depth behind the ribbons).
    float volNoise = fbm4(warpedMain * 1.05 + float2(0.0, -t * 0.28));
    float volumeBody = smoothstep(0.20, 0.82, volNoise) * bodyEnvelope;

    // Layer 2: Two overlapping folded silk aurora curtains (rich, luminous, wavy ribbons).
    float curtainA = silkFold(warpedMain + float2(0.0, -t * 0.18), 3.2);
    float curtainB = silkFold(rot2(warpedMain * 1.28) + float2(2.7, -t * 0.26), 4.1);
    float ribbons = (curtainA * 0.68 + curtainB * 0.52) * wispEnvelope;

    // Layer 3: Random small delicate curls & filigree tendrils branching organically off the ribbons.
    float curlField = fbm3(warpedFine * 1.95 + float2(4.1, -t * 0.35));
    float fineRidge = pow(max(1.0 - abs(curlField * 2.0 - 1.0), 0.0001), 4.0);
    float curlMask = smoothstep(0.38, 0.78, fbm3(warpedMain * 1.7 + float2(9.2, 1.4)));
    float smallCurls = fineRidge * curlMask * smoothstep(0.03, 0.18, h) * wispEnvelope;

    // Layer 4: Luminous played-arc rim glow right along the dial edge.
    float rimTight = exp(-h * 36.0) * rimPlayedMask;
    float rimSoft = exp(-h * 11.5) * playedMask;

    // Layer 5: Subtle twinkling stardust motes suspended inside the glowing aurora curls.
    float2 sparkGrid = warpedFine * 19.0;
    float2 sparkCell = floor(sparkGrid);
    float2 sparkF = fract(sparkGrid) - 0.5;
    float sparkRnd = hash21(sparkCell);
    float sparkDot = smoothstep(0.24, 0.02, length(sparkF)) * step(0.84, sparkRnd);
    float twinkle = 0.45 + 0.55 * sin(iTime * (2.5 + sparkRnd * 4.0) + sparkRnd * 24.0);
    float sparkles = sparkDot * twinkle * smoothstep(0.18, 0.75, ribbons + smallCurls * 1.2) * wispEnvelope * playedMask;

    // Combine cover-derived colors cleanly:
    // deep secondary in outer mist -> vibrant primary in curtains -> bright highlight in hot folds & rim.
    float3 deepCol = iColor2 * 0.78;
    float3 midCol = mix(iColor2, iColor1, 0.72);
    float3 brightCol = mix(iColor1, iColor3, 0.70);
    float3 hotRimCol = mix(iColor3, float3(1.0, 0.98, 0.92), 0.42);

    float3 col = float3(0.0);
    col += deepCol * (volumeBody * 0.75);
    col += midCol * (ribbons * 0.92 + volumeBody * 0.45);
    col += brightCol * (pow(max(ribbons, 0.0001), 1.65) * 0.85 + smallCurls * 1.15);
    col += iColor1 * (rimSoft * 0.65);
    col += hotRimCol * (rimTight * 1.25 + sparkles * 1.10);

    // Compute smooth alpha so the aurora glows richly over the dark background without washing it out.
    float density = (volumeBody * 0.62 + ribbons * 0.88 + smallCurls * 0.72 + rimSoft * 0.52) * playedMask
        + rimTight * 0.95
        + sparkles * 0.65;
    float alpha = (1.0 - exp(-density * 2.15)) * geomMask;
    alpha = clamp(alpha + (hash21(fragCoord) - 0.5) / 180.0 * step(0.003, alpha), 0.0, 0.96);

    // Tone-map gently so bright golden folds stay rich instead of clipping flat white.
    float3 mapped = col / (1.0 + col * 0.42);
    return half4(clamp(mapped, 0.0, 1.0) * alpha, alpha);
}
"""

private data class FallbackAuroraRibbon(
    val anchor: Float,
    val speed: Float,
    val phase: Float,
    val heightFactor: Float,
    val curlDir: Float,
    val widthDp: Float,
    val useSecondary: Boolean,
)

private val FALLBACK_AURORA_RIBBONS = listOf(
    FallbackAuroraRibbon(0.08f, 0.55f, 0.4f, 0.34f, -1f, 34f, true),
    FallbackAuroraRibbon(0.20f, 0.46f, 1.6f, 0.46f, 1f, 44f, false),
    FallbackAuroraRibbon(0.34f, 0.52f, 2.8f, 0.54f, -1f, 48f, false),
    FallbackAuroraRibbon(0.48f, 0.42f, 4.0f, 0.50f, 1f, 42f, true),
    FallbackAuroraRibbon(0.62f, 0.49f, 5.1f, 0.44f, -1f, 38f, false),
    FallbackAuroraRibbon(0.76f, 0.44f, 2.2f, 0.38f, 1f, 34f, true),
    FallbackAuroraRibbon(0.90f, 0.50f, 3.7f, 0.30f, -1f, 30f, false),
)

/**
 * Full-screen cover-colored volumetric aurora with organic curling wisps emanating strictly
 * from the played portion of [ClockDial].
 */
@Composable
private fun DialAuroraBackdrop(
    position: State<Long>,
    durationMs: Long,
    dialRadius: Dp,
    dialPivotY: Dp,
    palette: AnimatedSmokePalette,
    running: Boolean,
    modifier: Modifier = Modifier,
) {
    val reduce = LocalReduceMotion.current
    var clock by remember { mutableFloatStateOf(0f) }
    val dialMask = remember { Path() }
    val ribbonPath = remember { Path() }
    val curlPath = remember { Path() }

    val auroraLayer = rememberGraphicsLayer()
    val auroraShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(DIAL_AURORA_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val auroraBrush = remember(auroraShader) {
        auroraShader?.let { ShaderBrush(it) }
    }

    LaunchedEffect(running, reduce) {
        if (!running || reduce) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            clock += ((frame - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = frame
        }
    }

    Canvas(modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val dur = durationMs.coerceAtLeast(1L)
        val frac = (position.value.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
        if (frac <= 0.002f) return@Canvas

        val fullW = size.width
        val fullH = size.height
        val pivot = Offset(fullW / 2f, dialPivotY.toPx())
        val safeRadius = dialRadius.toPx().coerceAtLeast(20f)
        val p1 = palette.primary
        val p2 = palette.secondary
        val p3 = palette.highlight

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && auroraShader != null && auroraBrush != null) {
            // Render volumetric curling aurora into a 0.42x offscreen GPU texture, then hardware-bilinear
            // upscale to full screen for crisp curls and locked 120Hz frame pacing.
            val renderScale = 0.42f
            val lowW = (fullW * renderScale).roundToInt().coerceAtLeast(1)
            val lowH = (fullH * renderScale).roundToInt().coerceAtLeast(1)
            val sx = lowW.toFloat() / fullW
            val sy = lowH.toFloat() / fullH

            auroraLayer.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
            auroraLayer.record(size = IntSize(lowW, lowH)) {
                auroraShader.setFloatUniform("iResolution", lowW.toFloat(), lowH.toFloat())
                auroraShader.setFloatUniform("iTime", clock)
                auroraShader.setFloatUniform("iProgress", frac)
                auroraShader.setFloatUniform("iPivot", pivot.x * sx, pivot.y * sy)
                auroraShader.setFloatUniform("iDialRadius", safeRadius * sx)
                auroraShader.setFloatUniform("iColor1", p1.red, p1.green, p1.blue)
                auroraShader.setFloatUniform("iColor2", p2.red, p2.green, p2.blue)
                auroraShader.setFloatUniform("iColor3", p3.red, p3.green, p3.blue)
                drawRect(brush = auroraBrush, size = Size(lowW.toFloat(), lowH.toFloat()))
            }
            scale(
                scaleX = fullW / lowW.toFloat(),
                scaleY = fullH / lowH.toFloat(),
                pivot = Offset.Zero,
            ) {
                drawLayer(auroraLayer)
            }
        } else {
            // Flowing curled-ribbon Canvas fallback for Android 12 and below
            dialMask.reset()
            dialMask.addOval(
                Rect(
                    left = pivot.x - safeRadius,
                    top = pivot.y - safeRadius,
                    right = pivot.x + safeRadius,
                    bottom = pivot.y + safeRadius,
                ),
            )
            clipPath(path = dialMask, clipOp = ClipOp.Difference) {
                val sweepDeg = 180f * frac
                val arcTopLeft = Offset(pivot.x - safeRadius, pivot.y - safeRadius)
                val arcSize = Size(safeRadius * 2f, safeRadius * 2f)

                // Luminous played-arc rim glow
                drawArc(
                    color = p1.copy(alpha = 0.48f),
                    startAngle = 180f,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round),
                    blendMode = BlendMode.Screen,
                )
                drawArc(
                    color = p3.copy(alpha = 0.85f),
                    startAngle = 180f,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                    blendMode = BlendMode.Screen,
                )

                // Volumetric rising aurora ribbons with small organic curls along the played arc
                for (ribbon in FALLBACK_AURORA_RIBBONS) {
                    val played = ((frac - (ribbon.anchor - 0.05f)) / 0.10f).coerceIn(0f, 1f)
                    if (played <= 0.004f) continue

                    val ang = PI.toFloat() * (1f - ribbon.anchor)
                    val bx = pivot.x + cos(ang) * (safeRadius + 2.dp.toPx())
                    val by = pivot.y - sin(ang) * (safeRadius + 2.dp.toPx())
                    val reach = fullH * ribbon.heightFactor * 0.44f
                    val sway1 = sin(clock * ribbon.speed + ribbon.phase) * 28.dp.toPx()
                    val sway2 = cos(clock * ribbon.speed * 0.8f + ribbon.phase) * 34.dp.toPx()
                    val mainCol = if (ribbon.useSecondary) p2 else p1

                    ribbonPath.reset()
                    ribbonPath.moveTo(bx, by)
                    ribbonPath.cubicTo(
                        bx + sway1 + ribbon.curlDir * 18.dp.toPx(),
                        by - reach * 0.36f,
                        bx + sway2 - ribbon.curlDir * 24.dp.toPx(),
                        by - reach * 0.72f,
                        bx + sway1 * 0.7f + ribbon.curlDir * 14.dp.toPx(),
                        by - reach,
                    )

                    val ribbonBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            mainCol.copy(alpha = 0.26f * played),
                            p3.copy(alpha = 0.42f * played),
                        ),
                        startY = by - reach,
                        endY = by,
                    )
                    drawPath(
                        path = ribbonPath,
                        brush = ribbonBrush,
                        style = Stroke(width = ribbon.widthDp.dp.toPx(), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen,
                    )

                    // Delicate small spiral curl branching off the ribbon
                    val cx = bx + sway1 * 0.8f + ribbon.curlDir * 16.dp.toPx()
                    val cy = by - reach * 0.56f
                    val curlR = 14.dp.toPx()
                    curlPath.reset()
                    curlPath.moveTo(cx, cy)
                    curlPath.cubicTo(
                        cx + ribbon.curlDir * curlR * 1.4f,
                        cy - curlR * 0.9f,
                        cx + ribbon.curlDir * curlR * 0.6f,
                        cy - curlR * 2.1f,
                        cx - ribbon.curlDir * curlR * 0.4f,
                        cy - curlR * 1.3f,
                    )
                    drawPath(
                        path = curlPath,
                        color = p3.copy(alpha = 0.36f * played),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Cover smoke: the dial's silk-and-curl smoke, wrapped round the cover
// ---------------------------------------------------------------------------

/** How much smoke stays between heavy hits: 0 = only on the heaviest bass; 0.25f = a faint drift always. */
private const val CoverSmokeIdle = 0f

/** How close to the song's heaviest recent bass a hit must come (0..1). Lower = triggers more often. */
private const val CoverSmokeThreshold = 0.86f

/** How strong the smoke is at its fullest (0..1). */
private const val CoverSmokeStrength = 0.65f

/** The custom GPU shader. Off: plain soft puffs, which need no shader or offscreen layer. */
private const val CoverSmokeUseShader = false

private const val COVER_SMOKE_AGSL = """
uniform float2 iCenter;
uniform float2 iHalf;
uniform float iCorner;
uniform float iTime;
uniform float iEnergy;
uniform float3 iColor1;
uniform float3 iColor2;
uniform float3 iColor3;

float2 spin(float2 p, float a) {
    return float2(p.x * cos(a) - p.y * sin(a), p.x * sin(a) + p.y * cos(a));
}

float hash21(float2 p) {
    p = fract(p * float2(127.1, 311.7));
    p += dot(p, p + 34.53);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash21(i), hash21(i + float2(1.0, 0.0)), u.x),
               mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x), u.y);
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.52;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = spin(p, 0.64) * 2.04 + float2(13.7, 29.1);
        a *= 0.5;
    }
    return v;
}

half4 main(float2 fragCoord) {
    float2 d = fragCoord - iCenter;
    float2 q = abs(d) - (iHalf - iCorner);
    float sd = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - iCorner;
    float h = sd / iHalf.x;
    if (h > 0.75 || h < -0.14) return half4(0.0);

    // The whole field orbits the cover, the outer smoke trailing the inner.
    float2 p = spin(d / iHalf.x, -iTime * 0.42 + h * 1.9);
    float2 warp = float2(fbm(p * 1.7 + float2(iTime * 0.16, 0.0)),
                         fbm(p * 1.7 + float2(5.2, -iTime * 0.19))) - 0.5;
    float2 w = p * 2.2 + warp * 2.4;

    float body = smoothstep(0.24, 0.80, fbm(w));
    float silk = pow(max(1.0 - abs(sin(w.x * 2.6 + fbm(w * 1.4) * 4.2)), 0.0001), 2.35);
    float curls = pow(max(1.0 - abs(fbm(w * 2.6 - iTime * 0.22) * 2.0 - 1.0), 0.0001), 4.0);

    float out_ = max(h, 0.0);
    float env = exp(-out_ * (5.2 - 2.4 * iEnergy)) * (1.0 - smoothstep(0.45, 0.75, h))
        * smoothstep(-0.14, -0.01, h);
    float rim = exp(-out_ * 18.0) * smoothstep(-0.14, -0.01, h);

    float3 col = iColor2 * body * 0.85
        + mix(iColor2, iColor1, 0.72) * silk * 0.95
        + mix(iColor1, iColor3, 0.70) * curls * 0.90
        + iColor3 * rim * 0.70;
    float density = (body * 0.75 + silk * 0.90 + curls * 0.60) * env + rim * 0.55;
    float alpha = clamp((1.0 - exp(-density * 2.4)) * iEnergy, 0.0, 0.96);
    float3 mapped = col / (1.0 + col * 0.42);
    return half4(clamp(mapped, 0.0, 1.0) * alpha, alpha);
}
"""

@Composable
private fun CoverBassSmoke(
    spot: Spot,
    palette: AnimatedSmokePalette,
    running: Boolean,
    now: () -> Long?,
    modifier: Modifier = Modifier,
) {
    val reduce = LocalReduceMotion.current
    val readNow by rememberUpdatedState(now)
    var clock by remember { mutableFloatStateOf(0f) }
    var energy by remember { mutableFloatStateOf(0f) }
    val layer = if (CoverSmokeUseShader) rememberGraphicsLayer() else null
    val shader = remember {
        if (CoverSmokeUseShader && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(COVER_SMOKE_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val brush = remember(shader) { shader?.let { ShaderBrush(it) } }

    DisposableEffect(running, reduce) {
        val watch = if (running && !reduce) LiveLevels.watch() else null
        onDispose { watch?.close() }
    }

    LaunchedEffect(running, reduce) {
        if (!running || reduce) {
            energy = 0f
            return@LaunchedEffect
        }
        var peak = 0.08f
        var average = 0f
        var target = 0f
        var last = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            val dt = ((frame - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = frame
            val at = readNow()
            val low = if (at == null) 0f else LiveLevels.bass(at).coerceAtLeast(0f)
            // A slowly falling peak, so only the song's biggest hits come near it.
            peak = max(max(low, peak - dt * 0.02f), 0.08f)
            // And it must jump out of the bass around it: a steady drone doesn't count.
            val heavy = low > 0.08f && low >= peak * CoverSmokeThreshold && low >= average * 1.25f
            average += (low - average) * (dt * 1.5f)
            target = if (heavy) 1f else target * exp(-dt * 2.2f)
            // Billows in quickly, thins out slowly, like smoke and not like an LED.
            val goal = max(target, CoverSmokeIdle)
            val rate = if (goal > energy) 9f else 1.1f
            energy += (goal - energy) * (1f - exp(-dt * rate))
            // Real time, whatever the beat does.
            clock += dt
        }
    }

    Canvas(modifier) {
        val e = energy * CoverSmokeStrength
        if (e < 0.01f || size.width <= 1f || size.height <= 1f) return@Canvas
        val w = spot.w.toPx()
        val h = spot.h.toPx()
        val center = Offset(spot.x.toPx() + w / 2f, spot.y.toPx() + h / 2f)
        val p1 = palette.primary
        val p2 = palette.secondary
        val p3 = palette.highlight

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && brush != null && layer != null) {
            // Drawn small and scaled up, as the dial's smoke is.
            val small = 0.4f
            val lowW = (size.width * small).roundToInt().coerceAtLeast(1)
            val lowH = (size.height * small).roundToInt().coerceAtLeast(1)
            val sx = lowW / size.width
            val sy = lowH / size.height
            layer.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
            layer.record(size = IntSize(lowW, lowH)) {
                shader.setFloatUniform("iCenter", center.x * sx, center.y * sy)
                shader.setFloatUniform("iHalf", w / 2f * sx, h / 2f * sy)
                shader.setFloatUniform("iCorner", PrintCorner.toPx() * sx)
                shader.setFloatUniform("iTime", clock)
                shader.setFloatUniform("iEnergy", e)
                shader.setFloatUniform("iColor1", p1.red, p1.green, p1.blue)
                shader.setFloatUniform("iColor2", p2.red, p2.green, p2.blue)
                shader.setFloatUniform("iColor3", p3.red, p3.green, p3.blue)
                drawRect(brush = brush, size = Size(lowW.toFloat(), lowH.toFloat()))
            }
            scale(scaleX = 1f / sx, scaleY = 1f / sy, pivot = Offset.Zero) { drawLayer(layer) }
        } else {
            // Soft puffs of two sizes circling the cover, each swelling and drifting at its own pace.
            for (i in 0 until 14) {
                val a = clock * (if (i % 2 == 0) 0.42f else 0.30f) + i * 2f * PI.toFloat() / 14f
                val swell = sin(clock * 0.7f + i * 1.7f)
                val r = (w * (0.24f + 0.05f * swell + 0.06f * (i % 2))).coerceAtLeast(1f)
                val out = 0.52f + 0.05f * swell
                val puff = Offset(center.x + cos(a) * w * out, center.y + sin(a) * h * out)
                val tone = when (i % 3) {
                    0 -> p1
                    1 -> p2
                    else -> p3
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tone.copy(alpha = 0.40f * e), tone.copy(alpha = 0.16f * e), Color.Transparent),
                        center = puff,
                        radius = r,
                    ),
                    radius = r,
                    center = puff,
                    blendMode = BlendMode.Screen,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Bottom Glyph LED Lighting (clean cover-colored LEDs, no bottom smoke)
// (follows the beat of the playing song)
// ---------------------------------------------------------------------------

/**
 * Segmented glyph LEDs along the bottom edge, driven by the player's own meter: the centre bar hits
 * on the kick, the inner bars follow it, and the outer bars and dots follow the overall loudness.
 * Dark when paused, with reduced motion, or where nothing can be measured.
 */
@Composable
private fun BottomGlyphLighting(
    playing: Boolean,
    bottomInset: Dp,
    palette: AnimatedSmokePalette,
    active: Boolean,
    now: () -> Long?,
    modifier: Modifier = Modifier,
) {
    val reduce = LocalReduceMotion.current
    val readNow by rememberUpdatedState(now)
    var kick by remember { mutableFloatStateOf(0f) }
    var body by remember { mutableFloatStateOf(0f) }
    val running = playing && active && !reduce

    DisposableEffect(running) {
        val watch = if (running) LiveLevels.watch() else null
        onDispose { watch?.close() }
    }

    LaunchedEffect(running) {
        if (!running) {
            kick = 0f
            body = 0f
            return@LaunchedEffect
        }
        var peak = 0.05f
        var last = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            val dt = ((frame - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = frame
            val at = readNow()
            val low = if (at == null) 0f else LiveLevels.bass(at).coerceAtLeast(0f)
            val level = if (at == null) 0f else LiveLevels.loudness(at).coerceAtLeast(0f)
            peak = max(max(low, peak - dt * 0.08f), 0.05f)
            val punch = (low / peak).coerceIn(0f, 1f)
            // Instant attack, quick fall: each beat reads as a flash.
            kick = max(punch * punch * punch, kick * exp(-dt * 11f))
            body = max((level * 3.1f).coerceIn(0f, 1f), body * exp(-dt * 7f))
        }
    }

    val glowPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
    }

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f || (kick < 0.01f && body < 0.01f)) return@Canvas

        val p1 = palette.primary
        val p3 = palette.highlight
        val baseY = h - (bottomInset.toPx() * 0.45f).coerceAtLeast(10.dp.toPx())
        val cx = w * 0.5f

        // Architectural segmented glyph LED bars along the bottom contour
        val unit = 1.dp.toPx()
        val halfSpan = min(w * 0.38f, 168.dp.toPx())
        val gap = 8.dp.toPx()
        val coreHalf = halfSpan * 0.24f
        val innerStart = coreHalf + gap
        val innerEnd = halfSpan * 0.64f
        val outerStart = innerEnd + gap
        val outerEnd = halfSpan * 0.89f
        val dotX = halfSpan * 0.98f

        fun drawGlyphBar(start: Offset, end: Offset, energy: Float, thicknessDp: Float) {
            if (energy <= 0.01f) return
            val stroke = thicknessDp * unit
            // Atmospheric wide diffuser bloom + tight optical halo via native BlurMaskFilter
            drawIntoCanvas { canvas ->
                glowPaint.strokeWidth = stroke * 5.2f
                glowPaint.maskFilter = BlurMaskFilter((14f * unit).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
                glowPaint.color = p1.copy(alpha = 0.58f * energy).toArgb()
                canvas.nativeCanvas.drawLine(start.x, start.y, end.x, end.y, glowPaint)

                glowPaint.strokeWidth = stroke * 2.5f
                glowPaint.maskFilter = BlurMaskFilter((5.5f * unit).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
                glowPaint.color = p3.copy(alpha = 0.82f * energy).toArgb()
                canvas.nativeCanvas.drawLine(start.x, start.y, end.x, end.y, glowPaint)
            }
            // Saturated diffuser body
            drawLine(
                color = p3.copy(alpha = 0.92f * energy),
                start = start,
                end = end,
                strokeWidth = stroke,
                cap = StrokeCap.Round,
                blendMode = BlendMode.Screen,
            )
            // White-hot optical LED filament core
            drawLine(
                color = Color.White.copy(alpha = 0.95f * energy),
                start = start,
                end = end,
                strokeWidth = (stroke * 0.46f).coerceAtLeast(1f),
                cap = StrokeCap.Round,
                blendMode = BlendMode.Screen,
            )
        }

        fun drawGlyphDot(center: Offset, energy: Float, radiusDp: Float) {
            if (energy <= 0.01f) return
            val r = radiusDp * unit
            val haloR = (r * 6.5f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        p3.copy(alpha = 0.65f * energy),
                        p1.copy(alpha = 0.32f * energy),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = haloR,
                ),
                radius = haloR,
                center = center,
                blendMode = BlendMode.Screen,
            )
            drawCircle(p3.copy(alpha = 0.92f * energy), r, center, blendMode = BlendMode.Screen)
            drawCircle(Color.White.copy(alpha = 0.96f * energy), r * 0.55f, center, blendMode = BlendMode.Screen)
        }

        // Center primary glyph bar
        drawGlyphBar(
            start = Offset(cx - coreHalf, baseY),
            end = Offset(cx + coreHalf, baseY),
            energy = kick,
            thicknessDp = 2.8f,
        )
        // Left & right inner wing bars (subtle upward contour lift toward outer edges)
        val innerLift = 1.6.dp.toPx()
        val innerEnergy = kick * 0.65f + body * 0.35f
        drawGlyphBar(
            start = Offset(cx - innerStart, baseY),
            end = Offset(cx - innerEnd, baseY - innerLift),
            energy = innerEnergy,
            thicknessDp = 2.3f,
        )
        drawGlyphBar(
            start = Offset(cx + innerStart, baseY),
            end = Offset(cx + innerEnd, baseY - innerLift),
            energy = innerEnergy,
            thicknessDp = 2.3f,
        )
        // Left & right outer accent dashes
        val outerLiftStart = 2.2.dp.toPx()
        val outerLiftEnd = 4.6.dp.toPx()
        val outerEnergy = body
        drawGlyphBar(
            start = Offset(cx - outerStart, baseY - outerLiftStart),
            end = Offset(cx - outerEnd, baseY - outerLiftEnd),
            energy = outerEnergy,
            thicknessDp = 1.85f,
        )
        drawGlyphBar(
            start = Offset(cx + outerStart, baseY - outerLiftStart),
            end = Offset(cx + outerEnd, baseY - outerLiftEnd),
            energy = outerEnergy,
            thicknessDp = 1.85f,
        )
        // Precision outer tip LED micro-dots
        val dotY = baseY - 6.0.dp.toPx()
        val dotEnergy = body * body
        drawGlyphDot(Offset(cx - dotX, dotY), dotEnergy, radiusDp = 1.6f)
        drawGlyphDot(Offset(cx + dotX, dotY), dotEnergy, radiusDp = 1.6f)
    }
}
// ---------------------------------------------------------------------------
// Marvel Ten Rings Song-Change VFX (Cinematic Pace + Thumbnail & Background Reaction + Rich Particles)
// - Slow, weighty Marvel pacing (2.45s total: 1.18s collapse -> 1.27s impact & 3D flyby)
// - Thumbnail reacts in draw phase: gravitational pull, 3D tilt, elastic impact recoil & rim sheen
// - Background reacts in draw phase: energy vortex, atmospheric color surge & 72+56 ambient particles
// - Foreground: 10 forged reflective 3D rings + 40 swirl motes + 140 ballistic sparks + 48 embers
// - Zero per-frame recompositions, zero per-frame allocations & 0% idle GPU/CPU
// ---------------------------------------------------------------------------

private const val TenRingsCount = 10
private const val TenRingsImpactT = 0.48f
private const val TenRingsDurationSec = 2.45f
private const val TenRingsSparkCount = 140
private const val TenRingsInwardParticleCount = 72
private const val TenRingsEmberCount = 56
private const val TenRingsForegroundEmberCount = 48

private class RingPhysicsSeed(
    val launchAngle: Float,
    val radiusScale: Float,
    val startDepthZ: Float,
    val angularMomentum: Float,
    val tumbleSpeedX: Float,
    val tumbleSpeedY: Float,
    val initialTiltX: Float,
    val initialTiltY: Float,
    val wobbleFreq: Float,
    val wobblePhase: Float,
    val runeOffset: Float,
    val metallicBias: Float,
)

private class SparkSeed(
    val dirX: Float,
    val dirY: Float,
    val dirZ: Float,
    val speed: Float,
    val drag: Float,
    val gravity: Float,
    val lengthScale: Float,
    val widthPx: Float,
    val useSecondary: Boolean,
    val twinkleFreq: Float,
    val twinklePhase: Float,
)

private class InwardParticleSeed(
    val angle: Float,
    val startDistFactor: Float,
    val swirlRate: Float,
    val delayFrac: Float,
    val sizePx: Float,
    val streakScale: Float,
    val useSecondary: Boolean,
    val twinklePhase: Float,
)

private class FloatingEmberSeed(
    val angle: Float,
    val radialSpeed: Float,
    val swirlSpeed: Float,
    val riseSpeed: Float,
    val wobbleAmp: Float,
    val wobbleFreq: Float,
    val sizePx: Float,
    val lifeEnd: Float,
    val useSecondary: Boolean,
    val twinklePhase: Float,
)

private data class VibrantRingPalette(
    val primary: Color,
    val secondary: Color,
    val hotCore: Color,
    val chromeSpec: Color,
    val forgedMetalDark: Color,
    val forgedMetalMid: Color,
    val flareTint: Color,
)

private fun buildVibrantRingPalette(palette: AnimatedSmokePalette): VibrantRingPalette {
    val p = palette.primary
    val s = palette.secondary
    val (hp, sp, vp) = rgbToHsv(p.red, p.green, p.blue)
    val (hs, ss, vs) = rgbToHsv(s.red, s.green, s.blue)

    val vibrantPrimary = if (sp < 0.14f) {
        Color(0xFF8BE4FF)
    } else {
        hsvToColor(
            h = hp,
            s = max(sp * 1.62f, 0.94f).coerceAtMost(1f),
            v = max(vp, 0.96f).coerceAtMost(1f),
        )
    }

    val vibrantSecondary = if (ss < 0.14f && sp < 0.14f) {
        Color(0xFFD6EEFF)
    } else if (ss < 0.18f) {
        hsvToColor(
            h = (hp + 34f) % 360f,
            s = 0.92f,
            v = 0.94f,
        )
    } else {
        hsvToColor(
            h = hs,
            s = max(ss * 1.55f, 0.90f).coerceAtMost(1f),
            v = max(vs, 0.92f).coerceAtMost(1f),
        )
    }

    val hotCore = androidx.compose.ui.graphics.lerp(vibrantPrimary, Color.White, 0.74f)
    val chromeSpec = androidx.compose.ui.graphics.lerp(Color.White, vibrantPrimary, 0.22f)
    val forgedMetalDark = androidx.compose.ui.graphics.lerp(Color(0xFF10131B), vibrantSecondary, 0.14f)
    val forgedMetalMid = androidx.compose.ui.graphics.lerp(Color(0xFF3E4556), vibrantPrimary, 0.26f)
    val flareTint = androidx.compose.ui.graphics.lerp(vibrantPrimary, vibrantSecondary, 0.35f)

    return VibrantRingPalette(
        primary = vibrantPrimary,
        secondary = vibrantSecondary,
        hotCore = hotCore,
        chromeSpec = chromeSpec,
        forgedMetalDark = forgedMetalDark,
        forgedMetalMid = forgedMetalMid,
        flareTint = flareTint,
    )
}

private fun ringSmoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Draw-phase reactive transform + luminous energy rim on the album thumbnail:
 * - Phase 1 (0.00 -> 0.48): gravitational compression (1.0 -> 0.905), subtle 3D orbital tilt, charging rim glow.
 * - Impact (0.48): elastic spring recoil punch (0.905 -> 1.075 -> damped settle), directional micro-shake, bright rim flash.
 * - Phase 2 (0.48 -> 1.00): smooth harmonic settle with a lingering cover-colored sheen.
 * Reads [progress] strictly in graphicsLayer / drawWithContent so it triggers 0 recompositions.
 */
private fun Modifier.tenRingsCoverReaction(
    progress: () -> Float,
    direction: Int,
    palette: AnimatedSmokePalette,
): Modifier = this
    .graphicsLayer {
        val p = progress()
        if (p <= 0.001f || p >= 0.999f) return@graphicsLayer

        val dirSign = if (direction >= 0) 1f else -1f
        cameraDistance = 14f * density

        if (p < TenRingsImpactT) {
            // Gravitational inward pull & 3D tension wobble as the 10 rings close in.
            val t = (p / TenRingsImpactT).coerceIn(0f, 1f)
            val pull = t.pow(2.1f)
            val s = 1f - 0.095f * pull
            scaleX = s
            scaleY = s
            rotationX = sin(t * PI.toFloat() * 1.5f) * 4.5f * pull
            rotationY = cos(t * PI.toFloat() * 1.3f) * 5.2f * pull * dirSign
            rotationZ = -1.8f * pull * dirSign
        } else {
            // Elastic shockwave rebound + kinetic micro-shake settling smoothly back to rest.
            val postT = ((p - TenRingsImpactT) / (1f - TenRingsImpactT)).coerceIn(0f, 1f)
            val dampedSpring = exp(-postT * 5.6f) * sin(postT * PI.toFloat() * 3.4f)
            val punchScale = 1f + 0.082f * dampedSpring
            scaleX = punchScale
            scaleY = punchScale

            val shakeDecay = exp(-postT * 8.5f)
            val shakePx = 5.5.dp.toPx() * shakeDecay
            translationX = sin(postT * 52f) * shakePx * dirSign
            translationY = cos(postT * 44f) * shakePx * 0.75f

            val tiltDecay = exp(-postT * 6.2f)
            rotationX = -5.5f * tiltDecay * cos(postT * 14f)
            rotationY = 6.0f * tiltDecay * sin(postT * 12f) * dirSign
        }
    }
    .drawWithContent {
        drawContent()
        val p = progress()
        if (p <= 0.001f || p >= 0.999f) return@drawWithContent

        val vp = buildVibrantRingPalette(palette)
        val cornerPx = PrintCorner.toPx()

        if (p < TenRingsImpactT) {
            val t = (p / TenRingsImpactT).coerceIn(0f, 1f)
            val charge = t.pow(2.4f)
            if (charge > 0.02f) {
                // Charging luminous border around the album art
                drawRoundRect(
                    color = vp.primary.copy(alpha = 0.55f * charge),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = (2.2.dp.toPx() + 3.2.dp.toPx() * charge)),
                    blendMode = BlendMode.Plus,
                )
            }
        } else {
            val postT = ((p - TenRingsImpactT) / (1f - TenRingsImpactT)).coerceIn(0f, 1f)
            val flash = exp(-postT * 5.2f)
            if (flash > 0.01f) {
                // Soft inner energy wash across the cover at impact
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f * flash),
                            vp.primary.copy(alpha = 0.24f * flash),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.maxDimension * 0.85f,
                    ),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Plus,
                )
                // Bright electric border ring fading out
                drawRoundRect(
                    color = vp.hotCore.copy(alpha = 0.88f * flash),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = (3.8.dp.toPx() * flash).coerceAtLeast(1f)),
                    blendMode = BlendMode.Plus,
                )
            }
        }
    }

/**
 * Full-screen reactive background layer drawn behind the album cover during the Ten Rings transition:
 * - Phase 1: gravitational energy vortex glow + 72 inward-spiraling stardust/energy motes.
 * - Impact & Phase 2: full-screen atmospheric color surge wave, expanding halo ripple, and 56 drifting embers.
 */
@Composable
private fun TenRingsBackgroundReaction(
    progress: () -> Float,
    direction: Int,
    centerX: Dp,
    centerY: Dp,
    palette: AnimatedSmokePalette,
    modifier: Modifier = Modifier,
) {
    val inwardSeeds = remember {
        val rng = Random(72_2026)
        List(TenRingsInwardParticleCount) { i ->
            InwardParticleSeed(
                angle = (i.toFloat() / TenRingsInwardParticleCount) * PI.toFloat() * 2f + (rng.nextFloat() - 0.5f) * 0.25f,
                startDistFactor = 0.58f + rng.nextFloat() * 0.55f,
                swirlRate = 0.85f + rng.nextFloat() * 1.45f,
                delayFrac = rng.nextFloat() * 0.26f,
                sizePx = 1.4f + rng.nextFloat() * 2.8f,
                streakScale = 0.55f + rng.nextFloat() * 1.25f,
                useSecondary = i % 3 == 0,
                twinklePhase = rng.nextFloat() * PI.toFloat() * 2f,
            )
        }
    }

    val emberSeeds = remember {
        val rng = Random(56_2026)
        List(TenRingsEmberCount) { i ->
            FloatingEmberSeed(
                angle = (i.toFloat() / TenRingsEmberCount) * PI.toFloat() * 2f + (rng.nextFloat() - 0.5f) * 0.35f,
                radialSpeed = 0.22f + rng.nextFloat() * 0.68f,
                swirlSpeed = (rng.nextFloat() - 0.5f) * 1.15f,
                riseSpeed = 0.08f + rng.nextFloat() * 0.26f,
                wobbleAmp = 8f + rng.nextFloat() * 22f,
                wobbleFreq = 4f + rng.nextFloat() * 7f,
                sizePx = 1.6f + rng.nextFloat() * 3.0f,
                lifeEnd = 0.65f + rng.nextFloat() * 0.35f,
                useSecondary = i % 2 == 0,
                twinklePhase = rng.nextFloat() * PI.toFloat() * 2f,
            )
        }
    }

    Canvas(modifier) {
        val p = progress()
        if (p <= 0.001f || p >= 0.999f || size.width <= 1f || size.height <= 1f) return@Canvas

        val vp = buildVibrantRingPalette(palette)
        val origin = Offset(centerX.toPx(), centerY.toPx())
        val maxSpan = hypot(size.width, size.height) * 0.72f
        val minDim = min(size.width, size.height)
        val dirSign = if (direction >= 0) 1f else -1f

        if (p < TenRingsImpactT + 0.04f) {
            val rawT = (p / TenRingsImpactT).coerceIn(0f, 1f)
            val fadeInOut = if (p > TenRingsImpactT) {
                (1f - (p - TenRingsImpactT) / 0.04f).coerceIn(0f, 1f)
            } else {
                ringSmoothstep(0f, 0.18f, rawT)
            }

            // 1. Deep gravitational background aura breathing behind the cover
            val auraIntensity = rawT.pow(1.65f) * fadeInOut
            val auraR = (minDim * (0.45f + 0.42f * rawT)).coerceAtLeast(2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        vp.primary.copy(alpha = 0.38f * auraIntensity),
                        vp.secondary.copy(alpha = 0.22f * auraIntensity),
                        Color.Transparent,
                    ),
                    center = origin,
                    radius = auraR,
                ),
                radius = auraR,
                center = origin,
                blendMode = BlendMode.Plus,
            )

            // 2. 72 Inward-spiraling energy motes & stardust streaks pulled into the center
            for (i in inwardSeeds.indices) {
                val s = inwardSeeds[i]
                val localT = ((rawT - s.delayFrac) / (1f - s.delayFrac)).coerceIn(0f, 1f)
                if (localT <= 0.005f) continue

                val collapse = localT.pow(1.9f)
                val dist = maxSpan * s.startDistFactor * (1f - collapse)
                val theta = s.angle + dirSign * s.swirlRate * (localT * 1.1f + collapse * 1.4f)
                val hx = origin.x + cos(theta) * dist
                val hy = origin.y + sin(theta) * dist

                val lagT = (localT - 0.045f * s.streakScale).coerceAtLeast(0f)
                val lagCollapse = lagT.pow(1.9f)
                val lagDist = maxSpan * s.startDistFactor * (1f - lagCollapse)
                val lagTheta = s.angle + dirSign * s.swirlRate * (lagT * 1.1f + lagCollapse * 1.4f)
                val tx = origin.x + cos(lagTheta) * lagDist
                val ty = origin.y + sin(lagTheta) * lagDist

                val twinkle = 0.55f + 0.45f * sin(rawT * 14f + s.twinklePhase)
                val alpha = (ringSmoothstep(0f, 0.16f, localT) * (1f - ringSmoothstep(0.88f, 1f, localT)) * fadeInOut * twinkle).coerceIn(0f, 1f)
                if (alpha <= 0.01f) continue

                val col = if (s.useSecondary) vp.secondary else vp.primary
                drawLine(
                    color = col.copy(alpha = alpha * 0.62f),
                    start = Offset(tx, ty),
                    end = Offset(hx, hy),
                    strokeWidth = s.sizePx * 1.65f,
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Plus,
                )
                drawCircle(
                    color = vp.hotCore.copy(alpha = alpha * 0.85f),
                    radius = s.sizePx * 0.65f,
                    center = Offset(hx, hy),
                    blendMode = BlendMode.Plus,
                )
            }
        }

        if (p >= TenRingsImpactT) {
            val postT = ((p - TenRingsImpactT) / (1f - TenRingsImpactT)).coerceIn(0f, 1f)

            // 1. Full-screen vibrant atmospheric color surge behind the cover
            val surgeFade = (1f - ringSmoothstep(0.08f, 0.96f, postT)).pow(1.45f)
            if (surgeFade > 0.01f) {
                val surgeR = (minDim * 0.35f + maxSpan * 1.35f * (1f - (1f - postT).pow(2.4f))).coerceAtLeast(2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            vp.hotCore.copy(alpha = 0.30f * surgeFade),
                            vp.primary.copy(alpha = 0.44f * surgeFade),
                            vp.secondary.copy(alpha = 0.24f * surgeFade),
                            Color.Transparent,
                        ),
                        center = origin,
                        radius = surgeR,
                    ),
                    radius = surgeR,
                    center = origin,
                    blendMode = BlendMode.Plus,
                )
            }

            // 2. Soft atmospheric background ripple ring
            if (postT < 0.78f) {
                val rt = postT / 0.78f
                val rippleR = minDim * 0.16f + maxSpan * 1.12f * (1f - (1f - rt).pow(2.6f))
                val rippleAlpha = (1f - rt).pow(1.8f) * 0.38f
                drawCircle(
                    color = vp.primary.copy(alpha = rippleAlpha),
                    radius = rippleR,
                    center = origin,
                    style = Stroke(width = (34.dp.toPx() * (1f - 0.65f * rt)).coerceAtLeast(2f)),
                    blendMode = BlendMode.Plus,
                )
            }

            // 3. 56 Floating post-impact background embers swirling outward & rising gracefully
            for (i in emberSeeds.indices) {
                val e = emberSeeds[i]
                if (postT >= e.lifeEnd) continue
                val et = (postT / e.lifeEnd).coerceIn(0f, 1f)
                val spread = 1f - exp(-et * 3.1f)
                val dist = maxSpan * e.radialSpeed * spread
                val ang = e.angle + e.swirlSpeed * et
                val ex = origin.x + cos(ang) * dist + sin(et * e.wobbleFreq + e.twinklePhase) * e.wobbleAmp
                val ey = origin.y + sin(ang) * dist - size.height * e.riseSpeed * et

                val twinkle = 0.50f + 0.50f * sin(et * 16f + e.twinklePhase)
                val alpha = (ringSmoothstep(0f, 0.10f, et) * (1f - ringSmoothstep(0.45f, 1f, et)) * twinkle).coerceIn(0f, 1f)
                if (alpha <= 0.01f) continue

                val col = if (e.useSecondary) vp.secondary else vp.primary
                drawCircle(
                    color = col.copy(alpha = alpha * 0.52f),
                    radius = e.sizePx * 2.1f,
                    center = Offset(ex, ey),
                    blendMode = BlendMode.Plus,
                )
                drawCircle(
                    color = vp.hotCore.copy(alpha = alpha * 0.90f),
                    radius = e.sizePx * 0.72f,
                    center = Offset(ex, ey),
                    blendMode = BlendMode.Plus,
                )
            }
        }
    }
}

@Composable
private fun TenRingsTransitionOverlay(
    progress: () -> Float,
    direction: Int,
    centerX: Dp,
    centerY: Dp,
    palette: AnimatedSmokePalette,
    modifier: Modifier = Modifier,
) {
    // Pre-allocate deterministic physics seeds once (zero per-frame heap allocations).
    val ringSeeds = remember {
        val rng = Random(10_2026)
        List(TenRingsCount) { i ->
            val baseAngle = (i * (2f * PI.toFloat() / TenRingsCount)) + (rng.nextFloat() - 0.5f) * 0.22f
            RingPhysicsSeed(
                launchAngle = baseAngle,
                radiusScale = 0.88f + rng.nextFloat() * 0.24f,
                startDepthZ = (rng.nextFloat() - 0.45f) * 0.85f,
                angularMomentum = 1.35f + rng.nextFloat() * 0.95f,
                tumbleSpeedX = 2.0f + rng.nextFloat() * 2.4f,
                tumbleSpeedY = 1.7f + rng.nextFloat() * 2.1f,
                initialTiltX = rng.nextFloat() * PI.toFloat() * 2f,
                initialTiltY = rng.nextFloat() * PI.toFloat() * 2f,
                wobbleFreq = 5.5f + rng.nextFloat() * 4.0f,
                wobblePhase = rng.nextFloat() * PI.toFloat() * 2f,
                runeOffset = rng.nextFloat() * 360f,
                metallicBias = 0.88f + rng.nextFloat() * 0.28f,
            )
        }
    }

    val sparkSeeds = remember {
        val rng = Random(140_2026)
        List(TenRingsSparkCount) { i ->
            val theta = (i.toFloat() / TenRingsSparkCount) * PI.toFloat() * 2f + (rng.nextFloat() - 0.5f) * 0.26f
            val elev = (rng.nextFloat() - 0.5f) * 1.20f
            val cosE = cos(elev)
            SparkSeed(
                dirX = cos(theta) * cosE,
                dirY = sin(theta) * cosE,
                dirZ = sin(elev),
                speed = 0.36f + rng.nextFloat() * 1.22f,
                drag = 1.9f + rng.nextFloat() * 2.3f,
                gravity = 0.14f + rng.nextFloat() * 0.26f,
                lengthScale = 0.60f + rng.nextFloat() * 1.15f,
                widthPx = 1.0f + rng.nextFloat() * 2.2f,
                useSecondary = i % 3 == 0,
                twinkleFreq = 14f + rng.nextFloat() * 20f,
                twinklePhase = rng.nextFloat() * PI.toFloat() * 2f,
            )
        }
    }

    val fgEmberSeeds = remember {
        val rng = Random(48_2026)
        List(TenRingsForegroundEmberCount) { i ->
            FloatingEmberSeed(
                angle = (i.toFloat() / TenRingsForegroundEmberCount) * PI.toFloat() * 2f + (rng.nextFloat() - 0.5f) * 0.32f,
                radialSpeed = 0.30f + rng.nextFloat() * 0.72f,
                swirlSpeed = (rng.nextFloat() - 0.5f) * 1.6f,
                riseSpeed = 0.05f + rng.nextFloat() * 0.20f,
                wobbleAmp = 6f + rng.nextFloat() * 18f,
                wobbleFreq = 5f + rng.nextFloat() * 8f,
                sizePx = 1.4f + rng.nextFloat() * 2.4f,
                lifeEnd = 0.72f + rng.nextFloat() * 0.28f,
                useSecondary = i % 3 == 0,
                twinklePhase = rng.nextFloat() * PI.toFloat() * 2f,
            )
        }
    }

    // Reusable scratch arrays for depth-sorting 10 rings & drawing curved plasma trails with zero allocations.
    val ringOrder = remember { IntArray(TenRingsCount) { it } }
    val ringZBuf = remember { FloatArray(TenRingsCount) }
    val ringXBuf = remember { FloatArray(TenRingsCount) }
    val ringYBuf = remember { FloatArray(TenRingsCount) }
    val trailPath = remember { Path() }

    Canvas(modifier) {
        val p = progress()
        if (p <= 0.001f || p >= 0.999f || size.width <= 1f || size.height <= 1f) return@Canvas

        val vp = buildVibrantRingPalette(palette)
        val minDim = min(size.width, size.height)
        val maxSpan = hypot(size.width, size.height) * 0.64f
        val baseRingR = minDim * 0.122f
        val fov = minDim * 1.50f
        val camZ = minDim * 1.65f
        val dirSign = if (direction >= 0) 1f else -1f

        // Damped kinetic screen micro-shake right at collision impact.
        var shakeX = 0f
        var shakeY = 0f
        if (p >= TenRingsImpactT && p < TenRingsImpactT + 0.18f) {
            val st = (p - TenRingsImpactT) / 0.18f
            val decay = exp(-st * 6.8f)
            val amp = 10.dp.toPx() * decay
            shakeX = sin(st * 54f) * amp
            shakeY = cos(st * 46f) * amp * 0.85f
        }

        val originX = centerX.toPx() + shakeX
        val originY = centerY.toPx() + shakeY
        val origin = Offset(originX, originY)

        if (p < TenRingsImpactT + 0.025f) {
            // =================================================================
            // PHASE 1: WEIGHTY ORBITAL & GRAVITATIONAL 10-RING COLLAPSE PHYSICS
            // =================================================================
            val rawT = (p / TenRingsImpactT).coerceIn(0f, 1f)
            // Smooth cinematic entry that builds dramatic gravitational speed into the final lock-in.
            val radialCollapse = 1f - (1f - rawT).pow(1.45f) * (1f - 0.50f * rawT * rawT)
            val remainingDistFrac = (1f - radialCollapse).coerceAtLeast(0f)
            // Elastic pre-impact compression right at the final 8% before fusion.
            val preCompression = if (rawT > 0.90f) {
                val ct = (rawT - 0.90f) / 0.10f
                1f - 0.16f * sin(ct * PI.toFloat())
            } else {
                1f
            }

            // Ambient gravitational singularity glow building at the cover center.
            val buildGlow = rawT.pow(2.2f)
            if (buildGlow > 0.02f) {
                val coreR = (baseRingR * (0.95f + 2.3f * buildGlow)).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            vp.hotCore.copy(alpha = 0.58f * buildGlow),
                            vp.primary.copy(alpha = 0.36f * buildGlow),
                            vp.secondary.copy(alpha = 0.16f * buildGlow),
                            Color.Transparent,
                        ),
                        center = origin,
                        radius = coreR,
                    ),
                    radius = coreR,
                    center = origin,
                    blendMode = BlendMode.Plus,
                )
            }

            // Compute 3D positions for all 10 rings so we can depth-sort (far -> near).
            for (i in 0 until TenRingsCount) {
                val seed = ringSeeds[i]
                // Conservation of angular momentum: orbital swirl builds smoothly as radius shrinks.
                val swirl = dirSign * seed.angularMomentum * (rawT * 1.10f + rawT.pow(3.0f) * 1.65f)
                val harmonicWobble = sin(rawT * seed.wobbleFreq + seed.wobblePhase) * 0.042f * remainingDistFrac
                val dist = maxSpan * (remainingDistFrac + harmonicWobble).coerceAtLeast(0f)
                val theta = seed.launchAngle + swirl
                val x3d = cos(theta) * dist
                val y3d = sin(theta) * dist
                val z3d = seed.startDepthZ * minDim * 0.65f * remainingDistFrac.pow(0.85f)
                ringXBuf[i] = x3d
                ringYBuf[i] = y3d
                ringZBuf[i] = z3d
                ringOrder[i] = i
            }

            // Insertion sort 10 indices back-to-front by Z depth (zero allocations).
            for (i in 1 until TenRingsCount) {
                val idx = ringOrder[i]
                val zVal = ringZBuf[idx]
                var j = i - 1
                while (j >= 0 && ringZBuf[ringOrder[j]] > zVal) {
                    ringOrder[j + 1] = ringOrder[j]
                    j--
                }
                ringOrder[j + 1] = idx
            }

            val phase1Fade = if (p > TenRingsImpactT) {
                (1f - (p - TenRingsImpactT) / 0.025f).coerceIn(0f, 1f)
            } else {
                ringSmoothstep(0f, 0.14f, rawT)
            }

            // Draw crackling magnetic/arcane energy arcs snapping between rings as they converge.
            if (rawT > 0.30f && phase1Fade > 0.05f) {
                val arcStrength = ringSmoothstep(0.30f, 0.96f, rawT) * phase1Fade
                drawArcaneDischarges(
                    origin = origin,
                    ringX = ringXBuf,
                    ringY = ringYBuf,
                    ringZ = ringZBuf,
                    fov = fov,
                    camZ = camZ,
                    time = rawT * 11f,
                    strength = arcStrength,
                    palette = vp,
                )
            }

            // Render each of the 10 forged reflective rings + its curved plasma comet trail & shedding sparks.
            for (k in 0 until TenRingsCount) {
                val idx = ringOrder[k]
                val seed = ringSeeds[idx]
                val x3d = ringXBuf[idx]
                val y3d = ringYBuf[idx]
                val z3d = ringZBuf[idx]

                val persp = (fov / (camZ - z3d).coerceAtLeast(minDim * 0.25f)).coerceIn(0.45f, 2.4f)
                val sx = originX + x3d * persp
                val sy = originY + y3d * persp

                // Curved volumetric plasma comet trail + 4 shedding micro-sparks behind each ring.
                if (remainingDistFrac > 0.03f && phase1Fade > 0.05f) {
                    trailPath.reset()
                    trailPath.moveTo(sx, sy)
                    for (step in 1..6) {
                        val lagT = (rawT - step * 0.028f).coerceAtLeast(0f)
                        val lagCollapse = 1f - (1f - lagT).pow(1.45f) * (1f - 0.50f * lagT * lagT)
                        val lagRem = (1f - lagCollapse).coerceAtLeast(0f)
                        val lagSwirl = dirSign * seed.angularMomentum * (lagT * 1.10f + lagT.pow(3.0f) * 1.65f)
                        val lagDist = maxSpan * lagRem
                        val lagTheta = seed.launchAngle + lagSwirl
                        val lx = cos(lagTheta) * lagDist
                        val ly = sin(lagTheta) * lagDist
                        val lz = seed.startDepthZ * minDim * 0.65f * lagRem.pow(0.85f)
                        val lPersp = (fov / (camZ - lz).coerceAtLeast(minDim * 0.25f)).coerceIn(0.45f, 2.4f)
                        val px = originX + lx * lPersp
                        val py = originY + ly * lPersp
                        trailPath.lineTo(px, py)

                        // Shedding golden/cover-colored micro-sparks along the ring's wake
                        if (step in 2..5) {
                            val jitterAngle = seed.wobblePhase + step * 2.4f + rawT * 9f
                            val spreadPx = (5f + step * 4.5f) * lPersp
                            val mx = px + cos(jitterAngle) * spreadPx
                            val my = py + sin(jitterAngle) * spreadPx
                            val moteAlpha = phase1Fade * (1f - step * 0.16f) * (0.45f + 0.55f * rawT)
                            drawCircle(
                                color = vp.hotCore.copy(alpha = moteAlpha.coerceIn(0f, 1f)),
                                radius = (1.6f * lPersp).coerceAtLeast(0.8f),
                                center = Offset(mx, my),
                                blendMode = BlendMode.Plus,
                            )
                        }
                    }
                    val trailAlpha = phase1Fade * (0.26f + 0.64f * rawT)
                    drawPath(
                        path = trailPath,
                        color = vp.primary.copy(alpha = trailAlpha * 0.40f),
                        style = Stroke(width = 16.dp.toPx() * persp * (0.6f + 0.4f * rawT), cap = StrokeCap.Round),
                        blendMode = BlendMode.Plus,
                    )
                    drawPath(
                        path = trailPath,
                        color = vp.hotCore.copy(alpha = trailAlpha * 0.74f),
                        style = Stroke(width = 3.2.dp.toPx() * persp, cap = StrokeCap.Round),
                        blendMode = BlendMode.Plus,
                    )
                }

                // Tumble accelerates smoothly as the rings whip toward collision.
                val tumbleAccel = 1f + rawT * rawT * 1.65f
                val tiltX = seed.initialTiltX + rawT * seed.tumbleSpeedX * tumbleAccel
                val tiltY = seed.initialTiltY + rawT * seed.tumbleSpeedY * tumbleAccel
                val foreshorten = (0.34f + 0.66f * abs(cos(tiltX))).coerceIn(0.30f, 1.0f)
                val rotDeg = (tiltY * 180f / PI.toFloat()) * dirSign
                val ringR = baseRingR * seed.radiusScale * persp * (0.76f + 0.28f * rawT) * preCompression
                val runeSpinDeg = seed.runeOffset + rawT * 420f * dirSign
                val lightAngleRad = rawT * 6.2f + idx * 0.62f

                drawForgedTenRing(
                    center = Offset(sx, sy),
                    radius = ringR,
                    foreshorten = foreshorten,
                    rotationDeg = rotDeg,
                    runeSpinDeg = runeSpinDeg,
                    lightAngleRad = lightAngleRad,
                    thickness = (8.8.dp.toPx() * persp * seed.metallicBias).coerceAtLeast(3.5f),
                    extrudeDepth = (1.0f - foreshorten) * 7.8.dp.toPx() * persp,
                    energyCharge = (0.58f + 0.54f * rawT),
                    alpha = phase1Fade,
                    palette = vp,
                )
            }
        }

        if (p >= TenRingsImpactT) {
            // =================================================================
            // PHASE 2 & 3: ELASTIC REBOUND IMPACT -> WEIGHTY 3D CAMERA FLYBY
            // =================================================================
            val postT = ((p - TenRingsImpactT) / (1f - TenRingsImpactT)).coerceIn(0f, 1f)

            // 1. Blinding fusion flash, anamorphic horizontal lens flare, & dual shockwaves.
            drawImpactFlareAndWaves(
                origin = origin,
                postT = postT,
                baseRingR = baseRingR,
                minDim = minDim,
                palette = vp,
            )

            // 2. 140 Ballistic 3D Sparks with air drag & gravity drop.
            drawBallisticSparks(
                origin = origin,
                postT = postT,
                minDim = minDim,
                fov = fov,
                camZ = camZ,
                seeds = sparkSeeds,
                palette = vp,
            )

            // 3. 48 Foreground swirling glowing embers floating outward as the big ring rushes in.
            for (i in fgEmberSeeds.indices) {
                val e = fgEmberSeeds[i]
                if (postT >= e.lifeEnd) continue
                val et = (postT / e.lifeEnd).coerceIn(0f, 1f)
                val spread = 1f - exp(-et * 2.6f)
                val dist = minDim * 0.95f * e.radialSpeed * spread
                val ang = e.angle + e.swirlSpeed * et
                val ex = origin.x + cos(ang) * dist + sin(et * e.wobbleFreq + e.twinklePhase) * e.wobbleAmp
                val ey = origin.y + sin(ang) * dist - minDim * 0.22f * e.riseSpeed * et
                val twinkle = 0.55f + 0.45f * sin(et * 18f + e.twinklePhase)
                val alpha = (ringSmoothstep(0f, 0.08f, et) * (1f - ringSmoothstep(0.48f, 1f, et)) * twinkle).coerceIn(0f, 1f)
                if (alpha <= 0.01f) continue

                val col = if (e.useSecondary) vp.secondary else vp.primary
                drawCircle(
                    color = col.copy(alpha = alpha * 0.65f),
                    radius = e.sizePx * 1.9f,
                    center = Offset(ex, ey),
                    blendMode = BlendMode.Plus,
                )
                drawCircle(
                    color = vp.hotCore.copy(alpha = alpha * 0.95f),
                    radius = e.sizePx * 0.65f,
                    center = Offset(ex, ey),
                    blendMode = BlendMode.Plus,
                )
            }

            // 4. The single fused supercharged forged 3D ring:
            //    - First 22%: physical elastic compression & damped recoil spring bounce.
            //    - Next 78%: smooth, weighty 3D perspective rush toward the camera lens, then natural dissolve.
            val elasticBounce = if (postT < 0.24f) {
                val bt = postT / 0.24f
                1f - 0.24f * exp(-bt * 4.2f) * cos(bt * PI.toFloat() * 2.2f)
            } else {
                1f
            }

            val rushProgress = ringSmoothstep(0.06f, 1.0f, postT).pow(2.15f)
            val ringZ = camZ * 0.90f * rushProgress
            val flyPersp = (fov / (camZ - ringZ).coerceAtLeast(minDim * 0.14f)).coerceIn(0.9f, 11.5f)
            val unifiedR = baseRingR * 1.20f * flyPersp * elasticBounce

            val flyTilt = (0.64f + 0.34f * ringSmoothstep(0.0f, 0.78f, postT)).coerceIn(0.60f, 0.98f)
            val flyRotDeg = (-18f + postT * 96f) * dirSign
            val flyRuneSpinDeg = postT * 620f * dirSign
            val flyLightAngle = postT * 9.2f

            val unifiedAlpha = (1f - ringSmoothstep(0.58f, 0.98f, postT)).coerceIn(0f, 1f)
            val superCharge = (1.38f - 0.36f * postT).coerceAtLeast(0.82f)

            if (unifiedAlpha > 0.005f) {
                if (postT > 0.12f && postT < 0.88f) {
                    for (ghost in 1..2) {
                        val ghostScale = 1f - ghost * 0.09f * rushProgress
                        drawForgedTenRing(
                            center = origin,
                            radius = unifiedR * ghostScale,
                            foreshorten = flyTilt,
                            rotationDeg = flyRotDeg - ghost * 7f * dirSign,
                            runeSpinDeg = flyRuneSpinDeg - ghost * 30f * dirSign,
                            lightAngleRad = flyLightAngle - ghost * 0.35f,
                            thickness = (11.dp.toPx() * (1f + 1.35f * rushProgress)).coerceAtMost(42.dp.toPx()),
                            extrudeDepth = 0f,
                            energyCharge = superCharge * 0.65f,
                            alpha = unifiedAlpha * (0.24f / ghost),
                            palette = vp,
                        )
                    }
                }

                drawForgedTenRing(
                    center = origin,
                    radius = unifiedR,
                    foreshorten = flyTilt,
                    rotationDeg = flyRotDeg,
                    runeSpinDeg = flyRuneSpinDeg,
                    lightAngleRad = flyLightAngle,
                    thickness = (12.dp.toPx() * (1f + 1.65f * rushProgress)).coerceAtMost(48.dp.toPx()),
                    extrudeDepth = (1f - flyTilt) * 14.dp.toPx() * (1f + rushProgress),
                    energyCharge = superCharge,
                    alpha = unifiedAlpha,
                    palette = vp,
                )
            }
        }
    }
}

/**
 * Renders a single hyper-realistic 3D-projected Marvel Ten Rings forged bangle:
 * - Multi-layer vibrant additive optical bloom
 * - 3D forged iron side-wall extrusion
 * - Multi-light anisotropic chrome/metallic reflections (rotating sweep gradient)
 * - Dual chamfered reflective bevel rims (inner + outer specular catch-lights)
 * - Recessed glowing Shang-Chi geometric runes & nano-filigree ticks
 * - Moving diamond specular glint flashes along the polished bevels
 */
private fun DrawScope.drawForgedTenRing(
    center: Offset,
    radius: Float,
    foreshorten: Float,
    rotationDeg: Float,
    runeSpinDeg: Float,
    lightAngleRad: Float,
    thickness: Float,
    extrudeDepth: Float,
    energyCharge: Float,
    alpha: Float,
    palette: VibrantRingPalette,
) {
    if (alpha <= 0.008f || radius <= 2f) return
    val clampedCharge = energyCharge.coerceIn(0.4f, 1.5f)
    val safeR = radius.coerceAtLeast(2f)

    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = rotationDeg, pivot = Offset.Zero)
        scale(scaleX = 1f, scaleY = foreshorten, pivot = Offset.Zero)
    }) {
        // 1. Vibrant Multi-Pass Optical Bloom (low-GPU additive plasma halo)
        drawCircle(
            color = palette.primary.copy(alpha = (0.16f * clampedCharge * alpha).coerceIn(0f, 0.55f)),
            radius = safeR,
            center = Offset.Zero,
            style = Stroke(width = thickness * 4.4f),
            blendMode = BlendMode.Plus,
        )
        drawCircle(
            color = palette.secondary.copy(alpha = (0.26f * clampedCharge * alpha).coerceIn(0f, 0.70f)),
            radius = safeR,
            center = Offset.Zero,
            style = Stroke(width = thickness * 2.5f),
            blendMode = BlendMode.Plus,
        )
        drawCircle(
            color = palette.primary.copy(alpha = (0.48f * clampedCharge * alpha).coerceIn(0f, 0.85f)),
            radius = safeR,
            center = Offset.Zero,
            style = Stroke(width = thickness * 1.45f),
            blendMode = BlendMode.Plus,
        )

        // 2. 3D Bangle Cylinder Side-Wall Extrusion (physical thickness when tilted in 3D)
        if (extrudeDepth > 0.8f) {
            val sideOffset = Offset(0f, extrudeDepth)
            drawCircle(
                color = palette.forgedMetalDark.copy(alpha = (0.94f * alpha).coerceIn(0f, 1f)),
                radius = safeR,
                center = sideOffset,
                style = Stroke(width = thickness * 1.04f),
            )
            drawCircle(
                color = palette.primary.copy(alpha = (0.34f * alpha).coerceIn(0f, 0.75f)),
                radius = safeR,
                center = sideOffset,
                style = Stroke(width = thickness * 0.28f),
                blendMode = BlendMode.Plus,
            )
        }

        // 3. Forged Brushed Alloy Body with Dynamic Multi-Light Anisotropic Reflections
        val sweepRotDeg = (lightAngleRad * 57.2958f) % 360f
        withTransform({
            rotate(degrees = sweepRotDeg, pivot = Offset.Zero)
        }) {
            val metallicBrush = Brush.sweepGradient(
                0.00f to palette.forgedMetalDark.copy(alpha = alpha),
                0.11f to palette.forgedMetalMid.copy(alpha = alpha),
                0.18f to palette.chromeSpec.copy(alpha = alpha),
                0.24f to palette.primary.copy(alpha = alpha * 0.92f),
                0.35f to palette.forgedMetalDark.copy(alpha = alpha),
                0.52f to palette.forgedMetalMid.copy(alpha = alpha),
                0.60f to Color.White.copy(alpha = alpha),
                0.66f to palette.secondary.copy(alpha = alpha * 0.90f),
                0.79f to palette.forgedMetalDark.copy(alpha = alpha),
                0.90f to palette.chromeSpec.copy(alpha = alpha * 0.82f),
                1.00f to palette.forgedMetalDark.copy(alpha = alpha),
                center = Offset.Zero,
            )
            drawCircle(
                brush = metallicBrush,
                radius = safeR,
                center = Offset.Zero,
                style = Stroke(width = thickness),
            )

            // Outer chamfered specular bevel reflection
            val outerBevelR = safeR + thickness * 0.44f
            drawCircle(
                brush = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.14f to palette.chromeSpec.copy(alpha = 0.88f * alpha),
                    0.22f to Color.White.copy(alpha = 0.98f * alpha),
                    0.30f to palette.primary.copy(alpha = 0.55f * alpha),
                    0.46f to Color.Transparent,
                    0.58f to Color.White.copy(alpha = 0.92f * alpha),
                    0.68f to palette.secondary.copy(alpha = 0.65f * alpha),
                    0.82f to Color.Transparent,
                    1.00f to Color.Transparent,
                    center = Offset.Zero,
                ),
                radius = outerBevelR,
                center = Offset.Zero,
                style = Stroke(width = (thickness * 0.18f).coerceAtLeast(1.2f)),
                blendMode = BlendMode.Plus,
            )

            // Inner chamfered specular bevel reflection
            val innerBevelR = (safeR - thickness * 0.44f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.sweepGradient(
                    0.00f to palette.primary.copy(alpha = 0.55f * alpha),
                    0.12f to Color.Transparent,
                    0.34f to palette.chromeSpec.copy(alpha = 0.85f * alpha),
                    0.42f to Color.White.copy(alpha = 0.96f * alpha),
                    0.52f to Color.Transparent,
                    0.78f to palette.primary.copy(alpha = 0.78f * alpha),
                    0.88f to Color.White.copy(alpha = 0.85f * alpha),
                    1.00f to palette.primary.copy(alpha = 0.55f * alpha),
                    center = Offset.Zero,
                ),
                radius = innerBevelR,
                center = Offset.Zero,
                style = Stroke(width = (thickness * 0.16f).coerceAtLeast(1.0f)),
                blendMode = BlendMode.Plus,
            )
        }

        // 4. Carved Glowing Shang-Chi Runes & Recessed Nano-Filigree Channel
        val runeCount = 12
        val stepDeg = 360f / runeCount
        val arcTopLeft = Offset(-safeR, -safeR)
        val arcSize = Size(safeR * 2f, safeR * 2f)
        val runeGlowW = (thickness * 0.52f).coerceAtLeast(2.2f)
        val runeCoreW = (thickness * 0.22f).coerceAtLeast(1.1f)

        drawCircle(
            color = Color.Black.copy(alpha = 0.55f * alpha),
            radius = safeR,
            center = Offset.Zero,
            style = Stroke(width = thickness * 0.42f),
        )

        for (r in 0 until runeCount) {
            val startDeg = runeSpinDeg + r * stepDeg
            val runeSweep = if (r % 2 == 0) stepDeg * 0.56f else stepDeg * 0.38f
            val runeColor = if (r % 3 == 0) palette.secondary else palette.primary

            drawArc(
                color = runeColor.copy(alpha = (0.85f * clampedCharge * alpha).coerceIn(0f, 1f)),
                startAngle = startDeg,
                sweepAngle = runeSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = runeGlowW, cap = StrokeCap.Butt),
                blendMode = BlendMode.Plus,
            )
            drawArc(
                color = palette.hotCore.copy(alpha = (0.96f * alpha).coerceIn(0f, 1f)),
                startAngle = startDeg + 1.5f,
                sweepAngle = (runeSweep - 3f).coerceAtLeast(2f),
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = runeCoreW, cap = StrokeCap.Round),
                blendMode = BlendMode.Plus,
            )

            val tickRad = Math.toRadians((startDeg - 4.5f).toDouble()).toFloat()
            val tc = cos(tickRad)
            val ts = sin(tickRad)
            val innerTick = safeR - thickness * 0.36f
            val outerTick = safeR + thickness * 0.36f
            drawLine(
                color = palette.hotCore.copy(alpha = 0.72f * alpha),
                start = Offset(tc * innerTick, ts * innerTick),
                end = Offset(tc * outerTick, ts * outerTick),
                strokeWidth = (thickness * 0.10f).coerceAtLeast(0.9f),
                blendMode = BlendMode.Plus,
            )
        }

        // 5. Razor-Sharp Specular Star-Glint Reflections on the Polished Bevels
        val glintIntensity = (0.65f + 0.35f * sin(lightAngleRad * 2.5f)) * alpha
        if (glintIntensity > 0.12f) {
            for (g in 0..1) {
                val gRad = lightAngleRad + g * PI.toFloat() + 0.55f
                val gx = cos(gRad) * (safeR + thickness * 0.38f)
                val gy = sin(gRad) * (safeR + thickness * 0.38f)
                val glintLen = thickness * (1.45f + 0.55f * g)
                val tangentX = -sin(gRad) * glintLen
                val tangentY = cos(gRad) * glintLen
                val normalX = cos(gRad) * (glintLen * 0.42f)
                val normalY = sin(gRad) * (glintLen * 0.42f)

                drawLine(
                    color = Color.White.copy(alpha = (0.95f * glintIntensity).coerceIn(0f, 1f)),
                    start = Offset(gx - tangentX, gy - tangentY),
                    end = Offset(gx + tangentX, gy + tangentY),
                    strokeWidth = (thickness * 0.18f).coerceAtLeast(1.4f),
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Plus,
                )
                drawLine(
                    color = palette.hotCore.copy(alpha = (0.78f * glintIntensity).coerceIn(0f, 1f)),
                    start = Offset(gx - normalX, gy - normalY),
                    end = Offset(gx + normalX, gy + normalY),
                    strokeWidth = (thickness * 0.13f).coerceAtLeast(1.1f),
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Plus,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.90f * glintIntensity).coerceIn(0f, 1f)),
                            palette.primary.copy(alpha = (0.45f * glintIntensity).coerceIn(0f, 1f)),
                            Color.Transparent,
                        ),
                        center = Offset(gx, gy),
                        radius = (thickness * 1.35f).coerceAtLeast(2f),
                    ),
                    radius = (thickness * 1.35f).coerceAtLeast(2f),
                    center = Offset(gx, gy),
                    blendMode = BlendMode.Plus,
                )
            }
        }
    }
}

/**
 * Crackling magnetic/arcane discharge filaments snapping between converging rings right before impact.
 */
private fun DrawScope.drawArcaneDischarges(
    origin: Offset,
    ringX: FloatArray,
    ringY: FloatArray,
    ringZ: FloatArray,
    fov: Float,
    camZ: Float,
    time: Float,
    strength: Float,
    palette: VibrantRingPalette,
) {
    val minDim = min(size.width, size.height)
    for (i in 0 until TenRingsCount) {
        val next = (i + 1) % TenRingsCount
        val p1 = (fov / (camZ - ringZ[i]).coerceAtLeast(minDim * 0.25f)).coerceIn(0.45f, 2.4f)
        val p2 = (fov / (camZ - ringZ[next]).coerceAtLeast(minDim * 0.25f)).coerceIn(0.45f, 2.4f)
        val a = Offset(origin.x + ringX[i] * p1, origin.y + ringY[i] * p1)
        val b = Offset(origin.x + ringX[next] * p2, origin.y + ringY[next] * p2)
        val mid = Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
        val jitter = sin(time * 7.3f + i * 2.1f) * 14.dp.toPx() * strength
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val kink = Offset(mid.x + nx * jitter, mid.y + ny * jitter)
        val flicker = (0.45f + 0.55f * abs(sin(time * 11.7f + i * 3.7f))) * strength

        drawLine(
            color = palette.primary.copy(alpha = 0.42f * flicker),
            start = a,
            end = kink,
            strokeWidth = 4.2.dp.toPx(),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Plus,
        )
        drawLine(
            color = palette.primary.copy(alpha = 0.42f * flicker),
            start = kink,
            end = b,
            strokeWidth = 4.2.dp.toPx(),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Plus,
        )
        drawLine(
            color = palette.hotCore.copy(alpha = 0.88f * flicker),
            start = a,
            end = kink,
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Plus,
        )
        drawLine(
            color = palette.hotCore.copy(alpha = 0.88f * flicker),
            start = kink,
            end = b,
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Plus,
        )
    }
}

/**
 * Collision impact VFX: blinding core flash, anamorphic horizontal lens flare,
 * and dual expanding kinetic shockwaves.
 */
private fun DrawScope.drawImpactFlareAndWaves(
    origin: Offset,
    postT: Float,
    baseRingR: Float,
    minDim: Float,
    palette: VibrantRingPalette,
) {
    if (postT < 0.48f) {
        val ft = postT / 0.48f
        val flashAlpha = (1f - ft).pow(2.1f)
        val flashR = (baseRingR * (1.8f + ft * 6.8f)).coerceAtLeast(2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.98f * flashAlpha).coerceIn(0f, 1f)),
                    palette.hotCore.copy(alpha = (0.86f * flashAlpha).coerceIn(0f, 1f)),
                    palette.primary.copy(alpha = (0.52f * flashAlpha).coerceIn(0f, 1f)),
                    palette.secondary.copy(alpha = (0.20f * flashAlpha).coerceIn(0f, 1f)),
                    Color.Transparent,
                ),
                center = origin,
                radius = flashR,
            ),
            radius = flashR,
            center = origin,
            blendMode = BlendMode.Plus,
        )
    }

    if (postT < 0.56f) {
        val lt = postT / 0.56f
        val flareAlpha = (1f - lt).pow(1.75f)
        val halfW = size.width * (0.48f + 0.36f * (1f - (1f - lt).pow(3f)))
        val flareBrush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                palette.secondary.copy(alpha = 0.42f * flareAlpha),
                palette.primary.copy(alpha = 0.85f * flareAlpha),
                Color.White.copy(alpha = 0.98f * flareAlpha),
                palette.primary.copy(alpha = 0.85f * flareAlpha),
                palette.secondary.copy(alpha = 0.42f * flareAlpha),
                Color.Transparent,
            ),
            startX = origin.x - halfW,
            endX = origin.x + halfW,
        )
        drawLine(
            brush = flareBrush,
            start = Offset(origin.x - halfW, origin.y),
            end = Offset(origin.x + halfW, origin.y),
            strokeWidth = (18.dp.toPx() * (1f - 0.55f * lt)).coerceAtLeast(2f),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Plus,
        )
        drawLine(
            brush = flareBrush,
            start = Offset(origin.x - halfW * 0.92f, origin.y),
            end = Offset(origin.x + halfW * 0.92f, origin.y),
            strokeWidth = (3.2.dp.toPx() * (1f - 0.45f * lt)).coerceAtLeast(1f),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Plus,
        )
    }

    if (postT < 0.72f) {
        val wt = postT / 0.72f
        val easeOut = 1f - (1f - wt).pow(3.2f)
        val waveAlpha = (1f - wt).pow(1.65f)

        val wave1R = baseRingR * 0.95f + minDim * 0.95f * easeOut
        drawCircle(
            color = palette.primary.copy(alpha = 0.58f * waveAlpha),
            radius = wave1R,
            center = origin,
            style = Stroke(width = (16.dp.toPx() * (1f - 0.72f * wt)).coerceAtLeast(1.5f)),
            blendMode = BlendMode.Plus,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.90f * waveAlpha),
            radius = wave1R,
            center = origin,
            style = Stroke(width = (2.8.dp.toPx() * (1f - 0.55f * wt)).coerceAtLeast(0.8f)),
            blendMode = BlendMode.Plus,
        )

        val wave2R = baseRingR * 0.75f + minDim * 0.68f * (1f - (1f - wt).pow(2.2f))
        drawCircle(
            color = palette.secondary.copy(alpha = 0.46f * waveAlpha),
            radius = wave2R,
            center = origin,
            style = Stroke(width = (22.dp.toPx() * (1f - 0.65f * wt)).coerceAtLeast(2f)),
            blendMode = BlendMode.Plus,
        )
    }
}

/**
 * 140 Ballistic 3D Sparks bursting from the collision plane with air-drag deceleration,
 * gravity drop, perspective depth scaling, and glowing velocity-stretched tails.
 */
private fun DrawScope.drawBallisticSparks(
    origin: Offset,
    postT: Float,
    minDim: Float,
    fov: Float,
    camZ: Float,
    seeds: List<SparkSeed>,
    palette: VibrantRingPalette,
) {
    if (postT >= 0.92f) return
    val tSec = postT * (TenRingsDurationSec * (1f - TenRingsImpactT))
    val globalFade = (1f - ringSmoothstep(0.45f, 0.92f, postT)).coerceIn(0f, 1f)
    if (globalFade <= 0.01f) return

    val baseSpeedPx = minDim * 1.15f
    val gravityPx = minDim * 0.48f

    for (i in seeds.indices) {
        val s = seeds[i]
        val dragFactor = (1f - exp(-s.drag * tSec)) / s.drag
        val instVelFactor = exp(-s.drag * tSec)
        val dist = baseSpeedPx * s.speed * dragFactor

        val x3d = s.dirX * dist
        val y3d = s.dirY * dist + 0.5f * gravityPx * s.gravity * tSec * tSec
        val z3d = s.dirZ * dist * 0.72f

        val persp = (fov / (camZ - z3d).coerceAtLeast(minDim * 0.20f)).coerceIn(0.45f, 3.2f)
        val headX = origin.x + x3d * persp
        val headY = origin.y + y3d * persp

        val tailDt = 0.032f * s.lengthScale
        val vx = s.dirX * baseSpeedPx * s.speed * instVelFactor
        val vy = s.dirY * baseSpeedPx * s.speed * instVelFactor + gravityPx * s.gravity * tSec
        val tailX = headX - vx * tailDt * persp
        val tailY = headY - vy * tailDt * persp

        val twinkle = 0.65f + 0.35f * sin(tSec * s.twinkleFreq + s.twinklePhase)
        val sparkAlpha = (globalFade * twinkle).coerceIn(0f, 1f)
        val col = if (s.useSecondary) palette.secondary else palette.primary

        drawLine(
            color = col.copy(alpha = sparkAlpha * 0.58f),
            start = Offset(tailX, tailY),
            end = Offset(headX, headY),
            strokeWidth = (s.widthPx * 2.4f * persp).coerceAtLeast(1.8f),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Plus,
        )
        drawLine(
            color = palette.hotCore.copy(alpha = sparkAlpha * 0.96f),
            start = Offset(tailX, tailY),
            end = Offset(headX, headY),
            strokeWidth = (s.widthPx * 0.85f * persp).coerceAtLeast(0.8f),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Plus,
        )
    }
}
