package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.IdleHint
import app.hadsa.domain.scene.WordOrderLayout
import app.hadsa.domain.scene.WordOrderSpec
import app.hadsa.domain.scene.WordOrderState
import app.hadsa.ui.theme.CairoFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «اليد الواحدة»: يد واحدة وظلّ يد ثانية. رتّب كلمات المثل بسحبها إلى الخانات (من اليمين)؛
 * فإذا صحّ المثل امتلأ الظلّ باليد الثانية وصفّقتا.
 */
@Composable
fun OneHandScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { WordOrderSpec.from(params) }
    val n = spec.n
    val aspect = ctx.level.aspect
    val state = remember(ctx.level.id) { WordOrderState(n, ctx.level.id.hashCode()) }
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    // مواضع البطاقات المرسومة (مراكز نسبية) تتبع أهدافها بنعومة
    val px = remember(ctx.level.id) { FloatArray(n) { WordOrderLayout.trayRect(state.trayPos(it), n).cx.toFloat() } }
    val py = remember(ctx.level.id) { FloatArray(n) { WordOrderLayout.trayRect(state.trayPos(it), n).cy.toFloat() } }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var lastAct by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var drag by remember(ctx.level.id) { mutableIntStateOf(-1) }
    var fx by remember(ctx.level.id) { mutableStateOf(0f) }
    var fy by remember(ctx.level.id) { mutableStateOf(0f) }
    var wrongAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val clap = remember(ctx.level.id) { Animatable(0f) }

    LaunchedEffect(ctx.level.id) {
        var prev = 0L
        while (true) withFrameMillis { now ->
            val dt = if (prev == 0L) 16L else (now - prev).coerceIn(1L, 64L)
            prev = now
            timeMs = now
            val a = 1f - exp(-dt / 55f)
            for (c in 0 until n) {
                val tx: Float
                val ty: Float
                if (drag == c) { tx = fx; ty = fy } else {
                    val s = state.slotOf[c]
                    val r = if (s >= 0) WordOrderLayout.slotRect(s, n) else WordOrderLayout.trayRect(state.trayPos(c), n)
                    tx = r.cx.toFloat(); ty = r.cy.toFloat()
                }
                val k = if (drag == c) 0.6f else a
                px[c] += (tx - px[c]) * k
                py[c] += (ty - py[c]) * k
            }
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
                val p0 = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h) ?: return@awaitEachGesture
                // أي بطاقة تحت الإصبع (من الأعلى)
                var picked = -1
                for (c in n - 1 downTo 0) {
                    val hw = chipHalfW(n)
                    if (abs(p0.first - px[c]) <= hw && abs(p0.second - py[c]) <= WordOrderLayout.H / 2 + 0.02) { picked = c; break }
                }
                if (picked < 0) return@awaitEachGesture
                drag = picked
                val offX = px[picked] - p0.first.toFloat()
                val offY = py[picked] - p0.second.toFloat()
                fx = px[picked]; fy = py[picked]
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    c.consume()
                    TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h)?.let {
                        fx = (it.first + offX).toFloat(); fy = (it.second + offY - 0.03).toFloat()
                    }
                    lastAct = timeMs
                    if (!c.pressed) break
                }
                val slot = WordOrderLayout.nearestSlot(fx.toDouble(), fy.toDouble(), n, aspect)
                if (slot >= 0) state.place(picked, slot) else state.remove(picked)
                drag = -1
                if (state.full) {
                    if (state.correct) {
                        done = true
                        ctx.haptic(Proximity.HIT)
                        scope.launch {
                            clap.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 2200, easing = LinearEasing))
                            ctx.solved()
                        }
                    } else wrongAt = timeMs
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000f
        val calm = ctx.reduceMotion
        val k = clap.value

        // مسرح دافئ بستارة علوية
        drawRect(Brush.verticalGradient(listOf(Color(0xFF3A1F4D), Color(0xFF7B3F61), Color(0xFFE8A87C))))
        for (i in 0 until 6) {
            val sx = w * (0.1f + 0.16f * i)
            drawRect(Color(0x14FFFFFF), Offset(sx, 0f), Size(w * 0.04f, h * 0.38f))
        }
        drawRect(Color(0xFF4A2C3A), Offset(0f, h * 0.9f), Size(w, h * 0.1f))

        // اليدان: اليمنى حقيقية، واليسرى ظلّ يمتلئ عند الفوز
        val handY = h * 0.22f
        val baseSep = w * 0.26f
        val sep = if (k <= 0f) baseSep else baseSep * (1f - 0.88f * abs(sin(k * 3f * PI.toFloat())))
        val bobY = if (calm || done) 0f else sin(t * 1.6f) * h * 0.006f
        val wrongK = maxOf(0f, 1f - (timeMs - wrongAt) / 600f)
        val shadowShake = if (calm) 0f else sin((timeMs - wrongAt) / 40f) * w * 0.01f * wrongK
        val fill = (k * 6f).coerceIn(0f, 1f)
        val hs = w * 0.34f
        drawHand(Offset(w / 2f + sep, handY + bobY), hs, false, Color(0xFFFFCBA4), 1f, false)
        drawHand(Offset(w / 2f - sep + shadowShake, handY - bobY), hs, true, Color(0xFFFFCBA4), fill, false)
        if (fill < 1f) drawHand(Offset(w / 2f - sep + shadowShake, handY - bobY), hs, true, Color(0xAAFFFFFF), 1f - fill, true)

        // وميض التصفيق: خطوط وشرر عند التقاء اليدين
        if (k > 0f && sep < baseSep * 0.4f) {
            val cx = w / 2f
            for (i in 0 until 10) {
                val a = i * (PI.toFloat() / 5f)
                val r0 = w * 0.08f
                val r1 = w * (0.14f + 0.03f * (i % 2))
                drawLine(Color(0xFFFFE066), Offset(cx + cos(a) * r0, handY + sin(a) * r0), Offset(cx + cos(a) * r1, handY + sin(a) * r1), w * 0.007f)
            }
        }

        // الخانات (يمين → يسار) والبطاقات
        val hint = if (calm || done || drag >= 0) 0f else IdleHint.strength(timeMs, lastAct, 9000L)
        for (s in 0 until n) {
            val r = WordOrderLayout.slotRect(s, n)
            val sh = if (calm) 0f else sin((timeMs - wrongAt) / 38f + s) * w * 0.008f * wrongK
            val tl = Offset((r.left * w).toFloat() + sh, (r.top * h).toFloat())
            val sz = Size(((r.right - r.left) * w).toFloat(), ((r.bottom - r.top) * h).toFloat())
            drawRoundRect(Color(0x33FFFFFF), tl, sz, CornerRadius(w * 0.02f))
            drawRoundRect(Color(0x99FFFFFF), tl, sz, CornerRadius(w * 0.02f), style = Stroke(w * 0.004f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.02f, w * 0.015f))))
            if (s == 0 && hint > 0f) drawRoundRect(Color(0xFFFFE066).copy(alpha = 0.7f * hint), tl, sz, CornerRadius(w * 0.02f), style = Stroke(w * 0.008f))
        }
        // بطاقة تُسحب تُرسم آخراً
        val order = (0 until n).sortedBy { if (drag == it) 1 else 0 }
        for (c in order) {
            val r = WordOrderLayout.slotRect(0, n)
            val cw = ((r.right - r.left) * w).toFloat()
            val chh = (WordOrderLayout.H * h).toFloat()
            val lifted = drag == c
            val sh = if (state.slotOf[c] >= 0 && !done) sin((timeMs - wrongAt) / 38f + state.slotOf[c]) * w * 0.008f * wrongK else 0f
            val l = px[c] * w - cw / 2f + sh
            val tp = py[c] * h - chh / 2f - (if (lifted) h * 0.008f else 0f)
            val ok = done
            drawWord(measurer, spec.words[c], l, tp, cw, chh, w, lifted, ok)
        }
    }
}

private fun chipHalfW(n: Int): Double {
    val r = WordOrderLayout.slotRect(0, n)
    return (r.right - r.left) / 2 + 0.01
}

private fun DrawScope.drawWord(m: TextMeasurer, text: String, l: Float, t: Float, cw: Float, ch: Float, w: Float, lifted: Boolean, ok: Boolean) {
    if (lifted) drawRoundRect(Color(0x44000000), Offset(l + w * 0.008f, t + w * 0.016f), Size(cw, ch), CornerRadius(w * 0.02f))
    drawRoundRect(if (ok) Color(0xFFFFF3B0) else Color(0xFFFFFBF0), Offset(l, t), Size(cw, ch), CornerRadius(w * 0.02f))
    drawRoundRect(Color(0xFF6A3D52), Offset(l, t), Size(cw, ch), CornerRadius(w * 0.02f), style = Stroke(w * 0.005f))
    var fs = ch * 0.52f
    var laid = m.measure(text, TextStyle(fontSize = fs.toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color(0xFF3A1F4D), textDirection = TextDirection.Rtl))
    if (laid.size.width > cw * 0.9f) {
        fs *= cw * 0.9f / laid.size.width
        laid = m.measure(text, TextStyle(fontSize = fs.toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color(0xFF3A1F4D), textDirection = TextDirection.Rtl))
    }
    drawText(laid, topLeft = Offset(l + (cw - laid.size.width) / 2f, t + (ch - laid.size.height) / 2f))
}

/** كفّ مسطّحة: راحة وأربع أصابع وإبهام. mirror = اليد اليسرى. */
private fun DrawScope.drawHand(c: Offset, s: Float, mirror: Boolean, color: Color, alpha: Float, outline: Boolean) {
    if (alpha <= 0.01f) return
    val col = color.copy(alpha = color.alpha * alpha)
    val dash = PathEffect.dashPathEffect(floatArrayOf(s * 0.05f, s * 0.04f))
    fun DrawScope.part(tl: Offset, sz: Size, rad: Float) {
        if (outline) drawRoundRect(col, tl, sz, CornerRadius(rad), style = Stroke(s * 0.02f, pathEffect = dash))
        else drawRoundRect(col, tl, sz, CornerRadius(rad))
    }
    scale(if (mirror) -1f else 1f, 1f, c) {
        part(Offset(c.x - s * 0.30f, c.y), Size(s * 0.60f, s * 0.55f), s * 0.18f) // الراحة
        val heights = listOf(0.52f, 0.68f, 0.62f, 0.48f)
        for (i in 0 until 4) {
            val fxp = c.x - s * 0.30f + s * 0.02f + i * s * 0.155f
            part(Offset(fxp, c.y - s * heights[i] + s * 0.06f), Size(s * 0.125f, s * heights[i]), s * 0.06f)
        }
        rotate(-40f, Offset(c.x - s * 0.30f, c.y + s * 0.30f)) {
            part(Offset(c.x - s * 0.30f - s * 0.12f, c.y + s * 0.05f), Size(s * 0.13f, s * 0.38f), s * 0.06f) // الإبهام
        }
    }
}
