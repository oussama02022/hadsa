package app.hadsa.ui.scene

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * خلفيات المشاهد بالكود: لكل مشهد مكان يناسبه، وكل غرض يقف على أرضية أو طاولة أو رف.
 * المواضع نسب من اللوحة وتطابق إحداثيات ملفات المراحل في `pack02`.
 */
object SceneRooms {
    private val ids = setOf("lamp_switch", "tilt_ball", "dialog_escape", "alarm_pillow", "mouse_door", "glass_float", "cat_order", "cat_fridge", "third_shadow", "eyes_follow", "breathing_pillow", "dark_memory")
    fun has(sceneId: String): Boolean = sceneId in ids
}

private val Wood = Color(0xFF9A5B36)
private val WoodDark = Color(0xFF5E3422)
private val WoodLight = Color(0xFFBE7A48)

@Composable
fun SceneRoom(sceneId: String) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (sceneId) {
            "lamp_switch" -> {
                room(Color(0xFF7C5A93), Color(0xFFC9A39A), floorY = 0.80f)
                // طاولة يقف عليها المصباح (سطحها يرسمه المشهد).
                val top = h * 0.30f + w * 0.196f
                legs(0.25f * w, 0.75f * w, top, h * 0.84f)
                rug(0.5f, 0.91f, 0.7f, Color(0xFF9E3F63))
            }
            "alarm_pillow" -> {
                room(Color(0xFF2F3A6E), Color(0xFF6E6FA8), floorY = 0.70f)
                nightWindow(0.08f, 0.10f, 0.34f, 0.27f)
                shelf(0.52f * w, h * 0.35f + w * 0.155f, 0.40f * w)
                bed(h * 0.78f + w * 0.03f)
            }
            "mouse_door" -> {
                room(Color(0xFF3F6B73), Color(0xFF8FB5A8), floorY = 0.59f)
                // جدار منخفض في المقدمة تسكنه فتحة الفأر.
                drawRect(Color(0xFFD9C3A0), Offset(w * 0.52f, h * 0.805f), Size(w * 0.48f, h * 0.095f))
                drawRect(WoodDark, Offset(w * 0.50f, h * 0.79f), Size(w * 0.50f, h * 0.018f))
                drawRect(Color(0x33000000), Offset(w * 0.52f, h * 0.90f), Size(w * 0.48f, h * 0.012f))
            }
            "glass_float" -> kitchen()
            "cat_order" -> {
                // الأرضية عند قاعدة الثلاجة (ارتفاعها يتبع عرض اللوحة).
                room(Color(0xFF8A5A7E), Color(0xFFE0B48E), floorY = 0.40f + 0.158f * w / h)
                // مقعد تحت النافذة تقف عليه القطة.
                val seat = h * 0.27f + h * 0.12f + w * 0.12f
                legs(0.06f * w, 0.42f * w, seat, h * 0.58f)
                drawRoundRect(WoodLight, Offset(w * 0.03f, seat), Size(w * 0.42f, h * 0.022f), CornerRadius(w * 0.01f))
            }
            "cat_fridge" -> {
                // مطبخ: الثلاجة ملاصقة للجدار (قاعدتها عند خط الأرض) والقطة على الأرضية أمامها.
                val floor = 0.66f
                drawRect(Color(0xFFBFD8D2), Offset.Zero, Size(w, h * floor))
                val tile = w / 6f
                var tx = 0f
                while (tx <= w) { drawLine(Color(0x66FFFFFF), Offset(tx, 0f), Offset(tx, h * floor), 3f); tx += tile }
                var ty = 0f
                while (ty <= h * floor) { drawLine(Color(0x66FFFFFF), Offset(0f, ty), Offset(w, ty), 3f); ty += tile }
                for (i in 0 until 3) {
                    val left = w * (0.42f + i * 0.19f)
                    drawRoundRect(WoodLight, Offset(left, h * 0.05f), Size(w * 0.17f, h * 0.15f), CornerRadius(w * 0.01f))
                    drawCircle(Color(0xFFFFD166), w * 0.009f, Offset(left + w * 0.085f, h * 0.185f))
                }
                drawRect(WoodDark, Offset(0f, h * floor - h * 0.012f), Size(w, h * 0.012f))
                drawRect(Brush.verticalGradient(listOf(Color(0xFFC9A57C), Color(0xFF9A7650)), startY = h * floor, endY = h), Offset(0f, h * floor), Size(w, h * (1f - floor)))
                var fy = h * floor
                var step = h * 0.04f
                while (fy < h) { drawLine(Color(0x33301508), Offset(0f, fy), Offset(w, fy), 3f); fy += step; step *= 1.2f }
            }
            "third_shadow" -> {
                // غرفة خافتة: النافذة على الجدار، والأرض تستقبل الظلال.
                room(Color(0xFF2B2B4A), Color(0xFF55486E), floorY = 0.46f)
                rug(0.5f, 0.70f, 0.55f, Color(0xFF7A3F5E))
            }
            "eyes_follow" -> {
                // رواق لوحات: جدار عنابي بإطار خشبي أسفله.
                room(Color(0xFF4A2234), Color(0xFF7E4152), floorY = 0.86f)
                drawRect(Color(0x33000000), Offset(0f, h * 0.70f), Size(w, h * 0.16f))
                drawRect(WoodDark, Offset(0f, h * 0.70f), Size(w, h * 0.012f))
                rug(0.5f, 0.94f, 0.9f, Color(0xFF2F4B7A))
            }
            "breathing_pillow" -> {
                // غرفة نوم: الوسائد الأربع على سرير كبير.
                room(Color(0xFF2F3A6E), Color(0xFF6E6FA8), floorY = 0.90f)
                drawRoundRect(WoodDark, Offset(w * 0.04f, h * 0.17f), Size(w * 0.92f, h * 0.14f), CornerRadius(w * 0.04f))
                drawRoundRect(Wood, Offset(w * 0.05f, h * 0.80f), Size(w * 0.90f, h * 0.06f), CornerRadius(w * 0.02f))
                drawRoundRect(Color(0xFFEFE6F5), Offset(w * 0.06f, h * 0.26f), Size(w * 0.88f, h * 0.56f), CornerRadius(w * 0.05f))
                drawRoundRect(Color(0xFF6C63C7), Offset(w * 0.06f, h * 0.72f), Size(w * 0.88f, h * 0.10f), CornerRadius(w * 0.04f))
            }
            "dark_memory" -> {
                // مكتب/قبو: جدار رمادي مزرق، المفتاح على الجدار والخزنة قرب الأرض.
                room(Color(0xFF3B3F55), Color(0xFF6B6F85), floorY = 0.84f)
                shelf(0.05f * w, h * 0.52f, 0.30f * w)
                rug(0.62f, 0.92f, 0.6f, Color(0xFF4F3A5E))
            }
            "tilt_ball" -> tray()
            "dialog_escape" -> {
                room(Color(0xFF3A5A8A), Color(0xFF8FA9C9), floorY = 0.80f)
                picture(0.12f, 0.08f, 0.28f, 0.16f)
                shelf(0.56f * w, h * 0.18f, 0.34f * w)
                rug(0.5f, 0.91f, 0.7f, Color(0xFF4F6FA8))
            }
        }
    }
}

/** جدار بخطوط خفيفة، وزرّة أسفله، وأرضية خشبية. */
private fun DrawScope.room(wallTop: Color, wallBottom: Color, floorY: Float) {
    val w = size.width
    val h = size.height
    val fy = h * floorY
    drawRect(Brush.verticalGradient(listOf(wallTop, wallBottom), endY = fy), Offset.Zero, Size(w, fy))
    for (i in 0 until 9) {
        drawRect(Color(0x0DFFFFFF), Offset(w * (0.03f + i * 0.115f), 0f), Size(w * 0.045f, fy))
    }
    drawRect(Brush.verticalGradient(listOf(Color(0xFF7A4228), Color(0xFFAD6A3E)), startY = fy, endY = h), Offset(0f, fy), Size(w, h - fy))
    var y = fy
    var step = h * 0.025f
    var row = 0
    while (y < h) {
        drawLine(Color(0x55301508), Offset(0f, y), Offset(w, y), 3f)
        val x = w * (if (row % 2 == 0) 0.3f else 0.68f)
        drawLine(Color(0x55301508), Offset(x, y), Offset(x, y + step), 3f)
        y += step
        step *= 1.22f
        row++
    }
    drawRect(WoodDark, Offset(0f, fy - h * 0.018f), Size(w, h * 0.018f))
    drawCircle(Brush.radialGradient(listOf(Color(0x33FFE3A0), Color.Transparent), center = Offset(w / 2, h * 0.25f), radius = w * 0.8f), w * 0.8f, Offset(w / 2, h * 0.25f))
}

private fun DrawScope.legs(leftX: Float, rightX: Float, top: Float, bottom: Float) {
    val t = size.width * 0.035f
    drawOval(Color(0x44000000), Offset(leftX - t, bottom - t / 2), Size(rightX - leftX + t * 2, t))
    drawRect(WoodDark, Offset(leftX - t / 2, top), Size(t, bottom - top))
    drawRect(WoodDark, Offset(rightX - t / 2, top), Size(t, bottom - top))
}

private fun DrawScope.shelf(x: Float, y: Float, width: Float) {
    val t = size.height * 0.018f
    drawRect(Color(0x33000000), Offset(x, y + t), Size(width, t * 0.6f))
    drawRoundRect(WoodLight, Offset(x, y), Size(width, t), CornerRadius(t * 0.3f))
    drawRect(WoodDark, Offset(x + width * 0.12f, y + t), Size(width * 0.06f, t * 2f))
    drawRect(WoodDark, Offset(x + width * 0.82f, y + t), Size(width * 0.06f, t * 2f))
}

private fun DrawScope.rug(cx: Float, cy: Float, width: Float, color: Color) {
    val rw = size.width * width
    val rh = size.height * 0.11f
    val tl = Offset(size.width * cx - rw / 2, size.height * cy - rh / 2)
    drawOval(color, tl, Size(rw, rh))
    drawOval(Color(0x66FFD9A0), Offset(tl.x + rw * 0.08f, tl.y + rh * 0.14f), Size(rw * 0.84f, rh * 0.72f), style = Stroke(5f))
}

private fun DrawScope.nightWindow(x: Float, y: Float, width: Float, height: Float) {
    val tl = Offset(size.width * x, size.height * y)
    val s = Size(size.width * width, size.height * height)
    val f = size.width * 0.018f
    drawRoundRect(WoodLight, Offset(tl.x - f, tl.y - f), Size(s.width + f * 2, s.height + f * 2), CornerRadius(f))
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0D1445), Color(0xFF2A3C8C)), startY = tl.y, endY = tl.y + s.height), tl, s)
    drawCircle(Color(0xFFEAF2FF), s.width * 0.13f, Offset(tl.x + s.width * 0.72f, tl.y + s.height * 0.25f))
    for ((sx, sy) in listOf(0.18f to 0.18f, 0.35f to 0.62f, 0.8f to 0.7f, 0.15f to 0.82f)) {
        drawCircle(Color.White, size.width * 0.005f, Offset(tl.x + s.width * sx, tl.y + s.height * sy))
    }
    drawRect(WoodLight, Offset(tl.x + s.width / 2 - f / 3, tl.y), Size(f * 0.66f, s.height))
    drawRect(WoodLight, Offset(tl.x, tl.y + s.height / 2 - f / 3), Size(s.width, f * 0.66f))
}

private fun DrawScope.picture(x: Float, y: Float, width: Float, height: Float) {
    val tl = Offset(size.width * x, size.height * y)
    val s = Size(size.width * width, size.height * height)
    val f = size.width * 0.018f
    drawRoundRect(WoodDark, Offset(tl.x - f, tl.y - f), Size(s.width + f * 2, s.height + f * 2), CornerRadius(f))
    drawRect(Color(0xFF9FD3F0), tl, s)
    drawOval(Color(0xFF4E8F5A), Offset(tl.x, tl.y + s.height * 0.6f), Size(s.width, s.height * 0.4f))
    drawCircle(Color(0xFFFFD166), s.width * 0.1f, Offset(tl.x + s.width * 0.75f, tl.y + s.height * 0.28f))
}

/** سرير تستقر عليه الوسادة. */
private fun DrawScope.bed(top: Float) {
    val w = size.width
    val h = size.height
    drawRoundRect(WoodDark, Offset(-w * 0.04f, top - h * 0.13f), Size(w * 0.10f, h * 0.30f), CornerRadius(w * 0.03f))
    drawRect(WoodDark, Offset(w * 0.62f, top + h * 0.09f), Size(w * 0.035f, h * 0.09f))
    drawRoundRect(Wood, Offset(0f, top + h * 0.07f), Size(w * 0.67f, h * 0.05f), CornerRadius(w * 0.02f))
    drawRoundRect(Color(0xFFEFE6F5), Offset(w * 0.02f, top), Size(w * 0.64f, h * 0.085f), CornerRadius(w * 0.04f))
    drawRoundRect(Color(0xFF6C63C7), Offset(w * 0.44f, top - h * 0.008f), Size(w * 0.23f, h * 0.11f), CornerRadius(w * 0.04f))
}

/** مطبخ: جدار بلاط، ماسورة للصنبور، وسطح عمل تقف عليه الكأس. */
private fun DrawScope.kitchen() {
    val w = size.width
    val h = size.height
    val counter = h * 0.805f
    drawRect(Color(0xFF8FC1C4), Offset.Zero, Size(w, counter))
    val tile = w / 7f
    var x = 0f
    while (x <= w) { drawLine(Color(0x66FFFFFF), Offset(x, 0f), Offset(x, counter), 4f); x += tile }
    var y = 0f
    while (y <= counter) { drawLine(Color(0x66FFFFFF), Offset(0f, y), Offset(w, y), 4f); y += tile }
    // الماسورة عند ارتفاع شفة تثبيت الصنبور.
    val pipe = h * 0.2f + w * 0.046f
    drawRoundRect(Color(0xFFB8C0CC), Offset(0f, pipe - w * 0.02f), Size(w * 0.40f, w * 0.04f), CornerRadius(w * 0.02f))
    drawRect(Color(0xFF7D8596), Offset(0f, pipe - w * 0.035f), Size(w * 0.03f, w * 0.07f))
    drawRect(Wood, Offset(0f, counter), Size(w, h - counter))
    drawRect(Color(0xFFE9DCC6), Offset(0f, counter), Size(w, h * 0.03f))
    for (i in 0 until 3) {
        val left = w * (0.03f + i * 0.325f)
        drawRoundRect(WoodLight, Offset(left, counter + h * 0.05f), Size(w * 0.29f, h * 0.13f), CornerRadius(w * 0.02f))
        drawCircle(Color(0xFFFFD166), w * 0.014f, Offset(left + w * 0.145f, counter + h * 0.08f))
    }
}

/** صينية خشبية منظورة من الأعلى للكرة. */
private fun DrawScope.tray() {
    val w = size.width
    val h = size.height
    drawRect(Brush.linearGradient(listOf(Color(0xFFC98B55), Color(0xFF9A5B36))))
    for (i in 1 until 6) {
        val x = w * i / 6f
        drawLine(Color(0x44301508), Offset(x, 0f), Offset(x, h), 4f)
    }
    val edge = w * 0.03f
    drawRect(WoodDark, Offset(edge / 2, edge / 2), Size(w - edge, h - edge), style = Stroke(edge))
}
