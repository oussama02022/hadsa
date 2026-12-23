package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.MouseDoorLogic
import app.hadsa.domain.scene.MouseDoorSpec
import app.hadsa.domain.scene.MouseDoorTouch
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «باب الفأر»: ثلاثة أبواب ضخمة تُفتح كلها على جدار طوب (فخ). القطة تحدّق في نقطة عند الأرضية
 * وهناك فتحة فأر صغيرة. لمس الفتحة يُخرج الفأر ويحلّ المشهد.
 */
@Composable
fun MouseDoorScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { MouseDoorSpec.from(params) }
    val aspect = ctx.level.aspect
    val doorImg = ImageBitmap.imageResource(R.drawable.prop_door)
    val catImg = ImageBitmap.imageResource(R.drawable.prop_cat_sit)
    val mouseImg = ImageBitmap.imageResource(R.drawable.prop_mouse)
    val scope = rememberCoroutineScope()
    val open = remember(ctx.level.id) { List(3) { Animatable(0f) } }  // 0 مغلق … 1 مفتوح على الطوب
    val mouseOut = remember(ctx.level.id) { Animatable(0f) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var done by remember(ctx.level.id) { androidx.compose.runtime.mutableStateOf(false) }

    LaunchedEffect(ctx.level.id, ctx.reduceMotion) {
        if (ctx.reduceMotion) return@LaunchedEffect
        while (!done) withFrameMillis { timeMs = it }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            detectTapGestures { o ->
                if (done) return@detectTapGestures
                val n = TouchLogic.normalizedTouch(o.x, o.y, size.width.toFloat(), size.height.toFloat())
                    ?: return@detectTapGestures
                when (val t = MouseDoorLogic.classify(n.first, n.second, spec, aspect)) {
                    is MouseDoorTouch.Door -> {
                        ctx.haptic(Proximity.FAR)
                        scope.launch {
                            val a = open[t.index]
                            a.animateTo(1f, tween(if (ctx.reduceMotion) 60 else 260))
                            a.animateTo(0f, tween(if (ctx.reduceMotion) 60 else 700))
                        }
                    }
                    MouseDoorTouch.Hole -> {
                        done = true
                        scope.launch {
                            ctx.reportNearness(1f)
                            mouseOut.animateTo(1f, tween(if (ctx.reduceMotion) 60 else 500))
                            ctx.solved()
                        }
                    }
                    MouseDoorTouch.Wall -> ctx.reportNearness(MouseDoorLogic.nearness(n.first, n.second, spec, aspect))
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000.0
        drawRect(Brush.verticalGradient(listOf(Color(0xFF4A3A66), Color(0xFF2E2347))))
        drawRect(Color(0xFF3A2B50), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
        // الأبواب: عند الفتح يظهر خلفها جدار طوب.
        val dw = (spec.doorW * w).toFloat()
        val dh = (spec.doorH * h).toFloat()
        for (i in 0 until spec.doorCount) {
            val cx = (spec.doorCenterX(i) * w).toFloat()
            val cy = (spec.doorY * h).toFloat()
            val o = open[i].value
            if (o > 0.01f) brickPatch(Offset(cx - dw / 2, cy - dh / 2), Size(dw, dh))
            // الباب «ينطوي» أفقياً عند الفتح.
            val shownW = dw * (1f - 0.8f * o)
            sprite(doorImg, Offset(cx - dw / 2 + shownW / 2, cy), shownW, dh)
        }
        // فتحة الفأر.
        val hc = Offset((spec.holeX * w).toFloat(), (spec.holeY * h).toFloat())
        val hr = (spec.holeRadius * w).toFloat()
        drawArc(Color(0xFF120B1F), 180f, 180f, true, Offset(hc.x - hr, hc.y - hr), Size(hr * 2, hr * 2))
        drawRoundRect(Color(0xFF6B4A7A), Offset(hc.x - hr * 1.15f, hc.y - hr * 1.15f), Size(hr * 2.3f, hr * 0.25f), CornerRadius(hr * 0.1f))
        if (mouseOut.value > 0f) {
            val mw = hr * 1.8f
            sprite(mouseImg, Offset(hc.x, hc.y - hr * 0.2f - mw * 0.35f * mouseOut.value), mw, mw * mouseImg.height / mouseImg.width)
        }
        // القطة تحدّق: تميل ببطء نحو الفتحة وتومض هالة خفيفة هناك.
        val catW = w * 0.26f
        val catC = Offset(w * 0.17f, h * 0.83f)
        val sway = if (ctx.reduceMotion) 0f else (sin(t * 1.6) * 2.5).toFloat()
        rotate(6f + sway, catC) { sprite(catImg, catC, catW, catW * catImg.height / catImg.width) }
        val pulse = if (ctx.reduceMotion) 0.6f else (0.5f + 0.5f * sin(t * 2.2)).toFloat()
        if (!done) drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.10f + 0.18f * pulse), hr * (1.6f + 0.4f * pulse), hc, style = Stroke(3f))
    }
}

private fun DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, height: Float) {
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - height / 2f).toInt()),
        dstSize = IntSize(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1)),
        filterQuality = FilterQuality.High,
    )
}

private fun DrawScope.brickPatch(topLeft: Offset, size: Size) {
    drawRect(Color(0xFF8A4B3C), topLeft, size)
    val rows = 8
    val rh = size.height / rows
    for (r in 0 until rows) {
        val y = topLeft.y + r * rh
        drawLine(Color(0xFF5E3329), Offset(topLeft.x, y), Offset(topLeft.x + size.width, y), 2f)
        val off = if (r % 2 == 0) 0f else size.width / 6f
        var x = topLeft.x + off
        while (x < topLeft.x + size.width) {
            drawLine(Color(0xFF5E3329), Offset(x, y), Offset(x, y + rh), 2f)
            x += size.width / 3f
        }
    }
}
