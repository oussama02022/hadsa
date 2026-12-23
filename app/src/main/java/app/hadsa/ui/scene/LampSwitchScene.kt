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
import androidx.compose.ui.graphics.lerp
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
        // جسم المصباح مع رجّة أفقية صغيرة.
        val shake = (sin(wobble.value * 24f) * wobble.value * lr * 0.12f)
        drawCircle(lerp(Color(0xFF2A2A3A), Color(0xFFFFF3C4), l), radius = lr * 0.55f, center = lc.copy(x = lc.x + shake))
        drawRect(Color(0xFF2A1F33), Offset(lc.x - lr * 0.08f + shake, lc.y + lr * 0.5f), Size(lr * 0.16f, h * 0.5f))
        // المفتاح: صغير وخافت قليلاً على الجدار، ويلمع بخفة بعد إطفاء الضوء.
        val sc = Offset((spec.switchX * w).toFloat(), (spec.switchY * h).toFloat())
        val sw = (spec.radius * w).toFloat() * 0.8f
        drawRoundRect(
            color = lerp(Color(0xFFB8A5C8), Color(0xFF3B3350), 1f - l).copy(alpha = 0.55f + 0.45f * (1f - l)),
            topLeft = Offset(sc.x - sw * 0.55f, sc.y - sw * 0.8f),
            size = Size(sw * 1.1f, sw * 1.6f),
            cornerRadius = CornerRadius(sw * 0.2f),
        )
        drawRoundRect(
            color = Color(0xFF241B30),
            topLeft = Offset(sc.x - sw * 0.2f, sc.y - sw * (if (l > 0.5f) 0.5f else -0.1f)),
            size = Size(sw * 0.4f, sw * 0.6f),
            cornerRadius = CornerRadius(sw * 0.1f),
        )
    }
}
