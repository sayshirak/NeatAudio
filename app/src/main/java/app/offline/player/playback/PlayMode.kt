package app.offline.player.playback

import androidx.media3.common.Player

enum class PlayMode {
    REPEAT_ALL,
    REPEAT_ONE,
    SHUFFLE,
    ;

    fun next(): PlayMode = entries[(ordinal + 1) % entries.size]

    fun shuffleEnabled(): Boolean = this == SHUFFLE

    fun media3RepeatMode(): Int = when (this) {
        REPEAT_ONE -> Player.REPEAT_MODE_ONE
        REPEAT_ALL, SHUFFLE -> Player.REPEAT_MODE_ALL
    }

    fun applyTo(player: Player) {
        player.shuffleModeEnabled = false
        player.repeatMode = media3RepeatMode()
        if (this == SHUFFLE) {
            player.shuffleModeEnabled = true
        }
    }

    companion object {
        val DEFAULT: PlayMode = REPEAT_ALL

        fun fromPlayer(shuffle: Boolean, repeatMode: Int): PlayMode = when {
            shuffle -> SHUFFLE
            repeatMode == Player.REPEAT_MODE_ONE -> REPEAT_ONE
            else -> REPEAT_ALL
        }

        fun fromStored(value: String?): PlayMode = when (value) {
            REPEAT_ONE.name -> REPEAT_ONE
            SHUFFLE.name -> SHUFFLE
            REPEAT_ALL.name -> REPEAT_ALL
            else -> DEFAULT
        }
    }
}
