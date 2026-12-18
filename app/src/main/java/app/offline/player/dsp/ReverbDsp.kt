package app.offline.player.dsp

import kotlin.math.roundToInt

internal class ReverbDsp {
    private var sampleRate = 48_000
    private var channels = 2
    private var environment = ReverbCatalog.find(ReverbCatalog.NONE_ID)
    private var intensity = 0.45f
    private var left = ChannelTank.tuned(48_000, spread = 0)
    private var right = ChannelTank.tuned(48_000, spread = 23)
    private var preDelayL = FloatArray(1)
    private var preDelayR = FloatArray(1)
    private var preIndex = 0
    private var preSize = 1

    fun configure(sampleRate: Int, channels: Int) {
        this.sampleRate = sampleRate.coerceAtLeast(8_000)
        this.channels = channels.coerceAtLeast(1)
        left = ChannelTank.tuned(this.sampleRate, spread = 0)
        right = ChannelTank.tuned(this.sampleRate, spread = 23)
        rebuildPredelay()
        apply(environment, intensity)
        reset()
    }

    fun set(environmentId: String, intensity: Float) {
        val next = ReverbCatalog.find(environmentId)
        val wet = intensity.coerceIn(0f, 1f)
        val changed = next.id != environment.id
        environment = next
        this.intensity = wet
        apply(next, wet)
        if (changed) reset()
    }

    fun reset() {
        left.reset()
        right.reset()
        preDelayL.fill(0f)
        preDelayR.fill(0f)
        preIndex = 0
    }

    fun processFrame(frame: FloatArray) {
        if (environment.id == ReverbCatalog.NONE_ID || intensity <= 0.001f || frame.isEmpty()) return
        val inL = frame[0]
        val inR = if (frame.size > 1) frame[1] else inL
        preDelayL[preIndex] = inL
        preDelayR[preIndex] = inR
        val read = (preIndex + 1) % preSize
        val delayedL = preDelayL[read]
        val delayedR = preDelayR[read]
        preIndex = (preIndex + 1) % preSize

        val wetL = left.process(delayedL)
        val wetR = if (channels > 1) right.process(delayedR) else wetL
        val width = environment.width.coerceIn(0f, 1f)
        val mixedL = wetL * width + wetR * (1f - width)
        val mixedR = wetR * width + wetL * (1f - width)
        val wet = (environment.wet * intensity * 1.35f).coerceIn(0f, 0.9f)
        val dry = (1f - wet * 0.8f).coerceAtLeast(0.18f)
        frame[0] = finite(inL * dry + mixedL * wet)
        if (frame.size > 1) frame[1] = finite(inR * dry + mixedR * wet)
    }

    private fun apply(environment: ReverbEnvironment, intensity: Float) {
        val room = environment.roomSize.coerceIn(0f, 0.98f)
        val damp = environment.damping.coerceIn(0f, 0.95f)
        left.set(room, damp)
        right.set(room, damp)
        rebuildPredelay()
        intensity.coerceIn(0f, 1f)
    }

    private fun rebuildPredelay() {
        val samples = ((environment.preDelayMs / 1000f) * sampleRate).roundToInt().coerceIn(1, sampleRate / 2)
        if (samples != preSize) {
            preSize = samples
            preDelayL = FloatArray(preSize)
            preDelayR = FloatArray(preSize)
            preIndex = 0
        }
    }

    private fun finite(value: Float): Float = if (value.isFinite()) value else 0f

    private class ChannelTank(
        private val combs: Array<Comb>,
        private val allpasses: Array<Allpass>,
    ) {
        fun set(room: Float, damp: Float) {
            combs.forEach { it.set(room, damp) }
        }

        fun reset() {
            combs.forEach { it.reset() }
            allpasses.forEach { it.reset() }
        }

        fun process(input: Float): Float {
            var sum = 0f
            combs.forEach { sum += it.process(input) }
            var sample = sum * 0.18f
            allpasses.forEach { sample = it.process(sample) }
            return if (sample.isFinite()) sample else 0f
        }

        companion object {
            private val combTuning = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)
            private val allpassTuning = intArrayOf(556, 441, 341, 225)

            fun tuned(sampleRate: Int, spread: Int): ChannelTank {
                val scale = sampleRate / 44100.0
                val combs = Array(combTuning.size) { index ->
                    Comb(scaleDelay(combTuning[index] + spread, scale))
                }
                val allpasses = Array(allpassTuning.size) { index ->
                    Allpass(scaleDelay(allpassTuning[index] + spread, scale))
                }
                return ChannelTank(combs, allpasses)
            }

            private fun scaleDelay(base: Int, scale: Double): Int =
                (base * scale).roundToInt().coerceAtLeast(1)
        }
    }

    private class Comb(size: Int) {
        private val buffer = FloatArray(size)
        private var index = 0
        private var filterStore = 0f
        private var feedback = 0.5f
        private var damp = 0.5f

        fun set(room: Float, damping: Float) {
            feedback = room.coerceIn(0f, 0.98f)
            damp = damping.coerceIn(0f, 0.95f)
        }

        fun reset() {
            buffer.fill(0f)
            index = 0
            filterStore = 0f
        }

        fun process(input: Float): Float {
            val output = buffer[index]
            filterStore = output * (1f - damp) + filterStore * damp
            if (!filterStore.isFinite() || kotlin.math.abs(filterStore) < 1e-15f) filterStore = 0f
            buffer[index] = finite(input + filterStore * feedback)
            index = (index + 1) % buffer.size
            return if (output.isFinite()) output else 0f
        }

        private fun finite(value: Float): Float = if (value.isFinite()) value.coerceIn(-4f, 4f) else 0f
    }

    private class Allpass(size: Int) {
        private val buffer = FloatArray(size)
        private var index = 0

        fun reset() {
            buffer.fill(0f)
            index = 0
        }

        fun process(input: Float): Float {
            val buffered = buffer[index]
            val output = -input + buffered
            buffer[index] = finite(input + buffered * 0.5f)
            index = (index + 1) % buffer.size
            return if (output.isFinite()) output else 0f
        }

        private fun finite(value: Float): Float = if (value.isFinite()) value.coerceIn(-4f, 4f) else 0f
    }
}
