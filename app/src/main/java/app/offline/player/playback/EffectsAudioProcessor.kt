package app.offline.player.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import app.offline.player.dsp.EffectEngine
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * PCM processor for the 10-band EQ and environment reverb.
 *
 * [isActive] stays true for every supported PCM encoding, including when EQ and reverb
 * are both off. Media3's [androidx.media3.common.audio.AudioProcessingPipeline] snapshots
 * active processors at configure time; an inactive processor would be skipped for the
 * rest of the track, so a later toggle would never reach [queueInput]. When effects are
 * off the processor copies bytes through unchanged.
 */
class EffectsAudioProcessor(
    val engine: EffectEngine,
) : BaseAudioProcessor() {
    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (!Media3PcmPath.isSupportedPcm(inputAudioFormat.encoding)) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        if (inputAudioFormat.channelCount < 1 || inputAudioFormat.sampleRate <= 0) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        engine.configure(inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
        // Returning the input format keeps the processor active for the whole track.
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val output = replaceOutputBuffer(remaining)
        val order = ByteOrder.LITTLE_ENDIAN
        inputBuffer.order(order)
        output.order(order)
        if (!engine.current().processing) {
            output.put(inputBuffer)
            output.flip()
            return
        }
        val encoding = inputAudioFormat.encoding
        val channels = inputAudioFormat.channelCount
        val bytesPerSample = bytesPerSample(encoding)
        val sampleCount = remaining / bytesPerSample
        val frameCount = sampleCount / channels
        val usable = frameCount * channels
        val samples = FloatArray(usable)
        decode(inputBuffer, encoding, samples, usable)
        engine.processInterleaved(samples, frameCount, channels)
        encode(output, encoding, samples, usable)
        // Copy any trailing partial sample so the input is fully consumed.
        if (inputBuffer.hasRemaining()) {
            output.put(inputBuffer)
        }
        output.flip()
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        engine.reset()
    }

    override fun onReset() {
        engine.reset()
    }

    private fun decode(input: ByteBuffer, encoding: Int, out: FloatArray, count: Int) {
        when (encoding) {
            C.ENCODING_PCM_8BIT -> {
                for (i in 0 until count) {
                    out[i] = ((input.get().toInt() and 0xFF) - 128) / 128f
                }
            }
            C.ENCODING_PCM_16BIT -> {
                val shorts = input.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                for (i in 0 until count) out[i] = shorts.get() / 32768f
                input.position(input.position() + count * 2)
            }
            C.ENCODING_PCM_16BIT_BIG_ENDIAN -> {
                for (i in 0 until count) {
                    val hi = input.get().toInt()
                    val lo = input.get().toInt() and 0xFF
                    out[i] = ((hi shl 8) or lo).toShort() / 32768f
                }
            }
            C.ENCODING_PCM_24BIT -> {
                for (i in 0 until count) {
                    val b0 = input.get().toInt() and 0xFF
                    val b1 = input.get().toInt() and 0xFF
                    val b2 = input.get().toInt()
                    val packed = (b2 shl 16) or (b1 shl 8) or b0
                    out[i] = packed / 8388608f
                }
            }
            C.ENCODING_PCM_24BIT_BIG_ENDIAN -> {
                for (i in 0 until count) {
                    val b0 = input.get().toInt()
                    val b1 = input.get().toInt() and 0xFF
                    val b2 = input.get().toInt() and 0xFF
                    val packed = (b0 shl 16) or (b1 shl 8) or b2
                    out[i] = packed / 8388608f
                }
            }
            C.ENCODING_PCM_32BIT -> {
                val ints = input.order(ByteOrder.LITTLE_ENDIAN).asIntBuffer()
                for (i in 0 until count) out[i] = ints.get() / 2147483648f
                input.position(input.position() + count * 4)
            }
            C.ENCODING_PCM_32BIT_BIG_ENDIAN -> {
                for (i in 0 until count) {
                    out[i] = input.order(ByteOrder.BIG_ENDIAN).int / 2147483648f
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                val floats = input.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                floats.get(out, 0, count)
                input.position(input.position() + count * 4)
            }
            else -> throw IllegalStateException("Unsupported PCM encoding $encoding")
        }
    }

    private fun encode(output: ByteBuffer, encoding: Int, samples: FloatArray, count: Int) {
        when (encoding) {
            C.ENCODING_PCM_8BIT -> {
                for (i in 0 until count) {
                    val value = (samples[i] * 128f).toInt().coerceIn(-128, 127) + 128
                    output.put(value.toByte())
                }
            }
            C.ENCODING_PCM_16BIT -> {
                output.order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until count) {
                    val value = (samples[i] * 32767f).toInt().coerceIn(-32768, 32767)
                    output.putShort(value.toShort())
                }
            }
            C.ENCODING_PCM_16BIT_BIG_ENDIAN -> {
                output.order(ByteOrder.BIG_ENDIAN)
                for (i in 0 until count) {
                    val value = (samples[i] * 32767f).toInt().coerceIn(-32768, 32767)
                    output.putShort(value.toShort())
                }
            }
            C.ENCODING_PCM_24BIT -> {
                for (i in 0 until count) {
                    val value = (samples[i] * 8388607f).toInt().coerceIn(-8388608, 8388607)
                    output.put((value and 0xFF).toByte())
                    output.put(((value shr 8) and 0xFF).toByte())
                    output.put(((value shr 16) and 0xFF).toByte())
                }
            }
            C.ENCODING_PCM_24BIT_BIG_ENDIAN -> {
                for (i in 0 until count) {
                    val value = (samples[i] * 8388607f).toInt().coerceIn(-8388608, 8388607)
                    output.put(((value shr 16) and 0xFF).toByte())
                    output.put(((value shr 8) and 0xFF).toByte())
                    output.put((value and 0xFF).toByte())
                }
            }
            C.ENCODING_PCM_32BIT -> {
                output.order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until count) {
                    val value = (samples[i].toDouble() * 2147483647.0).toInt()
                    output.putInt(value)
                }
            }
            C.ENCODING_PCM_32BIT_BIG_ENDIAN -> {
                output.order(ByteOrder.BIG_ENDIAN)
                for (i in 0 until count) {
                    val value = (samples[i].toDouble() * 2147483647.0).toInt()
                    output.putInt(value)
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                output.order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until count) output.putFloat(samples[i])
            }
            else -> throw IllegalStateException("Unsupported PCM encoding $encoding")
        }
    }

    private fun bytesPerSample(encoding: Int): Int = when (encoding) {
        C.ENCODING_PCM_8BIT -> 1
        C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> 2
        C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> 3
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN, C.ENCODING_PCM_FLOAT -> 4
        else -> 1
    }
}
