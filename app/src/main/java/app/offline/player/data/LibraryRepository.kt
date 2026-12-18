package app.offline.player.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.room.withTransaction
import app.offline.player.library.LibraryReconcile
import app.offline.player.library.PlaylistRules
import app.offline.player.library.SavedQueue
import app.offline.player.library.TrackSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class PlaylistRow(
    val entryId: Long,
    val position: Int,
    val track: TrackEntity,
)

class LibraryRepository(
    private val context: Context,
    private val database: MusicDatabase,
    private val scanner: LibraryScanner = LibraryScanner(context),
) {
    private val dao = database.dao()
    private val scanLock = Mutex()

    fun observeTracks(): Flow<List<TrackEntity>> = dao.observeTracks()

    fun observeRoots(): Flow<List<RootEntity>> = dao.observeRoots()

    fun observePlaylists(): Flow<List<PlaylistEntity>> = dao.observePlaylists()

    fun observePlaylist(id: Long): Flow<PlaylistEntity?> = dao.observePlaylist(id)

    fun observePlaylistRows(id: Long): Flow<List<PlaylistRow>> =
        combine(dao.observeEntries(id), dao.observeTracks()) { entries, tracks ->
            val byId = tracks.associateBy { it.id }
            entries.mapNotNull { entry ->
                byId[entry.trackId]?.let { PlaylistRow(entry.id, entry.position, it) }
            }
        }

    fun hasPersistedRead(treeUri: Uri): Boolean =
        context.contentResolver.persistedUriPermissions.any { permission ->
            permission.uri == treeUri && permission.isReadPermission
        }

    fun displayName(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return ""
        val docUri = runCatching { DocumentsContract.buildDocumentUriUsingTree(treeUri, docId) }.getOrNull()
        if (docUri != null) {
            runCatching {
                context.contentResolver.query(
                    docUri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "" }
    }

    suspend fun addRoot(treeUri: Uri, displayName: String): Pair<Long, ScanIssue?> {
        val existing = dao.roots().firstOrNull { it.treeUri == treeUri.toString() }
        val id = existing?.id ?: dao.insertRoot(
            RootEntity(
                treeUri = treeUri.toString(),
                displayName = displayName.ifBlank { "" },
                addedAt = System.currentTimeMillis(),
            ),
        )
        val warning = rescan(id)
        return id to warning
    }

    /** @return a message when the folder could not be read, so the library is left unchanged. */

    suspend fun removeRoot(id: Long) {
        val root = dao.root(id) ?: return
        dao.deleteRoot(id)
        val uri = Uri.parse(root.treeUri)
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    suspend fun rescan(rootId: Long): ScanIssue? = scanLock.withLock {
            val root = dao.root(rootId) ?: return null
            val uri = Uri.parse(root.treeUri)
            if (!hasPersistedRead(uri)) {
                dao.markRootMissing(rootId)
                return ScanIssue.PERMISSION_LOST
            }
            val batch = try {
                scanner.scan(rootId, uri)
            } catch (error: ScanException) {
                if (error.issue == ScanIssue.PERMISSION_LOST || error.issue == ScanIssue.CANNOT_OPEN) {
                    dao.markRootMissing(rootId)
                }
                return error.issue
            } catch (_: SecurityException) {
                dao.markRootMissing(rootId)
                return ScanIssue.UNREADABLE
            }
            val previous = dao.tracksForRoot(rootId).map {
                TrackSnapshot(key = it.lookupKey, sourceUri = it.sourceUri, missing = it.missing)
            }
            val scanned = batch.tracks.map {
                TrackSnapshot(key = it.lookupKey, sourceUri = it.sourceUri, missing = false)
            }
            val plan = LibraryReconcile.plan(previous, scanned, batch.survivingSourceUris)
            apply(plan, batch)
            null
    }

    private suspend fun apply(plan: app.offline.player.library.ReconcilePlan, batch: ScanBatch) {
        database.withTransaction {
            for (draft in batch.tracks) {
                val existing = dao.findByKey(draft.lookupKey)
                if (existing == null) {
                    dao.insertTrack(draft.toEntity())
                } else {
                    dao.updateTrack(draft.toEntity(id = existing.id, missing = false))
                }
            }
            chunked(plan.deleteKeys) { dao.deleteByKeys(it) }
            chunked(plan.markMissingKeys) { dao.markMissing(it) }
        }
    }

    suspend fun rescanAll(): Pair<String, ScanIssue>? {
        var found: Pair<String, ScanIssue>? = null
        for (root in dao.roots()) {
            val warning = rescan(root.id)
            if (found == null && warning != null) found = root.displayName to warning
        }
        return found
    }

    suspend fun deleteTrack(id: Long) {
        dao.deleteTrack(id)
    }

    suspend fun deleteMissing() {
        dao.deleteMissing()
    }

    suspend fun createPlaylist(name: String): Long {
        val clean = PlaylistRules.normalizeName(name)
        val now = System.currentTimeMillis()
        return dao.insertPlaylist(PlaylistEntity(name = clean, createdAt = now, updatedAt = now))
    }

    suspend fun renamePlaylist(id: Long, name: String) {
        dao.renamePlaylist(id, PlaylistRules.normalizeName(name), System.currentTimeMillis())
    }

    suspend fun deletePlaylist(id: Long) {
        dao.deletePlaylist(id)
    }

    suspend fun addToPlaylist(playlistId: Long, trackId: Long) {
        addTracksToPlaylist(playlistId, listOf(trackId))
    }

    suspend fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) {
        if (trackIds.isEmpty()) return
        database.withTransaction {
            var position = dao.entries(playlistId).size
            for (trackId in trackIds) {
                dao.insertEntry(PlaylistEntryEntity(playlistId = playlistId, trackId = trackId, position = position))
                position += 1
            }
            dao.touchPlaylist(playlistId, System.currentTimeMillis())
        }
    }

    suspend fun removePlaylistEntries(playlistId: Long, entryIds: Collection<Long>) {
        if (entryIds.isEmpty()) return
        val drop = entryIds.toSet()
        database.withTransaction {
            val kept = dao.entries(playlistId).filter { it.id !in drop }
            drop.forEach { dao.deleteEntry(it) }
            kept.forEachIndexed { index, entry -> dao.updateEntryPosition(entry.id, index) }
            dao.touchPlaylist(playlistId, System.currentTimeMillis())
        }
    }

    suspend fun removePlaylistEntry(playlistId: Long, entryId: Long) {
        val entries = dao.entries(playlistId)
        val ids = PlaylistRules.removeAt(
            entries.map { it.id },
            entries.indexOfFirst { it.id == entryId }.also { index ->
                if (index < 0) return
            },
        )
        dao.deleteEntry(entryId)
        ids.forEachIndexed { index, id -> dao.updateEntryPosition(id, index) }
        dao.touchPlaylist(playlistId, System.currentTimeMillis())
    }

    suspend fun movePlaylistEntry(playlistId: Long, entryId: Long, direction: Int) {
        val entries = dao.entries(playlistId)
        val from = entries.indexOfFirst { it.id == entryId }
        if (from < 0) return
        val to = from + direction
        if (to !in entries.indices) return
        val order = PlaylistRules.reorder(entries.map { it.id }, from, to)
        order.forEachIndexed { index, id -> dao.updateEntryPosition(id, index) }
        dao.touchPlaylist(playlistId, System.currentTimeMillis())
    }

    suspend fun loadQueue(): SavedQueue? {
        val row = dao.playback() ?: return null
        val ids = row.queueIds.split(',').mapNotNull { it.toLongOrNull() }
        return SavedQueue(ids = ids, index = row.index, positionMs = row.positionMs, mode = row.mode)
    }

    suspend fun saveQueue(queue: SavedQueue) {
        dao.savePlayback(
            PlaybackEntity(
                id = 1,
                queueIds = queue.ids.joinToString(","),
                index = queue.index,
                positionMs = queue.positionMs,
                mode = queue.mode,
            ),
        )
    }

    suspend fun tracksByIds(ids: List<Long>): List<TrackEntity> {
        if (ids.isEmpty()) return emptyList()
        val found = mutableListOf<TrackEntity>()
        ids.distinct().chunked(400).forEach { found += dao.tracksByIds(it) }
        return found
    }

    private suspend fun chunked(keys: Set<String>, block: suspend (List<String>) -> Unit) {
        if (keys.isEmpty()) return
        keys.toList().chunked(400).forEach { block(it) }
    }
}
