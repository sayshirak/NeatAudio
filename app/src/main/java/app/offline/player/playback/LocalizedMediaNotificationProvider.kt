package app.offline.player.playback

import android.content.Context
import androidx.media3.common.MediaMetadata
import androidx.media3.session.DefaultMediaNotificationProvider
import app.offline.player.R
import app.offline.player.i18n.AppStrings
import app.offline.player.i18n.LanguagePreferences

class LocalizedMediaNotificationProvider(
    context: Context,
) : DefaultMediaNotificationProvider(
    context,
    NotificationIdProvider { DEFAULT_NOTIFICATION_ID },
    PlaybackService.CHANNEL_ID,
    R.string.playback_channel,
) {
    private val appContext = context.applicationContext

    init {
        setSmallIcon(R.drawable.ic_stat_music)
    }

    override fun getNotificationContentTitle(metadata: MediaMetadata): CharSequence {
        val strings = strings()
        return strings.displayTitle(metadata.title?.toString().orEmpty()).ifBlank { strings.untitled }
    }

    override fun getNotificationContentText(metadata: MediaMetadata): CharSequence {
        val strings = strings()
        return strings.artistName(metadata.artist?.toString().orEmpty())
    }

    private fun strings(): AppStrings = AppStrings.of(LanguagePreferences(appContext).read())
}
