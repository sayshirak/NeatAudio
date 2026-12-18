package app.offline.player.playback

import androidx.media3.common.Player

enum class PlayMode {
    SEQUENTIAL,
    REPEAT_ALL,
    REPEAT_ONE,
    SHUFFLE,
    ;

    fun next(): PlayMode = entries[(ordinal + 1) % entries.size]

    fun applyTo(player: Player) {
        when (this) {
            SEQUENTIAL -> {
                player.shuffleModeEnabled = false
                player.repeatMode = Player.REPEAT_MODE_OFF
            }
            REPEAT_ALL -> {
                player.shuffleModeEnabled = false
                player.repeatMode = Player.REPEAT_MODE_ALL
            }
            REPEAT_ONE -> {
                player.shuffleModeEnabled = false
                player.repeatMode = Player.REPEAT_MODE_ONE
            }
            SHUFFLE -> {
                player.repeatMode = Player.REPEAT_MODE_ALL
                player.shuffleModeEnabled = true
            }
        }
    }

    companion object {
        fun fromPlayer(shuffle: Boolean, repeatMode: Int): PlayMode = when {
            shuffle -> SHUFFLE
            repeatMode == Player.REPEAT_MODE_ONE -> REPEAT_ONE
            repeatMode == Player.REPEAT_MODE_ALL -> REPEAT_ALL
            else -> SEQUENTIAL
        }
    }
}
