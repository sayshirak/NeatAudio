package app.offline.player

import app.offline.player.data.TrackEntity
import app.offline.player.playback.QueueRules
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueDedupTest {
    @Test
    fun exactFourFieldDuplicatesAreSkippedInsideABatchAndAgainstTheQueue() {
        val existing = listOf(track(1, fileName = "song.flac", album = "Black Dream", artist = "Dou Wei", fileSize = 12_000))
        val incoming = listOf(
            track(2, fileName = "song.flac", album = "Black Dream", artist = "Dou Wei", fileSize = 12_000),
            track(3, fileName = "other.flac", album = "Black Dream", artist = "Dou Wei", fileSize = 12_000),
            track(4, fileName = "other.flac", album = "Black Dream", artist = "Dou Wei", fileSize = 12_000),
            track(5, fileName = "night.ape", album = "Black Dream", artist = "Dou Wei", fileSize = 44_000),
        )

        assertEquals(
            listOf(3L, 5L),
            QueueRules.unseenTracks(existing, incoming).map { it.id },
        )
        assertEquals(
            listOf(1L, 3L, 5L),
            QueueRules.uniqueTracks(existing + incoming).map { it.id },
        )
    }

    @Test
    fun tracksDifferingInAnySingleFieldAreKept() {
        val base = track(1, fileName = "song.flac", album = "Album", artist = "Artist", fileSize = 1_000)
        val differentName = track(2, fileName = "song-copy.flac", album = "Album", artist = "Artist", fileSize = 1_000)
        val differentAlbum = track(3, fileName = "song.flac", album = "Other Album", artist = "Artist", fileSize = 1_000)
        val differentArtist = track(4, fileName = "song.flac", album = "Album", artist = "Other Artist", fileSize = 1_000)
        val differentSize = track(5, fileName = "song.flac", album = "Album", artist = "Artist", fileSize = 1_001)

        assertEquals(
            listOf(1L, 2L, 3L, 4L, 5L),
            QueueRules.uniqueTracks(listOf(base, differentName, differentAlbum, differentArtist, differentSize)).map { it.id },
        )
    }

    @Test
    fun startingOnADuplicateKeepsTheFirstOccurrenceAndItsIndex() {
        val first = track(1, fileName = "song.flac", album = "Album", artist = "Artist", fileSize = 2_000)
        val duplicate = track(9, fileName = "song.flac", album = "Album", artist = "Artist", fileSize = 2_000)
        val other = track(3, fileName = "next.flac", album = "Album", artist = "Artist", fileSize = 3_000)
        val original = listOf(first, duplicate, other)
        val unique = QueueRules.uniqueTracks(original)

        assertEquals(listOf(1L, 3L), unique.map { it.id })
        assertEquals(0, QueueRules.indexAfterDedupe(original, unique, startId = 9))
        assertEquals(1, QueueRules.indexAfterDedupe(original, unique, startId = 3))
    }

    @Test
    fun cueSplitsOfTheSameImageStayDistinctAndUnknownSizesDoNotCollapseLegacyRows() {
        val cueA = track(1, fileName = "album.ape", album = "Album", artist = "Artist", fileSize = 90_000, cueStartMs = 0)
        val cueB = track(2, fileName = "album.ape", album = "Album", artist = "Artist", fileSize = 90_000, cueStartMs = 12_000)
        val legacyA = track(3, fileName = "song.flac", album = "Album", artist = "Artist", fileSize = 0)
        val legacyB = track(4, fileName = "song.flac", album = "Album", artist = "Artist", fileSize = 0)

        assertEquals(listOf(1L, 2L), QueueRules.uniqueTracks(listOf(cueA, cueB)).map { it.id })
        assertEquals(listOf(3L, 4L), QueueRules.uniqueTracks(listOf(legacyA, legacyB)).map { it.id })
    }

    private fun track(
        id: Long,
        fileName: String,
        album: String,
        artist: String,
        fileSize: Long,
        cueStartMs: Long? = null,
    ) = TrackEntity(
        id = id,
        lookupKey = "k$id",
        rootId = 1,
        sourceUri = "content://music/$fileName",
        relativePath = fileName,
        fileName = fileName,
        fileSize = fileSize,
        title = fileName,
        artist = artist,
        album = album,
        albumArtist = artist,
        trackNumber = id.toInt(),
        year = "",
        genre = "",
        durationMs = 1_000,
        codec = "FLAC",
        sampleRate = 44_100,
        bitrate = 800_000,
        channels = 2,
        bits = 16,
        cueStartMs = cueStartMs,
        cueEndMs = cueStartMs?.plus(10_000),
        missing = false,
        hidden = false,
        artistKey = artist.lowercase(),
        albumKey = album.lowercase(),
        modifiedAt = 0,
    )
}
