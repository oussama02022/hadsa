package app.hadsa.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private val BrainFill = Color(0xFFF48FA0)
private val BrainEdge = Color(0xFF9C3B52)
private val BrainFold = Color(0xFFD9607A)
private val MarkYellow = Color(0xFFFFD43B)

// (x, y) مركز كل علامة تعجب حول الدماغ، وكل علامة استفهام.
private val Exclaims = listOf(0.10f to 0.34f, 0.90f to 0.36f, 0.05f to 0.66f, 0.95f to 0.64f)
private val Questions = listOf(0.22f to 0.10f, 0.80f to 0.08f)

/**
 * شخصية الدماغ المفكّر مرسومة بالكود: نظارة وعينان تتحركان، لمبة فكرة تتوهج، علامات تعجب تقفز
 * وتتلاشى حوله وعلامات استفهام تطفو. كل شيء متحرك دورته 3 ثوانٍ فيتكرر بسلاسة.
 */
@Composable
fun HadsaMascot(modifier: Modifier = Modifier, size: Dp = 240.dp) {
    val clock = rememberInfiniteTransition(label = "mascot")
    val t by clock.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    val measurer = rememberTextMeasurer()
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val tau = 2f * PI.toFloat()
        val bob = sin(t * tau) * 0.012f
        fun p(x: Float, y: Float) = Offset(x * w, (y + bob) * w)

        drawBulb(t, ::p)
        drawBrain(::p)
        drawFace(t, ::p)

        val markStyle = TextStyle(fontSize = (w * 0.15f).toSp(), fontWeight = FontWeight.Black, color = MarkYellow)
        val shadow = markStyle.copy(color = Color(0xFF3A1F00))
        Exclaims.forEachIndexed { i, (x, y) ->
            val phase = (t * 2f + i * 0.27f) % 1f // دورتان لكل 3 ثوانٍ
            val pop = sin(phase * PI.toFloat())
            val scale = 0.6f + 0.5f * pop
            val s = markStyle.copy(fontSize = markStyle.fontSize * scale, color = MarkYellow.copy(alpha = pop.coerceIn(0f, 1f)))
            val sh = shadow.copy(fontSize = s.fontSize, color = Color(0xFF3A1F00).copy(alpha = pop.coerceIn(0f, 1f)))
            val m = measurer.measure("!", s)
            val at = p(x, y - 0.03f * pop)
            val tl = Offset(at.x - m.size.width / 2f, at.y - m.size.height / 2f)
            drawText(measurer, "!", tl + Offset(3f, 3f), sh)
            drawText(measurer, "!", tl, s)
        }
        Questions.forEachIndexed { i, (x, y) ->
            val sway = sin((t + i * 0.5f) * tau) * 0.015f
            val m = measurer.measure("?", markStyle)
            val at = p(x + sway, y + sway)
            val tl = Offset(at.x - m.size.width / 2f, at.y - m.size.height / 2f)
            drawText(measurer, "?", tl + Offset(3f, 3f), shadow)
            drawText(measurer, "?", tl, markStyle)
        }
    }
}

private fun DrawScope.drawBulb(t: Float, p: (Float, Float) -> Offset) {
    val w = size.width
    val glow = 0.85f + 0.15f * sin(t * 2f * PI.toFloat() * 2f)
    val c = p(0.5f, 0.14f)
    drawCircle(
        Brush.radialGradient(listOf(MarkYellow.copy(alpha = 0.55f * glow), Color.Transparent), c, w * 0.22f * glow),
        radius = w * 0.22f * glow, center = c,
    )
    // أشعة
    for (k in 0 until 7) {
        val a = (-PI.toFloat() * 0.9f) + k * (PI.toFloat() * 0.8f / 6f) - 0.2f
        val from = Offset(c.x + kotlin.math.cos(a) * w * 0.12f, c.y + kotlin.math.sin(a) * w * 0.12f)
        val to = Offset(c.x + kotlin.math.cos(a) * w * (0.16f + 0.02f * glow), c.y + kotlin.math.sin(a) * w * (0.16f + 0.02f * glow))
        drawLine(MarkYellow, from, to, strokeWidth = w * 0.012f, cap = StrokeCap.Round)
    }
    drawCircle(Color(0xFFFFE680), radius = w * 0.085f, center = c)
    drawCircle(Color.White.copy(alpha = 0.6f), radius = w * 0.025f, center = Offset(c.x - w * 0.03f, c.y - w * 0.03f))
    drawRect(Color(0xFF6B6B7A), topLeft = Offset(c.x - w * 0.04f, c.y + w * 0.075f), size = Size(w * 0.08f, w * 0.04f))
}

private val Lobes = listOf(
    Triple(0.30f, 0.46f, 0.17f), Triple(0.50f, 0.38f, 0.19f), Triple(0.70f, 0.46f, 0.17f),
    Triple(0.35f, 0.60f, 0.16f), Triple(0.65f, 0.60f, 0.16f), Triple(0.50f, 0.62f, 0.18f),
)

private fun DrawScope.drawBrain(p: (Float, Float) -> Offset) {
    val w = size.width
    Lobes.forEach { (x, y, r) -> drawCircle(BrainEdge, radius = w * (r + 0.015f), center = p(x, y)) }
    Lobes.forEach { (x, y, r) -> drawCircle(BrainFill, radius = w * r, center = p(x, y)) }
    // تلافيف
    val fold = Stroke(width = w * 0.012f, cap = StrokeCap.Round)
    drawArc(BrainFold, 200f, 140f, false, p(0.22f, 0.36f), Size(w * 0.16f, w * 0.12f), style = fold)
    drawArc(BrainFold, 200f, 140f, false, p(0.60f, 0.28f), Size(w * 0.18f, w * 0.12f), style = fold)
    drawArc(BrainFold, 20f, 140f, false, p(0.30f, 0.66f), Size(w * 0.16f, w * 0.10f), style = fold)
    drawArc(BrainFold, 20f, 140f, false, p(0.56f, 0.66f), Size(w * 0.16f, w * 0.10f), style = fold)
    drawLine(BrainFold, p(0.5f, 0.22f), p(0.5f, 0.36f), strokeWidth = w * 0.012f, cap = StrokeCap.Round)
}

private fun DrawScope.drawFace(t: Float, p: (Float, Float) -> Offset) {
    val w = size.width
    val tau = 2f * PI.toFloat()
    val lens = w * 0.095f
    val left = p(0.39f, 0.53f)
    val right = p(0.61f, 0.53f)
    // العينان تنظران للأعلى وتتجولان
    val dx = sin(t * tau) * w * 0.022f
    val dy = -w * 0.028f + sin(t * tau * 2f) * w * 0.006f
    listOf(left, right).forEach { c ->
        drawCircle(Color.White, lens, c)
        drawCircle(Color(0xFF241A3A), w * 0.04f, Offset(c.x + dx, c.y + dy))
        drawCircle(Color.White, w * 0.012f, Offset(c.x + dx - w * 0.01f, c.y + dy - w * 0.012f))
        drawCircle(Color(0xFF1B1430), lens, c, style = Stroke(width = w * 0.016f))
    }
    drawLine(Color(0xFF1B1430), Offset(left.x + lens, left.y), Offset(right.x - lens, right.y), strokeWidth = w * 0.014f)
    // حاجب متسائل وفم صغير
    drawLine(Color(0xFF9C3B52), p(0.53f, 0.41f), p(0.68f, 0.395f), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
    drawArc(Color(0xFF9C3B52), 200f, 140f, false, p(0.45f, 0.68f), Size(w * 0.1f, w * 0.05f), style = Stroke(width = w * 0.013f, cap = StrokeCap.Round))
}
