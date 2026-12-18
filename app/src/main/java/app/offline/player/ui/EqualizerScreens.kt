package app.offline.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.offline.player.dsp.AudioEffectsState
import app.offline.player.dsp.EqCatalog
import app.offline.player.dsp.EqualizerDsp
import app.offline.player.dsp.ReverbCatalog
import java.util.Locale

@Composable
fun EqualizerScreen(viewModel: PlayerViewModel) {
    val s = LocalStrings.current
    val effects by viewModel.effects.collectAsStateWithLifecycle()
    var saving by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        EffectTopBar(title = s.equalizer, onBack = viewModel::back) {
            Switch(checked = effects.eqEnabled, onCheckedChange = viewModel::setEqEnabled)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(onClick = { viewModel.open(Page.EqPresets) }) {
                Text(presetDisplay(effects, s) + "  >", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = { saving = true }) { Text(s.save) }
            TextButton(onClick = viewModel::resetEqualizer) { Text(s.reset) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { viewModel.open(Page.Environment) }) {
                Text(s.environmentEffects + "  >", maxLines = 1)
            }
        }
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        ) {
            Column(
                Modifier.width(42.dp).fillMaxHeight().padding(top = 18.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text(s.dbPlus12, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(s.dbZero, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(s.dbMinus12, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            EqCatalog.bandLabels.forEachIndexed { index, label ->
                BandColumn(
                    label = label,
                    gain = effects.gains.getOrElse(index) { 0f },
                    onGain = { viewModel.setEqBand(index, it) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
        FrequencyCurve(
            gains = effects.gains,
            modifier = Modifier.fillMaxWidth().height(132.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            showBandValues = true,
        )
    }
    if (saving) {
        SavePresetDialog(
            onDismiss = { saving = false },
            onSave = { name ->
                if (viewModel.saveCustomPreset(name)) saving = false
            },
        )
    }
}

@Composable
fun EqPresetScreen(viewModel: PlayerViewModel) {
    val s = LocalStrings.current
    val effects by viewModel.effects.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        EffectTopBar(title = s.equalizer, onBack = viewModel::back)
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                PresetRow(
                    name = s.presetLabel(EqCatalog.FLAT_ID),
                    gains = EqCatalog.builtIn(EqCatalog.FLAT_ID)!!.gains,
                    selected = effects.presetId == EqCatalog.FLAT_ID,
                    onClick = { viewModel.applyEqPreset(EqCatalog.FLAT_ID) },
                )
            }
            if (effects.customPresets.isNotEmpty()) {
                item { SectionLabel(s.customPresets) }
                items(effects.customPresets, key = { it.id }) { preset ->
                    PresetRow(
                        name = preset.name,
                        gains = preset.gains,
                        selected = effects.presetId == preset.id,
                        onClick = { viewModel.applyEqPreset(preset.id) },
                        onDelete = { viewModel.deleteCustomPreset(preset.id) },
                    )
                }
            }
            item { SectionLabel(s.builtInPresets) }
            items(EqCatalog.builtIn.filter { it.id != EqCatalog.FLAT_ID }, key = { it.id }) { preset ->
                PresetRow(
                    name = s.presetLabel(preset.id),
                    gains = preset.gains,
                    selected = effects.presetId == preset.id,
                    onClick = { viewModel.applyEqPreset(preset.id) },
                )
            }
        }
    }
}

@Composable
fun EnvironmentScreen(viewModel: PlayerViewModel) {
    val s = LocalStrings.current
    val effects by viewModel.effects.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        EffectTopBar(title = s.environmentEffects, onBack = viewModel::back)
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(s.reverbIntensity, style = MaterialTheme.typography.titleMedium)
            Slider(
                value = effects.reverbIntensity,
                onValueChange = viewModel::setReverbIntensity,
                valueRange = 0f..1f,
            )
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(ReverbCatalog.all, key = { it.id }) { environment ->
                val selected = effects.environmentId == environment.id
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setEnvironment(environment.id) }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.environmentLabel(environment.id), style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.environmentHint(environment.id),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (selected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = s.selected, tint = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }
        }
    }
}

@Composable
private fun EffectTopBar(title: String, onBack: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    val s = LocalStrings.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
        }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
private fun BandColumn(label: String, gain: Float, onGain: (Float) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            String.format(Locale.US, "%+.1f", gain),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 10.sp,
            maxLines = 1,
        )
        VerticalGainSlider(
            value = gain,
            onValue = onGain,
            modifier = Modifier.weight(1f).width(28.dp),
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VerticalGainSlider(value: Float, onValue: (Float) -> Unit, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outline
    var heightPx by remember { mutableFloatStateOf(1f) }
    fun gainAt(y: Float): Float {
        val fraction = (1f - (y / heightPx).coerceIn(0f, 1f))
        val raw = EqCatalog.MIN_DB + fraction * (EqCatalog.MAX_DB - EqCatalog.MIN_DB)
        return EqCatalog.clampGain((raw * 2f).toInt() / 2f)
    }
    Canvas(
        modifier
            .pointerInput(Unit) {
                detectTapGestures { offset -> onValue(gainAt(offset.y)) }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> onValue(gainAt(offset.y)) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        onValue(gainAt(change.position.y))
                    },
                )
            },
    ) {
        heightPx = size.height
        val x = size.width / 2f
        val zeroY = size.height * (EqCatalog.MAX_DB / (EqCatalog.MAX_DB - EqCatalog.MIN_DB))
        val valueY = size.height * ((EqCatalog.MAX_DB - value) / (EqCatalog.MAX_DB - EqCatalog.MIN_DB))
        drawLine(track, Offset(x, 0f), Offset(x, size.height), strokeWidth = 4f, cap = StrokeCap.Round)
        drawLine(accent, Offset(x, zeroY), Offset(x, valueY), strokeWidth = 6f, cap = StrokeCap.Round)
        drawCircle(accent, radius = 11f, center = Offset(x, valueY))
        drawCircle(Color.White, radius = 5f, center = Offset(x, valueY))
    }
}

@Composable
fun FrequencyCurve(
    gains: List<Float>,
    modifier: Modifier = Modifier,
    showBandValues: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    val curve = remember(gains) { EqualizerDsp.curve(gains) }
    Column(modifier) {
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val mid = size.height / 2f
            drawLine(grid, Offset(0f, mid), Offset(size.width, mid), strokeWidth = 2f)
            val path = Path()
            curve.forEachIndexed { index, db ->
                val x = size.width * index / (curve.size - 1).coerceAtLeast(1)
                val y = mid - (db / 18f) * (size.height / 2f)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, accent, style = Stroke(width = 4f, cap = StrokeCap.Round))
        }
        if (showBandValues) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                gains.forEach { gain ->
                    Text(
                        String.format(Locale.US, "%+.0f", gain),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetRow(
    name: String,
    gains: List<Float>,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val s = LocalStrings.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(Icons.Filled.CheckCircle, contentDescription = s.selected, tint = MaterialTheme.colorScheme.primary)
        } else {
            Spacer(Modifier.width(24.dp))
        }
        Text(name, modifier = Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        FrequencyCurve(gains = gains, modifier = Modifier.width(92.dp).height(36.dp))
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = s.deletePreset)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SavePresetDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.savePreset) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(s.presetName) },
            )
        },
        confirmButton = { TextButton(onClick = { onSave(name) }) { Text(s.save) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}

fun presetDisplay(state: AudioEffectsState, strings: app.offline.player.i18n.AppStrings): String {
    state.customPresets.firstOrNull { it.id == state.presetId }?.let { return it.name }
    return strings.presetLabel(state.presetId)
}
