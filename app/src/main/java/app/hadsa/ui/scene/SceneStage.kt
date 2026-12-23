package app.hadsa.ui.scene

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import app.hadsa.domain.scene.RippleBank
import app.hadsa.ui.StarField

/** هل «تقليل الحركة» مفعّل؟ يوفّره `MainActivity` من الإعدادات. */
val LocalReduceMotion = compositionLocalOf { false }

private val StageTop = Color(0xFF14183A)
private val StageBottom = Color(0xFF0B0D22)
private const val ENTER_MS = 300

/**
 * الإطار المشترك لكل مشهد (SCENE_ENGINE §3): خلفية حيّة، موجة عند كل لمسة، ودخول ≤300ms.
 * يراقب اللمس دون استهلاكه (مرحلة Initial) فلا يتدخل في إيماءات المشهد.
 * تقليل الحركة يعطّل النجوم المتحركة والموجات والتكبير ويُبقي التلاشي القصير.
 */
@Composable
fun SceneStage(
    levelKey: String,
    modifier: Modifier = Modifier,
    @DrawableRes background: Int? = null,
    content: @Composable () -> Unit,
) {
    val reduce = LocalReduceMotion.current
    val enter = remember(levelKey) { Animatable(0f) }
    LaunchedEffect(levelKey) { enter.animateTo(1f, tween(ENTER_MS)) }

    val bank = remember(levelKey) { RippleBank() }
    var clock by remember(levelKey) { mutableLongStateOf(0L) }

    var touches by remember(levelKey) { mutableIntStateOf(0) }
    // يدور فقط ما دامت هناك موجة فعّالة، فلا رسم زائد في الوضع الساكن.
    LaunchedEffect(levelKey, reduce, touches) {
        if (reduce) return@LaunchedEffect
        while (bank.anyActive(SystemClock.uptimeMillis())) {
            withFrameMillis { clock = SystemClock.uptimeMillis() }
        }
        clock = SystemClock.uptimeMillis()
    }
    Box(
        modifier
            .fillMaxSize()
            .alpha(enter.value)
            .scale(if (reduce) 1f else 0.97f + 0.03f * enter.value),
    ) {
        if (background != null) {
            // خلفية الفصل (صورة المستودع) مع ستار خفيف يحفظ وضوح الأغراض.
            Image(painterResource(background), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Canvas(Modifier.fillMaxSize()) { drawRect(Color(0x33000010)) }
        } else {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(listOf(StageTop, StageBottom)))
            }
        }
        if (!reduce && background == null) StarField(Modifier.fillMaxSize(), count = 50, seed = levelKey.hashCode())
        Box(
            Modifier.fillMaxSize().pointerInput(levelKey, reduce) {
                if (reduce) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        val down = e.changes.firstOrNull { it.pressed && !it.previousPressed } ?: continue
                        if (size.width > 0 && size.height > 0) {
                            bank.add(down.position.x / size.width, down.position.y / size.height, SystemClock.uptimeMillis())
                            touches += 1
                        }
                    }
                }
            },
        ) { content() }
        if (!reduce) {
            Canvas(Modifier.fillMaxSize()) {
                for (i in 0 until bank.capacity) {
                    val p = bank.progress(i, clock)
                    if (p < 0f) continue
                    drawCircle(
                        color = Color(0xFFF2C14E).copy(alpha = 0.5f * (1f - p)),
                        radius = size.width * (0.04f + 0.12f * p),
                        center = Offset(bank.x(i) * size.width, bank.y(i) * size.height),
                        style = Stroke(width = 3f),
                    )
                }
            }
        }
    }
}
