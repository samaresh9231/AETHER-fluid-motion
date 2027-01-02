package app.aether

import android.os.Build
import android.os.Bundle
import android.provider.Settings as SystemSettings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.aether.core.designsystem.art.AmbientColors
import app.aether.core.designsystem.art.rememberPicture
import app.aether.core.designsystem.component.Strapline
import app.aether.core.designsystem.component.Txt
import app.aether.core.designsystem.theme.Ink
import app.aether.core.designsystem.theme.Motion
import app.aether.core.designsystem.theme.Sans
import app.aether.player.LiveLevels
import app.aether.player.cast.CastController
import app.aether.ui.AetherRoot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import androidx.compose.ui.graphics.Color as ComposeColor

class MainActivity : ComponentActivity() {
    private var updateCheck: Job? = null
    private val volume = VolumeState()

    /**
     * Two quick chops, as for Motorola's torch, skip to the next song; only while one is playing.
     * A chop is a sharp push along one of the phone's axes, and both have to be along the same one.
     */
    private val shakes = object : SensorEventListener {
        private var first = 0L
        private var skipped = 0L
        private var axis = -1

        override fun onSensorChanged(event: SensorEvent) {
            val (x, y, z) = event.values
            if (sqrt(x * x + y * y + z * z) < ChopForce) return
            val now = SystemClock.elapsedRealtime()
            if (now - skipped < 1_500) return
            val along = when (maxOf(abs(x), abs(y), abs(z))) {
                abs(x) -> 0
                abs(y) -> 1
                else -> 2
            }
            val since = now - first
            // One chop starts and stops hard: what comes this soon after is still the first one.
            if (since < 250) return
            if (since > 900 || along != axis) {
                first = now
                axis = along
                return
            }
            val container = (application as AetherApp).container
            if (!container.playback.state.value.isPlaying) return
            first = 0L
            skipped = now
            container.playback.next()
            if (container.settings.haptics.value) window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    /**
     * The volume keys, while a song is loaded and AETHER is on screen: our rings instead of Android's
     * bar. A TV, a bit-perfect DAC and a phone call keep Android's own.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val up = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP
        if (!up && event.keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) return super.dispatchKeyEvent(event)
        val playback = (application as AetherApp).container.playback.state.value
        val audio = getSystemService(AudioManager::class.java)
        if (playback.current == null || playback.bitPerfect || CastController.state.value.casting ||
            audio.mode != AudioManager.MODE_NORMAL
        ) {
            return super.dispatchKeyEvent(event)
        }
        if (event.action == KeyEvent.ACTION_DOWN) {
            volume.set(audio, audio.getStreamVolume(AudioManager.STREAM_MUSIC) + if (up) 1 else -1)
        }
        return true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as AetherApp).container
        container.playback.connect()
        // The boot film plays on a cold start only: not when the activity is recreated.
        val coldStart = savedInstanceState == null && !booted
        booted = true
        val systemReducesMotion = SystemSettings.Global.getFloat(contentResolver, SystemSettings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        // Debug builds only: `--es aether.preview welcome` shows the welcome again without touching
        // the listener's settings, so it can be looked at on a phone that has been through it;
        // `--es aether.preview update` looks for an update as if this were an old version.
        val debug = packageName.endsWith(".debug")
        val preview = intent?.getStringExtra("aether.preview")
        val previewWelcome = debug && preview == "welcome"
        if (debug && preview == "update") container.updates.checkNow(pretend = "0.0.1")
        if (debug && preview == "morph") previewMorph()
        if (debug) listeningCheck(intent)
        // From the home-screen widget: the app opens on Now Playing.
        if (intent?.getBooleanExtra(EXTRA_NOW_PLAYING, false) == true) NowPlayingAsked.value = true
        val audio = getSystemService(AudioManager::class.java)
        setContent {
            val reducePref by container.settings.reduceMotion.collectAsStateWithLifecycle()
            // The speaker needs Android 13's shaders and moves a lot; otherwise the rings stay.
            val speaker = Build.VERSION.SDK_INT >= 33 && !reducePref && !systemReducesMotion
            var glass: Modifier = Modifier
            if (Build.VERSION.SDK_INT >= 33 && speaker) {
                LaunchedEffect(volume.touches) {
                    if (volume.shown) {
                        delay(1_800)
                        volume.shown = false
                    }
                }
                glass = speakerGlass(volume.shown, volume.level.toFloat() / volume.max) { container.playback.positionNow() }
            }
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().then(glass)) {
                    AetherRoot(container, playBoot = coldStart, systemReducesMotion = systemReducesMotion, previewWelcome = previewWelcome)
                }
                if (!speaker) VolumeRings(container, volume, audio, systemReducesMotion)
            }
        }
        // Full screen (PODIUM's D-85): Android's bars hidden while the setting is on; a swipe from the
        // edge shows them for a moment. The pages keep the room the bars take, so nothing moves under
        // the camera or jumps when they come and go.
        lifecycleScope.launch { container.settings.fullScreen.collect(::applyFullScreen) }
        // The motion sensor is read only while the switch is on and AETHER is in front.
        ShakeSkip.load(this)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val sensors = getSystemService(SensorManager::class.java)
                try {
                    ShakeSkip.on.collect { on ->
                        sensors.unregisterListener(shakes)
                        val motion = sensors.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
                        if (on && motion != null) sensors.registerListener(shakes, motion, SensorManager.SENSOR_DELAY_GAME)
                    }
                } finally {
                    sensors.unregisterListener(shakes)
                }
            }
        }
        // Every screen paints its own black from its first frame; the window's black beneath it was
        // one more full screen of paint on every frame. It stays for the splash, then goes.
        window.decorView.post { window.setBackgroundDrawable(null) }
    }

    // Some phones bring the bars back when the window has its focus again (a dialog, the shade): hidden again.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyFullScreen((application as AetherApp).container.settings.fullScreen.value)
    }

    private fun applyFullScreen(on: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val bars = WindowInsetsCompat.Type.systemBars()
        if (on) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(bars)
        } else {
            controller.show(bars)
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_NOW_PLAYING, false)) NowPlayingAsked.value = true
        // Debug builds: the update preview works on a running app too.
        if (packageName.endsWith(".debug") && intent.getStringExtra("aether.preview") == "update") {
            (application as AetherApp).container.updates.checkNow(pretend = "0.0.1")
        }
        if (packageName.endsWith(".debug") && intent.getStringExtra("aether.preview") == "morph") {
            setIntent(intent)
            previewMorph()
        }
        // Debug builds: playlist sync checked live against the signed-in account (src/debug/SyncCheck.kt).
        if (packageName.endsWith(".debug")) SyncCheck.handle(intent, (application as AetherApp).container, this)
        // Debug builds: Now Playing's light changed to other colours, as a new song would change it, and back to the cover's own the next time, with no song changed.
        if (packageName.endsWith(".debug") && intent.getStringExtra("aether.preview") == "light") {
            app.aether.ui.player.AmbientPreview.turn.intValue++
        }
        // Debug builds: the wave the screen makes as the music goes out to a TV, with no TV.
        if (packageName.endsWith(".debug") && intent.getStringExtra("aether.preview") == "handoff") {
            app.aether.player.cast.CastController.previewHandoff()
        }
        if (packageName.endsWith(".debug")) listeningCheck(intent)
    }

    /**
     * Debug builds: playback set up for a listening check from adb, on the running app. `--es aether.repeat
     * off|all|one`, `--el aether.seek <ms>` (counted from the song's end when negative), `--es aether.play
     * on|off`, applied in that order.
     */
    private fun listeningCheck(intent: android.content.Intent?) {
        if (intent == null) return
        val playback = (application as AetherApp).container.playback
        intent.getStringExtra("aether.repeat")?.let { want ->
            playback.setRepeat(
                when (want) {
                    "one" -> app.aether.core.model.RepeatMode.ONE
                    "all" -> app.aether.core.model.RepeatMode.ALL
                    else -> app.aether.core.model.RepeatMode.OFF
                },
            )
        }
        if (intent.hasExtra("aether.seek")) {
            val at = intent.getLongExtra("aether.seek", 0L)
            val duration = playback.state.value.durationMs
            playback.seekTo(if (at < 0 && duration > 0) (duration + at).coerceAtLeast(0) else at.coerceAtLeast(0))
        }
        when (intent.getStringExtra("aether.play")) {
            "on" -> if (!playback.state.value.isPlaying) playback.toggle()
            "off" -> if (playback.state.value.isPlaying) playback.toggle()
        }
    }

    /** Debug builds: Automix's change of cover from the playing song to the next, over ten seconds. */
    private fun previewMorph() {
        val state = (application as AetherApp).container.playback.state.value
        val from = state.current ?: return
        val to = state.queue.getOrNull(state.index + 1) ?: return
        app.aether.player.AutomixState.preview(lifecycleScope, from.id.value, to.id.value, 10f)
    }

    override fun onStart() {
        super.onStart()
        // A quiet look for a newer AETHER, once the opening has played and the room has settled.
        val updates = (application as AetherApp).container.updates
        updateCheck?.cancel()
        updateCheck = lifecycleScope.launch {
            delay(UpdateCheckAfterMs)
            updates.autoCheck()
        }
    }

    override fun onResume() {
        super.onResume()
        // Back from Android's page that lets AETHER install updates: carry on with the one waiting.
        (application as AetherApp).container.updates.resumed()
    }

    override fun onStop() {
        updateCheck?.cancel()
        volume.shown = false
        super.onStop()
    }

    companion object {
        /** An intent's ask to open on Now Playing (the home-screen widget's). */
        const val EXTRA_NOW_PLAYING = "aether.nowplaying"

        /** Asked to open on Now Playing, and not yet: the Shell opens it once there's a song to show. */
        val NowPlayingAsked = kotlinx.coroutines.flow.MutableStateFlow(false)

        /** Per process: coming back to a running app never replays the boot. */
        private var booted = false

        /** How sharp a chop has to be, in m/s² beyond gravity. Lower is easier to set off. */
        private const val ChopForce = 17f

        /** Long enough for the boot film and the first room to have the screen to themselves. */
        private const val UpdateCheckAfterMs = 6_000L
    }
}

/** What the volume screen shows. */
private class VolumeState {
    var level by mutableIntStateOf(0)
    var max by mutableIntStateOf(15)
    var shown by mutableStateOf(false)
    var held by mutableStateOf(false)
    var touches by mutableIntStateOf(0)

    fun set(audio: AudioManager, wanted: Int) {
        val stream = AudioManager.STREAM_MUSIC
        max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
        val target = wanted.coerceIn(0, max)
        val before = audio.getStreamVolume(stream)
        runCatching { audio.setStreamVolume(stream, target, 0) }
        level = audio.getStreamVolume(stream)
        // Android's loud-headphones warning only appears with its own panel.
        if (target > before && level == before) {
            runCatching { audio.setStreamVolume(stream, target, AudioManager.FLAG_SHOW_UI) }
        }
        shown = true
        touches++
    }
}

/** Until a cover is read, and for a cover with no colour in it. */
private val Silver = listOf(ComposeColor(0xFFFFFFFF), ComposeColor(0xFFD0D0D0), ComposeColor(0xFF9A9A9A), ComposeColor(0xFF7A7A7A))

private const val Rings = 18

/** The volume as rings of dots in the cover's own colours, lighting outward and pulsing with the bass. */
@Composable
private fun VolumeRings(container: Container, volume: VolumeState, audio: AudioManager, systemReducesMotion: Boolean) {
    val playback by container.playback.state.collectAsStateWithLifecycle()
    val reducePref by container.settings.reduceMotion.collectAsStateWithLifecycle()
    val still = reducePref || systemReducesMotion

    // The cover's colours, read as soon as the song changes so they're ready on the first key press.
    val picture = rememberPicture(playback.current?.artwork?.url(200), 200, software = true)
    var colors by remember { mutableStateOf(Silver) }
    LaunchedEffect(picture) {
        val cover = picture ?: return@LaunchedEffect
        colors = withContext(Dispatchers.Default) { runCatching { AmbientColors.of(cover) }.getOrNull() }
            ?.takeIf { it.size >= 4 } ?: Silver
    }

    LaunchedEffect(volume.touches, volume.held) {
        if (volume.shown && !volume.held) {
            delay(1_800)
            volume.shown = false
        }
    }

    val fade = animateFloatAsState(if (volume.shown) 1f else 0f, Motion.fluid<Float>(), label = "volumeFade")
    val visible by remember { derivedStateOf { volume.shown || fade.value > 0.01f } }
    if (!visible) return

    val fill = animateFloatAsState(volume.level.toFloat() / volume.max, Motion.snappy<Float>(), label = "volumeFill")
    var seconds by remember { mutableFloatStateOf(0f) }
    var punch by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(still) {
        if (still) return@LaunchedEffect
        val watch = LiveLevels.watch()
        try {
            val start = withFrameNanos { it }
            var usual = 0f
            while (true) {
                seconds = (withFrameNanos { it } - start) / 1_000_000_000f
                // -1 where nothing is measured: the rings then only turn.
                val bass = max(0f, LiveLevels.bass(container.playback.positionNow()))
                usual = usual * 0.92f + bass * 0.08f
                punch = max(((bass - usual) * 4f).coerceIn(0f, 1f), punch * 0.88f)
            }
        } finally {
            watch.close()
        }
    }

    val touch = if (!volume.shown) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            volume.held = true
            var value = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
            volume.max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            var travel = 0f
            var dragged = false
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        change.consume()
                        break
                    }
                    val dy = change.positionChange().y
                    change.consume()
                    travel += abs(dy)
                    if (travel > viewConfiguration.touchSlop) dragged = true
                    value = (value - dy / (size.height * 0.6f) * volume.max).coerceIn(0f, volume.max.toFloat())
                    val step = value.roundToInt()
                    if (dragged && step != volume.level) volume.set(audio, step)
                }
                // A tap puts it away.
                if (!dragged) volume.shown = false
            } finally {
                volume.held = false
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value.coerceIn(0f, 1f) }
            .background(Ink.Black.copy(alpha = 0.94f))
            .then(touch),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val centre = Offset(size.width / 2f, size.height * 0.55f)
            // Sized to the screen, so the outer ring always fits.
            val unit = min(min(size.width, size.height) / 390f, 2f * density)
            val lit = fill.value.coerceIn(0f, 1f) * Rings
            val t = seconds
            val beat = punch
            for (i in 0 until Rings) {
                val on = (lit - i).coerceIn(0f, 1f)
                val radius = (26f + i * 9.5f) * unit + beat * on * 9f * unit * sin(i * 0.8f + t * 3f)
                val count = (radius / (3.2f * unit)).roundToInt().coerceAtLeast(1)
                val turn = t * 0.12f * if (i % 2 == 0) -1f else 1f
                val dots = List(count) { j ->
                    val a = j.toFloat() / count * 2f * PI.toFloat() + turn
                    Offset(centre.x + cos(a) * radius, centre.y + sin(a) * radius)
                }
                // From the centre out, through the cover's four colours.
                val place = i / (Rings - 1f) * (colors.size - 1)
                val from = place.toInt().coerceAtMost(colors.size - 2)
                val colour = lerp(colors[from], colors[from + 1], place - from)
                drawPoints(
                    points = dots,
                    pointMode = PointMode.Points,
                    color = if (on > 0f) colour.copy(alpha = 0.3f + 0.7f * on) else Ink.Faint.copy(alpha = 0.6f),
                    strokeWidth = (2f + on * (2.2f + beat * 1.4f)) * unit,
                    cap = StrokeCap.Round,
                )
            }
        }
        Column(
            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Strapline("Volume")
            Txt(
                "${(volume.level * 100f / volume.max).roundToInt()}",
                TextStyle(fontFamily = Sans, fontWeight = FontWeight.W400, fontSize = 84.sp, lineHeight = 96.sp),
            )
        }
        Strapline("Drag up or down", Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 32.dp))
    }
}

/** The listener's Shake to skip switch, in Settings. Off until turned on. */
object ShakeSkip {
    private const val File = "shake"
    private const val Key = "skip"
    private val _on = MutableStateFlow(false)
    val on = _on.asStateFlow()

    fun load(context: Context) {
        _on.value = context.getSharedPreferences(File, Context.MODE_PRIVATE).getBoolean(Key, false)
    }

    fun set(context: Context, on: Boolean) {
        context.getSharedPreferences(File, Context.MODE_PRIVATE).edit().putBoolean(Key, on).apply()
        _on.value = on
    }
}
