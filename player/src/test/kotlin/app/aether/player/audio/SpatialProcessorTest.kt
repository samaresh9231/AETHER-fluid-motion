package app.aether.player.audio

import app.aether.player.automix.AudioBlock
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpatialProcessorTest {
    private val sampleRate = 48_000

    private fun sineBlock(frames: Int, freqHz: Double = 440.0, amp: Float = 0.8f, channels: Int = 2): AudioBlock {
        val block = AudioBlock(channelCount = channels, capacityFrames = frames)
        for (f in 0 until frames) {
            val v = (sin(2.0 * PI * freqHz * f / sampleRate) * amp).toFloat()
            val base = f * channels
            for (c in 0 until channels) block.samples[base + c] = v
        }
        block.setFrameCount(frames)
        return block
    }

    private fun rawCopy(block: AudioBlock): IntArray =
        IntArray(block.sampleCount) { java.lang.Float.floatToRawIntBits(block.samples[it]) }

    @Test
    fun disabledAndZeroAngleAreBitIdentical() {
        val target = SpatialTarget().apply { enabled = false; angleDeg = 0f }
        val processor = SpatialProcessor(target)
        processor.configure(sampleRate, 2)

        val block = sineBlock(1024)
        val before = rawCopy(block)
        processor.process(block)
        assertTrue(before.contentEquals(rawCopy(block)), "Disabled processor must leave samples bit-identical")

        target.enabled = true
        target.angleDeg = 0f
        processor.process(block)
        assertTrue(before.contentEquals(rawCopy(block)), "Angle 0 must leave samples bit-identical")
    }

    @Test
    fun monoAndMultichannelBypassBitIdentically() {
        val target = SpatialTarget().apply { enabled = true; angleDeg = 45f }
        val processor = SpatialProcessor(target)

        for (channels in listOf(1, 4, 6)) {
            processor.configure(sampleRate, channels)
            val block = sineBlock(512, channels = channels)
            val before = rawCopy(block)
            processor.process(block)
            assertTrue(before.contentEquals(rawCopy(block)), "$channels-channel audio must bypass bit-identically")
        }
    }

    @Test
    fun outputPeakNeverExceedsInputPeak() {
        val target = SpatialTarget().apply { enabled = true; angleDeg = 60f }
        val processor = SpatialProcessor(target)
        processor.configure(sampleRate, 2)

        val inputAmp = 0.75f
        val angles = floatArrayOf(0f, 60f, -60f, 30f, -45f, 0f, 60f)
        for (angle in angles) {
            target.angleDeg = angle
            val block = sineBlock(2048, freqHz = 997.0, amp = inputAmp)
            var inputPeak = 0f
            for (i in 0 until block.sampleCount) inputPeak = maxOf(inputPeak, abs(block.samples[i]))
            processor.process(block)
            var outputPeak = 0f
            for (i in 0 until block.sampleCount) outputPeak = maxOf(outputPeak, abs(block.samples[i]))
            assertTrue(outputPeak <= inputPeak + 1e-6f, "Output peak $outputPeak exceeded input peak $inputPeak at $angle deg")
        }
    }

    @Test
    fun noDiscontinuityWhenAngleJumps() {
        val target = SpatialTarget().apply { enabled = true; angleDeg = 0f }
        val processor = SpatialProcessor(target)
        processor.configure(sampleRate, 2)

        val frames = 1024
        val block = AudioBlock(2, frames)
        // Constant DC signal makes any smoothing step immediately visible.
        for (i in 0 until frames * 2) block.samples[i] = 0.5f
        block.setFrameCount(frames)
        processor.process(block)

        // Jump straight from 0 to +60 degrees.
        target.angleDeg = 60f
        val jumpBlock = AudioBlock(2, frames)
        for (i in 0 until frames * 2) jumpBlock.samples[i] = 0.5f
        jumpBlock.setFrameCount(frames)
        processor.process(jumpBlock)

        var maxStep = 0f
        for (f in 1 until frames) {
            maxStep = maxOf(maxStep, abs(jumpBlock.samples[f * 2] - jumpBlock.samples[(f - 1) * 2]))
            maxStep = maxOf(maxStep, abs(jumpBlock.samples[f * 2 + 1] - jumpBlock.samples[(f - 1) * 2 + 1]))
        }
        assertTrue(maxStep < 0.01f, "Expected smooth ramp on angle jump, got max sample step $maxStep")
    }

    @Test
    fun leftRightSymmetry() {
        val posTarget = SpatialTarget().apply { enabled = true; angleDeg = 40f }
        val negTarget = SpatialTarget().apply { enabled = true; angleDeg = -40f }
        val posProc = SpatialProcessor(posTarget).apply { configure(sampleRate, 2) }
        val negProc = SpatialProcessor(negTarget).apply { configure(sampleRate, 2) }

        val frames = 4096
        val posBlock = AudioBlock(2, frames)
        val negBlock = AudioBlock(2, frames)
        for (f in 0 until frames) {
            val l = (sin(2.0 * PI * 440.0 * f / sampleRate) * 0.6).toFloat()
            val r = (cos(2.0 * PI * 660.0 * f / sampleRate) * 0.5).toFloat()
            posBlock.samples[f * 2] = l
            posBlock.samples[f * 2 + 1] = r
            // Swap input channels for the mirrored angle.
            negBlock.samples[f * 2] = r
            negBlock.samples[f * 2 + 1] = l
        }
        posBlock.setFrameCount(frames)
        negBlock.setFrameCount(frames)

        posProc.process(posBlock)
        negProc.process(negBlock)

        for (f in 0 until frames) {
            assertEquals(posBlock.samples[f * 2], negBlock.samples[f * 2 + 1], 1e-5f)
            assertEquals(posBlock.samples[f * 2 + 1], negBlock.samples[f * 2], 1e-5f)
        }
    }

    @Test
    fun yawWrapAcross180Degrees() {
        val nearPos = Math.toRadians(179.0)
        val nearNeg = Math.toRadians(-179.0)
        val delta = SpatialMath.wrapPi(nearNeg - nearPos)
        assertEquals(2.0, Math.toDegrees(delta), 1e-4)

        val back = SpatialMath.wrapPi(nearPos - nearNeg)
        assertEquals(-2.0, Math.toDegrees(back), 1e-4)
    }

    @Test
    fun deadZoneAndClamping() {
        assertEquals(0f, SpatialMath.applyDeadZoneAndClamp(Math.toRadians(2.5)), 1e-4f)
        assertEquals(0f, SpatialMath.applyDeadZoneAndClamp(Math.toRadians(-3.0)), 1e-4f)
        assertTrue(SpatialMath.applyDeadZoneAndClamp(Math.toRadians(13.0)) in 9.9f..10.1f)
        assertEquals(60f, SpatialMath.applyDeadZoneAndClamp(Math.toRadians(120.0)), 1e-4f)
        assertEquals(-60f, SpatialMath.applyDeadZoneAndClamp(Math.toRadians(-120.0)), 1e-4f)
    }

    @Test
    fun horizontalAxisSelectionWorksUprightFlatAndLandscape() {
        // Identity matrix (flat): both X and Y are horizontal, X ties and is selected.
        val flat = floatArrayOf(
            1f, 0f, 0f,
            0f, 1f, 0f,
            0f, 0f, 1f,
        )
        assertTrue(SpatialMath.pickHorizontalAxisIsX(flat))

        // Upright phone (rotated +90 deg around X): local Y points straight up (world Z), X stays horizontal.
        val upright = floatArrayOf(
            1f, 0f, 0f,
            0f, 0f, -1f,
            0f, 1f, 0f,
        )
        assertTrue(SpatialMath.pickHorizontalAxisIsX(upright))

        // Landscape phone (rotated +90 deg around Y): local X points vertical, Y stays horizontal.
        val landscape = floatArrayOf(
            0f, 0f, 1f,
            0f, 1f, 0f,
            -1f, 0f, 0f,
        )
        assertFalse(SpatialMath.pickHorizontalAxisIsX(landscape))
    }
}
