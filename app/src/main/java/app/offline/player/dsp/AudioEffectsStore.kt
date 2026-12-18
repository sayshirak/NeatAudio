package app.offline.player.dsp

import android.content.Context

interface AudioEffectsStore {
    fun read(): AudioEffectsState
    fun write(state: AudioEffectsState)
}

class MemoryAudioEffectsStore(initial: AudioEffectsState = AudioEffectsState()) : AudioEffectsStore {
    private var state = sanitize(initial)

    override fun read(): AudioEffectsState = state

    override fun write(state: AudioEffectsState) {
        this.state = sanitize(state)
    }
}

class AudioEffectsPreferences(context: Context) : AudioEffectsStore {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun read(): AudioEffectsState = sanitize(
        AudioEffectsState(
            eqEnabled = prefs.getBoolean(KEY_EQ, false),
            gains = decodeGains(prefs.getString(KEY_GAINS, null)),
            presetId = prefs.getString(KEY_PRESET, EqCatalog.FLAT_ID) ?: EqCatalog.FLAT_ID,
            environmentId = prefs.getString(KEY_ENV, ReverbCatalog.NONE_ID) ?: ReverbCatalog.NONE_ID,
            reverbIntensity = prefs.getFloat(KEY_INTENSITY, 0.45f),
            customPresets = decodeCustom(prefs.getString(KEY_CUSTOM, null)),
        ),
    )

    override fun write(state: AudioEffectsState) {
        val clean = sanitize(state)
        prefs.edit()
            .putBoolean(KEY_EQ, clean.eqEnabled)
            .putString(KEY_GAINS, encodeGains(clean.gains))
            .putString(KEY_PRESET, clean.presetId)
            .putString(KEY_ENV, clean.environmentId)
            .putFloat(KEY_INTENSITY, clean.reverbIntensity)
            .putString(KEY_CUSTOM, encodeCustom(clean.customPresets))
            .apply()
    }

    companion object {
        const val FILE = "audio_effects"
        private const val KEY_EQ = "eq_enabled"
        private const val KEY_GAINS = "gains"
        private const val KEY_PRESET = "preset"
        private const val KEY_ENV = "environment"
        private const val KEY_INTENSITY = "reverb_intensity"
        private const val KEY_CUSTOM = "custom_presets"
    }
}

fun sanitize(state: AudioEffectsState): AudioEffectsState {
    val gains = EqCatalog.clampGains(state.gains)
    val custom = state.customPresets.mapNotNull { preset ->
        val name = preset.name.trim()
        if (preset.id.isBlank() || name.isEmpty()) null
        else preset.copy(name = name.take(40), gains = EqCatalog.clampGains(preset.gains))
    }
    val environment = ReverbCatalog.find(state.environmentId).id
    val preset = state.presetId.ifBlank { EqCatalog.matchingPresetId(gains, custom) }
    return state.copy(
        gains = gains,
        presetId = preset,
        environmentId = environment,
        reverbIntensity = state.reverbIntensity.coerceIn(0f, 1f),
        customPresets = custom,
    )
}

fun encodeGains(gains: List<Float>): String = EqCatalog.clampGains(gains).joinToString(",") { "%.2f".format(java.util.Locale.US, it) }

fun decodeGains(raw: String?): List<Float> {
    if (raw.isNullOrBlank()) return List(EqCatalog.BAND_COUNT) { 0f }
    val parts = raw.split(',')
    return EqCatalog.clampGains(parts.map { it.toFloatOrNull() ?: 0f })
}

fun encodeCustom(presets: List<CustomEqPreset>): String =
    presets.joinToString("\n") { preset ->
        listOf(escape(preset.id), escape(preset.name), encodeGains(preset.gains)).joinToString("\t")
    }

fun decodeCustom(raw: String?): List<CustomEqPreset> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.lineSequence().mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size != 3) return@mapNotNull null
        val id = unescape(parts[0])
        val name = unescape(parts[1]).trim()
        if (id.isBlank() || name.isEmpty()) null
        else CustomEqPreset(id, name.take(40), decodeGains(parts[2]))
    }.toList()
}

private fun escape(value: String): String =
    value.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")

private fun unescape(value: String): String {
    val out = StringBuilder()
    var i = 0
    while (i < value.length) {
        val c = value[i]
        if (c == '\\' && i + 1 < value.length) {
            when (value[i + 1]) {
                't' -> out.append('\t')
                'n' -> out.append('\n')
                '\\' -> out.append('\\')
                else -> out.append(value[i + 1])
            }
            i += 2
        } else {
            out.append(c)
            i += 1
        }
    }
    return out.toString()
}

class AudioEffectsController(
    private val store: AudioEffectsStore,
    val engine: EffectEngine = EffectEngine(),
) {
    private val listeners = mutableListOf<(AudioEffectsState) -> Unit>()

    init {
        engine.update(store.read())
    }

    fun state(): AudioEffectsState = store.read()

    fun update(transform: (AudioEffectsState) -> AudioEffectsState): AudioEffectsState {
        val next = sanitize(transform(store.read()))
        store.write(next)
        engine.update(next)
        listeners.toList().forEach { it(next) }
        return next
    }

    fun observe(listener: (AudioEffectsState) -> Unit) {
        listeners += listener
    }
}
