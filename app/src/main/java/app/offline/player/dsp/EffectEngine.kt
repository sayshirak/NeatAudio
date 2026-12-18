package app.offline.player.dsp

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

data class AudioEffectsState(
    val eqEnabled: Boolean = false,
    val gains: List<Float> = List(EqCatalog.BAND_COUNT) { 0f },
    val presetId: String = EqCatalog.FLAT_ID,
    val environmentId: String = ReverbCatalog.NONE_ID,
    val reverbIntensity: Float = 0.45f,
    val customPresets: List<CustomEqPreset> = emptyList(),
) {
    val reverbActive: Boolean
        get() = environmentId != ReverbCatalog.NONE_ID && reverbIntensity > 0.001f

    val processing: Boolean
        get() = eqEnabled || reverbActive
}

class EffectEngine {
    private val snapshot = AtomicReference(AudioEffectsState())
    private val equalizer = EqualizerDsp()
    private val reverb = ReverbDsp()
    private var sampleRate = 48_000
    private var channels = 2
    private var appliedGeneration = -1
    private val generation = AtomicInteger(0)

    fun update(state: AudioEffectsState) {
        snapshot.set(state)
        generation.incrementAndGet()
    }

    fun current(): AudioEffectsState = snapshot.get()

    fun configure(sampleRate: Int, channels: Int) {
        this.sampleRate = sampleRate.coerceAtLeast(8_000)
        this.channels = channels.coerceAtLeast(1)
        equalizer.configure(this.sampleRate, this.channels)
        reverb.configure(this.sampleRate, this.channels)
        appliedGeneration = -1
        applyIfNeeded()
    }

    fun reset() {
        equalizer.reset()
        reverb.reset()
    }

    fun processInterleaved(samples: FloatArray, frameCount: Int, channelCount: Int) {
        applyIfNeeded()
        val state = snapshot.get()
        if (!state.processing) return
        val frame = FloatArray(channelCount)
        var offset = 0
        repeat(frameCount) {
            for (ch in 0 until channelCount) frame[ch] = samples[offset + ch]
            if (state.eqEnabled) equalizer.processFrame(frame)
            if (state.reverbActive) reverb.processFrame(frame)
            for (ch in 0 until channelCount) {
                samples[offset + ch] = SoftLimiter.process(frame[ch])
            }
            offset += channelCount
        }
    }

    fun processShorts(input: ShortArray, output: ShortArray, channelCount: Int) {
        val state = snapshot.get()
        if (!state.processing) {
            input.copyInto(output)
            return
        }
        val floats = FloatArray(input.size) { index -> input[index] / 32768f }
        processInterleaved(floats, input.size / channelCount, channelCount)
        for (i in floats.indices) {
            val scaled = (floats[i] * 32767f).toInt().coerceIn(-32768, 32767)
            output[i] = scaled.toShort()
        }
    }

    fun processFloats(input: FloatArray, output: FloatArray, channelCount: Int) {
        val state = snapshot.get()
        if (!state.processing) {
            input.copyInto(output)
            return
        }
        input.copyInto(output)
        processInterleaved(output, output.size / channelCount, channelCount)
    }

    private fun applyIfNeeded() {
        val gen = generation.get()
        if (gen == appliedGeneration) return
        val state = snapshot.get()
        equalizer.setGains(state.gains)
        reverb.set(state.environmentId, state.reverbIntensity)
        appliedGeneration = gen
    }
}
