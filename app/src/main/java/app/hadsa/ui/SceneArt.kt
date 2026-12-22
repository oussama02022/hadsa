package app.hadsa.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.hadsa.domain.Level
import kotlin.math.PI
import kotlin.math.sin

/**
 * مشهد مرسوم بالكود. الإحداثيات كلها من 0 إلى 1 (كما في JSON المستويات) كي يطابق المشهد
 * منطقة الهدف المعرّفة في ملف المستوى. المعامل هو الزمن في دورة 0..1 كل 6 ثوانٍ.
 */
typealias SceneDrawer = DrawScope.(Float) -> Unit

/** المشاهد المتوفرة حسب معرّف المستوى. ما ليس هنا يبقى صورة من الأصول. */
internal val Scenes: Map<String, SceneDrawer> = mapOf(
    "p01_l001" to { t -> teaScene(t) },
)

@Composable
fun LevelArt(level: Level, modifier: Modifier = Modifier) {
    val scene = Scenes[level.id]
    if (scene != null) {
        val clock = rememberInfiniteTransition(label = "scene")
        val t by clock.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
            label = "t",
        )
        Canvas(modifier.semantics { contentDescription = level.text.title }) { scene.invoke(this, t) }
    } else {
        val image = rememberLevelImage(level.asset)
        if (image != null) Image(bitmap = image, contentDescription = level.text.title, modifier = modifier)
    }
}

private fun DrawScope.at(x: Float, y: Float) = Offset(x * size.width, y * size.height)

private fun DrawScope.wisps(x: Float, y: Float, t: Float, count: Int = 3, rise: Float = 0.22f) {
    val w = size.width
    for (i in 0 until count) {
        val phase = (t * 2f + i / count.toFloat()) % 1f
        val sway = sin(phase * 2f * PI.toFloat() + i) * 0.02f
        drawCircle(
            color = Color.White.copy(alpha = sin(phase * PI.toFloat()) * 0.55f),
            radius = (0.022f + phase * 0.03f) * w,
            center = at(x + sway, y - phase * rise),
        )
    }
}

/** p01_l001: كأس الشاي (الهدف عند 0.62, 0.41) مخفي جزئياً خلف الإبريق. البخار يتصاعد من الإبريق. */
private fun DrawScope.teaScene(t: Float) {
    val w = size.width
    val h = size.height
    // الجدار والطاولة
    drawRect(Brush.verticalGradient(listOf(Color(0xFFFBEBD0), Color(0xFFF3D9AE)), 0f, h * 0.7f), size = Size(w, h * 0.7f))
    drawRect(Color(0xFF8B5A3C), topLeft = at(0f, 0.7f), size = Size(w, h * 0.3f))
    drawRect(Color(0xFF6F442B), topLeft = at(0f, 0.7f), size = Size(w, h * 0.012f))

    // الكأس أولاً (يغطيه الإبريق)
    val glass = Path().apply {
        moveTo(w * 0.565f, h * 0.34f); lineTo(w * 0.675f, h * 0.34f)
        lineTo(w * 0.655f, h * 0.47f); lineTo(w * 0.585f, h * 0.47f); close()
    }
    drawPath(glass, Color(0xFFD98324))
    drawPath(glass, Color(0xFFFFFFFF).copy(alpha = 0.18f), style = Stroke(width = w * 0.008f))
    drawLine(Color.White.copy(alpha = 0.45f), at(0.58f, 0.36f), at(0.592f, 0.44f), strokeWidth = w * 0.01f, cap = StrokeCap.Round)

    // الإبريق
    drawOval(Color(0x33000000), topLeft = at(0.25f, 0.69f), size = Size(w * 0.5f, h * 0.035f))
    drawLine(Color(0xFF1F7A74), at(0.58f, 0.60f), at(0.71f, 0.50f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
    drawArc(
        Color(0xFF1F7A74), startAngle = 100f, sweepAngle = 160f, useCenter = false,
        topLeft = at(0.20f, 0.47f), size = Size(w * 0.14f, h * 0.17f), style = Stroke(width = w * 0.03f),
    )
    drawOval(Color(0xFF2A9D93), topLeft = at(0.28f, 0.42f), size = Size(w * 0.34f, h * 0.27f))
    drawOval(Color.White.copy(alpha = 0.2f), topLeft = at(0.33f, 0.46f), size = Size(w * 0.08f, h * 0.1f))
    drawOval(Color(0xFF1F7A74), topLeft = at(0.35f, 0.395f), size = Size(w * 0.2f, h * 0.05f))
    drawCircle(Color(0xFFF2C14E), radius = w * 0.02f, center = at(0.45f, 0.39f))

    // البخار
    wisps(0.45f, 0.37f, t)
    wisps(0.715f, 0.49f, (t + 0.4f) % 1f, count = 2, rise = 0.15f)
}
