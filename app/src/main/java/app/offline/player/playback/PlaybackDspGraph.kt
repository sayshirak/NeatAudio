package app.offline.player.playback

import app.offline.player.dsp.EffectEngine

/**
 * Processors used by [HifiRenderersFactory]. Both share the live [EffectEngine] that the
 * UI [app.offline.player.dsp.AudioEffectsController] updates.
 *
 * [sinkProcessor] is registered on [androidx.media3.exoplayer.audio.DefaultAudioSink] and
 * runs for 16-bit PCM. [pathProcessor] runs in [SampleAccurateAudioSink] for encodings
 * that Media3's float-output path refuses to send through user processors.
 */
class PlaybackDspGraph(val engine: EffectEngine) {
    val sinkProcessor: EffectsAudioProcessor = EffectsAudioProcessor(engine)
    val pathProcessor: EffectsAudioProcessor = EffectsAudioProcessor(engine)
}
