package app.offline.player.dsp

data class EqPreset(
    val id: String,
    val gains: List<Float>,
)

data class CustomEqPreset(
    val id: String,
    val name: String,
    val gains: List<Float>,
)

object EqCatalog {
    const val BAND_COUNT = 10
    const val MIN_DB = -12f
    const val MAX_DB = 12f
    const val FLAT_ID = "flat"
    const val CUSTOM_ID = "custom"

    val frequenciesHz: FloatArray = floatArrayOf(31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)
    val bandLabels: List<String> = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

    val builtIn: List<EqPreset> = listOf(
        preset(FLAT_ID, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        preset("pop", -1.0f, 0.0f, 1.5f, 3.0f, 2.5f, 0.0f, -1.0f, -1.0f, 1.0f, 2.0f),
        preset("rock", 4.0f, 3.0f, 1.0f, -1.0f, -2.0f, 0.0f, 2.0f, 3.5f, 4.0f, 4.0f),
        preset("classical", 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, -1.0f, -2.0f, -2.5f, -3.0f),
        preset("symphony", 2.0f, 1.5f, 0.5f, 0.0f, 0.0f, 0.0f, 0.5f, 1.5f, 2.5f, 3.0f),
        preset("jazz", 3.0f, 2.0f, 0.0f, 1.0f, -1.0f, -1.0f, 0.0f, 1.5f, 2.5f, 3.0f),
        preset("blues", 2.0f, 3.0f, 2.0f, 0.0f, -1.0f, 0.0f, 1.5f, 2.0f, 2.5f, 2.0f),
        preset("folk", 1.0f, 0.5f, 0.0f, 1.0f, 2.0f, 2.5f, 1.5f, 0.5f, 0.0f, -0.5f),
        preset("acg", -1.0f, 0.0f, 1.0f, 2.0f, 3.0f, 3.5f, 2.5f, 1.0f, 2.0f, 3.0f),
        preset("chinese", 1.0f, 0.0f, -1.0f, 0.0f, 1.5f, 3.0f, 2.5f, 1.0f, 0.5f, 1.0f),
        preset("dance", 5.0f, 4.0f, 1.0f, 0.0f, -1.0f, -2.0f, 0.0f, 2.0f, 3.5f, 4.0f),
        preset("electronic", 4.5f, 3.5f, 0.5f, -1.0f, -1.5f, 0.0f, 1.0f, 2.5f, 4.0f, 4.5f),
        preset("metal", 3.0f, 2.0f, -1.0f, -2.0f, -1.0f, 1.0f, 3.0f, 4.0f, 4.5f, 4.0f),
        preset("hiphop", 5.5f, 4.5f, 1.5f, 1.0f, -1.0f, -1.0f, 0.5f, 1.0f, 2.0f, 2.5f),
        preset("ballad", -1.0f, 0.0f, 1.0f, 2.0f, 2.5f, 2.0f, 1.0f, 0.0f, -0.5f, -1.0f),
        preset("vocal", -2.0f, -1.5f, -1.0f, 0.0f, 2.0f, 3.5f, 3.5f, 2.0f, 0.5f, -1.0f),
        preset("bass", 6.0f, 5.0f, 3.5f, 1.5f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f),
        preset("bass-treble", 5.0f, 4.0f, 2.0f, 0.0f, -1.0f, -1.0f, 0.0f, 2.0f, 4.0f, 5.0f),
        preset("running", 3.0f, 2.5f, 1.0f, 0.0f, 1.0f, 2.0f, 2.5f, 2.0f, 1.5f, 1.0f),
        preset("soft", 2.0f, 1.5f, 1.0f, 0.5f, 0.0f, -0.5f, -1.5f, -2.5f, -3.5f, -4.0f),
    )

    fun builtIn(id: String): EqPreset? = builtIn.firstOrNull { it.id == id }

    fun clampGain(db: Float): Float = db.coerceIn(MIN_DB, MAX_DB)

    fun clampGains(gains: List<Float>): List<Float> {
        val out = MutableList(BAND_COUNT) { 0f }
        for (i in 0 until BAND_COUNT) {
            out[i] = clampGain(gains.getOrElse(i) { 0f })
        }
        return out
    }

    fun matchingPresetId(gains: List<Float>, custom: List<CustomEqPreset>): String {
        val clamped = clampGains(gains)
        builtIn.firstOrNull { sameGains(it.gains, clamped) }?.let { return it.id }
        custom.firstOrNull { sameGains(it.gains, clamped) }?.let { return it.id }
        return CUSTOM_ID
    }

    fun sameGains(a: List<Float>, b: List<Float>): Boolean {
        if (a.size < BAND_COUNT || b.size < BAND_COUNT) return false
        for (i in 0 until BAND_COUNT) {
            if (kotlin.math.abs(a[i] - b[i]) > 0.05f) return false
        }
        return true
    }

    private fun preset(id: String, vararg gains: Float): EqPreset = EqPreset(id, gains.toList())
}

data class ReverbEnvironment(
    val id: String,
    val roomSize: Float,
    val damping: Float,
    val wet: Float,
    val preDelayMs: Float,
    val width: Float,
)

object ReverbCatalog {
    const val NONE_ID = "none"

    val all: List<ReverbEnvironment> = listOf(
        ReverbEnvironment(NONE_ID, 0f, 0f, 0f, 0f, 1f),
        ReverbEnvironment("small-room", 0.42f, 0.55f, 0.22f, 4f, 0.7f),
        ReverbEnvironment("living-room", 0.55f, 0.48f, 0.28f, 8f, 0.85f),
        ReverbEnvironment("studio", 0.28f, 0.62f, 0.16f, 2f, 0.55f),
        ReverbEnvironment("jazz-club", 0.62f, 0.42f, 0.32f, 12f, 0.9f),
        ReverbEnvironment("large-hall", 0.78f, 0.36f, 0.38f, 22f, 1f),
        ReverbEnvironment("concert-hall", 0.84f, 0.32f, 0.40f, 28f, 1f),
        ReverbEnvironment("symphony-hall", 0.88f, 0.28f, 0.42f, 34f, 1f),
        ReverbEnvironment("cathedral", 0.93f, 0.22f, 0.48f, 42f, 1f),
        ReverbEnvironment("vocal-plate", 0.70f, 0.18f, 0.36f, 6f, 0.8f),
        ReverbEnvironment("spring", 0.66f, 0.12f, 0.34f, 3f, 0.65f),
        ReverbEnvironment("club", 0.58f, 0.40f, 0.30f, 10f, 0.95f),
        ReverbEnvironment("arena", 0.90f, 0.34f, 0.44f, 48f, 1f),
        ReverbEnvironment("bathroom", 0.50f, 0.10f, 0.40f, 3f, 0.6f),
        ReverbEnvironment("tunnel", 0.86f, 0.58f, 0.46f, 55f, 0.75f),
    )

    fun find(id: String): ReverbEnvironment = all.firstOrNull { it.id == id } ?: all.first()
}
