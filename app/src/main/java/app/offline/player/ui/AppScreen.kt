@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.offline.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.offline.player.i18n.AppLanguage
import app.offline.player.i18n.AppStrings
import app.offline.player.data.PlaylistRow
import app.offline.player.data.RootEntity
import app.offline.player.data.TrackEntity
import app.offline.player.library.AlbumGroup
import app.offline.player.library.ArtistGroup
import app.offline.player.library.FolderGroup
import app.offline.player.library.SelectionState
import app.offline.player.playback.PlayMode
import app.offline.player.playback.formatDuration

val LocalStrings = compositionLocalOf { AppStrings.of(AppLanguage.ZH) }

private fun tabLabel(tab: LibraryTab, strings: AppStrings): String = when (tab) {
    LibraryTab.Songs -> strings.tabSongs
    LibraryTab.Artists -> strings.tabArtists
    LibraryTab.Albums -> strings.tabAlbums
    LibraryTab.Folders -> strings.tabFolders
    LibraryTab.Playlists -> strings.tabPlaylists
}

private fun modeLabel(mode: PlayMode, strings: AppStrings): String = when (mode) {
    PlayMode.SEQUENTIAL -> strings.modeSequential
    PlayMode.REPEAT_ALL -> strings.modeRepeatAll
    PlayMode.REPEAT_ONE -> strings.modeRepeatOne
    PlayMode.SHUFFLE -> strings.modeShuffle
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalMusicApp(viewModel: PlayerViewModel, onPickFolder: () -> Unit) {
    val page by viewModel.page.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val roots by viewModel.roots.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistRows by viewModel.playlistRows.collectAsStateWithLifecycle()
    val openPlaylist by viewModel.openPlaylist.collectAsStateWithLifecycle()
    val player by viewModel.player.collectAsStateWithLifecycle()
    val current by viewModel.currentTrack.collectAsStateWithLifecycle()
    val scanning by viewModel.scanning.collectAsStateWithLifecycle()
    val prompt by viewModel.prompt.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val themeId by viewModel.themeId.collectAsStateWithLifecycle()
    val fallbackCoverStyle by viewModel.fallbackCoverStyle.collectAsStateWithLifecycle()
    val songs by viewModel.visibleSongs.collectAsStateWithLifecycle()
    val artists by viewModel.artistRows.collectAsStateWithLifecycle()
    val albums by viewModel.albumRows.collectAsStateWithLifecycle()
    val folders by viewModel.folderRows.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val language by viewModel.language.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalStrings provides AppStrings.of(language)) {
    val s = LocalStrings.current
    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }
    BackHandler(enabled = selection.active || page !is Page.Library) { viewModel.back() }

    val detailTracks = remember(page, tracks, query) {
        when (page) {
            is Page.Artist, is Page.Album, is Page.Folder -> viewModel.tracksFor(page)
            else -> emptyList()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (page is Page.NowPlaying || page is Page.Equalizer || page is Page.EqPresets || page is Page.Environment) return@Scaffold
            if (page is Page.Search) {
                SearchBar(
                    query = query,
                    onQuery = viewModel::setQuery,
                    onBack = viewModel::back,
                )
                return@Scaffold
            }
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                navigationIcon = {
                    if (page !is Page.Library) {
                        IconButton(onClick = viewModel::back) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                        }
                    }
                },
                title = {
                    when {
                        page is Page.Library -> Text(s.appName)
                        page is Page.Settings -> Text(s.settings)
                        page is Page.Artist -> {
                            val artist = page as Page.Artist
                            val raw = artists.firstOrNull { it.key == artist.key }?.name ?: artist.name
                            Text(s.artistName(raw), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        page is Page.Album -> {
                            val album = page as Page.Album
                            val raw = albums.firstOrNull { it.key == album.key }?.title ?: album.title
                            Text(s.albumName(raw), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        page is Page.Folder -> {
                            val folder = page as Page.Folder
                            val title = folders.firstOrNull { it.key == folder.key }?.title ?: folder.title
                            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        page is Page.Playlist -> Text(openPlaylist?.name ?: s.tabPlaylists, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        else -> Text(s.appName)
                    }
                },
                actions = {
                    if (page is Page.Library || page is Page.Artist || page is Page.Album || page is Page.Folder || page is Page.Playlist) {
                        IconButton(onClick = { viewModel.open(Page.Search) }) {
                            Icon(Icons.Filled.Search, contentDescription = s.search)
                        }
                    }
                    if (page is Page.Library) {
                        IconButton(onClick = { viewModel.open(Page.Settings) }) {
                            Icon(Icons.Filled.Settings, contentDescription = s.settings)
                        }
                    }
                    if (page is Page.Playlist && openPlaylist != null) {
                        val playlist = openPlaylist!!
                        var menu by remember(playlist.id) { mutableStateOf(false) }
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = s.playlistMenu)
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(s.rename) },
                                onClick = {
                                    menu = false
                                    viewModel.showPrompt(Prompt.RenamePlaylist(playlist.id, playlist.name))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(s.deletePlaylist) },
                                onClick = {
                                    menu = false
                                    viewModel.showPrompt(Prompt.DeletePlaylist(playlist.id, playlist.name))
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (page !is Page.NowPlaying && player.mediaId != null) {
                MiniPlayer(
                    title = s.displayTitle(current?.title ?: player.title).ifBlank { s.nowPlayingFallback },
                    artist = s.artistName(current?.artist ?: player.artist),
                    playing = player.isPlaying,
                    onOpen = { viewModel.open(Page.NowPlaying) },
                    onToggle = viewModel::toggle,
                    onPrevious = viewModel::previous,
                    onNext = viewModel::next,
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (val currentPage = page) {
                Page.Library -> LibraryBody(
                    viewModel = viewModel,
                    tab = tab,
                    tracks = tracks,
                    songs = songs,
                    artists = artists,
                    albums = albums,
                    folders = folders,
                    roots = roots,
                    playlists = playlists,
                    selection = selection,
                    onPickFolder = onPickFolder,
                )
                Page.Search -> SearchResults(
                    viewModel = viewModel,
                    query = query,
                    songs = songs,
                    selection = selection,
                    onPickFolder = onPickFolder,
                )
                is Page.Artist, is Page.Album, is Page.Folder -> SelectableTrackList(
                    viewModel = viewModel,
                    tracks = detailTracks,
                    selection = selection,
                    playlistMode = false,
                    onPickFolder = onPickFolder,
                )
                is Page.Playlist -> PlaylistBody(
                    viewModel = viewModel,
                    rows = playlistRows,
                    selection = selection,
                )
                Page.Settings -> SettingsPage(viewModel, themeId, language, fallbackCoverStyle)
                Page.NowPlaying -> NowPlayingPage(viewModel)
                Page.Equalizer -> EqualizerScreen(viewModel)
                Page.EqPresets -> EqPresetScreen(viewModel)
                Page.Environment -> EnvironmentScreen(viewModel)
            }
        }
    }
    PromptDialogs(prompt, playlists.map { it.id to it.name }, viewModel)
    }
}

@Composable
private fun SearchBar(query: String, onQuery: (String) -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                modifier = Modifier.weight(1f).focusRequester(focus),
                singleLine = true,
                placeholder = { Text(s.searchPlaceholder) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQuery("") }) {
                            Icon(Icons.Filled.Close, contentDescription = s.clear)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun SearchResults(
    viewModel: PlayerViewModel,
    query: String,
    songs: List<TrackEntity>,
    selection: SelectionState,
    onPickFolder: () -> Unit,
) {
    val s = LocalStrings.current
    if (query.isBlank()) {
        Text(
            s.searchHint,
            modifier = Modifier.padding(20.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    if (songs.isEmpty()) {
        Text(
            s.noMatches,
            modifier = Modifier.padding(20.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    SelectableTrackList(viewModel, songs, selection, playlistMode = false, onPickFolder = onPickFolder)
}

@Composable
private fun LibraryBody(
    viewModel: PlayerViewModel,
    tab: LibraryTab,
    tracks: List<TrackEntity>,
    songs: List<TrackEntity>,
    artists: List<ArtistGroup>,
    albums: List<AlbumGroup>,
    folders: List<FolderGroup>,
    roots: List<RootEntity>,
    playlists: List<app.offline.player.data.PlaylistEntity>,
    selection: SelectionState,
    onPickFolder: () -> Unit,
) {
    val s = LocalStrings.current
    ScrollableTabRow(
        selectedTabIndex = tab.ordinal,
        containerColor = MaterialTheme.colorScheme.background,
        edgePadding = 12.dp,
        divider = {},
    ) {
        LibraryTab.entries.forEach { item ->
            Tab(
                selected = tab == item,
                onClick = { viewModel.setTab(item) },
                text = { Text(tabLabel(item, LocalStrings.current)) },
            )
        }
    }
    when (tab) {
        LibraryTab.Songs -> {
            if (songs.isEmpty()) EmptyLibrary(roots.isEmpty(), onPickFolder) else SelectableTrackList(
                viewModel = viewModel,
                tracks = songs,
                selection = selection,
                playlistMode = false,
                onPickFolder = onPickFolder,
            )
        }
        LibraryTab.Artists -> GroupList(
            empty = tracks.isEmpty(),
            onPickFolder = onPickFolder,
            rows = artists.map {
                val name = s.artistName(it.name)
                GroupLine(it.key, name, s.songCount(it.count)) { viewModel.open(Page.Artist(it.key, name)) }
            },
        )
        LibraryTab.Albums -> GroupList(
            empty = tracks.isEmpty(),
            onPickFolder = onPickFolder,
            rows = albums.map {
                val title = s.albumName(it.title)
                GroupLine(it.key, title, s.artistName(it.artist)) { viewModel.open(Page.Album(it.key, title)) }
            },
        )
        LibraryTab.Folders -> FolderTab(viewModel, roots, folders, tracks.any { it.missing }, onPickFolder)
        LibraryTab.Playlists -> PlaylistTab(viewModel, playlists)
    }
}

private data class GroupLine(val key: String, val title: String, val subtitle: String, val onClick: () -> Unit)

@Composable
private fun GroupList(empty: Boolean, onPickFolder: () -> Unit, rows: List<GroupLine>) {
    if (rows.isEmpty()) {
        EmptyLibrary(empty, onPickFolder)
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        items(rows, key = { it.key }) { row ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = row.onClick)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Text(row.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(row.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun FolderTab(
    viewModel: PlayerViewModel,
    roots: List<RootEntity>,
    folders: List<FolderGroup>,
    hasMissing: Boolean,
    onPickFolder: () -> Unit,
) {
    val s = LocalStrings.current
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onPickFolder) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(s.addFolder)
                }
                if (hasMissing) {
                    OutlinedButton(onClick = viewModel::deleteMissing) { Text(s.removeBroken) }
                }
            }
        }
        if (roots.isEmpty()) {
            item { EmptyLibrary(true, onPickFolder) }
        }
        items(roots, key = { "root-${it.id}" }) { root ->
            RootCard(root, viewModel)
        }
        item {
            Text(
                s.directories,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (folders.isEmpty() && roots.isNotEmpty()) {
            item {
                Text(
                    s.scanPending,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(folders, key = { it.key }) { folder ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.open(Page.Folder(folder.key, folder.title)) }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Text(folder.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.songCount(folder.count), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun RootCard(root: RootEntity, viewModel: PlayerViewModel) {
    val s = LocalStrings.current
    Surface(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.padding(8.dp))
            Column(Modifier.weight(1f)) {
                Text(root.displayName.ifBlank { s.folderFallback }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.authorizedStatus, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { viewModel.rescanRoot(root) }) {
                Icon(Icons.Filled.Refresh, contentDescription = s.refresh)
            }
            IconButton(onClick = { viewModel.showPrompt(Prompt.RemoveRoot(root.id, root.displayName.ifBlank { s.folderFallback })) }) {
                Icon(Icons.Filled.Delete, contentDescription = s.removeFolder)
            }
        }
    }
}

@Composable
private fun PlaylistTab(viewModel: PlayerViewModel, playlists: List<app.offline.player.data.PlaylistEntity>) {
    val s = LocalStrings.current
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TextButton(
                onClick = { viewModel.showPrompt(Prompt.CreatePlaylist) },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.newPlaylist)
            }
        }
        if (playlists.isEmpty()) {
            item {
                Text(
                    s.noPlaylists,
                    modifier = Modifier.padding(20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(playlists, key = { it.id }) { playlist ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.open(Page.Playlist(playlist.id)) }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Text(playlist.name, style = MaterialTheme.typography.titleMedium)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun SelectableTrackList(
    viewModel: PlayerViewModel,
    tracks: List<TrackEntity>,
    selection: SelectionState,
    playlistMode: Boolean,
    onPickFolder: () -> Unit,
) {
    val s = LocalStrings.current
    val ids = tracks.map { it.id }
    Column(Modifier.fillMaxSize()) {
        SelectionBar(
            selection = selection,
            visibleIds = ids,
            playlistMode = playlistMode,
            onEnter = { viewModel.enterSelection() },
            onSelectAll = { viewModel.selectAll(ids) },
            onDeselectAll = viewModel::deselectAll,
            onDone = viewModel::exitSelection,
            onPlay = { viewModel.playSelected(tracks, selection.ids) },
            onEnqueue = { viewModel.enqueueSelected(tracks, selection.ids) },
            onAdd = {
                val chosen = tracks.filter { it.id in selection.ids }
                if (chosen.isNotEmpty()) {
                    viewModel.showPrompt(Prompt.AddToPlaylist(chosen.map { it.id }, s.selectedSummary(chosen.size)))
                }
            },
            onRemoveFromPlaylist = {},
        )
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                TrackRow(
                    track = track,
                    selected = track.id in selection.ids,
                    selecting = selection.active,
                    onClick = {
                        if (selection.active) viewModel.toggleSelection(track.id) else viewModel.play(track, tracks)
                    },
                    onLongClick = { viewModel.enterSelection(track.id) },
                    onAdd = { viewModel.showPrompt(Prompt.AddToPlaylist(listOf(track.id), s.displayTitle(track.title))) },
                    onRescan = { viewModel.rescanTrack(track) },
                    onRelocate = onPickFolder,
                    onRemove = { viewModel.showPrompt(Prompt.RemoveTrack(track.id, track.title)) },
                    indexLabel = if (track.trackNumber > 0) track.trackNumber.toString() else (index + 1).toString(),
                )
            }
        }
    }
}

@Composable
private fun SelectionBar(
    selection: SelectionState,
    visibleIds: List<Long>,
    playlistMode: Boolean,
    onEnter: () -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onDone: () -> Unit,
    onPlay: () -> Unit,
    onEnqueue: () -> Unit,
    onAdd: () -> Unit,
    onRemoveFromPlaylist: () -> Unit,
) {
    val s = LocalStrings.current
    if (!selection.active) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onEnter) { Text(s.select) }
        }
        return
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.selectedCount(selection.count), modifier = Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onSelectAll, enabled = visibleIds.isNotEmpty()) { Text(s.selectAll) }
            TextButton(onClick = onDeselectAll) { Text(s.clearSelection) }
            TextButton(onClick = onDone) { Text(s.done) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onPlay, enabled = selection.count > 0) { Text(s.playNow) }
            TextButton(onClick = onEnqueue, enabled = selection.count > 0) { Text(s.addToQueue) }
            if (playlistMode) {
                TextButton(onClick = onRemoveFromPlaylist, enabled = selection.count > 0) { Text(s.removeFromPlaylist) }
            } else {
                TextButton(onClick = onAdd, enabled = selection.count > 0) { Text(s.addToPlaylist) }
            }
        }
    }
}

@Composable
private fun TrackRow(
    track: TrackEntity,
    selected: Boolean,
    selecting: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAdd: () -> Unit,
    onRescan: () -> Unit,
    onRelocate: () -> Unit,
    onRemove: () -> Unit,
    indexLabel: String,
) {
    val s = LocalStrings.current
    var menu by remember(track.id) { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Icon(
                if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (selected) s.selected else s.notSelected,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp),
            )
        } else {
            Text(
                indexLabel,
                modifier = Modifier.width(28.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                s.displayTitle(track.title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (track.missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            val detail = buildString {
                append(s.artistName(track.artist))
                if (track.album.isNotBlank()) {
                    append(" · ")
                    append(track.album)
                }
                if (track.isCue) append(" · CUE")
                if (track.missing) append(s.unavailableSuffix)
            }
            Text(detail, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            formatDuration(track.durationMs),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        if (!selecting) {
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = s.more)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(s.addToPlaylist) }, onClick = { menu = false; onAdd() })
                    DropdownMenuItem(text = { Text(s.select) }, onClick = { menu = false; onLongClick() })
                    if (track.missing) {
                        DropdownMenuItem(text = { Text(s.rescan) }, onClick = { menu = false; onRescan() })
                        DropdownMenuItem(text = { Text(s.relocate) }, onClick = { menu = false; onRelocate() })
                        DropdownMenuItem(text = { Text(s.removeEntry) }, onClick = { menu = false; onRemove() })
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistBody(
    viewModel: PlayerViewModel,
    rows: List<PlaylistRow>,
    selection: SelectionState,
) {
    val s = LocalStrings.current
    if (rows.isEmpty()) {
        Text(
            s.emptyPlaylist,
            modifier = Modifier.padding(20.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val ids = rows.map { it.entryId }
    val tracks = rows.map { it.track }
    Column(Modifier.fillMaxSize()) {
        SelectionBar(
            selection = selection,
            visibleIds = ids,
            playlistMode = true,
            onEnter = { viewModel.enterSelection() },
            onSelectAll = { viewModel.selectAll(ids) },
            onDeselectAll = viewModel::deselectAll,
            onDone = viewModel::exitSelection,
            onPlay = { viewModel.playPlaylistSelection(rows, selection.ids) },
            onEnqueue = { viewModel.enqueuePlaylistSelection(rows, selection.ids) },
            onAdd = {},
            onRemoveFromPlaylist = { viewModel.removeSelectedEntries(selection.ids) },
        )
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            itemsIndexed(rows, key = { _, row -> row.entryId }) { index, row ->
                val selected = row.entryId in selection.ids
                Row(
                    Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                if (selection.active) viewModel.toggleSelection(row.entryId) else viewModel.playPlaylist(rows, row.track)
                            },
                            onLongClick = { viewModel.enterSelection(row.entryId) },
                        )
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selection.active) {
                        Icon(
                            if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = if (selected) s.selected else s.notSelected,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(s.displayTitle(row.track.title), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            s.artistName(row.track.artist) + if (row.track.missing) s.unavailableSuffix else "",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (!selection.active) {
                        IconButton(onClick = { viewModel.moveEntry(row.entryId, -1) }, enabled = index > 0) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = s.moveUp)
                        }
                        IconButton(onClick = { viewModel.moveEntry(row.entryId, 1) }, enabled = index < rows.lastIndex) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = s.moveDown)
                        }
                        IconButton(onClick = { viewModel.removeEntry(row.entryId) }) {
                            Icon(Icons.Filled.Delete, contentDescription = s.remove)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayer(
    title: String,
    artist: String,
    playing: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val s = LocalStrings.current
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, onClick = onOpen) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                if (artist.isNotBlank()) {
                    Text(artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            }
            IconButton(onClick = onPrevious) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = s.previous)
            }
            IconButton(onClick = onToggle) {
                Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (playing) s.pause else s.play)
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.SkipNext, contentDescription = s.next)
            }
        }
    }
}

@Composable
private fun EmptyLibrary(noFolders: Boolean, onPickFolder: () -> Unit) {
    val s = LocalStrings.current
    Column(
        Modifier.fillMaxWidth().padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(if (noFolders) s.noMusic else s.noMatches, style = MaterialTheme.typography.titleLarge)
        Text(
            if (noFolders) s.noMusicBody else s.noMatchesBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (noFolders) Button(onClick = onPickFolder) { Text(s.addFolder) }
    }
}

@Composable
private fun PromptDialogs(
    prompt: Prompt?,
    playlists: List<Pair<Long, String>>,
    viewModel: PlayerViewModel,
) {
    val s = LocalStrings.current
    when (prompt) {
        null -> Unit
        Prompt.CreatePlaylist -> NameDialog(s.newPlaylist, "", s.create, viewModel::dismissPrompt, viewModel::createPlaylist)
        is Prompt.RenamePlaylist -> NameDialog(s.renamePlaylist, prompt.name, s.save, viewModel::dismissPrompt, viewModel::renamePlaylist)
        is Prompt.DeletePlaylist -> AlertDialog(
            onDismissRequest = viewModel::dismissPrompt,
            title = { Text(s.deletePlaylistTitle) },
            text = { Text(s.deletePlaylistBody(prompt.name)) },
            confirmButton = { TextButton(onClick = viewModel::confirmDeletePlaylist) { Text(s.delete) } },
            dismissButton = { TextButton(onClick = viewModel::dismissPrompt) { Text(s.cancel) } },
        )
        is Prompt.RemoveRoot -> AlertDialog(
            onDismissRequest = viewModel::dismissPrompt,
            title = { Text(s.removeFolderTitle) },
            text = { Text(s.removeFolderBody(prompt.name)) },
            confirmButton = { TextButton(onClick = viewModel::confirmRemoveRoot) { Text(s.remove) } },
            dismissButton = { TextButton(onClick = viewModel::dismissPrompt) { Text(s.cancel) } },
        )
        is Prompt.RemoveTrack -> AlertDialog(
            onDismissRequest = viewModel::dismissPrompt,
            title = { Text(s.removeTrackTitle) },
            text = { Text(s.removeTrackBody(s.displayTitle(prompt.title))) },
            confirmButton = { TextButton(onClick = viewModel::confirmRemoveTrack) { Text(s.remove) } },
            dismissButton = { TextButton(onClick = viewModel::dismissPrompt) { Text(s.cancel) } },
        )
        is Prompt.AddToPlaylist -> AddPlaylistDialog(prompt.title, playlists, viewModel)
    }
}

@Composable
private fun NameDialog(
    title: String,
    initial: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val s = LocalStrings.current
    var name by remember(title, initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, placeholder = { Text(s.playlistName) })
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}

@Composable
private fun AddPlaylistDialog(title: String, playlists: List<Pair<Long, String>>, viewModel: PlayerViewModel) {
    val s = LocalStrings.current
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = viewModel::dismissPrompt,
        title = { Text(s.addToPlaylistTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (creating) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, placeholder = { Text(s.newPlaylistName) })
                } else {
                    if (playlists.isEmpty()) Text(s.noPlaylistsShort, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    playlists.forEach { (id, playlistName) ->
                        Text(
                            playlistName,
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.addCurrentPromptToPlaylist(id) }.padding(vertical = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (creating) {
                TextButton(onClick = { viewModel.createPlaylistAndAdd(name) }) { Text(s.createAndAdd) }
            } else {
                TextButton(onClick = { creating = true }) { Text(s.createNew) }
            }
        },
        dismissButton = { TextButton(onClick = viewModel::dismissPrompt) { Text(s.cancel) } },
    )
}

@Composable
private fun SettingsPage(
    viewModel: PlayerViewModel,
    themeId: String,
    language: AppLanguage,
    fallbackCoverStyle: String,
) {
    val s = LocalStrings.current
    val effects by viewModel.effects.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    var open by remember { mutableStateOf(setOf<String>()) }
    fun toggle(key: String) {
        open = if (key in open) open - key else open + key
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            SettingsHeader(s.sectionAppearance, "appearance" in open) { toggle("appearance") }
        }
        if ("appearance" in open) {
            items(ThemeCatalog.all, key = { it.id }) { theme ->
                val selected = theme.id == themeId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setTheme(theme.id) }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(theme.background)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(theme.accent)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(s.themeName(theme.id), modifier = Modifier.weight(1f))
                    if (selected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = s.currentTheme, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { SettingsHeader(s.sectionFallbackCover, "fallbackCover" in open) { toggle("fallbackCover") } }
        if ("fallbackCover" in open) {
            item {
                Text(
                    s.fallbackCoverBody,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(FallbackCoverCatalog.all, key = { it.id }) { style ->
                LanguageChoice(s.fallbackCoverName(style.id), fallbackCoverStyle == style.id) {
                    viewModel.setFallbackCoverStyle(style.id)
                }
            }
        }
        item { SettingsHeader(s.sectionLanguage, "language" in open) { toggle("language") } }
        if ("language" in open) {
            item {
                LanguageChoice(s.simplifiedChinese, language == AppLanguage.ZH) { viewModel.setLanguage(AppLanguage.ZH) }
            }
            item {
                LanguageChoice(s.english, language == AppLanguage.EN) { viewModel.setLanguage(AppLanguage.EN) }
            }
        }
        item { SettingsHeader(s.sectionEffects, "effects" in open) { toggle("effects") } }
        if ("effects" in open) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        s.effectsSummary(effects.eqEnabled, effects.reverbActive, effects.environmentId),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = { viewModel.open(Page.Equalizer) }) { Text(s.openEqualizer) }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.open(Page.Environment) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.environmentEffects, modifier = Modifier.weight(1f))
                        Text(s.environmentLabel(effects.environmentId), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { SettingsHeader(s.sectionLibrary, "library" in open) { toggle("library") } }
        if ("library" in open) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.libraryBody, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = viewModel::showFolders) { Text(s.openFolders) }
                }
            }
        }
        item { SettingsHeader(s.sectionPlayback, "playback" in open) { toggle("playback") } }
        if ("playback" in open) {
            item {
                Text(
                    s.playbackBody,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { SettingsHeader(s.sectionBattery, "battery" in open) { toggle("battery") } }
        if ("battery" in open) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.batteryIntro(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(s.batteryStep1())
                    Text(s.batteryStep2())
                    Text(s.batteryStep3())
                    Button(onClick = { openBattery(context) }) { Text(s.ignoreBattery) }
                    OutlinedButton(onClick = { openAppDetails(context) }) { Text(s.appInfo) }
                    OutlinedButton(onClick = { openBatteryList(context) }) { Text(s.batteryList) }
                }
            }
        }
        item { SettingsHeader(s.sectionAbout, "about" in open) { toggle("about") } }
        if ("about" in open) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.aboutVersion(app.offline.player.BuildConfig.VERSION_NAME))
                    Text(
                        s.aboutBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    val s = LocalStrings.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        if (selected) {
            Icon(Icons.Filled.CheckCircle, contentDescription = s.selected, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SettingsHeader(title: String, expanded: Boolean, onClick: () -> Unit) {
    val s = LocalStrings.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.Menu,
            contentDescription = if (expanded) s.collapse else s.expand,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
}

private fun openBattery(context: android.content.Context) {
    val request = android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = android.net.Uri.parse("package:${context.packageName}")
    }
    if (!start(context, request)) openBatteryList(context)
}

private fun openBatteryList(context: android.content.Context) {
    if (!start(context, android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) {
        openAppDetails(context)
    }
}

private fun openAppDetails(context: android.content.Context) {
    val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = android.net.Uri.fromParts("package", context.packageName, null)
    }
    start(context, intent)
}

private fun start(context: android.content.Context, intent: android.content.Intent): Boolean {
    return runCatching {
        context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
}

@Composable
private fun NowPlayingPage(viewModel: PlayerViewModel) {
    val s = LocalStrings.current
    val player by viewModel.player.collectAsStateWithLifecycle()
    val track by viewModel.currentTrack.collectAsStateWithLifecycle()
    val art by viewModel.artwork.collectAsStateWithLifecycle()
    val fallbackCoverStyle by viewModel.fallbackCoverStyle.collectAsStateWithLifecycle()
    var dragging by remember { mutableStateOf(false) }
    var drag by remember { mutableStateOf(0f) }
    var showQueue by remember { mutableStateOf(false) }
    var queueDragging by remember { mutableStateOf(false) }
    val duration = player.durationMs.coerceAtLeast(track?.durationMs ?: 0L)
    val position = if (dragging) drag.toLong() else player.positionMs.coerceAtMost(duration.coerceAtLeast(1L))
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (art != null) {
                androidx.compose.foundation.Image(
                    bitmap = art!!,
                    contentDescription = s.cover,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
            } else {
                FallbackCoverArt(
                    style = FallbackCoverCatalog.resolve(fallbackCoverStyle),
                    glyph = fallbackCoverGlyph(track?.title ?: player.title),
                    isPlaying = player.isPlaying,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        val playingTitle = track?.title ?: player.title
        Text(
            if (playingTitle.isBlank() && track == null && player.mediaId == null) s.notPlaying else s.displayTitle(playingTitle),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            s.artistName(track?.artist ?: player.artist),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val album = track?.album ?: player.album
        if (album.isNotBlank()) {
            Text(album, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        TechChips(track)
        Spacer(Modifier.weight(1f))
        androidx.compose.material3.Slider(
            value = position.toFloat().coerceIn(0f, duration.coerceAtLeast(1L).toFloat()),
            onValueChange = {
                dragging = true
                drag = it
            },
            onValueChangeFinished = {
                viewModel.seekTo(drag.toLong())
                dragging = false
            },
            valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(position), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatDuration(duration), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = viewModel::cycleMode) { Text(modeLabel(player.mode, s)) }
            IconButton(onClick = viewModel::previous, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = s.previous)
            }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(72.dp), onClick = viewModel::toggle) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (player.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (player.isPlaying) s.pause else s.play,
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
            IconButton(onClick = viewModel::next, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.SkipNext, contentDescription = s.next)
            }
            IconButton(onClick = { showQueue = true }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = s.queue)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    if (showQueue) {
        val sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { value ->
                !(queueDragging && value == SheetValue.Hidden)
            },
        )
        ModalBottomSheet(
            onDismissRequest = {
                if (!queueDragging) {
                    showQueue = false
                }
            },
            sheetState = sheetState,
            sheetGesturesEnabled = !queueDragging,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
            ) {
                Text(
                    s.queueWithCount(player.queue.size),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                if (player.queue.isEmpty()) {
                    Text(
                        s.nothingToPlay,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    PlaybackQueueList(
                        queue = player.queue,
                        queueIndex = player.queueIndex,
                        onPlay = viewModel::seekQueue,
                        onRemove = viewModel::removeFromQueue,
                        onMove = viewModel::moveQueueItem,
                        onDraggingChange = { queueDragging = it },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TechChips(track: TrackEntity?) {
    if (track == null) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val chips = buildList {
            if (track.codec.isNotBlank()) add(track.codec)
            val rate = app.offline.player.playback.formatSampleRate(track.sampleRate)
            if (rate.isNotBlank()) add(rate)
            val bits = app.offline.player.playback.formatBits(track.bits)
            if (bits.isNotBlank()) add(bits)
            val bitrate = app.offline.player.playback.formatBitrate(track.bitrate)
            if (bitrate.isNotBlank()) add(bitrate)
            if (track.isCue) add("CUE")
        }
        chips.forEach { label ->
            AssistChip(onClick = {}, label = { Text(label, style = MaterialTheme.typography.labelMedium) })
        }
    }
}
