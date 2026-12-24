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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.IdleHint
import app.hadsa.domain.scene.SunsetRoomLogic
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.abs
import kotlin.math.sin
import app.hadsa.domain.scene.SunsetRoomSpec
import kotlinx.coroutines.launch

/**
 * «أطفئ الغرفة»: لا مفتاح كهرباء. الضوء يأتي من الشمس خلف النافذة، فاسحبها إلى ما وراء الأفق.
 * المصباح خدعة: لمسه يشعله فيزيد الضوء، وعليه أن يبقى مطفأً.
 */
@Composable
fun SunsetRoomScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { SunsetRoomSpec.from(params) }
    val aspect = ctx.level.aspect
    val scope = rememberCoroutineScope()
    var sx by remember(ctx.level.id) { mutableFloatStateOf(spec.sunStartX.toFloat()) }
    var sy by remember(ctx.level.id) { mutableFloatStateOf(spec.sunStartY.toFloat()) }
    var lampOn by remember(ctx.level.id) { mutableStateOf(false) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val fin = remember(ctx.level.id) { Animatable(0f) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var lastAct by remember(ctx.level.id) { mutableLongStateOf(0L) }

    fun check() {
        val s = sy.toDouble()
        ctx.reportNearness(SunsetRoomLogic.nearness(s, lampOn, spec))
        if (!done && SunsetRoomLogic.solved(s, lampOn, spec)) {
            done = true
            scope.launch {
                ctx.haptic(Proximity.HIT)
                fin.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 700))
                ctx.solved()
            }
        }
    }

    LaunchedEffect(ctx.level.id, ctx.reduceMotion) {
        if (ctx.reduceMotion) return@LaunchedEffect
        while (!done) withFrameMillis { timeMs = it }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                lastAct = timeMs
                if (done) return@awaitEachGesture
                val n = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h) ?: return@awaitEachGesture
                if (SunsetRoomLogic.hitsSun(n.first, n.second, sx.toDouble(), sy.toDouble(), spec, aspect)) {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull() ?: break
                        if (!c.pressed) break
                        c.consume()
                        val cur = TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h) ?: continue
                        val (nx, ny) = SunsetRoomLogic.clampSun(cur.first, cur.second, spec)
                        sx = nx.toFloat(); sy = ny.toFloat()
                        check()
                        if (done) return@awaitEachGesture
                    }
                } else if (SunsetRoomLogic.hitsLamp(n.first, n.second, spec, aspect)) {
                    lampOn = !lampOn
                    ctx.haptic(if (lampOn) Proximity.NEAR else Proximity.CLOSE)
                    check()
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val sunY = sy.toDouble()
        val prog = SunsetRoomLogic.setProgress(sunY, spec).toFloat()
        val bright = SunsetRoomLogic.brightness(sunY, lampOn, spec).toFloat()
        val night = if (SunsetRoomLogic.sunDown(sunY, spec)) 1f else prog * 0.5f

        // جدار الغرفة
        drawRect(lerp(Color(0xFF1B1F3B), Color(0xFFF1DDB4), bright))
        // أرضية
        val floorY = h * 0.78f
        drawRect(lerp(Color(0xFF241E2E), Color(0xFFB07A4B), bright), Offset(0f, floorY), Size(w, h - floorY))
        // النافذة
        val wl = (spec.winLeft * w).toFloat(); val wt = (spec.winTop * h).toFloat()
        val wr = (spec.winRight * w).toFloat(); val wb = (spec.winBottom * h).toFloat()
        val hy = (spec.horizonY * h).toFloat()
        clipRect(wl, wt, wr, wb) {
            val dayTop = Color(0xFF63C5FF); val dayBot = Color(0xFFBFEBFF)
            val duskTop = Color(0xFFFF8F5B); val duskBot = Color(0xFFFFD58A)
            val nightTop = Color(0xFF0B1030); val nightBot = Color(0xFF2B2F6B)
            val a = (prog * 1.4f).coerceIn(0f, 1f)
            val b = ((prog - 0.7f) / 0.3f).coerceIn(0f, 1f).let { if (SunsetRoomLogic.sunDown(sunY, spec)) 1f else it }
            val top = lerp(lerp(dayTop, duskTop, a), nightTop, b)
            val bot = lerp(lerp(dayBot, duskBot, a), nightBot, b)
            drawRect(Brush.verticalGradient(listOf(top, bot), wt, hy), Offset(wl, wt), Size(wr - wl, wb - wt))
            // نجوم عند الليل
            if (b > 0.2f) for (i in 0 until 14) {
                val fx = ((i * 0.618f) % 1f); val fy = ((i * 0.377f) % 1f)
                drawCircle(Color.White.copy(alpha = b), w * 0.004f, Offset(wl + fx * (wr - wl), wt + fy * (hy - wt) * 0.9f))
            }
            // الشمس
            val sc = Offset(sx * w, sy * h)
            val sr = (spec.sunRadius * w).toFloat()
            drawCircle(Brush.radialGradient(listOf(Color(0x88FFE066), Color.Transparent), sc, sr * 2.6f), sr * 2.6f, sc)
            drawCircle(Color(0xFFFFC53D), sr, sc)
            // التلال تغطي الشمس عند الغروب
            drawRect(lerp(Color(0xFF4C8C4A), Color(0xFF12201A), night), Offset(wl, hy), Size(wr - wl, wb - hy))
        }
        // إطار النافذة وستائر
        val frame = Color(0xFF8A5A34)
        val fw = w * 0.012f
        drawRoundRect(frame, Offset(wl - fw, wt - fw), Size(wr - wl + 2 * fw, wb - wt + 2 * fw), CornerRadius(w * 0.01f), style = androidx.compose.ui.graphics.drawscope.Stroke(fw * 2))
        drawRect(frame, Offset((wl + wr) / 2f - fw / 2f, wt), Size(fw, wb - wt))
        drawRect(frame, Offset(wl, (wt + wb) / 2f - fw / 2f), Size(wr - wl, fw))
        val curtain = lerp(Color(0xFF2A2250), Color(0xFFB9465C), bright)
        drawRect(curtain, Offset(wl - w * 0.07f, wt - fw), Size(w * 0.06f, wb - wt + w * 0.1f))
        drawRect(curtain, Offset(wr + w * 0.01f, wt - fw), Size(w * 0.06f, wb - wt + w * 0.1f))

        // بقعة ضوء الشمس على الأرض: قرينة عادلة بأن الشمس هي مصدر الضوء، وتخفت مع غروبها
        val patch = (1f - prog) * 0.42f
        if (patch > 0.01f) {
            val dx = (0.5f - sx) * w * 0.5f
            drawPath(Path().apply {
                moveTo(wl + dx, floorY); lineTo(wr + dx, floorY)
                lineTo(wr + dx + w * 0.10f, h); lineTo(wl + dx + w * 0.10f, h); close()
            }, Color(0xFFFFE9A8).copy(alpha = patch))
        }
        // طاولة ومصباح
        val lx = (spec.lampX * w).toFloat(); val ly = (spec.lampY * h).toFloat()
        val tableTop = ly + w * 0.10f
        drawRoundRect(lerp(Color(0xFF3A2A2A), Color(0xFF7D5233), bright), Offset(lx - w * 0.17f, tableTop), Size(w * 0.34f, h * 0.025f), CornerRadius(w * 0.01f))
        drawRect(lerp(Color(0xFF2E2222), Color(0xFF6A4529), bright), Offset(lx - w * 0.14f, tableTop), Size(w * 0.025f, floorY + h * 0.06f - tableTop))
        drawRect(lerp(Color(0xFF2E2222), Color(0xFF6A4529), bright), Offset(lx + w * 0.115f, tableTop), Size(w * 0.025f, floorY + h * 0.06f - tableTop))
        if (lampOn) drawCircle(Brush.radialGradient(listOf(Color(0xAAFFE9A0), Color.Transparent), Offset(lx, ly), w * 0.34f), w * 0.34f, Offset(lx, ly))
        drawRect(Color(0xFF7A6A5A), Offset(lx - w * 0.008f, ly + w * 0.01f), Size(w * 0.016f, w * 0.09f))
        drawRoundRect(Color(0xFF7A6A5A), Offset(lx - w * 0.04f, tableTop - w * 0.015f), Size(w * 0.08f, w * 0.015f), CornerRadius(w * 0.005f))
        val shade = Path().apply {
            moveTo(lx - w * 0.05f, ly + w * 0.015f); lineTo(lx + w * 0.05f, ly + w * 0.015f)
            lineTo(lx + w * 0.032f, ly - w * 0.045f); lineTo(lx - w * 0.032f, ly - w * 0.045f); close()
        }
        drawPath(shade, if (lampOn) Color(0xFFFFE08A) else Color(0xFFD9C8A0))
        // تلميح بعد خمول: حلقة تنبض حول الشمس
        val hint = if (ctx.reduceMotion || done || SunsetRoomLogic.sunDown(sunY, spec)) 0f else IdleHint.strength(timeMs, lastAct, 10000L)
        if (hint > 0f) drawCircle(Color.White.copy(alpha = 0.8f * hint), (spec.sunRadius * w).toFloat() * (1.5f + 0.35f * hint), Offset(sx * w, sy * h), style = Stroke(w * 0.006f))
        // ستار ليل فوق كل شيء عند الغروب
        drawRect(Color(0xFF050818).copy(alpha = 0.35f * night * (1f - 0.5f * fin.value)))
    }
}
