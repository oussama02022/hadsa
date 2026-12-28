package app.hadsa.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import app.hadsa.domain.burstParticles
import app.hadsa.domain.particleAlpha
import app.hadsa.domain.particleOffset
import app.hadsa.ui.scene.LocalReduceMotion

private val BurstColors = listOf(
    Color(0xFFF2C14E), Color(0xFF3DBE6B), Color(0xFFF08A24), Color(0xFF4A90D9),
)

/** نبض خفيف مستمر (0.92..1.08) يعطي التوهج إحساس الحياة. */
@Composable
fun rememberGlowPulse(): State<Float> {
    val still = LocalReduceMotion.current
    val t = rememberInfiniteTransition(label = "glowPulse")
    val pulse = t.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    // «تقليل الحركة»: قيمة ثابتة بلا نبض.
    return if (still) remember { mutableFloatStateOf(1f) } else pulse
}

/** احتفال عند الحل: جسيمات ملوّنة تنطلق من مركز [modifier] وتتلاشى في نحو ثانية. */
@Composable
fun SolveBurst(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    val particles = remember { burstParticles(36, BurstColors.size) }
    val still = LocalReduceMotion.current
    // «تقليل الحركة»: بلا انفجار جسيمات (الفوز يُعلَن بباقي ردود الفعل).
    LaunchedEffect(Unit) { if (still) progress.snapTo(1f) else progress.animateTo(1f, tween(1100, easing = LinearOutSlowInEasing)) }
    Canvas(modifier) {
        val t = progress.value
        val reach = minOf(size.width, size.height) * 0.5f
        val alpha = particleAlpha(t)
        if (alpha <= 0f) return@Canvas
        particles.forEach { p ->
            val (dx, dy) = particleOffset(p, t)
            drawCircle(
                color = BurstColors[p.colorIndex].copy(alpha = alpha),
                radius = reach * 0.035f * p.size,
                center = Offset(center.x + dx * reach, center.y + dy * reach),
            )
        }
    }
}
