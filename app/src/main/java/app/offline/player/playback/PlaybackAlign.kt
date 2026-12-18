package app.offline.player.playback

/**
 * Renderer timestamps are file time plus a large stream offset. CUE boundaries are file time.
 * The trim point is the later of the seek target and the clip start, so a seek inside a
 * split track does not replay the previous APE/FLAC frame.
 */
object PlaybackAlign {
    fun fileAlignUs(rendererPositionUs: Long, streamOffsetUs: Long, clipStartUs: Long): Long =
        maxOf(rendererPositionUs - streamOffsetUs, clipStartUs)
}
