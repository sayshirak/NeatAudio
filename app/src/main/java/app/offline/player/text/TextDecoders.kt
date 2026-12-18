package app.offline.player.text

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Decodes cue sheets and legacy tags that may be UTF-8 (with or without BOM),
 * UTF-16, or GB18030/GBK. Chinese cue files ripped on Windows are often GBK.
 */
object TextDecoders {
    private val gb18030: Charset = Charset.forName("GB18030")

    fun decode(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val text = when {
            hasUtf8Bom(bytes) -> String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            hasUtf16LeBom(bytes) -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            hasUtf16BeBom(bytes) -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            looksLikeUtf16Le(bytes) -> String(bytes, Charsets.UTF_16LE)
            looksLikeUtf16Be(bytes) -> String(bytes, Charsets.UTF_16BE)
            isStrictUtf8(bytes) -> String(bytes, Charsets.UTF_8)
            else -> String(bytes, gb18030)
        }
        return text.removePrefix("\uFEFF")
    }

    private fun hasUtf8Bom(bytes: ByteArray): Boolean =
        bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()

    private fun hasUtf16LeBom(bytes: ByteArray): Boolean =
        bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()

    private fun hasUtf16BeBom(bytes: ByteArray): Boolean =
        bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()

    /**
     * UTF-16 cue text is full of NUL bytes around the ASCII commands. Those NULs are
     * legal UTF-8, so the UTF-16 check has to run before the UTF-8 check.
     */
    private fun looksLikeUtf16Le(bytes: ByteArray): Boolean = zeroRatio(bytes, oddIndex = true) > 0.3

    private fun looksLikeUtf16Be(bytes: ByteArray): Boolean = zeroRatio(bytes, oddIndex = false) > 0.3

    private fun zeroRatio(bytes: ByteArray, oddIndex: Boolean): Double {
        if (bytes.size < 16 || bytes.size % 2 != 0) return 0.0
        var zeros = 0
        var index = if (oddIndex) 1 else 0
        var samples = 0
        while (index < bytes.size) {
            if (bytes[index] == 0.toByte()) zeros++
            samples++
            index += 2
        }
        if (samples == 0) return 0.0
        return zeros.toDouble() / samples.toDouble()
    }

    fun isStrictUtf8(bytes: ByteArray): Boolean {
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes))
            true
        } catch (_: CharacterCodingException) {
            false
        }
    }
}
