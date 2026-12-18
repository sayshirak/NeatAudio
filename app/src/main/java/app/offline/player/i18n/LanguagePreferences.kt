package app.offline.player.i18n

import android.content.Context
import android.content.SharedPreferences

class LanguagePreferences(context: Context) : LanguageStore {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun read(): AppLanguage = AppLanguage.fromStored(prefs.getString(KEY, null))

    override fun write(language: AppLanguage) {
        prefs.edit().putString(KEY, language.storageKey).apply()
    }

    fun register(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregister(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        const val FILE = "language"
        const val KEY = "language"
    }
}
