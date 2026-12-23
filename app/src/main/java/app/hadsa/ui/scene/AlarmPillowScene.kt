package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.AlarmPillowLogic
import app.hadsa.domain.scene.AlarmPillowSpec
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «اخنق المنبّه»: المنبّه يرنّ ويقفز ويهزّ الشاشة. النقر عليه يزيده جنوناً؛ الحل أن تسحبه إلى الوسادة.
 * عند كتمه تهدأ الحركة كلها بسلاسة ويُحلّ المشهد.
 */
@Composable
fun AlarmPillowScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { AlarmPillowSpec.from(params) }
    val aspect = ctx.level.aspect
    val clockImg = ImageBitmap.imageResource(R.drawable.prop_alarm_clock)
    val pillowImg = ImageBitmap.imageResource(R.drawable.prop_pillow)
    val scope = rememberCoroutineScope()

    // المواضع نسب من العرض (x) ومن الارتفاع (y)، كبقية المشاهد.
    var ax by remember(ctx.level.id) { mutableFloatStateOf(spec.alarmX.toFloat()) }
    var ay by remember(ctx.level.id) { mutableFloatStateOf(spec.alarmY.toFloat()) }
    var madness by remember(ctx.level.id) { mutableFloatStateOf(AlarmPillowLogic.MIN_MADNESS) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val calm = remember(ctx.level.id) { Animatable(0f) }  // 0 يرنّ … 1 مكتوم
    val sink = remember(ctx.level.id) { Animatable(0f) }  // غوص المنبّه في الوسادة

    // ساعة الحركة: تدور فقط ما دام المنبّه يرنّ (ولا حركة دائمة عند تقليل الحركة).
    LaunchedEffect(ctx.level.id, ctx.reduceMotion) {
        if (ctx.reduceMotion) return@LaunchedEffect
        while (calm.value < 1f) withFrameMillis { timeMs = it }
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
                if (!AlarmPillowLogic.grabs(n.first, n.second, ax.toDouble(), ay.toDouble(), spec, aspect)) {
                    return@awaitEachGesture
                }
                var moved = 0f
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    if (!c.pressed) {
                        if (moved < TAP_SLOP) {
                            madness = AlarmPillowLogic.madnessAfterTap(madness)
                            ctx.haptic(Proximity.FAR)
                        }
                        break
                    }
                    val d = c.positionChange()
                    moved += abs(d.x) + abs(d.y)
                    c.consume()
                    if (moved < TAP_SLOP) continue
                    val cur = TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h) ?: continue
                    ax = AlarmPillowLogic.clamp(cur.first, 0.06, 1.0).toFloat()
                    ay = AlarmPillowLogic.clamp(cur.second, 0.05, 1.0).toFloat()
                    ctx.reportNearness(AlarmPillowLogic.nearness(ax.toDouble(), ay.toDouble(), spec, aspect))
                    if (AlarmPillowLogic.isMuffled(ax.toDouble(), ay.toDouble(), spec, aspect)) {
                        done = true
                        scope.launch {
                            ctx.reportNearness(1f)
                            ax = spec.pillowX.toFloat(); ay = spec.pillowY.toFloat()
                            val ms = if (ctx.reduceMotion) 80 else 400
                            launch { sink.animateTo(1f, tween(ms)) }
                            calm.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 600))
                            ctx.solved()
                        }
                        return@awaitEachGesture
                    }
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000.0
        val k = 1f - calm.value
        val shakeK = if (ctx.reduceMotion) 0f else madness * k
        translate(
            (AlarmPillowLogic.shakeX(t, shakeK, 0.006) * w).toFloat(),
            (AlarmPillowLogic.shakeY(t, shakeK, 0.006) * w).toFloat(),
        ) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF3A2A5A), Color(0xFF241B3A))))
            drawRect(Color(0xFF2B2040), Offset(0f, h * 0.88f), Size(w, h * 0.12f))
            val pc = Offset((spec.pillowX * w).toFloat(), (spec.pillowY * h).toFloat())
            sprite(pillowImg, pc, (spec.pillowRadius * w * 2.2).toFloat(), 1f)
        }
        val cx = ax * w + (AlarmPillowLogic.shakeX(t, shakeK, 0.012) * w).toFloat()
        val bounce = if (ctx.reduceMotion) 0f else (abs(sin(t * 9.0)) * shakeK * 0.02 * w).toFloat()
        val cy = ay * h - bounce
        val cw = (spec.alarmRadius * w * 2.0).toFloat() * (1f - 0.55f * sink.value)
        if (k > 0.05f && !ctx.reduceMotion) {
            val ring = ((t * 3.0) % 1.0).toFloat()
            drawCircle(Color(0xFFFFD166).copy(alpha = 0.5f * (1f - ring) * k), cw * (0.6f + ring), Offset(cx, cy), style = Stroke(5f))
        }
        sprite(clockImg, Offset(cx, cy), cw, 1f - 0.4f * sink.value)
    }
}

private const val TAP_SLOP = 12f

private fun androidx.compose.ui.graphics.drawscope.DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, alpha: Float) {
    val hgt = width * img.height / img.width
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - hgt / 2f).toInt()),
        dstSize = IntSize(width.toInt(), hgt.toInt()),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.High,
    )
}
