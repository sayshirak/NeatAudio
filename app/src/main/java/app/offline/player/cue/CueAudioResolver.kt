package app.offline.player.cue

object CueAudioResolver {
    /**
     * When the cue names `album.wav` but the folder holds `album.flac` or `album.ape`,
     * prefer an exact name, then a lossless sibling with the same base name.
     */
    val fallbackExtensions: List<String> = listOf(
        "flac",
        "ape",
        "wav",
        "wv",
        "tta",
        "tak",
        "aiff",
        "aif",
        "m4a",
        "alac",
        "mp3",
        "ogg",
        "oga",
        "opus",
        "aac",
        "wma",
    )

    fun resolve(referenced: String, availableRelativePaths: Collection<String>): String? {
        val ref = normalize(referenced)
        if (ref.isEmpty()) return null
        availableRelativePaths.firstOrNull { normalize(it).equals(ref, ignoreCase = true) }?.let { return it }
        val slash = ref.lastIndexOf('/')
        val directory = if (slash >= 0) ref.substring(0, slash + 1) else ""
        val fileName = if (slash >= 0) ref.substring(slash + 1) else ref
        val base = fileName.substringBeforeLast('.', missingDelimiterValue = fileName)
        if (base.isBlank()) return null
        for (extension in fallbackExtensions) {
            val candidate = directory + base + "." + extension
            availableRelativePaths.firstOrNull { normalize(it).equals(candidate, ignoreCase = true) }
                ?.let { return it }
        }
        return null
    }

    fun resolveBesideCue(
        cueRelativePath: String,
        referenced: String,
        availableRelativePaths: Collection<String>,
    ): String? {
        val cueDirectory = normalize(cueRelativePath).substringBeforeLast('/', missingDelimiterValue = "")
        val ref = normalize(referenced)
        if (ref.isEmpty()) return null
        val fileName = ref.substringAfterLast('/')
        val candidates = buildList {
            if (cueDirectory.isNotEmpty()) {
                add("$cueDirectory/$fileName")
                if (ref != fileName) add("$cueDirectory/$ref")
            }
            add(ref)
            if (cueDirectory.isEmpty() && ref != fileName) add(fileName)
        }
        for (candidate in candidates.distinct()) {
            resolve(candidate, availableRelativePaths)?.let { return it }
        }
        return null
    }

    private fun normalize(path: String): String =
        path.replace('\\', '/').trim().removePrefix("./").trimStart('/')
}
