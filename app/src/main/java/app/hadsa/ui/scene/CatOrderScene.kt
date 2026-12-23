package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import app.hadsa.domain.scene.CatOrderLogic
import app.hadsa.domain.scene.CatOrderSpec
import app.hadsa.domain.scene.SequenceGame
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * «ترتيب القطة»: القطة تتجول بين النافذة والثلاجة والسجادة بترتيب معيّن. بعد جولتها كرّر الترتيب بلمس
 * العناصر. الخطأ يعيد العدّ ويُعيد القطة إلى جولتها (لا عقوبة).
 */
@Composable
fun CatOrderScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { CatOrderSpec.from(params) }
    val aspect = ctx.level.aspect
    val game = remember(ctx.level.id) { SequenceGame(spec.order) }
    val imgs = listOf(
        ImageBitmap.imageResource(R.drawable.prop_window_curtains),
        ImageBitmap.imageResource(R.drawable.prop_fridge_open),
        ImageBitmap.imageResource(R.drawable.prop_rug_round),
    )
    val catImg = ImageBitmap.imageResource(R.drawable.prop_cat_sit)
    val scope = rememberCoroutineScope()

    val catX = remember(ctx.level.id) { Animatable(0.14f) }
    val catY = remember(ctx.level.id) { Animatable(0.86f) }
    var touring by remember(ctx.level.id) { mutableStateOf(true) }
    var tourToken by remember(ctx.level.id) { mutableIntStateOf(0) }   // يزيد لإعادة الجولة
    var glow by remember(ctx.level.id) { mutableIntStateOf(-1) }       // العنصر المضيء الآن
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val pulse = remember(ctx.level.id) { Animatable(0f) }
    var good by remember(ctx.level.id) { mutableIntStateOf(0) }        // عدّاد لنبضة التأكيد

    LaunchedEffect(ctx.level.id, tourToken) {
        touring = true
        val ms = if (ctx.reduceMotion) 60 else 650
        delay(if (tourToken == 0) 700L else 500L)
        for (i in spec.order) {
            val tx = spec.xs[i].toFloat()
            val ty = (spec.ys[i] + 0.12).coerceAtMost(0.93).toFloat()
            scope.launch { catX.animateTo(tx, tween(ms)) }
            catY.animateTo(ty, tween(ms))
            glow = i
            pulse.snapTo(1f)
            pulse.animateTo(0f, tween(if (ctx.reduceMotion) 120 else 450))
            glow = -1
        }
        scope.launch { catX.animateTo(0.14f, tween(ms)) }
        catY.animateTo(0.86f, tween(ms))
        touring = false
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            detectTapGestures { o ->
                if (touring || done) return@detectTapGestures
                val n = TouchLogic.normalizedTouch(o.x, o.y, size.width.toFloat(), size.height.toFloat())
                    ?: return@detectTapGestures
                val item = CatOrderLogic.itemAt(n.first, n.second, spec, aspect)
                if (item < 0) return@detectTapGestures
                when (game.tap(item)) {
                    SequenceGame.Result.CORRECT -> {
                        ctx.haptic(Proximity.NEAR)
                        ctx.reportNearness(game.nearness())
                        glow = item
                        good++
                        scope.launch { pulse.snapTo(1f); pulse.animateTo(0f, tween(300)); glow = -1 }
                    }
                    SequenceGame.Result.DONE -> {
                        done = true
                        glow = item
                        scope.launch {
                            ctx.reportNearness(1f)
                            pulse.snapTo(1f); pulse.animateTo(0f, tween(400))
                            glow = -1
                            ctx.solved()
                        }
                    }
                    SequenceGame.Result.RESET -> {
                        ctx.haptic(Proximity.FAR)
                        ctx.reportNearness(0f)
                        tourToken++   // القطة تعيد جولتها
                    }
                    SequenceGame.Result.IGNORED -> Unit
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        for (i in 0 until 3) {
            val img = imgs[i]
            val iw = (spec.widths[i] * w).toFloat()
            val ih = iw * img.height / img.width
            val c = Offset((spec.xs[i] * w).toFloat(), (spec.ys[i] * h).toFloat())
            val lit = glow == i
            val grow = if (lit) 1f + 0.08f * pulse.value else 1f
            sprite(img, c, iw * grow, ih * grow)
            if (lit) {
                drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.25f + 0.5f * pulse.value), iw * 0.55f, c, style = Stroke(6f))
            }
        }
        // التقدّم: ثلاث نقاط صغيرة أعلى اللوحة.
        for (k in 0 until game.size) {
            drawCircle(
                if (k < game.progress) Color(0xFF7BE495) else Color(0x55FFFFFF),
                w * 0.012f, Offset(w * (0.5f + (k - (game.size - 1) / 2f) * 0.05f), h * 0.04f),
            )
        }
        // القطة.
        val cw = w * 0.2f
        val ch = cw * catImg.height / catImg.width
        val bob = if (touring && !ctx.reduceMotion) (sin(catX.value * 40f) * h * 0.006f) else 0f
        sprite(catImg, Offset(catX.value * w, catY.value * h + bob), cw, ch)
        @Suppress("UNUSED_EXPRESSION") good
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
