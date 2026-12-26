package app.offline.player.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "roots")
data class RootEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treeUri: String,
    val displayName: String,
    val addedAt: Long,
)

@Entity(
    tableName = "tracks",
    foreignKeys = [
        ForeignKey(
            entity = RootEntity::class,
            parentColumns = ["id"],
            childColumns = ["rootId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["lookupKey"], unique = true),
        Index("rootId"),
        Index("artistKey"),
        Index("albumKey"),
        Index("missing"),
    ],
)
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lookupKey: String,
    val rootId: Long,
    val sourceUri: String,
    val relativePath: String,
    val fileName: String,
    @ColumnInfo(defaultValue = "0")
    val fileSize: Long = 0,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String,
    val trackNumber: Int,
    val year: String,
    val genre: String,
    val durationMs: Long,
    val codec: String,
    val sampleRate: Int,
    val bitrate: Int,
    val channels: Int,
    val bits: Int,
    val cueStartMs: Long?,
    val cueEndMs: Long?,
    val missing: Boolean,
    val hidden: Boolean,
    val artistKey: String,
    val albumKey: String,
    val modifiedAt: Long,
) {
    val isCue: Boolean get() = cueStartMs != null

    val displayArtist: String get() = artist

    val displayAlbum: String get() = album
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "playlist_entries",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("playlistId"), Index("trackId")],
)
data class PlaylistEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val trackId: Long,
    val position: Int,
)

@Entity(tableName = "playback")
data class PlaybackEntity(
    @PrimaryKey val id: Int = 1,
    val queueIds: String,
    val index: Int,
    val positionMs: Long,
    val mode: String,
)
