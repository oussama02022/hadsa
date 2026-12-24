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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.SilentBellLogic
import app.hadsa.domain.scene.SilentBellSpec
import app.hadsa.domain.scene.SilentBellState
import kotlin.math.sin

/**
 * «جرس لا يُضغط»: الباب مغلق وأي لمسة في المشهد تُغضب الجرس (يرنّ ويحمرّ). الحل ألا تلمس شيئاً
 * خمس ثوانٍ فيفتح الباب. يهدأ الجرس تدريجياً مع الانتظار فيكون التقدّم محسوساً.
 */
@Composable
fun SilentBellScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { SilentBellSpec.from(params) }
    val door = ImageBitmap.imageResource(R.drawable.prop_door)
    val bell = ImageBitmap.imageResource(R.drawable.prop_bell_brass)
    var now by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var st by remember(ctx.level.id) { mutableStateOf<SilentBellState?>(null) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val openAnim = remember(ctx.level.id) { Animatable(0f) }
    var lastReported by remember(ctx.level.id) { mutableStateOf(-1f) }

    LaunchedEffect(ctx.level.id) {
        while (!done) {
            withFrameMillis { t ->
                now = t
                val cur = st ?: SilentBellLogic.start(t).also { st = it }
                if (SilentBellLogic.opens(cur, t, spec)) {
                    done = true
                    ctx.reportNearness(1f)
                    ctx.haptic(Proximity.HIT)
                } else {
                    val p = SilentBellLogic.progress(cur, t, spec)
                    if (kotlin.math.abs(p - lastReported) > 0.05f) { lastReported = p; ctx.reportNearness(p) }
                }
            }
        }
        openAnim.animateTo(1f, tween(if (ctx.reduceMotion) 100 else 900))
        ctx.solved()
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                if (!done) {
                    st = SilentBellLogic.touch(st ?: SilentBellLogic.start(now), now, spec)
                    ctx.haptic(Proximity.FAR)
                    lastReported = -1f
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val cur = st
        val anger = if (cur == null) 0.0 else SilentBellLogic.angerAt(cur, now, spec)
        val calm = if (cur == null) 1.0 else (1.0 - SilentBellLogic.progress(cur, now, spec)).coerceIn(0.0, 1.0)
        // الباب في الوسط؛ عند الفتح ينطوي ويظهر خلفه ضوء دافئ.
        val dw = w * 0.42f
        val dc = Offset(w * 0.42f, h * 0.55f)
        val dhgt = dw * door.height / door.width
        val o = openAnim.value
        if (o > 0.01f) {
            drawRect(Color(0xFFFFE9A8).copy(alpha = 0.9f), Offset(dc.x - dw / 2f, dc.y - dhgt / 2f), Size(dw, dhgt))
        }
        val shake = if (ctx.reduceMotion) 0f else (sin(now / 40.0) * anger * calm * 6.0).toFloat()
        val shownW = dw * (1f - 0.85f * o)
        sprite(door, Offset(dc.x - dw / 2f + shownW / 2f + shake, dc.y), shownW, dhgt)
        // الجرس: يتأرجح بقدر الغضب ويحمرّ ويهدأ مع الانتظار.
        val bw = w * 0.2f
        val bc = Offset(w * 0.8f, h * 0.38f)
        val swing = if (ctx.reduceMotion) 0f else (sin(now / 70.0) * 22.0 * anger * calm).toFloat()
        rotate(swing, Offset(bc.x, bc.y - bw * 0.6f)) {
            sprite(bell, bc, bw, bell.height * bw / bell.width)
            if (anger > 0.02) drawCircle(Color(0xFFFF4A3A).copy(alpha = (0.35 * anger * calm).toFloat()), bw * 0.7f, bc)
        }
    }
}

private fun DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, height: Float) {
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - height / 2f).toInt()),
        dstSize = IntSize(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1)),
        filterQuality = FilterQuality.High,
    )
}
