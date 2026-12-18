package app.offline.player.library

class PlaylistNameException(val reason: Reason) : IllegalArgumentException(reason.name) {
    enum class Reason { EMPTY, TOO_LONG }
}

object PlaylistRules {
    const val MAX_NAME_LENGTH = 80

    fun normalizeName(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            throw PlaylistNameException(PlaylistNameException.Reason.EMPTY)
        }
        if (trimmed.length > MAX_NAME_LENGTH) {
            throw PlaylistNameException(PlaylistNameException.Reason.TOO_LONG)
        }
        return trimmed
    }

    fun reorder(ids: List<Long>, fromIndex: Int, toIndex: Int): List<Long> {
        require(fromIndex in ids.indices) { "fromIndex" }
        require(toIndex in ids.indices) { "toIndex" }
        if (fromIndex == toIndex) return ids.toList()
        val next = ids.toMutableList()
        val moved = next.removeAt(fromIndex)
        next.add(toIndex, moved)
        return next
    }

    fun append(ids: List<Long>, trackId: Long): List<Long> = ids + trackId

    fun removeAt(ids: List<Long>, index: Int): List<Long> {
        require(index in ids.indices) { "index" }
        return ids.toMutableList().also { it.removeAt(index) }
    }

    fun removeTrack(ids: List<Long>, trackId: Long): List<Long> = ids.filter { it != trackId }
}

data class SavedQueue(
    val ids: List<Long>,
    val index: Int,
    val positionMs: Long,
    val mode: String,
)

object PlaybackRules {
    fun sanitize(saved: SavedQueue, availableIds: Set<Long>): SavedQueue {
        val kept = saved.ids.filter { it in availableIds }
        if (kept.isEmpty()) {
            return saved.copy(ids = emptyList(), index = 0, positionMs = 0)
        }
        val current = saved.ids.getOrNull(saved.index)
        val index = if (current != null && current in availableIds) {
            kept.indexOf(current).coerceAtLeast(0)
        } else {
            0
        }
        return saved.copy(
            ids = kept,
            index = index,
            positionMs = saved.positionMs.coerceAtLeast(0),
        )
    }
}
