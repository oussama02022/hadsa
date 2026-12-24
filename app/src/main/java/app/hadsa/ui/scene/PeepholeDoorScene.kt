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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.IdleHint
import app.hadsa.domain.scene.PeepRelease
import app.hadsa.domain.scene.PeepholeLogic
import app.hadsa.domain.scene.PeepholeSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «عين الباب»: باب مغلق. المس الباب وحرّك إصبعك: تتبعك بقعة ضوء تكشف الغرفة المظلمة خلفه.
 * على لوح خلفها ثلاثة خطّافات (حدوة، قبعة، مفتاح). ارفع إصبعك وبقعة الضوء فوق المفتاح.
 */
@Composable
fun PeepholeDoorScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { PeepholeSpec.from(params) }
    val aspect = ctx.level.aspect
    val scope = rememberCoroutineScope()
    var tx by remember(ctx.level.id) { mutableFloatStateOf(0.5f) } // هدف الإصبع
    var ty by remember(ctx.level.id) { mutableFloatStateOf(0.5f) }
    var lx by remember(ctx.level.id) { mutableFloatStateOf(0.5f) } // مركز البقعة (منعَّم)
    var ly by remember(ctx.level.id) { mutableFloatStateOf(0.5f) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var lastAct by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var held by remember(ctx.level.id) { mutableStateOf(false) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var decoy by remember(ctx.level.id) { mutableIntStateOf(-1) }
    var decoyAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var rattleAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    val light = remember(ctx.level.id) { Animatable(0f) }
    val open = remember(ctx.level.id) { Animatable(0f) }

    LaunchedEffect(ctx.level.id) {
        var prev = 0L
        while (true) withFrameMillis { now ->
            val dt = if (prev == 0L) 16L else (now - prev).coerceIn(1L, 64L)
            prev = now
            timeMs = now
            lx = PeepholeLogic.follow(lx.toDouble(), tx.toDouble(), dt).toFloat()
            ly = PeepholeLogic.follow(ly.toDouble(), ty.toDouble(), dt).toFloat()
        }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                lastAct = timeMs
                if (done) return@awaitEachGesture
                val n0 = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h) ?: return@awaitEachGesture
                tx = n0.first.toFloat(); ty = n0.second.toFloat()
                // أول لمسة: تقفز البقعة إلى الإصبع
                if (!held && light.value < 0.05f) { lx = tx; ly = ty }
                held = true
                // لمس المقبض يهزّ الباب (مقفل) وهو تضليل
                if (n0.first > 0.70 && n0.second in 0.50..0.62) rattleAt = timeMs
                scope.launch { light.animateTo(1f, tween(if (ctx.reduceMotion) 60 else 220)) }
                var last = n0
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    c.consume()
                    TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h)?.let { last = it; tx = it.first.toFloat(); ty = it.second.toFloat() }
                    lastAct = timeMs
                    if (!c.pressed) break
                }
                held = false
                when (val r = PeepholeLogic.release(lx.toDouble(), ly.toDouble(), spec, aspect)) {
                    PeepRelease.Key -> {
                        done = true
                        ctx.haptic(Proximity.HIT)
                        scope.launch {
                            open.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 1100, easing = FastOutSlowInEasing))
                            ctx.solved()
                        }
                    }
                    is PeepRelease.Decoy -> {
                        decoy = r.hook; decoyAt = timeMs
                        scope.launch { light.animateTo(0f, tween(if (ctx.reduceMotion) 60 else 500)) }
                    }
                    PeepRelease.Miss -> scope.launch { light.animateTo(0f, tween(if (ctx.reduceMotion) 60 else 500)) }
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000f
        val calm = ctx.reduceMotion
        val o = FastOutSlowInEasing.transform(open.value)

        // جدار الممر الذي فيه الباب
        drawRect(Brush.verticalGradient(listOf(Color(0xFFE8D8B9), Color(0xFFD1BC96))))
        drawRect(Color(0xFF9C7B53), Offset(0f, h * 0.93f), Size(w, h * 0.07f)) // الأرض
        drawRect(Color(0x33000000), Offset(0f, h * 0.93f), Size(w, h * 0.008f))

        // مستطيل فتحة الباب
        val fl = w * 0.12f; val ft = h * 0.06f; val fr = w * 0.88f; val fb = h * 0.93f
        val opening = Rect(fl, ft, fr, fb)
        // الإطار
        drawRoundRect(Color(0xFF5E3B22), Offset(fl - w * 0.025f, ft - w * 0.025f), Size(fr - fl + w * 0.05f, fb - ft + w * 0.025f), CornerRadius(w * 0.015f))

        // ما خلف الباب: يُرسم بكامله عند الفتح، وإلا داخل دائرة الضوء فقط
        val lightR = (spec.lightRadius * w).toFloat() * light.value
        val lc = Offset(lx * w, ly * h)
        drawRect(Color(0xFF0B0F14), opening.topLeft, opening.size)
        if (o > 0f) {
            drawRoomBehind(opening, t, spec, 1f, calm, decoy, decoyAt, timeMs, true, done)
        } else if (lightR > 2f) {
            val circle = Path().apply { addOval(Rect(lc.x - lightR, lc.y - lightR, lc.x + lightR, lc.y + lightR)) }
            clipPath(circle) {
                clipPath(Path().apply { addRect(opening) }) {
                    drawRoomBehind(opening, t, spec, 1f, calm, decoy, decoyAt, timeMs, false, done)
                }
            }
            // حافة ناعمة كمصباح يد
            drawCircle(
                Brush.radialGradient(0.55f to Color.Transparent, 1f to Color(0xEE0B0F14), center = lc, radius = lightR),
                lightR, lc,
            )
            drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.55f * light.value), lightR, lc, style = Stroke(w * 0.004f))
            // غبار يطفو داخل الضوء
            if (!calm) for (i in 0 until 9) {
                val a = i * 2.399f + t * (0.3f + 0.1f * (i % 3))
                val r = lightR * (0.2f + 0.7f * ((i * 0.37f) % 1f))
                drawCircle(Color.White.copy(alpha = 0.5f * light.value), w * 0.004f, Offset(lc.x + cos(a) * r, lc.y + sin(a * 1.3f) * r))
            }
        }

        // الباب نفسه: يدور حول مفصلاته اليسرى عند الحل (ينكمش أفقياً بمنظور مبسّط)
        val doorW = (fr - fl) * (1f - 0.82f * o)
        val rattle = if (calm) 0f else (sin((timeMs - rattleAt) / 28f) * 7f * maxOf(0f, 1f - (timeMs - rattleAt) / 420f))
        if (doorW > 4f) {
            val dl = fl + rattle
            // لا يُرسم الباب فوق الغرفة المكشوفة إلا خارج دائرة الضوء
            val doorPath = Path().apply { addRect(Rect(dl, ft, dl + doorW, fb)) }
            clipPath(doorPath) {
                if (light.value > 0.01f && o == 0f) {
                    val hole = Path().apply { addOval(Rect(lc.x - lightR, lc.y - lightR, lc.x + lightR, lc.y + lightR)) }
                    clipPath(hole, androidx.compose.ui.graphics.ClipOp.Difference) { drawDoor(dl, ft, doorW, fb - ft, t, spec, o, calm) }
                } else {
                    drawDoor(dl, ft, doorW, fb - ft, t, spec, o, calm)
                }
            }
        }

        // تلميح بعد خمول: ثقب المفتاح ينبض على الباب يدعو إلى لمسه
        val hint = if (calm || done || held) 0f else IdleHint.strength(timeMs, lastAct, 9000L)
        if (hint > 0f) {
            val kc = Offset(w * 0.5f, h * 0.45f)
            drawCircle(Color(0xFFFFE066).copy(alpha = 0.55f * hint), w * (0.07f + 0.02f * hint), kc, style = Stroke(w * 0.008f))
            drawCircle(Color(0xFFFFE066).copy(alpha = 0.25f * hint), w * 0.045f, kc)
        }
    }
}

/** الباب الخشبي بأربع لوحات ومقبض نحاسي ومفصلات. */
private fun DrawScope.drawDoor(l: Float, t: Float, w: Float, h: Float, time: Float, spec: PeepholeSpec, open: Float, calm: Boolean) {
    drawRect(Brush.horizontalGradient(listOf(Color(0xFF8B5A33), Color(0xFFA06B3E), Color(0xFF8B5A33)), l, l + w), Offset(l, t), Size(w, h))
    // عروق خشب
    for (i in 0 until 7) {
        val x = l + w * (0.08f + i * 0.14f)
        drawLine(Color(0x22000000), Offset(x, t), Offset(x + w * 0.01f, t + h), strokeWidth = w * 0.004f)
    }
    val pw = w * 0.34f; val ph = h * 0.22f
    for (r in 0 until 2) for (c in 0 until 2) {
        val px = l + w * 0.10f + c * (pw + w * 0.12f)
        val py = t + h * 0.07f + r * (ph + h * 0.06f) + (if (r == 1) h * 0.34f else 0f)
        drawRoundRect(Color(0xFF7A4B28), Offset(px, py), Size(pw, ph), CornerRadius(w * 0.02f))
        drawRoundRect(Color(0x33FFFFFF), Offset(px + w * 0.01f, py + w * 0.01f), Size(pw - w * 0.02f, ph - w * 0.02f), CornerRadius(w * 0.015f), style = Stroke(w * 0.006f))
    }
    // مقبض نحاسي ولوحة مفتاح
    val kc = Offset(l + w * 0.82f, t + h * 0.57f)
    drawRoundRect(Color(0xFFD4A84F), Offset(kc.x - w * 0.045f, kc.y - h * 0.045f), Size(w * 0.09f, h * 0.15f), CornerRadius(w * 0.04f))
    drawCircle(Color(0xFFF2D27A), w * 0.055f, kc)
    drawCircle(Color(0xFFB9852F), w * 0.055f, kc, style = Stroke(w * 0.008f))
    drawCircle(Color.White.copy(alpha = 0.6f), w * 0.015f, Offset(kc.x - w * 0.02f, kc.y - w * 0.02f))
    // ثقب المفتاح
    val kh = Offset(kc.x, kc.y + h * 0.075f)
    drawCircle(Color(0xFF2B1A0E), w * 0.014f, kh)
    drawRect(Color(0xFF2B1A0E), Offset(kh.x - w * 0.006f, kh.y), Size(w * 0.012f, h * 0.022f))
    // مفصلات على اليسار
    for (hy in listOf(0.12f, 0.50f, 0.86f)) {
        drawRoundRect(Color(0xFF3A3A44), Offset(l, t + h * hy - h * 0.03f), Size(w * 0.05f, h * 0.06f), CornerRadius(w * 0.01f))
        drawCircle(Color(0xFF7C7C88), w * 0.006f, Offset(l + w * 0.025f, t + h * hy))
    }
}

/** الغرفة خلف الباب: جدار داكن، لوح خطّافات، ساعة، لوحة، نبتة. تُرسم داخل [r]. */
private fun DrawScope.drawRoomBehind(
    r: Rect, time: Float, spec: PeepholeSpec, bright: Float, calm: Boolean,
    decoy: Int, decoyAt: Long, nowMs: Long, openLit: Boolean, solved: Boolean,
) {
    val w = r.width
    val h = r.height
    fun px(nx: Double) = (nx * size.width).toFloat()
    fun py(ny: Double) = (ny * size.height).toFloat()
    // جدار وأرضية
    drawRect(Brush.verticalGradient(listOf(Color(0xFF254A5A), Color(0xFF1B3341)), r.top, r.bottom), r.topLeft, r.size)
    drawRect(Color(0xFF3B2A25), Offset(r.left, r.top + h * 0.80f), Size(w, h * 0.20f))
    drawRect(Color(0xFF52382F), Offset(r.left, r.top + h * 0.80f), Size(w, h * 0.012f))
    if (openLit) drawRect(Color(0xFFFFE9A8).copy(alpha = 0.18f), r.topLeft, r.size)
    // لوحة معلّقة مائلة
    rotate(-6f, Offset(px(0.28), py(0.24))) {
        drawRoundRect(Color(0xFFC9A66B), Offset(px(0.28) - w * 0.1f, py(0.24) - h * 0.05f), Size(w * 0.2f, h * 0.1f), CornerRadius(w * 0.008f))
        drawRect(Color(0xFF3E6D5A), Offset(px(0.28) - w * 0.085f, py(0.24) - h * 0.04f), Size(w * 0.17f, h * 0.08f))
        drawCircle(Color(0xFFFFD166), w * 0.016f, Offset(px(0.28) + w * 0.04f, py(0.24) - h * 0.012f))
    }
    // ساعة حائط بعقارب تتحرك
    val cc = Offset(px(0.46), py(0.18))
    drawCircle(Color(0xFFF1E6CF), w * 0.06f, cc)
    drawCircle(Color(0xFF5A4636), w * 0.06f, cc, style = Stroke(w * 0.008f))
    val sec = if (calm) 0f else time
    drawLine(Color(0xFF2B2D42), cc, Offset(cc.x + cos(sec * 0.2f - PI.toFloat() / 2) * w * 0.04f, cc.y + sin(sec * 0.2f - PI.toFloat() / 2) * w * 0.04f), strokeWidth = w * 0.005f, cap = StrokeCap.Round)
    drawLine(Color(0xFFE63946), cc, Offset(cc.x + cos(sec * 2f - PI.toFloat() / 2) * w * 0.05f, cc.y + sin(sec * 2f - PI.toFloat() / 2) * w * 0.05f), strokeWidth = w * 0.003f, cap = StrokeCap.Round)
    // نبتة في الزاوية
    val pc = Offset(px(0.22), py(0.80))
    drawRoundRect(Color(0xFFB5523B), Offset(pc.x - w * 0.05f, pc.y - h * 0.02f), Size(w * 0.10f, h * 0.075f), CornerRadius(w * 0.01f))
    for (i in 0 until 5) {
        val a = -PI.toFloat() / 2 + (i - 2) * 0.42f + (if (calm) 0f else sin(time * 1.2f + i) * 0.05f)
        drawLine(Color(0xFF3E8E5A), Offset(pc.x, pc.y - h * 0.02f), Offset(pc.x + cos(a) * h * 0.11f, pc.y - h * 0.02f + sin(a) * h * 0.11f), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
    }
    // لوح الخطّافات
    val plankY = py(spec.plankY)
    drawRoundRect(Color(0xFF6B4226), Offset(px(0.50), plankY - h * 0.012f), Size(w * 0.40f, h * 0.026f), CornerRadius(w * 0.006f))
    for (i in 0 until PeepholeSpec.HOOKS) {
        val hx = px(PeepholeLogic.hookX(i))
        val sinceDecoy = (nowMs - decoyAt).toFloat()
        val swing = if (calm) 0f else sin(time * 1.6f + i * 1.7f) * 2.2f + (if (i == decoy && sinceDecoy in 0f..900f) sin(sinceDecoy / 55f) * 16f * (1f - sinceDecoy / 900f) else 0f)
        val isKey = i == spec.keyHook
        rotate(swing, Offset(hx, plankY)) {
            drawCircle(Color(0xFFB8BCC6), w * 0.01f, Offset(hx, plankY))
            when {
                isKey -> {
                    val ky = plankY + h * 0.07f
                    drawCircle(Color(0xFFF2C14E), w * 0.028f, Offset(hx, ky), style = Stroke(w * 0.01f))
                    drawLine(Color(0xFFF2C14E), Offset(hx, ky + w * 0.028f), Offset(hx, ky + h * 0.095f), strokeWidth = w * 0.012f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFF2C14E), Offset(hx, ky + h * 0.075f), Offset(hx + w * 0.022f, ky + h * 0.075f), strokeWidth = w * 0.012f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFF2C14E), Offset(hx, ky + h * 0.095f), Offset(hx + w * 0.018f, ky + h * 0.095f), strokeWidth = w * 0.012f, cap = StrokeCap.Round)
                    if (!calm) {
                        val s = 0.5f + 0.5f * sin(time * 4f)
                        drawCircle(Color.White.copy(alpha = 0.7f * s), w * 0.008f, Offset(hx - w * 0.018f, ky - w * 0.02f))
                    }
                }
                i == (spec.keyHook + 1) % PeepholeSpec.HOOKS -> {
                    // حدوة حصان
                    val ky = plankY + h * 0.07f
                    drawArc(Color(0xFFAEB4BF), 140f, 260f, false, Offset(hx - w * 0.04f, ky - w * 0.03f), Size(w * 0.08f, w * 0.08f), style = Stroke(w * 0.014f, cap = StrokeCap.Round))
                }
                else -> {
                    // قبعة حمراء مدبّبة
                    val ky = plankY + h * 0.055f
                    drawPath(Path().apply { moveTo(hx - w * 0.04f, ky + h * 0.05f); lineTo(hx, ky - h * 0.01f); lineTo(hx + w * 0.04f, ky + h * 0.05f); close() }, Color(0xFFE63946))
                    drawRoundRect(Color(0xFFF1FAEE), Offset(hx - w * 0.045f, ky + h * 0.045f), Size(w * 0.09f, h * 0.014f), CornerRadius(w * 0.006f))
                }
            }
        }
    }
    if (solved) drawRect(Color(0xFFFFE9A8).copy(alpha = 0.12f), r.topLeft, r.size)
}
