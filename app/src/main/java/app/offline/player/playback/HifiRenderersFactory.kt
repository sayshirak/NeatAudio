package app.offline.player.playback

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import java.util.ArrayList

/**
 * Prefers the FFmpeg audio renderer (APE, ALAC, FLAC, MP3, AAC, Vorbis, Opus, …)
 * and asks AudioTrack for floating-point PCM when the device can play it directly.
 * Silence skipping and playback-speed resampling stay off.
 *
 * [DefaultRenderersFactory] constructs both [androidx.media3.exoplayer.audio.MediaCodecAudioRenderer]
 * and FfmpegAudioRenderer with the sink returned by [buildAudioSink], so both renderers
 * share [sampleAccurateSink]. The sink processor is also registered on [DefaultAudioSink]
 * for the 16-bit path. Float and other high-resolution PCM is processed in
 * [SampleAccurateAudioSink] because Media3 omits user processors on that path.
 */
@OptIn(UnstableApi::class)
class HifiRenderersFactory(
    context: Context,
    val dsp: PlaybackDspGraph,
) : DefaultRenderersFactory(context) {
    val sampleAccurateSink: SampleAccurateAudioSink
    val sinkProcessor: EffectsAudioProcessor = dsp.sinkProcessor
    val pathProcessor: EffectsAudioProcessor = dsp.pathProcessor

    init {
        setEnableAudioFloatOutput(true)
        setEnableAudioOutputPlaybackParameters(false)
        setEnableDecoderFallback(true)
        setExtensionRendererMode(EXTENSION_RENDERER_MODE_PREFER)
        val delegate = DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(true)
            .setEnableAudioOutputPlaybackParameters(false)
            .setAudioProcessors(arrayOf(dsp.sinkProcessor))
            .build()
        sampleAccurateSink = SampleAccurateAudioSink(delegate, dsp.pathProcessor)
    }

    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParameters: Boolean,
    ): AudioSink = sampleAccurateSink

    override fun buildAudioRenderers(
        context: Context,
        extensionRendererMode: Int,
        mediaCodecSelector: MediaCodecSelector,
        enableDecoderFallback: Boolean,
        audioSink: AudioSink,
        eventHandler: Handler,
        eventListener: AudioRendererEventListener,
        out: ArrayList<Renderer>,
    ) {
        val start = out.size
        super.buildAudioRenderers(
            context,
            EXTENSION_RENDERER_MODE_PREFER,
            mediaCodecSelector,
            enableDecoderFallback,
            audioSink,
            eventHandler,
            eventListener,
            out,
        )
        for (index in start until out.size) {
            out[index] = ClipArmingRenderer(out[index], sampleAccurateSink)
        }
    }
}
