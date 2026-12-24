package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.BreakerLogic
import app.hadsa.domain.scene.BreakerSpec
import app.hadsa.domain.scene.BreakerTouch
import kotlinx.coroutines.launch

/**
 * «القاطع الصغير»: ثمانية مصابيح؛ إطفاء أي واحد يُشعل جاره فلا ينتهي الأمر. الثلاجة تُخفي قاطعاً رئيسياً
 * صغيراً: المسها لتنزاح ثم المس القاطع. لا عقوبة على المصابيح.
 */
@Composable
fun BreakerScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { BreakerSpec.from(params) }
    val aspect = ctx.level.aspect
    val on = ImageBitmap.imageResource(R.drawable.prop_bulb_on)
    val off = ImageBitmap.imageResource(R.drawable.prop_bulb_off)
    val fridge = ImageBitmap.imageResource(R.drawable.prop_fridge_open)
    val breaker = ImageBitmap.imageResource(R.drawable.prop_wall_switch)
    var mask by remember(ctx.level.id) { mutableIntStateOf(BreakerLogic.allOn(spec.count)) }
    val slide = remember(ctx.level.id) { Animatable(0f) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            detectTapGestures { o ->
                if (done) return@detectTapGestures
                val n = TouchLogic.normalizedTouch(o.x, o.y, size.width.toFloat(), size.height.toFloat())
                    ?: return@detectTapGestures
                val t = BreakerLogic.classify(n.first, n.second, spec, aspect, slide.value.toDouble())
                ctx.reportNearness(BreakerLogic.nearness(t))
                when (t) {
                    is BreakerTouch.Bulb -> {
                        mask = BreakerLogic.toggle(mask, t.index, spec.count)
                        ctx.haptic(Proximity.FAR)
                    }
                    BreakerTouch.Fridge -> scope.launch {
                        ctx.haptic(Proximity.NEAR)
                        slide.animateTo(if (slide.targetValue < 0.5f) 1f else 0f, tween(if (ctx.reduceMotion) 80 else 600))
                    }
                    BreakerTouch.Breaker -> {
                        done = true
                        mask = 0
                        ctx.haptic(Proximity.HIT)
                        ctx.solved()
                    }
                    BreakerTouch.None -> Unit
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        // أرضية خفيفة تحت الثلاجة.
        drawRect(Color(0xFF2A1F3D).copy(alpha = 0.55f), Offset(0f, h * 0.9f), androidx.compose.ui.geometry.Size(w, h * 0.1f))
        // القاطع خلف الثلاجة (مرسوم قبلها فتحجبه حين تكون في مكانها).
        val bc = Offset((spec.fridgeX * w).toFloat(), (spec.fridgeY * h).toFloat())
        val bw = (spec.breakerRadius * w).toFloat() * 2f
        sprite(breaker, bc, bw, if (done) 0.6f else 1f)
        // المصابيح.
        val bulbW = (spec.bulbRadius * w).toFloat() * 1.7f
        for (i in 0 until spec.count) {
            val c = Offset((spec.bulbX(i) * w).toFloat(), (spec.bulbY(i) * h).toFloat())
            val lit = BreakerLogic.isLit(mask, i)
            if (lit) drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.28f), bulbW * 0.95f, c)
            sprite(if (lit) on else off, c, bulbW, 1f)
        }
        // الثلاجة تنزلق فوق القاطع.
        val fc = Offset((spec.fridgeCenterX(slide.value.toDouble()) * w).toFloat(), (spec.fridgeY * h).toFloat())
        val fw = (spec.fridgeW * w).toFloat()
        sprite(fridge, fc, fw, 1f)
        if (slide.value < 0.05f && !done) {
            drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.18f), fw * 0.62f, fc, style = Stroke(3f))
        }
    }
}

private fun DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, alpha: Float) {
    val hgt = width * img.height / img.width
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - hgt / 2f).toInt()),
        dstSize = IntSize(width.toInt().coerceAtLeast(1), hgt.toInt().coerceAtLeast(1)),
        alpha = alpha,
        filterQuality = FilterQuality.High,
    )
}
