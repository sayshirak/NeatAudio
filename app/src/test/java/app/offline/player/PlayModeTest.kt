package app.offline.player

import androidx.media3.common.Player
import app.offline.player.i18n.AppLanguage
import app.offline.player.i18n.AppStrings
import app.offline.player.playback.PlayMode
import app.offline.player.playback.PlayerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayModeTest {
    @Test
    fun onlyThreeModesExistAndTheDefaultIsRepeatAll() {
        assertEquals(
            listOf(PlayMode.REPEAT_ALL, PlayMode.REPEAT_ONE, PlayMode.SHUFFLE),
            PlayMode.entries,
        )
        assertEquals(PlayMode.REPEAT_ALL, PlayMode.DEFAULT)
        assertEquals(PlayMode.REPEAT_ALL, PlayerUiState().mode)
        assertFalse(PlayMode.entries.any { it.name == "SEQUENTIAL" })
    }

    @Test
    fun cyclingWalksRepeatAllThenRepeatOneThenShuffle() {
        assertEquals(PlayMode.REPEAT_ONE, PlayMode.REPEAT_ALL.next())
        assertEquals(PlayMode.SHUFFLE, PlayMode.REPEAT_ONE.next())
        assertEquals(PlayMode.REPEAT_ALL, PlayMode.SHUFFLE.next())
    }

    @Test
    fun legacySequentialAndUnknownSavedValuesFallBackToRepeatAll() {
        assertEquals(PlayMode.REPEAT_ALL, PlayMode.fromStored("SEQUENTIAL"))
        assertEquals(PlayMode.REPEAT_ALL, PlayMode.fromStored(null))
        assertEquals(PlayMode.REPEAT_ALL, PlayMode.fromStored(""))
        assertEquals(PlayMode.REPEAT_ALL, PlayMode.fromStored("IN_ORDER"))
        assertEquals(PlayMode.REPEAT_ONE, PlayMode.fromStored("REPEAT_ONE"))
        assertEquals(PlayMode.SHUFFLE, PlayMode.fromStored("SHUFFLE"))
        assertEquals(PlayMode.REPEAT_ALL, PlayMode.fromStored("REPEAT_ALL"))
    }

    @Test
    fun media3FlagsMatchTheThreeModesAndShuffleDoesNotFallIntoARemovedMode() {
        assertEquals(Player.REPEAT_MODE_ALL, PlayMode.REPEAT_ALL.media3RepeatMode())
        assertFalse(PlayMode.REPEAT_ALL.shuffleEnabled())
        assertEquals(Player.REPEAT_MODE_ONE, PlayMode.REPEAT_ONE.media3RepeatMode())
        assertFalse(PlayMode.REPEAT_ONE.shuffleEnabled())
        assertEquals(Player.REPEAT_MODE_ALL, PlayMode.SHUFFLE.media3RepeatMode())
        assertTrue(PlayMode.SHUFFLE.shuffleEnabled())

        assertEquals(PlayMode.SHUFFLE, PlayMode.fromPlayer(shuffle = true, repeatMode = Player.REPEAT_MODE_ALL))
        assertEquals(PlayMode.SHUFFLE, PlayMode.fromPlayer(shuffle = true, repeatMode = Player.REPEAT_MODE_OFF))
        assertEquals(PlayMode.REPEAT_ONE, PlayMode.fromPlayer(shuffle = false, repeatMode = Player.REPEAT_MODE_ONE))
        assertEquals(PlayMode.REPEAT_ALL, PlayMode.fromPlayer(shuffle = false, repeatMode = Player.REPEAT_MODE_ALL))
        assertEquals(PlayMode.REPEAT_ALL, PlayMode.fromPlayer(shuffle = false, repeatMode = Player.REPEAT_MODE_OFF))
    }

    @Test
    fun sequentialLabelsAreRemovedFromChineseAndEnglishCopy() {
        val chinese = AppStrings.table(AppLanguage.ZH)
        val english = AppStrings.table(AppLanguage.EN)
        assertFalse(chinese.containsKey("mode_sequential"))
        assertFalse(english.containsKey("mode_sequential"))
        assertEquals("列表循环", AppStrings.of(AppLanguage.ZH).modeRepeatAll)
        assertEquals("单曲循环", AppStrings.of(AppLanguage.ZH).modeRepeatOne)
        assertEquals("随机播放", AppStrings.of(AppLanguage.ZH).modeShuffle)
        assertEquals("Repeat all", AppStrings.of(AppLanguage.EN).modeRepeatAll)
        assertEquals("Repeat one", AppStrings.of(AppLanguage.EN).modeRepeatOne)
        assertEquals("Shuffle", AppStrings.of(AppLanguage.EN).modeShuffle)
        assertFalse(chinese.values.any { it == "顺序播放" })
        assertFalse(english.values.any { it.equals("In order", ignoreCase = true) })
    }
}
