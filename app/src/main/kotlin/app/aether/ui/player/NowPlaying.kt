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
import kotlin.math.cos
import kotlin.math.exp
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
    // The same colours, richer, for the dial's smoke, thunder, glyph lighting, marks and glass.
    val dialColours = remember(smokePalette) {
        AnimatedSmokePalette(
            derivedStateOf { richColour(smokePalette.primary, 0.84f) },
            derivedStateOf { richColour(smokePalette.secondary, 0.84f) },
            derivedStateOf { richColour(smokePalette.highlight, 0.58f) },
        )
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
                // Hyper-realistic volumetric cover-colored smoke billowing strictly along the played arc under the dial.
                DialSmokeBackdrop(
                    position = dialPosition,
                    durationMs = state.durationMs,
                    dialRadius = stage.dialRadius,
                    dialPivotY = stage.dialPivotY,
                    palette = dialColours,
                    running = shown && state.isPlaying && !still && !lyricsUp,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = grown(Growth::ground) },
                )
                // Hyper-realistic Thor-entry thunder: strikes in the cover's colours on every song change.
                ThorEntryThunder(
                    trackId = track.id.value,
                    primary = dialColours.primary,
                    secondary = dialColours.secondary,
                    highlight = dialColours.highlight,
                    active = shown && !lyricsUp,
                    modifier = Modifier.fillMaxSize(),
                )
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
                            } else Modifier,
                        ),
                )
                if (window != null) {
                    Spacer(
                        Modifier
                            .at(printSpot)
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
                        // reacting to play, pause, and song changes (clean LED glow, no bottom smoke).
                        BottomGlyphLighting(
                            trackId = track.id.value,
                            playing = state.isPlaying || state.status == PlaybackStatus.BUFFERING || state.status == PlaybackStatus.LOADING,
                            bottomInset = bottom,
                            palette = dialColours,
                            active = shown && !lyricsUp,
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
        heard.sampleRateHz?.let { add("%.1f kHz".format(it / 1000f).replace(".0 ", " ")) }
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

    BoxWithConstraints(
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
                // Coloured light from the smoke, caught just inside the rim.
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
 * Hyper-realistic AGSL GPU volumetric smoke shader beneath and curling out from under the dial:
 * - Two-stage double-domain-warped curl turbulence (rolling billows + fine wispy tendrils)
 * - Beer-Lambert optical self-shadowing & forward-scattering backlit rim illumination
 * - Dual parallax depth layers colored strictly by the album thumbnail palette
 * - Soft feathered under-dial base spill so it emerges organically from beneath the metal rim
 */
private const val VOLUMETRIC_SMOKE_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float iProgress;
uniform float2 iPivot;
uniform float iDialRadius;
uniform float3 iColor1;
uniform float3 iColor2;
uniform float3 iColor3;

float2 rot(float2 p) {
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

float fbm5(float2 p) {
    float v = 0.0;
    float a = 0.52;
    for (int i = 0; i < 5; i++) {
        v += a * noise(p);
        p = rot(p) * 2.04 + float2(17.1, 31.7);
        a *= 0.49;
    }
    return v;
}

float fbm4(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = rot(p) * 2.02 + float2(11.3, 23.9);
        a *= 0.5;
    }
    return v;
}

// Soft curl-like swirl vector derived from orthogonal noise offsets
float2 curlFlow(float2 p, float t) {
    float n1 = fbm4(p + float2(t * 0.09, -t * 0.14));
    float n2 = fbm4(p + float2(5.2 - t * 0.07, 1.3 + t * 0.11));
    return float2(n1 - 0.5, n2 - 0.5) * 2.0;
}

half4 main(float2 fragCoord) {
    float2 d = fragCoord - iPivot;
    float dist = max(length(d), 0.001);
    float scale = max(min(iResolution.x, iResolution.y), 1.0);

    // Keep the inside of the dial glass clean while allowing a soft realistic spill right at & under the rim
    float innerEdge = smoothstep(iDialRadius - scale * 0.014, iDialRadius + scale * 0.010, dist);
    // Feather gracefully below the pivot baseline instead of a hard razor cutoff
    float belowMask = 1.0 - smoothstep(0.0, scale * 0.085, fragCoord.y - iPivot.y);
    float geomMask = innerEdge * belowMask;
    if (geomMask <= 0.001) {
        return half4(0.0);
    }

    float2 radialDir = d / dist;
    float outDist = max(dist - iDialRadius, 0.0);
    float h = outDist / scale;
    float2 uv = d / scale;
    float arcT = clamp(atan(-d.y, -d.x) / 3.14159265, 0.0, 1.0);

    // Buoyancy rises upward and flares gently outward around the domed dial housing
    float2 advect = float2(0.0, iTime * 0.115) - radialDir * (iTime * 0.055);
    float2 pBase = uv * 2.45 + advect;

    // Stage 1 + Stage 2 double domain warp for authentic rolling smoke eddies & wispy filaments
    float2 q = curlFlow(pBase, iTime);
    float2 r = curlFlow(pBase * 1.45 + 1.15 * q + float2(2.7, -4.1), iTime * 1.25);

    // Dense rolling core volume
    float fCore = fbm5(pBase * 1.25 + 1.18 * q + 0.65 * r);
    // Fine high-frequency silk tendrils & curling smoke edges
    float fWispRaw = fbm4(pBase * 2.75 + 1.65 * r - float2(0.0, iTime * 0.16));
    float fWisp = 1.0 - abs(fWispRaw * 2.0 - 1.0);
    fWisp = pow(max(fWisp, 0.0001), 2.2);

    float coreDensity = smoothstep(0.24, 0.80, fCore);
    float wispDensity = smoothstep(0.18, 0.88, fWisp) * (0.45 + 0.55 * coreDensity);
    float totalDensity = clamp(coreDensity * 0.78 + wispDensity * 0.42, 0.0, 1.0);

    // Volumetric Beer-Lambert self-shadowing: sample optical thickness toward the bright dial rim
    float2 lightStep = radialDir * 0.11;
    float fCloser = fbm4((pBase - lightStep) * 1.25 + 1.18 * q + 0.65 * r);
    float opticalShadow = clamp((fCloser - fCore) * 3.8, -0.5, 1.0);
    float transmittance = exp(-max(opticalShadow, 0.0) * 1.85);
    // Silver-lining forward scatter along thin billow crests facing the rim
    float scatterCrest = clamp((fCore - fCloser) * 3.2 + 0.35, 0.0, 1.0) * (0.4 + 0.6 * wispDensity);

    // Strictly follow the played arc of the dial: full billowing volume up to the playhead, zero on unplayed side
    float playedBoost = (1.0 - smoothstep(iProgress - 0.035, iProgress + 0.065, arcT)) * smoothstep(0.0, 0.012, iProgress);
    float arcWeight = playedBoost;
    float tipSoftness = smoothstep(0.0, 0.05, arcT) * 0.30 + 0.70;

    // Height dissipation: thick & velvety near the rim, curling into gossamer wisps higher up
    float mainPlume = exp(-h * 4.9) * (1.0 - smoothstep(0.32, 0.56, h));
    float highTendrils = exp(-h * 2.9) * (1.0 - smoothstep(0.38, 0.64, h)) * wispDensity * 0.42;
    // Tight backlit glowing cushion right under the metal dial rim
    float rimGlow = exp(-outDist / max(scale * 0.026, 3.0));

    float smokeMass = (mainPlume * (0.20 + 0.98 * totalDensity) + highTendrils);
    float alpha = clamp((smokeMass * 0.88 + rimGlow * 0.44) * arcWeight * tipSoftness * geomMask, 0.0, 0.86);

    // Thumbnail-driven volumetric color grading:
    // deep cool/secondary shadows in dense undersides, vibrant primary body, luminous highlight rims
    float colorMix = smoothstep(-0.55, 0.55, q.x * 0.7 + r.y * 0.5);
    float3 shadowTint = iColor2 * 0.52;
    float3 bodyCol = mix(iColor1, iColor2, colorMix);
    float3 litCol = mix(shadowTint, bodyCol, clamp(0.28 + 0.72 * transmittance, 0.0, 1.0));

    // Subsurface forward-scattering highlight on thin smoke curls & near the rim
    float rimLight = clamp(rimGlow * 0.78 + pow(max(scatterCrest, 0.0001), 2.1) * 0.48, 0.0, 1.0);
    litCol = mix(litCol, iColor3, rimLight);
    // Warm incandescent micro-lift right at the rim contact line
    litCol += iColor3 * rimGlow * playedBoost * 0.18;

    // Subtle per-pixel dithering eliminates OLED gradient banding
    alpha = clamp(alpha + (hash21(fragCoord + fract(iTime) * 19.0) - 0.5) / 170.0 * step(0.003, alpha), 0.0, 0.86);
    return half4(clamp(litCol, 0.0, 1.0) * alpha, alpha);
}
"""

private data class FallbackPuffSpec(
    val anchor: Float,
    val speed: Float,
    val phase: Float,
    val heightFactor: Float,
    val widthFactor: Float,
    val useSecondary: Boolean,
)

private val FALLBACK_PUFFS = listOf(
    FallbackPuffSpec(0.06f, 0.45f, 0.3f, 0.50f, 0.58f, false),
    FallbackPuffSpec(0.18f, 0.38f, 1.5f, 0.64f, 0.62f, true),
    FallbackPuffSpec(0.31f, 0.52f, 2.7f, 0.74f, 0.60f, false),
    FallbackPuffSpec(0.45f, 0.41f, 4.1f, 0.80f, 0.64f, true),
    FallbackPuffSpec(0.58f, 0.48f, 5.2f, 0.76f, 0.60f, false),
    FallbackPuffSpec(0.72f, 0.39f, 1.9f, 0.66f, 0.58f, true),
    FallbackPuffSpec(0.85f, 0.46f, 3.6f, 0.56f, 0.56f, false),
    FallbackPuffSpec(0.94f, 0.42f, 4.8f, 0.48f, 0.52f, true),
)

/**
 * Full-screen hyper-realistic volumetric smoke billowing from under & around [ClockDial] in the
 * song thumbnail's extracted colors.
 */
@Composable
private fun DialSmokeBackdrop(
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

    val smokeLayer = rememberGraphicsLayer()
    val smokeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(VOLUMETRIC_SMOKE_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val smokeBrush = remember(smokeShader) {
        smokeShader?.let { ShaderBrush(it) }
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && smokeShader != null && smokeBrush != null) {
            // Render volumetric smoke into a 0.5x offscreen GPU texture, then hardware-bilinear
            // upscale to full screen for locked 120Hz frame pacing.
            val renderScale = 0.5f
            val lowW = (fullW * renderScale).roundToInt().coerceAtLeast(1)
            val lowH = (fullH * renderScale).roundToInt().coerceAtLeast(1)
            val sx = lowW.toFloat() / fullW
            val sy = lowH.toFloat() / fullH

            smokeLayer.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
            smokeLayer.record(size = IntSize(lowW, lowH)) {
                smokeShader.setFloatUniform("iResolution", lowW.toFloat(), lowH.toFloat())
                smokeShader.setFloatUniform("iTime", clock)
                smokeShader.setFloatUniform("iProgress", frac)
                smokeShader.setFloatUniform("iPivot", pivot.x * sx, pivot.y * sy)
                smokeShader.setFloatUniform("iDialRadius", safeRadius * sx)
                smokeShader.setFloatUniform("iColor1", p1.red, p1.green, p1.blue)
                smokeShader.setFloatUniform("iColor2", p2.red, p2.green, p2.blue)
                smokeShader.setFloatUniform("iColor3", p3.red, p3.green, p3.blue)
                drawRect(brush = smokeBrush, size = Size(lowW.toFloat(), lowH.toFloat()))
            }
            scale(
                scaleX = fullW / lowW.toFloat(),
                scaleY = fullH / lowH.toFloat(),
                pivot = Offset.Zero,
            ) {
                drawLayer(smokeLayer)
            }
        } else {
            // Smooth layered multi-plume Canvas fallback for Android 12 and below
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
                for (puff in FALLBACK_PUFFS) {
                    val played = ((frac - (puff.anchor - 0.06f)) / 0.12f).coerceIn(0f, 1f)
                    if (played <= 0.004f) continue
                    val strength = played
                    val ang = PI.toFloat() * (1f - puff.anchor)
                    val bx = pivot.x + cos(ang) * (safeRadius + 5.dp.toPx())
                    val by = pivot.y - sin(ang) * (safeRadius + 5.dp.toPx())
                    val driftX = sin(clock * puff.speed + puff.phase) * 34.dp.toPx()
                    val rise = ((clock * puff.speed * 0.24f + puff.phase) % 1f)
                    val puffRadius = (fullH * puff.heightFactor * 0.22f).coerceAtLeast(1f)
                    val center = Offset(bx + driftX, by - puffRadius * (0.42f + rise * 0.58f))
                    val mainCol = if (puff.useSecondary) p2 else p1
                    val peak = (0.24f * strength * (1f - rise * 0.48f)).coerceIn(0f, 0.34f)
                    scale(scaleX = puff.widthFactor, scaleY = 1.42f, pivot = center) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    p3.copy(alpha = peak * 0.72f),
                                    mainCol.copy(alpha = peak),
                                    p2.copy(alpha = peak * 0.35f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = puffRadius,
                            ),
                            radius = puffRadius,
                            center = center,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Bottom Glyph LED Lighting (clean cover-colored LEDs, no bottom smoke)
// (triggers on Play, Pause, and Song Change)
// ---------------------------------------------------------------------------

private enum class GlyphTrigger {
    NONE,
    PLAY,
    PAUSE,
    SONG_CHANGE,
}

/**
 * Architectural segmented glyph LED lighting anchored along the bottom edge of Now Playing,
 * tinted directly from the playing track's thumbnail palette. Triggers distinct choreographed
 * light sequences when playing, pausing, or changing the song, and rests at zero GPU cost
 * once the sequence completes.
 */
@Composable
private fun BottomGlyphLighting(
    trackId: String,
    playing: Boolean,
    bottomInset: Dp,
    palette: AnimatedSmokePalette,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val reduce = LocalReduceMotion.current
    val progress = remember { Animatable(1f) }
    var trigger by remember { mutableStateOf(GlyphTrigger.NONE) }
    var lastTrackId by remember { mutableStateOf<String?>(null) }
    var lastPlaying by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(trackId, playing, active, reduce) {
        if (!active || reduce) {
            lastTrackId = trackId
            lastPlaying = playing
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        val prevTrack = lastTrackId
        val prevPlay = lastPlaying
        lastTrackId = trackId
        lastPlaying = playing

        val nextTrigger = when {
            prevTrack != null && prevTrack != trackId -> GlyphTrigger.SONG_CHANGE
            prevPlay != null && prevPlay != playing -> if (playing) GlyphTrigger.PLAY else GlyphTrigger.PAUSE
            else -> null
        }
        if (nextTrigger != null) {
            trigger = nextTrigger
            val durationMs = when (nextTrigger) {
                GlyphTrigger.SONG_CHANGE -> 1600
                GlyphTrigger.PLAY -> 1300
                GlyphTrigger.PAUSE -> 1150
                GlyphTrigger.NONE -> 1
            }
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = durationMs, easing = LinearEasing))
        }
    }

    val idle by remember { derivedStateOf { progress.value >= 0.999f || trigger == GlyphTrigger.NONE } }
    val glowPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
    }

    if (idle) return

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val p = progress.value.coerceIn(0f, 1f)
        val p1 = palette.primary
        val p3 = palette.highlight
        val baseY = h - (bottomInset.toPx() * 0.45f).coerceAtLeast(10.dp.toPx())
        val cx = w * 0.5f

        // Envelope & directional wave choreography per event
        val riseEnv = thunderSmoothstep(0f, 0.09f, p)
        val fadeEnv = 1f - thunderSmoothstep(0.32f, 1f, p)
        val flicker = when (trigger) {
            GlyphTrigger.SONG_CHANGE -> 0.72f + 0.28f * thunderFlicker(p)
            GlyphTrigger.PLAY -> 0.85f + 0.15f * sin(p * PI.toFloat() * 4f).coerceAtLeast(0f)
            GlyphTrigger.PAUSE -> 1f - 0.18f * p
            GlyphTrigger.NONE -> 0f
        }
        val masterIntensity = (riseEnv * fadeEnv * flicker).coerceIn(0f, 1f)
        if (masterIntensity <= 0.002f) return@Canvas

        val sweepPos = when (trigger) {
            GlyphTrigger.PLAY -> (p * 1.45f).coerceIn(0f, 1.2f)               // center -> outward surge
            GlyphTrigger.PAUSE -> (1.1f - p * 1.25f).coerceIn(0f, 1.1f)      // outward -> center exhale
            GlyphTrigger.SONG_CHANGE -> (abs(sin(p * PI.toFloat() * 2.2f)) * 1.15f) // dual-wave electric cascade
            GlyphTrigger.NONE -> 0f
        }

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

        fun segmentEnergy(normDist: Float): Float {
            val wave = exp(-((normDist - sweepPos) * (normDist - sweepPos)) * 7.5f)
            val base = when (trigger) {
                GlyphTrigger.SONG_CHANGE -> 0.55f + 0.45f * wave
                GlyphTrigger.PLAY -> 0.42f + 0.58f * wave
                GlyphTrigger.PAUSE -> 0.30f + 0.70f * wave
                GlyphTrigger.NONE -> 0f
            }
            return (base * masterIntensity).coerceIn(0f, 1f)
        }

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
            energy = segmentEnergy(0.05f),
            thicknessDp = 2.8f,
        )
        // Left & right inner wing bars (subtle upward contour lift toward outer edges)
        val innerLift = 1.6.dp.toPx()
        val innerEnergy = segmentEnergy(0.44f)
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
        val outerEnergy = segmentEnergy(0.76f)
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
        val dotEnergy = segmentEnergy(0.98f)
        drawGlyphDot(Offset(cx - dotX, dotY), dotEnergy, radiusDp = 1.6f)
        drawGlyphDot(Offset(cx + dotX, dotY), dotEnergy, radiusDp = 1.6f)
    }
}

// ---------------------------------------------------------------------------
// Hyper-Realistic Thor-Entry Thunder (strike on song change, cover-coloured)
// ---------------------------------------------------------------------------

/**
 * A photorealistic lightning strike on each new song, in the cover's colours:
 * - Volumetric cumulonimbus storm deck with internal sheet-lightning scattering & dark cloud silhouettes
 * - Stepped-leader descent, blinding superheated return stroke & irregular multi-restrike plasma flicker
 * - 3-tier fractal branching (main trunk, primary forks, hair-thin dendritic streamers) with bend hotspots
 * - Ionized channel afterglow ribbon, shockwave corona & turbulent cooling embers
 * At rest it draws nothing.
 */
@Composable
fun ThorEntryThunder(
    trackId: String,
    primary: Color,
    secondary: Color,
    highlight: Color,
    active: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val reduce = LocalReduceMotion.current
    val progress = remember { Animatable(1f) }
    var struck by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(trackId, active, reduce) {
        if (!active || reduce) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        // First composition is an entry too; only a new song restrikes.
        if (struck == trackId) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        struck = trackId
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1550, easing = LinearEasing))
    }

    val idle by remember { derivedStateOf { progress.value >= 0.999f } }

    val seed = remember(trackId) { trackId.hashCode() }
    val bolt = remember(seed) { buildThunderBolt(seed, mainXBias = 0f) }
    val echo = remember(seed) { buildThunderBolt(seed * 17 + 3, mainXBias = if ((seed and 1) == 0) -0.22f else 0.22f) }
    val sparks = remember(seed) { buildThunderSparks(seed) }
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(THUNDER_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val brush = remember(shader) { shader?.let { ShaderBrush(it) } }
    val cloudLayer = rememberGraphicsLayer()
    val nativePath = remember { android.graphics.Path() }
    val glowPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
    }
    if (idle) return

    Canvas(modifier) {
        val p = progress.value
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Authentic high-speed lightning temporal envelopes
        val leader = thunderSmoothstep(0.01f, 0.085f, p)                      // rapid downward stepped leader
        val returnStroke = thunderSmoothstep(0.075f, 0.095f, p)               // blazing full-channel connection
        val flicker = thunderFlicker(p)                                       // realistic dart-leader restrikes
        val boltLife = (1f - thunderSmoothstep(0.40f, 0.78f, p)) * flicker
        // Ionized air plasma sheath cools slightly slower than the incandescent core
        val afterglow = (thunderSmoothstep(0.08f, 0.14f, p) * (1f - thunderSmoothstep(0.28f, 0.68f, p))) * 0.42f
        val skyFlash = thunderPulse(p, 0.06f, 0.16f) * 0.72f +
            thunderPulse(p, 0.18f, 0.27f) * 0.42f +
            thunderPulse(p, 0.30f, 0.40f) * 0.26f
        val impact = thunderPulse(p, 0.075f, 0.36f) + thunderPulse(p, 0.20f, 0.32f) * 0.45f
        val cloud = (1f - thunderSmoothstep(0.46f, 0.96f, p)) * thunderSmoothstep(0f, 0.07f, p)

        val impactPoint = Offset(bolt.impact.x * w, bolt.impact.y * h)

        // 1) Volumetric cumulonimbus storm clouds with internal sheet-lightning scattering (AGSL)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && brush != null && cloud > 0.003f) {
            val renderScale = 0.5f
            val lowW = (w * renderScale).roundToInt().coerceAtLeast(1)
            val lowH = (h * renderScale).roundToInt().coerceAtLeast(1)
            val sx = lowW.toFloat() / w
            val sy = lowH.toFloat() / h
            cloudLayer.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
            cloudLayer.record(size = IntSize(lowW, lowH)) {
                shader.setFloatUniform("iResolution", lowW.toFloat(), lowH.toFloat())
                shader.setFloatUniform("iTime", p * 0.85f)
                shader.setFloatUniform("iIntensity", cloud * (0.48f + 0.52f * max(flicker, skyFlash)))
                shader.setFloatUniform("iImpact", impactPoint.x * sx, impactPoint.y * sy)
                shader.setFloatUniform("iFlash", (skyFlash * 0.85f + returnStroke * flicker * 0.55f).coerceIn(0f, 1.3f))
                shader.setFloatUniform("iColor1", primary.red, primary.green, primary.blue)
                shader.setFloatUniform("iColor2", secondary.red, secondary.green, secondary.blue)
                shader.setFloatUniform("iColor3", highlight.red, highlight.green, highlight.blue)
                drawRect(brush = brush, size = Size(lowW.toFloat(), lowH.toFloat()))
            }
            withTransform({ scale(w / lowW.toFloat(), h / lowH.toFloat(), pivot = Offset.Zero) }) {
                drawLayer(cloudLayer)
            }
        }

        // 2) Full-sky atmospheric sheet flash
        if (skyFlash > 0.003f) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.16f * skyFlash),
                    0.22f to highlight.copy(alpha = 0.24f * skyFlash),
                    0.56f to primary.copy(alpha = 0.14f * skyFlash),
                    1f to Color.Transparent,
                ),
                size = size,
                blendMode = BlendMode.Screen,
            )
        }

        // 3) Main 3-tier hyper-realistic branching lightning channel
        if ((boltLife > 0.003f || afterglow > 0.003f) && leader > 0.001f) {
            val coreStrength = boltLife * (0.38f + 0.62f * returnStroke)
            val totalLife = max(coreStrength, afterglow)
            val coreWhite = (coreStrength * 1.15f).coerceIn(0f, 1f)

            // Tertiary hair-thin dendritic streamers (flash briefly on peak discharge)
            val twigLife = boltLife * (1f - thunderSmoothstep(0.16f, 0.34f, p)) * 0.72f
            if (twigLife > 0.005f) {
                bolt.twigs.forEach { twig ->
                    drawThunderBolt(
                        points = twig,
                        w = w,
                        h = h,
                        strike = leader,
                        life = twigLife,
                        whiteCore = twigLife * 0.75f,
                        glow = secondary,
                        core = highlight,
                        widthScale = 0.24f,
                        drawHotspots = false,
                        nativePath = nativePath,
                        glowPaint = glowPaint,
                    )
                }
            }

            // Primary forked branches
            bolt.branches.forEachIndexed { i, branch ->
                val branchFade = 1f - thunderSmoothstep(0.24f, 0.56f, p)
                val branchLife = max(coreStrength * branchFade, afterglow * 0.55f) * (0.58f + 0.06f * (i % 5))
                if (branchLife > 0.004f) {
                    drawThunderBolt(
                        points = branch,
                        w = w,
                        h = h,
                        strike = leader,
                        life = branchLife,
                        whiteCore = (coreStrength * branchFade * 0.92f).coerceIn(0f, 1f),
                        glow = if (i % 2 == 0) primary else secondary,
                        core = highlight,
                        widthScale = 0.46f,
                        drawHotspots = true,
                        nativePath = nativePath,
                        glowPaint = glowPaint,
                    )
                }
            }

            // Main incandescent trunk with plasma corona & bend hotspots
            drawThunderBolt(
                points = bolt.trunk,
                w = w,
                h = h,
                strike = leader,
                life = totalLife,
                whiteCore = coreWhite,
                glow = primary,
                core = highlight,
                widthScale = 1.08f,
                drawHotspots = true,
                nativePath = nativePath,
                glowPaint = glowPaint,
            )
        }

        // Secondary counter-strike echo bolt on the opposite flank for multi-cell storm realism
        val echoLeader = thunderSmoothstep(0.28f, 0.35f, p)
        val echoLife = thunderPulse(p, 0.28f, 0.56f) * (0.65f + 0.35f * sin(p * 72f).coerceAtLeast(0f))
        if (echoLife > 0.004f && echoLeader > 0.001f) {
            echo.branches.take(3).forEach { branch ->
                drawThunderBolt(
                    points = branch,
                    w = w,
                    h = h,
                    strike = echoLeader,
                    life = echoLife * 0.52f,
                    whiteCore = echoLife * 0.6f,
                    glow = secondary,
                    core = highlight,
                    widthScale = 0.32f,
                    drawHotspots = false,
                    nativePath = nativePath,
                    glowPaint = glowPaint,
                )
            }
            drawThunderBolt(
                points = echo.trunk,
                w = w,
                h = h,
                strike = echoLeader,
                life = echoLife * 0.85f,
                whiteCore = echoLife * 0.88f,
                glow = secondary,
                core = highlight,
                widthScale = 0.72f,
                drawHotspots = true,
                nativePath = nativePath,
                glowPaint = glowPaint,
            )
        }

        // 4) Superheated impact corona flash + subtle acoustic pressure halo
        if (impact > 0.003f) {
            val flashR = (w * (0.20f + 0.58f * thunderSmoothstep(0.075f, 0.38f, p))).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.58f * impact).coerceAtMost(0.85f)),
                        highlight.copy(alpha = (0.38f * impact).coerceAtMost(0.65f)),
                        primary.copy(alpha = (0.24f * impact).coerceAtMost(0.45f)),
                        Color.Transparent,
                    ),
                    center = impactPoint,
                    radius = flashR,
                ),
                radius = flashR,
                center = impactPoint,
                blendMode = BlendMode.Screen,
            )
            val shockT = thunderSmoothstep(0.08f, 0.38f, p)
            val shockFade = (1f - shockT) * (1f - shockT) * impact
            if (shockFade > 0.01f) {
                val shockR = (w * (0.04f + 0.36f * shockT)).coerceAtLeast(1f)
                drawCircle(
                    color = highlight.copy(alpha = 0.34f * shockFade),
                    radius = shockR,
                    center = impactPoint,
                    style = Stroke(width = (2.2.dp.toPx() * (1f - 0.65f * shockT)).coerceAtLeast(0.6f)),
                    blendMode = BlendMode.Screen,
                )
            }
        }

        // 5) Turbulent plasma embers & cooling velocity streaks
        val sparkT = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
        if (sparkT > 0f) {
            sparks.forEach { s ->
                val t = ((sparkT - s.delay) / (1f - s.delay)).coerceIn(0f, 1f)
                if (t <= 0f || t >= 1f) return@forEach
                val drag = 1f - exp(-2.7f * t)
                val curl = sin(t * s.curlFreq + s.phase * 6.28f) * 14.dp.toPx() * t
                val x = impactPoint.x + s.vx * w * drag / 2.7f + curl
                val y = impactPoint.y + s.vy * h * drag / 2.7f + 0.5f * 0.58f * h * t * t
                val twinkle = 0.62f + 0.38f * sin((t * s.twinkleFreq + s.phase) * PI.toFloat() * 2f)
                val alpha = (1f - t).pow(1.35f) * twinkle
                if (alpha <= 0.01f) return@forEach
                val col = when {
                    t < 0.22f -> thunderLerpColor(Color.White, highlight, t / 0.22f)
                    t < 0.58f -> thunderLerpColor(highlight, primary, (t - 0.22f) / 0.36f)
                    else -> thunderLerpColor(primary, secondary, (t - 0.58f) / 0.42f)
                }
                val r = (s.radius * (1f - 0.52f * t)).coerceAtLeast(0.4f)
                drawCircle(col.copy(alpha = alpha * 0.30f), r * 3.6f, Offset(x, y), blendMode = BlendMode.Screen)
                drawCircle(Color.White.copy(alpha = alpha * 0.85f * (1f - t)), r * 0.65f, Offset(x, y), blendMode = BlendMode.Screen)
                drawCircle(col.copy(alpha = alpha), r, Offset(x, y), blendMode = BlendMode.Screen)
                val streak = 0.014f * (1f - t)
                drawLine(
                    col.copy(alpha = alpha * 0.55f),
                    Offset(x - s.vx * w * streak, y - (s.vy + 0.58f * t) * h * streak),
                    Offset(x, y),
                    strokeWidth = (r * 0.95f).coerceAtLeast(0.5f),
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Screen,
                )
            }
        }

        // 6) Atmospheric edge vignette flash
        val vignette = thunderPulse(p, 0.07f, 0.48f)
        if (vignette > 0.003f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, primary.copy(alpha = 0.22f * vignette)),
                    center = Offset(w / 2f, h / 2f),
                    radius = (max(w, h) * 0.72f).coerceAtLeast(1f),
                ),
                size = size,
                blendMode = BlendMode.Screen,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Procedural 3-tier fractal bolt geometry (normalised 0..1 space)
// ---------------------------------------------------------------------------

private class ThunderBoltGeometry(
    val trunk: List<Offset>,
    val branches: List<List<Offset>>,
    val twigs: List<List<Offset>>,
    val impact: Offset,
)

private fun buildThunderBolt(seed: Int, mainXBias: Float): ThunderBoltGeometry {
    val rnd = Random(seed)
    val topX = (0.5f + mainXBias + (rnd.nextFloat() - 0.5f) * 0.20f).coerceIn(0.16f, 0.84f)
    val impactX = (0.5f + mainXBias * 0.75f + (rnd.nextFloat() - 0.5f) * 0.14f).coerceIn(0.18f, 0.82f)
    val impactY = 0.36f + rnd.nextFloat() * 0.08f
    val impact = Offset(impactX, impactY)

    // 7-level midpoint displacement creates razor-sharp realistic jagged lightning tortuosity
    val trunk = thunderDisplace(
        start = Offset(topX, -0.04f),
        end = impact,
        roughness = 0.095f,
        depth = 7,
        rnd = rnd,
    )

    val branches = ArrayList<List<Offset>>()
    val twigs = ArrayList<List<Offset>>()
    val branchCount = 6 + rnd.nextInt(3)
    repeat(branchCount) { idx ->
        val at = 0.16f + rnd.nextFloat() * 0.70f
        val origin = thunderPointAlong(trunk, at)
        val dir = if (idx % 2 == 0) 1f else -1f
        val spreadX = dir * (0.12f + rnd.nextFloat() * 0.26f)
        val dropY = 0.09f + rnd.nextFloat() * 0.22f
        val end = Offset(
            (origin.x + spreadX).coerceIn(0.02f, 0.98f),
            (origin.y + dropY).coerceAtMost(0.74f),
        )
        val branch = thunderDisplace(origin, end, roughness = 0.052f, depth = 5, rnd = rnd)
        branches += branch

        // 2 delicate dendritic tertiary streamers off each main fork
        repeat(2) {
            val subAt = 0.25f + rnd.nextFloat() * 0.55f
            val subOrigin = thunderPointAlong(branch, subAt)
            val subDir = if (rnd.nextBoolean()) dir else -dir * 0.65f
            val subEnd = Offset(
                (subOrigin.x + subDir * (0.04f + rnd.nextFloat() * 0.10f)).coerceIn(0.01f, 0.99f),
                (subOrigin.y + 0.04f + rnd.nextFloat() * 0.09f).coerceAtMost(0.78f),
            )
            twigs += thunderDisplace(subOrigin, subEnd, roughness = 0.024f, depth = 4, rnd = rnd)
        }
    }
    return ThunderBoltGeometry(trunk, branches, twigs, impact)
}

/** Midpoint displacement with perpendicular jitter: the classic fractal lightning channel. */
private fun thunderDisplace(start: Offset, end: Offset, roughness: Float, depth: Int, rnd: Random): List<Offset> {
    var points = listOf(start, end)
    var amp = roughness
    repeat(depth) {
        val next = ArrayList<Offset>(points.size * 2 - 1)
        for (i in 0 until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            next += a
            // Asymmetric kink factor makes turns look organic rather than sawtooth
            val split = 0.42f + rnd.nextFloat() * 0.16f
            val mx = a.x + (b.x - a.x) * split + (rnd.nextFloat() - 0.5f) * 2.1f * amp
            val my = a.y + (b.y - a.y) * split + (rnd.nextFloat() - 0.5f) * amp * 0.72f
            next += Offset(mx, my)
        }
        next += points.last()
        points = next
        amp *= 0.54f
    }
    return points
}

private fun thunderPointAlong(points: List<Offset>, t: Float): Offset {
    if (points.isEmpty()) return Offset(0.5f, 0.2f)
    val idx = (t.coerceIn(0f, 1f) * points.lastIndex).toInt().coerceIn(0, points.lastIndex)
    return points[idx]
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawThunderBolt(
    points: List<Offset>,
    w: Float,
    h: Float,
    strike: Float,
    life: Float,
    whiteCore: Float,
    glow: Color,
    core: Color,
    widthScale: Float,
    drawHotspots: Boolean,
    nativePath: android.graphics.Path,
    glowPaint: Paint,
) {
    val visible = max(2, (points.size * strike).toInt()).coerceAtMost(points.size)
    val unit = 1.dp.toPx() * widthScale
    val strength = life.coerceIn(0f, 1f)
    val coreIntensity = whiteCore.coerceIn(0f, 1f)
    if (strength <= 0.002f) return

    nativePath.reset()
    nativePath.moveTo(points[0].x * w, points[0].y * h)
    for (i in 1 until visible) nativePath.lineTo(points[i].x * w, points[i].y * h)

    // 3-tier optical plasma scattering around the ionized channel
    drawIntoCanvas { canvas ->
        // Wide atmospheric Mie haze
        glowPaint.strokeWidth = (22f * unit).coerceAtLeast(1f)
        glowPaint.maskFilter = BlurMaskFilter((24f * unit).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
        glowPaint.color = glow.copy(alpha = 0.42f * strength).toArgb()
        canvas.nativeCanvas.drawPath(nativePath, glowPaint)

        // Mid ionized corona sheath
        glowPaint.strokeWidth = (9f * unit).coerceAtLeast(0.8f)
        glowPaint.maskFilter = BlurMaskFilter((9f * unit).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
        glowPaint.color = core.copy(alpha = 0.68f * strength).toArgb()
        canvas.nativeCanvas.drawPath(nativePath, glowPaint)

        // Tight superheated bloom immediately hugging the white core
        glowPaint.strokeWidth = (3.8f * unit).coerceAtLeast(0.6f)
        glowPaint.maskFilter = BlurMaskFilter((3.2f * unit).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
        glowPaint.color = Color.White.copy(alpha = 0.55f * coreIntensity).toArgb()
        canvas.nativeCanvas.drawPath(nativePath, glowPaint)
    }

    // Tapered channel segments + optical bend hotspots where lightning kinks sharply
    val denom = max(1, points.lastIndex).toFloat()
    for (i in 1 until visible) {
        val taper = (1f - 0.72f * i / denom).coerceAtLeast(0.18f)
        val a = Offset(points[i - 1].x * w, points[i - 1].y * h)
        val b = Offset(points[i].x * w, points[i].y * h)
        drawLine(
            core.copy(alpha = 0.85f * strength),
            a,
            b,
            strokeWidth = (3.1f * unit * taper).coerceAtLeast(0.6f),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Screen,
        )
        if (coreIntensity > 0.02f) {
            drawLine(
                Color.White.copy(alpha = coreIntensity),
                a,
                b,
                strokeWidth = (1.35f * unit * taper).coerceAtLeast(0.45f),
                cap = StrokeCap.Round,
                blendMode = BlendMode.Screen,
            )
        }
        // Bright plasma bead at sharp directional bends (real foreshortening / charge density effect)
        if (drawHotspots && i in 2 until (visible - 1) && i % 3 == 0 && coreIntensity > 0.15f) {
            val prev = Offset(points[i - 2].x * w, points[i - 2].y * h)
            val dx1 = a.x - prev.x
            val dy1 = a.y - prev.y
            val dx2 = b.x - a.x
            val dy2 = b.y - a.y
            val len1 = sqrt(dx1 * dx1 + dy1 * dy1).coerceAtLeast(0.001f)
            val len2 = sqrt(dx2 * dx2 + dy2 * dy2).coerceAtLeast(0.001f)
            val dot = ((dx1 * dx2 + dy1 * dy2) / (len1 * len2)).coerceIn(-1f, 1f)
            if (dot < 0.72f) {
                val hotR = (6.5f * unit * taper).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.65f * coreIntensity),
                            core.copy(alpha = 0.35f * strength),
                            Color.Transparent,
                        ),
                        center = a,
                        radius = hotR,
                    ),
                    radius = hotR,
                    center = a,
                    blendMode = BlendMode.Screen,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sparks / Cooling Plasma Embers
// ---------------------------------------------------------------------------

private class ThunderSpark(
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val delay: Float,
    val twinkleFreq: Float,
    val curlFreq: Float,
    val phase: Float,
)

private fun buildThunderSparks(seed: Int): List<ThunderSpark> {
    val rnd = Random(seed * 31 + 7)
    return List(92) {
        val angle = rnd.nextFloat() * PI.toFloat() * 2f
        val speed = 0.32f + rnd.nextFloat().pow(1.55f) * 1.65f
        ThunderSpark(
            vx = cos(angle) * speed,
            vy = sin(angle) * speed * 0.72f - 0.38f,
            radius = 0.7f + rnd.nextFloat() * 1.75f,
            delay = rnd.nextFloat() * 0.14f,
            twinkleFreq = 2.2f + rnd.nextFloat() * 6.5f,
            curlFreq = 3.0f + rnd.nextFloat() * 5.0f,
            phase = rnd.nextFloat(),
        )
    }
}

// ---------------------------------------------------------------------------
// Small math helpers
// ---------------------------------------------------------------------------

private fun thunderSmoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun thunderPulse(x: Float, start: Float, end: Float): Float {
    if (x <= start || x >= end) return 0f
    val t = (x - start) / (end - start)
    return sin(t * PI.toFloat()).pow(1.5f)
}

/** Real lightning: brief stepped leader, blinding return stroke, then irregular dart-leader restrikes. */
private fun thunderFlicker(p: Float): Float {
    if (p < 0.08f) return 0.32f + 0.38f * (p / 0.08f)
    var light = 0.16f
    val strikes = floatArrayOf(0.08f, 0.19f, 0.25f, 0.34f, 0.44f)
    val weights = floatArrayOf(1.00f, 0.88f, 0.62f, 0.74f, 0.38f)
    for (idx in strikes.indices) {
        val at = strikes[idx]
        if (p >= at) {
            light = max(light, weights[idx] * exp(-(p - at) * 36f))
        }
    }
    return light.coerceIn(0f, 1f)
}

private fun thunderLerpColor(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * k,
        green = a.green + (b.green - a.green) * k,
        blue = a.blue + (b.blue - a.blue) * k,
        alpha = 1f,
    )
}

// ---------------------------------------------------------------------------
// AGSL volumetric cumulonimbus storm cloud with internal sheet lightning
// ---------------------------------------------------------------------------

private const val THUNDER_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float iIntensity;
uniform float2 iImpact;
uniform float iFlash;
uniform float3 iColor1;
uniform float3 iColor2;
uniform float3 iColor3;

float2 rot(float2 p) {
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

float fbm5(float2 p) {
    float v = 0.0;
    float a = 0.52;
    for (int i = 0; i < 5; i++) {
        v += a * noise(p);
        p = rot(p) * 2.04 + float2(17.1, 31.7);
        a *= 0.49;
    }
    return v;
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / iResolution;
    float aspect = iResolution.x / max(iResolution.y, 1.0);
    float2 p = float2(uv.x * aspect, uv.y);

    // Multi-layered cumulonimbus storm deck concentrated in the upper sky
    float2 q = float2(
        fbm5(p * 2.7 + float2(iTime * 0.28, -iTime * 0.14)),
        fbm5(p * 2.7 + float2(5.2 - iTime * 0.20, 1.3 + iTime * 0.16))
    );
    float2 r = float2(
        fbm5(p * 3.1 + 2.3 * q + float2(1.7, 9.2) + iTime * 0.16),
        fbm5(p * 3.1 + 2.3 * q + float2(8.3, 2.8) - iTime * 0.14)
    );
    float cloudBase = fbm5(p * 3.0 + 2.5 * r);
    float topMask = 1.0 - smoothstep(0.04, 0.84, uv.y);
    float density = clamp(cloudBase * 1.32 - 0.20, 0.0, 1.0) * topMask;

    // Darker foreground cloud lobes that partially silhouette the internal glow for real 3D depth
    float foreBillow = smoothstep(0.46, 0.82, fbm5(p * 4.4 - 1.6 * q + float2(3.1, 6.4))) * topMask;

    // Anisotropic internal scattering radiating from the bolt's strike channel & impact
    float2 impactUv = iImpact / iResolution;
    float2 delta = (uv - impactUv) * float2(aspect, 1.0);
    float dist = length(delta);
    // Vertical channel illumination along the upper thunder corridor
    float corridorDist = abs(uv.x - impactUv.x) * aspect + max(uv.y - impactUv.y, 0.0) * 1.4;
    float channelGlow = exp(-corridorDist * 3.4) * (1.0 - smoothstep(impactUv.y + 0.05, 0.88, uv.y));

    float scatter = (exp(-dist * 2.5) * 0.85 + channelGlow * 0.72) * (0.30 + 0.90 * density);
    float silverLining = smoothstep(0.22, 0.62, density) * (1.0 - smoothstep(0.62, 0.92, density)) * (scatter + iFlash * 0.45);
    float core = exp(-dist * 7.2) * (0.55 + 0.65 * iFlash);

    // Intra-cloud horizontal spider-lightning veins flickering deep inside the storm deck
    float veinNoise = 1.0 - abs(2.0 * fbm5(p * 5.6 + 2.9 * r + float2(iTime * 0.55, 0.0)) - 1.0);
    float veins = pow(max(veinNoise, 0.0001), 6.5) * density * (0.55 + 0.85 * iFlash);

    // Cover-colored storm lighting: shadowy secondary undersides, glowing primary bellies, electric highlight rims
    float3 deepCloud = iColor2 * 0.34;
    float3 midCloud = mix(iColor2 * 0.78, iColor1, clamp(q.y * 1.25, 0.0, 1.0));
    float3 col = mix(deepCloud, midCloud, clamp(0.35 + scatter * 0.85 - foreBillow * 0.42, 0.0, 1.0));
    col = mix(col, iColor3, clamp(scatter * 0.72 + silverLining * 0.95 + veins * 0.95, 0.0, 1.0));
    col += float3(1.0) * clamp(core * 0.62 + veins * 0.45 * iFlash, 0.0, 0.95);

    float alpha = clamp((density * 0.42 + scatter * 0.56 + silverLining * 0.42 + veins * 0.70 + core * 0.55) * iIntensity, 0.0, 0.94);
    alpha = clamp(alpha + (hash21(fragCoord + fract(iTime) * 17.0) - 0.5) / 170.0 * step(0.003, alpha), 0.0, 0.94);
    return half4(clamp(col, 0.0, 1.0) * alpha, alpha);
}
"""
