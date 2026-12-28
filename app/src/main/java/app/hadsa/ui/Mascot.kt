package app.hadsa.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import app.hadsa.domain.scene.MascotLook
import app.hadsa.ui.scene.LocalReduceMotion
import app.hadsa.domain.scene.MascotMood
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.hadsa.R
import kotlin.math.PI
import kotlin.math.sin

// أبعاد الأصول بعد القصّ (عرض/ارتفاع) لحساب النسب.
private const val BRAIN_AR = 1031f / 826f
private const val GLASSES_AR = 1676f / 678f
private const val BULB_AR = 876f / 1201f
private const val HAND_AR = 972f / 1047f
private const val EXCLAIM_AR = 496f / 1237f
private const val QUESTION_AR = 868f / 1171f

// (x, y) مراكز علامات التعجب والاستفهام نسبةً إلى مربع الشخصية.
private val Exclaims = listOf(0.10f to 0.40f, 0.91f to 0.42f, 0.07f to 0.70f, 0.94f to 0.68f)
private val Questions = listOf(0.20f to 0.13f, 0.82f to 0.11f)

@Composable
private fun Sprite(
    s: Dp,
    @DrawableRes res: Int,
    ar: Float,
    cx: Float,
    cy: Float,
    w: Float,
    rotation: Float = 0f,
    scale: Float = 1f,
    alpha: Float = 1f,
) {
    val wd = s * w
    val hd = wd / ar
    Image(
        painterResource(res),
        contentDescription = null,
        modifier = Modifier
            .size(wd, hd)
            .absoluteOffset(s * cx - wd / 2f, s * cy - hd / 2f)
            .graphicsLayer(rotationZ = rotation, scaleX = scale, scaleY = scale, alpha = alpha),
    )
}

/**
 * الدماغ المفكّر مركّباً من أجزاء منفصلة (`art/`): جسم، عينان وبؤبؤان يتجولان، نظارة، يد على الذقن،
 * لمبة فكرة تتوهج، وعلامات تعجب تقفز وتتلاشى وعلامات استفهام تطفو. دورة الحركة 3 ثوانٍ.
 */
@Composable
fun HadsaMascot(modifier: Modifier = Modifier, size: Dp = 260.dp, mood: MascotMood = MascotMood.Showcase) {
    val look = MascotLook.of(mood)
    val eyeScale by animateFloatAsState(look.eyeScale, tween(180), label = "eyeScale")
    val bulbK by animateFloatAsState(look.bulb, tween(250), label = "bulbK")
    val marksK by animateFloatAsState(look.marks, tween(200), label = "marksK")
    val bobK by animateFloatAsState(look.bob, tween(250), label = "bobK")
    // التركيب بالإحداثيات المطلقة، فنثبّت الاتجاه كي لا ينقلب في RTL.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val clock = rememberInfiniteTransition(label = "mascot")
        val animatedT by clock.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
            label = "t",
        )
        // «تقليل الحركة»: وضعية ثابتة (لا يُقرأ الزمن فلا تُرسم إطارات متتالية).
        val t = if (LocalReduceMotion.current) 0.25f else animatedT
        val tau = 2f * PI.toFloat()
        val bob = sin(t * tau) * 0.012f * bobK
        val glow = (0.85f + 0.15f * sin(t * tau * 2f)) * bulbK
        Box(modifier.size(size)) {
            Canvas(Modifier.size(size)) {
                val c = androidx.compose.ui.geometry.Offset(this.size.width * 0.5f, this.size.height * (0.17f + bob))
                val r = this.size.width * 0.34f * glow
                drawCircle(Brush.radialGradient(listOf(Color(0x88FFD43B), Color.Transparent), c, r), radius = r, center = c)
            }
            Sprite(size, R.drawable.art_bulb_off, BULB_AR, 0.5f, 0.17f + bob, 0.22f)
            Sprite(size, R.drawable.art_bulb_on, BULB_AR, 0.5f, 0.17f + bob, 0.22f, scale = 0.97f + 0.05f * glow, alpha = 0.55f + 0.45f * glow)
            Sprite(size, R.drawable.art_brain_body, BRAIN_AR, 0.5f, 0.63f + bob, 0.78f)
            // العينان وبؤبؤاهما (البؤبؤ ينظر للأعلى ويتجول)
            val px = sin(t * tau) * 0.014f
            val py = -0.018f + sin(t * tau * 2f) * 0.004f
            for (ex in listOf(0.364f, 0.636f)) {
                Sprite(size, R.drawable.art_eye_white_a, 1f, ex, 0.625f + bob, 0.165f, scale = eyeScale)
                Sprite(size, R.drawable.art_pupil, 1f, ex + px, 0.625f + py + bob, 0.075f)
            }
            Sprite(size, R.drawable.art_glasses, GLASSES_AR, 0.5f, 0.625f + bob, 0.60f)
            Sprite(size, R.drawable.art_hand_point, HAND_AR, 0.56f, 0.865f + bob, 0.22f, rotation = sin(t * tau) * 3f)
            Exclaims.forEachIndexed { i, (x, y) ->
                if (i >= marksK * Exclaims.size + 0.001f) return@forEachIndexed
                val phase = (t * 2f + i * 0.27f) % 1f
                val pop = sin(phase * PI.toFloat())
                Sprite(size, R.drawable.art_mark_exclaim, EXCLAIM_AR, x, y - 0.03f * pop, 0.10f, rotation = if (i % 2 == 0) -12f else 12f, scale = 0.6f + 0.5f * pop, alpha = pop.coerceIn(0f, 1f))
            }
            Questions.forEachIndexed { i, (x, y) ->
                if (!look.questions) return@forEachIndexed
                val sway = sin((t + i * 0.5f) * tau) * 0.015f
                Sprite(size, R.drawable.art_mark_question, QUESTION_AR, x + sway, y + sway, 0.12f, rotation = if (i == 0) -10f else 10f)
            }
        }
    }
}
