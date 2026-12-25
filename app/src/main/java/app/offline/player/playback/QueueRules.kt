package app.offline.player.playback

/**
 * Pure queue index math that mirrors Media3 playlist mutations.
 *
 * Removing the current item advances onto the track that slides into the same
 * index, or onto the new last item when the removed track was last. Reordering
 * keeps the currently playing item selected and preserves its position.
 */
data class QueueSnapshot(
    val size: Int,
    val index: Int,
    val positionMs: Long,
)

object QueueRules {
    fun removeAt(
        size: Int,
        currentIndex: Int,
        positionMs: Long,
        removeIndex: Int,
    ): QueueSnapshot {
        require(size > 0) { "size" }
        require(removeIndex in 0 until size) { "removeIndex" }
        val nextSize = size - 1
        if (nextSize == 0) {
            return QueueSnapshot(size = 0, index = 0, positionMs = 0)
        }
        val current = currentIndex.coerceIn(0, size - 1)
        val keptPosition = positionMs.coerceAtLeast(0)
        return when {
            removeIndex < current -> QueueSnapshot(nextSize, current - 1, keptPosition)
            removeIndex > current -> QueueSnapshot(nextSize, current, keptPosition)
            else -> {
                val nextIndex = if (current >= nextSize) nextSize - 1 else current
                QueueSnapshot(nextSize, nextIndex, 0)
            }
        }
    }

    fun move(
        size: Int,
        currentIndex: Int,
        positionMs: Long,
        fromIndex: Int,
        toIndex: Int,
    ): QueueSnapshot {
        require(size > 0) { "size" }
        require(fromIndex in 0 until size) { "fromIndex" }
        require(toIndex in 0 until size) { "toIndex" }
        val current = currentIndex.coerceIn(0, size - 1)
        val keptPosition = positionMs.coerceAtLeast(0)
        if (fromIndex == toIndex) {
            return QueueSnapshot(size, current, keptPosition)
        }
        val nextIndex = when {
            current == fromIndex -> toIndex
            fromIndex < current && toIndex >= current -> current - 1
            fromIndex > current && toIndex <= current -> current + 1
            else -> current
        }
        return QueueSnapshot(size, nextIndex, keptPosition)
    }

    fun <T> reorder(items: List<T>, fromIndex: Int, toIndex: Int): List<T> {
        require(fromIndex in items.indices) { "fromIndex" }
        require(toIndex in items.indices) { "toIndex" }
        if (fromIndex == toIndex) return items.toList()
        val next = items.toMutableList()
        val moved = next.removeAt(fromIndex)
        next.add(toIndex, moved)
        return next
    }

    fun dropTarget(fromIndex: Int, dragOffsetPx: Float, itemHeightPx: Float, lastIndex: Int): Int {
        if (lastIndex < 0) return 0
        val height = itemHeightPx.coerceAtLeast(1f)
        val shifted = fromIndex + kotlin.math.round(dragOffsetPx / height).toInt()
        return shifted.coerceIn(0, lastIndex)
    }
}
