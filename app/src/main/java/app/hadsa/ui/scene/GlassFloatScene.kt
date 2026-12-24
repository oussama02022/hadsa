package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.GlassFloatLogic
import app.hadsa.domain.scene.GlassFloatSpec
import app.hadsa.domain.scene.GlassTouch
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «الكأس تطفو»: مفتاح في قاع كأس. كل لمسة على الصنبور تملأ الكأس خطوة، فيطفو المفتاح مع الماء.
 * محاولة التقاطه من القاع تنزلق؛ حين يبلغ الحافة يمكن التقاطه فيُحلّ المشهد.
 */
@Composable
fun GlassFloatScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { GlassFloatSpec.from(params) }
    val aspect = ctx.level.aspect
    val height = 1.0 / aspect
    val faucetImg = ImageBitmap.imageResource(R.drawable.prop_faucet)
    val glassEmptyImg = ImageBitmap.imageResource(R.drawable.prop_glass_empty)
    val keyImg = ImageBitmap.imageResource(R.drawable.prop_key_old)
    val scope = rememberCoroutineScope()

    var target by remember(ctx.level.id) { mutableDoubleStateOf(0.0) }   // المنسوب المنطقي
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val shown = remember(ctx.level.id) { Animatable(0f) }                // المنسوب المعروض (متحرك)
    val stream = remember(ctx.level.id) { Animatable(0f) }               // تدفق الماء 0..1
    val slip = remember(ctx.level.id) { Animatable(0f) }                 // انزلاق المفتاح
    val lift = remember(ctx.level.id) { Animatable(0f) }                 // رفع المفتاح عند الالتقاط

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            detectTapGestures { o ->
                if (done) return@detectTapGestures
                val n = TouchLogic.normalizedTouch(o.x, o.y, size.width.toFloat(), size.height.toFloat())
                    ?: return@detectTapGestures
                when (GlassFloatLogic.classify(n.first, n.second, shown.value.toDouble(), spec, aspect)) {
                    GlassTouch.FAUCET -> {
                        val before = target
                        target = GlassFloatLogic.fill(target, spec.step)
                        ctx.haptic(Proximity.NEAR)
                        if (target != before) ctx.reportNearness(GlassFloatLogic.nearness(target))
                        scope.launch {
                            stream.snapTo(1f)
                            if (target != before) shown.animateTo(target.toFloat(), tween(if (ctx.reduceMotion) 80 else 500))
                            stream.animateTo(0f, tween(250))
                        }
                    }
                    GlassTouch.KEY -> {
                        if (GlassFloatLogic.keyGrabbable(target, spec)) {
                            done = true
                            scope.launch {
                                ctx.reportNearness(1f)
                                lift.animateTo(1f, tween(if (ctx.reduceMotion) 60 else 450))
                                ctx.solved()
                            }
                        } else {
                            ctx.haptic(Proximity.FAR)
                            if (!ctx.reduceMotion) scope.launch { slip.snapTo(1f); slip.animateTo(0f, tween(450)) }
                        }
                    }
                    GlassTouch.WALL -> Unit
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val lvl = shown.value.toDouble()
        val gc = Offset((spec.glassX * w).toFloat(), (spec.glassY * h).toFloat())
        val gw = (spec.glassW * w).toFloat()
        val gh = (spec.glassH * h).toFloat()
        // الكأس الفارغ، ثم السائل مرسوماً بالكود على شكل شبه منحرف يطابق جدران الكأس، والمفتاح يطفو معه.
        val gTop = gc.y - gh / 2
        val liquidBottom = gTop + gh * LIQUID_BOTTOM
        val liquidFull = gTop + gh * RIM_SURFACE
        val waterTop = liquidBottom - (liquidBottom - liquidFull) * lvl.toFloat()
        sprite(glassEmptyImg, gc, gw, gh, 1f)
        val kw = gw * 0.30f
        val kh = kw * keyImg.height / keyImg.width
        val tSlip = (sin(slip.value * 18f) * slip.value * gw * 0.05f)
        val ky = (spec.keyCenterY(lvl) * h).toFloat() - lift.value * h * 0.12f
        val keyAboveWater = ky < waterTop
        fun drawKey() = rotate(25f + 10f * lift.value, Offset(gc.x + tSlip, ky)) {
            sprite(keyImg, Offset(gc.x + tSlip, ky), kw, kh, 1f - 0.6f * lift.value)
        }
        if (!keyAboveWater) drawKey()  // تحت الماء: يُرسم قبل السائل فيبدو غارقاً
        if (lvl > 0.01) {
            val left = gc.x - gw / 2
            fun edgeX(yAbs: Float, leftSide: Boolean): Float {
                val t = ((yAbs - gTop) / gh - INNER_TOP) / (LIQUID_BOTTOM - INNER_TOP)
                val l = INNER_TOP_L + (INNER_BOT_L - INNER_TOP_L) * t
                val r = INNER_TOP_R + (INNER_BOT_R - INNER_TOP_R) * t
                return left + gw * (if (leftSide) l else r)
            }
            val body = Path().apply {
                moveTo(edgeX(waterTop, true), waterTop)
                lineTo(edgeX(waterTop, false), waterTop)
                lineTo(edgeX(liquidBottom, false), liquidBottom)
                lineTo(edgeX(liquidBottom, true), liquidBottom)
                close()
            }
            drawPath(body, Brush.verticalGradient(listOf(Color(0xCC37E08F), Color(0xDD0FA58C)), startY = waterTop, endY = liquidBottom))
            val sl = edgeX(waterTop, true)
            val sr = edgeX(waterTop, false)
            drawOval(Color(0xDD8AFFC4), Offset(sl, waterTop - gh * 0.03f), Size(sr - sl, gh * 0.06f))
        }
        if (keyAboveWater) drawKey()  // فوق السطح: يُرسم بعد السائل فيبرز
        // الصنبور وخيط الماء من فوّهته إلى سطح الماء.
        val fw = (spec.faucetW * w).toFloat()
        val fh = fw * faucetImg.height / faucetImg.width
        val fc = Offset((spec.faucetX * w).toFloat(), (spec.faucetY * h).toFloat())
        sprite(faucetImg, fc, fw, fh, 1f)
        if (stream.value > 0.01f) {
            val spout = Offset(fc.x + fw * 0.40f, fc.y + fh * 0.45f)
            val surface = waterTop
            drawRoundRect(
                Color(0xFF4FC3F7).copy(alpha = 0.8f * stream.value),
                Offset(spout.x - 4f, spout.y), Size(8f, (surface - spout.y).coerceAtLeast(0f)), CornerRadius(4f),
            )
        }
    }
}

// هندسة داخل صورة الكأس (نسب من ارتفاعها/عرضها) قيست بالنظر إلى الصورة: قاع السائل، سطحه عند الامتلاء،
// وحدود الجدار الداخلي أعلى وأسفل (الكأس يضيق نحو القاع).
private const val LIQUID_BOTTOM = 0.92f
private const val RIM_SURFACE = 0.20f
private const val INNER_TOP = 0.14f
private const val INNER_TOP_L = 0.07f
private const val INNER_TOP_R = 0.93f
private const val INNER_BOT_L = 0.15f
private const val INNER_BOT_R = 0.85f

private fun DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, height: Float, alpha: Float) {
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - height / 2f).toInt()),
        dstSize = IntSize(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1)),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.High,
    )
}
