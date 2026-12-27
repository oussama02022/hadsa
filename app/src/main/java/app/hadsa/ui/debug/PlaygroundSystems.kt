package app.hadsa.ui.debug

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameMillis
import app.hadsa.R
import app.hadsa.domain.core.Rng
import app.hadsa.domain.motion.Easings
import app.hadsa.domain.motion.Tween
import app.hadsa.domain.particles.Burst
import app.hadsa.domain.particles.ParticleSystem
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.PuzzleStatus
import app.hadsa.domain.puzzle.Press
import app.hadsa.domain.puzzle.SequencePuzzle
import app.hadsa.domain.puzzle.Slide
import app.hadsa.domain.puzzle.SlidePuzzle
import app.hadsa.domain.puzzle.TogglePuzzle

private val demoHints = HintSet("1", "2", "3", "4")

/** الحركة: اختر منحنى واضغط «شغّل» لترى نقطة تتحرك به. */
@Composable
fun MotionSection() {
    val names = listOf("Linear", "OutQuad", "OutCubic", "OutBack", "OutBounce", "OutElastic")
    val easings = listOf(
        Easings.Linear, Easings.OutQuad, Easings.OutCubic, Easings.OutBack, Easings.OutBounce, Easings.OutElastic,
    )
    var pick by remember { mutableIntStateOf(3) }
    var run by remember { mutableIntStateOf(0) }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(run, pick) {
        if (run == 0) return@LaunchedEffect
        val tween = Tween(0f, 1f, 900, easings[pick])
        val start = withFrameMillis { it }
        while (true) {
            val t = withFrameMillis { it } - start
            progress = tween.valueAt(t)
            if (tween.isDone(t)) break
        }
    }
    Text(stringResource(R.string.playground_motion), style = MaterialTheme.typography.titleMedium)
    Text(names[pick])
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { pick = (pick + names.size - 1) % names.size }) { Text("<") }
        OutlinedButton(onClick = { pick = (pick + 1) % names.size }) { Text(">") }
        OutlinedButton(onClick = { run++ }) { Text(stringResource(R.string.playground_play)) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(36.dp)) {
        val dot = 28.dp
        Row(
            Modifier
                .offset(x = (maxWidth - dot) * progress)
                .size(dot)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        ) {}
    }
}

/** الجسيمات: المس المساحة لتنفجر جسيمات (بسقف صلب). */
@Composable
fun ParticlesSection() {
    val system = remember { ParticleSystem(200, Rng(7)) }
    var frame by remember { mutableIntStateOf(0) }
    val color = MaterialTheme.colorScheme.primary
    LaunchedEffect(Unit) {
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            system.step(now - last)
            last = now
            frame++
        }
    }
    Text(stringResource(R.string.playground_particles), style = MaterialTheme.typography.titleMedium)
    @Suppress("UNUSED_EXPRESSION") frame
    Text(stringResource(R.string.playground_particles_count, system.aliveCount, system.capacity))
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(180.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .pointerInput(Unit) {
                detectTapGestures { p -> system.emit(Burst(p.x, p.y, 40)) }
            },
    ) {
        @Suppress("UNUSED_EXPRESSION") frame
        system.forEach { x, y, size, alpha, _ ->
            drawCircle(color.copy(alpha = alpha), radius = size, center = Offset(x, y))
        }
    }
}

/** ألغاز قابلة للّعب من المحركات: مصابيح 4×4، انزلاق 3×3، تسلسل. */
@Composable
fun PuzzlesSection() {
    Text(stringResource(R.string.playground_puzzles), style = MaterialTheme.typography.titleMedium)
    TogglePlay()
    SlidePlay()
    SequencePlay()
}

@Composable
private fun statusText(s: PuzzleStatus): String = when (s) {
    PuzzleStatus.Playing -> stringResource(R.string.playground_status_playing)
    PuzzleStatus.Solved -> stringResource(R.string.playground_status_solved)
    is PuzzleStatus.Failed -> stringResource(R.string.playground_status_failed)
}

@Composable
private fun TogglePlay() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val p = remember(round) { TogglePuzzle(4, 4, listOf(0, 5, 6, 10, 15), demoHints) }
    @Suppress("UNUSED_EXPRESSION") tick
    Text(stringResource(R.string.playground_toggle) + " · " + statusText(p.status))
    for (r in 0 until 4) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (c in 0 until 4) {
                val i = r * 4 + c
                val on = p.isOn(i)
                OutlinedButton(
                    onClick = { p.apply(Press(i)); tick++ },
                    modifier = Modifier.size(56.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                ) { Text(if (on) "●" else "○") }
            }
        }
    }
    OutlinedButton(onClick = { round++ }) { Text(stringResource(R.string.playground_restart)) }
}

@Composable
private fun SlidePlay() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val p = remember(round) { SlidePuzzle(3, 3, listOf(7, 4, 3, 0, 1, 2, 5, 4, 7), demoHints) }
    @Suppress("UNUSED_EXPRESSION") tick
    Text(stringResource(R.string.playground_slide) + " · " + statusText(p.status))
    for (r in 0 until 3) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (c in 0 until 3) {
                val i = r * 3 + c
                val v = p.tileAt(i)
                OutlinedButton(
                    onClick = { p.apply(Slide(i)); tick++ },
                    modifier = Modifier.size(56.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                ) { Text(if (v == 0) "" else v.toString()) }
            }
        }
    }
    OutlinedButton(onClick = { round++ }) { Text(stringResource(R.string.playground_restart)) }
}

@Composable
private fun SequencePlay() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val ids = listOf("1", "2", "3", "4", "5")
    val p = remember(round) { SequencePuzzle(listOf("3", "1", "5", "2", "4", "1"), demoHints) }
    @Suppress("UNUSED_EXPRESSION") tick
    Text(stringResource(R.string.playground_sequence) + " · " + statusText(p.status) + " · " + p.progress + "/" + p.length)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (id in ids) {
            OutlinedButton(
                onClick = { p.apply(id); tick++ },
                modifier = Modifier.size(56.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            ) { Text(id) }
        }
    }
    OutlinedButton(onClick = { round++ }) { Text(stringResource(R.string.playground_restart)) }
}
