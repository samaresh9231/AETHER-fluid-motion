package app.aether.player.audio

import app.aether.player.automix.AudioBlock
import app.aether.player.automix.FloatAudioProcessor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Shared control target written by [SpatialTracker] on a background sensor thread and read
 * lock-free by every [SpatialProcessor] instance (each Automix player and the crossfade helper
 * own their own processor with independent delay lines).
 */
internal class SpatialTarget {
    /** Desired sound-source angle in degrees, clamped to [-60, +60]. Positive = right, negative = left. */
    @Volatile
    var angleDeg: Float = 0f

    /** True only when the effect should be actively engaged (setting on, headphones, playing, screen on, not casting). */
    @Volatile
    var enabled: Boolean = false
}

/**
 * Stereo phone-rotation spatial effect running last in [DspChain], after [app.aether.player.AudioMeter].
 *
 * This is a phone-rotation stereo effect using interaural time difference (fractional delay),
 * mild head-shadow attenuation, and normalized crossfeed — not true head-tracked spatial audio.
 *
 * ## Peak and bypass guarantees
 * - When disabled or settled at angle 0°, returns before reading any sample (bit-identical output).
 * - Stereo only: mono or multichannel blocks are bypassed untouched.
 * - Far ear: linearly interpolated fractional delay up to `0.6 ms * m`, gain `1 - 0.4 * m`.
 * - Near ear: `(near + 0.3 * m * far) / (1 + 0.3 * m)`.
 * - Because linear interpolation, crossfeed normalization, and wet/dry blending are all convex
 *   combinations with coefficients in `[0, 1]`, no output sample can exceed the input peak.
 * - Zero allocations, locks, or sensor calls on the audio thread.
 */
internal class SpatialProcessor(
    private val target: SpatialTarget,
) : FloatAudioProcessor {

    private var sampleRate = 0
    private var channelCount = 0
    private var maxDelayFrames = 0
    private var bufferLength = 0
    private var delayL = FloatArray(0)
    private var delayR = FloatArray(0)
    private var writePos = 0
    private var delayDirty = false

    /** One-pole smoothing coefficient (~30 ms time constant). */
    private var smoothCoeff = 0f

    /** Smoothed signed `sin(angle)` in `[-SIN_MAX_ANGLE, +SIN_MAX_ANGLE]`. */
    private var currentS = 0f

    /** Smoothed wet/dry mix in `[0, 1]` for click-free toggle fade in/out. */
    private var currentWet = 0f

    override fun configure(sampleRate: Int, channelCount: Int) {
        // Keep delay buffers across gapless track boundaries when format is unchanged.
        if (sampleRate == this.sampleRate && channelCount == this.channelCount) return
        this.sampleRate = sampleRate
        this.channelCount = channelCount
        writePos = 0
        delayDirty = false
        currentS = 0f
        currentWet = 0f

        if (sampleRate <= 0 || channelCount != STEREO_CHANNELS) {
            maxDelayFrames = 0
            bufferLength = 0
            delayL = FloatArray(0)
            delayR = FloatArray(0)
            smoothCoeff = 0f
            return
        }

        maxDelayFrames = (MAX_DELAY_SECONDS * sampleRate).toInt().coerceAtLeast(1)
        // Extra guard samples keep linear interpolation indices strictly inside the ring.
        bufferLength = maxDelayFrames + RING_PADDING
        delayL = FloatArray(bufferLength)
        delayR = FloatArray(bufferLength)
        smoothCoeff = (1.0 - exp(-1.0 / (SMOOTH_TIME_CONSTANT_SECONDS * sampleRate))).toFloat()
    }

    override fun process(block: AudioBlock) {
        val frames = block.frameCount
        if (frames == 0 || channelCount != STEREO_CHANNELS || sampleRate <= 0 || bufferLength == 0) return

        val enabled = target.enabled
        val targetDeg = if (enabled) target.angleDeg.coerceIn(-MAX_ANGLE_DEG, MAX_ANGLE_DEG) else 0f
        val targetWet = if (enabled) 1f else 0f

        // Fast bit-identical bypass before touching a single sample.
        if (!enabled && currentWet <= SETTLED_EPSILON && abs(currentS) <= SETTLED_EPSILON) {
            currentWet = 0f
            currentS = 0f
            clearDelayIfDirty()
            return
        }
        if (enabled && abs(targetDeg) <= ANGLE_ZERO_EPSILON && abs(currentS) <= SETTLED_EPSILON) {
            currentS = 0f
            // Still advance wet mix smoothly toward 1f without reading or modifying samples.
            currentWet = 1f
            clearDelayIfDirty()
            return
        }

        val targetS = sin(targetDeg * DEG_TO_RAD).toFloat()
        val coeff = smoothCoeff
        val maxDelay = maxDelayFrames.toFloat()
        val bufLen = bufferLength
        val bufL = delayL
        val bufR = delayR
        val samples = block.samples
        var wp = writePos
        var s = currentS
        var wet = currentWet
        delayDirty = true

        var sampleIdx = 0
        for (frame in 0 until frames) {
            s += (targetS - s) * coeff
            wet += (targetWet - wet) * coeff

            val inL = samples[sampleIdx]
            val inR = samples[sampleIdx + 1]

            // Write current stereo input into the circular delay lines.
            bufL[wp] = inL
            bufR[wp] = inR

            val absS = abs(s)
            val m = (absS / SIN_MAX_ANGLE).coerceIn(0f, 1f)
            val farDelay = m * maxDelay
            val farGain = 1f - FAR_ATTENUATION * m
            val cross = CROSSFEED_MAX * m
            val nearNorm = 1f / (1f + cross)

            val processedL: Float
            val processedR: Float
            if (s >= 0f) {
                // Sound source to the right: right ear is near, left ear is far (delayed & attenuated).
                val delayedL = readFractional(bufL, bufLen, wp, farDelay)
                processedL = delayedL * farGain
                processedR = (inR + cross * inL) * nearNorm
            } else {
                // Sound source to the left: left ear is near, right ear is far (delayed & attenuated).
                val delayedR = readFractional(bufR, bufLen, wp, farDelay)
                processedR = delayedR * farGain
                processedL = (inL + cross * inR) * nearNorm
            }

            samples[sampleIdx] = inL + (processedL - inL) * wet
            samples[sampleIdx + 1] = inR + (processedR - inR) * wet

            wp++
            if (wp >= bufLen) wp = 0
            sampleIdx += 2
        }

        writePos = wp
        currentS = if (abs(targetS) <= SETTLED_EPSILON && abs(s) <= SETTLED_EPSILON) 0f else s
        currentWet = when {
            !enabled && wet <= SETTLED_EPSILON -> 0f
            enabled && wet >= 1f - SETTLED_EPSILON -> 1f
            else -> wet
        }
        if (currentWet == 0f && currentS == 0f) {
            clearDelayIfDirty()
        }
    }

    override fun flush() {
        clearDelayIfDirty()
        writePos = 0
        if (!target.enabled) {
            currentWet = 0f
            currentS = 0f
        }
    }

    override fun reset() {
        delayL = FloatArray(0)
        delayR = FloatArray(0)
        bufferLength = 0
        maxDelayFrames = 0
        writePos = 0
        delayDirty = false
        sampleRate = 0
        channelCount = 0
        smoothCoeff = 0f
        currentS = 0f
        currentWet = 0f
    }

    private fun clearDelayIfDirty() {
        if (!delayDirty) return
        delayL.fill(0f)
        delayR.fill(0f)
        writePos = 0
        delayDirty = false
    }

    /** Linearly interpolated read [delayFrames] behind [wp] in a ring buffer of length [bufLen]. */
    private fun readFractional(buffer: FloatArray, bufLen: Int, wp: Int, delayFrames: Float): Float {
        if (delayFrames <= 0f) return buffer[wp]
        val d0 = delayFrames.toInt()
        val frac = delayFrames - d0
        var i0 = wp - d0
        if (i0 < 0) i0 += bufLen
        var i1 = i0 - 1
        if (i1 < 0) i1 += bufLen
        val s0 = buffer[i0]
        val s1 = buffer[i1]
        return s0 + (s1 - s0) * frac
    }

    companion object {
        const val STEREO_CHANNELS = 2
        const val MAX_ANGLE_DEG = 60f
        const val MAX_DELAY_SECONDS = 0.0006
        const val FAR_ATTENUATION = 0.4f
        const val CROSSFEED_MAX = 0.3f
        const val SMOOTH_TIME_CONSTANT_SECONDS = 0.030

        private const val RING_PADDING = 4
        private const val DEG_TO_RAD = (PI / 180.0).toFloat()
        private const val SIN_MAX_ANGLE = 0.8660254f // sin(60 degrees)
        private const val SETTLED_EPSILON = 1e-4f
        private const val ANGLE_ZERO_EPSILON = 1e-3f
    }
}
