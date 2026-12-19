package app.hadsa.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.DoubtPuzzleState
import app.hadsa.domain.DoubtTap
import app.hadsa.domain.Level
import app.hadsa.domain.Proximity
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.onTap
import app.hadsa.domain.revealHint

private fun nudgeText(key: String): Int = when (key) {
    "close_to_camera" -> R.string.doubt_nudge_close_to_camera
    "switch_dead" -> R.string.doubt_nudge_switch_dead
    "all_wrong" -> R.string.doubt_nudge_all_wrong
    else -> R.string.doubt_nudge_generic
}

@Composable
fun DoubtPuzzleScreen(
    level: Level,
    isLast: Boolean,
    onSolved: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    var state by remember(level.id) { mutableStateOf(DoubtPuzzleState()) }
    var boxSize by remember(level.id) { mutableStateOf(IntSize.Zero) }
    val image = rememberLevelImage(level.asset)

    LaunchedEffect(level.id, state.solved) { if (state.solved) onSolved() }

    val result = state.lastResult
    val message = when (result) {
        is DoubtTap.Decoy -> stringResource(nudgeText(result.nudge))
        DoubtTap.Miss -> stringResource(R.string.doubt_miss)
        DoubtTap.Answer -> stringResource(R.string.feedback_found)
        null -> null
    }

    PuzzleScaffold(
        level = level,
        proximity = null,
        message = message,
        hintsShown = state.hintsShown,
        solved = state.solved,
        isLast = isLast,
        onRevealHint = { state = state.revealHint(level) },
        onNext = onNext,
        onExit = onExit,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(level.aspect.toFloat())
                .onSizeChanged { boxSize = it }
                .pointerInput(level.id) {
                    detectTapGestures { offset ->
                        val n = TouchLogic.normalizedTouch(
                            offset.x, offset.y, boxSize.width.toFloat(), boxSize.height.toFloat(),
                        ) ?: return@detectTapGestures
                        val next = state.onTap(level, n.first, n.second)
                        if (next !== state) {
                            state = next
                            // اهتزاز نجاح فقط؛ الفخ والخطأ لا يهتزان حتى لا يبدوان عقوبة.
                            if (next.solved) Haptics.pulse(context, Proximity.HIT)
                        }
                    }
                },
        ) {
            if (image != null) {
                Image(bitmap = image, contentDescription = level.text.title, modifier = Modifier.fillMaxSize())
            }
            val tap = state.lastTap
            if (tap != null && result != null) {
                val color = when (result) {
                    DoubtTap.Answer -> Color(0xFF3DBE6B)
                    is DoubtTap.Decoy -> Color(0xFFF2C14E)
                    DoubtTap.Miss -> Color(0xFF4A90D9)
                }
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset((tap.first * size.width).toFloat(), (tap.second * size.height).toFloat())
                    val base = size.width * 0.06f
                    drawCircle(color = color.copy(alpha = 0.35f), radius = base * 1.8f, center = center)
                    drawCircle(color = color, radius = base * 0.35f, center = center)
                }
            }
        }
    }
}
