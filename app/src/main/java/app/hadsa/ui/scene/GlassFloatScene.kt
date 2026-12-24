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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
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
        // كأس شفاف بالكود: جسم خفيف، ثم الماء والمفتاح، ثم الحواف فوقهما.
        val body = Path().apply {
            moveTo(gc.x - gw * 0.48f, gc.y - gh / 2)
            lineTo(gc.x + gw * 0.48f, gc.y - gh / 2)
            lineTo(gc.x + gw * 0.41f, gc.y + gh / 2)
            lineTo(gc.x - gw * 0.41f, gc.y + gh / 2)
            close()
        }
        drawPath(body, Color(0x40E6F7FF))
        val innerW = gw * 0.78f
        val innerH = gh * 0.82f
        val innerBottom = gc.y + gh / 2 - gh * 0.08f
        val waterH = (innerH * lvl).toFloat()
        if (waterH > 1f) {
            drawRoundRect(
                Color(0xFF4FC3F7).copy(alpha = 0.75f),
                Offset(gc.x - innerW / 2, innerBottom - waterH), Size(innerW, waterH), CornerRadius(gw * 0.06f),
            )
        }
        // المفتاح يطفو مع الماء ويرتفع عند الالتقاط.
        val kw = gw * 0.42f
        val kh = kw * keyImg.height / keyImg.width
        val tSlip = (sin(slip.value * 18f) * slip.value * gw * 0.05f)
        val ky = (spec.keyCenterY(lvl) * h).toFloat() - lift.value * h * 0.12f
        rotate(25f + 10f * lift.value, Offset(gc.x + tSlip, ky)) {
            sprite(keyImg, Offset(gc.x + tSlip, ky), kw, kh, 1f - 0.6f * lift.value)
        }
        drawPath(body, Color(0xFFEAF8FF), style = Stroke(gw * 0.025f))
        drawOval(Color(0xFFEAF8FF), Offset(gc.x - gw * 0.48f, gc.y - gh / 2 - gh * 0.025f), Size(gw * 0.96f, gh * 0.05f), style = Stroke(gw * 0.02f))
        drawRoundRect(Color(0x66FFFFFF), Offset(gc.x - gw * 0.34f, gc.y - gh * 0.38f), Size(gw * 0.06f, gh * 0.68f), CornerRadius(gw * 0.03f))
        // الصنبور وخيط الماء من فوّهته إلى سطح الماء.
        val fw = (spec.faucetW * w).toFloat()
        val fh = fw * faucetImg.height / faucetImg.width
        val fc = Offset((spec.faucetX * w).toFloat(), (spec.faucetY * h).toFloat())
        sprite(faucetImg, fc, fw, fh, 1f)
        if (stream.value > 0.01f) {
            val spout = Offset(fc.x + fw * 0.40f, fc.y + fh * 0.45f)
            val surface = innerBottom - waterH
            drawRoundRect(
                Color(0xFF4FC3F7).copy(alpha = 0.8f * stream.value),
                Offset(spout.x - 4f, spout.y), Size(8f, (surface - spout.y).coerceAtLeast(0f)), CornerRadius(4f),
            )
        }
    }
}

private fun DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, height: Float, alpha: Float) {
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - height / 2f).toInt()),
        dstSize = IntSize(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1)),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.High,
    )
}
