package app.offline.player.cue

data class CueSheet(
    val albumTitle: String?,
    val albumPerformer: String?,
    val date: String?,
    val genre: String?,
    val files: List<CueFile>,
)

data class CueFile(
    val referencedName: String,
    val tracks: List<CueTrack>,
)

data class CueTrack(
    val number: Int,
    val title: String,
    val performer: String?,
    val startMs: Long,
    val endMs: Long?,
) {
    val durationMs: Long?
        get() = endMs?.let { end -> (end - startMs).takeIf { it >= 0 } }
}

object CueTiming {
    /** CD frames are 1/75 second. Integer division matches the frame grid without rounding drift. */
    fun indexToMs(minutes: Int, seconds: Int, frames: Int): Long {
        require(minutes >= 0 && seconds >= 0 && frames >= 0) {
            "negative cue index"
        }
        val totalFrames = minutes * 60L * 75L + seconds * 75L + frames
        return totalFrames * 1000L / 75L
    }

    fun withEnds(tracks: List<CueTrack>, fileDurationMs: Long?): List<CueTrack> {
        if (tracks.isEmpty()) return tracks
        val ordered = tracks.sortedWith(compareBy<CueTrack> { it.startMs }.thenBy { it.number })
        return ordered.mapIndexed { index, track ->
            val nextStart = ordered.getOrNull(index + 1)?.startMs
            val end = when {
                nextStart != null && nextStart > track.startMs -> nextStart
                nextStart == null && fileDurationMs != null && fileDurationMs > track.startMs -> fileDurationMs
                else -> null
            }
            track.copy(endMs = end)
        }
    }
}
