package app.offline.player.ui

enum class FallbackCoverStyle(val id: String) {
    VINYL("vinyl"),
    SOUNDWAVE("soundwave"),
    GRADIENT("gradient"),
}

object FallbackCoverCatalog {
    const val DEFAULT_ID = "vinyl"

    val all: List<FallbackCoverStyle> = FallbackCoverStyle.entries

    fun resolve(id: String?): FallbackCoverStyle =
        all.firstOrNull { it.id == id } ?: FallbackCoverStyle.VINYL

    fun resolveId(id: String?): String = resolve(id).id
}

fun fallbackCoverGlyph(title: String): String = title.take(1).ifBlank { "♪" }

interface FallbackCoverStore {
    fun read(): String
    fun write(id: String)
}

class MemoryFallbackCoverStore(initial: String? = null) : FallbackCoverStore {
    private var value: String = FallbackCoverCatalog.resolveId(initial)

    override fun read(): String = value

    override fun write(id: String) {
        value = FallbackCoverCatalog.resolveId(id)
    }
}
