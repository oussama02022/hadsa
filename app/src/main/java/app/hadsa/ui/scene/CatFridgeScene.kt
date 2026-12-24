package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import app.hadsa.domain.scene.CatFridgeLogic
import app.hadsa.domain.scene.CatFridgePhase
import app.hadsa.domain.scene.CatFridgeSpec
import app.hadsa.domain.scene.CatFridgeTouch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * «اجذب القطة»: القطة نائمة فوق المفتاح. لمسها يوقظها قليلاً فتتمطّى وتعود (فخ).
 * لمس الثلاجة يفتح بابها فيضيء داخلها، فتقوم القطة وتمشي نحوها وينكشف المفتاح؛ المسه لتأخذه.
 */
@Composable
fun CatFridgeScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { CatFridgeSpec.from(params) }
    val aspect = ctx.level.aspect
    var phase by remember(ctx.level.id) { mutableStateOf(CatFridgePhase.ASLEEP) }
    val door = remember(ctx.level.id) { Animatable(0f) }    // 0 مغلق → 1 مفتوح
    val lure = remember(ctx.level.id) { Animatable(0f) }    // تقدّم مشي القطة 0..1
    val stretch = remember(ctx.level.id) { Animatable(0f) } // تمطّي القطة عند لمسها
    val pop = remember(ctx.level.id) { Animatable(0f) }     // نبضة أخذ المفتاح
    val scope = rememberCoroutineScope()

    val catSleep = ImageBitmap.imageResource(R.drawable.prop_cat_sleep)
    val catSit = ImageBitmap.imageResource(R.drawable.prop_cat_sit)
    val fridge = ImageBitmap.imageResource(R.drawable.prop_fridge_open)
    val key = ImageBitmap.imageResource(R.drawable.prop_key_old)

    val idle = rememberInfiniteTransition(label = "idle")
    val breathe by idle.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "breathe",
    )

    LaunchedEffect(phase) {
        if (phase == CatFridgePhase.LURING) {
            val quick = ctx.reduceMotion
            coroutineScope {
                launch { door.animateTo(1f, tween(if (quick) 120 else 650, easing = FastOutSlowInEasing)) }
                launch { lure.animateTo(1f, tween(if (quick) 200 else 1700, easing = FastOutSlowInEasing)) }
            }
            phase = CatFridgeLogic.lureFinished(phase)
            ctx.reportNearness(0.7f)
        }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            detectTapGestures { o ->
                val n = TouchLogic.normalizedTouch(o.x, o.y, size.width.toFloat(), size.height.toFloat())
                    ?: return@detectTapGestures
                val touch = CatFridgeLogic.classify(n.first, n.second, spec, aspect, phase)
                when (touch) {
                    CatFridgeTouch.CAT -> {
                        ctx.haptic(Proximity.FAR)
                        if (!ctx.reduceMotion) scope.launch {
                            stretch.snapTo(1f)
                            stretch.animateTo(0f, tween(700))
                        }
                    }
                    CatFridgeTouch.FRIDGE -> {
                        ctx.reportNearness(1f)
                        phase = CatFridgeLogic.onTouch(phase, touch)
                    }
                    CatFridgeTouch.KEY -> {
                        scope.launch {
                            if (!ctx.reduceMotion) {
                                pop.snapTo(1f)
                                pop.animateTo(0f, tween(450))
                            }
                            phase = CatFridgeLogic.onTouch(phase, touch)
                            ctx.solved()
                        }
                    }
                    CatFridgeTouch.OTHER ->
                        if (phase == CatFridgePhase.ASLEEP || phase == CatFridgePhase.REVEALED) {
                            ctx.reportNearness(CatFridgeLogic.nearness(n.first, n.second, spec, aspect, phase))
                        }
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val fridgeLit = door.value
        // الجدار والأرض.
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2A2250), Color(0xFF4A3470))))
        drawRect(Color(0xFF2E2140), Offset(0f, h * 0.82f), Size(w, h * 0.18f))

        fun sprite(img: ImageBitmap, cx: Float, cy: Float, width: Float, alpha: Float = 1f, sy: Float = 1f) {
            val hgt = width * img.height / img.width * sy
            drawImage(
                img,
                dstOffset = IntOffset((cx - width / 2f).toInt(), (cy - hgt / 2f).toInt()),
                dstSize = IntSize(width.toInt(), hgt.toInt()),
                alpha = alpha.coerceIn(0f, 1f),
                filterQuality = FilterQuality.High,
            )
        }

        // الثلاجة: صورة بابها مفتوح تحت باب أبيض مرسوم ينفتح (ينكمش عرضه نحو المفصّل).
        val fc = Offset((spec.fridgeX * w).toFloat(), (spec.fridgeY * h).toFloat())
        val fw = w * 0.34f
        val fh = fw * fridge.height / fridge.width
        if (fridgeLit > 0.01f) {
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFFFF3C0).copy(alpha = 0.55f * fridgeLit), Color.Transparent),
                    center = fc, radius = fw * 1.6f,
                ),
                radius = fw * 1.6f, center = fc,
            )
        }
        sprite(fridge, fc.x, fc.y, fw)
        val doorW = fw * 0.92f * (1f - fridgeLit)
        if (doorW > 1f) {
            val left = fc.x - fw * 0.46f
            drawRoundRect(
                Color(0xFFE4ECF7), Offset(left, fc.y - fh * 0.47f), Size(doorW, fh * 0.94f),
                CornerRadius(fw * 0.05f),
            )
            drawRoundRect(
                Color(0xFF9DB0CC), Offset(left + doorW * 0.82f, fc.y - fh * 0.05f), Size(fw * 0.035f * (1f - fridgeLit), fh * 0.16f),
                CornerRadius(fw * 0.02f),
            )
        }

        // المفتاح تحت القطة؛ يظهر ويلمع بعد أن تغادر.
        val kc = Offset((spec.keyX * w).toFloat(), (spec.keyY * h).toFloat())
        val kw = w * 0.13f * (1f + 0.25f * pop.value)
        val revealed = phase == CatFridgePhase.REVEALED || phase == CatFridgePhase.SOLVED
        if (revealed && phase != CatFridgePhase.SOLVED) {
            val glow = kw * (1.6f + 0.25f * breathe)
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFFFE08A).copy(alpha = 0.6f), Color.Transparent),
                    center = kc, radius = glow,
                ),
                radius = glow, center = kc,
            )
        }
        if (phase != CatFridgePhase.SOLVED) sprite(key, kc.x, kc.y, kw)

        // القطة: نائمة تتنفّس ← تقوم وتمشي إلى جانب الثلاجة مع قفزات خفيفة.
        val p = lure.value
        val stopX = (spec.fridgeX + 0.22).coerceAtMost(0.9)
        val cx = ((spec.catX + (stopX - spec.catX) * p) * w).toFloat()
        val hop = if (p in 0.05f..0.95f) -abs(sin(p * PI.toFloat() * 7f)) * h * 0.012f else 0f
        val cy = (spec.catY * h).toFloat() + hop
        val catW = w * 0.3f
        val wake = (p * 4f).coerceIn(0f, 1f)           // التبديل من نائمة إلى جالسة في أول الحركة
        val breath = if (ctx.reduceMotion) 0f else 0.03f * breathe
        val st = stretch.value
        sprite(catSleep, cx, cy, catW * (1f + 0.08f * st), 1f - wake, 1f + breath + 0.1f * st)
        sprite(catSit, cx, cy - catW * 0.08f, catW * 0.72f, wake)
    }
}
