package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.EyesFollowLogic
import app.hadsa.domain.scene.EyesFollowSpec
import kotlinx.coroutines.launch

/**
 * «العين تتبعك»: خمس لوحات على الحائط. حرّك إصبعك على الشاشة وراقب العيون؛
 * واحدة فقط تتبعك. ارفع إصبعك فوقها لتختارها. الوجوه مرسومة بالكود.
 */
@Composable
fun EyesFollowScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { EyesFollowSpec.from(params) }
    val aspect = ctx.level.aspect
    var tx by remember(ctx.level.id) { mutableFloatStateOf(-1f) }
    var ty by remember(ctx.level.id) { mutableFloatStateOf(-1f) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var wrong by remember(ctx.level.id) { mutableStateOf(-1) }
    val shake = remember(ctx.level.id) { Animatable(0f) }
    val glow = remember(ctx.level.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                if (done) return@awaitEachGesture
                var last = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h)
                    ?: return@awaitEachGesture
                tx = last.first.toFloat(); ty = last.second.toFloat()
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    val cur = TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h)
                    if (cur != null) { last = cur; tx = cur.first.toFloat(); ty = cur.second.toFloat() }
                    c.consume()
                    if (!c.pressed) break
                }
                val idx = EyesFollowLogic.frameAt(last.first, last.second, spec, aspect)
                ctx.reportNearness(EyesFollowLogic.nearness(idx, spec))
                if (idx == spec.tracker) {
                    done = true
                    ctx.haptic(Proximity.HIT)
                    scope.launch {
                        glow.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 500))
                        ctx.solved()
                    }
                } else if (idx >= 0) {
                    wrong = idx
                    ctx.haptic(Proximity.FAR)
                    scope.launch {
                        if (!ctx.reduceMotion) { shake.snapTo(1f); shake.animateTo(0f, tween(350)) }
                    }
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val touchX = if (tx < 0f) null else tx.toDouble()
        val touchY = if (ty < 0f) null else ty.toDouble()
        for (i in 0 until EyesFollowSpec.COUNT) {
            val c = EyesFollowLogic.center(i)
            val cx = (c.first * w).toFloat()
            val cy = (c.second * h).toFloat()
            val fw = (spec.frameRadius * w * 1.7).toFloat()
            val fh = fw * 1.25f
            val dx = if (i == wrong) shake.value * 10f * (if ((shake.value * 20).toInt() % 2 == 0) 1f else -1f) else 0f
            val tl = Offset(cx - fw / 2 + dx, cy - fh / 2)
            // إطار خشبي ولوحة وجه.
            drawRoundRect(Color(0xFF6B4226), tl, Size(fw, fh), CornerRadius(12f))
            drawRoundRect(Color(0xFFE8D5B0), Offset(tl.x + fw * 0.07f, tl.y + fh * 0.06f), Size(fw * 0.86f, fh * 0.88f), CornerRadius(8f))
            if (i == spec.tracker && glow.value > 0f) {
                drawRoundRect(Color(0xFFFFD166).copy(alpha = glow.value), tl, Size(fw, fh), CornerRadius(12f), style = Stroke(8f))
            }
            val face = Offset(tl.x + fw / 2, tl.y + fh * 0.5f)
            drawOval(Color(0xFFC79A6B), Offset(face.x - fw * 0.28f, face.y - fh * 0.3f), Size(fw * 0.56f, fh * 0.6f))
            val p = EyesFollowLogic.pupil(i, spec, touchX, touchY, aspect)
            val er = fw * 0.09f
            for (side in listOf(-1f, 1f)) {
                val ec = Offset(face.x + side * fw * 0.14f, face.y - fh * 0.08f)
                drawCircle(Color.White, er, ec)
                drawCircle(Color(0xFF222222), er * 0.5f, Offset(ec.x + (p.first * er * 0.5f).toFloat(), ec.y + (p.second * er * 0.5f).toFloat()))
            }
            drawLine(Color(0xFF7A4B2A), Offset(face.x - fw * 0.1f, face.y + fh * 0.16f), Offset(face.x + fw * 0.1f, face.y + fh * 0.16f), 4f)
        }
    }
}
