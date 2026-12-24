package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.DarkMemoryLogic
import app.hadsa.domain.scene.DarkMemorySpec
import kotlinx.coroutines.launch

/**
 * «الظلام والذاكرة»: الغرفة مظلمة. اضغط مطوّلاً على المفتاح فتُضاء ثواني ثم تعود العتمة.
 * في الومضة ترى مكان الخزنة؛ احفظه ثم المسها في الظلام.
 */
@Composable
fun DarkMemoryScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { DarkMemorySpec.from(params) }
    val aspect = ctx.level.aspect
    val switchImg = ImageBitmap.imageResource(R.drawable.prop_wall_switch)
    val safeImg = ImageBitmap.imageResource(R.drawable.prop_safe)
    var clock by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var litAt by remember(ctx.level.id) { mutableLongStateOf(-1L) }
    var holding by remember(ctx.level.id) { mutableStateOf(false) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val win = remember(ctx.level.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // ساعة الإطارات: تعمل ما دام المشهد حيّاً (خفيفة، تحدّث الإضاءة فقط).
    LaunchedEffect(ctx.level.id) {
        while (true) withFrameMillis { clock = it }
    }
    // الضغط المطوّل على المفتاح.
    LaunchedEffect(holding) {
        if (!holding) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (holding) {
            val now = withFrameMillis { it }
            if (DarkMemoryLogic.triggers(now - start, spec)) {
                litAt = now
                ctx.haptic(Proximity.CLOSE)
                holding = false
            }
        }
    }

    val brightness = if (litAt < 0) 0f else DarkMemoryLogic.brightness(clock - litAt, spec)
    val lit = if (ctx.reduceMotion) (if (brightness > 0.5f) 1f else 0f) else brightness

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                if (done) return@awaitEachGesture
                val n = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h)
                    ?: return@awaitEachGesture
                if (DarkMemoryLogic.onSwitch(n.first, n.second, spec, aspect)) {
                    holding = true
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull() ?: break
                        c.consume()
                        if (!c.pressed) break
                    }
                    holding = false
                    return@awaitEachGesture
                }
                val b = if (litAt < 0) 0f else DarkMemoryLogic.brightness(clock - litAt, spec)
                ctx.reportNearness(DarkMemoryLogic.nearness(n.first, n.second, spec, aspect))
                if (DarkMemoryLogic.onSafe(n.first, n.second, spec, aspect) && DarkMemoryLogic.canSolve(b)) {
                    done = true
                    ctx.haptic(Proximity.HIT)
                    scope.launch {
                        win.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 600))
                        ctx.solved()
                    }
                } else {
                    ctx.haptic(Proximity.FAR)
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val sc = Offset((spec.safeX * w).toFloat(), (spec.safeY * h).toFloat())
        val swc = Offset((spec.switchX * w).toFloat(), (spec.switchY * h).toFloat())
        val safeW = (spec.safeRadius * w * 2.0).toFloat()
        val a = maxOf(lit, win.value)
        // الخزنة لا تُرى إلا في الضوء.
        sprite(safeImg, sc, safeW, a)
        // العتمة فوق الغرفة والخزنة.
        drawRect(Color.Black.copy(alpha = 0.94f * (1f - a)))
        // المفتاح يبقى مرئياً بخفوت ليُعثر عليه في الظلام.
        sprite(switchImg, swc, (spec.switchRadius * w * 1.6).toFloat(), 0.55f + 0.45f * a)
    }
}

private fun DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, alpha: Float) {
    val hgt = width * img.height / img.width
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - hgt / 2f).toInt()),
        dstSize = IntSize(width.toInt(), hgt.toInt()),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.High,
    )
}
