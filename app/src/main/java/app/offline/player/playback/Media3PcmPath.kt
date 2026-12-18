package app.offline.player.playback

import androidx.media3.common.C
import androidx.media3.common.util.Util

/**
 * Media3 1.9 [androidx.media3.exoplayer.audio.DefaultAudioSink] behavior that decides
 * whether user [androidx.media3.common.audio.AudioProcessor]s actually see PCM.
 *
 * With float output enabled, `shouldUseFloatOutput` is true for every high-resolution
 * encoding, including [C.ENCODING_PCM_FLOAT]. In that branch the sink builds a pipeline
 * that contains only the float converter and **skips** `setAudioProcessors`. FFmpeg and,
 * on devices whose AudioTrack accepts float directly, MediaCodec both emit float PCM,
 * so a processor registered only on the sink never runs.
 *
 * 16-bit PCM does not take that branch, so the sink still applies user processors.
 */
object Media3PcmPath {
    fun sinkOmitsUserProcessors(pcmEncoding: Int, floatOutputEnabled: Boolean = true): Boolean {
        return floatOutputEnabled && Util.isEncodingHighResolutionPcm(pcmEncoding)
    }

    fun isSupportedPcm(pcmEncoding: Int): Boolean = when (pcmEncoding) {
        C.ENCODING_PCM_8BIT,
        C.ENCODING_PCM_16BIT,
        C.ENCODING_PCM_16BIT_BIG_ENDIAN,
        C.ENCODING_PCM_24BIT,
        C.ENCODING_PCM_24BIT_BIG_ENDIAN,
        C.ENCODING_PCM_32BIT,
        C.ENCODING_PCM_32BIT_BIG_ENDIAN,
        C.ENCODING_PCM_FLOAT,
        -> true
        else -> false
    }
}
