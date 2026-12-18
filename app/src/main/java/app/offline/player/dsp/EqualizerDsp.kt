package app.offline.player.dsp

import kotlin.math.log10
import kotlin.math.pow

internal class EqualizerDsp {
    private var sampleRate = 48_000
    private var channels = 2
    private var filters: Array<Array<Biquad>> = emptyArray()
    private var coeffs: List<BiquadCoeffs> = emptyList()
    private var preamp = 1.0
    private var gains = List(EqCatalog.BAND_COUNT) { 0f }

    fun configure(sampleRate: Int, channels: Int) {
        this.sampleRate = sampleRate.coerceAtLeast(8_000)
        this.channels = channels.coerceAtLeast(1)
        filters = Array(this.channels) { Array(EqCatalog.BAND_COUNT) { Biquad() } }
        rebuild(gains)
        reset()
    }

    fun setGains(next: List<Float>) {
        val clamped = EqCatalog.clampGains(next)
        if (clamped == gains && coeffs.isNotEmpty()) return
        rebuild(clamped)
    }

    fun reset() {
        filters.forEach { channel -> channel.forEach { it.reset() } }
    }

    fun processFrame(frame: FloatArray) {
        for (ch in frame.indices) {
            var sample = frame[ch].toDouble() * preamp
            val chain = filters.getOrNull(ch) ?: continue
            for (filter in chain) sample = filter.process(sample)
            frame[ch] = sample.toFloat()
        }
    }

    fun preampDb(): Float = (20.0 * log10(preamp.coerceAtLeast(1e-6))).toFloat()

    private fun rebuild(next: List<Float>) {
        gains = next
        val sr = sampleRate.toDouble()
        coeffs = EqCatalog.frequenciesHz.mapIndexed { index, freq ->
            val gain = next[index].toDouble()
            when (index) {
                0 -> Rbj.lowShelf(sr, freq.toDouble(), gain)
                EqCatalog.BAND_COUNT - 1 -> Rbj.highShelf(sr, freq.toDouble(), gain)
                else -> Rbj.peaking(sr, freq.toDouble(), gain, q = 1.414)
            }
        }
        filters.forEach { channel ->
            channel.forEachIndexed { index, filter -> filter.set(coeffs[index]) }
        }
        preamp = headroom(coeffs, sr)
    }

    companion object {
        fun responseDb(gains: List<Float>, sampleRate: Int, freqHz: Float): Float {
            val sr = sampleRate.coerceAtLeast(8_000).toDouble()
            val clamped = EqCatalog.clampGains(gains)
            val coeffs = EqCatalog.frequenciesHz.mapIndexed { index, freq ->
                val gain = clamped[index].toDouble()
                when (index) {
                    0 -> Rbj.lowShelf(sr, freq.toDouble(), gain)
                    EqCatalog.BAND_COUNT - 1 -> Rbj.highShelf(sr, freq.toDouble(), gain)
                    else -> Rbj.peaking(sr, freq.toDouble(), gain, q = 1.414)
                }
            }
            val mag = cascade(coeffs, freqHz.toDouble(), sr) * headroom(coeffs, sr)
            return (20.0 * log10(mag.coerceAtLeast(1e-6))).toFloat()
        }

        fun curve(gains: List<Float>, sampleRate: Int = 48_000, points: Int = 96): List<Float> {
            val count = points.coerceAtLeast(2)
            val minHz = 20.0
            val maxHz = 20_000.0
            return List(count) { index ->
                val t = index.toDouble() / (count - 1)
                val freq = minHz * (maxHz / minHz).pow(t)
                responseDb(gains, sampleRate, freq.toFloat())
            }
        }

        private fun headroom(coeffs: List<BiquadCoeffs>, sampleRate: Double): Double {
            var peak = 1.0
            val steps = 48
            for (i in 0..steps) {
                val t = i.toDouble() / steps
                val freq = 20.0 * (20_000.0 / 20.0).pow(t)
                peak = maxOf(peak, cascade(coeffs, freq, sampleRate))
            }
            // A single +12 dB band peaks near 4x. Leave that boost intact and let the
            // soft limiter catch overs. Pulling the whole curve down to unity cancelled
            // the band the listener just raised.
            val ceiling = 4.0
            return if (peak > ceiling) ceiling / peak else 1.0
        }

        private fun cascade(coeffs: List<BiquadCoeffs>, freq: Double, sampleRate: Double): Double {
            var mag = 1.0
            coeffs.forEach { mag *= it.magnitude(freq, sampleRate) }
            return mag
        }
    }
}

internal object SoftLimiter {
    fun process(sample: Float): Float {
        if (!sample.isFinite()) return 0f
        val threshold = 0.95f
        val magnitude = kotlin.math.abs(sample)
        if (magnitude <= threshold) return sample
        val sign = if (sample < 0f) -1f else 1f
        val over = magnitude - threshold
        val shaped = threshold + (1f - threshold) * kotlin.math.tanh(over / (1f - threshold))
        return (sign * shaped).coerceIn(-1f, 1f)
    }
}
