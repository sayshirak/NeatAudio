package app.offline.player.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.offline.player.data.TrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class QueueRow(
    val mediaId: String,
    val title: String,
    val artist: String,
    val queueUid: Long = 0L,
) {
    fun lazyKey(index: Int): Any = if (queueUid != 0L) queueUid else "fallback-$index-$mediaId"
}

data class PlayerUiState(
    val connected: Boolean = false,
    val mediaId: String? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val mode: PlayMode = PlayMode.DEFAULT,
    val queue: List<QueueRow> = emptyList(),
    val queueIndex: Int = 0,
)

class PlaybackController(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val stateFlow = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = stateFlow
    private var controller: MediaController? = null
    private var connectStarted = false

    fun connect() {
        if (connectStarted) return
        connectStarted = true
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener(
            {
                val connected = runCatching { future.get() }.getOrNull()
                if (connected == null) {
                    connectStarted = false
                    return@addListener
                }
                controller = connected
                connected.addListener(listener)
                publish(connected, full = true)
                scope.launch {
                    while (isActive) {
                        val current = controller
                        if (current != null && current.isPlaying) {
                            publish(current, full = false)
                        }
                        delay(250)
                    }
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    fun play(queue: List<TrackEntity>, startId: Long) {
        val playable = queue.filter { !it.missing }
        val unique = QueueRules.uniqueTracks(playable)
        val index = QueueRules.indexAfterDedupe(playable, unique, startId)
        if (index < 0) return
        val current = controller ?: return
        current.setMediaItems(unique.map { it.toMediaItem() }, index, 0L)
        current.prepare()
        current.play()
    }

    fun enqueue(tracks: List<TrackEntity>): Int {
        val playable = tracks.filter { !it.missing }
        if (playable.isEmpty()) return 0
        val current = controller ?: return 0
        if (current.mediaItemCount == 0) {
            val unique = QueueRules.uniqueTracks(playable)
            if (unique.isEmpty()) return 0
            play(unique, unique.first().id)
            return unique.size
        }
        val existingKeys = buildList {
            for (index in 0 until current.mediaItemCount) {
                current.getMediaItemAt(index).queueDedupeKey()?.let(::add)
            }
        }
        val toAdd = QueueRules.unseenAgainstKeys(existingKeys, playable)
        if (toAdd.isEmpty()) return 0
        current.addMediaItems(toAdd.map { it.toMediaItem() })
        return toAdd.size
    }

    fun toggle() {
        val current = controller ?: return
        if (current.isPlaying) current.pause() else current.play()
    }

    fun next() {
        val current = controller ?: return
        if (repeatOneActive(current)) {
            seekManual(current, RepeatOneNavigation.next(current.mediaItemCount, current.currentMediaItemIndex))
            return
        }
        current.seekToNextMediaItem()
    }

    fun previous() {
        val current = controller ?: return
        if (repeatOneActive(current)) {
            seekManual(
                current,
                RepeatOneNavigation.previous(
                    count = current.mediaItemCount,
                    currentIndex = current.currentMediaItemIndex,
                    positionMs = current.currentPosition,
                ),
            )
            return
        }
        if (current.currentPosition > RepeatOneNavigation.PREVIOUS_RESTART_MS) {
            current.seekTo(0)
        } else {
            current.seekToPreviousMediaItem()
        }
    }

    private fun repeatOneActive(player: Player): Boolean =
        PlayMode.fromPlayer(player.shuffleModeEnabled, player.repeatMode) == PlayMode.REPEAT_ONE

    private fun seekManual(player: Player, target: ManualNavigation?) {
        if (target == null) return
        player.seekTo(target.index, target.positionMs)
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun seekToQueue(index: Int) {
        val current = controller ?: return
        if (index !in 0 until current.mediaItemCount) return
        current.seekTo(index, 0L)
        current.play()
    }

    fun removeFromQueue(index: Int) {
        val current = controller ?: return
        if (index !in 0 until current.mediaItemCount) return
        val playWhenReady = current.playWhenReady
        current.removeMediaItem(index)
        if (current.mediaItemCount == 0) {
            current.playWhenReady = false
            current.stop()
            current.clearMediaItems()
        } else {
            current.playWhenReady = playWhenReady
        }
        publish(current, full = true)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val current = controller ?: return
        val count = current.mediaItemCount
        if (fromIndex !in 0 until count || toIndex !in 0 until count || fromIndex == toIndex) return
        current.moveMediaItem(fromIndex, toIndex)
        publish(current, full = true)
    }

    fun cycleMode() {
        val current = controller ?: return
        val next = PlayMode.fromPlayer(current.shuffleModeEnabled, current.repeatMode).next()
        next.applyTo(current)
        publish(current, full = true)
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish(player, full = true)
        }
    }

    private fun publish(player: Player, full: Boolean) {
        val duration = player.duration
        val durationMs = if (duration == C.TIME_UNSET || duration < 0) 0L else duration
        val position = player.currentPosition.let { if (it < 0) 0L else it }
        if (!full) {
            stateFlow.update { it.copy(positionMs = position, durationMs = durationMs, isPlaying = player.isPlaying) }
            return
        }
        val timeline = player.currentTimeline
        val window = Timeline.Window()
        val queue = buildList {
            for (index in 0 until timeline.windowCount) {
                timeline.getWindow(index, window)
                val metadata = window.mediaItem.mediaMetadata
                add(
                    QueueRow(
                        mediaId = window.mediaItem.mediaId,
                        title = metadata.title?.toString().orEmpty(),
                        artist = metadata.artist?.toString().orEmpty(),
                        queueUid = window.mediaItem.queueUid(),
                    ),
                )
            }
        }
        val item = player.currentMediaItem
        stateFlow.value = PlayerUiState(
            connected = true,
            mediaId = item?.mediaId,
            title = item?.mediaMetadata?.title?.toString().orEmpty(),
            artist = item?.mediaMetadata?.artist?.toString().orEmpty(),
            album = item?.mediaMetadata?.albumTitle?.toString().orEmpty(),
            isPlaying = player.isPlaying,
            positionMs = position,
            durationMs = durationMs,
            mode = PlayMode.fromPlayer(player.shuffleModeEnabled, player.repeatMode),
            queue = queue,
            queueIndex = player.currentMediaItemIndex.coerceAtLeast(0),
        )
    }
}
