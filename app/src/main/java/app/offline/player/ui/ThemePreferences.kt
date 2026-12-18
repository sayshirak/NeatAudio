package app.offline.player.ui

import android.content.Context

class ThemePreferences(context: Context) : ThemeStore {
    private val prefs = context.applicationContext.getSharedPreferences("appearance", Context.MODE_PRIVATE)

    override fun read(): String = ThemeCatalog.resolve(prefs.getString(KEY, ThemeCatalog.DEFAULT_ID))

    override fun write(id: String) {
        prefs.edit().putString(KEY, ThemeCatalog.resolve(id)).apply()
    }

    private companion object {
        const val KEY = "theme"
    }
}
