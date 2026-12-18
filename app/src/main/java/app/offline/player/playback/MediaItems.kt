package app.offline.player.playback

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import app.offline.player.data.TrackEntity

fun TrackEntity.toMediaItem(): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist.ifBlank { null })
        .setAlbumTitle(album.ifBlank { null })
        .setTrackNumber(trackNumber.takeIf { it > 0 })
        .setIsPlayable(!missing)
        .build()
    val builder = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(sourceUri)
        .setMediaMetadata(metadata)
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
