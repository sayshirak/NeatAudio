package app.offline.player.ui

import android.app.Application
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.offline.player.PlayerApp
import app.offline.player.data.PlaylistEntity
import app.offline.player.data.PlaylistRow
import app.offline.player.data.RootEntity
import app.offline.player.data.TrackEntity
import app.offline.player.data.ScanIssue
import app.offline.player.dsp.AudioEffectsState
import app.offline.player.dsp.CustomEqPreset
import app.offline.player.dsp.EqCatalog
import app.offline.player.i18n.AppLanguage
import app.offline.player.i18n.AppStrings
import app.offline.player.library.AlbumGroup
import app.offline.player.library.ArtistGroup
import app.offline.player.library.FolderGroup
import app.offline.player.library.LibraryGroups
import app.offline.player.library.PlaylistNameException
import app.offline.player.library.PlaylistRules
import app.offline.player.library.SelectionRules
import app.offline.player.library.SelectionState
import app.offline.player.playback.PlayerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LibraryTab {
    Songs,
    Artists,
    Albums,
    Folders,
    Playlists,
}

sealed interface Page {
    data object Library : Page
    data object Search : Page
    data class Artist(val key: String, val name: String) : Page
    data class Album(val key: String, val title: String) : Page
    data class Folder(val key: String, val title: String) : Page
    data class Playlist(val id: Long) : Page
    data object Settings : Page
    data object NowPlaying : Page
    data object Equalizer : Page
    data object EqPresets : Page
    data object Environment : Page
}

sealed interface Prompt {
    data object CreatePlaylist : Prompt
    data class RenamePlaylist(val id: Long, val name: String) : Prompt
    data class DeletePlaylist(val id: Long, val name: String) : Prompt
    data class AddToPlaylist(val trackIds: List<Long>, val title: String) : Prompt
    data class RemoveRoot(val id: Long, val name: String) : Prompt
    data class RemoveTrack(val id: Long, val title: String) : Prompt
}

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val graph = (app as PlayerApp).graph
    private val repository = graph.repository
    private val playback = graph.playback
    private val themeStore = graph.theme
    private val fallbackCoverStore = graph.fallbackCover

    private val queryFlow = MutableStateFlow("")
    private val tabFlow = MutableStateFlow(LibraryTab.Songs)
    private val pages = MutableStateFlow(listOf<Page>(Page.Library))
    private val promptFlow = MutableStateFlow<Prompt?>(null)
    private val scanningFlow = MutableStateFlow(false)
    private val messagesFlow = MutableSharedFlow<String>(extraBufferCapacity = 8)
    private val artFlow = MutableStateFlow<ImageBitmap?>(null)
    private val selectionFlow = MutableStateFlow(SelectionState())
    private val themeFlow = MutableStateFlow(themeStore.read())
    private val fallbackCoverFlow = MutableStateFlow(fallbackCoverStore.read())
    private val languageFlow = MutableStateFlow(graph.language.read())
    private val effectsFlow = MutableStateFlow(graph.effects.state())

    val query: StateFlow<String> = queryFlow
    val tab: StateFlow<LibraryTab> = tabFlow
    val page: StateFlow<Page> = pages.map { it.last() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Page.Library)
    val prompt: StateFlow<Prompt?> = promptFlow
    val scanning: StateFlow<Boolean> = scanningFlow
    val messages = messagesFlow.asSharedFlow()
    val artwork: StateFlow<ImageBitmap?> = artFlow
    val player: StateFlow<PlayerUiState> = playback.state
    val selection: StateFlow<SelectionState> = selectionFlow
    val themeId: StateFlow<String> = themeFlow
    val fallbackCoverStyle: StateFlow<String> = fallbackCoverFlow
    val language: StateFlow<AppLanguage> = languageFlow
    val effects: StateFlow<AudioEffectsState> = effectsFlow

    val tracks = repository.observeTracks()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val roots = repository.observeRoots()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val playlists = repository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val visibleSongs: StateFlow<List<TrackEntity>> = combine(tracks, queryFlow) { library, query ->
        LibraryGroups.songs(library, query)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val artistRows: StateFlow<List<ArtistGroup>> = combine(tracks, queryFlow) { library, query ->
        LibraryGroups.artists(library, query)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val albumRows: StateFlow<List<AlbumGroup>> = combine(tracks, queryFlow) { library, query ->
        LibraryGroups.albums(library, query)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folderRows: StateFlow<List<FolderGroup>> = combine(tracks, roots, queryFlow, languageFlow) { library, folderRoots, query, language ->
        LibraryGroups.folders(library, folderRoots, query, AppStrings.of(language).folderFallback)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val playlistRows: StateFlow<List<PlaylistRow>> = pages
        .flatMapLatest { stack ->
            val id = (stack.lastOrNull() as? Page.Playlist)?.id
            if (id == null) flowOf(emptyList()) else repository.observePlaylistRows(id)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val openPlaylist: StateFlow<PlaylistEntity?> = pages
        .flatMapLatest { stack ->
            val id = (stack.lastOrNull() as? Page.Playlist)?.id
            if (id == null) flowOf(null) else repository.observePlaylist(id)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val currentTrack: StateFlow<TrackEntity?> = combine(tracks, playback.state) { library, state ->
        val id = state.mediaId?.toLongOrNull() ?: return@combine null
        library.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        playback.connect()
        viewModelScope.launch {
            playback.state.collect { state ->
                if (state.mediaId == null) artFlow.value = null
            }
        }
        viewModelScope.launch {
            currentTrack.collect { track ->
                artFlow.value = track?.let { loadArt(it) }
            }
        }
        viewModelScope.launch {
            scanningFlow.value = true
            val warning = runCatching { repository.rescanAll() }.getOrNull()
            scanningFlow.value = false
            if (warning != null) messagesFlow.emit(text().scanIssue(warning.second, warning.first))
        }
    }

    fun setQuery(value: String) {
        queryFlow.value = value
    }

    fun setTab(tab: LibraryTab) {
        tabFlow.value = tab
        exitSelection()
    }

    fun open(page: Page) {
        pages.update { it + page }
        exitSelection()
        if (page is Page.Search) queryFlow.value = ""
    }

    fun back() {
        if (selectionFlow.value.active) {
            exitSelection()
            return
        }
        val leaving = pages.value.lastOrNull()
        pages.update { stack -> if (stack.size > 1) stack.dropLast(1) else stack }
        if (leaving is Page.Search) queryFlow.value = ""
        exitSelection()
    }

    fun showPrompt(prompt: Prompt) {
        promptFlow.value = prompt
    }

    fun dismissPrompt() {
        promptFlow.value = null
    }

    fun setTheme(id: String) {
        val resolved = ThemeCatalog.resolve(id)
        themeStore.write(resolved)
        themeFlow.value = resolved
    }

    fun setFallbackCoverStyle(id: String) {
        val resolved = FallbackCoverCatalog.resolveId(id)
        fallbackCoverStore.write(resolved)
        fallbackCoverFlow.value = resolved
    }

    fun setEqEnabled(enabled: Boolean) {
        publishEffects(graph.effects.update { it.copy(eqEnabled = enabled) })
    }

    fun setEqBand(index: Int, gainDb: Float) {
        if (index !in 0 until EqCatalog.BAND_COUNT) return
        publishEffects(
            graph.effects.update { state ->
                val gains = state.gains.toMutableList()
                gains[index] = EqCatalog.clampGain(gainDb)
                state.copy(gains = gains, presetId = EqCatalog.matchingPresetId(gains, state.customPresets))
            },
        )
    }

    fun applyEqPreset(id: String) {
        publishEffects(
            graph.effects.update { state ->
                val builtIn = EqCatalog.builtIn(id)
                val custom = state.customPresets.firstOrNull { it.id == id }
                val gains = builtIn?.gains ?: custom?.gains ?: return@update state
                state.copy(gains = EqCatalog.clampGains(gains), presetId = id, eqEnabled = true)
            },
        )
    }

    fun saveCustomPreset(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            say(text().presetNameEmpty)
            return false
        }
        publishEffects(
            graph.effects.update { state ->
                val preset = CustomEqPreset(
                    id = "custom-${System.currentTimeMillis()}",
                    name = trimmed.take(40),
                    gains = EqCatalog.clampGains(state.gains),
                )
                state.copy(customPresets = state.customPresets + preset, presetId = preset.id)
            },
        )
        return true
    }

    fun deleteCustomPreset(id: String) {
        publishEffects(
            graph.effects.update { state ->
                val remaining = state.customPresets.filterNot { it.id == id }
                val presetId = if (state.presetId == id) EqCatalog.matchingPresetId(state.gains, remaining) else state.presetId
                state.copy(customPresets = remaining, presetId = presetId)
            },
        )
    }

    fun resetEqualizer() {
        publishEffects(
            graph.effects.update { state ->
                state.copy(gains = List(EqCatalog.BAND_COUNT) { 0f }, presetId = EqCatalog.FLAT_ID)
            },
        )
    }

    fun setEnvironment(id: String) {
        publishEffects(graph.effects.update { it.copy(environmentId = id) })
    }

    fun setReverbIntensity(intensity: Float) {
        publishEffects(graph.effects.update { it.copy(reverbIntensity = intensity.coerceIn(0f, 1f)) })
    }

    private fun publishEffects(state: AudioEffectsState) {
        effectsFlow.value = state
    }

    fun setLanguage(language: AppLanguage) {
        if (languageFlow.value == language) return
        graph.language.write(language)
        languageFlow.value = language
        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
            androidx.core.os.LocaleListCompat.forLanguageTags(language.localeTag),
        )
    }

    fun enterSelection(id: Long? = null) {
        selectionFlow.value = SelectionRules.enter(id)
    }

    fun toggleSelection(id: Long) {
        selectionFlow.update { SelectionRules.toggle(it, id) }
    }

    fun selectAll(ids: List<Long>) {
        selectionFlow.value = SelectionRules.selectAll(ids)
    }

    fun deselectAll() {
        selectionFlow.update { SelectionRules.deselectAll(it) }
    }

    fun exitSelection() {
        selectionFlow.value = SelectionRules.exit()
    }

    fun tracksFor(page: Page): List<TrackEntity> {
        val kind = when (page) {
            is Page.Artist -> "artist"
            is Page.Album -> "album"
            is Page.Folder -> "folder"
            else -> "all"
        }
        val key = when (page) {
            is Page.Artist -> page.key
            is Page.Album -> page.key
            is Page.Folder -> page.key
            else -> ""
        }
        return LibraryGroups.tracksFor(kind, key, tracks.value, "")
    }

    fun play(track: TrackEntity, queue: List<TrackEntity>) {
        if (track.missing) {
            say(text().fileMissing)
            return
        }
        playback.play(queue, track.id)
        open(Page.NowPlaying)
    }

    fun playPlaylist(rows: List<PlaylistRow>, start: TrackEntity) {
        play(start, rows.map { it.track })
    }

    fun playSelected(queue: List<TrackEntity>, selectedIds: Set<Long>, idOf: (TrackEntity) -> Long = { it.id }) {
        val chosen = queue.filter { idOf(it) in selectedIds && !it.missing }
        if (chosen.isEmpty()) {
            say(text().nothingToPlay)
            return
        }
        playback.play(chosen, chosen.first().id)
        exitSelection()
        open(Page.NowPlaying)
    }

    fun playPlaylistSelection(rows: List<PlaylistRow>, entryIds: Set<Long>) {
        val chosen = rows.filter { it.entryId in entryIds }.map { it.track }.filter { !it.missing }
        if (chosen.isEmpty()) {
            say(text().nothingToPlay)
            return
        }
        playback.play(chosen, chosen.first().id)
        exitSelection()
        open(Page.NowPlaying)
    }

    fun enqueuePlaylistSelection(rows: List<PlaylistRow>, entryIds: Set<Long>) {
        val chosen = rows.filter { it.entryId in entryIds }.map { it.track }
        enqueueSelected(chosen, chosen.map { it.id }.toSet())
    }

    fun enqueueSelected(queue: List<TrackEntity>, selectedIds: Set<Long>, idOf: (TrackEntity) -> Long = { it.id }) {
        val chosen = queue.filter { idOf(it) in selectedIds && !it.missing }
        val added = playback.enqueue(chosen)
        val copy = text()
        viewModelScope.launch {
            messagesFlow.emit(if (added == 0) copy.nothingToQueue else copy.addedToQueue(added))
        }
        if (added > 0) exitSelection()
    }

    fun toggle() = playback.toggle()
    fun next() = playback.next()
    fun previous() = playback.previous()
    fun seekTo(positionMs: Long) = playback.seekTo(positionMs)
    fun seekQueue(index: Int) = playback.seekToQueue(index)
    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = playback.moveQueueItem(fromIndex, toIndex)
    fun cycleMode() = playback.cycleMode()

    fun addFolder(uri: Uri) {
        viewModelScope.launch {
            scanningFlow.value = true
            val copy = text()
            val name = runCatching { repository.displayName(uri) }.getOrDefault("").ifBlank { copy.folderFallback }
            val result = runCatching { repository.addRoot(uri, name) }
            scanningFlow.value = false
            result.onSuccess { (_, warning) ->
                messagesFlow.emit(warning?.let { copy.scanIssue(it, name) } ?: copy.addedFolder(name))
            }.onFailure {
                messagesFlow.emit(copy.cannotAddFolder)
            }
        }
    }

    fun rescanRoot(root: RootEntity) {
        viewModelScope.launch {
            scanningFlow.value = true
            val copy = text()
            val warning = runCatching { repository.rescan(root.id) }.getOrNull()
            scanningFlow.value = false
            val name = root.displayName.ifBlank { copy.folderFallback }
            messagesFlow.emit(warning?.let { copy.scanIssue(it, name) } ?: copy.rescanned(name))
        }
    }

    fun rescanTrack(track: TrackEntity) {
        val root = roots.value.firstOrNull { it.id == track.rootId } ?: return
        rescanRoot(root)
    }

    fun confirmRemoveRoot() {
        val prompt = promptFlow.value as? Prompt.RemoveRoot ?: return
        promptFlow.value = null
        viewModelScope.launch {
            repository.removeRoot(prompt.id)
            messagesFlow.emit(text().removedNamed(prompt.name))
        }
    }

    fun confirmRemoveTrack() {
        val prompt = promptFlow.value as? Prompt.RemoveTrack ?: return
        promptFlow.value = null
        viewModelScope.launch { repository.deleteTrack(prompt.id) }
    }

    fun deleteMissing() {
        viewModelScope.launch {
            repository.deleteMissing()
            messagesFlow.emit(text().removedMissing)
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            runCatching { repository.createPlaylist(name) }
                .onSuccess { id ->
                    promptFlow.value = null
                    open(Page.Playlist(id))
                }
                .onFailure { messagesFlow.emit(playlistFailure(it, creating = true)) }
        }
    }

    fun renamePlaylist(name: String) {
        val prompt = promptFlow.value as? Prompt.RenamePlaylist ?: return
        viewModelScope.launch {
            runCatching { repository.renamePlaylist(prompt.id, name) }
                .onSuccess { promptFlow.value = null }
                .onFailure { messagesFlow.emit(playlistFailure(it, creating = false)) }
        }
    }

    fun confirmDeletePlaylist() {
        val prompt = promptFlow.value as? Prompt.DeletePlaylist ?: return
        promptFlow.value = null
        viewModelScope.launch {
            repository.deletePlaylist(prompt.id)
            back()
        }
    }

    fun addCurrentPromptToPlaylist(playlistId: Long) {
        val prompt = promptFlow.value as? Prompt.AddToPlaylist ?: return
        promptFlow.value = null
        viewModelScope.launch {
            repository.addTracksToPlaylist(playlistId, prompt.trackIds)
            messagesFlow.emit(text().addedToPlaylist(prompt.trackIds.size))
            exitSelection()
        }
    }

    fun createPlaylistAndAdd(name: String) {
        val prompt = promptFlow.value as? Prompt.AddToPlaylist ?: return
        viewModelScope.launch {
            runCatching { repository.createPlaylist(name) }
                .onSuccess { id ->
                    repository.addTracksToPlaylist(id, prompt.trackIds)
                    promptFlow.value = null
                    messagesFlow.emit(text().addedToPlaylist(prompt.trackIds.size))
                    exitSelection()
                }
                .onFailure { messagesFlow.emit(playlistFailure(it, creating = true)) }
        }
    }

    fun moveEntry(entryId: Long, direction: Int) {
        val id = (pages.value.lastOrNull() as? Page.Playlist)?.id ?: return
        viewModelScope.launch { repository.movePlaylistEntry(id, entryId, direction) }
    }

    fun removeEntry(entryId: Long) {
        val id = (pages.value.lastOrNull() as? Page.Playlist)?.id ?: return
        viewModelScope.launch { repository.removePlaylistEntry(id, entryId) }
    }

    fun removeSelectedEntries(entryIds: Collection<Long>) {
        val id = (pages.value.lastOrNull() as? Page.Playlist)?.id ?: return
        if (entryIds.isEmpty()) return
        viewModelScope.launch {
            repository.removePlaylistEntries(id, entryIds)
            exitSelection()
            messagesFlow.emit(text().removedFromPlaylist(entryIds.size))
        }
    }

    fun showFolders() {
        pages.value = listOf(Page.Library)
        tabFlow.value = LibraryTab.Folders
        queryFlow.value = ""
        exitSelection()
    }

    private fun text(): AppStrings = AppStrings.of(languageFlow.value)

    private fun say(message: String) {
        viewModelScope.launch { messagesFlow.emit(message) }
    }

    private fun playlistFailure(error: Throwable, creating: Boolean): String {
        val copy = text()
        val reason = (error as? PlaylistNameException)?.reason
        return when (reason) {
            PlaylistNameException.Reason.EMPTY -> copy.playlistNameEmpty
            PlaylistNameException.Reason.TOO_LONG -> copy.playlistNameTooLong(PlaylistRules.MAX_NAME_LENGTH)
            null -> if (creating) copy.cannotCreatePlaylist else copy.cannotRename
        }
    }

    private suspend fun loadArt(track: TrackEntity): ImageBitmap? = withContext(Dispatchers.IO) {
        val bytes = runCatching { readArtwork(track) }.getOrNull() ?: return@withContext null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 900 && sample < 16) sample *= 2
        val bitmap = BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return@withContext null
        bitmap.asImageBitmap()
    }

    private fun readArtwork(track: TrackEntity): ByteArray? {
        val uri = Uri.parse(track.sourceUri)
        val context = getApplication<PlayerApp>()
        if (track.codec == "APE") {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                return app.offline.player.ape.ApeTagReader.read(PfdArtSource(pfd))?.cover
            }
        }
        val retriever = android.media.MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.embeddedPicture
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}

private fun AppStrings.scanIssue(issue: ScanIssue, name: String): String = when (issue) {
    ScanIssue.UNREADABLE -> unreadable(name)
    ScanIssue.CANNOT_OPEN, ScanIssue.PERMISSION_LOST -> permissionLost(name)
}

private class PfdArtSource(pfd: android.os.ParcelFileDescriptor) : app.offline.player.ape.BinarySource {
    private val channel = java.io.FileInputStream(pfd.fileDescriptor).channel
    override val length: Long = runCatching { channel.size() }.getOrDefault(pfd.statSize)

    override fun readAt(position: Long, length: Int): ByteArray {
        val out = ByteArray(length)
        val buffer = java.nio.ByteBuffer.wrap(out)
        var cursor = position
        while (buffer.hasRemaining()) {
            val read = channel.read(buffer, cursor)
            if (read < 0) return out.copyOf(buffer.position())
            if (read == 0) break
            cursor += read
        }
        return if (buffer.hasRemaining()) out.copyOf(buffer.position()) else out
    }
}
