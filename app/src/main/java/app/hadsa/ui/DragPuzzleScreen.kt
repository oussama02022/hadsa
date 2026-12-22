package app.hadsa.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import app.hadsa.domain.DRAG_PICK_RADIUS
import app.hadsa.domain.DragPuzzleState
import app.hadsa.domain.Level
import app.hadsa.domain.Proximity
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.drop
import app.hadsa.domain.moveTo
import app.hadsa.domain.revealHint
import app.hadsa.domain.startDrag

private val ITEM_COLORS = listOf(Color(0xFF1F3A5F), Color(0xFF8E3B46), Color(0xFF2E7D5B), Color(0xFF6A4C93))

@Composable
fun DragPuzzleScreen(
    level: Level,
    isLast: Boolean,
    onSolved: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit,
) {
    val pulse = rememberHaptics()
    val spec = requireNotNull(level.drag)
    var state by remember(level.id) { mutableStateOf(DragPuzzleState.initial(level)) }
    var boxSize by remember(level.id) { mutableStateOf(IntSize.Zero) }
    val image = rememberLevelImage(level.asset)

    LaunchedEffect(level.id, state.solved) { if (state.solved) onSolved() }

    fun update(next: DragPuzzleState) {
        if (next.proximity != state.proximity) next.proximity?.let { pulse(it) }
        state = next
    }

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
                    fun norm(o: Offset) = TouchLogic.normalizedTouch(
                        o.x.coerceIn(0f, boxSize.width.toFloat()), o.y.coerceIn(0f, boxSize.height.toFloat()),
                        boxSize.width.toFloat(), boxSize.height.toFloat(),
                    )
                    detectDragGestures(
                        onDragStart = { o -> norm(o)?.let { update(state.startDrag(level, it.first, it.second)) } },
                        onDrag = { change, _ ->
                            change.consume()
                            norm(change.position)?.let { update(state.moveTo(level, it.first, it.second)) }
                        },
                        onDragEnd = { update(state.drop(level)) },
                        onDragCancel = { update(state.drop(level)) },
                    )
                },
        ) {
            if (image != null) {
                Image(bitmap = image, contentDescription = level.text.title, modifier = Modifier.fillMaxSize())
            } else {
                ImagePlaceholder()
            }
            // T-219: كائن Paint واحد يُعاد استعماله بدل إنشائه في كل إطار.
            val paint = remember {
                Paint().apply {
                    textAlign = Paint.Align.CENTER
                    color = android.graphics.Color.WHITE
                    isAntiAlias = true
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // الخانات: مخطط خفيف، ويتوهج الهدف الصحيح للعنصر الجاري سحبه حسب القرب.
                val draggingId = state.dragging
                spec.slots.forEach { slot ->
                    val c = Offset((slot.circle.x * w).toFloat(), (slot.circle.y * h).toFloat())
                    val r = (slot.circle.radius * w).toFloat()
                    val active = draggingId != null && slot.accepts == draggingId
                    val color = if (active) glowColor(state.proximity ?: Proximity.FAR) else Color.White.copy(alpha = 0.6f)
                    drawCircle(color = color, radius = r, center = c, style = Stroke(width = if (active) 8f else 3f))
                }
                // العناصر: دوائر ملوّنة مرقّمة (مؤقتة حتى تتوفر رسوم حقيقية).
                paint.textSize = (DRAG_PICK_RADIUS * w * 0.9).toFloat()
                spec.items.forEachIndexed { i, item ->
                    val pos = state.positions.getValue(item.id)
                    val c = Offset((pos.first * w).toFloat(), (pos.second * h).toFloat())
                    val r = (DRAG_PICK_RADIUS * w * 0.8).toFloat()
                    val placed = item.id in state.placed
                    drawCircle(color = ITEM_COLORS[i % ITEM_COLORS.size].copy(alpha = if (placed) 0.6f else 1f), radius = r, center = c)
                    // T-217: التسمية من المرحلة إن وُجدت، وإلا رقم العنصر؛ التسميات الأطول تُصغَّر لتبقى داخل الدائرة.
                    val label = level.text.itemLabels[item.id] ?: "${i + 1}"
                    val baseSize = (DRAG_PICK_RADIUS * w * 0.9).toFloat()
                    paint.textSize = if (label.length > 2) baseSize * 2f / label.length else baseSize
                    drawContext.canvas.nativeCanvas.drawText(label, c.x, c.y + paint.textSize / 3f, paint)
                }
            }
        }
    }
}
