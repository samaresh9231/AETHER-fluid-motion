package app.aether.player.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp

/**
 * Pure-Kotlin orientation math for phone-rotation yaw tracking, kept separate from Android
 * sensors so it can be unit-tested directly on the JVM.
 */
internal object SpatialMath {
    const val MAX_ANGLE_DEG = 60f
    const val DEAD_ZONE_DEG = 3f
    const val DRIFT_TIME_CONSTANT_SECONDS = 8.0
    const val MIN_HORIZONTAL_SQ = 0.0225f // ~0.15 horizontal projection length

    private const val RAD_TO_DEG = (180.0 / PI).toFloat()
    private const val TWO_PI = 2.0 * PI

    /** Wraps an angle in radians to `(-PI, +PI]`. */
    fun wrapPi(rad: Double): Double {
        var r = rad % TWO_PI
        if (r <= -PI) r += TWO_PI
        if (r > PI) r -= TWO_PI
        return r
    }

    /** Wraps an angle in degrees to `(-180, +180]`. */
    fun wrap180(deg: Float): Float {
        var d = deg % 360f
        if (d <= -180f) d += 360f
        if (d > 180f) d -= 360f
        return d
    }

    /**
     * Picks whether the phone's local X axis (true) or Y axis (false) lies more nearly
     * horizontal given a 3x3 row-major rotation matrix [r] (from `getRotationMatrixFromVector`).
     *
     * World Z points up, so the horizontal plane is world X-Y.
     * - Column 0 (local X in world): `(r[0], r[3], r[6])`
     * - Column 1 (local Y in world): `(r[1], r[4], r[7])`
     */
    fun pickHorizontalAxisIsX(r: FloatArray): Boolean {
        val hx = r[0] * r[0] + r[3] * r[3]
        val hy = r[1] * r[1] + r[4] * r[4]
        return hx >= hy
    }

    /** Returns the squared horizontal projection length of the chosen local axis. */
    fun horizontalLengthSq(r: FloatArray, useXAxis: Boolean): Float {
        val x = if (useXAxis) r[0] else r[1]
        val y = if (useXAxis) r[3] else r[4]
        return x * x + y * y
    }

    /** Heading (yaw in radians) of the chosen local axis projected onto the horizontal plane. */
    fun axisYawRad(r: FloatArray, useXAxis: Boolean): Double {
        val x = if (useXAxis) r[0].toDouble() else r[1].toDouble()
        val y = if (useXAxis) r[3].toDouble() else r[4].toDouble()
        return atan2(y, x)
    }

    /**
     * Converts a raw yaw delta (radians) into a clamped sound-source angle in degrees with a
     * smooth dead zone (`±DEAD_ZONE_DEG`, no step jump at the edge).
     *
     * Rotating the phone right (clockwise viewed from above) yields a negative yaw delta,
     * which moves the perceived sound left so it stays anchored in place.
     */
    fun applyDeadZoneAndClamp(rawDeltaRad: Double): Float {
        val deg = (rawDeltaRad * RAD_TO_DEG).toFloat()
        val absDeg = abs(deg)
        if (absDeg <= DEAD_ZONE_DEG) return 0f
        val shifted = absDeg - DEAD_ZONE_DEG
        val clamped = shifted.coerceAtMost(MAX_ANGLE_DEG)
        return if (deg >= 0f) clamped else -clamped
    }

    /** Eases [refYawRad] toward [currentYawRad] over [dtSeconds] using [DRIFT_TIME_CONSTANT_SECONDS]. */
    fun easeReference(refYawRad: Double, currentYawRad: Double, dtSeconds: Double): Double {
        if (dtSeconds <= 0.0) return refYawRad
        val diff = wrapPi(currentYawRad - refYawRad)
        val alpha = 1.0 - exp(-dtSeconds / DRIFT_TIME_CONSTANT_SECONDS)
        return wrapPi(refYawRad + diff * alpha)
    }
}

/**
 * Tracks phone yaw using [Sensor.TYPE_GAME_ROTATION_VECTOR] (no magnetometer) on a dedicated
 * background thread, writing the resulting angle into [target].
 *
 * The listener is registered ONLY when ALL of the following hold:
 * - hardware sensor is available
 * - user setting is enabled
 * - playback is actively playing
 * - headphones or Bluetooth audio output is connected
 * - screen is on
 * - not casting to a remote receiver
 * - bit-perfect USB DAC output is not active (it bypasses [DspChain])
 */
internal class SpatialTracker(
    context: Context,
    private val target: SpatialTarget,
) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(SensorManager::class.java)
    private val powerManager = appContext.getSystemService(PowerManager::class.java)
    private val rotationSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    /** True when the device exposes a game rotation vector sensor (no magnetometer). */
    val available: Boolean get() = rotationSensor != null

    private var settingOn = false
    private var playing = false
    private var headphones = false
    private var screenOn = powerManager?.isInteractive ?: true
    private var casting = false
    private var bitPerfectActive = false

    private var registered = false
    private var screenReceiverRegistered = false
    private var sensorThread: HandlerThread? = null
    private var sensorHandler: Handler? = null

    // Calibration state touched only on the sensor thread (guarded by recenterPending).
    private val rotationMatrix = FloatArray(9)
    @Volatile private var recenterPending = true
    private var calibrated = false
    private var useXAxis = true
    private var refYawRad = 0.0
    private var lastEventNanos = 0L

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> {
                    screenOn = true
                    recenter()
                    updateRegistration()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn = false
                    updateRegistration()
                }
            }
        }
    }

    fun start() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        runCatching { appContext.registerReceiver(screenReceiver, filter) }
        screenReceiverRegistered = true
        screenOn = powerManager?.isInteractive ?: true
        updateRegistration()
    }

    fun release() {
        unregisterSensor()
        target.angleDeg = 0f
        target.enabled = false
        if (screenReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(screenReceiver) }
            screenReceiverRegistered = false
        }
        sensorThread?.quitSafely()
        sensorThread = null
        sensorHandler = null
    }

    fun setSettingEnabled(on: Boolean) {
        if (settingOn == on) return
        settingOn = on
        if (on) recenter()
        updateRegistration()
    }

    fun setPlaying(isPlaying: Boolean) {
        val started = isPlaying && !playing
        playing = isPlaying
        if (started) recenter()
        updateRegistration()
    }

    fun setHeadphonesConnected(connected: Boolean, routeChanged: Boolean = false) {
        headphones = connected
        if (routeChanged) recenter()
        updateRegistration()
    }

    fun setCasting(isCasting: Boolean) {
        if (casting == isCasting) return
        casting = isCasting
        updateRegistration()
    }

    fun setBitPerfectActive(active: Boolean) {
        if (bitPerfectActive == active) return
        bitPerfectActive = active
        updateRegistration()
    }

    /** Re-anchors the soundstage straight ahead on the next sensor reading. */
    fun recenter() {
        recenterPending = true
        target.angleDeg = 0f
    }

    private fun shouldRun(): Boolean =
        available && settingOn && playing && headphones && screenOn && !casting && !bitPerfectActive

    private fun updateRegistration() {
        if (shouldRun()) {
            registerSensor()
        } else {
            unregisterSensor()
            target.angleDeg = 0f
            target.enabled = false
        }
    }

    private fun registerSensor() {
        if (registered) return
        val sensor = rotationSensor ?: return
        val manager = sensorManager ?: return
        val handler = ensureHandler()
        recenterPending = true
        calibrated = false
        lastEventNanos = 0L
        target.angleDeg = 0f
        target.enabled = true
        val ok = manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME, handler)
        registered = ok
        if (!ok) {
            target.enabled = false
            target.angleDeg = 0f
        }
    }

    private fun unregisterSensor() {
        if (!registered) return
        sensorManager?.unregisterListener(this)
        registered = false
        calibrated = false
        lastEventNanos = 0L
    }

    private fun ensureHandler(): Handler {
        sensorHandler?.let { return it }
        val thread = HandlerThread("aether-spatial").apply { start() }
        val handler = Handler(thread.looper)
        sensorThread = thread
        sensorHandler = handler
        return handler
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!registered || event.sensor.type != Sensor.TYPE_GAME_ROTATION_VECTOR) return
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)

        val nowNanos = event.timestamp
        if (recenterPending || !calibrated || SpatialMath.horizontalLengthSq(rotationMatrix, useXAxis) < SpatialMath.MIN_HORIZONTAL_SQ) {
            recenterPending = false
            useXAxis = SpatialMath.pickHorizontalAxisIsX(rotationMatrix)
            refYawRad = SpatialMath.axisYawRad(rotationMatrix, useXAxis)
            calibrated = true
            lastEventNanos = nowNanos
            target.angleDeg = 0f
            return
        }

        val currentYaw = SpatialMath.axisYawRad(rotationMatrix, useXAxis)
        val rawDelta = SpatialMath.wrapPi(currentYaw - refYawRad)
        val dtSeconds = if (lastEventNanos > 0L && nowNanos > lastEventNanos) {
            ((nowNanos - lastEventNanos) / 1_000_000_000.0).coerceIn(0.0, 0.25)
        } else {
            0.0
        }
        lastEventNanos = nowNanos

        target.angleDeg = SpatialMath.applyDeadZoneAndClamp(rawDelta)
        refYawRad = SpatialMath.easeReference(refYawRad, currentYaw, dtSeconds)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
