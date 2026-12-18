package app.offline.player.i18n

enum class AppLanguage(val storageKey: String, val localeTag: String) {
    ZH("zh-CN", "zh-CN"),
    EN("en", "en"),
    ;

    companion object {
        fun fromStored(value: String?): AppLanguage = when (value) {
            EN.storageKey, "en-US", "en-GB" -> EN
            ZH.storageKey, "zh", "zh-Hans", "zh-CN" -> ZH
            else -> ZH
        }
    }
}

interface LanguageStore {
    fun read(): AppLanguage
    fun write(language: AppLanguage)
}

class MemoryLanguageStore(initial: String? = null) : LanguageStore {
    private var value: AppLanguage = AppLanguage.fromStored(initial)

    override fun read(): AppLanguage = value

    override fun write(language: AppLanguage) {
        value = language
    }
}
