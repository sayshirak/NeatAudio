package app.offline.player.playback

/**
 * Manual Next / Previous targets while Repeat One is active.
 *
 * Natural completion still repeats the current item through Media3
 * [REPEAT_MODE_ONE][androidx.media3.common.Player.REPEAT_MODE_ONE]. These
 * helpers only describe button, notification, and hardware skip actions.
 */
data class ManualNavigation(
    val index: Int,
    val positionMs: Long,
)

object RepeatOneNavigation {
    const val PREVIOUS_RESTART_MS = 3_000L

    fun next(count: Int, currentIndex: Int): ManualNavigation? {
        if (count <= 0) return null
        val current = currentIndex.coerceIn(0, count - 1)
        val nextIndex = if (count == 1) 0 else (current + 1) % count
        return ManualNavigation(index = nextIndex, positionMs = 0L)
    }

    fun previous(
        count: Int,
        currentIndex: Int,
        positionMs: Long,
        restartThresholdMs: Long = PREVIOUS_RESTART_MS,
    ): ManualNavigation? {
        if (count <= 0) return null
        val current = currentIndex.coerceIn(0, count - 1)
        if (positionMs > restartThresholdMs) {
            return ManualNavigation(index = current, positionMs = 0L)
        }
        val previousIndex = when {
            count == 1 -> 0
            current == 0 -> count - 1
            else -> current - 1
        }
        return ManualNavigation(index = previousIndex, positionMs = 0L)
    }
}
