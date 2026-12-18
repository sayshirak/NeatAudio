package app.offline.player.ui

data class ThemeSpec(
    val id: String,
    val name: String,
    val dark: Boolean,
    val background: Int,
    val accent: Int,
)

object ThemeCatalog {
    const val DEFAULT_ID = "netease-light"

    val all: List<ThemeSpec> = listOf(
        ThemeSpec("netease-light", "经典网易红白", dark = false, background = 0xFFF7F7F7.toInt(), accent = 0xFFE72D2C.toInt()),
        ThemeSpec("qq-light", "QQ 清新绿白", dark = false, background = 0xFFF6FBF8.toInt(), accent = 0xFF31C27C.toInt()),
        ThemeSpec("spotify-dark", "Spotify 深邃黑绿", dark = true, background = 0xFF121212.toInt(), accent = 0xFF1DB954.toInt()),
        ThemeSpec("minimal-white", "纯净极简白", dark = false, background = 0xFFFFFFFF.toInt(), accent = 0xFF334155.toInt()),
        ThemeSpec("netease-dark", "暗夜网易黑红", dark = true, background = 0xFF121212.toInt(), accent = 0xFFEC4141.toInt()),
        ThemeSpec("midnight-blue", "深海午夜蓝", dark = true, background = 0xFF0B1220.toInt(), accent = 0xFF5B8DEF.toInt()),
        ThemeSpec("graphite", "石墨雅灰", dark = true, background = 0xFF1C1C1E.toInt(), accent = 0xFFD0D0D6.toInt()),
        ThemeSpec("mist-blue", "莫兰迪雾蓝", dark = false, background = 0xFFE7EEF2.toInt(), accent = 0xFF5E7C8A.toInt()),
        ThemeSpec("forest", "森林墨绿", dark = true, background = 0xFF0E1612.toInt(), accent = 0xFF3DDC97.toInt()),
        ThemeSpec("dusk-purple", "优雅暮紫", dark = true, background = 0xFF16121C.toInt(), accent = 0xFFC4A7F5.toInt()),
    )

    fun resolve(id: String?): String =
        all.firstOrNull { it.id == id }?.id ?: DEFAULT_ID

    fun spec(id: String?): ThemeSpec {
        val resolved = resolve(id)
        return all.first { it.id == resolved }
    }
}

interface ThemeStore {
    fun read(): String
    fun write(id: String)
}

class MemoryThemeStore(initial: String? = null) : ThemeStore {
    private var value: String = ThemeCatalog.resolve(initial)

    override fun read(): String = value

    override fun write(id: String) {
        value = ThemeCatalog.resolve(id)
    }
}
