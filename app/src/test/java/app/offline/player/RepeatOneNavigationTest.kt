package app.offline.player

import app.offline.player.playback.ManualNavigation
import app.offline.player.playback.RepeatOneNavigation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RepeatOneNavigationTest {
    @Test
    fun nextAndPreviousMoveWithinTheQueueFromAMiddleTrack() {
        assertEquals(ManualNavigation(index = 2, positionMs = 0), RepeatOneNavigation.next(count = 4, currentIndex = 1))
        assertEquals(
            ManualNavigation(index = 0, positionMs = 0),
            RepeatOneNavigation.previous(count = 4, currentIndex = 1, positionMs = 1_200),
        )
    }

    @Test
    fun nextOnTheLastTrackWrapsToTheFirstTrack() {
        assertEquals(ManualNavigation(index = 0, positionMs = 0), RepeatOneNavigation.next(count = 4, currentIndex = 3))
    }

    @Test
    fun previousOnTheFirstTrackWrapsToTheLastTrack() {
        assertEquals(
            ManualNavigation(index = 3, positionMs = 0),
            RepeatOneNavigation.previous(count = 4, currentIndex = 0, positionMs = 800),
        )
    }

    @Test
    fun previousAfterThreeSecondsRestartsTheCurrentTrackEvenOnTheFirstItem() {
        assertEquals(
            ManualNavigation(index = 0, positionMs = 0),
            RepeatOneNavigation.previous(count = 4, currentIndex = 0, positionMs = 3_001),
        )
        assertEquals(
            ManualNavigation(index = 2, positionMs = 0),
            RepeatOneNavigation.previous(count = 4, currentIndex = 2, positionMs = 4_500),
        )
    }

    @Test
    fun singleTrackQueueSeeksToTheStart() {
        assertEquals(ManualNavigation(index = 0, positionMs = 0), RepeatOneNavigation.next(count = 1, currentIndex = 0))
        assertEquals(
            ManualNavigation(index = 0, positionMs = 0),
            RepeatOneNavigation.previous(count = 1, currentIndex = 0, positionMs = 500),
        )
        assertEquals(
            ManualNavigation(index = 0, positionMs = 0),
            RepeatOneNavigation.previous(count = 1, currentIndex = 0, positionMs = 8_000),
        )
    }

    @Test
    fun emptyQueueIsANoOp() {
        assertNull(RepeatOneNavigation.next(count = 0, currentIndex = 0))
        assertNull(RepeatOneNavigation.previous(count = 0, currentIndex = 0, positionMs = 0))
        assertNull(RepeatOneNavigation.next(count = 0, currentIndex = 3))
        assertNull(RepeatOneNavigation.previous(count = 0, currentIndex = 1, positionMs = 4_000))
    }
}
