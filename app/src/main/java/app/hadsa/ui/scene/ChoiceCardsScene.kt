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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.ChoiceCardsLogic
import app.hadsa.domain.scene.ChoiceResult
import app.hadsa.domain.scene.ChoiceSpec
import app.hadsa.ui.theme.CairoFamily
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Confetti = listOf(Color(0xFFE76F51), Color(0xFFFFD166), Color(0xFF06D6A0), Color(0xFF4CC9F0), Color(0xFFB5179E), Color(0xFFFF9F1C))

/**
 * «بطاقات الذكاء»: سؤال بخدعة وبطاقات يختار اللاعب منها. الاختيار الخاطئ لا يُسمّى خطأً: تهتز البطاقة
 * وتعلّق الشخصية بجملة ساخرة تُكتب حرفاً حرفاً، وبعد كل خطأين تُخلَط أماكن البطاقات. الفوز: توهّج وقصاصات.
 * الرسم كله بالكود، والبيانات (النصوص والأيقونات) من JSON.
 */
@Composable
fun ChoiceCardsScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { ChoiceSpec.from(params) }
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    var slots by remember(ctx.level.id) { mutableStateOf(IntArray(spec.n) { it }) } // خانة ← خيار
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var wrongCount by remember(ctx.level.id) { mutableIntStateOf(0) }
    var wrongAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var wrongOpt by remember(ctx.level.id) { mutableIntStateOf(-1) }
    var tried by remember(ctx.level.id) { mutableStateOf(emptySet<Int>()) }
    var bubble by remember(ctx.level.id) { mutableStateOf(spec.idle) }
    var bubbleAt by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var pressed by remember(ctx.level.id) { mutableIntStateOf(-1) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var winAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    val pop = remember(ctx.level.id) { Animatable(1f) }

    LaunchedEffect(ctx.level.id) {
        var first = true
        while (true) withFrameMillis { now -> if (first) { first = false; bubbleAt = now }; timeMs = now }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                if (done) return@awaitEachGesture
                val n0 = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h) ?: return@awaitEachGesture
                val slot = ChoiceCardsLogic.slotAt(n0.first, n0.second, spec.n)
                if (slot < 0 || ChoiceCardsLogic.locked(timeMs - wrongAt)) return@awaitEachGesture
                pressed = slot
                var last = n0
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    c.consume()
                    TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h)?.let { last = it }
                    if (!c.pressed) break
                }
                pressed = -1
                if (ChoiceCardsLogic.slotAt(last.first, last.second, spec.n) != slot) return@awaitEachGesture
                val option = slots[slot]
                when (val r = ChoiceCardsLogic.choose(option, spec)) {
                    ChoiceResult.Correct -> {
                        done = true
                        winAt = timeMs
                        bubble = spec.win.ifBlank { "أحسنت!" }
                        bubbleAt = timeMs
                        ctx.haptic(Proximity.HIT)
                        scope.launch {
                            pop.snapTo(0.85f)
                            pop.animateTo(1f, tween(if (ctx.reduceMotion) 60 else 420))
                            delay(if (ctx.reduceMotion) 300 else 1500)
                            ctx.solved()
                        }
                    }
                    is ChoiceResult.Wrong -> {
                        wrongOpt = option
                        wrongAt = timeMs
                        tried = tried + option
                        wrongCount += 1
                        bubble = r.reaction
                        bubbleAt = timeMs
                        if (ChoiceCardsLogic.shouldReshuffle(wrongCount)) slots = ChoiceCardsLogic.shuffled(spec.n, wrongCount * 7 + option)
                        scope.launch {
                            pop.snapTo(0.8f)
                            pop.animateTo(1f, tween(if (ctx.reduceMotion) 60 else 260))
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
        val winK = if (done) (((timeMs - winAt) / 900f).coerceIn(0f, 1f)) else 0f

        // خلفية: تدرّج دافئ يتحوّل أفتح عند الفوز + فقاعات ضوء تطفو ببطء
        drawRect(Brush.verticalGradient(listOf(lerp(Color(0xFFFFD6A5), Color(0xFFFFF1B8), winK), lerp(Color(0xFFFFB5A7), Color(0xFFCDEAC0), winK))))
        if (!calm) for (i in 0 until 10) {
            val x = ((i * 0.618f + t * 0.012f * (1 + i % 3)) % 1f) * w
            val y = h * (0.08f + (i * 0.37f) % 0.86f) + sin(t * 0.6f + i) * h * 0.02f
            drawCircle(Color.White.copy(alpha = 0.16f), w * (0.025f + 0.018f * (i % 3)), Offset(x, y))
        }

        // فقاعة كلام الشخصية (تُكتب حرفاً حرفاً)
        val shown = if (calm) bubble else bubble.take(ChoiceCardsLogic.typed(bubble, timeMs - bubbleAt))
        val bs = TextStyle(fontSize = (w * 0.056f).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Bold, color = Color(0xFF2B2D42), textAlign = TextAlign.Center)
        val full = measurer.measure(bubble, bs, constraints = Constraints(maxWidth = (w * 0.78f).toInt()))
        val bw = w * 0.86f
        val bh = (full.size.height + w * 0.07f).coerceAtLeast(w * 0.16f)
        val bTop = h * 0.045f
        scale(pop.value, pop.value, Offset(w / 2f, bTop + bh / 2f)) {
            drawRoundRect(Color(0x33000000), Offset(w * 0.07f + 3f, bTop + 7f), Size(bw, bh), CornerRadius(w * 0.05f))
            drawRoundRect(Color(0xFFFFFFFF), Offset(w * 0.07f, bTop), Size(bw, bh), CornerRadius(w * 0.05f))
            drawRoundRect(Color(0xFF2B2D42), Offset(w * 0.07f, bTop), Size(bw, bh), CornerRadius(w * 0.05f), style = Stroke(w * 0.006f))
            if (shown.isNotEmpty()) {
                val lay = measurer.measure(shown, bs, constraints = Constraints(maxWidth = (w * 0.78f).toInt()))
                drawText(lay, topLeft = Offset(w / 2f - lay.size.width / 2f, bTop + (bh - full.size.height) / 2f))
            }
        }

        // البطاقات
        val correctSlot = slots.indexOf(spec.correct)
        for (slot in 0 until spec.n) {
            val opt = slots[slot]
            val r = ChoiceCardsLogic.slotRect(slot, spec.n)
            val cw = ((r.right - r.left) * w).toFloat()
            val ch = ((r.bottom - r.top) * h).toFloat()
            val cx = (r.cx * w).toFloat()
            val bob = if (calm) 0f else sin(t * 1.7f + slot * 1.3f) * h * 0.004f
            val sinceWrong = (timeMs - wrongAt).toFloat()
            val shake = if (!calm && opt == wrongOpt && sinceWrong in 0f..600f) (sin(sinceWrong / 36f) * exp(-sinceWrong / 230f) * w * 0.025f) else 0f
            val isWin = done && slot == correctSlot
            val press = if (pressed == slot) 0.94f else 1f
            val s = press * (if (isWin) 1f + 0.07f * winK + (if (calm) 0f else 0.012f * sin(t * 6f)) else 1f)
            val cy = (r.cy * h).toFloat() + bob
            val dim = if (done && !isWin) 0.4f else 1f
            val used = opt in tried && !isWin
            scale(s, s, Offset(cx + shake, cy)) {
                val tl = Offset(cx - cw / 2f + shake, cy - ch / 2f)
                if (isWin) drawRoundRect(Color(0xFFFFE066).copy(alpha = 0.55f + (if (calm) 0f else 0.25f * sin(t * 7f))), Offset(tl.x - w * 0.02f, tl.y - w * 0.02f), Size(cw + w * 0.04f, ch + w * 0.04f), CornerRadius(w * 0.06f))
                drawRoundRect(Color(0x44000000).copy(alpha = 0.26f * dim), Offset(tl.x + 2f, tl.y + 9f), Size(cw, ch), CornerRadius(w * 0.05f))
                drawRoundRect(lerp(Color(0xFFFFFBF2), Color(0xFFE9E4DA), if (used) 1f else 0f).copy(alpha = dim), tl, Size(cw, ch), CornerRadius(w * 0.05f))
                drawRoundRect((if (isWin) Color(0xFF06D6A0) else Color(0xFFE0C9A6)).copy(alpha = dim), tl, Size(cw, ch), CornerRadius(w * 0.05f), style = Stroke(w * 0.007f))
                val iconSize = minOf(cw, ch) * 0.42f
                val wig = if (isWin && !calm) sin(t * 9f) * 6f else 0f
                drawChoiceIcon(spec.icons[opt], Offset(cx + shake, cy - ch * 0.12f), iconSize, measurer, wig)
                val ls = TextStyle(fontSize = (w * 0.062f).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color(0xFF2B2D42).copy(alpha = if (used) 0.5f else 1f), textAlign = TextAlign.Center)
                val lay = measurer.measure(spec.labels[opt], ls, constraints = Constraints(maxWidth = (cw * 0.9f).toInt()))
                drawText(lay, topLeft = Offset(cx + shake - lay.size.width / 2f, cy + ch * 0.26f - lay.size.height / 2f))
            }
        }

        // قصاصات الاحتفال
        if (done && !calm) {
            val u = ((timeMs - winAt) / 1400f).coerceIn(0f, 1f)
            val rr = ChoiceCardsLogic.slotRect(correctSlot.coerceAtLeast(0), spec.n)
            val o = Offset((rr.cx * w).toFloat(), (rr.cy * h).toFloat())
            for (k in 0 until 56) {
                val ang = k * 2.399f
                val sp = (0.18f + 0.5f * ((k * 0.37f) % 1f)) * w
                val px = o.x + cos(ang) * sp * u
                val py = o.y + sin(ang) * sp * u - h * 0.06f * (1f - u) + h * 0.5f * u * u
                rotate(k * 40f + u * 360f, Offset(px, py)) {
                    drawRect(Confetti[k % Confetti.size].copy(alpha = (1f - u * u).coerceIn(0f, 1f)), Offset(px - w * 0.008f, py - w * 0.014f), Size(w * 0.016f, w * 0.028f))
                }
            }
        }
        // وميض أبيض خفيف عند أول لحظة للفوز
        if (done && !calm && timeMs - winAt in 0L..160L) drawRect(Color.White.copy(alpha = 0.35f * (1f - (timeMs - winAt) / 160f)))
    }
}
