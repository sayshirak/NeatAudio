package app.offline.player

import app.offline.player.library.AudioFiles
import app.offline.player.library.LibraryReconcile
import app.offline.player.library.LibrarySearch
import app.offline.player.library.PlaybackRules
import app.offline.player.library.PlaylistRules
import app.offline.player.library.SavedQueue
import app.offline.player.library.TrackKeys
import app.offline.player.library.TrackSnapshot
import app.offline.player.playback.PlaybackAlign
import app.offline.player.playback.PcmTrim
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class LibraryRulesTest {
    @Test
    fun cueReplacementDeletesTheWholeFileRowAndKeepsTheSameUriSurviving() {
        val uri = "content://music/album.ape"
        val previous = listOf(TrackSnapshot(TrackKeys.file(1, uri), uri, missing = false))
        val cue = TrackSnapshot(TrackKeys.cue(1, uri, 0), uri, missing = false)
        val plan = LibraryReconcile.plan(previous, listOf(cue), setOf(uri))
        assertEquals(setOf(TrackKeys.file(1, uri)), plan.deleteKeys)
        assertTrue(plan.markMissingKeys.isEmpty())
        assertEquals(setOf(cue.key), plan.upsertKeys)
    }

    @Test
    fun movedOrDeletedFileIsMarkedMissingInsteadOfDeleted() {
        val gone = "content://music/old.flac"
        val previous = listOf(
            TrackSnapshot(TrackKeys.file(1, gone), gone, missing = false),
            TrackSnapshot(TrackKeys.file(1, "content://music/keep.flac"), "content://music/keep.flac", missing = false),
        )
        val kept = TrackSnapshot(TrackKeys.file(1, "content://music/keep.flac"), "content://music/keep.flac", missing = false)
        val plan = LibraryReconcile.plan(previous, listOf(kept), setOf("content://music/keep.flac"))
        assertEquals(setOf(TrackKeys.file(1, gone)), plan.markMissingKeys)
        assertTrue(plan.deleteKeys.isEmpty())
        assertEquals(
            setOf(TrackKeys.file(1, gone)),
            LibraryReconcile.removableMissingKeys(listOf(previous[0].copy(missing = true))),
        )
    }

    @Test
    fun emptySuccessfulScanMarksEveryPreviousRowMissing() {
        val uri = "content://music/a.mp3"
        val previous = listOf(TrackSnapshot(TrackKeys.file(2, uri), uri, missing = false))
        val plan = LibraryReconcile.plan(previous, emptyList(), emptySet())
        assertEquals(setOf(TrackKeys.file(2, uri)), plan.markMissingKeys)
        assertTrue(plan.deleteKeys.isEmpty())
    }

    @Test
    fun playlistNamesReorderAndQueueSanitizing() {
        assertEquals("夜", PlaylistRules.normalizeName("  夜  "))
        assertThrows(IllegalArgumentException::class.java) { PlaylistRules.normalizeName("   ") }
        assertThrows(IllegalArgumentException::class.java) { PlaylistRules.normalizeName("名".repeat(81)) }
        assertEquals(listOf(1L, 3L, 2L), PlaylistRules.reorder(listOf(1, 2, 3), 1, 2))
        assertEquals(listOf(1L, 3L), PlaylistRules.removeTrack(listOf(1, 2, 2, 3), 2))
        assertEquals(listOf(1L, 2L, 4L), PlaylistRules.append(listOf(1, 2), 4))

        val saved = SavedQueue(ids = listOf(1, 2, 3), index = 1, positionMs = 4_000, mode = "SHUFFLE")
        val kept = PlaybackRules.sanitize(saved, setOf(2, 3))
        assertEquals(listOf(2L, 3L), kept.ids)
        assertEquals(0, kept.index)
        assertEquals(4_000L, kept.positionMs)
        assertEquals("SHUFFLE", kept.mode)

        val currentGone = PlaybackRules.sanitize(saved, setOf(1, 3))
        assertEquals(0, currentGone.index)
        assertEquals(listOf(1L, 3L), currentGone.ids)

        val none = PlaybackRules.sanitize(saved, emptySet())
        assertTrue(none.ids.isEmpty())
        assertEquals(0, none.index)
        assertEquals(0L, none.positionMs)
        assertEquals("SHUFFLE", none.mode)
    }

    @Test
    fun searchMatchesTitleArtistAlbumAndFileName() {
        assertTrue(LibrarySearch.matches("高级动物", "窦唯", "黑梦", "01.flac", "动物"))
        assertTrue(LibrarySearch.matches("Track", "Artist", "Album", "Night.ape", "NIGHT"))
        assertTrue(LibrarySearch.matches("a", "窦唯", "b", "c.flac", "窦"))
        assertFalse(LibrarySearch.matches("a", "b", "c", "d.mp3", "zzz"))
        assertTrue(LibrarySearch.matches("a", "b", "c", "d.mp3", "  "))
        assertEquals("APE", AudioFiles.codecLabel("黑梦.ape", null))
        assertEquals("ALAC", AudioFiles.codecLabel("song.m4a", "audio/alac"))
        assertEquals("AAC", AudioFiles.codecLabel("song.m4a", "audio/mp4a-latm"))
    }

    @Test
    fun pcmTrimDropsLeadInAndTailOnFrameBoundaries() {
        val buffer = ByteBuffer.allocate(40)
        buffer.position(0)
        buffer.limit(40)
        val time = PcmTrim.trim(buffer, 0, 5_000, 8_000, sampleRate = 1000, bytesPerFrame = 4)
        assertEquals(5_000L, time)
        assertEquals(20, buffer.position())
        assertEquals(32, buffer.limit())

        val late = ByteBuffer.allocate(16)
        late.limit(16)
        PcmTrim.trim(late, 9_000, 0, 8_000, sampleRate = 1000, bytesPerFrame = 4)
        assertFalse(late.hasRemaining())

        val aligned = ByteBuffer.allocate(8)
        aligned.limit(8)
        val same = PcmTrim.trim(aligned, 5_000, 5_000, null, sampleRate = 1000, bytesPerFrame = 4)
        assertEquals(5_000L, same)
        assertEquals(8, aligned.remaining())
    }

    @Test
    fun fileAlignSitsAtTheLaterOfSeekAndCueStart() {
        val offset = 1_000_000_000_000L - 225_160_000L
        val atStart = 1_000_000_000_000L
        assertEquals(225_160_000L, PlaybackAlign.fileAlignUs(atStart, offset, 225_160_000L))
        val seek = atStart + 5_000_000L
        assertEquals(230_160_000L, PlaybackAlign.fileAlignUs(seek, offset, 225_160_000L))
    }
}
