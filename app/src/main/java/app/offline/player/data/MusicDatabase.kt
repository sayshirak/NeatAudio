package app.offline.player.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        RootEntity::class,
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        PlaybackEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MusicDatabase : RoomDatabase() {
    abstract fun dao(): MusicDao
}
