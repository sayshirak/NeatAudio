package app.offline.player.library

object AudioFiles {
    val extensions: Set<String> = setOf(
        "mp3",
        "flac",
        "aac",
        "m4a",
        "m4b",
        "wav",
        "ogg",
        "oga",
        "opus",
        "alac",
        "ape",
        "apl",
        "mac",
        "aiff",
        "aif",
        "wma",
        "wv",
        "tta",
        "tak",
    )

    fun isAudio(name: String): Boolean = extension(name) in extensions

    fun isCue(name: String): Boolean = extension(name) == "cue"

    fun extension(name: String): String = name.substringAfterLast('.', "").lowercase()

    fun titleFromName(name: String): String {
        val base = name.substringBeforeLast('.', missingDelimiterValue = name).trim()
        return base.ifBlank { name }
    }

    fun codecLabel(fileName: String, mime: String?): String {
        val ext = extension(fileName)
        val normalizedMime = mime?.lowercase().orEmpty()
        return when (ext) {
            "flac" -> "FLAC"
            "ape", "apl", "mac" -> "APE"
            "mp3" -> "MP3"
            "wav" -> "WAV"
            "opus" -> "Opus"
            "ogg", "oga" -> if ("opus" in normalizedMime) "Opus" else "OGG"
            "alac" -> "ALAC"
            "m4a", "m4b", "aac", "mp4" -> if ("alac" in normalizedMime) "ALAC" else "AAC"
            "aiff", "aif" -> "AIFF"
            "wma" -> "WMA"
            "wv" -> "WavPack"
            "tta" -> "TTA"
            "tak" -> "TAK"
            else -> normalizedMime.substringAfter('/', "").uppercase().ifBlank { ext.uppercase() }
        }
    }

    fun artistKey(artist: String): String = artist.trim().lowercase()

    fun albumKey(album: String, artist: String): String =
        album.trim().lowercase() + "\u0000" + artist.trim().lowercase()
}

object LibrarySearch {
    fun matches(title: String, artist: String, album: String, fileName: String, query: String): Boolean {
        val needle = query.trim()
        if (needle.isEmpty()) return true
        val tokens = needle.split(WHITESPACE).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        return tokens.all { token ->
            contains(title, token) || contains(artist, token) || contains(album, token) || contains(fileName, token)
        }
    }

    private fun contains(value: String, token: String): Boolean =
        value.contains(token, ignoreCase = true)

    private val WHITESPACE = Regex("\\s+")
}
