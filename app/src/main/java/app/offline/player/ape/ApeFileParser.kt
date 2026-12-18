package app.offline.player.ape

import app.offline.player.text.TextDecoders

class ApeParseException(message: String) : Exception(message)

interface BinarySource {
    val length: Long
    fun readAt(position: Long, length: Int): ByteArray
}

class ByteArraySource(
    private val data: ByteArray,
    override val length: Long = data.size.toLong(),
) : BinarySource {
    override fun readAt(position: Long, length: Int): ByteArray {
        if (position < 0 || length < 0 || position > Int.MAX_VALUE) {
            throw ApeParseException("bad read $position+$length")
        }
        val start = position.toInt()
        val end = start + length
        if (end > data.size || end < start) {
            throw ApeParseException("need $position+$length but only ${data.size} bytes are buffered (file $length)")
        }
        return data.copyOfRange(start, end)
    }
}

data class ApeFrame(
    val position: Long,
    val size: Long,
    val blocks: Int,
    val skip: Int,
    val firstSample: Long,
)

data class ApeInfo(
    val version: Int,
    val compression: Int,
    val formatFlags: Int,
    val sampleRate: Int,
    val channels: Int,
    val bitsPerSample: Int,
    val totalSamples: Long,
    val extraData: ByteArray,
    val frames: List<ApeFrame>,
) {
    val durationUs: Long
        get() = if (sampleRate <= 0) 0L else totalSamples * 1_000_000L / sampleRate

    fun frameIndexForTimeUs(timeUs: Long): Int {
        if (frames.isEmpty()) return 0
        var index = 0
        for (i in frames.indices) {
            val frameTime = if (sampleRate <= 0) 0L else frames[i].firstSample * 1_000_000L / sampleRate
            if (frameTime <= timeUs) index = i else break
        }
        return index
    }
}

object ApePackets {
    fun prefix(blocks: Int, skip: Int): ByteArray {
        val out = ByteArray(8)
        writeLe32(out, 0, blocks)
        writeLe32(out, 4, skip)
        return out
    }
}

data class ApeTags(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val albumArtist: String? = null,
    val trackNumber: Int? = null,
    val year: String? = null,
    val genre: String? = null,
    val cover: ByteArray? = null,
)

object ApeFileParser {
    const val MIN_VERSION = 3800
    const val MAX_VERSION = 3990
    private const val FLAG_8_BIT = 1
    private const val FLAG_PEAK = 4
    private const val FLAG_24_BIT = 8
    private const val FLAG_SEEK_ELEMENTS = 16
    private const val FLAG_CREATE_WAV = 32

    fun looksLikeHeader(bytes: ByteArray, offset: Int = 0): Boolean {
        if (bytes.size < offset + 8) return false
        if (!isMac(bytes, offset)) return false
        val version = u16(bytes, offset + 4)
        return version in MIN_VERSION..MAX_VERSION
    }

    fun isId3(bytes: ByteArray): Boolean =
        bytes.size >= 3 && bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()

    fun id3TotalSize(bytes: ByteArray): Int {
        if (bytes.size < 10) return 10
        val size = ((bytes[6].toInt() and 0x7f) shl 21) or
            ((bytes[7].toInt() and 0x7f) shl 14) or
            ((bytes[8].toInt() and 0x7f) shl 7) or
            (bytes[9].toInt() and 0x7f)
        val footer = if ((bytes[5].toInt() and 0x10) != 0) 10 else 0
        return size + 10 + footer
    }

    /**
     * Bytes from the start of [prefix] required before [parsePrefix] can run.
     * `-1` means [prefix] is incomplete. Throws if the bytes are not an APE file.
     */
    fun bytesRequired(prefix: ByteArray): Long {
        val mac = findMacOffset(prefix)
        if (mac == -1) return -1
        if (mac < 0) throw ApeParseException("MAC header not found")
        if (prefix.size < mac + 8) return -1
        val version = u16(prefix, mac + 4)
        if (version !in MIN_VERSION..MAX_VERSION) {
            throw ApeParseException("unsupported APE version $version")
        }
        return if (version >= 3980) newPrefixEnd(prefix, mac) else oldPrefixEnd(prefix, mac, version)
    }

    fun parse(source: BinarySource): ApeInfo {
        if (source.length < 16) throw ApeParseException("file too small")
        var probe = source.readAt(0, minOf(source.length, 4096L).toInt())
        var need = bytesRequired(probe)
        var guard = 0
        while (need < 0) {
            val next = minOf(source.length, probe.size.toLong() + 65_536L).toInt()
            if (next <= probe.size) throw ApeParseException("MAC header not found")
            probe = source.readAt(0, next)
            need = bytesRequired(probe)
            if (++guard > 64) throw ApeParseException("APE header is too large")
        }
        if (need > source.length) throw ApeParseException("truncated APE header")
        val prefix = if (probe.size.toLong() >= need) probe else source.readAt(0, need.toInt())
        return parsePrefix(prefix, source.length)
    }

    fun parsePrefix(prefix: ByteArray, fileLength: Long): ApeInfo {
        val mac = findMacOffset(prefix)
        if (mac < 0) throw ApeParseException("MAC header not found")
        val version = u16(prefix, mac + 4)
        if (version !in MIN_VERSION..MAX_VERSION) {
            throw ApeParseException("unsupported APE version $version")
        }
        return if (version >= 3980) {
            parseNew(prefix, mac, version, fileLength)
        } else {
            parseOld(prefix, mac, version, fileLength)
        }
    }

    private fun findMacOffset(prefix: ByteArray): Int {
        if (prefix.size >= 8 && looksLikeHeader(prefix, 0)) return 0
        if (prefix.size >= 10 && isId3(prefix)) {
            val total = id3TotalSize(prefix)
            if (total < 10) return -2
            if (prefix.size < total + 8) return -1
            return if (looksLikeHeader(prefix, total)) total else -2
        }
        return -2
    }

    private fun newPrefixEnd(prefix: ByteArray, mac: Int): Long {
        if (prefix.size < mac + 24) return -1
        val descriptor = u32(prefix, mac + 8)
        val header = u32(prefix, mac + 12)
        val seek = u32(prefix, mac + 16)
        if (descriptor < 52 || header < 24 || seek <= 0) {
            throw ApeParseException("invalid APE descriptor")
        }
        return mac + descriptor + header + seek
    }

    private fun oldPrefixEnd(prefix: ByteArray, mac: Int, version: Int): Long {
        if (prefix.size < mac + 32) return -1
        val flags = u16(prefix, mac + 8)
        var cursor = mac + 32
        var headerLength = 32
        if (flags and FLAG_PEAK != 0) {
            if (prefix.size < cursor + 4) return -1
            headerLength += 4
            cursor += 4
        }
        val totalFrames = u32(prefix, mac + 24)
        if (totalFrames <= 0 || totalFrames > 2_000_000) {
            throw ApeParseException("invalid frame count")
        }
        val seekEntries = if (flags and FLAG_SEEK_ELEMENTS != 0) {
            if (prefix.size < cursor + 4) return -1
            val count = u32(prefix, cursor)
            headerLength += 4
            cursor += 4
            count
        } else {
            totalFrames
        }
        val wavHeader = u32(prefix, mac + 16)
        val storedWav = if (flags and FLAG_CREATE_WAV != 0) 0L else wavHeader
        var end = mac + headerLength + storedWav + seekEntries * 4L
        if (version < 3810) end += totalFrames
        return end
    }

    private fun parseNew(prefix: ByteArray, mac: Int, version: Int, fileLength: Long): ApeInfo {
        val descriptorLength = u32(prefix, mac + 8)
        val headerLength = u32(prefix, mac + 12)
        val seekTableLength = u32(prefix, mac + 16)
        val wavHeaderLength = u32(prefix, mac + 20)
        val wavTailLength = u32(prefix, mac + 32)
        val headerAt = (mac + descriptorLength).toInt()
        if (headerAt < 0 || headerAt + 24 > prefix.size) throw ApeParseException("truncated APE header")
        val compression = u16(prefix, headerAt)
        val flags = u16(prefix, headerAt + 2)
        val blocksPerFrame = u32(prefix, headerAt + 4)
        val finalFrameBlocks = u32(prefix, headerAt + 8)
        val totalFrames = u32(prefix, headerAt + 12)
        val bits = u16(prefix, headerAt + 16)
        val channels = u16(prefix, headerAt + 18)
        val sampleRate = u32(prefix, headerAt + 20).toInt()
        val junk = mac.toLong()
        val firstFrame = junk + descriptorLength + headerLength + seekTableLength + wavHeaderLength
        val seekPos = (junk + descriptorLength + headerLength).toInt()
        return finish(
            prefix = prefix,
            version = version,
            compression = compression,
            flags = flags,
            bits = bits,
            channels = channels,
            sampleRate = sampleRate,
            blocksPerFrame = blocksPerFrame,
            finalFrameBlocks = finalFrameBlocks,
            totalFrames = totalFrames,
            junk = junk,
            firstFrame = firstFrame,
            seekPos = seekPos,
            wavTail = wavTailLength,
            fileLength = fileLength,
            bittablePos = -1,
        )
    }

    private fun parseOld(prefix: ByteArray, mac: Int, version: Int, fileLength: Long): ApeInfo {
        val compression = u16(prefix, mac + 6)
        val flags = u16(prefix, mac + 8)
        val channels = u16(prefix, mac + 10)
        val sampleRate = u32(prefix, mac + 12).toInt()
        val wavHeaderLength = u32(prefix, mac + 16)
        val wavTailLength = u32(prefix, mac + 20)
        val totalFrames = u32(prefix, mac + 24)
        val finalFrameBlocks = u32(prefix, mac + 28)
        var headerLength = 32
        var cursor = mac + 32
        if (flags and FLAG_PEAK != 0) {
            headerLength += 4
            cursor += 4
        }
        val seekEntries = if (flags and FLAG_SEEK_ELEMENTS != 0) {
            val count = u32(prefix, cursor)
            headerLength += 4
            cursor += 4
            count
        } else {
            totalFrames
        }
        val storedWav = if (flags and FLAG_CREATE_WAV != 0) 0L else wavHeaderLength
        val seekTableLength = seekEntries * 4L
        val seekPos = (mac + headerLength + storedWav).toInt()
        val junk = mac.toLong()
        val firstFrame = junk + headerLength + seekTableLength + wavHeaderLength +
            if (version < 3810) totalFrames else 0L
        val blocksPerFrame = when {
            version >= 3950 -> 73728L * 4L
            version >= 3900 || compression >= 4000 -> 73728L
            else -> 9216L
        }
        val bits = when {
            flags and FLAG_8_BIT != 0 -> 8
            flags and FLAG_24_BIT != 0 -> 24
            else -> 16
        }
        val bittablePos = if (version < 3810) (seekPos + seekTableLength).toInt() else -1
        return finish(
            prefix = prefix,
            version = version,
            compression = compression,
            flags = flags,
            bits = bits,
            channels = channels,
            sampleRate = sampleRate,
            blocksPerFrame = blocksPerFrame,
            finalFrameBlocks = finalFrameBlocks,
            totalFrames = totalFrames,
            junk = junk,
            firstFrame = firstFrame,
            seekPos = seekPos,
            wavTail = wavTailLength,
            fileLength = fileLength,
            bittablePos = bittablePos,
        )
    }

    private fun finish(
        prefix: ByteArray,
        version: Int,
        compression: Int,
        flags: Int,
        bits: Int,
        channels: Int,
        sampleRate: Int,
        blocksPerFrame: Long,
        finalFrameBlocks: Long,
        totalFrames: Long,
        junk: Long,
        firstFrame: Long,
        seekPos: Int,
        wavTail: Long,
        fileLength: Long,
        bittablePos: Int,
    ): ApeInfo {
        if (totalFrames <= 0 || totalFrames > 2_000_000) throw ApeParseException("invalid frame count")
        if (blocksPerFrame <= 0 || blocksPerFrame > Int.MAX_VALUE) throw ApeParseException("invalid block size")
        if (finalFrameBlocks < 0 || finalFrameBlocks > Int.MAX_VALUE) throw ApeParseException("invalid final frame")
        if (channels !in 1..8 || sampleRate !in 1000..384_000) throw ApeParseException("invalid audio format")
        val count = totalFrames.toInt()
        val blockInt = blocksPerFrame.toInt()
        val positions = Array(count) { 0L }
        val sizes = LongArray(count)
        val skips = IntArray(count)
        val blocks = IntArray(count)
        positions[0] = firstFrame
        blocks[0] = blockInt
        for (i in 1 until count) {
            val entry = u32(prefix, seekPos + i * 4)
            positions[i] = entry + junk
            blocks[i] = blockInt
            sizes[i - 1] = positions[i] - positions[i - 1]
            skips[i] = ((positions[i] - positions[0]) and 3L).toInt()
        }
        blocks[count - 1] = finalFrameBlocks.toInt()
        var finalSize = fileLength - positions[count - 1] - wavTail
        finalSize -= finalSize and 3L
        if (fileLength <= 0 || finalSize <= 0) finalSize = finalFrameBlocks * 8L
        sizes[count - 1] = finalSize
        for (i in 0 until count) {
            if (skips[i] != 0) {
                positions[i] -= skips[i]
                sizes[i] += skips[i]
            }
            if (sizes[i] < 0) throw ApeParseException("negative frame size")
            sizes[i] = (sizes[i] + 3L) and 3L.inv()
        }
        if (bittablePos >= 0) {
            for (i in 0 until count) {
                val bitsIn = prefix.getOrNull(bittablePos + i)?.toInt()?.and(0xff)
                    ?: throw ApeParseException("truncated bittable")
                if (i > 0 && bitsIn != 0) sizes[i - 1] += 4
                skips[i] = (skips[i] shl 3) + bitsIn
            }
        }
        var sample = 0L
        val frames = ArrayList<ApeFrame>(count)
        for (i in 0 until count) {
            frames += ApeFrame(positions[i], sizes[i], blocks[i], skips[i], sample)
            sample += blocks[i].toLong()
        }
        val totalSamples = (count - 1L) * blocksPerFrame + finalFrameBlocks
        return ApeInfo(
            version = version,
            compression = compression,
            formatFlags = flags,
            sampleRate = sampleRate,
            channels = channels,
            bitsPerSample = if (bits == 0) 16 else bits,
            totalSamples = totalSamples,
            extraData = extraData(version, compression, flags),
            frames = frames,
        )
    }

    fun extraData(version: Int, compression: Int, flags: Int): ByteArray {
        val out = ByteArray(6)
        writeLe16(out, 0, version)
        writeLe16(out, 2, compression)
        writeLe16(out, 4, flags)
        return out
    }
}

object ApeTagReader {
    fun read(source: BinarySource): ApeTags? {
        if (source.length < 64) return null
        val footer = source.readAt(source.length - 32, 32)
        if (!footer.decodeToString(0, 8).equals("APETAGEX", ignoreCase = false)) return null
        val size = u32(footer, 12)
        val count = u32(footer, 16).toInt()
        val flags = u32(footer, 20)
        if (size < 32 || size > 8L * 1024L * 1024L || count < 0 || count > 10_000) return null
        val hasHeader = flags and 0x80000000L != 0L
        val total = size + if (hasHeader) 32L else 0L
        if (total > source.length) return null
        val tagStart = source.length - total
        val blob = source.readAt(tagStart, total.toInt())
        var cursor = if (hasHeader) 32 else 0
        val end = blob.size - 32
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var albumArtist: String? = null
        var track: Int? = null
        var year: String? = null
        var genre: String? = null
        var cover: ByteArray? = null
        var seen = 0
        while (cursor + 8 <= end && seen < count) {
            val valueLen = u32(blob, cursor).toInt()
            val itemFlags = u32(blob, cursor + 4)
            if (valueLen < 0) break
            var keyEnd = cursor + 8
            while (keyEnd < end && blob[keyEnd] != 0.toByte()) keyEnd++
            if (keyEnd >= end) break
            val key = blob.decodeToString(cursor + 8, keyEnd)
            val valueStart = keyEnd + 1
            val valueStop = valueStart + valueLen
            if (valueStop > end) break
            val value = blob.copyOfRange(valueStart, valueStop)
            val binary = itemFlags and 2L != 0L
            if (binary) {
                if (cover == null && key.equals("Cover Art (Front)", ignoreCase = true)) {
                    cover = splitCover(value)
                }
            } else {
                val text = TextDecoders.decode(value).trim().trimEnd('\u0000')
                when (key.lowercase()) {
                    "title" -> title = text
                    "artist" -> artist = text
                    "album" -> album = text
                    "album artist", "albumartist" -> albumArtist = text
                    "track", "tracknumber" -> track = text.substringBefore('/').trim().toIntOrNull()
                    "year", "date" -> year = text
                    "genre" -> genre = text
                }
            }
            cursor = valueStop
            seen++
        }
        if (title == null && artist == null && album == null && cover == null) return ApeTags()
        return ApeTags(title, artist, album, albumArtist, track, year, genre, cover)
    }

    private fun splitCover(value: ByteArray): ByteArray? {
        val nul = value.indexOf(0)
        val image = if (nul >= 0 && nul + 1 < value.size) value.copyOfRange(nul + 1, value.size) else value
        if (image.size < 8) return null
        val jpeg = image[0] == 0xFF.toByte() && image[1] == 0xD8.toByte()
        val png = image[0] == 0x89.toByte() && image[1] == 0x50.toByte()
        return if (jpeg || png) image else null
    }
}

internal fun isMac(bytes: ByteArray, offset: Int): Boolean =
    bytes.size >= offset + 4 &&
        bytes[offset] == 'M'.code.toByte() &&
        bytes[offset + 1] == 'A'.code.toByte() &&
        bytes[offset + 2] == 'C'.code.toByte() &&
        bytes[offset + 3] == ' '.code.toByte()

internal fun u16(bytes: ByteArray, offset: Int): Int {
    if (offset < 0 || offset + 1 >= bytes.size) throw ApeParseException("truncated u16 at $offset")
    return (bytes[offset].toInt() and 0xff) or ((bytes[offset + 1].toInt() and 0xff) shl 8)
}

internal fun u32(bytes: ByteArray, offset: Int): Long {
    if (offset < 0 || offset + 3 >= bytes.size) throw ApeParseException("truncated u32 at $offset")
    return (bytes[offset].toLong() and 0xff) or
        ((bytes[offset + 1].toLong() and 0xff) shl 8) or
        ((bytes[offset + 2].toLong() and 0xff) shl 16) or
        ((bytes[offset + 3].toLong() and 0xff) shl 24)
}

internal fun writeLe16(out: ByteArray, offset: Int, value: Int) {
    out[offset] = (value and 0xff).toByte()
    out[offset + 1] = ((value shr 8) and 0xff).toByte()
}

internal fun writeLe32(out: ByteArray, offset: Int, value: Int) {
    out[offset] = (value and 0xff).toByte()
    out[offset + 1] = ((value shr 8) and 0xff).toByte()
    out[offset + 2] = ((value shr 16) and 0xff).toByte()
    out[offset + 3] = ((value shr 24) and 0xff).toByte()
}
