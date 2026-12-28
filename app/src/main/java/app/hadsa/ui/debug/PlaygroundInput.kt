package app.hadsa.ui.debug

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.input.Gesture
import app.hadsa.domain.input.GestureRecognizer
import app.hadsa.domain.input.HitTarget
import app.hadsa.domain.input.HitTest
import kotlin.math.roundToInt

private const val LOG_SIZE = 6

private fun Gesture.label(): String = when (this) {
    is Gesture.Tap -> "Tap (${x.roundToInt()}, ${y.roundToInt()})"
    is Gesture.LongPress -> "LongPress (${x.roundToInt()}, ${y.roundToInt()})"
    is Gesture.DragStart -> "DragStart"
    is Gesture.DragMove -> "DragMove (${dx.roundToInt()}, ${dy.roundToInt()})"
    is Gesture.DragEnd -> "DragEnd"
    is Gesture.Swipe -> "Swipe $dir ${speedPxPerSec.roundToInt()} px/s"
}

/**
 * قسم الإدخال: مساحة تغذّي `GestureRecognizer` الحقيقي بلمسك وتعرض آخر الإيماءات،
 * وفيها دائرة تتبع السحب، وثلاثة أهداف صغيرة يوسّعها `HitTest` إلى 48dp (جرّب لمس ما حولها).
 */
@Composable
fun InputSection() {
    val density = LocalDensity.current.density
    val recognizer = remember { GestureRecognizer() }
    val log = remember { mutableStateListOf<String>() }
    var drag by remember { mutableStateOf(Offset.Zero) }
    var base by remember { mutableStateOf(Offset.Zero) }
    var hitId by remember { mutableStateOf<String?>(null) }

    // قائمة الأهداف بالبكسل: تُملأ حين يُعرف حجم المساحة.
    var areaW by remember { mutableStateOf(0f) }
    var areaH by remember { mutableStateOf(0f) }
    val targets = remember(areaW, areaH) {
        listOf(
            HitTarget("A", areaW * 0.2f, areaH * 0.2f, 16f * density, 16f * density),
            HitTarget("B", areaW * 0.5f, areaH * 0.2f, 16f * density, 16f * density),
            HitTarget("C", areaW * 0.8f, areaH * 0.2f, 16f * density, 16f * density),
        )
    }

    fun feed(gestures: List<Gesture>) {
        for (g in gestures) {
            log.add(0, g.label())
            while (log.size > LOG_SIZE) log.removeAt(log.size - 1)
            when (g) {
                is Gesture.Tap -> hitId = HitTest.hit(g.x, g.y, targets, HitTest.minTouchPx(density))
                is Gesture.DragMove -> drag = Offset(base.x + g.dx, base.y + g.dy)
                is Gesture.DragEnd -> base = drag
                else -> Unit
            }
        }
    }

    // الضغط المطوّل يحتاج «نبضة» زمن؛ نمرّر ساعة النظام كل إطار.
    LaunchedEffect(Unit) {
        while (true) {
            androidx.compose.runtime.withFrameMillis { feed(recognizer.tick(SystemClock.uptimeMillis())) }
        }
    }

    Column {
        Text(stringResource(R.string.playground_input), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.playground_input_hint))
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(Color(0xFF2D1B69))
                .pointerInput(Unit) {
                    areaW = size.width.toFloat()
                    areaH = size.height.toFloat()
                    awaitEachGesture {
                        val first = awaitFirstDown()
                        feed(recognizer.down(first.position.x, first.position.y, first.uptimeMillis))
                        first.consume()
                        var pressed = true
                        while (pressed) {
                            val change = awaitPointerEvent().changes.first()
                            if (change.pressed) {
                                feed(recognizer.move(change.position.x, change.position.y, change.uptimeMillis))
                            } else {
                                feed(recognizer.up(change.position.x, change.position.y, change.uptimeMillis))
                                pressed = false
                            }
                            change.consume()
                        }
                    }
                },
        ) {
            for (t in targets) {
                val on = hitId == t.id
                Box(
                    Modifier
                        .offset { IntOffset((t.cx - t.w / 2).roundToInt(), (t.cy - t.h / 2).roundToInt()) }
                        .size(16.dp)
                        .background(if (on) Color(0xFF2EC4B6) else Color(0xFFFFD166), CircleShape),
                )
            }
            Box(
                Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset(drag.x.roundToInt(), drag.y.roundToInt()) }
                    .size(56.dp)
                    .background(Color(0xFF8A3FA8), CircleShape),
            )
        }
        Text(stringResource(R.string.playground_input_hit, hitId ?: "—"))
        for (line in log) Text(line)
    }
}
