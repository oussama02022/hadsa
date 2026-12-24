package app.hadsa.ui.scene

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.CatCountLogic
import app.hadsa.domain.scene.CatCountSpec
import kotlin.math.sin

private const val JUMP_MS = 900L
private const val JUMP_MS_REDUCED = 300L

/** قطة في الجوّ: رقمها بالترتيب ووقت إطلاقها. */
private data class Jumper(val order: Int, val startMs: Long)

/**
 * «عدّ القطط»: كل ضغطة تُرسل قطة فوق السور. القطة رقم 7 بيضاء، وبعد قفزتها تبقى جالسة تنتظر.
 * الحل: لمس القطة البيضاء. الضغط في أي مكان آخر يرسل قطة عادية فقط (لا عقوبة).
 */
@Composable
fun CatCountScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { CatCountSpec.from(params) }
    val aspect = ctx.level.aspect
    val catImg = ImageBitmap.imageResource(R.drawable.prop_cat_sit)
    var count by remember(ctx.level.id) { mutableIntStateOf(0) }
    var nowMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var jumpers by remember(ctx.level.id) { mutableStateOf(listOf<Jumper>()) }
    val dur = if (ctx.reduceMotion) JUMP_MS_REDUCED else JUMP_MS

    LaunchedEffect(ctx.level.id) {
        while (true) {
            withFrameMillis { nowMs = it }
            if (jumpers.any { nowMs - it.startMs > dur }) {
                jumpers = jumpers.filter { nowMs - it.startMs <= dur || CatCountLogic.isWhite(it.order, spec) }
            }
        }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            detectTapGestures { o ->
                if (done) return@detectTapGestures
                val n = TouchLogic.normalizedTouch(o.x, o.y, size.width.toFloat(), size.height.toFloat())
                    ?: return@detectTapGestures
                if (CatCountLogic.whiteIsWaiting(count, spec) && nowMs - (jumpers.lastOrNull { CatCountLogic.isWhite(it.order, spec) }?.startMs ?: 0L) > dur &&
                    CatCountLogic.hitWhite(n.first, n.second, spec, aspect)
                ) {
                    done = true
                    ctx.reportNearness(1f)
                    ctx.haptic(Proximity.HIT)
                    ctx.solved()
                    return@detectTapGestures
                }
                count += 1
                jumpers = jumpers + Jumper(count, nowMs)
                ctx.reportNearness(CatCountLogic.nearness(count, spec))
                ctx.haptic(if (CatCountLogic.isWhite(count, spec)) Proximity.CLOSE else Proximity.FAR)
            }
        },
    ) {
        val w = size.width
        val h = size.height
        // السور: عارضتان وأوتاد.
        val fx = (spec.fenceX * w).toFloat()
        val gy = (spec.groundY * h).toFloat()
        val fenceW = w * 0.2f
        val fenceH = h * 0.14f
        for (k in -3..3) {
            val px = fx + k * fenceW / 7f
            drawRoundRect(Color(0xFF8A5A3A), Offset(px - fenceW / 30f, gy - fenceH), Size(fenceW / 15f, fenceH + h * 0.02f), CornerRadius(4f))
        }
        drawRoundRect(Color(0xFF9B6B47), Offset(fx - fenceW / 2f, gy - fenceH * 0.75f), Size(fenceW, fenceH * 0.12f), CornerRadius(4f))
        drawRoundRect(Color(0xFF9B6B47), Offset(fx - fenceW / 2f, gy - fenceH * 0.35f), Size(fenceW, fenceH * 0.12f), CornerRadius(4f))
        // الأرض.
        drawRect(Color(0xFF1B3A2A).copy(alpha = 0.8f), Offset(0f, gy + h * 0.02f), Size(w, h - gy))

        val catW = w * 0.22f
        for (j in jumpers) {
            val white = CatCountLogic.isWhite(j.order, spec)
            val p = ((nowMs - j.startMs).toDouble() / dur).coerceIn(0.0, 1.0)
            if (white && p >= 1.0) continue
            val (px, py) = CatCountLogic.jumpPos(p, spec)
            sprite(catImg, Offset((px * w).toFloat(), (py * h).toFloat()), catW, white)
        }
        // البيضاء الجالسة بعد قفزتها: تتنفّس بخفّة وتومض هالتها.
        val waiting = CatCountLogic.whiteIsWaiting(count, spec) && jumpers.none { CatCountLogic.isWhite(it.order, spec) && nowMs - it.startMs <= dur } && !done
        if (waiting) {
            val c = Offset((spec.whiteX * w).toFloat(), (spec.whiteY * h).toFloat())
            val breathe = if (ctx.reduceMotion) 0f else (sin(nowMs / 400.0) * 0.03).toFloat()
            drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.35f), catW * 0.65f, c, style = Stroke(4f))
            sprite(catImg, c, catW * (1f + breathe), true)
        } else if (done) {
            sprite(catImg, Offset((spec.whiteX * w).toFloat(), (spec.whiteY * h).toFloat()), catW * 1.1f, true)
        }
    }
}

private fun DrawScope.sprite(img: ImageBitmap, center: Offset, width: Float, white: Boolean) {
    val hgt = width * img.height / img.width
    drawImage(
        img,
        dstOffset = IntOffset((center.x - width / 2f).toInt(), (center.y - hgt / 2f).toInt()),
        dstSize = IntSize(width.toInt().coerceAtLeast(1), hgt.toInt().coerceAtLeast(1)),
        filterQuality = FilterQuality.High,
        colorFilter = if (white) ColorFilter.tint(Color.White.copy(alpha = 0.85f), BlendMode.SrcAtop) else null,
    )
}
