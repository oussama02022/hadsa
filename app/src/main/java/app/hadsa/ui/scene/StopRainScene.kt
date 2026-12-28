package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.IdleHint
import app.hadsa.domain.scene.StopRainLogic
import app.hadsa.ui.theme.CairoFamily
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import app.hadsa.domain.scene.StopRainSpec
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «أوقف المطر»: الجملة التي في الشاشة جزء من العالم. كلمة «المطر» تُسحَب بعيداً فيتوقف المطر.
 * لمس السحابة يزيد المطر (تضليل). الرسم كله بالكود بأسلوب مسطّح موحّد.
 */
@Composable
fun StopRainScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { StopRainSpec.from(params) }
    val aspect = ctx.level.aspect
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    var offX by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var offY by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var taps by remember(ctx.level.id) { mutableIntStateOf(0) }
    var tapAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var lastAct by remember(ctx.level.id) { mutableLongStateOf(0L) }
    val calm = remember(ctx.level.id) { Animatable(0f) }
    val box = remember(ctx.level.id) { FloatArray(4) } // يسار، أعلى، يمين، أسفل (بكسل) للكلمة المسحوبة

    LaunchedEffect(ctx.level.id, ctx.reduceMotion) {
        if (ctx.reduceMotion) return@LaunchedEffect
        while (true) withFrameMillis { timeMs = it }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                lastAct = timeMs
                if (done) return@awaitEachGesture
                val p = down.position
                val onWord = p.x in box[0]..box[2] && p.y in box[1]..box[3]
                if (!onWord) {
                    if (p.y < h * 0.3f && taps < 99) {
                        taps += 1
                        tapAt = timeMs
                        ctx.haptic(Proximity.FAR)
                    }
                    return@awaitEachGesture
                }
                val sx = offX
                val sy = offY
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    if (!c.pressed) break
                    c.consume()
                    offX = sx + (c.position.x - down.position.x) / w
                    offY = sy + (c.position.y - down.position.y) / h
                    val pr = StopRainLogic.progress(offX.toDouble(), offY.toDouble(), spec, aspect)
                    ctx.reportNearness(StopRainLogic.nearness(pr))
                    if (StopRainLogic.released(offX.toDouble(), offY.toDouble(), spec, aspect)) {
                        done = true
                        scope.launch {
                            ctx.haptic(Proximity.HIT)
                            calm.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 1100))
                            ctx.solved()
                        }
                        return@awaitEachGesture
                    }
                }
                val fx = offX
                val fy = offY
                scope.launch {
                    animate(1f, 0f, animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) { v, _ ->
                        offX = fx * v
                        offY = fy * v
                    }
                    ctx.reportNearness(0f)
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000f
        val k = calm.value
        val progress = StopRainLogic.progress(offX.toDouble(), offY.toDouble(), spec, aspect).toFloat()
        val rain = StopRainLogic.rainLevel(progress.toDouble(), taps, spec).toFloat() * (1f - k)
        val clear = maxOf(k, progress * 0.6f)

        // سماء: عاصفة ← صافية
        drawRect(
            Brush.verticalGradient(
                listOf(lerp(Color(0xFF3F4A5C), Color(0xFF6EC6FF), clear), lerp(Color(0xFF8A96A8), Color(0xFFE3F5FF), clear)),
            ),
        )
        // شمس تظهر عند الصفاء
        if (clear > 0.05f) {
            val sc = Offset(w * 0.82f, h * 0.13f)
            drawCircle(Brush.radialGradient(listOf(Color(0x66FFE066), Color.Transparent), sc, w * 0.3f), w * 0.3f, sc)
            drawCircle(Color(0xFFFFD43B).copy(alpha = clear), w * 0.075f, sc)
        }
        // سحب
        val cloudCol = lerp(Color(0xFF39414F), Color(0xFFFFFFFF), clear)
        val wob = if (ctx.reduceMotion) 0f else (sin((timeMs - tapAt) / 45.0) * 6.0 * maxOf(0.0, 1.0 - (timeMs - tapAt) / 500.0)).toFloat()
        for ((cx, cy, r) in listOf(Triple(0.25f, 0.10f, 0.11f), Triple(0.48f, 0.08f, 0.14f), Triple(0.72f, 0.11f, 0.11f), Triple(0.38f, 0.13f, 0.10f), Triple(0.60f, 0.14f, 0.10f))) {
            drawCircle(cloudCol, w * r, Offset(w * cx + wob, h * cy))
        }
        // أرض وبيت وشجرة
        val groundY = h * 0.80f
        drawRect(lerp(Color(0xFF4F6F52), Color(0xFF7BC96F), clear), Offset(0f, groundY), Size(w, h - groundY))
        val hx = w * 0.10f; val hw = w * 0.30f; val hy = groundY - w * 0.20f
        drawRoundRect(Color(0xFFE8C39E), Offset(hx, hy), Size(hw, w * 0.20f), CornerRadius(w * 0.01f))
        drawPath(androidx.compose.ui.graphics.Path().apply {
            moveTo(hx - w * 0.02f, hy); lineTo(hx + hw / 2f, hy - w * 0.13f); lineTo(hx + hw + w * 0.02f, hy); close()
        }, Color(0xFFB5523B))
        drawRoundRect(Color(0xFF6B4226), Offset(hx + hw * 0.58f, hy + w * 0.07f), Size(hw * 0.26f, w * 0.13f), CornerRadius(w * 0.01f))
        drawRoundRect(lerp(Color(0xFF2B3550), Color(0xFFFFF2B0), 0.5f + 0.5f * clear), Offset(hx + hw * 0.12f, hy + w * 0.05f), Size(hw * 0.28f, w * 0.09f), CornerRadius(w * 0.008f))
        val tx = w * 0.84f
        drawRect(Color(0xFF6B4226), Offset(tx - w * 0.015f, groundY - w * 0.12f), Size(w * 0.03f, w * 0.12f))
        drawCircle(lerp(Color(0xFF3E5F3F), Color(0xFF4CAF50), clear), w * 0.10f, Offset(tx, groundY - w * 0.17f))
        // مطر
        val n = (70 * rain.coerceAtMost(2f)).toInt()
        val dropColor = Color(0xFFBFD8F0).copy(alpha = 0.85f)
        for (i in 0 until n) {
            val fx = ((i * 0.6180339f) % 1f)
            val speed = 0.9f + (i % 5) * 0.12f
            val fy = ((t * speed + i * 0.37f) % 1f)
            val x = fx * w + fy * w * 0.06f
            val y = fy * groundY
            drawLine(dropColor, Offset(x, y), Offset(x - w * 0.012f, y + h * 0.035f), strokeWidth = w * 0.006f, cap = StrokeCap.Round)
            // رذاذ عند ارتطام القطرة بالأرض
            if (fy > 0.93f) {
                val sp = (fy - 0.93f) / 0.07f
                drawCircle(dropColor.copy(alpha = 0.7f * (1f - sp)), w * (0.004f + 0.014f * sp), Offset(x, groundY + h * 0.012f), style = Stroke(w * 0.003f))
            }
        }
        // الجملة: «أوقف» ثابتة، و«المطر» قطعة قابلة للسحب
        val fontPx = w * 0.115f
        val style = TextStyle(fontSize = fontPx.toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color.White)
        val shadow = style.copy(color = Color(0x99000000))
        val stop = measurer.measure("أوقف", style)
        val word = measurer.measure("المطر", style)
        val y0 = h * 0.45f
        val bob = if (ctx.reduceMotion) 0f else (sin(t * 2.2f) * h * 0.004f)
        val stopTL = Offset(w * 0.64f - stop.size.width / 2f, y0 - stop.size.height / 2f)
        drawText(measurer, "أوقف", stopTL + Offset(3f, 4f), shadow)
        drawText(measurer, "أوقف", stopTL, style)
        val padX = w * 0.035f
        val padY = h * 0.012f
        val hint = if (ctx.reduceMotion || done) 0f else IdleHint.strength(timeMs, lastAct, 9000L)
        val wc = Offset(w * 0.33f + offX * w, y0 + offY * h + bob)
        val wl = wc.x - word.size.width / 2f - padX
        val wt = wc.y - word.size.height / 2f - padY
        val ww = word.size.width + padX * 2
        val wh = word.size.height + padY * 2
        box[0] = wl; box[1] = wt; box[2] = wl + ww; box[3] = wt + wh
        val fade = 1f - 0.6f * k
        // تلميح لطيف بعد خمول: القطعة تهتزّ وتتوهج حتى يلاحظ اللاعب أنها تُلمس
        rotate(hint * 3f * sin(t * 14f), wc) {
            if (hint > 0f) drawRoundRect(Color(0xFFFFE066).copy(alpha = 0.55f * hint), Offset(wl - w * 0.015f, wt - w * 0.015f), Size(ww + w * 0.03f, wh + w * 0.03f), CornerRadius(w * 0.04f))
            drawRoundRect(Color(0x55000000).copy(alpha = 0.33f * fade), Offset(wl + 3f, wt + 6f), Size(ww, wh), CornerRadius(w * 0.03f))
            drawRoundRect(Color(0xFFE76F51).copy(alpha = fade), Offset(wl, wt), Size(ww, wh), CornerRadius(w * 0.03f))
            drawText(measurer, "المطر", Offset(wc.x - word.size.width / 2f, wc.y - word.size.height / 2f), style.copy(color = Color.White.copy(alpha = fade)))
        }
        // برق عند الإكثار من لمس السحابة
        val sinceTap = timeMs - tapAt
        if (taps >= 3 && sinceTap in 0L..140L && !ctx.reduceMotion) drawRect(Color.White.copy(alpha = 0.45f * (1f - sinceTap / 140f)))
    }
}
