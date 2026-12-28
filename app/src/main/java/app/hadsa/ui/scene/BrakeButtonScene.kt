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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.BrakeLogic
import app.hadsa.domain.scene.BrakeSpec
import app.hadsa.domain.scene.BrakeTap
import app.hadsa.domain.scene.IdleHint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «زر المكابح»: كرة حمراء تدور بجنون على مسار دائري. ملاحقتها عبث (تقفز وتزداد سرعة!).
 * في مركز المسار زر صغير مكتوب عليه «مكبح»: المسه فتتباطأ الكرة وتقف.
 */
@Composable
fun BrakeButtonScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { BrakeSpec.from(params) }
    val aspect = ctx.level.aspect
    val scope = rememberCoroutineScope()
    var phase by remember(ctx.level.id) { mutableDoubleStateOf(0.0) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var startMs by remember(ctx.level.id) { mutableLongStateOf(-1L) }
    var lastAct by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var braked by remember(ctx.level.id) { mutableLongStateOf(-1L) }
    var chasedAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val press = remember(ctx.level.id) { Animatable(0f) }

    LaunchedEffect(ctx.level.id) {
        var prev = 0L
        while (true) withFrameMillis { now ->
            val dt = if (prev == 0L) 16L else (now - prev).coerceIn(1L, 64L)
            prev = now
            timeMs = now
            if (startMs < 0) startMs = now
            val ramp = ((now - startMs) / 1000.0).coerceIn(0.0, 1.0) // تسارع في أول ثانية
            val slow = if (braked < 0) 1.0 else BrakeLogic.slowdown(spec, now - braked)
            val boost = if (now - chasedAt < 500) 1.6 else 1.0 // لمس الكرة يستفزّها
            phase += spec.omega * ramp * slow * boost * dt / 1000.0
        }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                lastAct = timeMs
                if (done) return@awaitEachGesture
                val n = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h) ?: return@awaitEachGesture
                when (BrakeLogic.tap(n.first, n.second, spec, phase, aspect)) {
                    BrakeTap.Brake -> {
                        done = true
                        braked = timeMs
                        ctx.haptic(Proximity.HIT)
                        scope.launch {
                            press.animateTo(1f, tween(if (ctx.reduceMotion) 40 else 160))
                            kotlinx.coroutines.delay(if (ctx.reduceMotion) 100L else 900L)
                            ctx.solved()
                        }
                    }
                    BrakeTap.ChasedDot -> chasedAt = timeMs
                    BrakeTap.None -> Unit
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000f
        val calm = ctx.reduceMotion
        val c = Offset((spec.cx * w).toFloat(), (spec.cy * h).toFloat())
        val rx = (spec.orbit * w).toFloat()
        val ry = (spec.orbit * w).toFloat()

        // خلفية ليلية مع نجوم خافتة تومض
        drawRect(Brush.verticalGradient(listOf(Color(0xFF10163A), Color(0xFF2A1F5C))))
        for (i in 0 until 28) {
            val x = ((i * 37) % 100) / 100f * w
            val y = ((i * 61) % 100) / 100f * h
            val tw = if (calm) 0.5f else 0.35f + 0.35f * sin(t * 2f + i)
            drawCircle(Color.White.copy(alpha = tw), w * 0.0035f, Offset(x, y))
        }

        // المسار: حلقة منقّطة
        drawCircle(Color(0x33FFFFFF), rx, c, style = Stroke(w * 0.006f))
        for (i in 0 until 36) {
            val a = i * (2 * PI.toFloat() / 36f) + phase.toFloat() * 0.05f
            drawCircle(Color(0x44FFFFFF), w * 0.004f, Offset(c.x + cos(a) * rx, c.y + sin(a) * ry))
        }

        // الكرة وذيلها
        val a0 = phase
        val trail = 14
        for (i in trail downTo 1) {
            val p = BrakeLogic.posAt(spec, a0 - i * 0.11, aspect)
            val al = (1f - i / trail.toFloat()) * 0.45f
            drawCircle(Color(0xFFFF5A4D).copy(alpha = al), (spec.dotR * w).toFloat() * (1f - i / (trail * 1.5f)), Offset((p.first * w).toFloat(), (p.second * h).toFloat()))
        }
        val dp = BrakeLogic.posAt(spec, a0, aspect)
        val dc = Offset((dp.first * w).toFloat(), (dp.second * h).toFloat())
        val dr = (spec.dotR * w).toFloat()
        val flash = if (timeMs - chasedAt < 300) 1f else 0f
        drawCircle(Color(0x55FF5A4D), dr * 1.6f, dc)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB199), Color(0xFFE53935)), Offset(dc.x - dr * 0.3f, dc.y - dr * 0.3f), dr * 1.4f), dr, dc)
        if (flash > 0f) drawCircle(Color.White.copy(alpha = 0.6f), dr * 1.2f, dc, style = Stroke(w * 0.006f))

        // الزر: قاعدة معدنية وقرص أحمر صغير ومكتوب عليه مكبح (خط رفيع كأنه من لوحة آلة)
        val br = (spec.buttonR * w).toFloat()
        val down = press.value
        drawCircle(Color(0x66000000), br * 1.25f, Offset(c.x, c.y + w * 0.012f))
        drawCircle(Color(0xFF6C7A89), br * 1.2f, c)
        drawCircle(Color(0xFF8FA0B3), br * 1.2f, c, style = Stroke(w * 0.006f))
        for (i in 0 until 8) { // مسامير القاعدة
            val a = i * PI.toFloat() / 4f
            drawCircle(Color(0xFF3F4A56), w * 0.004f, Offset(c.x + cos(a) * br * 1.08f, c.y + sin(a) * br * 1.08f))
        }
        drawCircle(Color(0xFF8E1B1B), br * (0.88f), Offset(c.x, c.y + br * 0.18f * (1f - down)))
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFF7A6B), Color(0xFFC62828)), Offset(c.x - br * 0.25f, c.y - br * 0.3f), br * 1.2f),
            br * 0.88f, Offset(c.x, c.y + br * 0.18f * down),
        )
        // رمز مكبح: مثلثان متقابلان صغيران (إشارة «توقف»)
        val tri = br * 0.28f
        drawRect(Color.White.copy(alpha = 0.9f), Offset(c.x - tri, c.y - tri + br * 0.18f * down), androidx.compose.ui.geometry.Size(tri * 2, tri * 2))

        // تلميح بعد خمول: الزر ينبض بحلقة
        val hint = if (calm || done) 0f else IdleHint.strength(timeMs, lastAct, 8000L)
        if (hint > 0f) {
            drawCircle(Color(0xFFFFE066).copy(alpha = 0.6f * hint), br * (1.5f + 0.3f * hint), c, style = Stroke(w * 0.007f))
        }

        // عند التوقف: حلقة موجة تتمدد من الزر
        if (braked >= 0) {
            val k = ((timeMs - braked) / 900f).coerceIn(0f, 1f)
            drawCircle(Color.White.copy(alpha = 0.5f * (1f - k)), rx * k, c, style = Stroke(w * 0.01f * (1f - k)))
        }
    }
}
