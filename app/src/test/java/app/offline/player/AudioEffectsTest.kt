package app.offline.player

import app.offline.player.dsp.AudioEffectsController
import app.offline.player.dsp.AudioEffectsState
import app.offline.player.dsp.CustomEqPreset
import app.offline.player.dsp.EffectEngine
import app.offline.player.dsp.EqCatalog
import app.offline.player.dsp.MemoryAudioEffectsStore
import app.offline.player.dsp.ReverbCatalog
import app.offline.player.dsp.decodeCustom
import app.offline.player.dsp.decodeGains
import app.offline.player.dsp.encodeCustom
import app.offline.player.dsp.encodeGains
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class AudioEffectsTest {
    @Test
    fun bypassIsBitExactWhenEqualizerAndReverbAreOff() {
        val engine = EffectEngine()
        engine.configure(48_000, 2)
        engine.update(AudioEffectsState())

        val shorts = ShortArray(512) { index -> ((index * 37) % 2000 - 1000).toShort() }
        val shortOut = ShortArray(shorts.size)
        engine.processShorts(shorts, shortOut, 2)
        assertArrayEquals(shorts, shortOut)

        val floats = FloatArray(512) { index -> ((index % 50) - 25) / 40f }
        val floatOut = FloatArray(floats.size)
        engine.processFloats(floats, floatOut, 2)
        assertArrayEquals(floats, floatOut, 0f)
    }

    @Test
    fun equalizerChangesBandEnergyAndLimiterKeepsBoostedOutputBounded() {
        val sampleRate = 48_000
        val frames = 8_192
        val dry = sine(frames, sampleRate, 1_000.0, 0.25f)

        val flat = processEq(dry, sampleRate, List(10) { 0f })
        val boosted = processEq(dry, sampleRate, gainsWith(5, 12f))
        val cut = processEq(dry, sampleRate, gainsWith(5, -12f))
        assertTrue(rms(boosted) > rms(cut) * 2.0)
        assertTrue(rms(flat) > 0.05)

        val loud = sine(frames, sampleRate, 80.0, 0.95f)
        val engine = preparedEngine(sampleRate, AudioEffectsState(eqEnabled = true, gains = List(10) { 12f }))
        val output = FloatArray(loud.size)
        engine.processFloats(loud, output, 2)
        output.forEach { sample ->
            assertTrue(sample.isFinite())
            assertTrue(abs(sample) <= 1f)
        }
        assertTrue(output.any { abs(it) > 0.2f })
    }

    @Test
    fun reverbStaysFiniteAndStableForEveryEnvironment() {
        val sampleRate = 48_000
        ReverbCatalog.all.filter { it.id != ReverbCatalog.NONE_ID }.forEach { environment ->
            val engine = preparedEngine(
                sampleRate,
                AudioEffectsState(environmentId = environment.id, reverbIntensity = 1f),
            )
            val exciteFrames = sampleRate / 5
            val totalFrames = sampleRate * 2
            val input = FloatArray(totalFrames * 2)
            input[0] = 0.9f
            input[1] = 0.9f
            for (i in 2 until exciteFrames * 2) {
                input[i] = (((i * 13) % 17) - 8) / 40f
            }
            val output = FloatArray(input.size)
            engine.processFloats(input, output, 2)
            var peak = 0f
            output.forEach { sample ->
                assertTrue("${environment.id} produced a non-finite sample", sample.isFinite())
                peak = maxOf(peak, abs(sample))
                assertTrue("${environment.id} exceeded full scale", abs(sample) <= 1f)
            }
            assertTrue("${environment.id} stayed silent", peak > 0.01f)
            val tail = rms(output.copyOfRange(output.size - 4_000, output.size))
            val early = rms(output.copyOfRange(0, exciteFrames * 2))
            assertTrue("${environment.id} grew instead of decaying", tail < early)
        }
    }

    @Test
    fun customPresetsAndEffectStatePersist() {
        val store = MemoryAudioEffectsStore()
        val controller = AudioEffectsController(store)
        assertFalse(controller.state().eqEnabled)
        assertEquals(ReverbCatalog.NONE_ID, controller.state().environmentId)

        val gains = listOf(1f, 2f, 3f, 0f, -1f, -2f, 0.5f, 1.5f, 2.5f, 3.5f)
        controller.update {
            it.copy(eqEnabled = true, gains = gains, presetId = EqCatalog.CUSTOM_ID, environmentId = "cathedral", reverbIntensity = 0.7f)
        }
        val saved = controller.update { state ->
            val preset = CustomEqPreset("custom-1", "Night run", state.gains)
            state.copy(customPresets = state.customPresets + preset, presetId = preset.id)
        }
        assertEquals(1, saved.customPresets.size)
        assertEquals("Night run", store.read().customPresets.single().name)
        assertEquals("cathedral", MemoryAudioEffectsStore(store.read()).read().environmentId)
        assertTrue(store.read().eqEnabled)
        assertEquals(0.7f, store.read().reverbIntensity, 0.0001f)

        val encoded = encodeCustom(store.read().customPresets)
        assertEquals(store.read().customPresets, decodeCustom(encoded))
        assertEquals(gains, decodeGains(encodeGains(gains)))

        controller.update { it.copy(customPresets = emptyList(), presetId = EqCatalog.CUSTOM_ID) }
        assertTrue(store.read().customPresets.isEmpty())
        assertEquals(AudioEffectsState(), MemoryAudioEffectsStore().read())
    }

    private fun preparedEngine(sampleRate: Int, state: AudioEffectsState): EffectEngine {
        val engine = EffectEngine()
        engine.configure(sampleRate, 2)
        engine.update(state)
        return engine
    }

    private fun processEq(input: FloatArray, sampleRate: Int, gains: List<Float>): FloatArray {
        val engine = preparedEngine(sampleRate, AudioEffectsState(eqEnabled = true, gains = gains))
        val output = FloatArray(input.size)
        engine.processFloats(input, output, 2)
        return output
    }

    private fun sine(frames: Int, sampleRate: Int, freq: Double, amplitude: Float): FloatArray {
        val out = FloatArray(frames * 2)
        for (i in 0 until frames) {
            val sample = (amplitude * sin(2.0 * PI * freq * i / sampleRate)).toFloat()
            out[i * 2] = sample
            out[i * 2 + 1] = sample
        }
        return out
    }

    private fun gainsWith(index: Int, db: Float): List<Float> = MutableList(10) { 0f }.also { it[index] = db }

    private fun rms(samples: FloatArray): Double {
        var sum = 0.0
        samples.forEach { sum += it * it }
        return sqrt(sum / samples.size.coerceAtLeast(1))
    }
}
