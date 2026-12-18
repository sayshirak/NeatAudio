package app.offline.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessingPipeline
import androidx.media3.common.audio.AudioProcessor
import app.offline.player.dsp.AudioEffectsController
import app.offline.player.dsp.AudioEffectsState
import app.offline.player.dsp.EqCatalog
import app.offline.player.dsp.MemoryAudioEffectsStore
import app.offline.player.dsp.ReverbCatalog
import app.offline.player.playback.EffectsAudioProcessor
import app.offline.player.playback.LivePcmStage
import app.offline.player.playback.Media3PcmPath
import app.offline.player.playback.PlaybackDspGraph
import com.google.common.collect.ImmutableList
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class AudioEffectsPipelineTest {
    @Test
    fun floatOutputOmitsSinkProcessorsForHighResolutionPcm() {
        assertTrue(Media3PcmPath.sinkOmitsUserProcessors(C.ENCODING_PCM_FLOAT))
        assertTrue(Media3PcmPath.sinkOmitsUserProcessors(C.ENCODING_PCM_24BIT))
        assertTrue(Media3PcmPath.sinkOmitsUserProcessors(C.ENCODING_PCM_32BIT))
        assertFalse(Media3PcmPath.sinkOmitsUserProcessors(C.ENCODING_PCM_16BIT))
        assertFalse(Media3PcmPath.sinkOmitsUserProcessors(C.ENCODING_PCM_FLOAT, floatOutputEnabled = false))
    }

    @Test
    fun pipelinePassesThrough16BitAndFloatUntilEffectsAreEnabledMidStream() {
        assertMidStreamEqAndReverb(C.ENCODING_PCM_16BIT)
        assertMidStreamEqAndReverb(C.ENCODING_PCM_FLOAT)
    }

    @Test
    fun liveControllerUpdatesReachTheSameEngineThePipelineProcessorUses() {
        val controller = AudioEffectsController(MemoryAudioEffectsStore())
        val graph = PlaybackDspGraph(controller.engine)
        assertSame(controller.engine, graph.engine)
        assertSame(controller.engine, graph.sinkProcessor.engine)
        assertSame(controller.engine, graph.pathProcessor.engine)
        assertSame(graph.sinkProcessor.engine, graph.pathProcessor.engine)

        val pipeline = configuredPipeline(graph.pathProcessor, C.ENCODING_PCM_FLOAT)
        val drySamples = sineFloat(4_096, 48_000, 1_000.0, 0.25f)
        val dry = encode(drySamples, C.ENCODING_PCM_FLOAT)
        val bypassBytes = process(pipeline, dry)
        assertArrayEquals(dry, bypassBytes)
        val bypass = decode(bypassBytes, C.ENCODING_PCM_FLOAT)

        controller.update {
            it.copy(eqEnabled = true, gains = gainsWith(5, 12f), presetId = EqCatalog.CUSTOM_ID)
        }
        val boosted = decode(process(pipeline, dry), C.ENCODING_PCM_FLOAT)
        assertTrue(rmsFloat(boosted) > rmsFloat(bypass) * 1.4)

        controller.update {
            it.copy(
                eqEnabled = false,
                environmentId = "cathedral",
                reverbIntensity = 0.6f,
            )
        }
        val excitedSamples = impulseThenSilence(48_000)
        val wet = decode(process(pipeline, encode(excitedSamples, C.ENCODING_PCM_FLOAT)), C.ENCODING_PCM_FLOAT)
        val tail = rmsFloat(wet.copyOfRange(wet.size / 2, wet.size))
        assertTrue("cathedral tail missing after live controller update", tail > 0.002)
        assertTrue(wet.indices.any { abs(wet[it] - excitedSamples[it]) > 0.001f })
    }

    @Test
    fun livePcmStageStaysActiveAndAppliesEffectsWithoutReconfigure() {
        val controller = AudioEffectsController(MemoryAudioEffectsStore())
        val stage = LivePcmStage(EffectsAudioProcessor(controller.engine))
        stage.configure(48_000, 2, C.ENCODING_PCM_FLOAT)
        assertTrue(stage.isConfigured)
        assertTrue(stage.processor.isActive)

        val dry = floatBuffer(sineFloat(2_048, 48_000, 31.0, 0.2f))
        val bypass = readFloat(stage.process(dry))
        assertEquals(2_048 * 2, bypass.size)

        controller.update {
            it.copy(eqEnabled = true, gains = gainsWith(0, 12f), presetId = "bass")
        }
        val boosted = readFloat(stage.process(floatBuffer(sineFloat(2_048, 48_000, 31.0, 0.2f))))
        assertTrue(
            "bass boost rms ${rmsFloat(boosted)} vs bypass ${rmsFloat(bypass)}",
            rmsFloat(boosted) > rmsFloat(bypass) * 1.6,
        )
    }

    @Test
    fun playbackServiceBindsTheSharedEffectsEngineIntoTheRendererFactory() {
        val service = readMain("playback/PlaybackService.kt")
        val factory = readMain("playback/HifiRenderersFactory.kt")
        val sink = readMain("playback/SampleAccurateAudioSink.kt")
        assertTrue(service.contains("graph.effects.engine"))
        assertTrue(service.contains("PlaybackDspGraph"))
        assertTrue(service.contains("HifiRenderersFactory"))
        assertTrue(factory.contains("setAudioProcessors(arrayOf(dsp.sinkProcessor))"))
        assertTrue(factory.contains("SampleAccurateAudioSink(delegate, dsp.pathProcessor)"))
        assertTrue(factory.contains("setEnableFloatOutput(true)"))
        assertTrue(factory.contains("audioSink"))
        assertTrue(sink.contains("Media3PcmPath.sinkOmitsUserProcessors"))
        assertTrue(sink.contains("stage.process"))
        assertTrue(sink.contains("OFFLOAD_MODE_DISABLED"))
    }

    private fun assertMidStreamEqAndReverb(encoding: Int) {
        val controller = AudioEffectsController(MemoryAudioEffectsStore())
        val processor = EffectsAudioProcessor(controller.engine)
        val pipeline = configuredPipeline(processor, encoding)
        assertTrue(processor.isActive)
        assertTrue(pipeline.isOperational)

        val tone = sineFloat(8_192, 48_000, 1_000.0, 0.22f)
        val encoded = encode(tone, encoding)
        val bypass = process(pipeline, encoded)
        assertArrayEquals("bypass must be bit-exact for encoding $encoding", encoded, bypass)

        controller.update {
            AudioEffectsState(eqEnabled = true, gains = gainsWith(5, 12f), presetId = EqCatalog.CUSTOM_ID)
        }
        val boosted = decode(process(pipeline, encoded), encoding)
        controller.update {
            AudioEffectsState(eqEnabled = true, gains = gainsWith(5, -12f), presetId = EqCatalog.CUSTOM_ID)
        }
        val cut = decode(process(pipeline, encoded), encoding)
        assertTrue(
            "EQ boost/cut had no effect for encoding $encoding",
            rmsFloat(boosted) > rmsFloat(cut) * 2.0,
        )
        assertTrue(rmsFloat(boosted) > rmsFloat(tone) * 1.25)

        controller.update {
            AudioEffectsState(environmentId = "bathroom", reverbIntensity = 0.7f)
        }
        val dryTailInput = impulseThenSilence(24_000)
        val wet = decode(process(pipeline, encode(dryTailInput, encoding)), encoding)
        // Bathroom decay is short, so measure the early tail while the dry input is already silent.
        val tailStart = 480 * 2
        val tailEnd = 4_800 * 2
        val dryTail = rmsFloat(dryTailInput.copyOfRange(tailStart, tailEnd))
        val wetTail = rmsFloat(wet.copyOfRange(tailStart, tailEnd))
        assertTrue(
            "reverb tail missing for encoding $encoding wet=$wetTail dry=$dryTail peak=${wet.maxOf { abs(it) }}",
            wetTail > dryTail + 0.002,
        )
        assertTrue(wetTail > 0.002)
    }

    private fun configuredPipeline(processor: EffectsAudioProcessor, encoding: Int): AudioProcessingPipeline {
        val pipeline = AudioProcessingPipeline(ImmutableList.of(processor))
        pipeline.configure(AudioProcessor.AudioFormat(48_000, 2, encoding))
        pipeline.flush(AudioProcessor.StreamMetadata.DEFAULT)
        return pipeline
    }

    private fun process(pipeline: AudioProcessingPipeline, pcm: ByteArray): ByteArray {
        val input = ByteBuffer.allocateDirect(pcm.size).order(ByteOrder.nativeOrder())
        input.put(pcm)
        input.flip()
        val collected = ArrayList<Byte>()
        var guard = 0
        while (input.hasRemaining() && guard < 10_000) {
            guard += 1
            pipeline.queueInput(input)
            drain(pipeline, collected)
        }
        drain(pipeline, collected)
        check(!input.hasRemaining()) { "pipeline left ${input.remaining()} bytes unconsumed" }
        return collected.toByteArray()
    }

    private fun drain(pipeline: AudioProcessingPipeline, collected: MutableList<Byte>) {
        while (true) {
            val output = pipeline.getOutput()
            if (!output.hasRemaining()) return
            while (output.hasRemaining()) collected += output.get()
        }
    }

    private fun encode(samples: FloatArray, encoding: Int): ByteArray {
        return when (encoding) {
            C.ENCODING_PCM_FLOAT -> {
                val buffer = ByteBuffer.allocate(samples.size * 4).order(ByteOrder.LITTLE_ENDIAN)
                samples.forEach { buffer.putFloat(it) }
                buffer.array()
            }
            C.ENCODING_PCM_16BIT -> {
                val buffer = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
                samples.forEach { sample ->
                    buffer.putShort((sample * 32767f).toInt().coerceIn(-32768, 32767).toShort())
                }
                buffer.array()
            }
            else -> error("unsupported test encoding $encoding")
        }
    }

    private fun decode(pcm: ByteArray, encoding: Int): FloatArray {
        val buffer = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
        return when (encoding) {
            C.ENCODING_PCM_FLOAT -> FloatArray(pcm.size / 4) { buffer.float }
            C.ENCODING_PCM_16BIT -> FloatArray(pcm.size / 2) { buffer.short / 32768f }
            else -> error("unsupported test encoding $encoding")
        }
    }

    private fun sineFloat(frames: Int, sampleRate: Int, freq: Double, amplitude: Float): FloatArray {
        val out = FloatArray(frames * 2)
        for (i in 0 until frames) {
            val sample = (amplitude * sin(2.0 * PI * freq * i / sampleRate)).toFloat()
            out[i * 2] = sample
            out[i * 2 + 1] = sample
        }
        return out
    }

    private fun impulseThenSilence(frames: Int): FloatArray {
        val out = FloatArray(frames * 2)
        out[0] = 0.9f
        out[1] = 0.9f
        return out
    }

    private fun floatBuffer(samples: FloatArray): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(samples.size * 4).order(ByteOrder.nativeOrder())
        samples.forEach { buffer.putFloat(it) }
        buffer.flip()
        return buffer
    }

    private fun readFloat(buffer: ByteBuffer): FloatArray {
        val ordered = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(ordered.remaining() / 4) { ordered.float }
    }

    private fun gainsWith(index: Int, db: Float): List<Float> = MutableList(EqCatalog.BAND_COUNT) { 0f }.also {
        it[index] = db
    }

    private fun rmsFloat(samples: FloatArray): Double {
        var sum = 0.0
        samples.forEach { sum += it * it }
        return sqrt(sum / samples.size.coerceAtLeast(1))
    }

    private fun readMain(relative: String): String {
        val file = java.io.File("src/main/java/app/offline/player/$relative")
        val fallback = java.io.File("app/src/main/java/app/offline/player/$relative")
        return (if (file.exists()) file else fallback).readText()
    }
}
