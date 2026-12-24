package app.hadsa.ui.scene

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import app.hadsa.domain.scene.ThirdShadowLogic
import app.hadsa.domain.scene.ThirdShadowSpec
import androidx.compose.runtime.withFrameMillis

/**
 * «الظل الثالث»: ثلاثة أجسام لها ظلال. اسحب المصباح فتتحرك ظلال القطة والمنبّه معه؛
 * أما ظلّ الستارة فيتمايل وحده، فهو الظلّ الذي لا يخصّ المصباح. المسه.
 */
@Composable
fun ThirdShadowScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { ThirdShadowSpec.from(params) }
    val aspect = ctx.level.aspect
    val lampImg = ImageBitmap.imageResource(R.drawable.prop_lamp_on)
    val catImg = ImageBitmap.imageResource(R.drawable.prop_cat_sit)
    val clockImg = ImageBitmap.imageResource(R.drawable.prop_alarm_clock)
    val curtainImg = ImageBitmap.imageResource(R.drawable.prop_window_curtains)

    var lx by remember(ctx.level.id) { mutableFloatStateOf(spec.lampX.toFloat()) }
    var ly by remember(ctx.level.id) { mutableFloatStateOf(spec.lampY.toFloat()) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var flash by remember(ctx.level.id) { mutableFloatStateOf(0f) }

    // مع تقليل الحركة يتجمّد التمايل؛ يبقى الفرق ظاهراً: ظلّ الستارة لا يتبع المصباح.
    LaunchedEffect(ctx.level.id, ctx.reduceMotion) {
        if (ctx.reduceMotion) return@LaunchedEffect
        while (!done) withFrameMillis { timeMs = it }
    }
    LaunchedEffect(done) {
        if (!done) return@LaunchedEffect
        val steps = if (ctx.reduceMotion) 2 else 12
        for (i in 1..steps) { flash = i / steps.toFloat(); withFrameMillis { } }
        ctx.solved()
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
                val t = if (ctx.reduceMotion) 0.0 else timeMs / 1000.0
                if (ThirdShadowLogic.grabsLamp(n.first, n.second, lx.toDouble(), ly.toDouble(), spec, aspect)) {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull() ?: break
                        if (!c.pressed) break
                        c.consume()
                        val cur = TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h) ?: continue
                        lx = cur.first.coerceIn(0.08, 0.92).toFloat()
                        ly = cur.second.coerceIn(0.06, 0.6).toFloat()
                    }
                    return@awaitEachGesture
                }
                ctx.reportNearness(ThirdShadowLogic.nearness(n.first, n.second, spec, t, aspect))
                if (ThirdShadowLogic.hitsCurtain(n.first, n.second, spec, t, aspect)) {
                    done = true
                    ctx.haptic(Proximity.HIT)
                } else {
                    ctx.haptic(Proximity.FAR)
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = if (ctx.reduceMotion) 0.0 else timeMs / 1000.0
        val unit = (spec.shadowRadius * w * 2.0).toFloat()
        val dark = ColorFilter.tint(Color.Black)

        // الأجسام الحقيقية (خافتة قليلاً) ثم ظلالها.
        sprite(catImg, Offset((spec.catX * w).toFloat(), (spec.catY * h).toFloat()), unit, 1f, null)
        sprite(clockImg, Offset((spec.clockX * w).toFloat(), (spec.clockY * h).toFloat()), unit * 0.8f, 1f, null)
        sprite(curtainImg, Offset((spec.curtainX * w).toFloat(), (spec.curtainY * h).toFloat() - h * 0.14f), unit, 1f, null)

        val sc = ThirdShadowLogic.shadowOf(spec.catX, spec.catY, lx.toDouble(), ly.toDouble(), spec.stretch)
        val sk = ThirdShadowLogic.shadowOf(spec.clockX, spec.clockY, lx.toDouble(), ly.toDouble(), spec.stretch)
        val ct = ThirdShadowLogic.curtainShadow(spec, t)
        sprite(catImg, Offset((sc.first * w).toFloat(), (sc.second * h).toFloat() + h * 0.1f), unit, 0.35f, dark)
        sprite(clockImg, Offset((sk.first * w).toFloat(), (sk.second * h).toFloat() + h * 0.1f), unit * 0.8f, 0.35f, dark)
        sprite(curtainImg, Offset((ct.first * w).toFloat(), (ct.second * h).toFloat() + h * 0.1f), unit, 0.35f + 0.4f * flash, dark)

        sprite(lampImg, Offset(lx * w, ly * h), (spec.lampRadius * w * 2.0).toFloat(), 1f, null)
    }
}

private fun DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, alpha: Float, filter: ColorFilter?) {
    val hgt = width * img.height / img.width
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - hgt / 2f).toInt()),
        dstSize = IntSize(width.toInt(), hgt.toInt()),
        alpha = alpha.coerceIn(0f, 1f),
        colorFilter = filter,
        filterQuality = FilterQuality.High,
    )
}
