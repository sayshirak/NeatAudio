package app.offline.player.playback

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RendererConfiguration
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.SampleStream

/**
 * Arms [SampleAccurateAudioSink] on the playback thread before the first PCM buffer of a stream.
 * [Renderer.enable], [Renderer.replaceStream] and [Renderer.resetPosition] all run before that
 * buffer is written, which is what makes CUE boundaries and seeks line up inside a long APE frame.
 */
class ClipArmingRenderer(
    private val delegate: Renderer,
    private val sink: SampleAccurateAudioSink,
) : Renderer by delegate {
    private var timeline: Timeline = Timeline.EMPTY
    private var offsetUs: Long = 0L
    private var periodId: MediaSource.MediaPeriodId? = null
    private var haveStream: Boolean = false

    override fun setTimeline(timeline: Timeline) {
        this.timeline = timeline
        delegate.setTimeline(timeline)
    }

    @Throws(ExoPlaybackException::class)
    override fun enable(
        configuration: RendererConfiguration,
        formats: Array<Format>,
        stream: SampleStream,
        positionUs: Long,
        joining: Boolean,
        mayRenderStartOfStream: Boolean,
        startPositionUs: Long,
        offsetUs: Long,
        mediaPeriodId: MediaSource.MediaPeriodId,
    ) {
        arm(startPositionUs, offsetUs, mediaPeriodId)
        delegate.enable(
            configuration,
            formats,
            stream,
            positionUs,
            joining,
            mayRenderStartOfStream,
            startPositionUs,
            offsetUs,
            mediaPeriodId,
        )
    }

    @Throws(ExoPlaybackException::class)
    override fun replaceStream(
        formats: Array<Format>,
        stream: SampleStream,
        startPositionUs: Long,
        offsetUs: Long,
        mediaPeriodId: MediaSource.MediaPeriodId,
    ) {
        arm(startPositionUs, offsetUs, mediaPeriodId)
        delegate.replaceStream(formats, stream, startPositionUs, offsetUs, mediaPeriodId)
    }

    @Throws(ExoPlaybackException::class)
    override fun resetPosition(positionUs: Long, sampleStreamIsResetToKeyFrame: Boolean) {
        val id = periodId
        if (haveStream && id != null) {
            arm(positionUs, offsetUs, id)
        }
        delegate.resetPosition(positionUs, sampleStreamIsResetToKeyFrame)
    }

    private fun arm(rendererPositionUs: Long, streamOffsetUs: Long, id: MediaSource.MediaPeriodId) {
        offsetUs = streamOffsetUs
        periodId = id
        haveStream = true
        val (clipStartUs, clipEndUs) = clipBounds(timeline, id)
        sink.arm(
            PlaybackAlign.fileAlignUs(rendererPositionUs, streamOffsetUs, clipStartUs),
            clipEndUs,
        )
    }

    private fun clipBounds(timeline: Timeline, id: MediaSource.MediaPeriodId): Pair<Long, Long> {
        if (timeline.isEmpty) return 0L to C.TIME_END_OF_SOURCE
        val index = timeline.getIndexOfPeriod(id.periodUid)
        if (index == C.INDEX_UNSET) return 0L to C.TIME_END_OF_SOURCE
        val period = Timeline.Period()
        timeline.getPeriod(index, period)
        val window = Timeline.Window()
        timeline.getWindow(period.windowIndex, window)
        val clip = window.mediaItem.clippingConfiguration
        val startUs = clip.startPositionMs.coerceAtLeast(0L) * 1000L
        val endMs = clip.endPositionMs
        val endUs = if (endMs == C.TIME_UNSET || endMs == C.TIME_END_OF_SOURCE) {
            C.TIME_END_OF_SOURCE
        } else {
            endMs * 1000L
        }
        return startUs to endUs
    }
}
