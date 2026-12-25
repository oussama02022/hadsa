package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.IdleHint
import app.hadsa.domain.scene.PaintedWindowLogic
import app.hadsa.domain.scene.PaintedWindowSpec
import app.hadsa.domain.TouchLogic
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «النافذة المرسومة»: جدار عليه ما يبدو نافذة. في الحقيقة هي لوحة معلّقة بمسمار تغطي النافذة الحقيقية.
 * اسحب اللوحة جانباً (تتأرجح من مسمارها) فيظهر المقبض الحقيقي؛ المسه لتُفتح النافذة وتدخل نسمة وعصفور.
 */
@Composable
fun PaintedWindowScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { PaintedWindowSpec.from(params) }
    val aspect = ctx.level.aspect
    val scope = rememberCoroutineScope()
    var ox by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var oy by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var lastAct by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var dragging by remember(ctx.level.id) { mutableStateOf(false) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var tapAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    val open = remember(ctx.level.id) { Animatable(0f) }
    val springBack = remember(ctx.level.id) { Animatable(0f) }

    LaunchedEffect(ctx.level.id) {
        while (true) withFrameMillis { now -> timeMs = now }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                lastAct = timeMs
                if (done) return@awaitEachGesture
                val n0 = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h) ?: return@awaitEachGesture
                val x0 = n0.first
                val y0 = n0.second
                val startOx = ox.toDouble()
                val startOy = oy.toDouble()
                if (PaintedWindowLogic.hitsRealHandle(x0, y0, spec, startOx, startOy, aspect)) {
                    done = true
                    ctx.haptic(Proximity.HIT)
                    scope.launch {
                        open.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 1300, easing = FastOutSlowInEasing))
                        ctx.solved()
                    }
                    return@awaitEachGesture
                }
                val onPaint = PaintedWindowLogic.onPainting(x0, y0, spec, startOx, startOy)
                if (!onPaint) { tapAt = timeMs; return@awaitEachGesture }
                dragging = true
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    c.consume()
                    TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h)?.let {
                        val (nx, ny) = PaintedWindowLogic.clampOffset(startOx + (it.first - x0), startOy + (it.second - y0))
                        ox = nx.toFloat(); oy = ny.toFloat()
                    }
                    lastAct = timeMs
                    if (!c.pressed) break
                }
                dragging = false
                if (!PaintedWindowLogic.staysAside(spec, ox.toDouble(), oy.toDouble(), aspect)) {
                    // ترتدّ اللوحة إلى مكانها بنابض
                    val fx = ox; val fy = oy
                    scope.launch {
                        springBack.snapTo(1f)
                        springBack.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) {
                            ox = fx * value; oy = fy * value
                        }
                    }
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000f
        val calm = ctx.reduceMotion
        val o = FastOutSlowInEasing.transform(open.value)

        // الجدار: ورق جدران بخطوط رفيعة وزخارف
        drawRect(Brush.verticalGradient(listOf(Color(0xFFEBD9C0), Color(0xFFD9C09B))))
        var sx = 0f
        while (sx < w) { drawRect(Color(0x10000000), Offset(sx, 0f), Size(w * 0.012f, h)); sx += w * 0.09f }
        drawRect(Color(0xFF8A6A46), Offset(0f, h * 0.90f), Size(w, h * 0.10f))
        drawRect(Color(0xFFF2E6D0), Offset(0f, h * 0.875f), Size(w, h * 0.025f)) // شريط الحافة

        val pw = (spec.pw * w).toFloat()
        val ph = (spec.ph * h).toFloat()
        val cx = (spec.cx * w).toFloat()
        val cy = (spec.cy * h).toFloat()
        val left = cx - pw / 2
        val top = cy - ph / 2

        // النافذة الحقيقية خلف اللوحة
        drawRealWindow(left, top, pw, ph, t, o, calm)
        val hx = (spec.handleX * w).toFloat()
        val hy = (spec.handleY * h).toFloat()
        drawRealHandle(hx, hy, w * 0.034f, o, t, timeMs, tapAt, calm)

        // نسمة الهواء والعصفور بعد الفتح
        if (o > 0.4f) drawBird(left, top, pw, ph, (o - 0.4f) / 0.6f, t)

        // اللوحة: مسمار في أعلاها، تتأرجح بتأثير السحب، وتهتزّ قليلاً وحدها (حياة بلا لمس)
        val idleWobble = if (calm || dragging || done) 0f else sin(t * 1.6f) * 0.6f
        val hint = if (calm || done || dragging) 0f else IdleHint.strength(timeMs, lastAct, 8000L)
        val lift = if (hint > 0f) sin(t * 9f) * 1.6f * hint else 0f
        val pxOff = ox * w
        val pyOff = oy * h
        val tilt = PaintedWindowLogic.tiltDeg(ox.toDouble()) + idleWobble + lift
        if (!done || o < 1f) {
            val alpha = 1f
            val pivot = Offset(cx + pxOff, top + pyOff)
            // ظلّ اللوحة على الجدار
            drawRoundRect(Color(0x33000000), Offset(left + pxOff + w * 0.012f, top + pyOff + h * 0.010f), Size(pw, ph), CornerRadius(w * 0.012f))
            rotate(tilt, pivot) {
                drawPainting(left + pxOff, top + pyOff, pw, ph, hx - left, hy - top, t, calm, alpha)
            }
            // المسمار
            drawCircle(Color(0xFF4A4A4A), w * 0.011f, pivot)
            drawCircle(Color(0xFFB8B8B8), w * 0.005f, Offset(pivot.x - w * 0.002f, pivot.y - w * 0.002f))
        }
    }
}

private fun DrawScope.drawRealWindow(l: Float, t: Float, pw: Float, ph: Float, time: Float, open: Float, calm: Boolean) {
    val w = size.width
    // إطار خشبي
    drawRoundRect(Color(0xFF6B4A2E), Offset(l - w * 0.02f, t - w * 0.02f), Size(pw + w * 0.04f, ph + w * 0.04f), CornerRadius(w * 0.012f))
    // سماء حقيقية: تدرّج + شمس تتنفس + سحب تمرّ
    drawRect(Brush.verticalGradient(listOf(Color(0xFF5BB6F0), Color(0xFFBFE6FA)), t, t + ph), Offset(l, t), Size(pw, ph))
    val sun = Offset(l + pw * 0.78f, t + ph * 0.25f)
    val pulse = if (calm) 1f else 1f + 0.05f * sin(time * 2f)
    drawCircle(Color(0x55FFF3A0), pw * 0.17f * pulse, sun)
    drawCircle(Color(0xFFFFE45E), pw * 0.09f, sun)
    for (i in 0 until 3) {
        val speed = 0.018f + 0.01f * i
        val px = ((time * speed + i * 0.37f) % 1.3f) - 0.15f
        val cc = Offset(l + pw * px, t + ph * (0.22f + 0.2f * i))
        if (cc.x > l - pw * 0.2f && cc.x < l + pw * 1.1f) drawCloud(cc, pw * (0.18f + 0.03f * i), Color.White, l, l + pw)
    }
    // تلال بعيدة
    drawCircle(Color(0xFF7FBF6A), pw * 0.45f, Offset(l + pw * 0.2f, t + ph * 1.18f))
    drawCircle(Color(0xFF66AA55), pw * 0.5f, Offset(l + pw * 0.85f, t + ph * 1.22f))
    // الضلفتان: تنفتحان عند الحل (تنكمشان نحو الأطراف)
    val sash = pw / 2 * (1f - 0.85f * open)
    val glass = Color(0x22FFFFFF)
    drawRect(glass, Offset(l, t), Size(sash, ph))
    drawRect(glass, Offset(l + pw - sash, t), Size(sash, ph))
    val bar = Color(0xFF6B4A2E)
    drawRect(bar, Offset(l, t), Size(w * 0.012f, ph))
    drawRect(bar, Offset(l + sash - w * 0.006f, t), Size(w * 0.012f, ph))
    drawRect(bar, Offset(l + pw - sash - w * 0.006f, t), Size(w * 0.012f, ph))
    drawRect(bar, Offset(l + pw - w * 0.012f, t), Size(w * 0.012f, ph))
    drawRect(bar, Offset(l, t + ph / 2 - w * 0.006f), Size(sash, w * 0.012f))
    drawRect(bar, Offset(l + pw - sash, t + ph / 2 - w * 0.006f), Size(sash, w * 0.012f))
    // عتبة
    drawRoundRect(Color(0xFF8A623D), Offset(l - w * 0.03f, t + ph + w * 0.012f), Size(pw + w * 0.06f, w * 0.03f), CornerRadius(w * 0.008f))
    // ستارة تتمايل مع النسمة بعد الفتح
    val sway = if (calm) 0f else sin(time * 2.2f) * pw * 0.02f * open
    drawCurtain(l - w * 0.02f, t - w * 0.02f, pw * 0.16f + sway, ph + w * 0.04f, true)
    drawCurtain(l + pw + w * 0.02f - (pw * 0.16f - sway), t - w * 0.02f, pw * 0.16f - sway, ph + w * 0.04f, false)
}

private fun DrawScope.drawCurtain(x: Float, y: Float, cw: Float, ch: Float, leftSide: Boolean) {
    val w = size.width
    drawRect(Color(0xFFD9695F), Offset(x, y), Size(cw, ch))
    var i = 0
    while (i < 4) {
        val fx = x + cw * (0.15f + 0.22f * i)
        drawRect(Color(0x22000000), Offset(fx, y), Size(w * 0.006f, ch))
        i++
    }
    drawRect(Color(0xFF5E3B22), Offset(x - (if (leftSide) w * 0.01f else 0f), y - w * 0.012f), Size(cw + w * 0.01f, w * 0.014f))
}

private fun DrawScope.drawCloud(c: Offset, r: Float, color: Color, minX: Float, maxX: Float) {
    val parts = listOf(Offset(-r * 0.7f, 0f) to r * 0.5f, Offset(0f, -r * 0.25f) to r * 0.62f, Offset(r * 0.7f, 0f) to r * 0.5f, Offset(0f, r * 0.15f) to r * 0.55f)
    for ((o, rr) in parts) {
        val p = Offset(c.x + o.x, c.y + o.y)
        if (p.x > minX - rr && p.x < maxX + rr) drawCircle(color, rr, p)
    }
}

private fun DrawScope.drawBird(l: Float, t: Float, pw: Float, ph: Float, k: Float, time: Float) {
    val bx = l + pw * (1.2f - 0.7f * k)
    val by = t + ph * (0.1f + 0.35f * k) + sin(time * 6f) * ph * 0.01f
    val flap = sin(time * 18f) * 0.35f
    val s = pw * 0.07f
    val body = Color(0xFF30424F)
    drawCircle(body, s * 0.5f, Offset(bx, by))
    drawLine(body, Offset(bx, by), Offset(bx - s, by - s * (0.4f + flap)), s * 0.28f)
    drawLine(body, Offset(bx, by), Offset(bx + s, by - s * (0.4f - flap)), s * 0.28f)
    drawCircle(Color(0xFFFFB347), s * 0.14f, Offset(bx - s * 0.5f, by))
}

private fun DrawScope.drawRealHandle(x: Float, y: Float, r: Float, open: Float, time: Float, now: Long, tapAt: Long, calm: Boolean) {
    // مقبض نحاسي حقيقي: لامع، يومض لمعة خفيفة كي يُلاحَظ إذا انكشف
    val glint = if (calm) 0.5f else 0.5f + 0.5f * sin(time * 3f)
    drawRoundRect(Color(0xFF8C5A1E), Offset(x - r * 0.35f, y - r * 1.4f), Size(r * 0.7f, r * 2.8f), CornerRadius(r * 0.3f))
    drawRoundRect(Color(0xFFD9A441), Offset(x - r * 0.22f, y - r * 1.3f), Size(r * 0.44f, r * 2.4f), CornerRadius(r * 0.22f))
    drawCircle(Color.White.copy(alpha = 0.25f + 0.4f * glint), r * 0.16f, Offset(x - r * 0.08f, y - r * 0.6f))
}

/** اللوحة: نافذة مرسومة بدقة، بسماء مسطّحة وسحابة جامدة ومقبض مرسوم يشبه الحقيقي تماماً. */
private fun DrawScope.drawPainting(l: Float, t: Float, pw: Float, ph: Float, hdx: Float, hdy: Float, time: Float, calm: Boolean, alpha: Float) {
    val w = size.width
    // إطار اللوحة نفسه خشب أغمق قليلاً (فرق دقيق)
    drawRoundRect(Color(0xFF5D4128).copy(alpha = alpha), Offset(l - w * 0.02f, t - w * 0.02f), Size(pw + w * 0.04f, ph + w * 0.04f), CornerRadius(w * 0.012f))
    drawRect(Color(0xFF63B4E6).copy(alpha = alpha), Offset(l, t), Size(pw, ph))
    drawCircle(Color(0xFFFFE45E).copy(alpha = alpha), pw * 0.09f, Offset(l + pw * 0.78f, t + ph * 0.25f))
    drawCloud(Offset(l + pw * 0.30f, t + ph * 0.30f), pw * 0.18f, Color.White.copy(alpha = alpha), l, l + pw)
    drawCircle(Color(0xFF6DB05B).copy(alpha = alpha), pw * 0.45f, Offset(l + pw * 0.2f, t + ph * 1.18f))
    val bar = Color(0xFF5D4128).copy(alpha = alpha)
    drawRect(bar, Offset(l + pw / 2 - w * 0.006f, t), Size(w * 0.012f, ph))
    drawRect(bar, Offset(l, t + ph / 2 - w * 0.006f), Size(pw, w * 0.012f))
    drawRoundRect(Color(0xFF875B24).copy(alpha = alpha), Offset(l - w * 0.03f, t + ph + w * 0.012f), Size(pw + w * 0.06f, w * 0.03f), CornerRadius(w * 0.008f))
    // مقبض مرسوم (باهت ومسطّح)
    val r = w * 0.034f
    val hx = l + hdx
    val hy = t + hdy
    drawRoundRect(Color(0xFFC9A04A).copy(alpha = alpha), Offset(hx - r * 0.3f, hy - r * 1.3f), Size(r * 0.6f, r * 2.6f), CornerRadius(r * 0.3f))
    // لمسة مرسومة تدلّ أنه لوحة: لمعة ثابتة لا تتحرك أبداً
    drawLine(Color.White.copy(alpha = 0.18f * alpha), Offset(l + pw * 0.06f, t + ph * 0.06f), Offset(l + pw * 0.22f, t + ph * 0.02f), w * 0.004f)
    drawRoundRect(Color(0x33000000).copy(alpha = 0.2f * alpha), Offset(l, t), Size(pw, ph), CornerRadius(0f), style = Stroke(w * 0.003f))
}
