package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import app.hadsa.domain.scene.DropResult
import app.hadsa.domain.scene.IdleHint
import app.hadsa.domain.scene.LightBoxLogic
import app.hadsa.domain.scene.LightBoxSpec
import app.hadsa.ui.theme.CairoFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * «الصندوق الخفيف»: صندوق كرتون عليه ملصق «ثقيل جداً». الكلمات بطاقات تُسحب.
 * ارمِ كلمة «ثقيل» في السلة فتنتفخ بالونات ويطير الصندوق. (ورمي «جداً» لا يخفّفه!)
 */
@Composable
fun LightBoxScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { LightBoxSpec.from(params) }
    val words = remember(spec) { listOf(spec.heavy, spec.very) }
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var lastAct by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var chip by remember(ctx.level.id) { mutableIntStateOf(-1) }
    var dx by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var dy by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var inBin by remember(ctx.level.id) { mutableStateOf(false) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var strainAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var wrongAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var binAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    val back = remember(ctx.level.id) { Animatable(0f) }
    val balloons = remember(ctx.level.id) { Animatable(0f) }
    val fly = remember(ctx.level.id) { Animatable(0f) }

    LaunchedEffect(ctx.level.id) { while (true) withFrameMillis { now -> timeMs = now } }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                lastAct = timeMs
                if (done) return@awaitEachGesture
                val n0 = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h) ?: return@awaitEachGesture
                val picked = LightBoxLogic.chipAt(n0.first, n0.second)
                if (picked < 0) {
                    if (LightBoxLogic.onBox(n0.first, n0.second)) strainAt = timeMs
                    return@awaitEachGesture
                }
                chip = picked
                dx = 0f; dy = 0f
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    c.consume()
                    TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h)?.let {
                        dx = (it.first - n0.first).toFloat(); dy = (it.second - n0.second).toFloat()
                    }
                    lastAct = timeMs
                    if (!c.pressed) break
                }
                val result = LightBoxLogic.dropAt(picked, dx.toDouble(), dy.toDouble())
                when (result) {
                    DropResult.Lifted -> {
                        done = true
                        inBin = true
                        binAt = timeMs
                        ctx.haptic(Proximity.HIT)
                        scope.launch {
                            balloons.animateTo(1f, tween(if (ctx.reduceMotion) 60 else 900))
                            fly.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 1700, easing = LinearEasing))
                            ctx.solved()
                        }
                    }
                    DropResult.WrongWord, DropResult.Back -> {
                        if (result == DropResult.WrongWord) { wrongAt = timeMs; binAt = timeMs }
                        val fx = dx; val fy = dy
                        scope.launch {
                            back.snapTo(1f)
                            back.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) {
                                dx = fx * value; dy = fy * value
                            }
                            chip = -1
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
        val fk = fly.value.toDouble()
        val lift = (LightBoxLogic.boxLift(fk) * h).toFloat()

        // سماء مع سحب بطيئة وأرض عشبية
        drawRect(Brush.verticalGradient(listOf(Color(0xFFA9DDF7), Color(0xFFE9F7FF))))
        for (i in 0 until 3) {
            val px = ((t * (0.012f + 0.006f * i) + i * 0.4f) % 1.4f) - 0.2f
            drawCloud(Offset(px * w, h * (0.12f + 0.09f * i)), w * (0.09f + 0.02f * i))
        }
        drawRect(Color(0xFF8BC34A), Offset(0f, h * 0.70f), Size(w, h * 0.30f))
        drawRect(Color(0xFF6FA83A), Offset(0f, h * 0.70f), Size(w, h * 0.012f))

        // السلة
        val bin = LightBoxLogic.BIN
        val bl = (bin.left * w).toFloat(); val bt = (bin.top * h).toFloat()
        val bw = ((bin.right - bin.left) * w).toFloat(); val bh = ((bin.bottom - bin.top) * h).toFloat()
        val binShake = if (calm) 0f else sin((timeMs - binAt) / 30f) * w * 0.008f * maxOf(0f, 1f - (timeMs - binAt) / 400f)
        drawBin(bl + binShake, bt, bw, bh, w, if (timeMs - binAt < 350) 1f else 0f)

        // الصندوق (يتأرجح حين يُحاول رفعه، ويرتجف إن رُميت «جداً»)
        val bx = LightBoxLogic.BOX
        val boxL = (bx.left * w).toFloat(); val boxT = (bx.top * h).toFloat() + lift
        val boxW = ((bx.right - bx.left) * w).toFloat(); val boxH = ((bx.bottom - bx.top) * h).toFloat()
        val strain = if (calm) 0f else sin((timeMs - strainAt) / 26f) * w * 0.006f * maxOf(0f, 1f - (timeMs - strainAt) / 600f)
        val sag = if (calm) 0f else maxOf(0f, 1f - (timeMs - wrongAt) / 500f) * h * 0.012f
        val sway = if (fk > 0) sin(t * 3f) * w * 0.015f * fk.toFloat() else 0f
        val ox = strain + sway
        val bobScale = 1f

        // ظلّ على العشب يصغر مع الارتفاع
        val shadowK = (1f + lift / h * 1.2f).coerceIn(0.1f, 1f)
        drawOval(Color(0x33000000), Offset(boxL + boxW * (1f - shadowK) / 2f, h * 0.685f), Size(boxW * shadowK, h * 0.03f))

        // بالونات تنتفخ وتشدّ الصندوق
        if (balloons.value > 0f) {
            val k = balloons.value
            val colors = listOf(Color(0xFFEF5350), Color(0xFFFFCA28), Color(0xFF42A5F5), Color(0xFF66BB6A))
            for (i in 0 until 4) {
                val sx = boxL + boxW * (0.15f + 0.23f * i) + ox
                val sy = boxT
                val a = sin(t * 2f + i) * 0.06f
                val len = h * (0.20f + 0.03f * (i % 2)) * k
                val tip = Offset(sx + (i - 1.5f) * w * 0.02f + len * a, sy - len)
                drawLine(Color(0xAA444444), Offset(sx, sy), tip, w * 0.003f)
                val rr = w * 0.055f * k
                drawOval(colors[i], Offset(tip.x - rr, tip.y - rr * 1.25f), Size(rr * 2f, rr * 2.5f))
                drawOval(Color.White.copy(alpha = 0.45f), Offset(tip.x - rr * 0.55f, tip.y - rr * 0.95f), Size(rr * 0.5f, rr * 0.8f))
            }
        }

        drawBox(boxL + ox, boxT + sag, boxW, boxH - sag, w)

        // الملصق وبطاقاته: «ثقيل» تغادر إلى السلة عند الحل
        val hint = if (calm || done || chip >= 0) 0f else IdleHint.strength(timeMs, lastAct, 8000L)
        for (i in 0 until 2) {
            if (i == 0 && inBin) continue
            val r = LightBoxLogic.CHIPS[i]
            val dragging = chip == i
            val offX = if (dragging) dx else 0f
            val offY = if (dragging) dy else 0f
            val wiggle = if (i == 0 && hint > 0f) sin(t * 12f) * w * 0.006f * hint else 0f
            val cl = (r.left * w).toFloat() + offX * w + ox + wiggle
            val ct = (r.top * h).toFloat() + offY * h + lift + (if (dragging) -h * 0.01f else 0f)
            drawChip(measurer, words[i], cl, ct, ((r.right - r.left) * w).toFloat(), ((r.bottom - r.top) * h).toFloat(), w, dragging)
        }
        // الكلمة الساقطة في السلة: تقفز لداخلها وتتلاشى
        if (inBin) {
            val k = ((timeMs - binAt) / 500f).coerceIn(0f, 1f)
            val c0 = LightBoxLogic.CHIPS[0]
            val sx = (c0.cx + dx).toFloat() * w; val sy = (c0.cy + dy).toFloat() * h
            val ex = bin.cx.toFloat() * w; val ey = bin.cy.toFloat() * h
            val px = sx + (ex - sx) * k
            val py = sy + (ey - sy) * k - sin(k * PI.toFloat()) * h * 0.05f
            if (k < 1f) {
                val cw = ((c0.right - c0.left) * w).toFloat() * (1f - 0.5f * k)
                val chh = ((c0.bottom - c0.top) * h).toFloat() * (1f - 0.5f * k)
                drawChip(measurer, words[0], px - cw / 2f, py - chh / 2f, cw, chh, w, true)
            }
        }
    }
}

private fun DrawScope.drawCloud(c: Offset, r: Float) {
    drawCircle(Color.White, r * 0.55f, Offset(c.x - r * 0.7f, c.y))
    drawCircle(Color.White, r * 0.7f, Offset(c.x, c.y - r * 0.2f))
    drawCircle(Color.White, r * 0.55f, Offset(c.x + r * 0.7f, c.y))
    drawRect(Color.White, Offset(c.x - r * 0.7f, c.y), Size(r * 1.4f, r * 0.4f))
}

private fun DrawScope.drawBin(l: Float, t: Float, bw: Float, bh: Float, w: Float, open: Float) {
    drawRoundRect(Color(0xFF4F6D7A), Offset(l + bw * 0.08f, t + bh * 0.15f), Size(bw * 0.84f, bh * 0.85f), CornerRadius(w * 0.012f))
    for (i in 1..3) drawRect(Color(0x33000000), Offset(l + bw * (0.08f + 0.21f * i), t + bh * 0.22f), Size(w * 0.006f, bh * 0.7f))
    // الغطاء ينفتح قليلاً عند الرمي
    drawRoundRect(Color(0xFF3B5360), Offset(l, t + bh * 0.04f - open * bh * 0.10f), Size(bw, bh * 0.14f), CornerRadius(w * 0.01f))
    drawRoundRect(Color(0xFF2F434E), Offset(l + bw * 0.36f, t - open * bh * 0.10f), Size(bw * 0.28f, bh * 0.07f), CornerRadius(w * 0.008f))
}

private fun DrawScope.drawBox(l: Float, t: Float, bw: Float, bh: Float, w: Float) {
    drawRoundRect(Color(0x22000000), Offset(l + w * 0.01f, t + w * 0.012f), Size(bw, bh), CornerRadius(w * 0.01f))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD9A864), Color(0xFFC08B45)), t, t + bh), Offset(l, t), Size(bw, bh), CornerRadius(w * 0.01f))
    drawRoundRect(Color(0xFF9B6A2E), Offset(l, t), Size(bw, bh), CornerRadius(w * 0.01f), style = Stroke(w * 0.006f))
    // شريط لاصق
    drawRect(Color(0xCCE8D7B0), Offset(l + bw * 0.45f, t), Size(bw * 0.10f, bh))
    // سهمان «هذا الجانب لأعلى» وكلمة هشّ مرسومة بخطوط
    drawLine(Color(0x55000000), Offset(l + bw * 0.08f, t + bh * 0.80f), Offset(l + bw * 0.08f, t + bh * 0.55f), w * 0.008f)
    drawLine(Color(0x55000000), Offset(l + bw * 0.08f, t + bh * 0.55f), Offset(l + bw * 0.05f, t + bh * 0.62f), w * 0.008f)
    drawLine(Color(0x55000000), Offset(l + bw * 0.08f, t + bh * 0.55f), Offset(l + bw * 0.11f, t + bh * 0.62f), w * 0.008f)
}

private fun DrawScope.drawChip(m: TextMeasurer, text: String, l: Float, t: Float, cw: Float, ch: Float, w: Float, lifted: Boolean) {
    if (lifted) drawRoundRect(Color(0x33000000), Offset(l + w * 0.008f, t + w * 0.014f), Size(cw, ch), CornerRadius(w * 0.012f))
    drawRoundRect(Color(0xFFFFF8E1), Offset(l, t), Size(cw, ch), CornerRadius(w * 0.012f))
    drawRoundRect(Color(0xFFB71C1C), Offset(l, t), Size(cw, ch), CornerRadius(w * 0.012f), style = Stroke(w * 0.005f))
    val style = TextStyle(fontSize = (ch * 0.62f).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color(0xFFB71C1C), textDirection = TextDirection.Rtl)
    val laid = m.measure(text, style)
    drawText(laid, topLeft = Offset(l + (cw - laid.size.width) / 2f, t + (ch - laid.size.height) / 2f))
}
