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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.MirrorClockLogic
import app.hadsa.domain.scene.MirrorClockSpec
import app.hadsa.ui.theme.CairoFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MIRROR_CY = 0.26f
private const val WATCH_CY = 0.70f

/**
 * «الساعة في المرآة»: مرآة ذهبية تعكس ساعة حائط خلفك. اضبط ساعة يدك على الوقت الحقيقي بتدوير العقارب
 * (اسحب حول الساعة) ثم اضغط «تأكيد». المرآة تقلب اليمين باليسار، وما تقرؤه فيها ليس الوقت الحقيقي.
 */
@Composable
fun MirrorClockScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { MirrorClockSpec.from(params) }
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    var minutes by remember(ctx.level.id) { mutableDoubleStateOf(spec.startMin.toDouble()) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var dragging by remember(ctx.level.id) { mutableStateOf(false) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var wrongAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var msg by remember(ctx.level.id) { mutableStateOf("") }
    var msgAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    val win = remember(ctx.level.id) { Animatable(0f) }

    LaunchedEffect(ctx.level.id) { while (true) withFrameMillis { now -> timeMs = now } }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            val c = Offset(w * 0.5f, h * WATCH_CY)
            val r = w * 0.27f
            val confirm = Rect(Offset(w * 0.30f, h * 0.915f), Size(w * 0.40f, h * 0.07f))
            awaitEachGesture {
                val down = awaitFirstDown()
                if (done) return@awaitEachGesture
                val p0 = down.position
                if (confirm.contains(p0)) {
                    if (MirrorClockLogic.matches(minutes, spec.realMin, spec.tolerance)) {
                        done = true
                        ctx.haptic(Proximity.HIT)
                        scope.launch {
                            win.animateTo(1f, tween(if (ctx.reduceMotion) 60 else 1500))
                            delay(if (ctx.reduceMotion) 100L else 300L)
                            ctx.solved()
                        }
                    } else {
                        wrongAt = timeMs
                        msg = if (MirrorClockLogic.isMirrorTrap(minutes, spec)) "هذا ما تقوله المرآة… لا ما تقوله الساعة." else "ليس هذا الوقت."
                        msgAt = timeMs
                    }
                    return@awaitEachGesture
                }
                if (hypot(p0.x - c.x, p0.y - c.y) > r * 1.35f) return@awaitEachGesture
                dragging = true
                var prev = MirrorClockLogic.angleOf((p0.x - c.x).toDouble(), (p0.y - c.y).toDouble())
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull() ?: break
                    ch.consume()
                    val dx = (ch.position.x - c.x).toDouble()
                    val dy = (ch.position.y - c.y).toDouble()
                    if (hypot(dx, dy) > r * 0.12) {
                        val cur = MirrorClockLogic.angleOf(dx, dy)
                        minutes = MirrorClockLogic.wrap(minutes + MirrorClockLogic.deltaMinutes(prev, cur))
                        prev = cur
                    }
                    if (!ch.pressed) break
                }
                dragging = false
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000f
        val calm = ctx.reduceMotion
        val wk = win.value

        // ---- المرآة الذهبية مع انعكاس ساعة الحائط ----
        val mc = Offset(w * 0.5f, h * MIRROR_CY)
        val mrx = w * 0.30f
        val mry = h * 0.215f
        val glass = Path().apply { addOval(Rect(mc.x - mrx, mc.y - mry, mc.x + mrx, mc.y + mry)) }
        drawOval(Color(0x55000000), Offset(mc.x - mrx - w * 0.01f, mc.y - mry + h * 0.01f), Size(mrx * 2 + w * 0.02f, mry * 2))
        clipPath(glass) {
            drawRect(Brush.linearGradient(listOf(Color(0xFFBBE6FF), Color(0xFF5AA9E6), Color(0xFF3B7BD1)), Offset(mc.x - mrx, mc.y - mry), Offset(mc.x + mrx, mc.y + mry)), Offset(mc.x - mrx, mc.y - mry), Size(mrx * 2, mry * 2))
            // الانعكاس: ساعة الحائط بالوقت الحقيقي لكن مقلوبة أفقياً (الأرقام أيضاً)
            scale(-1f, 1f, mc) {
                drawClock(measurer, mc, w * 0.19f, spec.realMin.toDouble(), true, Color(0xFFF1E6CF).copy(alpha = 0.92f), Color(0xFF7A5A2A))
            }
            // لمعة تمرّ على الزجاج
            if (!calm) {
                val sweep = ((t * 0.25f) % 1.6f) - 0.3f
                val x0 = mc.x - mrx + sweep * mrx * 2
                val band = Path().apply {
                    moveTo(x0, mc.y - mry); lineTo(x0 + w * 0.07f, mc.y - mry)
                    lineTo(x0 - w * 0.12f, mc.y + mry); lineTo(x0 - w * 0.19f, mc.y + mry); close()
                }
                drawPath(band, Color(0x33FFFFFF))
            }
        }
        // الإطار
        drawOval(Brush.verticalGradient(listOf(Color(0xFFFFE066), Color(0xFFB8860B)), mc.y - mry, mc.y + mry), Offset(mc.x - mrx, mc.y - mry), Size(mrx * 2, mry * 2), style = Stroke(w * 0.03f))
        drawOval(Color(0xFF6A4A00), Offset(mc.x - mrx - w * 0.015f, mc.y - mry - w * 0.015f), Size(mrx * 2 + w * 0.03f, mry * 2 + w * 0.03f), style = Stroke(w * 0.005f))
        for (i in 0 until 8) { // جواهر على الإطار تلمع
            val a = i * PI.toFloat() / 4f + PI.toFloat() / 8f
            val gp = Offset(mc.x + cos(a) * mrx, mc.y + sin(a) * mry)
            val tw = if (calm) 0.7f else 0.5f + 0.5f * sin(t * 2.4f + i)
            drawCircle(Color(0xFF4FC3F7), w * 0.014f, gp)
            drawCircle(Color.White.copy(alpha = 0.4f + 0.5f * tw), w * 0.005f, Offset(gp.x - w * 0.003f, gp.y - w * 0.003f))
        }

        // ---- ساعة اليد ----
        val c = Offset(w * 0.5f, h * WATCH_CY)
        val r = w * 0.27f
        val shake = if (calm) 0f else sin((timeMs - wrongAt) / 28f) * w * 0.012f * maxOf(0f, 1f - (timeMs - wrongAt) / 500f)
        val cc = Offset(c.x + shake, c.y)
        // الحلقة والعروة
        drawRoundRect(Color(0xFFB8860B), Offset(cc.x - w * 0.035f, cc.y - r - w * 0.075f), Size(w * 0.07f, w * 0.06f), CornerRadius(w * 0.02f))
        drawCircle(Color(0x55000000), r * 1.12f, Offset(cc.x + w * 0.008f, cc.y + w * 0.012f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE066), Color(0xFFC8920F)), cc, r * 1.1f), r * 1.1f, cc)
        drawCircle(Color(0xFF6A4A00), r * 1.1f, cc, style = Stroke(w * 0.005f))
        val glow = if (dragging && !calm) 1f else 0f
        if (glow > 0f) drawCircle(Color(0x55FFF59D), r * 1.2f, cc, style = Stroke(w * 0.012f))
        val m = if (wk > 0f) minutes else minutes
        drawClock(measurer, cc, r, m, true, Color(0xFFFFF4DC), Color(0xFF3A2400))
        // يد الدقائق ورأس قابل للإمساك
        val ma = MirrorClockLogic.minuteAngle(m).toFloat() * PI.toFloat() / 180f
        val tip = Offset(cc.x + sin(ma) * r * 0.82f, cc.y - cos(ma) * r * 0.82f)
        drawCircle(Color(0xFFE53935).copy(alpha = 0.85f), w * 0.016f, tip)

        // زر تأكيد
        val cr = Rect(Offset(w * 0.30f, h * 0.915f), Size(w * 0.40f, h * 0.07f))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF9CCC65), Color(0xFF558B2F)), cr.top, cr.bottom), cr.topLeft, cr.size, CornerRadius(w * 0.03f))
        drawRoundRect(Color(0xFF2E5A12), cr.topLeft, cr.size, CornerRadius(w * 0.03f), style = Stroke(w * 0.004f))
        label(measurer, "تأكيد", cr.center, w * 0.05f, Color.White)

        // رسالة قصيرة
        val ma2 = (timeMs - msgAt) / 1000f
        if (msg.isNotEmpty() && ma2 < 3f) {
            val al = if (ma2 < 2.3f) 1f else 1f - (ma2 - 2.3f) / 0.7f
            val tl = Offset(w * 0.5f, h * 0.51f)
            drawRoundRect(Color(0xCC201030).copy(alpha = 0.8f * al), Offset(w * 0.06f, tl.y - h * 0.03f), Size(w * 0.88f, h * 0.06f), CornerRadius(w * 0.03f))
            label(measurer, msg, tl, w * 0.038f, Color(0xFFFFF59D).copy(alpha = al))
        }

        // احتفال: شرر ذهبي من الساعة
        if (wk > 0f) for (i in 0 until 24) {
            val a = i * 0.2618f + t
            val rr = r * (1.15f + 1.2f * wk)
            drawCircle(Color(0xFFFFD54F).copy(alpha = 1f - wk), w * 0.009f, Offset(cc.x + cos(a) * rr, cc.y + sin(a) * rr))
        }
    }
}

/** ساعة بوجه كريمي، أرقام 1–12، علامات، وعقارب لساعة/دقائق كلية m (0..719). */
private fun DrawScope.drawClock(m: TextMeasurer, c: Offset, r: Float, minutes: Double, numerals: Boolean, face: Color, ink: Color) {
    drawCircle(face, r, c)
    drawCircle(ink.copy(alpha = 0.5f), r, c, style = Stroke(r * 0.04f))
    for (i in 0 until 60) {
        val a = i * 6f * PI.toFloat() / 180f
        val big = i % 5 == 0
        val l0 = if (big) 0.86f else 0.93f
        drawLine(ink.copy(alpha = if (big) 0.9f else 0.45f), Offset(c.x + sin(a) * r * l0, c.y - cos(a) * r * l0), Offset(c.x + sin(a) * r * 0.97f, c.y - cos(a) * r * 0.97f), r * (if (big) 0.03f else 0.015f))
    }
    if (numerals) for (n in 1..12) {
        val a = n * 30f * PI.toFloat() / 180f
        val st = TextStyle(fontSize = (r * 0.22f).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = ink, textDirection = TextDirection.Ltr)
        val laid = m.measure(n.toString(), st)
        drawText(laid, topLeft = Offset(c.x + sin(a) * r * 0.70f - laid.size.width / 2f, c.y - cos(a) * r * 0.70f - laid.size.height / 2f))
    }
    val ha = MirrorClockLogic.hourAngle(minutes).toFloat()
    val mi = MirrorClockLogic.minuteAngle(minutes).toFloat()
    rotate(ha, c) { drawLine(ink, c, Offset(c.x, c.y - r * 0.48f), r * 0.075f, StrokeCap.Round) }
    rotate(mi, c) { drawLine(ink, c, Offset(c.x, c.y - r * 0.78f), r * 0.045f, StrokeCap.Round) }
    drawCircle(ink, r * 0.06f, c)
}

private fun DrawScope.label(m: TextMeasurer, text: String, center: Offset, fontPx: Float, color: Color) {
    val st = TextStyle(fontSize = fontPx.toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = color, textDirection = TextDirection.Rtl)
    val laid = m.measure(text, st)
    drawText(laid, topLeft = Offset(center.x - laid.size.width / 2f, center.y - laid.size.height / 2f))
}
