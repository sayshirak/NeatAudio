package app.offline.player

import app.offline.player.data.RootEntity
import app.offline.player.data.TrackEntity
import app.offline.player.library.LibraryGroups
import app.offline.player.library.LibrarySearch
import app.offline.player.library.SelectionRules
import app.offline.player.ui.MemoryThemeStore
import app.offline.player.ui.ThemeCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryUiRulesTest {
    @Test
    fun searchMatchesChineseTitleArtistAlbumAndFileNameIgnoringCase() {
        val tracks = listOf(
            track(1, "高级动物", "窦唯", "黑梦", "01-高级动物.flac"),
            track(2, "We Must Go", "未知艺人", "", "401.We Must Go.mp3"),
            track(3, "夜曲", "周杰伦", "十一月的萧邦", "night.ape"),
        )
        assertEquals(listOf(1L), LibraryGroups.songs(tracks, "动物").map { it.id })
        assertEquals(listOf(1L), LibraryGroups.songs(tracks, "窦唯").map { it.id })
        assertEquals(listOf(1L), LibraryGroups.songs(tracks, "黑梦").map { it.id })
        assertEquals(listOf(2L), LibraryGroups.songs(tracks, "we must").map { it.id })
        assertEquals(listOf(2L), LibraryGroups.songs(tracks, "MUST GO").map { it.id })
        assertEquals(listOf(3L), LibraryGroups.songs(tracks, "night.ape").map { it.id })
        assertTrue(LibrarySearch.matches("夜曲", "周杰伦", "十一月的萧邦", "night.ape", "  周杰伦 夜  "))
        assertTrue(LibraryGroups.songs(tracks, "没有这首").isEmpty())
        assertEquals(3, LibraryGroups.songs(tracks, "   ").size)
    }

    @Test
    fun folderRowsAppearAsSoonAsScannedTracksArrive() {
        val roots = listOf(
            RootEntity(id = 1, treeUri = "content://one", displayName = "跑步-花马", addedAt = 1),
            RootEntity(id = 2, treeUri = "content://two", displayName = "强风吹拂", addedAt = 2),
        )
        assertTrue(LibraryGroups.folders(emptyList(), roots, "").isEmpty())

        val afterFirst = listOf(track(1, "花马", "未知艺人", "", "a.mp3", rootId = 1, path = "花马.mp3"))
        val firstRows = LibraryGroups.folders(afterFirst, roots, "")
        assertEquals(listOf("跑步-花马"), firstRows.map { it.title })
        assertEquals(1, firstRows.single().count)

        val afterSecond = afterFirst + track(2, "吹拂", "未知艺人", "", "b.flac", rootId = 2, path = "碟/b.flac")
        val secondRows = LibraryGroups.folders(afterSecond, roots, "")
        assertEquals(listOf("强风吹拂 / 碟", "跑步-花马"), secondRows.map { it.title })
        assertEquals(1, secondRows.first { it.title == "跑步-花马" }.count)
    }

    @Test
    fun multiSelectToggleSelectAllAndDeselectAll() {
        val visible = listOf(1L, 2L, 3L)
        var state = SelectionRules.enter(2L)
        assertTrue(state.active)
        assertEquals(setOf(2L), state.ids)
        assertEquals(1, state.count)

        state = SelectionRules.toggle(state, 1L)
        assertEquals(setOf(1L, 2L), state.ids)
        state = SelectionRules.toggle(state, 2L)
        assertEquals(setOf(1L), state.ids)

        state = SelectionRules.selectAll(visible)
        assertTrue(SelectionRules.allSelected(visible, state.ids))
        assertEquals(3, state.count)
        assertEquals(listOf(1L, 2L, 3L), SelectionRules.ordered(visible, state.ids))

        state = SelectionRules.deselectAll(state)
        assertTrue(state.active)
        assertEquals(0, state.count)
        assertFalse(SelectionRules.allSelected(visible, state.ids))

        state = SelectionRules.prune(SelectionRules.selectAll(visible), setOf(2L, 9L))
        assertEquals(setOf(2L), state.ids)

        state = SelectionRules.exit()
        assertFalse(state.active)
        assertTrue(state.ids.isEmpty())
    }

    @Test
    fun themeCatalogHasTenChoicesAndPersistsTheSelection() {
        assertEquals(10, ThemeCatalog.all.size)
        assertEquals(
            listOf(
                "经典网易红白",
                "QQ 清新绿白",
                "Spotify 深邃黑绿",
                "纯净极简白",
                "暗夜网易黑红",
                "深海午夜蓝",
                "石墨雅灰",
                "莫兰迪雾蓝",
                "森林墨绿",
                "优雅暮紫",
            ),
            ThemeCatalog.all.map { it.name },
        )
        assertEquals("netease-light", ThemeCatalog.DEFAULT_ID)
        assertFalse(ThemeCatalog.spec(null).dark)

        val store = MemoryThemeStore()
        assertEquals("netease-light", store.read())
        store.write("spotify-dark")
        assertEquals("spotify-dark", store.read())
        store.write("missing-theme")
        assertEquals("netease-light", store.read())
        store.write("qq-light")
        assertEquals("qq-light", MemoryThemeStore(store.read()).read())
    }

    private fun track(
        id: Long,
        title: String,
        artist: String,
        album: String,
        fileName: String,
        rootId: Long = 1,
        path: String = fileName,
    ) = TrackEntity(
        id = id,
        lookupKey = "k$id",
        rootId = rootId,
        sourceUri = "content://music/$fileName",
        relativePath = path,
        fileName = fileName,
        title = title,
        artist = artist,
        album = album,
        albumArtist = artist,
        trackNumber = id.toInt(),
        year = "",
        genre = "",
        durationMs = 1_000,
        codec = "MP3",
        sampleRate = 44_100,
        bitrate = 320_000,
        channels = 2,
        bits = 16,
        cueStartMs = null,
        cueEndMs = null,
        missing = false,
        hidden = false,
        artistKey = artist.lowercase(),
        albumKey = album.lowercase(),
        modifiedAt = 0,
    )
}
