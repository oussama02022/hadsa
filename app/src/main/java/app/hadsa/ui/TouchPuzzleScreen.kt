package app.hadsa.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import app.hadsa.domain.Level
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.TouchPuzzleState
import app.hadsa.ui.scene.LocalReduceMotion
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
    val pulse = rememberHaptics()
    var state by remember(level.id) { mutableStateOf(TouchPuzzleState()) }
    var boxSize by remember(level.id) { mutableStateOf(IntSize.Zero) }
    val image = rememberLevelImage(level.asset)
    val pulseScale by rememberGlowPulse()
    val appear = remember { Animatable(1f) }
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(state.lastTap) {
        if (state.lastTap != null) {
            appear.snapTo(0.3f)
            if (!reduceMotion) appear.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) else appear.snapTo(1f)
        }
    }

    LaunchedEffect(level.id, state.solved) { if (state.solved) onSolved() }

    PuzzleScaffold(
        level = level,
        proximity = state.proximity,
        message = null,
        hintsShown = state.hintsShown,
        solved = state.solved,
        isLast = isLast,
        onRevealHint = { state = state.revealHint(level) },
        onNext = onNext,
        onExit = onExit,
    ) { boardModifier ->
        Box(
            modifier = boardModifier
                .onSizeChanged { boxSize = it }
                .pointerInput(level.id) {
                    detectTapGestures { offset ->
                        val n = TouchLogic.normalizedTouch(
                            offset.x, offset.y, boxSize.width.toFloat(), boxSize.height.toFloat(),
                        ) ?: return@detectTapGestures
                        val next = state.onTap(level, n.first, n.second)
                        if (next !== state) {
                            state = next
                            next.proximity?.let { pulse(it) }
                        }
                    }
                },
        ) {
            if (image != null) {
                Image(bitmap = image, contentDescription = level.text.title, modifier = Modifier.fillMaxSize())
            } else {
                ImagePlaceholder()
            }
            val tap = state.lastTap
            val prox = state.proximity
            if (tap != null && prox != null) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset((tap.first * size.width).toFloat(), (tap.second * size.height).toFloat())
                    val base = size.width * 0.06f
                    drawCircle(color = glowColor(prox).copy(alpha = 0.35f), radius = base * glowScale(prox) * appear.value * pulseScale, center = center)
                    drawCircle(color = glowColor(prox), radius = base * 0.35f, center = center)
                }
            }
        }
    }
}
