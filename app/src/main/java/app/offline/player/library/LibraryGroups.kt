package app.offline.player.library

import app.offline.player.data.RootEntity
import app.offline.player.data.TrackEntity

data class ArtistGroup(val key: String, val name: String, val count: Int)
data class AlbumGroup(val key: String, val title: String, val artist: String, val count: Int)
data class FolderGroup(val key: String, val title: String, val count: Int)

object LibraryGroups {
    fun folderKey(track: TrackEntity): String {
        val parent = track.relativePath.substringBeforeLast('/', "")
        return "${track.rootId}|$parent"
    }

    fun songs(tracks: List<TrackEntity>, query: String): List<TrackEntity> =
        tracks.filter { LibrarySearch.matches(it.title, it.artist, it.album, it.fileName, query) }

    fun artists(tracks: List<TrackEntity>, query: String): List<ArtistGroup> =
        songs(tracks, query)
            .groupBy { it.artistKey }
            .map { (key, rows) -> ArtistGroup(key, rows.first().artist, rows.size) }
            .sortedBy { it.name.lowercase() }

    fun albums(tracks: List<TrackEntity>, query: String): List<AlbumGroup> =
        songs(tracks, query)
            .groupBy { it.albumKey }
            .map { (key, rows) ->
                val first = rows.first()
                AlbumGroup(key, first.album, first.artist, rows.size)
            }
            .sortedWith(compareBy({ it.title.lowercase() }, { it.artist.lowercase() }))

    fun folders(
        tracks: List<TrackEntity>,
        roots: List<RootEntity>,
        query: String,
        folderFallback: String = "Folder",
    ): List<FolderGroup> {
        val names = roots.associate { it.id to it.displayName }
        return songs(tracks, query)
            .groupBy { folderKey(it) }
            .map { (key, rows) ->
                val sample = rows.first()
                val parent = sample.relativePath.substringBeforeLast('/', "")
                val rootName = names[sample.rootId]?.takeIf { it.isNotBlank() } ?: folderFallback
                val title = if (parent.isBlank()) rootName else "$rootName / $parent"
                FolderGroup(key, title, rows.size)
            }
            .sortedBy { it.title.lowercase() }
    }

    fun tracksFor(
        pageKind: String,
        key: String,
        tracks: List<TrackEntity>,
        query: String,
    ): List<TrackEntity> {
        val selected = when (pageKind) {
            "artist" -> tracks.filter { it.artistKey == key }
            "album" -> tracks.filter { it.albumKey == key }
                .sortedWith(compareBy({ if (it.trackNumber <= 0) Int.MAX_VALUE else it.trackNumber }, { it.title }))
            "folder" -> tracks.filter { folderKey(it) == key }
            else -> tracks
        }
        val ordered = if (pageKind == "album") selected else selected.sortedBy { it.title.lowercase() }
        return ordered.filter { LibrarySearch.matches(it.title, it.artist, it.album, it.fileName, query) }
    }
}
