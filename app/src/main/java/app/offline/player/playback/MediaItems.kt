package app.offline.player.playback

import android.os.Bundle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import app.offline.player.data.TrackEntity
import java.util.concurrent.atomic.AtomicLong

internal const val QUEUE_UID_EXTRA = "neataudio.queue_uid"
internal const val QUEUE_FILE_NAME_EXTRA = "neataudio.queue_file_name"
internal const val QUEUE_ALBUM_EXTRA = "neataudio.queue_album"
internal const val QUEUE_ARTIST_EXTRA = "neataudio.queue_artist"
internal const val QUEUE_FILE_SIZE_EXTRA = "neataudio.queue_file_size"
internal const val QUEUE_CUE_START_EXTRA = "neataudio.queue_cue_start"
internal const val QUEUE_TRACK_ID_EXTRA = "neataudio.queue_track_id"

private val queueUidSeq = AtomicLong(1L)

internal fun nextQueueUid(): Long = queueUidSeq.getAndIncrement()

internal fun MediaItem.queueUid(): Long {
    val fromMetadata = mediaMetadata.extras?.getLong(QUEUE_UID_EXTRA, 0L) ?: 0L
    if (fromMetadata != 0L) return fromMetadata
    return requestMetadata.extras?.getLong(QUEUE_UID_EXTRA, 0L) ?: 0L
}

internal fun MediaItem.queueDedupeKey(): QueueDedupeKey? {
    val extras = mediaMetadata.extras ?: requestMetadata.extras ?: return null
    if (!extras.containsKey(QUEUE_FILE_NAME_EXTRA)) return null
    val fileSize = extras.getLong(QUEUE_FILE_SIZE_EXTRA, 0L)
    val trackId = extras.getLong(QUEUE_TRACK_ID_EXTRA, mediaId.toLongOrNull() ?: 0L)
    return QueueDedupeKey(
        fileName = extras.getString(QUEUE_FILE_NAME_EXTRA).orEmpty(),
        album = extras.getString(QUEUE_ALBUM_EXTRA).orEmpty(),
        artist = extras.getString(QUEUE_ARTIST_EXTRA).orEmpty(),
        fileSize = fileSize,
        cueStartMs = extras.getLong(QUEUE_CUE_START_EXTRA, -1L),
        unknownSizeId = if (fileSize > 0L) 0L else trackId,
    )
}

fun TrackEntity.toMediaItem(): MediaItem {
    val extras = Bundle().apply {
        putLong(QUEUE_UID_EXTRA, nextQueueUid())
        putString(QUEUE_FILE_NAME_EXTRA, fileName)
        putString(QUEUE_ALBUM_EXTRA, album)
        putString(QUEUE_ARTIST_EXTRA, artist)
        putLong(QUEUE_FILE_SIZE_EXTRA, fileSize)
        putLong(QUEUE_CUE_START_EXTRA, cueStartMs ?: -1L)
        putLong(QUEUE_TRACK_ID_EXTRA, id)
    }
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist.ifBlank { null })
        .setAlbumTitle(album.ifBlank { null })
        .setTrackNumber(trackNumber.takeIf { it > 0 })
        .setIsPlayable(!missing)
        .setExtras(extras)
        .build()
    val builder = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(sourceUri)
        .setMediaMetadata(metadata)
        .setRequestMetadata(
            MediaItem.RequestMetadata.Builder()
                .setExtras(Bundle(extras))
                .build(),
        )
    if (cueStartMs != null) {
        val clip = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(cueStartMs.coerceAtLeast(0))
        val end = cueEndMs
        if (end != null && end > cueStartMs) {
            clip.setEndPositionMs(end)
        } else {
            clip.setEndPositionMs(C.TIME_END_OF_SOURCE)
        }
        builder.setClippingConfiguration(clip.build())
    }
    return builder.build()
}

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "--:--"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatSampleRate(hz: Int): String {
    if (hz <= 0) return ""
    return if (hz % 1000 == 0) {
        "${hz / 1000} kHz"
    } else if (hz % 100 == 0) {
        "%.1f kHz".format(java.util.Locale.US, hz / 1000.0)
    } else {
        "$hz Hz"
    }
}

fun formatBitrate(bitsPerSecond: Int): String {
    if (bitsPerSecond <= 0) return ""
    return "${bitsPerSecond / 1000} kbps"
}

fun formatBits(bits: Int): String = if (bits <= 0) "" else "$bits bit"

fun formatChannels(channels: Int): String = if (channels <= 0) "" else channels.toString()
