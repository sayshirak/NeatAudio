package app.offline.player

import app.offline.player.playback.QueueRules
import app.offline.player.playback.QueueSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueRulesTest {
    @Test
    fun removingANonPlayingTrackKeepsTheCurrentIndexAndPosition() {
        assertEquals(
            QueueSnapshot(size = 3, index = 1, positionMs = 4_000),
            QueueRules.removeAt(size = 4, currentIndex = 1, positionMs = 4_000, removeIndex = 3),
        )
        assertEquals(
            QueueSnapshot(size = 3, index = 0, positionMs = 4_000),
            QueueRules.removeAt(size = 4, currentIndex = 1, positionMs = 4_000, removeIndex = 0),
        )
    }

    @Test
    fun removingThePlayingTrackAdvancesOrFallsBackToTheNewLastItem() {
        assertEquals(
            QueueSnapshot(size = 3, index = 1, positionMs = 0),
            QueueRules.removeAt(size = 4, currentIndex = 1, positionMs = 8_000, removeIndex = 1),
        )
        assertEquals(
            QueueSnapshot(size = 3, index = 2, positionMs = 0),
            QueueRules.removeAt(size = 4, currentIndex = 3, positionMs = 8_000, removeIndex = 3),
        )
    }

    @Test
    fun removingTheOnlyTrackEmptiesTheQueue() {
        assertEquals(
            QueueSnapshot(size = 0, index = 0, positionMs = 0),
            QueueRules.removeAt(size = 1, currentIndex = 0, positionMs = 1_200, removeIndex = 0),
        )
    }

    @Test
    fun movingTracksKeepsThePlayingItemSelectedAndPreservesPosition() {
        assertEquals(
            QueueSnapshot(size = 4, index = 1, positionMs = 2_500),
            QueueRules.move(size = 4, currentIndex = 2, positionMs = 2_500, fromIndex = 0, toIndex = 3),
        )
        assertEquals(
            QueueSnapshot(size = 4, index = 3, positionMs = 2_500),
            QueueRules.move(size = 4, currentIndex = 2, positionMs = 2_500, fromIndex = 3, toIndex = 0),
        )
        assertEquals(
            QueueSnapshot(size = 4, index = 0, positionMs = 2_500),
            QueueRules.move(size = 4, currentIndex = 2, positionMs = 2_500, fromIndex = 2, toIndex = 0),
        )
        assertEquals(
            QueueSnapshot(size = 4, index = 3, positionMs = 2_500),
            QueueRules.move(size = 4, currentIndex = 2, positionMs = 2_500, fromIndex = 2, toIndex = 3),
        )
        assertEquals(
            listOf("A", "C", "D", "B"),
            QueueRules.reorder(listOf("A", "B", "C", "D"), 1, 3),
        )
    }

    @Test
    fun dropTargetRoundsToTheNearestRowAndClampsToTheQueue() {
        assertEquals(2, QueueRules.dropTarget(fromIndex = 1, dragOffsetPx = 70f, itemHeightPx = 56f, lastIndex = 4))
        assertEquals(0, QueueRules.dropTarget(fromIndex = 1, dragOffsetPx = -80f, itemHeightPx = 56f, lastIndex = 4))
        assertEquals(4, QueueRules.dropTarget(fromIndex = 3, dragOffsetPx = 200f, itemHeightPx = 56f, lastIndex = 4))
        assertEquals(1, QueueRules.dropTarget(fromIndex = 1, dragOffsetPx = 10f, itemHeightPx = 56f, lastIndex = 4))
    }
}
