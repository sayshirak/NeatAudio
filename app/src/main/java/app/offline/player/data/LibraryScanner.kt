package app.offline.player.data

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.documentfile.provider.DocumentFile
import app.offline.player.ape.ApeFileParser
import app.offline.player.ape.ApeParseException
import app.offline.player.ape.ApeTagReader
import app.offline.player.ape.BinarySource
import app.offline.player.cue.CueAudioResolver
import app.offline.player.cue.CueParser
import app.offline.player.cue.CueTiming
import app.offline.player.library.AudioFiles
import app.offline.player.library.TrackKeys
import java.io.FileInputStream
import java.nio.ByteBuffer

enum class ScanIssue { CANNOT_OPEN, PERMISSION_LOST, UNREADABLE }

class ScanException(val issue: ScanIssue) : Exception(issue.name)

data class TrackDraft(
    val lookupKey: String,
    val rootId: Long,
    val sourceUri: String,
    val relativePath: String,
    val fileName: String,
    val fileSize: Long,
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
    val modifiedAt: Long,
) {
    fun toEntity(id: Long = 0, missing: Boolean = false): TrackEntity = TrackEntity(
        id = id,
        lookupKey = lookupKey,
        rootId = rootId,
        sourceUri = sourceUri,
        relativePath = relativePath,
        fileName = fileName,
        fileSize = fileSize,
        title = title,
        artist = artist,
        album = album,
        albumArtist = albumArtist,
        trackNumber = trackNumber,
        year = year,
        genre = genre,
        durationMs = durationMs,
        codec = codec,
        sampleRate = sampleRate,
        bitrate = bitrate,
        channels = channels,
        bits = bits,
        cueStartMs = cueStartMs,
        cueEndMs = cueEndMs,
        missing = missing,
        hidden = false,
        artistKey = AudioFiles.artistKey(artist),
        albumKey = AudioFiles.albumKey(album, albumArtist.ifBlank { artist }),
        modifiedAt = modifiedAt,
    )
}

data class ScanBatch(
    val tracks: List<TrackDraft>,
    val survivingSourceUris: Set<String>,
)

class LibraryScanner(private val context: Context) {
    fun scan(rootId: Long, treeUri: Uri): ScanBatch {
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: throw ScanException(ScanIssue.CANNOT_OPEN)
        val listed = mutableListOf<ListedFile>()
        try {
            walk(root, "", listed, depth = 0)
        } catch (error: SecurityException) {
            throw ScanException(ScanIssue.PERMISSION_LOST)
        }
        val audio = listed.filter { AudioFiles.isAudio(it.name) }
        val cues = listed.filter { AudioFiles.isCue(it.name) }
        val audioByPath = LinkedHashMap<String, ListedFile>()
        audio.forEach { audioByPath[it.relativePath] = it }
        val factsCache = HashMap<String, AudioFacts>()
        val consumed = HashSet<String>()
        val drafts = mutableListOf<TrackDraft>()
        for (cue in cues) {
            val bytes = readCue(cue.uri) ?: continue
            val sheet = CueParser.parse(bytes) ?: continue
            for (file in sheet.files) {
                val resolved = CueAudioResolver.resolveBesideCue(
                    cue.relativePath,
                    file.referencedName,
                    audioByPath.keys,
                ) ?: continue
                val audioFile = audioByPath[resolved] ?: continue
                val facts = factsCache.getOrPut(resolved) { readFacts(audioFile) }
                val timed = CueTiming.withEnds(file.tracks, facts.durationMs.takeIf { it > 0 })
                if (timed.isEmpty()) continue
                consumed += resolved
                val album = sheet.albumTitle?.takeIf { it.isNotBlank() } ?: facts.album
                val albumArtist = sheet.albumPerformer?.takeIf { it.isNotBlank() }
                    ?: facts.albumArtist.ifBlank { facts.artist }
                for (track in timed) {
                    val duration = track.durationMs ?: (facts.durationMs - track.startMs).takeIf { it > 0 } ?: 0L
                    drafts += TrackDraft(
                        lookupKey = TrackKeys.cue(rootId, audioFile.uri.toString(), track.startMs),
                        rootId = rootId,
                        sourceUri = audioFile.uri.toString(),
                        relativePath = audioFile.relativePath,
                        fileName = audioFile.name,
                        fileSize = audioFile.size,
                        title = track.title,
                        artist = track.performer?.takeIf { it.isNotBlank() } ?: albumArtist,
                        album = album,
                        albumArtist = albumArtist,
                        trackNumber = track.number,
                        year = sheet.date?.takeIf { it.isNotBlank() } ?: facts.year,
                        genre = sheet.genre?.takeIf { it.isNotBlank() } ?: facts.genre,
                        durationMs = duration,
                        codec = facts.codec,
                        sampleRate = facts.sampleRate,
                        bitrate = facts.bitrate,
                        channels = facts.channels,
                        bits = facts.bits,
                        cueStartMs = track.startMs,
                        cueEndMs = track.endMs,
                        modifiedAt = audioFile.modifiedAt,
                    )
                }
            }
        }
        for (file in audio) {
            if (file.relativePath in consumed) continue
            val facts = factsCache[file.relativePath] ?: readFacts(file)
            drafts += TrackDraft(
                lookupKey = TrackKeys.file(rootId, file.uri.toString()),
                rootId = rootId,
                sourceUri = file.uri.toString(),
                relativePath = file.relativePath,
                fileName = file.name,
                fileSize = file.size,
                title = facts.title.ifBlank { AudioFiles.titleFromName(file.name) },
                artist = facts.artist,
                album = facts.album,
                albumArtist = facts.albumArtist.ifBlank { facts.artist },
                trackNumber = facts.trackNumber,
                year = facts.year,
                genre = facts.genre,
                durationMs = facts.durationMs,
                codec = facts.codec,
                sampleRate = facts.sampleRate,
                bitrate = facts.bitrate,
                channels = facts.channels,
                bits = facts.bits,
                cueStartMs = null,
                cueEndMs = null,
                modifiedAt = file.modifiedAt,
            )
        }
        return ScanBatch(
            tracks = drafts,
            survivingSourceUris = audio.map { it.uri.toString() }.toSet(),
        )
    }

    private fun walk(dir: DocumentFile, relative: String, out: MutableList<ListedFile>, depth: Int) {
        if (depth > 40) return
        val children = dir.listFiles()
        for (child in children) {
            val name = child.name ?: continue
            if (name == "." || name == "..") continue
            val path = if (relative.isEmpty()) name else "$relative/$name"
            when {
                child.isDirectory -> walk(child, path, out, depth + 1)
                child.isFile && (AudioFiles.isAudio(name) || AudioFiles.isCue(name)) -> {
                    out += ListedFile(
                        uri = child.uri,
                        relativePath = path,
                        name = name,
                        size = child.length().coerceAtLeast(0L),
                        modifiedAt = child.lastModified().coerceAtLeast(0L),
                    )
                }
            }
        }
    }

    private fun readCue(uri: Uri): ByteArray? = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val bytes = input.readBytes()
            if (bytes.size > 2_000_000) null else bytes
        }
    } catch (_: Exception) {
        null
    }

    private fun readFacts(file: ListedFile): AudioFacts {
        val fallback = AudioFacts(
            title = AudioFiles.titleFromName(file.name),
            artist = "",
            album = "",
            albumArtist = "",
            trackNumber = 0,
            year = "",
            genre = "",
            durationMs = 0,
            codec = AudioFiles.codecLabel(file.name, null),
            sampleRate = 0,
            bitrate = 0,
            channels = 0,
            bits = 0,
        )
        return try {
            if (AudioFiles.extension(file.name) in APE_EXTENSIONS) {
                readApe(file, fallback)
            } else {
                readContainer(file, fallback)
            }
        } catch (_: Exception) {
            fallback
        }
    }

    private fun readApe(file: ListedFile, fallback: AudioFacts): AudioFacts {
        val descriptor = context.contentResolver.openFileDescriptor(file.uri, "r") ?: return fallback
        descriptor.use { pfd ->
            val source = PfdBinarySource(pfd)
            val info = try {
                ApeFileParser.parse(source)
            } catch (_: ApeParseException) {
                return fallback
            }
            val tags = runCatching { ApeTagReader.read(source) }.getOrNull()
            val durationMs = info.durationUs / 1000L
            val bitrate = estimateBitrate(file.size, durationMs)
            return fallback.copy(
                title = tags?.title?.takeIf { it.isNotBlank() } ?: fallback.title,
                artist = tags?.artist.orEmpty(),
                album = tags?.album.orEmpty(),
                albumArtist = tags?.albumArtist?.takeIf { it.isNotBlank() } ?: tags?.artist.orEmpty(),
                trackNumber = tags?.trackNumber ?: 0,
                year = tags?.year.orEmpty(),
                genre = tags?.genre.orEmpty(),
                durationMs = durationMs,
                codec = "APE",
                sampleRate = info.sampleRate,
                bitrate = bitrate,
                channels = info.channels,
                bits = info.bitsPerSample,
            )
        }
    }

    private fun readContainer(file: ListedFile, fallback: AudioFacts): AudioFacts {
        var mime: String? = null
        var sampleRate = 0
        var channels = 0
        var bits = 0
        var durationUs = 0L
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, file.uri, null)
            for (index in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(index)
                val trackMime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (!trackMime.startsWith("audio/")) continue
                mime = trackMime
                if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                }
                if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                    channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                }
                if (format.containsKey(MediaFormat.KEY_DURATION)) {
                    durationUs = format.getLong(MediaFormat.KEY_DURATION)
                }
                bits = pcmBits(format)
                break
            }
        } catch (_: Exception) {
            // Tags below may still succeed.
        } finally {
            runCatching { extractor.release() }
        }
        val tags = readRetriever(file.uri)
        val durationMs = tags.durationMs.takeIf { it > 0 } ?: (durationUs / 1000L)
        val bitrate = tags.bitrate.takeIf { it > 0 } ?: estimateBitrate(file.size, durationMs)
        return fallback.copy(
            title = tags.title.ifBlank { fallback.title },
            artist = tags.artist,
            album = tags.album,
            albumArtist = tags.albumArtist.ifBlank { tags.artist },
            trackNumber = tags.trackNumber,
            year = tags.year,
            genre = tags.genre,
            durationMs = durationMs,
            codec = AudioFiles.codecLabel(file.name, mime),
            sampleRate = tags.sampleRate.takeIf { it > 0 } ?: sampleRate,
            bitrate = bitrate,
            channels = channels,
            bits = bits,
        )
    }

    private fun readRetriever(uri: Uri): RetrieverTags {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val sampleRate = if (Build.VERSION.SDK_INT >= 31) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            } else {
                0
            }
            RetrieverTags(
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty(),
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty(),
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty(),
                albumArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST).orEmpty(),
                trackNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                    ?.substringBefore('/')
                    ?.trim()
                    ?.toIntOrNull() ?: 0,
                year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR).orEmpty(),
                genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE).orEmpty(),
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0,
                sampleRate = sampleRate,
            )
        } catch (_: Exception) {
            RetrieverTags()
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun pcmBits(format: MediaFormat): Int {
        if (!format.containsKey(MediaFormat.KEY_PCM_ENCODING)) return 0
        val encoding = format.getInteger(MediaFormat.KEY_PCM_ENCODING)
        return when (encoding) {
            android.media.AudioFormat.ENCODING_PCM_8BIT -> 8
            android.media.AudioFormat.ENCODING_PCM_16BIT -> 16
            android.media.AudioFormat.ENCODING_PCM_FLOAT -> 32
            else -> {
                if (Build.VERSION.SDK_INT >= 31 &&
                    (encoding == android.media.AudioFormat.ENCODING_PCM_24BIT_PACKED ||
                        encoding == android.media.AudioFormat.ENCODING_PCM_32BIT)
                ) {
                    if (encoding == android.media.AudioFormat.ENCODING_PCM_32BIT) 32 else 24
                } else {
                    0
                }
            }
        }
    }

    private fun estimateBitrate(size: Long, durationMs: Long): Int {
        if (size <= 0L || durationMs <= 0L) return 0
        val bits = size * 8.0
        val seconds = durationMs / 1000.0
        if (seconds <= 0.0) return 0
        return (bits / seconds).toInt().coerceAtLeast(0)
    }

    private data class ListedFile(
        val uri: Uri,
        val relativePath: String,
        val name: String,
        val size: Long,
        val modifiedAt: Long,
    )

    private data class RetrieverTags(
        val title: String = "",
        val artist: String = "",
        val album: String = "",
        val albumArtist: String = "",
        val trackNumber: Int = 0,
        val year: String = "",
        val genre: String = "",
        val durationMs: Long = 0,
        val bitrate: Int = 0,
        val sampleRate: Int = 0,
    )

    private companion object {
        val APE_EXTENSIONS = setOf("ape", "apl", "mac")
    }
}

private class PfdBinarySource(pfd: ParcelFileDescriptor) : BinarySource {
    private val channel = FileInputStream(pfd.fileDescriptor).channel
    override val length: Long = runCatching { channel.size() }.getOrDefault(pfd.statSize)

    override fun readAt(position: Long, length: Int): ByteArray {
        if (length <= 0) return ByteArray(0)
        val out = ByteArray(length)
        val buffer = ByteBuffer.wrap(out)
        var cursor = position
        while (buffer.hasRemaining()) {
            val read = channel.read(buffer, cursor)
            if (read < 0) throw ApeParseException("unexpected end of file at $cursor")
            if (read == 0) throw ApeParseException("short read at $cursor")
            cursor += read
        }
        return out
    }
}

private data class AudioFacts(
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
)
