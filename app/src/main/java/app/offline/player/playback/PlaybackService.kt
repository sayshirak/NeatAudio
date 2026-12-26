package app.offline.player.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import app.offline.player.i18n.AppStrings
import app.offline.player.i18n.LanguagePreferences
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import app.offline.player.PlayerApp
import app.offline.player.data.TrackEntity
import app.offline.player.library.PlaybackRules
import app.offline.player.library.SavedQueue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class PlaybackService : MediaSessionService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: ExoPlayer? = null
    private var session: MediaSession? = null
    private var renderers: HifiRenderersFactory? = null
    private var allowSave = false
    private var latest: SavedQueue? = null
    private var saveJob: Job? = null
    private var lastErrorId: String? = null
    private lateinit var languagePreferences: LanguagePreferences
    private val languageListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == LanguagePreferences.KEY) {
            refreshNotificationChannel()
            triggerNotificationUpdate()
        }
    }

    override fun onCreate() {
        languagePreferences = LanguagePreferences(this)
        languagePreferences.register(languageListener)
        refreshNotificationChannel()
        setMediaNotificationProvider(LocalizedMediaNotificationProvider(this))
        super.onCreate()
        val factory = HifiRenderersFactory(
            this,
            PlaybackDspGraph((application as app.offline.player.PlayerApp).graph.effects.engine),
        )
        renderers = factory
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val exoPlayer = ExoPlayer.Builder(this)
            .setRenderersFactory(factory)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(DefaultDataSource.Factory(this), MusicExtractorsFactory()),
            )
            .setAudioAttributes(audioAttributes, /* handleAudioFocus= */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSkipSilenceEnabled(false)
            .build()
        exoPlayer.addListener(playerListener)
        PlayMode.DEFAULT.applyTo(exoPlayer)
        player = exoPlayer
        val sessionPlayer = RepeatOneSkipPlayer(exoPlayer)
        val launch = Intent(this, app.offline.player.MainActivity::class.java)
        val pending = android.app.PendingIntent.getActivity(
            this,
            0,
            launch,
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(pending)
            .build()
        runBlocking { restore(exoPlayer) }
        allowSave = true
        saveJob = scope.launch {
            while (isActive) {
                delay(5_000)
                val current = player
                if (current != null && current.isPlaying) capture(current)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistBlocking()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        languagePreferences.unregister(languageListener)
        allowSave = false
        saveJob?.cancel()
        persistBlocking()
        scope.cancel()
        session?.release()
        session = null
        player?.release()
        player = null
        super.onDestroy()
    }

    private suspend fun restore(exoPlayer: ExoPlayer) {
        val graph = (application as PlayerApp).graph
        val saved = graph.repository.loadQueue()
        if (saved == null) {
            PlayMode.DEFAULT.applyTo(exoPlayer)
            return
        }
        val known = graph.repository.tracksByIds(saved.ids).filter { !it.missing }
        val clean = PlaybackRules.sanitize(saved, known.map { it.id }.toSet())
        val mode = PlayMode.fromStored(clean.mode)
        if (clean.ids.isEmpty()) {
            mode.applyTo(exoPlayer)
            return
        }
        val byId = known.associateBy { it.id }
        val ordered = clean.ids.mapNotNull { byId[it] }
        val tracks = QueueRules.uniqueTracks(ordered)
        if (tracks.isEmpty()) {
            mode.applyTo(exoPlayer)
            return
        }
        val current = ordered.getOrNull(clean.index)
        val index = if (current != null) {
            QueueRules.indexAfterDedupe(ordered, tracks, current.id).let { resolved ->
                if (resolved >= 0) resolved else 0
            }
        } else {
            0
        }
        val keptCurrent = current != null && tracks.getOrNull(index)?.id == current.id
        val position = if (keptCurrent) clean.positionMs.coerceAtLeast(0L) else 0L
        applyQueue(exoPlayer, tracks, index, position, mode, play = false)
        latest = clean.copy(ids = tracks.map { it.id }, index = index, positionMs = position, mode = mode.name)
    }

    private fun applyQueue(
        exoPlayer: ExoPlayer,
        tracks: List<TrackEntity>,
        index: Int,
        positionMs: Long,
        mode: PlayMode,
        play: Boolean,
    ) {
        val items = tracks.map { it.toMediaItem() }
        exoPlayer.shuffleModeEnabled = false
        exoPlayer.setMediaItems(items, index, positionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = false
        if (mode == PlayMode.SHUFFLE && items.isNotEmpty()) {
            exoPlayer.repeatMode = Player.REPEAT_MODE_ALL
            exoPlayer.shuffleModeEnabled = true
            exoPlayer.setShuffleOrder(DefaultShuffleOrder(IntArray(items.size) { it }, SHUFFLE_SEED))
            exoPlayer.seekTo(index, positionMs)
        } else {
            mode.applyTo(exoPlayer)
        }
        exoPlayer.playWhenReady = play
    }

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val structural = events.containsAny(
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY,
                Player.EVENT_REPEAT_MODE_CHANGED,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
            )
            if (structural) capture(player)
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            val current = player ?: return
            val id = current.currentMediaItem?.mediaId
            if (id != null && id == lastErrorId) {
                current.pause()
                return
            }
            lastErrorId = id
            if (current.hasNextMediaItem()) {
                current.seekToNextMediaItem()
                current.prepare()
                current.play()
            } else {
                current.pause()
            }
        }
    }

    private fun capture(player: Player) {
        if (!allowSave) return
        val queue = readQueue(player) ?: return
        latest = queue
        scope.launch(Dispatchers.IO) {
            runCatching { (application as PlayerApp).graph.repository.saveQueue(queue) }
        }
    }

    private fun readQueue(player: Player): SavedQueue? {
        val timeline = player.currentTimeline
        val mode = PlayMode.fromPlayer(player.shuffleModeEnabled, player.repeatMode)
        if (player.mediaItemCount == 0 && timeline.windowCount == 0) {
            return SavedQueue(ids = emptyList(), index = 0, positionMs = 0, mode = mode.name)
        }
        if (timeline.windowCount == 0) return latest
        val window = Timeline.Window()
        val ids = ArrayList<Long>(timeline.windowCount)
        for (index in 0 until timeline.windowCount) {
            timeline.getWindow(index, window)
            val id = window.mediaItem.mediaId.toLongOrNull() ?: continue
            ids += id
        }
        if (ids.isEmpty()) return latest
        val index = player.currentMediaItemIndex.let { if (it in ids.indices) it else 0 }
        val position = player.currentPosition.let { if (it < 0) 0L else it }
        return SavedQueue(ids = ids, index = index, positionMs = position, mode = mode.name)
    }

    private fun persistBlocking() {
        val queue = player?.let { readQueue(it) } ?: latest ?: return
        runBlocking(Dispatchers.IO) {
            runCatching { (application as PlayerApp).graph.repository.saveQueue(queue) }
        }
    }

    private fun refreshNotificationChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val name = AppStrings.of(languagePreferences.read()).notificationChannel
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_LOW),
        )
    }

    companion object {
        const val CHANNEL_ID = "local_music_playback"
        private const val SHUFFLE_SEED = 1L
    }
}
