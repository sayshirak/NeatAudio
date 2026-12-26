package app.offline.player.playback

import app.offline.player.data.TrackEntity

/**
 * Identity used to skip duplicate queue entries. Two tracks match when the
 * music file name, album, artist, and file size are all equal. CUE splits of
 * the same image keep distinct start times so an album sheet stays playable.
 * A missing size (legacy rows before the next scan) falls back to the track id
 * so upgrading installs do not collapse unrelated files.
 */
data class QueueDedupeKey(
    val fileName: String,
    val album: String,
    val artist: String,
    val fileSize: Long,
    val cueStartMs: Long,
    val unknownSizeId: Long,
)

fun TrackEntity.queueDedupeKey(): QueueDedupeKey = QueueDedupeKey(
    fileName = fileName,
    album = album,
    artist = artist,
    fileSize = fileSize,
    cueStartMs = cueStartMs ?: -1L,
    unknownSizeId = if (fileSize > 0L) 0L else id,
)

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

    fun uniqueTracks(tracks: List<TrackEntity>): List<TrackEntity> =
        unseenTracks(emptyList(), tracks)

    fun unseenTracks(existing: List<TrackEntity>, incoming: List<TrackEntity>): List<TrackEntity> =
        unseenBy(existing.map { it.queueDedupeKey() }, incoming) { it.queueDedupeKey() }

    fun unseenAgainstKeys(
        existingKeys: Collection<QueueDedupeKey>,
        incoming: List<TrackEntity>,
    ): List<TrackEntity> = unseenBy(existingKeys, incoming) { it.queueDedupeKey() }

    fun indexAfterDedupe(original: List<TrackEntity>, unique: List<TrackEntity>, startId: Long): Int {
        val start = original.firstOrNull { it.id == startId } ?: return -1
        val keptId = unique.indexOfFirst { it.id == startId }
        if (keptId >= 0) return keptId
        return unique.indexOfFirst { it.queueDedupeKey() == start.queueDedupeKey() }
    }

    private fun <T, K> unseenBy(existingKeys: Collection<K>, incoming: List<T>, keyOf: (T) -> K): List<T> {
        val seen = existingKeys.toMutableSet()
        return incoming.filter { seen.add(keyOf(it)) }
    }
}
