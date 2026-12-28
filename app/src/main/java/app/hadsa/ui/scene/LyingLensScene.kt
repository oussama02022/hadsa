package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.IdleHint
import app.hadsa.domain.scene.LensLogic
import app.hadsa.domain.scene.LensSpec
import app.hadsa.domain.scene.LensTap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «العدسة تكذب»: دائرتان على ورقة مربّعات، وعدسة مكبّرة فوق الصغرى فتبدو أكبر.
 * اسحب العدسة بعيداً ثم المس الدائرة الأكبر فعلاً.
 */
@Composable
fun LyingLensScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { LensSpec.from(params) }
    val aspect = ctx.level.aspect
    val scope = rememberCoroutineScope()
    var lx by remember(ctx.level.id) { mutableFloatStateOf(spec.smallX.toFloat()) }
    var ly by remember(ctx.level.id) { mutableFloatStateOf(spec.smallY.toFloat()) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var lastAct by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var dragging by remember(ctx.level.id) { mutableStateOf(false) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var shakeCircle by remember(ctx.level.id) { mutableIntStateOf(-1) }
    var shakeAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    val win = remember(ctx.level.id) { Animatable(0f) }

    LaunchedEffect(ctx.level.id) { while (true) withFrameMillis { now -> timeMs = now } }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                lastAct = timeMs
                if (done) return@awaitEachGesture
                val n0 = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h) ?: return@awaitEachGesture
                if (LensLogic.onLens(n0.first, n0.second, lx.toDouble(), ly.toDouble(), spec, aspect)) {
                    dragging = true
                    val dx = lx - n0.first.toFloat()
                    val dy = ly - n0.second.toFloat()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull() ?: break
                        c.consume()
                        TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h)?.let {
                            val (nx, ny) = LensLogic.clampLens(it.first + dx, it.second + dy)
                            lx = nx.toFloat(); ly = ny.toFloat()
                        }
                        lastAct = timeMs
                        if (!c.pressed) break
                    }
                    dragging = false
                    return@awaitEachGesture
                }
                when (val r = LensLogic.tap(n0.first, n0.second, lx.toDouble(), ly.toDouble(), spec, aspect)) {
                    LensTap.Solved -> {
                        done = true
                        ctx.haptic(Proximity.HIT)
                        scope.launch {
                            win.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 1200, easing = FastOutSlowInEasing))
                            ctx.solved()
                        }
                    }
                    is LensTap.Wrong -> { shakeCircle = r.circle; shakeAt = timeMs }
                    LensTap.None -> Unit
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000f
        val calm = ctx.reduceMotion
        val k = FastOutSlowInEasing.transform(win.value)

        // ورقة مربّعات دافئة
        drawRect(Brush.verticalGradient(listOf(Color(0xFFFBF3DC), Color(0xFFF1E3BC))))
        var gx = 0f
        while (gx < w) { drawLine(Color(0x1A3B6EA5), Offset(gx, 0f), Offset(gx, h), w * 0.002f); gx += w * 0.06f }
        var gy = 0f
        while (gy < h) { drawLine(Color(0x1A3B6EA5), Offset(0f, gy), Offset(w, gy), w * 0.002f); gy += w * 0.06f }

        fun shakeOff(i: Int): Float {
            if (calm || shakeCircle != i) return 0f
            val dt = timeMs - shakeAt
            return if (dt in 0..450) sin(dt / 32f) * w * 0.012f * (1f - dt / 450f) else 0f
        }

        // الدوائر الحقيقية: الكبرى تنبض عند الفوز، والصغرى تنكمش خجلاً
        fun DrawScope.circles(allowFx: Boolean) {
            val bigPulse = if (allowFx) 1f + 0.12f * sin(k * PI.toFloat()) else 1f
            val bx = (spec.bigX * w).toFloat() + (if (allowFx) shakeOff(0) else 0f)
            val sx = (spec.smallX * w).toFloat() + (if (allowFx) shakeOff(1) else 0f)
            val br = (spec.bigR * w).toFloat() * bigPulse
            val sr = (spec.smallR * w).toFloat() * (if (allowFx) 1f - 0.18f * k else 1f)
            val by = (spec.bigY * h).toFloat()
            val sy = (spec.smallY * h).toFloat()
            drawCircle(Color(0x22000000), br, Offset(bx + w * 0.008f, by + w * 0.012f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFF8A65), Color(0xFFD8431F)), Offset(bx - br * 0.3f, by - br * 0.3f), br * 1.4f), br, Offset(bx, by))
            drawCircle(Color(0x22000000), sr, Offset(sx + w * 0.008f, sy + w * 0.012f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF7FD0FF), Color(0xFF2877B8)), Offset(sx - sr * 0.3f, sy - sr * 0.3f), sr * 1.4f), sr, Offset(sx, sy))
        }
        circles(true)

        // نجوم الفوز حول الكبرى
        if (k > 0f) for (i in 0 until 10) {
            val a = i * 2f * PI.toFloat() / 10f + t
            val r = (spec.bigR * w).toFloat() * (1.3f + 0.7f * k)
            drawCircle(Color(0xFFFFD54F).copy(alpha = 1f - 0.6f * k), w * 0.011f,
                Offset((spec.bigX * w).toFloat() + cos(a) * r, (spec.bigY * h).toFloat() + sin(a) * r))
        }

        // العدسة: تُرسم الدوائر مكبّرة داخل الزجاج
        val lensR = (spec.lensR * w).toFloat()
        val bob = if (calm || dragging || done) 0f else sin(t * 1.8f) * h * 0.004f
        val hint = if (calm || done || dragging) 0f else IdleHint.strength(timeMs, lastAct, 8000L)
        val lc = Offset(lx * w + (if (hint > 0f) sin(t * 10f) * w * 0.006f * hint else 0f), ly * h + bob)
        val lensAlpha = 1f - k
        if (lensAlpha > 0.02f) {
            // مقبض العدسة
            val ang = (PI / 4).toFloat()
            val hs = Offset(lc.x + cos(ang) * lensR, lc.y + sin(ang) * lensR)
            val he = Offset(lc.x + cos(ang) * lensR * 1.85f, lc.y + sin(ang) * lensR * 1.85f)
            drawLine(Color(0xFF5A3A22).copy(alpha = lensAlpha), hs, he, w * 0.035f, StrokeCap.Round)
            val circle = Path().apply { addOval(Rect(lc.x - lensR, lc.y - lensR, lc.x + lensR, lc.y + lensR)) }
            clipPath(circle) {
                drawRect(Color(0xFFFBF3DC).copy(alpha = lensAlpha), Offset(lc.x - lensR, lc.y - lensR), androidx.compose.ui.geometry.Size(lensR * 2, lensR * 2))
                scale(spec.magnify.toFloat(), lc) { circles(false) }
            }
            drawCircle(Color(0x2266B2FF).copy(alpha = 0.25f * lensAlpha), lensR, lc)
            drawCircle(Color(0xFF8D6E4A).copy(alpha = lensAlpha), lensR, lc, style = Stroke(w * 0.014f))
            drawArc(Color.White.copy(alpha = 0.6f * lensAlpha), 200f, 50f, false,
                Offset(lc.x - lensR * 0.75f, lc.y - lensR * 0.75f), androidx.compose.ui.geometry.Size(lensR * 1.5f, lensR * 1.5f), style = Stroke(w * 0.01f, cap = StrokeCap.Round))
        }
    }
}
