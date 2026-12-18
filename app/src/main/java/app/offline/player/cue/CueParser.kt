package app.offline.player.cue

import app.offline.player.text.TextDecoders

object CueParser {
    fun parse(bytes: ByteArray): CueSheet? {
        val text = TextDecoders.decode(bytes)
        var albumTitle: String? = null
        var albumPerformer: String? = null
        var date: String? = null
        var genre: String? = null
        val files = mutableListOf<MutableCueFile>()
        var current: MutableCueFile? = null
        var track: MutableCueTrack? = null
        var inTrack = false

        fun flushTrack() {
            val building = track ?: return
            val file = current
            track = null
            if (file == null) return
            val start = building.startMs ?: building.index0Ms ?: return
            if (building.number <= 0) return
            file.tracks += CueTrack(
                number = building.number,
                title = building.title?.takeIf { it.isNotBlank() } ?: "曲目 ${building.number}",
                performer = building.performer ?: albumPerformer,
                startMs = start,
                endMs = null,
            )
        }

        for (raw in text.split(Regex("\r\n|\n|\r"))) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val (command, rest) = splitCommand(line)
            when (command) {
                "REM" -> {
                    val (key, value) = splitCommand(rest)
                    val cleaned = unquote(value)
                    if (!inTrack) {
                        when (key) {
                            "DATE" -> date = cleaned
                            "GENRE" -> genre = cleaned
                        }
                    }
                }
                "PERFORMER" -> {
                    val value = unquote(rest)
                    if (inTrack) {
                        if (track != null) track?.performer = value
                    } else {
                        albumPerformer = value
                    }
                }
                "TITLE" -> {
                    val value = unquote(rest)
                    if (inTrack) {
                        if (track != null) track?.title = value
                    } else {
                        albumTitle = value
                    }
                }
                "FILE" -> {
                    flushTrack()
                    inTrack = false
                    val name = parseFileName(rest) ?: continue
                    current = MutableCueFile(name)
                    files += current!!
                }
                "TRACK" -> {
                    flushTrack()
                    if (current == null) {
                        current = MutableCueFile("")
                        files += current!!
                    }
                    val parts = rest.split(Regex("\\s+")).filter { it.isNotEmpty() }
                    val number = parts.getOrNull(0)?.toIntOrNull() ?: continue
                    val type = parts.getOrNull(1)?.uppercase() ?: "AUDIO"
                    inTrack = true
                    track = if (type == "AUDIO") MutableCueTrack(number) else null
                }
                "INDEX" -> {
                    val building = track ?: continue
                    val parsed = parseIndex(rest) ?: continue
                    if (parsed.first == 1) {
                        building.startMs = parsed.second
                    } else if (parsed.first == 0 && building.index0Ms == null) {
                        building.index0Ms = parsed.second
                    }
                }
            }
        }
        flushTrack()

        val cueFiles = files.mapNotNull { file ->
            if (file.referencedName.isBlank() || file.tracks.isEmpty()) return@mapNotNull null
            CueFile(
                referencedName = file.referencedName,
                tracks = CueTiming.withEnds(file.tracks, fileDurationMs = null),
            )
        }
        if (cueFiles.isEmpty() || cueFiles.all { it.tracks.isEmpty() }) return null
        return CueSheet(
            albumTitle = albumTitle?.takeIf { it.isNotBlank() },
            albumPerformer = albumPerformer?.takeIf { it.isNotBlank() },
            date = date?.takeIf { it.isNotBlank() },
            genre = genre?.takeIf { it.isNotBlank() },
            files = cueFiles,
        )
    }

    private class MutableCueFile(val referencedName: String) {
        val tracks = mutableListOf<CueTrack>()
    }

    private class MutableCueTrack(val number: Int) {
        var title: String? = null
        var performer: String? = null
        var startMs: Long? = null
        var index0Ms: Long? = null
    }
}

internal fun splitCommand(line: String): Pair<String, String> {
    val trimmed = line.trim()
    val splitAt = trimmed.indexOfFirst { it.isWhitespace() }
    if (splitAt < 0) return trimmed.uppercase() to ""
    return trimmed.substring(0, splitAt).uppercase() to trimmed.substring(splitAt).trim()
}

internal fun unquote(token: String): String {
    val trimmed = token.trim()
    if (!trimmed.startsWith("\"")) {
        return trimmed.substringBefore('\t').trim()
    }
    val out = StringBuilder()
    var index = 1
    while (index < trimmed.length) {
        val char = trimmed[index]
        if (char == '\\' && index + 1 < trimmed.length) {
            out.append(trimmed[index + 1])
            index += 2
            continue
        }
        if (char == '"') break
        out.append(char)
        index++
    }
    return out.toString()
}

internal fun parseFileName(rest: String): String? {
    val name = if (rest.trimStart().startsWith("\"")) unquote(rest) else {
        rest.trim().substringBefore(' ').substringBefore('\t')
    }
    return name.takeIf { it.isNotBlank() }
}

internal fun parseIndex(rest: String): Pair<Int, Long>? {
    val match = Regex("""^(\d+)\s+(\d+):(\d+)(?::(\d+))?$""").find(rest.trim()) ?: return null
    val index = match.groupValues[1].toIntOrNull() ?: return null
    val minutes = match.groupValues[2].toIntOrNull() ?: return null
    val seconds = match.groupValues[3].toIntOrNull() ?: return null
    val frames = match.groupValues[4].toIntOrNull() ?: 0
    if (minutes < 0 || seconds < 0 || frames < 0) return null
    return index to CueTiming.indexToMs(minutes, seconds, frames)
}
