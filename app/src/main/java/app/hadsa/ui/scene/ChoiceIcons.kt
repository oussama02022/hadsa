package app.hadsa.ui.scene

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText

/**
 * أيقونات بطاقات الذكاء. المعروفة والقديمة في Unicode (حيوانات، إنسان، سمكة) تُرسم كرموز تعبيرية،
 * وما لا يوجد له رمز مضمون (مشط، إبرة، دبوس) يُرسم بالكود بأسلوب مسطّح. الرمز المجهول يظهر «❓».
 */
internal val choiceEmoji: Map<String, String> = mapOf(
    "lion" to "🦁", "croc" to "🐊", "wolf" to "🐺", "person" to "🧍", "fish" to "🐟",
    "cat" to "🐱", "dog" to "🐶", "bird" to "🐦", "pen" to "🖊️", "book" to "📕",
    "sun" to "☀️", "moon" to "🌙", "key" to "🔑", "clock" to "🕒", "egg" to "🥚",
)

internal fun DrawScope.drawChoiceIcon(kind: String, c: Offset, size: Float, measurer: TextMeasurer, wiggle: Float = 0f) {
    rotate(wiggle, c) {
        when (kind) {
            "comb" -> drawComb(c, size)
            "needle" -> drawNeedle(c, size)
            "pin" -> drawPin(c, size)
            else -> {
                val e = choiceEmoji[kind] ?: "❓"
                val layout = measurer.measure(e, TextStyle(fontSize = size.toSp()))
                drawText(layout, topLeft = Offset(c.x - layout.size.width / 2f, c.y - layout.size.height / 2f))
            }
        }
    }
}

private fun DrawScope.drawComb(c: Offset, s: Float) {
    val w = s * 1.25f
    val spine = s * 0.30f
    val left = c.x - w / 2f
    val top = c.y - s * 0.45f
    // الأسنان
    val teeth = 9
    val tw = w / (teeth * 2f - 1f)
    for (i in 0 until teeth) {
        drawRoundRect(Color(0xFFB5523B), Offset(left + i * tw * 2f, top + spine * 0.7f), Size(tw, s * 0.62f), CornerRadius(tw / 2f))
    }
    // الظهر
    drawRoundRect(Color(0xFFE76F51), Offset(left, top), Size(w, spine), CornerRadius(spine / 2f))
    drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(left + w * 0.06f, top + spine * 0.18f), Size(w * 0.5f, spine * 0.18f), CornerRadius(spine / 4f))
}

private fun DrawScope.drawNeedle(c: Offset, s: Float) {
    rotate(-35f, c) {
        val len = s * 1.35f
        val top = c.y - len / 2f
        val sw = s * 0.07f
        drawLine(Color(0xFF8D99AE), Offset(c.x, top + sw), Offset(c.x, c.y + len / 2f - s * 0.1f), strokeWidth = sw, cap = StrokeCap.Round)
        drawPath(
            Path().apply { moveTo(c.x - sw / 2f, c.y + len / 2f - s * 0.12f); lineTo(c.x + sw / 2f, c.y + len / 2f - s * 0.12f); lineTo(c.x, c.y + len / 2f); close() },
            Color(0xFF8D99AE),
        )
        // العين: فتحة بيضاوية قرب الطرف العلوي
        drawOval(Color(0xFFFFFBF2), Offset(c.x - sw * 0.9f, top + sw * 1.4f), Size(sw * 1.8f, sw * 4.2f))
        drawOval(Color(0xFF8D99AE), Offset(c.x - sw * 1.4f, top + sw * 0.8f), Size(sw * 2.8f, sw * 5.4f), style = Stroke(sw * 0.8f))
    }
}

private fun DrawScope.drawPin(c: Offset, s: Float) {
    rotate(25f, c) {
        val sw = s * 0.07f
        drawLine(Color(0xFF8D99AE), Offset(c.x, c.y - s * 0.05f), Offset(c.x, c.y + s * 0.62f), strokeWidth = sw, cap = StrokeCap.Round)
        drawCircle(Color(0xFFE63946), s * 0.26f, Offset(c.x, c.y - s * 0.22f))
        drawCircle(Color.White.copy(alpha = 0.55f), s * 0.07f, Offset(c.x - s * 0.09f, c.y - s * 0.31f))
    }
}
