package app.offline.player.ui

import android.content.Context

class FallbackCoverPreferences(context: Context) : FallbackCoverStore {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun read(): String = FallbackCoverCatalog.resolveId(prefs.getString(KEY, FallbackCoverCatalog.DEFAULT_ID))

    override fun write(id: String) {
        prefs.edit().putString(KEY, FallbackCoverCatalog.resolveId(id)).apply()
    }

    companion object {
        const val FILE = "appearance"
        const val KEY = "fallback_cover"
    }
}
