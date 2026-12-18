package app.offline.player.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import java.nio.ByteBuffer

@OptIn(UnstableApi::class)
class SampleAccurateAudioSink(
    delegate: AudioSink,
    pathProcessor: EffectsAudioProcessor,
) : ForwardingAudioSink(delegate) {
    @Volatile var alignToUs: Long = 0L
    @Volatile var clipEndUs: Long = C.TIME_END_OF_SOURCE

    private val stage = LivePcmStage(pathProcessor)
    private var bytesPerFrame: Int = 0
    private var sampleRate: Int = 0
    private var channelCount: Int = 0
    private var pcmEncoding: Int = C.ENCODING_INVALID
    private var processLocally: Boolean = false
    private var trimmedBuffer: ByteBuffer? = null
    private var adjustedTimeUs: Long = 0L
    private var heldOutput: ByteBuffer? = null
    private var heldInput: ByteBuffer? = null

    fun arm(alignPeriodUs: Long, endPeriodUs: Long) {
        alignToUs = alignPeriodUs
        clipEndUs = endPeriodUs
    }

    override fun configure(inputFormat: Format, specifiedBufferSize: Int, outputChannels: IntArray?) {
        sampleRate = inputFormat.sampleRate
        channelCount = outputChannels?.size ?: inputFormat.channelCount
        pcmEncoding = inputFormat.pcmEncoding
        bytesPerFrame = runCatching { Util.getPcmFrameSize(pcmEncoding, channelCount) }.getOrDefault(0)
        processLocally = MimeTypes.AUDIO_RAW == inputFormat.sampleMimeType &&
            Media3PcmPath.sinkOmitsUserProcessors(pcmEncoding) &&
            Media3PcmPath.isSupportedPcm(pcmEncoding) &&
            sampleRate > 0 &&
            channelCount > 0
        clearHeld()
        trimmedBuffer = null
        if (processLocally) {
            stage.configure(sampleRate, channelCount, pcmEncoding)
        }
        super.configure(inputFormat, specifiedBufferSize, outputChannels)
    }

    override fun handleDiscontinuity() {
        clearHeld()
        trimmedBuffer = null
        super.handleDiscontinuity()
    }

    override fun flush() {
        clearHeld()
        trimmedBuffer = null
        stage.flush()
        super.flush()
    }

    override fun reset() {
        clearHeld()
        trimmedBuffer = null
        stage.reset()
        super.reset()
    }

    override fun setOffloadMode(offloadMode: Int) {
        // Offload writes encoded frames straight to AudioTrack and never reaches the EQ.
        super.setOffloadMode(DefaultAudioSink.OFFLOAD_MODE_DISABLED)
    }

    override fun handleBuffer(
        buffer: ByteBuffer,
        presentationTimeUs: Long,
        encodedAccessUnitCount: Int,
    ): Boolean {
        if (heldInput === buffer && heldOutput != null) {
            return drainHeld(buffer, presentationTimeUs, encodedAccessUnitCount)
        }
        val timeUs = if (trimmedBuffer !== buffer) {
            val end = clipEndUs.takeUnless { it == C.TIME_UNSET || it == C.TIME_END_OF_SOURCE }
            val adjusted = PcmTrim.trim(
                buffer = buffer,
                presentationTimeUs = presentationTimeUs,
                alignToUs = alignToUs,
                clipEndUs = end,
                sampleRate = sampleRate,
                bytesPerFrame = bytesPerFrame,
            )
            trimmedBuffer = buffer
            adjustedTimeUs = adjusted
            adjusted
        } else {
            adjustedTimeUs
        }
        if (!buffer.hasRemaining()) {
            trimmedBuffer = null
            return true
        }
        if (!processLocally) {
            val consumed = super.handleBuffer(buffer, timeUs, encodedAccessUnitCount)
            if (consumed) trimmedBuffer = null
            return consumed
        }
        heldInput = buffer
        heldOutput = stage.process(buffer)
        return drainHeld(buffer, timeUs, encodedAccessUnitCount)
    }

    private fun drainHeld(
        original: ByteBuffer,
        presentationTimeUs: Long,
        encodedAccessUnitCount: Int,
    ): Boolean {
        val output = heldOutput ?: return true
        if (!output.hasRemaining()) {
            original.position(original.limit())
            clearHeld()
            trimmedBuffer = null
            return true
        }
        val consumed = super.handleBuffer(output, presentationTimeUs, encodedAccessUnitCount)
        if (consumed && !output.hasRemaining()) {
            original.position(original.limit())
            clearHeld()
            trimmedBuffer = null
            return true
        }
        return false
    }

    private fun clearHeld() {
        heldOutput = null
        heldInput = null
    }
}
