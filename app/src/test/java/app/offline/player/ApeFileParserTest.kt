package app.offline.player

import app.offline.player.ape.ApeFileParser
import app.offline.player.ape.ApePackets
import app.offline.player.ape.ApeTagReader
import app.offline.player.ape.ByteArraySource
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

class ApeFileParserTest {
    @Test
    fun newFormatTwoFramesMatchFfmpegPacketization() {
        val file = newFormatFile()
        val info = ApeFileParser.parse(ByteArraySource(file))
        assertEquals(3990, info.version)
        assertEquals(2000, info.compression)
        assertEquals(44100, info.sampleRate)
        assertEquals(2, info.channels)
        assertEquals(16, info.bitsPerSample)
        assertEquals(74728L, info.totalSamples)
        assertEquals(2, info.frames.size)
        assertEquals(84L, info.frames[0].position)
        assertEquals(916L, info.frames[0].size)
        assertEquals(73728, info.frames[0].blocks)
        assertEquals(0, info.frames[0].skip)
        assertEquals(0L, info.frames[0].firstSample)
        assertEquals(1000L, info.frames[1].position)
        assertEquals(208L, info.frames[1].size)
        assertEquals(1000, info.frames[1].blocks)
        assertEquals(73728L, info.frames[1].firstSample)
        assertArrayEquals(byteArrayOf(0x96.toByte(), 0x0F, 0xD0.toByte(), 0x07, 0, 0), info.extraData)
        assertEquals(0, info.frameIndexForTimeUs(0))
        assertEquals(0, info.frameIndexForTimeUs(1_671_835))
        assertEquals(1, info.frameIndexForTimeUs(1_671_836))
        val prefix = ApePackets.prefix(1000, 3)
        assertEquals(8, prefix.size)
        assertEquals(1000, le32(prefix, 0))
        assertEquals(3, le32(prefix, 4))
    }

    @Test
    fun id3v2PrefixShiftsTheMacHeader() {
        val body = newFormatFile()
        val id3 = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 3, 0, 0, 0, 0, 0, 0)
        val file = id3 + body
        val info = ApeFileParser.parse(ByteArraySource(file))
        assertEquals(94L, info.frames[0].position)
        assertEquals(1010L, info.frames[1].position)
        assertTrue(ApeFileParser.looksLikeHeader(file, ApeFileParser.id3TotalSize(file)))
    }

    @Test
    fun oldFormatSingleFrameUsesVersionBlockSize() {
        val header = ByteArray(32)
        writeAscii(header, 0, "MAC ")
        write16(header, 4, 3950)
        write16(header, 6, 2000)
        write16(header, 10, 2)
        write32(header, 12, 44100)
        write32(header, 24, 1)
        write32(header, 28, 500)
        val file = ByteArray(136)
        header.copyInto(file)
        val info = ApeFileParser.parse(ByteArraySource(file))
        assertEquals(3950, info.version)
        assertEquals(16, info.bitsPerSample)
        assertEquals(1, info.frames.size)
        assertEquals(36L, info.frames[0].position)
        assertEquals(100L, info.frames[0].size)
        assertEquals(500, info.frames[0].blocks)
        assertEquals(500L, info.totalSamples)
    }

    @Test
    fun apeTagReadsUtf8AndGbkText() {
        val utf8 = tag(listOf("Title" to "黑梦".toByteArray(), "Artist" to "窦唯".toByteArray()))
        val tags = ApeTagReader.read(ByteArraySource(ByteArray(64) + utf8))
        assertNotNull(tags)
        assertEquals("黑梦", tags!!.title)
        assertEquals("窦唯", tags.artist)

        val gbk = tag(listOf("Album" to "黑梦".toByteArray(Charset.forName("GBK"))))
        val decoded = ApeTagReader.read(ByteArraySource(ByteArray(64) + gbk))
        assertEquals("黑梦", decoded!!.album)
    }

    private fun newFormatFile(): ByteArray {
        val descriptor = ByteArray(52)
        writeAscii(descriptor, 0, "MAC ")
        write16(descriptor, 4, 3990)
        write32(descriptor, 8, 52)
        write32(descriptor, 12, 24)
        write32(descriptor, 16, 8)
        val header = ByteArray(24)
        write16(header, 0, 2000)
        write32(header, 4, 73728)
        write32(header, 8, 1000)
        write32(header, 12, 2)
        write16(header, 16, 16)
        write16(header, 18, 2)
        write32(header, 20, 44100)
        val seek = ByteArray(8)
        write32(seek, 4, 1000)
        val file = ByteArray(1208)
        descriptor.copyInto(file)
        header.copyInto(file, 52)
        seek.copyInto(file, 76)
        return file
    }

    private fun tag(items: List<Pair<String, ByteArray>>): ByteArray {
        val body = ByteArrayOutputStream()
        items.forEach { (key, value) ->
            body.write(le32(value.size))
            body.write(le32(0))
            body.write(key.toByteArray())
            body.write(0)
            body.write(value)
        }
        val payload = body.toByteArray()
        val footer = ByteArray(32)
        writeAscii(footer, 0, "APETAGEX")
        write32(footer, 8, 2000)
        write32(footer, 12, payload.size + 32)
        write32(footer, 16, items.size)
        return payload + footer
    }
}

private fun writeAscii(out: ByteArray, offset: Int, text: String) {
    text.toByteArray(Charsets.US_ASCII).copyInto(out, offset)
}

private fun write16(out: ByteArray, offset: Int, value: Int) {
    out[offset] = (value and 0xff).toByte()
    out[offset + 1] = ((value shr 8) and 0xff).toByte()
}

private fun write32(out: ByteArray, offset: Int, value: Int) {
    out[offset] = (value and 0xff).toByte()
    out[offset + 1] = ((value shr 8) and 0xff).toByte()
    out[offset + 2] = ((value shr 16) and 0xff).toByte()
    out[offset + 3] = ((value shr 24) and 0xff).toByte()
}

private fun le32(value: Int): ByteArray = ByteArray(4).also { write32(it, 0, value) }

private fun le32(bytes: ByteArray, offset: Int): Int =
    (bytes[offset].toInt() and 0xff) or
        ((bytes[offset + 1].toInt() and 0xff) shl 8) or
        ((bytes[offset + 2].toInt() and 0xff) shl 16) or
        ((bytes[offset + 3].toInt() and 0xff) shl 24)
