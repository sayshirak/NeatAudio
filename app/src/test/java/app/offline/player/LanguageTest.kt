package app.offline.player

import app.offline.player.i18n.AppLanguage
import app.offline.player.i18n.AppStrings
import app.offline.player.i18n.MemoryLanguageStore
import app.offline.player.ui.ThemeCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LanguageTest {
    @Test
    fun languagePreferenceDefaultsToChineseAndPersistsEnglish() {
        val store = MemoryLanguageStore()
        assertEquals(AppLanguage.ZH, store.read())

        store.write(AppLanguage.EN)
        assertEquals(AppLanguage.EN, store.read())
        assertEquals(AppLanguage.EN, MemoryLanguageStore(store.read().storageKey).read())

        store.write(AppLanguage.ZH)
        assertEquals(AppLanguage.ZH, store.read())
    }

    @Test
    fun unknownOrMissingLanguageFallsBackToChinese() {
        assertEquals(AppLanguage.ZH, AppLanguage.fromStored(null))
        assertEquals(AppLanguage.ZH, AppLanguage.fromStored(""))
        assertEquals(AppLanguage.ZH, AppLanguage.fromStored("fr"))
        assertEquals(AppLanguage.ZH, AppLanguage.fromStored("zh-CN"))
        assertEquals(AppLanguage.EN, AppLanguage.fromStored("en"))
        assertEquals(AppLanguage.ZH, MemoryLanguageStore("nope").read())
        assertEquals(AppLanguage.EN, MemoryLanguageStore("en").read())
    }

    @Test
    fun everyLocalizedKeyHasNonBlankChineseAndEnglishText() {
        val chinese = AppStrings.table(AppLanguage.ZH)
        val english = AppStrings.table(AppLanguage.EN)
        assertEquals(chinese.keys, english.keys)
        assertTrue(chinese.isNotEmpty())

        val cjk = Regex("""[\u4e00-\u9fff]""")
        chinese.forEach { (key, value) ->
            assertTrue("$key Chinese text is blank", value.isNotBlank())
            val englishValue = english.getValue(key)
            assertTrue("$key English text is blank", englishValue.isNotBlank())
            if (key != "simplified_chinese") {
                assertFalse("$key English text still contains Chinese: $englishValue", cjk.containsMatchIn(englishValue))
            }
        }

        ThemeCatalog.all.forEach { theme ->
            assertTrue(chinese.getValue("theme_${theme.id}").isNotBlank())
            assertTrue(english.getValue("theme_${theme.id}").isNotBlank())
        }
        app.offline.player.ui.FallbackCoverCatalog.all.forEach { style ->
            assertTrue(chinese.getValue("fallback_cover_${style.id}").isNotBlank())
            assertTrue(english.getValue("fallback_cover_${style.id}").isNotBlank())
        }

        assertEquals("净听", AppStrings.of(AppLanguage.ZH).appName)
        assertEquals("NeatAudio", AppStrings.of(AppLanguage.EN).appName)
        assertEquals("全部歌曲", AppStrings.of(AppLanguage.ZH).tabSongs)
        assertEquals("All Songs", AppStrings.of(AppLanguage.EN).tabSongs)
        assertEquals("从队列中移除", AppStrings.of(AppLanguage.ZH).removeFromQueue)
        assertEquals("Remove from queue", AppStrings.of(AppLanguage.EN).removeFromQueue)
        assertEquals("拖动以调整播放顺序", AppStrings.of(AppLanguage.ZH).reorderQueue)
        assertEquals("Drag to reorder", AppStrings.of(AppLanguage.EN).reorderQueue)
        assertEquals("播放队列", AppStrings.of(AppLanguage.ZH).queue)
        assertEquals("Queue", AppStrings.of(AppLanguage.EN).queue)
        assertEquals("播放队列 (3)", AppStrings.of(AppLanguage.ZH).queueWithCount(3))
        assertEquals("Queue (3)", AppStrings.of(AppLanguage.EN).queueWithCount(3))
        assertEquals("未知艺人", AppStrings.of(AppLanguage.ZH).unknownArtist)
        assertEquals("Unknown Artist", AppStrings.of(AppLanguage.EN).unknownArtist)
        assertEquals("未知专辑", AppStrings.of(AppLanguage.ZH).unknownAlbum)
        assertEquals("Unknown Album", AppStrings.of(AppLanguage.EN).unknownAlbum)
        assertEquals("已授权，重启后仍然有效", AppStrings.of(AppLanguage.ZH).authorizedStatus)
        assertEquals("Authorized · persists across reboots", AppStrings.of(AppLanguage.EN).authorizedStatus)
        assertTrue(AppStrings.of(AppLanguage.ZH).batteryIntro().contains("净听"))
        assertTrue(AppStrings.of(AppLanguage.EN).batteryIntro().contains("NeatAudio"))
        assertEquals("曲目 2", AppStrings.of(AppLanguage.ZH).displayTitle("曲目 2"))
        assertEquals("Track 2", AppStrings.of(AppLanguage.EN).displayTitle("曲目 2"))
        app.offline.player.dsp.EqCatalog.builtIn.forEach { preset ->
            assertTrue(chinese.getValue("preset_${preset.id}").isNotBlank())
            assertTrue(english.getValue("preset_${preset.id}").isNotBlank())
        }
        app.offline.player.dsp.ReverbCatalog.all.forEach { environment ->
            assertTrue(chinese.getValue("env_${environment.id}").isNotBlank())
            assertTrue(english.getValue("env_${environment.id}").isNotBlank())
            assertTrue(chinese.getValue("env_${environment.id}_hint").isNotBlank())
            assertTrue(english.getValue("env_${environment.id}_hint").isNotBlank())
        }
        assertEquals(20, app.offline.player.dsp.EqCatalog.builtIn.size)
        assertEquals(15, app.offline.player.dsp.ReverbCatalog.all.size)
    }

    @Test
    fun launcherLabelsAreLocalizedInAndroidResources() {
        assertEquals("NeatAudio", stringValue("values", "app_name"))
        assertEquals("Now playing", stringValue("values", "playback_channel"))
        assertEquals("净听", stringValue("values-zh", "app_name"))
        assertEquals("正在播放", stringValue("values-zh", "playback_channel"))
        assertEquals("净听", stringValue("values-zh-rCN", "app_name"))
        assertEquals("正在播放", stringValue("values-zh-rCN", "playback_channel"))
    }

    private fun stringValue(folder: String, name: String): String {
        val file = stringsFile(folder)
        val match = Regex("""<string name="$name">([^<]*)</string>""").find(file.readText())
        return match?.groupValues?.get(1) ?: error("Missing $name in ${file.path}")
    }

    private fun stringsFile(folder: String): File {
        val candidates = listOf(
            File("src/main/res/$folder/strings.xml"),
            File("app/src/main/res/$folder/strings.xml"),
        )
        return candidates.firstOrNull { it.isFile } ?: error("Missing strings.xml for $folder")
    }
}
