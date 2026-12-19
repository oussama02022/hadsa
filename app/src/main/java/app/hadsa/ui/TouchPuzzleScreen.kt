package app.hadsa.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.Level
import app.hadsa.domain.Proximity
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.TouchPuzzleState
import app.hadsa.domain.onTap
import app.hadsa.domain.revealHint

@Composable
fun TouchPuzzleScreen(
    level: Level,
    isLast: Boolean,
    onSolved: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    var state by remember(level.id) { mutableStateOf(TouchPuzzleState()) }
    var boxSize by remember(level.id) { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(level.id, state.solved) { if (state.solved) onSolved() }

    val image = remember(level.asset) {
        runCatching {
            context.assets.open(level.asset).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
        }.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(level.text.title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(level.text.instruction, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))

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
                            next.proximity?.let { Haptics.pulse(context, it) }
                        }
                    }
                },
        ) {
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = level.text.title,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            val tap = state.lastTap
            val prox = state.proximity
            if (tap != null && prox != null) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset((tap.first * size.width).toFloat(), (tap.second * size.height).toFloat())
                    val base = size.width * 0.06f
                    drawCircle(color = glowColor(prox).copy(alpha = 0.35f), radius = base * glowScale(prox), center = center)
                    drawCircle(color = glowColor(prox), radius = base * 0.35f, center = center)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        state.proximity?.let {
            Text(stringResource(feedbackText(it)), style = MaterialTheme.typography.titleMedium)
        }

        val shown = level.text.hints.take(state.hintsShown)
        shown.forEach { Text("💡 $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }

        Spacer(Modifier.height(16.dp))
        if (state.solved) {
            Text(level.text.aha, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            Button(onClick = if (isLast) onExit else onNext, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(if (isLast) R.string.all_done_back else R.string.next_level))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onExit) { Text(stringResource(R.string.back)) }
                OutlinedButton(
                    onClick = { state = state.revealHint(level) },
                    enabled = state.hintsShown < level.text.hints.size,
                ) {
                    Text(stringResource(R.string.hint_button, state.hintsShown, level.text.hints.size))
                }
            }
        }
    }
}

private fun glowColor(p: Proximity): Color = when (p) {
    Proximity.FAR -> Color(0xFF4A90D9)
    Proximity.NEAR -> Color(0xFFF2C14E)
    Proximity.CLOSE -> Color(0xFFF08A24)
    Proximity.HIT -> Color(0xFF3DBE6B)
}

private fun glowScale(p: Proximity): Float = when (p) {
    Proximity.FAR -> 1.5f
    Proximity.NEAR -> 2.0f
    Proximity.CLOSE -> 2.6f
    Proximity.HIT -> 3.4f
}

private fun feedbackText(p: Proximity): Int = when (p) {
    Proximity.FAR -> R.string.feedback_far
    Proximity.NEAR -> R.string.feedback_near
    Proximity.CLOSE -> R.string.feedback_close
    Proximity.HIT -> R.string.feedback_found
}
