package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.LampSwitchLogic
import app.hadsa.domain.scene.LampSwitchSpec
import app.hadsa.domain.scene.LampTouch
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * «اطفئ النور»: الغرفة مضاءة ومصباح كبير في الوسط (فخ). المفتاح الحقيقي صغير على الجدار.
 * لمس المصباح يرجّه رجّة قصيرة فقط (لا عقوبة)؛ لمس المفتاح يُطفئ الضوء تدريجياً ويحلّ المشهد.
 */
@Composable
fun LampSwitchScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { LampSwitchSpec.from(params) }
    val aspect = ctx.level.aspect
    val light = remember(ctx.level.id) { Animatable(1f) }   // 1 مضاء → 0 مطفأ
    val wobble = remember(ctx.level.id) { Animatable(0f) }  // رجّة المصباح 0..1
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val lampOn = ImageBitmap.imageResource(R.drawable.prop_lamp_on)
    val lampOff = ImageBitmap.imageResource(R.drawable.prop_lamp_off)
    val switchImg = ImageBitmap.imageResource(R.drawable.prop_wall_switch)

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            detectTapGestures { o ->
                val n = TouchLogic.normalizedTouch(o.x, o.y, size.width.toFloat(), size.height.toFloat())
                    ?: return@detectTapGestures
                if (light.value < 1f) return@detectTapGestures
                when (LampSwitchLogic.classify(n.first, n.second, spec, aspect)) {
                    LampTouch.SWITCH -> scope.launch {
                        ctx.reportNearness(1f)
                        light.animateTo(0f, tween(if (ctx.reduceMotion) 120 else 700, easing = FastOutSlowInEasing))
                        ctx.solved()
                    }
                    LampTouch.LAMP -> {
                        ctx.haptic(Proximity.FAR)
                        if (!ctx.reduceMotion) scope.launch {
                            wobble.snapTo(1f)
                            wobble.animateTo(0f, tween(450))
                        }
                    }
                    LampTouch.WALL -> ctx.reportNearness(LampSwitchLogic.nearness(n.first, n.second, spec, aspect))
                }
            }
        },
    ) {
        val l = light.value
        val w = size.width
        val h = size.height
        // الجدار: دافئ حين مضاء، شبه أسود حين مطفأ.
        val wall = lerp(Color(0xFF0A0B1A), Color(0xFF6B4A7A), l)
        drawRect(Brush.verticalGradient(listOf(lerp(Color(0xFF0A0B1A), Color(0xFF8A6090), l), wall)))
        // الأرض.
        drawRect(lerp(Color(0xFF07080F), Color(0xFF3A2A40), l), Offset(0f, h * 0.82f), Size(w, h * 0.18f))
        // هالة المصباح.
        val lc = Offset((spec.lampX * w).toFloat(), (spec.lampY * h).toFloat())
        val lr = (spec.lampRadius * w).toFloat()
        if (l > 0.01f) {
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFFFE9A8).copy(alpha = 0.85f * l), Color.Transparent),
                    center = lc, radius = lr * 4f,
                ),
                radius = lr * 4f, center = lc,
            )
        }
        // رفّ صغير تحت المصباح، ثم صورة المصباح (مضاء ↔ مطفأ بمزج شفافية) مع رجّة أفقية.
        val shake = (sin(wobble.value * 24f) * wobble.value * lr * 0.12f)
        val lampW = lr * 2.0f
        val lampH = lampW * lampOn.height / lampOn.width
        val shelfY = lc.y + lampH * 0.5f
        drawRoundRect(
            lerp(Color(0xFF120E1C), Color(0xFF5A3F4A), l),
            Offset(lc.x - lampW * 0.8f, shelfY),
            Size(lampW * 1.6f, h * 0.025f),
            CornerRadius(h * 0.01f),
        )
        fun drawSprite(img: ImageBitmap, center: Offset, width: Float, alpha: Float) {
            val hgt = width * img.height / img.width
            drawImage(
                img,
                dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - hgt / 2f).toInt()),
                dstSize = IntSize(width.toInt(), hgt.toInt()),
                alpha = alpha.coerceIn(0f, 1f),
                filterQuality = FilterQuality.High,
            )
        }
        val lampC = Offset(lc.x + shake, lc.y)
        drawSprite(lampOff, lampC, lampW, 1f)
        drawSprite(lampOn, lampC, lampW, l)
        // المفتاح: صورة صغيرة على الجدار، خافتة قليلاً والضوء مضاء، وتتضح بعد الإطفاء.
        val sc = Offset((spec.switchX * w).toFloat(), (spec.switchY * h).toFloat())
        val swH = (spec.radius * w).toFloat() * 1.8f
        val swW = swH * switchImg.width / switchImg.height
        drawSprite(switchImg, sc, swW, 0.6f + 0.4f * (1f - l))
    }
}
