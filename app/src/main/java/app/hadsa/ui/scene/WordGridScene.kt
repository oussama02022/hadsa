package app.hadsa.ui.scene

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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.graphics.Path
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.GridResult
import app.hadsa.domain.scene.WordGridLogic
import app.hadsa.domain.scene.WordGridSpec
import app.hadsa.ui.theme.CairoFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val WORD_COLORS = listOf(Color(0xFFFF8A65), Color(0xFF4DB6AC), Color(0xFFBA68C8), Color(0xFFFFD54F), Color(0xFF64B5F6), Color(0xFF81C784))

/**
 * «شبكة الحروف»: اسحب إصبعك على حروف متجاورة (حتى بالقطر) لتكوّن الكلمات المطلوبة.
 * أعلى الشاشة خانات الكلمات بعدد حروفها. الكلمة الخاطئة تهتزّ فقط (لا تلميح).
 */
@Composable
fun WordGridScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { WordGridSpec.from(params) }
    val aspect = ctx.level.aspect
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    var timeMs by remember(ctx.level.id) { mutableLongStateOf(0L) }
    var path by remember(ctx.level.id) { mutableStateOf(emptyList<Int>()) }
    var fingerX by remember(ctx.level.id) { mutableStateOf(0f) }
    var fingerY by remember(ctx.level.id) { mutableStateOf(0f) }
    var held by remember(ctx.level.id) { mutableStateOf(false) }
    var wrongPath by remember(ctx.level.id) { mutableStateOf(emptyList<Int>()) }
    var wrongAt by remember(ctx.level.id) { mutableLongStateOf(-10_000L) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var winAt by remember(ctx.level.id) { mutableLongStateOf(-1L) }
    val foundPaths = remember(ctx.level.id) { arrayOfNulls<List<Int>>(spec.words.size) }
    val foundAt = remember(ctx.level.id) { LongArray(spec.words.size) { -10_000L } }

    LaunchedEffect(ctx.level.id) { while (true) withFrameMillis { now -> timeMs = now } }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            awaitEachGesture {
                val down = awaitFirstDown()
                if (done) return@awaitEachGesture
                val n0 = TouchLogic.normalizedTouch(down.position.x, down.position.y, w, h) ?: return@awaitEachGesture
                held = true
                fingerX = n0.first.toFloat(); fingerY = n0.second.toFloat()
                path = WordGridLogic.extend(emptyList(), WordGridLogic.cellAt(n0.first, n0.second, aspect))
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull() ?: break
                    c.consume()
                    TouchLogic.normalizedTouch(c.position.x, c.position.y, w, h)?.let {
                        fingerX = it.first.toFloat(); fingerY = it.second.toFloat()
                        val cell = WordGridLogic.cellAt(it.first, it.second, aspect)
                        if (cell >= 0) path = if (path.isEmpty()) listOf(cell) else WordGridLogic.extend(path, cell)
                    }
                    if (!c.pressed) break
                }
                held = false
                val p = path
                path = emptyList()
                when (val r = WordGridLogic.evaluate(p, spec, foundPaths.indices.filter { foundPaths[it] != null }.toSet())) {
                    is GridResult.Found -> {
                        foundPaths[r.wordIndex] = p
                        foundAt[r.wordIndex] = timeMs
                        ctx.haptic(Proximity.HIT)
                        if (foundPaths.all { it != null }) {
                            done = true
                            winAt = timeMs
                            scope.launch {
                                delay(if (ctx.reduceMotion) 150L else 1700L)
                                ctx.solved()
                            }
                        }
                    }
                    GridResult.Wrong -> { wrongPath = p; wrongAt = timeMs }
                    GridResult.AlreadyFound, GridResult.TooShort -> Unit
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000f
        val calm = ctx.reduceMotion

        // خلفية «دفتر» ليلية دافئة
        drawRect(Brush.verticalGradient(listOf(Color(0xFF1F2A44), Color(0xFF3B2F5C))))
        for (i in 0 until 24) {
            val x = ((i * 53) % 100) / 100f * w
            val y = ((i * 29) % 100) / 100f * h
            val tw = if (calm) 0.4f else 0.25f + 0.25f * sin(t * 1.5f + i)
            drawCircle(Color.White.copy(alpha = tw), w * 0.003f, Offset(x, y))
        }

        // خانات الكلمات في أعلى الشاشة: عمودان × صفّان، من اليمين
        val cols = 2
        for ((i, word) in spec.words.withIndex()) {
            val row = i / cols
            val col = i % cols
            val pw = w * 0.42f
            val ph = h * 0.075f
            val left = w * 0.96f - pw - col * (pw + w * 0.04f) + w * 0.0f - (w * 0.0f)
            val top = h * 0.07f + row * (ph + h * 0.02f)
            val found = foundPaths[i] != null
            val k = ((timeMs - foundAt[i]) / 400f).coerceIn(0f, 1f)
            val pop = if (found && !calm) 1f + 0.12f * sin(k * PI.toFloat()) else 1f
            val cx = left + pw / 2f
            val cy = top + ph / 2f
            val sw = pw * pop
            val sh = ph * pop
            val col0 = WORD_COLORS[i % WORD_COLORS.size]
            drawRoundRect(if (found) col0 else Color(0x22FFFFFF), Offset(cx - sw / 2f, cy - sh / 2f), Size(sw, sh), CornerRadius(w * 0.02f))
            drawRoundRect(if (found) Color(0x00000000) else Color(0x55FFFFFF), Offset(cx - sw / 2f, cy - sh / 2f), Size(sw, sh), CornerRadius(w * 0.02f), style = Stroke(w * 0.003f))
            if (found) {
                val st = TextStyle(fontSize = (sh * 0.55f).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color(0xFF1F2A44), textDirection = TextDirection.Rtl)
                val laid = measurer.measure(word, st)
                drawText(laid, topLeft = Offset(cx - laid.size.width / 2f, cy - laid.size.height / 2f))
            } else {
                // مربّعات بعدد الحروف (من اليمين)
                val bs = minOf(sh * 0.5f, pw / (word.length + 1.5f))
                val gap = bs * 0.25f
                val total = word.length * bs + (word.length - 1) * gap
                for (j in 0 until word.length) {
                    val bx = cx + total / 2f - bs - j * (bs + gap)
                    drawRoundRect(Color(0x66FFFFFF), Offset(bx, cy - bs / 2f), Size(bs, bs), CornerRadius(bs * 0.2f))
                }
            }
        }

        // البلاطات
        val cellW = (WordGridLogic.CELL * w).toFloat()
        val cellH = cellW
        val foundOwner = IntArray(16) { -1 }
        for ((wi, fp) in foundPaths.withIndex()) fp?.forEach { foundOwner[it] = wi }
        val wrongK = if (calm) 0f else maxOf(0f, 1f - (timeMs - wrongAt) / 500f)
        for (cell in 0 until 16) {
            val (nx, ny) = WordGridLogic.center(cell, aspect)
            val c = Offset((nx * w).toFloat(), (ny * h).toFloat())
            val inPath = cell in path
            val inWrong = wrongK > 0f && cell in wrongPath
            val owner = foundOwner[cell]
            val shake = if (inWrong) sin((timeMs - wrongAt) / 28f) * w * 0.01f * wrongK else 0f
            // موجة الفوز: كل بلاطة تقفز بتأخير
            val winK = if (winAt >= 0) ((timeMs - winAt - cell * 55L) / 450f).coerceIn(0f, 1f) else 0f
            val lift = if (calm) 0f else sin(winK * PI.toFloat()) * cellW * 0.18f
            val breathe = if (calm || done) 0f else sin(t * 1.4f + cell * 0.7f) * cellW * 0.008f
            val sc = if (inPath) 1.08f else 1f
            val tw = cellW * sc
            val th = cellH * sc
            val tl = Offset(c.x - tw / 2f + shake, c.y - th / 2f - lift + breathe)
            drawRoundRect(Color(0x44000000), Offset(tl.x + w * 0.005f, tl.y + w * 0.01f), Size(tw, th), CornerRadius(w * 0.03f))
            val base = when {
                inWrong -> Color(0xFFFFCDD2)
                inPath -> Color(0xFFFFF59D)
                owner >= 0 -> WORD_COLORS[owner % WORD_COLORS.size]
                else -> Color(0xFFFBF3E4)
            }
            drawRoundRect(base, tl, Size(tw, th), CornerRadius(w * 0.03f))
            drawRoundRect(Color(0x33000000), tl, Size(tw, th), CornerRadius(w * 0.03f), style = Stroke(w * 0.003f))
            val st = TextStyle(fontSize = (th * 0.62f).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color(0xFF2B2D42), textDirection = TextDirection.Rtl)
            val laid = measurer.measure(spec.letters[cell], st)
            drawText(laid, topLeft = Offset(tl.x + (tw - laid.size.width) / 2f, tl.y + (th - laid.size.height) / 2f))
        }

        // خط المسار الحالي (يتبع الإصبع)
        if (path.isNotEmpty()) {
            val line = Path()
            for ((i, cell) in path.withIndex()) {
                val (nx, ny) = WordGridLogic.center(cell, aspect)
                val p = Offset((nx * w).toFloat(), (ny * h).toFloat())
                if (i == 0) line.moveTo(p.x, p.y) else line.lineTo(p.x, p.y)
            }
            if (held) line.lineTo(fingerX * w, fingerY * h)
            drawPath(line, Color(0xCCFF7043), style = Stroke(w * 0.03f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // الكلمة الجارية فوق الشبكة
            val word = WordGridLogic.wordOf(path, spec.letters)
            val st = TextStyle(fontSize = (h * 0.045f).toSp(), fontFamily = CairoFamily, fontWeight = FontWeight.Black, color = Color(0xFFFFF59D), textDirection = TextDirection.Rtl)
            val laid = measurer.measure(word, st)
            drawText(laid, topLeft = Offset(w / 2f - laid.size.width / 2f, h * 0.255f))
        }

        // احتفال: شرر يتطاير من الشبكة
        if (winAt >= 0 && !calm) {
            val k = ((timeMs - winAt) / 1500f).coerceIn(0f, 1f)
            for (i in 0 until 40) {
                val a = i * 2.399f
                val r = w * (0.1f + 0.5f * k) * (0.4f + (i % 5) * 0.15f)
                val col = WORD_COLORS[i % WORD_COLORS.size].copy(alpha = 1f - k)
                drawCircle(col, w * 0.009f, Offset(w / 2f + cos(a) * r, h * 0.6f + sin(a) * r * 0.9f - k * h * 0.08f))
            }
        }
    }
}
