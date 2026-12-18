package app.offline.player

import app.offline.player.cue.CueAudioResolver
import app.offline.player.cue.CueParser
import app.offline.player.cue.CueTiming
import app.offline.player.text.TextDecoders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset

class CueParserTest {
    @Test
    fun frameMathUsesSeventyFiveFramesPerSecondWithoutRounding() {
        assertEquals(13L, CueTiming.indexToMs(0, 0, 1))
        assertEquals(1000L, CueTiming.indexToMs(0, 1, 0))
        assertEquals(225160L, CueTiming.indexToMs(3, 45, 12))
        assertEquals(430000L, CueTiming.indexToMs(7, 10, 0))
    }

    @Test
    fun utf8CueSplitsTracksAndInheritsAlbumPerformer() {
        val sheet = CueParser.parse(SAMPLE.toByteArray(Charsets.UTF_8))!!
        assertEquals("黑梦", sheet.albumTitle)
        assertEquals("窦唯", sheet.albumPerformer)
        assertEquals("1998", sheet.date)
        assertEquals("摇滚", sheet.genre)
        val tracks = sheet.files.single().tracks
        assertEquals(3, tracks.size)
        assertEquals("高级动物", tracks[0].title)
        assertEquals("窦唯", tracks[0].performer)
        assertEquals(0L, tracks[0].startMs)
        assertEquals(225160L, tracks[0].endMs)
        assertEquals("明天", tracks[1].title)
        assertEquals("窦唯", tracks[1].performer)
        assertEquals(225160L, tracks[1].startMs)
        assertEquals(430000L, tracks[1].endMs)
        assertEquals(204840L, tracks[1].durationMs)
        assertEquals("窗外", tracks[2].title)
        assertEquals(430000L, tracks[2].startMs)
        assertNull(tracks[2].endMs)
    }

    @Test
    fun utf8BomDoesNotBecomePartOfTheTitle() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + SAMPLE.toByteArray(Charsets.UTF_8)
        val sheet = CueParser.parse(bytes)!!
        assertEquals("黑梦", sheet.albumTitle)
        assertTrue(TextDecoders.decode(bytes).startsWith("REM"))
    }

    @Test
    fun gbkCueKeepsChineseNames() {
        val bytes = SAMPLE.toByteArray(Charset.forName("GBK"))
        assertTrue(!TextDecoders.isStrictUtf8(bytes))
        val sheet = CueParser.parse(bytes)!!
        assertEquals("黑梦", sheet.albumTitle)
        assertEquals("窦唯", sheet.albumPerformer)
        assertEquals("高级动物", sheet.files.single().tracks[0].title)
        assertEquals("明天", sheet.files.single().tracks[1].title)
    }

    @Test
    fun utf16LeWithBomAndWithoutBom() {
        val withBom = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + SAMPLE.toByteArray(Charsets.UTF_16LE)
        val withoutBom = SAMPLE.toByteArray(Charsets.UTF_16LE)
        assertEquals("黑梦", CueParser.parse(withBom)!!.albumTitle)
        assertEquals("窗外", CueParser.parse(withoutBom)!!.files.single().tracks[2].title)
    }

    @Test
    fun utf16BeBom() {
        val bytes = byteArrayOf(0xFE.toByte(), 0xFF.toByte()) + SAMPLE.toByteArray(Charsets.UTF_16BE)
        assertEquals("窦唯", CueParser.parse(bytes)!!.albumPerformer)
    }

    @Test
    fun fileDurationClosesTheLastTrack() {
        val parsed = CueParser.parse(SAMPLE.toByteArray())!!.files.single().tracks
        val closed = CueTiming.withEnds(parsed, 500_000L)
        assertEquals(500_000L, closed.last().endMs)
        assertEquals(70_000L, closed.last().durationMs)
    }

    @Test
    fun index01WinsAndIndex00IsTheFallback() {
        val onlyPregap = """
            TITLE "只预留"
            FILE "a.wav" WAVE
              TRACK 01 AUDIO
                INDEX 00 00:00:00
                INDEX 01 00:01:00
              TRACK 02 AUDIO
                INDEX 00 00:02:00
        """.trimIndent()
        val tracks = CueParser.parse(onlyPregap.toByteArray())!!.files.single().tracks
        assertEquals(1000L, tracks[0].startMs)
        assertEquals(2000L, tracks[1].startMs)
        assertEquals("曲目 2", tracks[1].title)
    }

    @Test
    fun nonAudioTrackDoesNotReplaceTheAlbumTitle() {
        val cue = """
            TITLE "专辑"
            PERFORMER "艺人"
            FILE "a.flac" WAVE
              TRACK 01 AUDIO
                TITLE "正曲"
                INDEX 01 00:00:00
              TRACK 02 MODE1/2352
                TITLE "不该覆盖专辑"
                PERFORMER "数据轨"
                INDEX 01 00:10:00
              TRACK 03 AUDIO
                TITLE "下一首"
                INDEX 01 00:20:00
        """.trimIndent()
        val sheet = CueParser.parse(cue.toByteArray())!!
        assertEquals("专辑", sheet.albumTitle)
        assertEquals("艺人", sheet.albumPerformer)
        assertEquals(listOf("正曲", "下一首"), sheet.files.single().tracks.map { it.title })
        assertEquals(20_000L, sheet.files.single().tracks[1].startMs)
    }

    @Test
    fun wavReferenceFallsBackToFlacOrApeInTheSameFolder() {
        assertEquals(
            "黑梦.flac",
            CueAudioResolver.resolveBesideCue("黑梦.cue", "黑梦.wav", listOf("黑梦.flac", "黑梦.ape")),
        )
        assertEquals(
            "黑梦.ape",
            CueAudioResolver.resolveBesideCue("黑梦.cue", "黑梦.wav", listOf("readme.txt", "黑梦.ape")),
        )
        assertEquals(
            "CD/黑梦.ape",
            CueAudioResolver.resolveBesideCue("CD/黑梦.cue", "黑梦.wav", listOf("黑梦.flac", "CD/黑梦.ape")),
        )
        assertEquals(
            "album.flac",
            CueAudioResolver.resolveBesideCue("album.cue", "D:\\Music\\album.wav", listOf("album.flac")),
        )
    }

    private companion object {
        val SAMPLE = """
            REM GENRE 摇滚
            REM DATE 1998
            PERFORMER "窦唯"
            TITLE "黑梦"
            FILE "黑梦.wav" WAVE
              TRACK 01 AUDIO
                TITLE "高级动物"
                PERFORMER "窦唯"
                INDEX 01 00:00:00
              TRACK 02 AUDIO
                TITLE "明天"
                INDEX 01 03:45:12
              TRACK 03 AUDIO
                TITLE "窗外"
                INDEX 01 07:10:00
        """.trimIndent()
    }
}
