package app.hadsa.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.core.EventBus
import app.hadsa.domain.core.GameEvent
import app.hadsa.domain.core.GameSettings
import app.hadsa.domain.reaction.ReactionRouter
import app.hadsa.ui.AndroidReactionSink

/** ردود الفعل: اضغط حدثًا فيهتز هاتفك فعلًا (إن لم تكتمه)، ويُسجَّل الصوت والتأثير المطلوبان. */
@Composable
fun ReactionsSection() {
    val context = LocalContext.current
    var haptics by remember { mutableStateOf(true) }
    var sound by remember { mutableStateOf(true) }
    var reduce by remember { mutableStateOf(false) }
    var log by remember { mutableStateOf("-") }
    val bus = remember { EventBus() }
    DisposableEffect(bus) {
        val sink = AndroidReactionSink(
            context,
            onSound = { log = "sound:$it" },
            onVisual = { k, _, _ -> log = "visual:$k" },
        )
        val router = ReactionRouter(bus, sink, { GameSettings(sound = sound, haptics = haptics, reduceMotion = reduce) })
        router.start()
        onDispose { router.stop() }
    }
    androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.playground_reactions), style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = haptics, onCheckedChange = { haptics = it }); Text(stringResource(R.string.playground_haptics))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = sound, onCheckedChange = { sound = it }); Text(stringResource(R.string.playground_sound))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = reduce, onCheckedChange = { reduce = it }); Text(stringResource(R.string.playground_reduce))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { log = "-"; bus.emit(GameEvent.Touched(0.5f, 0.5f)) }) { Text(stringResource(R.string.playground_ev_touch)) }
            OutlinedButton(onClick = { log = "-"; bus.emit(GameEvent.HintUsed("demo", 1)) }) { Text(stringResource(R.string.playground_ev_hint)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { log = "-"; bus.emit(GameEvent.Solved("demo", 1000)) }) { Text(stringResource(R.string.playground_ev_win)) }
            OutlinedButton(onClick = { log = "-"; bus.emit(GameEvent.Failed("demo", "x")) }) { Text(stringResource(R.string.playground_ev_fail)) }
        }
        Text(stringResource(R.string.playground_last_reaction, log))
        Text(stringResource(R.string.playground_no_audio), style = MaterialTheme.typography.bodySmall)
    }
}
