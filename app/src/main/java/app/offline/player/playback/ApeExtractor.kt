package app.offline.player.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.ParserException
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.SeekPoint
import androidx.media3.extractor.TrackOutput
import app.offline.player.ape.ApeFileParser
import app.offline.player.ape.ApeInfo
import app.offline.player.ape.ApePackets
import app.offline.player.ape.ApeParseException
import java.io.ByteArrayOutputStream
import java.io.EOFException

const val AUDIO_APE = "audio/ape"

@OptIn(UnstableApi::class)
class ApeExtractor : Extractor {
    private var extractorOutput: ExtractorOutput? = null
    private var trackOutput: TrackOutput? = null
    private var info: ApeInfo? = null
    private var frameIndex = 0
    private var seekPending = true

    override fun sniff(input: ExtractorInput): Boolean = sniffApe(input)

    override fun init(output: ExtractorOutput) {
        extractorOutput = output
    }

    override fun seek(position: Long, timeUs: Long) {
        frameIndex = info?.frameIndexForTimeUs(timeUs) ?: 0
        seekPending = true
    }

    override fun release() = Unit

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        if (info == null) {
            if (input.position != 0L) {
                seekPosition.position = 0
                return Extractor.RESULT_SEEK
            }
            info = readInfo(input)
            val output = extractorOutput ?: return Extractor.RESULT_END_OF_INPUT
            val track = output.track(0, C.TRACK_TYPE_AUDIO)
            track.format(info!!.toFormat())
            output.endTracks()
            output.seekMap(info!!.toSeekMap())
            trackOutput = track
            frameIndex = 0
            seekPending = true
        }
        val parsed = info ?: return Extractor.RESULT_END_OF_INPUT
        if (frameIndex >= parsed.frames.size) return Extractor.RESULT_END_OF_INPUT
        val frame = parsed.frames[frameIndex]
        if (seekPending || input.position != frame.position) {
            seekPosition.position = frame.position
            seekPending = false
            return Extractor.RESULT_SEEK
        }
        val track = trackOutput ?: return Extractor.RESULT_END_OF_INPUT
        val prefix = ApePackets.prefix(frame.blocks, frame.skip)
        track.sampleData(ParsableByteArray(prefix), prefix.size)
        var remaining = frame.size.toInt()
        while (remaining > 0) {
            val read = track.sampleData(input, remaining, false)
            if (read <= 0) {
                throw ParserException.createForMalformedContainer("short APE frame", null)
            }
            remaining -= read
        }
        val timeUs = if (parsed.sampleRate == 0) 0L else frame.firstSample * 1_000_000L / parsed.sampleRate
        track.sampleMetadata(
            timeUs,
            C.BUFFER_FLAG_KEY_FRAME,
            prefix.size + frame.size.toInt(),
            0,
            null,
        )
        frameIndex++
        return Extractor.RESULT_CONTINUE
    }

    private fun readInfo(input: ExtractorInput): ApeInfo {
        val buffer = ByteArrayOutputStream()
        val scratch = ByteArray(8192)
        fun pull(target: Int) {
            while (buffer.size() < target) {
                val want = minOf(scratch.size, target - buffer.size())
                input.readFully(scratch, 0, want)
                buffer.write(scratch, 0, want)
                if (buffer.size() > 16_000_000) {
                    throw ParserException.createForMalformedContainer("APE header too large", null)
                }
            }
        }
        try {
            pull(64)
            var required = ApeFileParser.bytesRequired(buffer.toByteArray())
            var spins = 0
            while (required < 0) {
                pull(buffer.size() + 8192)
                required = ApeFileParser.bytesRequired(buffer.toByteArray())
                if (++spins > 2048) {
                    throw ParserException.createForMalformedContainer("APE header not found", null)
                }
            }
            if (required > buffer.size()) pull(required.toInt())
            val length = input.length
            return ApeFileParser.parsePrefix(buffer.toByteArray(), length)
        } catch (error: ApeParseException) {
            throw ParserException.createForMalformedContainer(error.message, error)
        } catch (error: EOFException) {
            throw ParserException.createForMalformedContainer("truncated APE file", error)
        }
    }
}

@OptIn(UnstableApi::class)
private fun sniffApe(input: ExtractorInput): Boolean {
    return try {
        val head = ByteArray(10)
        if (!input.peekFully(head, 0, 10, true)) return false
        if (ApeFileParser.isId3(head)) {
            val size = ApeFileParser.id3TotalSize(head)
            if (size !in 10..8_000_000) return false
            input.advancePeekPosition(size - 10)
            val mac = ByteArray(8)
            input.peekFully(mac, 0, 8, true) && ApeFileParser.looksLikeHeader(mac)
        } else {
            ApeFileParser.looksLikeHeader(head)
        }
    } catch (_: Exception) {
        false
    } finally {
        runCatching { input.resetPeekPosition() }
    }
}

@OptIn(UnstableApi::class)
private fun ApeInfo.toFormat(): Format {
    val largest = frames.maxOfOrNull { it.size } ?: 0L
    val maxInput = (largest.coerceAtMost((Int.MAX_VALUE - 64).toLong()) + 8L).toInt().coerceAtLeast(32 * 1024)
    return Format.Builder()
        .setId(0)
        .setContainerMimeType(AUDIO_APE)
        .setSampleMimeType(AUDIO_APE)
        .setCodecs("ape")
        .setSampleRate(sampleRate)
        .setChannelCount(channels)
        .setMaxInputSize(maxInput)
        .setInitializationData(listOf(extraData))
        .build()
}

@OptIn(UnstableApi::class)
private fun ApeInfo.toSeekMap(): SeekMap {
    val duration = durationUs
    return object : SeekMap {
        override fun isSeekable(): Boolean = frames.isNotEmpty()

        override fun getDurationUs(): Long = if (duration > 0) duration else C.TIME_UNSET

        override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
            if (frames.isEmpty()) return SeekMap.SeekPoints(SeekPoint(0, 0))
            val index = frameIndexForTimeUs(timeUs)
            val frame = frames[index]
            val frameTime = if (sampleRate == 0) 0L else frame.firstSample * 1_000_000L / sampleRate
            return SeekMap.SeekPoints(SeekPoint(frameTime, frame.position))
        }
    }
}
