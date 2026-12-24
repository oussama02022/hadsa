package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import app.hadsa.domain.scene.HeavyPillowLogic
import app.hadsa.domain.scene.HeavyPillowSpec
import kotlinx.coroutines.launch

/**
 * «الوسادة الثقيلة»: خمس وسائد؛ الأربع تنزلق مع الإصبع، والخامسة (الثقيلة) تتحرك ببطء مطاطي وترتدّ
 * إن لم تُسحب بما يكفي. تحتها مفتاح قديم؛ لمسه بعد كشفه يحلّ المشهد.
 */
@Composable
fun HeavyPillowScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { HeavyPillowSpec.from(params) }
    val aspect = ctx.level.aspect
    val pillow = ImageBitmap.imageResource(R.drawable.prop_pillow)
    val key = ImageBitmap.imageResource(R.drawable.prop_key_old)
    val scope = rememberCoroutineScope()
    val offs = remember(ctx.level.id) { mutableStateListOf<Offset>().apply { repeat(spec.xs.size) { add(Offset.Zero) } } }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var keyShown by remember(ctx.level.id) { mutableStateOf(false) }
    val glow = remember(ctx.level.id) { Animatable(0f) }

    fun offList() = offs.map { it.x.toDouble() to it.y.toDouble() }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                if (done) return@awaitEachGesture
                val n = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h)
                    ?: return@awaitEachGesture
                // لمس المفتاح المكشوف يحلّ المشهد.
                if (keyShown && HeavyPillowLogic.keyHit(n.first, n.second, spec, aspect)) {
                    done = true
                    scope.launch {
                        ctx.reportNearness(1f)
                        ctx.haptic(Proximity.HIT)
                        glow.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 500))
                        ctx.solved()
                    }
                    return@awaitEachGesture
                }
                val idx = HeavyPillowLogic.hit(n.first, n.second, spec, offList(), aspect)
                if (idx < 0) return@awaitEachGesture
                val start = offs[idx]
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    if (!c.pressed) {
                        if (idx == spec.heavy && !keyShown) {
                            val from = offs[idx]
                            scope.launch {
                                val a = Animatable(1f)
                                a.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) {
                                    offs[idx] = from * value
                                }
                                ctx.reportNearness(0f)
                            }
                        }
                        break
                    }
                    c.consume()
                    val fdx = ((c.position.x - down.position.x) / w).toDouble()
                    val fdy = ((c.position.y - down.position.y) / w).toDouble()
                    val o = HeavyPillowLogic.offsetFor(idx, fdx, fdy, spec)
                    offs[idx] = Offset(start.x + o.first.toFloat(), start.y + o.second.toFloat())
                    if (idx == spec.heavy) {
                        val ho = offs[idx].x.toDouble() to offs[idx].y.toDouble()
                        ctx.reportNearness(HeavyPillowLogic.nearness(ho, spec, aspect))
                        if (!keyShown && HeavyPillowLogic.revealed(ho, spec, aspect)) {
                            keyShown = true
                            ctx.haptic(Proximity.CLOSE)
                        }
                    }
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val kc = Offset((spec.xs[spec.heavy] * w).toFloat(), (spec.y * h).toFloat())
        val kw = (spec.keyRadius * w * 2.0).toFloat()
        // المفتاح تحت الوسائد دائماً؛ يظهر فقط حيث لا تغطيه وسادة.
        sprite(key, kc, kw, 1f)
        for (i in spec.xs.indices) {
            val o = offs[i]
            val c = Offset(((spec.xs[i] + o.x) * w).toFloat(), ((spec.y + o.y) * h).toFloat())
            val pw = (spec.radius * w * 2.2).toFloat()
            val squash = if (i == spec.heavy) 1f - 0.06f * (kotlin.math.hypot(o.x, o.y) / spec.revealDist.toFloat()).coerceAtMost(1f) else 1f
            sprite(pillow, c, pw * squash, 1f)
        }
    }
}

private fun DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, alpha: Float) {
    val hgt = width * img.height / img.width
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - hgt / 2f).toInt()),
        dstSize = IntSize(width.toInt().coerceAtLeast(1), hgt.toInt().coerceAtLeast(1)),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.High,
    )
}
