package app.offline.player

import app.offline.player.i18n.AppLanguage
import app.offline.player.i18n.AppStrings
import app.offline.player.ui.FallbackCoverCatalog
import app.offline.player.ui.FallbackCoverStyle
import app.offline.player.ui.MemoryFallbackCoverStore
import app.offline.player.ui.fallbackCoverGlyph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FallbackCoverTest {
    @Test
    fun fallbackCoverDefaultsToSpinningVinyl() {
        assertEquals("vinyl", FallbackCoverCatalog.DEFAULT_ID)
        assertEquals(FallbackCoverStyle.VINYL, FallbackCoverCatalog.resolve(null))
        assertEquals(FallbackCoverStyle.VINYL, FallbackCoverCatalog.resolve(""))
        assertEquals(FallbackCoverStyle.VINYL, FallbackCoverCatalog.resolve("missing"))
        assertEquals("vinyl", MemoryFallbackCoverStore().read())
        assertEquals("vinyl", MemoryFallbackCoverStore(null).read())
        assertEquals("vinyl", MemoryFallbackCoverStore("unknown").read())
    }

    @Test
    fun fallbackCoverPreferencePersistsAndRestoresTheSelection() {
        val store = MemoryFallbackCoverStore()
        assertEquals("vinyl", store.read())

        store.write("soundwave")
        assertEquals("soundwave", store.read())
        assertEquals("soundwave", MemoryFallbackCoverStore(store.read()).read())

        store.write("gradient")
        assertEquals("gradient", store.read())
        assertEquals(FallbackCoverStyle.GRADIENT, FallbackCoverCatalog.resolve(store.read()))

        store.write("vinyl")
        assertEquals("vinyl", store.read())

        store.write("not-a-style")
        assertEquals("vinyl", store.read())
        assertEquals(FallbackCoverStyle.VINYL, FallbackCoverCatalog.resolve(store.read()))
    }

    @Test
    fun fallbackCoverCatalogListsTheThreeSwitchableStyles() {
        assertEquals(
            listOf("vinyl", "soundwave", "gradient"),
            FallbackCoverCatalog.all.map { it.id },
        )
        assertEquals(FallbackCoverStyle.SOUNDWAVE, FallbackCoverCatalog.resolve("soundwave"))
        assertEquals(FallbackCoverStyle.GRADIENT, FallbackCoverCatalog.resolve("gradient"))
        assertEquals("vinyl", FallbackCoverCatalog.resolveId("VINYL"))
    }

    @Test
    fun fallbackCoverGlyphUsesTheTrackInitialOrANote() {
        assertEquals("1", fallbackCoverGlyph("12"))
        assertEquals("P", fallbackCoverGlyph("Pops Hoedown"))
        assertEquals("夜", fallbackCoverGlyph("夜曲"))
        assertEquals("♪", fallbackCoverGlyph(""))
        assertEquals("♪", fallbackCoverGlyph("   "))
    }

    @Test
    fun fallbackCoverSettingIsLocalizedInChineseAndEnglish() {
        val chinese = AppStrings.of(AppLanguage.ZH)
        val english = AppStrings.of(AppLanguage.EN)
        assertEquals("无封面动效", chinese.sectionFallbackCover)
        assertEquals("Fallback Cover", english.sectionFallbackCover)
        assertEquals("旋转黑胶唱片", chinese.fallbackCoverName("vinyl"))
        assertEquals("Spinning Vinyl", english.fallbackCoverName("vinyl"))
        assertEquals("极简声波律动", chinese.fallbackCoverName("soundwave"))
        assertEquals("Minimalist Soundwave", english.fallbackCoverName("soundwave"))
        assertEquals("流动渐变光晕", chinese.fallbackCoverName("gradient"))
        assertEquals("Flowing Gradient Glow", english.fallbackCoverName("gradient"))
        FallbackCoverCatalog.all.forEach { style ->
            assertTrue(chinese.fallbackCoverName(style.id).isNotBlank())
            assertTrue(english.fallbackCoverName(style.id).isNotBlank())
        }
    }
}
