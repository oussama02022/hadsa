package app.hadsa.ui.debug

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.ui.HadsaDialog
import app.hadsa.ui.HadsaPanel
import app.hadsa.domain.core.EventBus
import app.hadsa.domain.core.GameEvent
import app.hadsa.domain.core.GameSettings
import app.hadsa.domain.core.MemoryStore
import app.hadsa.domain.core.Rng
import app.hadsa.domain.core.VersionedSave

/**
 * ساحة التجربة (debug فقط): شاشة لكل نظام من النواة تُري سلوكه الحقيقي على الهاتف.
 * كل نظام جديد يضيف قسمًا هنا قبل أن يُعتمد.
 */
@Composable
fun PlaygroundScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.playground_title), style = MaterialTheme.typography.headlineSmall)
        RngSection()
        BusSection()
        SaveSection()
        ReactionsSection()
        MotionSection()
        ParticlesSection()
        PuzzlesSection()
        EnginesSection()
        PanelsSection()
        InputSection()
        OutlinedButton(onClick = onBack) { Text(stringResource(R.string.back)) }
    }
}

@Composable
private fun RngSection() {
    var seed by remember { mutableIntStateOf(1) }
    val numbers = remember(seed) { Rng(seed.toLong()).let { r -> List(8) { r.nextInt(100) } } }
    val shuffled = remember(seed) { Rng(seed.toLong()).shuffled((1..8).toList()) }
    Text(stringResource(R.string.playground_rng), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.playground_seed, seed))
    Text(numbers.joinToString("  "))
    Text(shuffled.joinToString("  "))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { seed -= 1 }) { Text("-1") }
        OutlinedButton(onClick = { seed += 1 }) { Text("+1") }
    }
    Text(stringResource(R.string.playground_rng_hint), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun BusSection() {
    val bus = remember { EventBus() }
    var taps by remember { mutableIntStateOf(0) }
    var hints by remember { mutableIntStateOf(0) }
    DisposableEffect(bus) {
        val a = bus.on<GameEvent.Touched> { taps++ }
        val b = bus.on<GameEvent.HintUsed> { hints += it.tier }
        onDispose { a.cancel(); b.cancel() }
    }
    Text(stringResource(R.string.playground_bus), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.playground_bus_counts, taps, hints, bus.listenerCount()))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { bus.emit(GameEvent.Touched(0.5f, 0.5f)) }) {
            Text(stringResource(R.string.playground_emit_touch))
        }
        OutlinedButton(onClick = { bus.emit(GameEvent.HintUsed("demo", 2)) }) {
            Text(stringResource(R.string.playground_emit_hint))
        }
    }
}

@Composable
private fun SaveSection() {
    val store = remember { MemoryStore() }
    val save = remember { VersionedSave(store, 1) }
    var settings by remember {
        mutableStateOf(GameSettings.fromMap(save.load()))
    }
    fun update(next: GameSettings) {
        settings = next
        for ((k, v) in next.toMap()) save.write(k, v)
    }
    Text(stringResource(R.string.playground_save), style = MaterialTheme.typography.titleMedium)
    ToggleRow(stringResource(R.string.playground_sound), settings.sound) { update(settings.copy(sound = it)) }
    ToggleRow(stringResource(R.string.playground_haptics), settings.haptics) { update(settings.copy(haptics = it)) }
    ToggleRow(stringResource(R.string.playground_reduce), settings.reduceMotion) { update(settings.copy(reduceMotion = it)) }
    Text(stringResource(R.string.playground_reloaded, GameSettings.fromMap(VersionedSave(store, 1).load()).toMap().toString()))
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Switch(checked = value, onCheckedChange = onChange)
        Text(label)
    }
}

@Composable
private fun PanelsSection() {
    var open by remember { mutableStateOf(false) }
    var confirmed by remember { mutableIntStateOf(0) }
    Text(stringResource(R.string.playground_panels), style = MaterialTheme.typography.titleMedium)
    HadsaPanel(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.playground_panel_text), color = androidx.compose.ui.graphics.Color(0xFFFFF3D6))
        Text(stringResource(R.string.playground_panel_confirms, confirmed), color = androidx.compose.ui.graphics.Color(0xFFFFD166))
    }
    OutlinedButton(onClick = { open = true }) { Text(stringResource(R.string.playground_open_dialog)) }
    if (open) {
        HadsaDialog(
            title = stringResource(R.string.playground_dialog_title),
            body = stringResource(R.string.playground_dialog_body),
            confirmText = stringResource(R.string.playground_dialog_ok),
            dismissText = stringResource(R.string.playground_dialog_cancel),
            onConfirm = { confirmed += 1; open = false },
            onDismiss = { open = false },
        )
    }
}
