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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import app.hadsa.domain.scene.BreathingPillowLogic
import app.hadsa.domain.scene.BreathingPillowSpec
import kotlin.math.sin

/**
 * «من يتنفّس؟»: أربع وسائد متشابهة. اضغط مطوّلاً على كل واحدة؛ التي تحتها قطة تهتزّ تحت إصبعك
 * ثم تقفز القطة. بقية الوسائد تنضغط فقط ولا تفعل شيئاً.
 */
@Composable
fun BreathingPillowScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { BreathingPillowSpec.from(params) }
    val aspect = ctx.level.aspect
    val pillow = ImageBitmap.imageResource(R.drawable.prop_pillow)
    val cat = ImageBitmap.imageResource(R.drawable.prop_cat_sit)
    var holdIdx by remember(ctx.level.id) { mutableIntStateOf(-1) }
    var heldMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var clock by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val jump = remember(ctx.level.id) { Animatable(0f) }

    // يعدّ زمن الضغط ويُبلّغ القرب ويبدأ القفزة عند الكشف.
    LaunchedEffect(holdIdx) {
        if (holdIdx < 0) { heldMs = 0L; return@LaunchedEffect }
        val start = withFrameMillis { it }
        var lastBuzz = 0L
        while (true) {
            withFrameMillis { now -> clock = now; heldMs = now - start }
            ctx.reportNearness(BreathingPillowLogic.nearness(holdIdx, heldMs, spec))
            if (holdIdx == spec.catIndex && heldMs - lastBuzz >= 300) { lastBuzz = heldMs; ctx.haptic(Proximity.NEAR) }
            if (BreathingPillowLogic.revealed(holdIdx, heldMs, spec)) {
                done = true
                ctx.haptic(Proximity.HIT)
                jump.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 600))
                ctx.solved()
                return@LaunchedEffect
            }
        }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                if (done) return@awaitEachGesture
                val n = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h)
                    ?: return@awaitEachGesture
                val idx = BreathingPillowLogic.pillowAt(n.first, n.second, spec, aspect)
                if (idx < 0) { ctx.reportNearness(0.1f); return@awaitEachGesture }
                holdIdx = idx
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    c.consume()
                    if (!c.pressed) break
                }
                if (!done) holdIdx = -1
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val tSec = clock / 1000.0
        for (i in 0 until BreathingPillowSpec.COUNT) {
            val c = BreathingPillowLogic.center(i)
            val held = if (i == holdIdx) heldMs else 0L
            val press = if (i == holdIdx) 0.9f else 1f
            val tremor = if (ctx.reduceMotion) 0f else BreathingPillowLogic.tremor(i, held, spec)
            val dx = (sin(tSec * 40.0) * tremor * w * 0.008).toFloat()
            val width = (spec.radius * w * 2.3).toFloat() * press
            val cx = (c.first * w).toFloat()
            val cy = (c.second * h).toFloat()
            if (i == spec.catIndex && jump.value > 0f) {
                val catW = width * 0.8f
                val up = (-4f * jump.value * (1f - jump.value) - jump.value * 0.15f) * h * 0.18f
                sprite(cat, Offset(cx, cy - width * 0.2f + up), catW, 1f)
            }
            sprite(pillow, Offset(cx + dx, cy + jump.value * width * 0.05f), width, 1f)
        }
    }
}

private fun DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, alpha: Float) {
    val hgt = width * img.height / img.width
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - hgt / 2f).toInt()),
        dstSize = IntSize(width.toInt(), hgt.toInt()),
        alpha = alpha,
        filterQuality = FilterQuality.High,
    )
}
