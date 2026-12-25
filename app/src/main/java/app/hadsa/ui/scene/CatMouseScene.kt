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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.CatMouseLogic
import app.hadsa.domain.scene.CatMouseSpec
import app.hadsa.domain.scene.CatPhase
import app.hadsa.domain.scene.CatState
import app.hadsa.domain.scene.IdleHint
import app.hadsa.domain.scene.KeyTap
import app.hadsa.ui.theme.CairoFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * «القط والفأر»: قطّ نائم على المفتاح في غرفة دافئة. أمسك الفأر واسحبه ليلاحقه القط،
 * وأفلته بعيداً؛ فيلعب القط به نحو ثانيتين قبل أن يعود وينام. المس المفتاح في تلك الفرصة.
 * (الخلفية من مكتبة الفن عبر `bg` والأغراض مصدّرة من `art/library/props`.)
 */
@Composable
fun CatMouseScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { CatMouseSpec.from(params) }
    val aspect = ctx.level.aspect
    val catSleep = ImageBitmap.imageResource(R.drawable.prop_cat_sleep)
    val catSit = ImageBitmap.imageResource(R.drawable.prop_cat_sit)
    val mouseImg = ImageBitmap.imageResource(R.drawable.prop_mouse)
    val keyImg = ImageBitmap.imageResource(R.drawable.prop_key_old)
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()

    var cat by remember(ctx.level.id) { mutableStateOf(CatMouseLogic.start(spec)) }
    var mx by remember(ctx.level.id) { mutableFloatStateOf(spec.mouseX.toFloat()) }
    var my by remember(ctx.level.id) { mutableFloatStateOf(spec.mouseY.toFloat()) }
    var held by remember(ctx.level.id) { mutableStateOf(false) }
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var lastAct by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var swipeAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var pounceAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    val keyFly = remember(ctx.level.id) { Animatable(0f) }

    LaunchedEffect(ctx.level.id) {
        var prev = 0L
        while (true) withFrameMillis { now ->
            val dt = if (prev == 0L) 16L else (now - prev).coerceIn(1L, 64L)
            prev = now
            timeMs = now
            val before = cat.phase
            cat = CatMouseLogic.step(cat, dt / 1000.0, mx.toDouble(), my.toDouble(), spec, aspect)
            if (before != CatPhase.Playing && cat.phase == CatPhase.Playing) { pounceAt = now; held = false }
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
                val onKey = TouchLogic.distance(n0.first, n0.second, spec.keyX, spec.keyY, aspect) <= 0.09
                val onMouse = TouchLogic.distance(n0.first, n0.second, mx.toDouble(), my.toDouble(), aspect) <= 0.09
                if (onMouse && CatMouseLogic.canGrab(cat)) {
                    cat = CatMouseLogic.grabMouse(cat)
                    held = true
                    val offX = mx - n0.first.toFloat()
                    val offY = my - n0.second.toFloat()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull() ?: break
                        c.consume()
                        TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h)?.let {
                            if (held) {
                                mx = (it.first.toFloat() + offX).coerceIn(0.07f, 0.93f)
                                my = (it.second.toFloat() + offY).coerceIn(0.62f, 0.94f)
                            }
                        }
                        lastAct = timeMs
                        if (!c.pressed) break
                    }
                    held = false
                    return@awaitEachGesture
                }
                if (onKey) {
                    when (CatMouseLogic.keyTap(cat, spec, aspect)) {
                        KeyTap.Taken -> {
                            done = true
                            ctx.haptic(Proximity.HIT)
                            scope.launch {
                                keyFly.animateTo(1f, tween(if (ctx.reduceMotion) 80 else 1300, easing = FastOutSlowInEasing))
                                ctx.solved()
                            }
                        }
                        KeyTap.Swiped -> swipeAt = timeMs
                    }
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000f
        val calm = ctx.reduceMotion
        val fly = FastOutSlowInEasing.transform(keyFly.value)

        // نجوم النافذة تومض، وغبار يطفو في ضوء المصباح
        if (!calm) {
            for (i in 0 until 7) {
                val sx = w * (0.37f + 0.26f * ((i * 37) % 10) / 10f)
                val sy = h * (0.19f + 0.20f * ((i * 53) % 10) / 10f)
                val a = 0.25f + 0.55f * (0.5f + 0.5f * sin(t * 2.1f + i * 1.7f))
                drawCircle(Color.White.copy(alpha = a), w * 0.004f, Offset(sx, sy))
            }
            for (i in 0 until 12) {
                val px = ((i * 71) % 100) / 100f * w + sin(t * 0.5f + i) * w * 0.02f
                val py = (((i * 43) % 100) / 100f * 0.7f + 0.05f + (t * 0.01f * (1 + i % 3)) % 0.3f) * h
                drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.22f), w * 0.0035f, Offset(px, py))
            }
        }

        val kx = (spec.keyX * w).toFloat()
        val ky = (spec.keyY * h).toFloat()
        val catPx = (cat.catX * w).toFloat()
        val catPy = (cat.catY * h).toFloat()
        val covered = CatMouseLogic.covers(cat, spec, aspect)

        // المفتاح تحت القط: يلمع حين ينكشف
        if (!done || fly < 1f) {
            val kw = w * 0.10f
            val lift = fly * h * 0.30f
            val kyDraw = ky - lift + (if (covered || calm) 0f else sin(t * 3f) * h * 0.004f)
            val kScale = 1f + fly * 1.8f
            val rot = fly * 720f
            if (!covered) drawCircle(Brush.radialGradient(listOf(Color(0x88FFE066), Color.Transparent), Offset(kx, kyDraw), kw), kw, Offset(kx, kyDraw))
            drawSprite(keyImg, kx + fly * (w * 0.5f - kx), kyDraw, kw * kScale, rot, 1f, 1f, 1f - 0.0f * fly)
            if (!covered && !calm) for (i in 0 until 3) {
                val a = t * 2f + i * 2.1f
                val tw = 0.5f + 0.5f * sin(a * 2f)
                val sx = kx + cos(a) * kw * 0.7f
                val sy = kyDraw + sin(a) * kw * 0.7f
                drawLine(Color.White.copy(alpha = tw), Offset(sx - w * 0.012f, sy), Offset(sx + w * 0.012f, sy), w * 0.004f)
                drawLine(Color.White.copy(alpha = tw), Offset(sx, sy - w * 0.012f), Offset(sx, sy + w * 0.012f), w * 0.004f)
            }
        }
        if (fly > 0f) for (i in 0 until 14) {
            val a = i * 2.399f + t * 2f
            val r = w * (0.05f + 0.22f * fly)
            drawCircle(Color(0xFFFFE066).copy(alpha = 1f - fly * 0.8f), w * 0.008f, Offset(w * 0.5f + cos(a) * r, ky - fly * h * 0.30f + sin(a) * r))
        }

        // الفأر
        val mPx = mx * w
        val mPy = my * h
        val playing = cat.phase == CatPhase.Playing
        val mouseW = w * 0.115f
        val hop = if (calm || held || playing || done) 0f else {
            val hint = IdleHint.strength(timeMs, lastAct, 12000L)
            abs(sin(t * 9f)) * h * 0.02f * hint
        }
        val wig = when {
            held -> sin(t * 18f) * 6f
            playing -> sin(t * 30f) * 8f
            else -> 0f
        }
        val breathe = if (calm) 1f else 1f + 0.02f * sin(t * 3f)
        val lifted = if (held) -h * 0.02f else 0f
        drawOval(Color(0x44000000), Offset(mPx - mouseW * 0.4f, mPy + mouseW * 0.38f), Size(mouseW * 0.8f, mouseW * 0.18f))
        drawSprite(mouseImg, mPx, mPy + lifted - hop, mouseW, wig, 1f, breathe, 1f)

        // القط
        val catW = if (cat.phase == CatPhase.Asleep) w * 0.28f else w * 0.20f
        val moving = cat.phase == CatPhase.Chasing || cat.phase == CatPhase.Returning
        val run = if (calm || !moving) 0f else abs(sin(t * (if (cat.phase == CatPhase.Chasing) 15f else 11f))) * h * 0.014f
        val tilt = if (moving && !calm) sin(t * 15f) * 4f else 0f
        val sinceSwipe = (timeMs - swipeAt) / 1000f
        val swipeK = if (sinceSwipe in 0f..0.6f) 1f - sinceSwipe / 0.6f else 0f
        val shakeX = if (calm) 0f else sin(sinceSwipe * 60f) * w * 0.008f * swipeK
        val pounce = (timeMs - pounceAt) / 1000f
        val squash = if (playing && !calm) 1f + 0.08f * sin(t * 12f) else 1f
        val jump = if (playing && !calm) abs(sin(t * 6f)) * h * 0.03f else 0f
        val catBreath = if (cat.phase == CatPhase.Asleep && !calm) 1f + 0.025f * sin(t * 2f) else 1f
        val sprite = if (cat.phase == CatPhase.Asleep) catSleep else catSit
        val catH = catW * sprite.height / sprite.width
        drawOval(Color(0x55000000), Offset(catPx - catW * 0.42f, catPy + catH * 0.32f), Size(catW * 0.84f, catH * 0.14f))
        drawSprite(sprite, catPx + shakeX, catPy - run - jump + (if (cat.phase == CatPhase.Asleep) h * 0.012f else 0f), catW, tilt, if (playing) 1f / squash else 1f, if (playing) squash else catBreath, 1f)

        // نوم القط: حروف z تصعد وتتلاشى
        if (cat.phase == CatPhase.Asleep && !calm && !done) {
            for (i in 0 until 3) {
                val k = ((t * 0.5f + i / 3f) % 1f)
                val zx = catPx + catW * 0.30f + k * w * 0.05f
                val zy = catPy - catH * 0.30f - k * h * 0.09f
                val st = TextStyle(fontSize = (w * (0.035f + 0.02f * k)).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 1f - k), textDirection = TextDirection.Ltr)
                drawText(measurer.measure("z", st), topLeft = Offset(zx, zy))
            }
        }
        // فقاعة هسسس عند لمس المفتاح والقط قريب
        if (swipeK > 0f) {
            val st = TextStyle(fontSize = (w * 0.05f).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color(0xFF3A1F4D).copy(alpha = swipeK), textDirection = TextDirection.Rtl)
            val laid = measurer.measure("هسسس!", st)
            val bx = catPx - laid.size.width / 2f
            val by = catPy - catH * 0.75f
            drawRoundRect(Color.White.copy(alpha = 0.9f * swipeK), Offset(bx - w * 0.02f, by - h * 0.005f), Size(laid.size.width + w * 0.04f, laid.size.height + h * 0.01f), CornerRadius(w * 0.03f))
            drawText(laid, topLeft = Offset(bx, by))
            // خدوش المخلب
            for (i in 0 until 3) {
                val ox = kx + (i - 1) * w * 0.025f
                drawLine(Color.White.copy(alpha = swipeK), Offset(ox - w * 0.015f, ky - h * 0.04f), Offset(ox + w * 0.015f, ky + h * 0.04f), w * 0.005f)
            }
        }
        // علامة ! فوق الفأر حين يمسكه القط
        if (playing && pounce < 1.2f && !calm) {
            val st = TextStyle(fontSize = (w * 0.06f).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color(0xFFFFEB3B), textDirection = TextDirection.Ltr)
            drawText(measurer.measure("!", st), topLeft = Offset(mPx + mouseW * 0.3f, mPy - mouseW * 1.0f))
        }
    }
}

private fun DrawScope.drawSprite(img: ImageBitmap, cx: Float, cy: Float, wPx: Float, rot: Float, sx: Float, sy: Float, alpha: Float) {
    val hPx = wPx * img.height / img.width
    withTransform({
        translate(cx, cy)
        rotate(rot, Offset.Zero)
        scale(sx, sy, Offset.Zero)
    }) {
        drawImage(
            img,
            dstOffset = IntOffset((-wPx / 2f).toInt(), (-hPx / 2f).toInt()),
            dstSize = IntSize(wPx.toInt(), hPx.toInt()),
            alpha = alpha,
            filterQuality = FilterQuality.Medium,
        )
    }
}
