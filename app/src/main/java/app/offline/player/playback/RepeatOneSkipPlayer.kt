package app.offline.player.playback

import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player

/**
 * Makes notification, lock-screen, and hardware skip controls wrap the queue
 * in Repeat One without changing automatic [Player.REPEAT_MODE_ONE] looping.
 */
class RepeatOneSkipPlayer(player: Player) : ForwardingPlayer(player) {
    override fun hasNextMediaItem(): Boolean =
        if (repeatOneActive()) mediaItemCount > 0 else super.hasNextMediaItem()

    override fun hasPreviousMediaItem(): Boolean =
        if (repeatOneActive()) mediaItemCount > 0 else super.hasPreviousMediaItem()

    override fun getNextMediaItemIndex(): Int {
        if (!repeatOneActive()) return super.getNextMediaItemIndex()
        return RepeatOneNavigation.next(mediaItemCount, currentMediaItemIndex)?.index ?: C.INDEX_UNSET
    }

    override fun getPreviousMediaItemIndex(): Int {
        if (!repeatOneActive()) return super.getPreviousMediaItemIndex()
        if (mediaItemCount <= 0) return C.INDEX_UNSET
        val current = currentMediaItemIndex.coerceIn(0, mediaItemCount - 1)
        return if (mediaItemCount == 1 || current == 0) {
            if (mediaItemCount == 1) 0 else mediaItemCount - 1
        } else {
            current - 1
        }
    }

    override fun seekToNextMediaItem() {
        if (!repeatOneActive()) {
            super.seekToNextMediaItem()
            return
        }
        seekRepeatOne(RepeatOneNavigation.next(mediaItemCount, currentMediaItemIndex))
    }

    override fun seekToNext() {
        if (!repeatOneActive()) {
            super.seekToNext()
            return
        }
        seekRepeatOne(RepeatOneNavigation.next(mediaItemCount, currentMediaItemIndex))
    }

    override fun seekToPreviousMediaItem() {
        if (!repeatOneActive()) {
            super.seekToPreviousMediaItem()
            return
        }
        seekRepeatOne(
            RepeatOneNavigation.previous(
                count = mediaItemCount,
                currentIndex = currentMediaItemIndex,
                positionMs = 0L,
            ),
        )
    }

    override fun seekToPrevious() {
        if (!repeatOneActive()) {
            super.seekToPrevious()
            return
        }
        seekRepeatOne(
            RepeatOneNavigation.previous(
                count = mediaItemCount,
                currentIndex = currentMediaItemIndex,
                positionMs = currentPosition,
                restartThresholdMs = maxSeekToPreviousPosition,
            ),
        )
    }

    override fun getAvailableCommands(): Player.Commands {
        val commands = super.getAvailableCommands()
        if (!repeatOneActive() || mediaItemCount <= 0) return commands
        return commands.buildUpon()
            .add(Player.COMMAND_SEEK_TO_NEXT)
            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            .build()
    }

    override fun isCommandAvailable(command: Int): Boolean {
        if (repeatOneActive() && mediaItemCount > 0 && command in REPEAT_ONE_SKIP_COMMANDS) {
            return true
        }
        return super.isCommandAvailable(command)
    }

    private fun seekRepeatOne(target: ManualNavigation?) {
        if (target == null) return
        seekTo(target.index, target.positionMs)
    }

    private fun repeatOneActive(): Boolean =
        PlayMode.fromPlayer(shuffleModeEnabled, repeatMode) == PlayMode.REPEAT_ONE

    private companion object {
        val REPEAT_ONE_SKIP_COMMANDS = setOf(
            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
        )
    }
}
