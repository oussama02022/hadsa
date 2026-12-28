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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.FlipDigitsLogic
import app.hadsa.domain.scene.FlipDigitsSpec
import app.hadsa.domain.scene.IdleHint
import app.hadsa.ui.theme.CairoFamily
import androidx.compose.ui.graphics.Path
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «٦ أكبر من ٩»: لوحة عليها «6 < 9». أدرها بإصبعك حول مركزها نصف دورة ثم أفلِتها فتصير «6 > 9».
 * اللوحة تهتزّ اهتزازاً خفيفاً وهي ساكنة لتوحي بأنها تُدار.
 */
@Composable
fun FlipDigitsScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { FlipDigitsSpec.from(params) }
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    var angle by remember(ctx.level.id) { mutableFloatStateOf(0f) }
    var held by remember(ctx.level.id) { mutableStateOf(false) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var lastAct by remember(ctx.level.id) { mutableLongStateOf(0L) }
    val glow = remember(ctx.level.id) { Animatable(0f) }

    LaunchedEffect(ctx.level.id, ctx.reduceMotion) {
        if (ctx.reduceMotion) return@LaunchedEffect
        while (!done) withFrameMillis { timeMs = it }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            val cx = w * 0.5f
            val cy = h * 0.46f
            val reach = w * 0.45f
            awaitEachGesture {
                val down = awaitFirstDown()
                lastAct = timeMs
                if (done) return@awaitEachGesture
                if (hypot(down.position.x - cx, down.position.y - cy) > reach) return@awaitEachGesture
                held = true
                var prev = FlipDigitsLogic.angleOf(down.position.x.toDouble(), down.position.y.toDouble(), cx.toDouble(), cy.toDouble())
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    if (!c.pressed) break
                    c.consume()
                    val cur = FlipDigitsLogic.angleOf(c.position.x.toDouble(), c.position.y.toDouble(), cx.toDouble(), cy.toDouble())
                    angle += FlipDigitsLogic.delta(prev, cur).toFloat()
                    prev = cur
                    ctx.reportNearness(FlipDigitsLogic.nearness(FlipDigitsLogic.normalizeDeg(angle.toDouble())))
                }
                held = false
                val norm = FlipDigitsLogic.normalizeDeg(angle.toDouble())
                val from = angle
                if (FlipDigitsLogic.isFlipped(norm, spec)) {
                    done = true
                    val target = from + FlipDigitsLogic.delta(norm, 180.0).toFloat()
                    scope.launch {
                        animate(from, target, animationSpec = tween(if (ctx.reduceMotion) 60 else 260)) { v, _ -> angle = v }
                        ctx.haptic(Proximity.HIT)
                        glow.animateTo(1f, tween(if (ctx.reduceMotion) 60 else 500))
                        ctx.solved()
                    }
                } else {
                    val back = round(from / 360f) * 360f
                    scope.launch {
                        animate(from, back, animationSpec = spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow)) { v, _ -> angle = v }
                        angle = 0f
                        ctx.reportNearness(0f)
                    }
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFFFFF4D6), Color(0xFFFFD9A0))))
        // خطوط مكتب خفيفة
        for (i in 0 until 8) drawRect(Color(0x11000000), Offset(0f, h * (0.08f + i * 0.12f)), Size(w, 2f))
        val cx = w * 0.5f
        val cy = h * 0.46f
        val bw = w * 0.78f
        val bh = w * 0.42f
        val idle = if (ctx.reduceMotion || held || done) 0f else (sin(timeMs / 420.0) * 2.2).toFloat()
        // ظل اللوحة
        drawRoundRect(Color(0x33000000), Offset(cx - bw / 2f + 6f, cy - bh / 2f + 12f), Size(bw, bh), CornerRadius(w * 0.05f))
        rotate(angle + idle, Offset(cx, cy)) {
            drawRoundRect(Color(0xFFFFFFFF), Offset(cx - bw / 2f, cy - bh / 2f), Size(bw, bh), CornerRadius(w * 0.05f))
            drawRoundRect(Color(0xFF264653), Offset(cx - bw / 2f, cy - bh / 2f), Size(bw, bh), CornerRadius(w * 0.05f), style = Stroke(w * 0.012f))
            val style = TextStyle(
                fontSize = (w * 0.22f).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black,
                color = Color(0xFF264653), textDirection = TextDirection.Ltr,
            )
            val laid = measurer.measure(spec.expr.toCharArray().joinToString(" "), style)
            drawText(measurer, spec.expr.toCharArray().joinToString(" "), Offset(cx - laid.size.width / 2f, cy - laid.size.height / 2f), style)
        }
        // تلميح بعد خمول: سهم دائري حول اللوحة يوحي بأنها تُدار
        val hint = if (ctx.reduceMotion || done || held) 0f else IdleHint.strength(timeMs, lastAct, 7000L)
        if (hint > 0f) {
            val r = bw * 0.62f
            val start = -150f
            val sweep = 140f
            val rect = androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r)
            drawArc(Color(0xFFE76F51).copy(alpha = 0.85f * hint), start, sweep, false, rect.topLeft, rect.size, style = Stroke(w * 0.012f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            val endA = Math.toRadians((start + sweep).toDouble())
            val tip = Offset(cx + r * cos(endA).toFloat(), cy + r * sin(endA).toFloat())
            val dir = Offset(-sin(endA).toFloat(), cos(endA).toFloat())
            val nrm = Offset(cos(endA).toFloat(), sin(endA).toFloat())
            val a = w * 0.035f
            drawPath(Path().apply {
                moveTo(tip.x + dir.x * a, tip.y + dir.y * a)
                lineTo(tip.x + nrm.x * a * 0.7f, tip.y + nrm.y * a * 0.7f)
                lineTo(tip.x - nrm.x * a * 0.7f, tip.y - nrm.y * a * 0.7f); close()
            }, Color(0xFFE76F51).copy(alpha = 0.85f * hint))
        }
        if (glow.value > 0f) drawCircle(Color(0x66FFD43B).copy(alpha = 0.5f * (1f - glow.value) + 0.2f), w * 0.6f * glow.value, Offset(cx, cy))
    }
}
