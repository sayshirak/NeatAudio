package app.offline.player.playback

import androidx.media3.common.audio.AudioProcessingPipeline
import androidx.media3.common.audio.AudioProcessor
import com.google.common.collect.ImmutableList
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Runs [EffectsAudioProcessor] through Media3's real [AudioProcessingPipeline].
 * Used on the float / high-resolution path that [androidx.media3.exoplayer.audio.DefaultAudioSink]
 * does not feed to user processors.
 */
class LivePcmStage(
    val processor: EffectsAudioProcessor,
) {
    private val pipeline = AudioProcessingPipeline(ImmutableList.of(processor))
    private var configured: AudioProcessor.AudioFormat? = null

    val isConfigured: Boolean
        get() = configured != null && pipeline.isOperational

    fun configure(sampleRate: Int, channelCount: Int, encoding: Int) {
        val format = AudioProcessor.AudioFormat(sampleRate, channelCount, encoding)
        if (format == configured && pipeline.isOperational) return
        pipeline.configure(format)
        pipeline.flush(AudioProcessor.StreamMetadata.DEFAULT)
        configured = format
        check(pipeline.isOperational) {
            "Effects processor stayed inactive for $format"
        }
    }

    fun flush() {
        if (configured != null) {
            pipeline.flush(AudioProcessor.StreamMetadata.DEFAULT)
        }
    }

    fun reset() {
        pipeline.reset()
        configured = null
    }

    /**
     * Processes every remaining byte of [input] and returns a new direct buffer.
     * Does not change [input]'s position, so a sink retry can resubmit the same buffer.
     */
    fun process(input: ByteBuffer): ByteBuffer {
        check(isConfigured) { "Live PCM stage is not configured" }
        val direct = directView(input)
        val chunks = ArrayList<ByteArray>()
        var total = 0
        var guard = 0
        while (direct.hasRemaining() && guard < 10_000) {
            guard += 1
            val before = direct.remaining()
            pipeline.queueInput(direct)
            total += drain(chunks)
            if (direct.remaining() == before && total == 0) break
        }
        total += drain(chunks)
        check(!direct.hasRemaining()) { "Effects pipeline did not consume the PCM buffer" }
        val copy = ByteBuffer.allocateDirect(total).order(ByteOrder.nativeOrder())
        chunks.forEach { copy.put(it) }
        copy.flip()
        return copy
    }

    private fun drain(chunks: MutableList<ByteArray>): Int {
        var added = 0
        while (true) {
            val output = pipeline.getOutput()
            if (!output.hasRemaining()) return added
            val bytes = ByteArray(output.remaining())
            output.get(bytes)
            chunks += bytes
            added += bytes.size
        }
    }

    private fun directView(input: ByteBuffer): ByteBuffer {
        if (input.isDirect) {
            val view = input.duplicate()
            view.order(input.order())
            return view
        }
        val copy = ByteBuffer.allocateDirect(input.remaining()).order(ByteOrder.nativeOrder())
        val duplicate = input.duplicate()
        copy.put(duplicate)
        copy.flip()
        return copy
    }
}
