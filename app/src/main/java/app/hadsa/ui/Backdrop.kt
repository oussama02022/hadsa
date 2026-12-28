package app.hadsa.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hadsa.domain.generateStars
import app.hadsa.ui.scene.LocalReduceMotion
import app.hadsa.ui.theme.HadsaColors
import kotlin.math.PI
import kotlin.math.sin

/** سماء ليلية بنجوم تومض ببطء؛ رسم أصلي بلا صور. تُوضع خلف المحتوى. */
@Composable
fun StarField(modifier: Modifier = Modifier.fillMaxSize(), count: Int = 70, seed: Int = 11) {
    val stars = remember(count, seed) { generateStars(count, seed) }
    val transition = rememberInfiniteTransition(label = "stars")
    // دورة واحدة كل 6 ثوانٍ؛ سرعات النجوم أعداد صحيحة فتتكرر الحركة بسلاسة.
    val animatedPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "starPhase",
    )
    // «تقليل الحركة»: سماء ثابتة بلا وميض.
    val phase = if (LocalReduceMotion.current) 0.3f else animatedPhase
    Canvas(modifier) {
        stars.forEach { s ->
            val twinkle = 0.5f + 0.5f * sin(phase * 2f * PI.toFloat() * s.speed + s.phase)
            drawCircle(
                color = Color.White.copy(alpha = (0.12f + 0.7f * twinkle * s.brightness).coerceIn(0f, 1f)),
                radius = s.radiusDp.dp.toPx(),
                center = Offset(s.x * size.width, s.y * size.height),
            )
        }
    }
}

/** اليراعة: كرة نور دافئة بهالة تنبض (D13)؛ هوية اللعبة البصرية. */
@Composable
fun FireflyOrb(modifier: Modifier = Modifier, size: Dp = 168.dp) {
    val pulse by rememberGlowPulse()
    Canvas(modifier.size(size)) {
        val c = center
        val half = this.size.minDimension / 2f
        val amber = HadsaColors.Amber
        val halo = half * pulse
        drawCircle(
            brush = Brush.radialGradient(listOf(amber.copy(alpha = 0.40f), amber.copy(alpha = 0f)), center = c, radius = halo),
            radius = halo,
            center = c,
        )
        val core = half * 0.42f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, amber, amber.copy(alpha = 0f)),
                center = c,
                radius = core * 1.25f,
            ),
            radius = core * 1.25f,
            center = c,
        )
    }
}

/** علامات استفهام وتعجب ورموز ألغاز تطفو ببطء إلى الأعلى وتتلاشى؛ تعطي الشاشة طابع لعبة التفكير. */
@Composable
fun FloatingGlyphs(modifier: Modifier = Modifier.fillMaxSize()) {
    val glyphs = remember { listOf("?", "؟", "!", "✦", "◎", "?", "!") }
    val items = remember { generateStars(14, 5) }
    val paint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val transition = rememberInfiniteTransition(label = "glyphs")
    // دورة 24 ثانية؛ السرعات أعداد صحيحة فتعود كل رمز إلى مكانه عند نهاية الدورة بسلاسة.
    val animatedT by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
        label = "glyphT",
    )
    val t = if (LocalReduceMotion.current) 0.3f else animatedT
    Canvas(modifier) {
        items.forEachIndexed { i, s ->
            val y = ((s.y - t * s.speed) % 1f + 1f) % 1f
            val fade = sin(y * PI.toFloat())
            paint.textSize = (18f + s.radiusDp * 10f).dp.toPx()
            paint.color = android.graphics.Color.argb((fade * 0.2f * 255f).toInt().coerceIn(0, 255), 242, 193, 78)
            val x = s.x * size.width + sin(t * 2f * PI.toFloat() + s.phase) * 12.dp.toPx()
            drawContext.canvas.nativeCanvas.drawText(glyphs[i % glyphs.size], x, y * size.height, paint)
        }
    }
}
