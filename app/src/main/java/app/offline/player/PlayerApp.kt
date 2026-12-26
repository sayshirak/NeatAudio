package app.offline.player

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.room.Room
import app.offline.player.data.LibraryRepository
import app.offline.player.data.MusicDatabase
import app.offline.player.dsp.AudioEffectsController
import app.offline.player.dsp.AudioEffectsPreferences
import app.offline.player.i18n.LanguagePreferences
import app.offline.player.playback.AUDIO_APE
import app.offline.player.playback.PlaybackController
import app.offline.player.ui.FallbackCoverPreferences
import app.offline.player.ui.ThemePreferences

class PlayerApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        MimeTypes.registerCustomMimeType(AUDIO_APE, "ape", C.TRACK_TYPE_AUDIO)
        graph = AppGraph(this)
        val language = graph.language.read()
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.localeTag))
    }
}

class AppGraph(context: Context) {
    private val appContext = context.applicationContext
    val database: MusicDatabase = Room.databaseBuilder(appContext, MusicDatabase::class.java, "library.db")
        .addMigrations(MusicDatabase.MIGRATION_1_2)
        .build()
    val repository: LibraryRepository = LibraryRepository(appContext, database)
    val playback: PlaybackController = PlaybackController(appContext)
    val theme: ThemePreferences = ThemePreferences(appContext)
    val fallbackCover: FallbackCoverPreferences = FallbackCoverPreferences(appContext)
    val language: LanguagePreferences = LanguagePreferences(appContext)
    val effects: AudioEffectsController = AudioEffectsController(AudioEffectsPreferences(appContext))
}
