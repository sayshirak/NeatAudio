package app.offline.player.playback

import java.nio.ByteBuffer

/**
 * Drops PCM frames that sit before a seek or CUE boundary, and frames that run past
 * the clip end. APE frames are often ~1.7s, so starting at the previous frame would
 * be audible; trimming here is what makes 整轨分轨 line up with INDEX 01.
 */
object PcmTrim {
    fun trim(
        buffer: ByteBuffer,
        presentationTimeUs: Long,
        alignToUs: Long?,
        clipEndUs: Long?,
        sampleRate: Int,
        bytesPerFrame: Int,
    ): Long {
        if (bytesPerFrame <= 0 || sampleRate <= 0 || !buffer.hasRemaining()) {
            return presentationTimeUs
        }
        var timeUs = presentationTimeUs
        if (alignToUs != null && timeUs < alignToUs) {
            val deltaUs = alignToUs - timeUs
            if (deltaUs > 6L * 3_600L * 1_000_000L) {
                buffer.position(buffer.limit())
                return alignToUs
            }
            val skipFrames = (deltaUs * sampleRate / 1_000_000L).toInt()
            val skipBytes = skipFrames.toLong() * bytesPerFrame
            val remaining = buffer.remaining().toLong()
            if (skipFrames <= 0 || skipBytes <= 0) {
                // Less than one PCM frame of lead-in.
            } else if (skipBytes >= remaining) {
                buffer.position(buffer.limit())
                return alignToUs
            } else {
                buffer.position(buffer.position() + skipBytes.toInt())
                timeUs += skipFrames * 1_000_000L / sampleRate
            }
        }
        if (clipEndUs != null) {
            if (timeUs >= clipEndUs) {
                buffer.position(buffer.limit())
                return timeUs
            }
            val frames = buffer.remaining() / bytesPerFrame
            if (frames > 0) {
                val durationUs = frames * 1_000_000L / sampleRate
                if (timeUs + durationUs > clipEndUs) {
                    val keepFrames = ((clipEndUs - timeUs) * sampleRate / 1_000_000L).toInt().coerceAtLeast(0)
                    val keepBytes = keepFrames * bytesPerFrame
                    val newLimit = buffer.position() + keepBytes
                    if (newLimit < buffer.limit()) {
                        buffer.limit(newLimit)
                    }
                }
            }
        }
        return timeUs
    }
}
