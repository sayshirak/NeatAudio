package app.offline.player.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM roots ORDER BY addedAt, id")
    fun observeRoots(): Flow<List<RootEntity>>

    @Query("SELECT * FROM roots ORDER BY addedAt, id")
    suspend fun roots(): List<RootEntity>

    @Query("SELECT * FROM roots WHERE id = :id")
    suspend fun root(id: Long): RootEntity?

    @Insert
    suspend fun insertRoot(root: RootEntity): Long

    @Query("DELETE FROM roots WHERE id = :id")
    suspend fun deleteRoot(id: Long)

    @Query("SELECT * FROM tracks WHERE hidden = 0 ORDER BY title COLLATE NOCASE, trackNumber, id")
    fun observeTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE rootId = :rootId")
    suspend fun tracksForRoot(rootId: Long): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE lookupKey = :key LIMIT 1")
    suspend fun findByKey(key: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE id IN (:ids)")
    suspend fun tracksByIds(ids: List<Long>): List<TrackEntity>

    @Insert
    suspend fun insertTrack(track: TrackEntity): Long

    @Update
    suspend fun updateTrack(track: TrackEntity)

    @Query("DELETE FROM tracks WHERE lookupKey IN (:keys)")
    suspend fun deleteByKeys(keys: List<String>)

    @Query("UPDATE tracks SET missing = 1 WHERE lookupKey IN (:keys)")
    suspend fun markMissing(keys: List<String>)

    @Query("UPDATE tracks SET missing = 1 WHERE rootId = :rootId")
    suspend fun markRootMissing(rootId: Long)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrack(id: Long)

    @Query("DELETE FROM tracks WHERE missing = 1")
    suspend fun deleteMissing()

    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC, id DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observePlaylist(id: Long): Flow<PlaylistEntity?>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String, updatedAt: Long)

    @Query("UPDATE playlists SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touchPlaylist(id: Long, updatedAt: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("SELECT * FROM playlist_entries WHERE playlistId = :playlistId ORDER BY position, id")
    fun observeEntries(playlistId: Long): Flow<List<PlaylistEntryEntity>>

    @Query("SELECT * FROM playlist_entries WHERE playlistId = :playlistId ORDER BY position, id")
    suspend fun entries(playlistId: Long): List<PlaylistEntryEntity>

    @Insert
    suspend fun insertEntry(entry: PlaylistEntryEntity): Long

    @Query("DELETE FROM playlist_entries WHERE id = :id")
    suspend fun deleteEntry(id: Long)

    @Query("UPDATE playlist_entries SET position = :position WHERE id = :id")
    suspend fun updateEntryPosition(id: Long, position: Int)

    @Query("SELECT * FROM playback WHERE id = 1")
    suspend fun playback(): PlaybackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlayback(playback: PlaybackEntity)
}
