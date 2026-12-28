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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.AnswerResult
import app.hadsa.domain.scene.BalanceSpec
import app.hadsa.domain.scene.BalanceState
import app.hadsa.domain.scene.Tilt
import app.hadsa.ui.theme.CairoFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PIVOT_Y = 0.285f
private const val BEAM_L = 0.32f
private const val HANG = 0.17f
private val SLOT_OFFSETS = listOf(-0.075f to -0.033f, 0f to -0.033f, 0.075f to -0.033f, 0f to -0.098f)

private fun homeOf(c: Int, w: Float, h: Float): Offset {
    val row = if (c < 5) 0 else 1
    val xs = if (row == 0) listOf(0.14f, 0.32f, 0.50f, 0.68f, 0.86f) else listOf(0.23f, 0.41f, 0.59f, 0.77f)
    val i = if (row == 0) c else c - 5
    return Offset(xs[i.coerceIn(0, xs.size - 1)] * w, (if (row == 0) 0.775f else 0.895f) * h)
}

private fun panCenter(right: Boolean, w: Float, h: Float, angDeg: Float): Offset {
    val a = angDeg * PI.toFloat() / 180f
    val ex = w * 0.5f + (if (right) 1f else -1f) * BEAM_L * w * cos(a)
    val ey = h * PIVOT_Y + (if (right) 1f else -1f) * BEAM_L * w * sin(a)
    return Offset(ex, ey + HANG * w)
}

private fun weighRect(w: Float, h: Float) = Rect(Offset(0.14f * w, 0.62f * h), Size(0.32f * w, 0.07f * h))
private fun answerRect(w: Float, h: Float) = Rect(Offset(0.54f * w, 0.62f * h), Size(0.32f * w, 0.07f * h))

/**
 * «الميزان»: تسع عملات، واحدة أثقل. وزنتان فقط ثم اختر الأثقل بسحبها إلى صندوق «الأثقل».
 * الميزان مقفول ولا يميل إلا حين تضغط «وزّن». لا تلميح ولا أرقام على العملات.
 */
@Composable
fun CoinBalanceScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { BalanceSpec.from(params) }
    val n = spec.coins
    val coinImg = ImageBitmap.imageResource(R.drawable.prop_coin_front)
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()

    var attempt by remember(ctx.level.id) { mutableIntStateOf(0) }
    val bs = remember(ctx.level.id, attempt) { BalanceState(spec, attempt) }
    var version by remember(ctx.level.id) { mutableIntStateOf(0) } // يُحدَّث عند تغيّر محتوى الكفّتين
    var shown by remember(ctx.level.id) { mutableStateOf<Tilt?>(null) }
    var ang by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var vel by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var held by remember(ctx.level.id) { mutableIntStateOf(-1) }
    var fx by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var fy by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var msg by remember(ctx.level.id) { mutableStateOf("") }
    var msgAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var wrongCoin by remember(ctx.level.id) { mutableIntStateOf(-1) }
    var wrongAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var boxShakeAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var winAt by remember(ctx.level.id) { mutableLongStateOf(-1L) }
    var sizeW by remember(ctx.level.id) { mutableFloatStateOf(1f) }
    var sizeH by remember(ctx.level.id) { mutableFloatStateOf(1f) }
    val px = remember(ctx.level.id) { FloatArray(n) }
    val py = remember(ctx.level.id) { FloatArray(n) }
    val pr = remember(ctx.level.id) { FloatArray(n) { 0.115f } } // نصف قطر نسبي للعرض
    var inited by remember(ctx.level.id) { mutableStateOf(false) }

    LaunchedEffect(ctx.level.id) {
        var prev = 0L
        while (true) withFrameMillis { now ->
            val dt = if (prev == 0L) 16L else (now - prev).coerceIn(1L, 64L)
            prev = now
            timeMs = now
            val dts = dt / 1000f
            // نابض الذراع: يهتزّ ثم يستقر
            val target = when (shown) { Tilt.Left -> -13f; Tilt.Right -> 13f; Tilt.Level -> 0f; null -> 0f }
            val acc = -70f * (ang - target) - 6.5f * vel
            vel += acc * dts
            ang += vel * dts
            // العملات تتبع أهدافها
            val w = sizeW; val h = sizeH
            if (w > 1f) {
                val k = 1f - exp(-dt / 70f)
                val lp = panCenter(false, w, h, ang)
                val rp = panCenter(true, w, h, ang)
                for (c in 0 until n) {
                    val tgt: Offset
                    val rad: Float
                    if (held == c) { tgt = Offset(fx, fy); rad = 0.075f }
                    else if (c in bs.left || c in bs.right) {
                        val right = c in bs.right
                        val list = (if (right) bs.right else bs.left).toList().sorted()
                        val idx = list.indexOf(c).coerceIn(0, 3)
                        val base = if (right) rp else lp
                        val (ox, oy) = SLOT_OFFSETS[idx]
                        tgt = Offset(base.x + ox * w, base.y + oy * w)
                        rad = 0.036f
                    } else { tgt = homeOf(c, w, h); rad = 0.058f }
                    if (!inited) { px[c] = tgt.x; py[c] = tgt.y; pr[c] = rad }
                    px[c] += (tgt.x - px[c]) * (if (held == c) 0.6f else k)
                    py[c] += (tgt.y - py[c]) * (if (held == c) 0.6f else k)
                    pr[c] += (rad - pr[c]) * k
                }
                inited = true
            }
        }
    }

    fun say(text: String) { msg = text; msgAt = timeMs }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id, attempt) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                if (done) return@awaitEachGesture
                val p0 = down.position
                // زر وزّن
                if (weighRect(w, h).contains(p0)) {
                    val r = bs.weigh()
                    if (r == null) {
                        say(if (bs.weighingsLeft <= 0) "انتهت الوزنتان. اختر الأثقل." else "ضع عملة في كل كفّة أولاً.")
                    } else {
                        shown = r; vel += 0f
                        say(when (r) { Tilt.Left -> "اليسرى أثقل"; Tilt.Right -> "اليمنى أثقل"; Tilt.Level -> "متساويتان" })
                    }
                    return@awaitEachGesture
                }
                // التقاط عملة (الأعلى أولاً)
                var picked = -1
                for (c in n - 1 downTo 0) if (hypot(p0.x - px[c], p0.y - py[c]) <= maxOf(pr[c], 0.05f) * w * 1.3f) { picked = c; break }
                if (picked < 0) return@awaitEachGesture
                held = picked
                fx = px[picked]; fy = py[picked]
                val offX = px[picked] - p0.x
                val offY = py[picked] - p0.y
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    c.consume()
                    fx = c.position.x + offX
                    fy = c.position.y + offY - h * 0.03f
                    if (!c.pressed) break
                }
                val coin = picked
                held = -1
                val lp = panCenter(false, w, h, ang)
                val rp = panCenter(true, w, h, ang)
                val rad = 0.17f * w
                val here = Offset(fx, fy)
                when {
                    answerRect(w, h).inflate(w * 0.03f).contains(here) -> {
                        when (bs.answer(coin)) {
                            AnswerResult.NotYet -> { boxShakeAt = timeMs; say("استعمل الوزنتين أولاً.") }
                            AnswerResult.Correct -> {
                                done = true; winAt = timeMs
                                ctx.haptic(Proximity.HIT)
                                scope.launch {
                                    delay(if (ctx.reduceMotion) 150L else 1700L)
                                    ctx.solved()
                                }
                            }
                            AnswerResult.Wrong -> {
                                wrongCoin = coin; wrongAt = timeMs
                                say("ليست هي! أُعيد الخلط وتغيّرت العملة الثقيلة.")
                                scope.launch {
                                    delay(900L)
                                    shown = null
                                    attempt++
                                    wrongCoin = -1
                                }
                            }
                        }
                        // تعود العملة لمكانها (إن لم تتغيّر المحاولة)
                        bs.remove(coin); version++; shown = null
                    }
                    hypot(here.x - lp.x, here.y - lp.y) < rad -> { bs.placeLeft(coin); version++; shown = null }
                    hypot(here.x - rp.x, here.y - rp.y) < rad -> { bs.placeRight(coin); version++; shown = null }
                    else -> { bs.remove(coin); version++; shown = null }
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        sizeW = w; sizeH = h
        val t = timeMs / 1000f
        val calm = ctx.reduceMotion
        @Suppress("UNUSED_VARIABLE") val v = version // يضمن إعادة الرسم عند تغيّر الكفّات

        // لوح داكن خفيف خلف الميزان يفصله عن السوق المزدحم
        drawRoundRect(Brush.verticalGradient(listOf(Color(0x66201030), Color(0x99201030))), Offset(w * 0.04f, h * 0.06f), Size(w * 0.92f, h * 0.60f), CornerRadius(w * 0.05f))
        drawRoundRect(Color(0x88FFD54F), Offset(w * 0.04f, h * 0.06f), Size(w * 0.92f, h * 0.60f), CornerRadius(w * 0.05f), style = Stroke(w * 0.004f))

        // عدّاد الوزنات
        for (i in 0 until spec.weighings) {
            val used = i >= bs.weighingsLeft
            val c = Offset(w * (0.5f + (i - (spec.weighings - 1) / 2f) * 0.13f), h * 0.095f)
            drawImage(coinImg, dstOffset = IntOffset((c.x - w * 0.04f).toInt(), (c.y - w * 0.04f).toInt()), dstSize = IntSize((w * 0.08f).toInt(), (w * 0.08f).toInt()), alpha = if (used) 0.25f else 1f, filterQuality = FilterQuality.Medium)
        }
        drawLabel(measurer, "الوزنات المتبقية", Offset(w * 0.5f, h * 0.15f), w * 0.04f, Color(0xFFFFE9A8))

        // العمود والقاعدة
        val pivot = Offset(w * 0.5f, h * PIVOT_Y)
        val baseY = h * 0.56f
        drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFB8860B), Color(0xFFFFE066), Color(0xFFB8860B)), pivot.x - w * 0.02f, pivot.x + w * 0.02f), Offset(pivot.x - w * 0.018f, pivot.y), Size(w * 0.036f, baseY - pivot.y), CornerRadius(w * 0.01f))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFE066), Color(0xFFB8860B)), baseY - w * 0.02f, baseY + w * 0.03f), Offset(pivot.x - w * 0.16f, baseY - w * 0.01f), Size(w * 0.32f, w * 0.045f), CornerRadius(w * 0.02f))

        // الذراع
        val a = ang * PI.toFloat() / 180f
        val le = Offset(pivot.x - BEAM_L * w * cos(a), pivot.y - BEAM_L * w * sin(a))
        val re = Offset(pivot.x + BEAM_L * w * cos(a), pivot.y + BEAM_L * w * sin(a))
        drawLine(Color(0xFF8A5F00), le, re, w * 0.026f, StrokeCap.Round)
        drawLine(Brush.horizontalGradient(listOf(Color(0xFFFFE066), Color(0xFFD4A017)), le.x, re.x), le, re, w * 0.018f, StrokeCap.Round)
        drawCircle(Color(0xFFFFD54F), w * 0.026f, pivot)
        drawCircle(Color(0xFF8A5F00), w * 0.026f, pivot, style = Stroke(w * 0.004f))
        // قفل صغير يظهر قبل الوزن (الذراع مثبّت حتى تضغط وزّن)
        if (shown == null && abs(ang) < 1f) drawLine(Color(0xFFB0BEC5), Offset(pivot.x, pivot.y + w * 0.02f), Offset(pivot.x, pivot.y + w * 0.06f), w * 0.007f, StrokeCap.Round)

        // الكفّتان وحبالهما
        for (right in listOf(false, true)) {
            val end = if (right) re else le
            val pc = panCenter(right, w, h, ang)
            val pw = w * 0.27f
            val rim = Offset(pc.x, pc.y - w * 0.002f)
            drawLine(Color(0xCCFFE9A8), end, Offset(pc.x - pw / 2f, rim.y), w * 0.004f)
            drawLine(Color(0xCCFFE9A8), end, Offset(pc.x + pw / 2f, rim.y), w * 0.004f)
            drawArc(Brush.verticalGradient(listOf(Color(0xFFFFE066), Color(0xFFB8860B)), pc.y, pc.y + w * 0.06f), 0f, 180f, true, Offset(pc.x - pw / 2f, pc.y - w * 0.05f), Size(pw, w * 0.11f))
            drawOval(Color(0xFFFFF3B0), Offset(pc.x - pw / 2f, pc.y - w * 0.012f), Size(pw, w * 0.024f))
            drawOval(Color(0xFF8A5F00), Offset(pc.x - pw / 2f, pc.y - w * 0.012f), Size(pw, w * 0.024f), style = Stroke(w * 0.003f))
        }

        // أماكن العملات الفارغة (آثار باهتة تساعد على تذكّر ما نُقل)
        for (c in 0 until n) {
            val hm = homeOf(c, w, h)
            drawCircle(Color(0x33FFFFFF), w * 0.058f, hm)
            drawCircle(Color(0x44FFFFFF), w * 0.058f, hm, style = Stroke(w * 0.003f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.012f, w * 0.01f))))
        }

        // الأزرار
        val wr = weighRect(w, h)
        val canW = bs.canWeigh()
        drawRoundRect(if (canW) Brush.verticalGradient(listOf(Color(0xFFFFE066), Color(0xFFE0A020)), wr.top, wr.bottom) else Brush.verticalGradient(listOf(Color(0xFF8D7B4A), Color(0xFF6A5A30)), wr.top, wr.bottom), wr.topLeft, wr.size, CornerRadius(w * 0.03f))
        drawRoundRect(Color(0xFF6A4A00), wr.topLeft, wr.size, CornerRadius(w * 0.03f), style = Stroke(w * 0.004f))
        drawLabel(measurer, "وزّن", wr.center, w * 0.05f, if (canW) Color(0xFF3A2400) else Color(0xFFCFC49A))
        val ar = answerRect(w, h)
        val boxShake = if (calm) 0f else sin((timeMs - boxShakeAt) / 30f) * w * 0.01f * maxOf(0f, 1f - (timeMs - boxShakeAt) / 500f)
        val nearBox = held >= 0 && answerRect(w, h).inflate(w * 0.03f).contains(Offset(fx, fy))
        drawRoundRect(if (nearBox) Color(0x55FFE066) else Color(0x33FFFFFF), Offset(ar.left + boxShake, ar.top), ar.size, CornerRadius(w * 0.03f))
        drawRoundRect(Color(0xCCFFE9A8), Offset(ar.left + boxShake, ar.top), ar.size, CornerRadius(w * 0.03f), style = Stroke(w * 0.005f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.02f, w * 0.014f))))
        drawLabel(measurer, "الأثقل؟", Offset(ar.center.x + boxShake, ar.center.y), w * 0.05f, Color.White)

        // العملات
        val winK = if (winAt >= 0) ((timeMs - winAt) / 1500f).coerceIn(0f, 1f) else 0f
        for (c in 0 until n) {
            val r = pr[c] * w * (if (held == c) 1.15f else 1f)
            val bob = if (calm || held == c || (c in bs.left || c in bs.right)) 0f else sin(t * 1.6f + c) * w * 0.003f
            val wr0 = timeMs - wrongAt
            val shake = if (c == wrongCoin && !calm) sin(wr0 / 28f) * w * 0.012f else 0f
            val cc = Offset(px[c] + shake, py[c] + bob)
            if (held == c) drawOval(Color(0x44000000), Offset(cc.x - r * 0.9f, cc.y + r * 0.9f), Size(r * 1.8f, r * 0.4f))
            if (!(held == c) && !(c in bs.left || c in bs.right)) drawOval(Color(0x33000000), Offset(cc.x - r * 0.85f, cc.y + r * 0.8f), Size(r * 1.7f, r * 0.3f))
            drawImage(coinImg, dstOffset = IntOffset((cc.x - r).toInt(), (cc.y - r).toInt()), dstSize = IntSize((r * 2).toInt(), (r * 2).toInt()), filterQuality = FilterQuality.Medium)
            if (c == wrongCoin) drawCircle(Color(0x66FF5252), r, cc)
            if (done && c == bs.heavy) {
                drawCircle(Color(0xFFFFF59D).copy(alpha = 0.5f * (1f - winK)), r * (1.2f + 1.8f * winK), cc)
                for (i in 0 until 12) {
                    val aa = i * 0.5236f + t
                    drawCircle(Color(0xFFFFD54F).copy(alpha = 1f - winK), w * 0.008f, Offset(cc.x + cos(aa) * r * (1.3f + 2.2f * winK), cc.y + sin(aa) * r * (1.3f + 2.2f * winK)))
                }
            }
        }

        // رسالة قصيرة تتلاشى
        val ma = ((timeMs - msgAt) / 1000f)
        if (msg.isNotEmpty() && ma < 2.6f) {
            val al = if (ma < 2.0f) 1f else 1f - (ma - 2.0f) / 0.6f
            drawLabel(measurer, msg, Offset(w * 0.5f, h * 0.595f), w * 0.04f, Color(0xFFFFF59D).copy(alpha = al))
        }
    }
}

private fun DrawScope.drawLabel(m: TextMeasurer, text: String, center: Offset, fontPx: Float, color: Color) {
    val st = TextStyle(fontSize = fontPx.toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = color, textDirection = TextDirection.Rtl)
    val laid = m.measure(text, st)
    drawText(laid, topLeft = Offset(center.x - laid.size.width / 2f, center.y - laid.size.height / 2f))
}
