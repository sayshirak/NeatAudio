package app.offline.player.library

data class TrackSnapshot(
    val key: String,
    val sourceUri: String,
    val missing: Boolean,
)

data class ReconcilePlan(
    val upsertKeys: Set<String>,
    val markMissingKeys: Set<String>,
    val deleteKeys: Set<String>,
)

/**
 * A rescan must not delete a row just because the file moved. Rows whose source
 * disappeared stay, flagged missing, until the listener removes them. Rows whose
 * file is still there but which are no longer the library representation (a whole
 * album file replaced by its CUE tracks, or the reverse) are deleted.
 */
object LibraryReconcile {
    fun plan(
        previous: List<TrackSnapshot>,
        scanned: List<TrackSnapshot>,
        survivingSourceUris: Set<String>,
    ): ReconcilePlan {
        val scannedKeys = scanned.map { it.key }.toSet()
        val markMissing = linkedSetOf<String>()
        val delete = linkedSetOf<String>()
        for (old in previous) {
            if (old.key in scannedKeys) continue
            if (old.sourceUri in survivingSourceUris) {
                delete += old.key
            } else {
                markMissing += old.key
            }
        }
        return ReconcilePlan(
            upsertKeys = scannedKeys,
            markMissingKeys = markMissing,
            deleteKeys = delete,
        )
    }

    fun removableMissingKeys(tracks: List<TrackSnapshot>): Set<String> =
        tracks.filter { it.missing }.map { it.key }.toSet()
}

object TrackKeys {
    fun file(rootId: Long, sourceUri: String): String = "$rootId|$sourceUri|#file"

    fun cue(rootId: Long, sourceUri: String, startMs: Long): String = "$rootId|$sourceUri|#cue#$startMs"
}
