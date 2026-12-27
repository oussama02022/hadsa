package app.hadsa.domain.input

import kotlin.math.abs
import kotlin.math.hypot

/**
 * يحوّل أحداث الإصبع الخام (down/move/up/tick) إلى [Gesture]. بلا حالة منصة ولا ساعة:
 * الزمن يُمرَّر صراحة فيكون قابلًا للاختبار. إصبع واحد فقط.
 *
 * @param slopPx أقل مسافة تُعدّ سحبًا لا نقرة.
 * @param longPressMs مدة الضغط المطوّل.
 * @param swipeMinSpeed أقل سرعة (بكسل/ثانية) عند الرفع لتُعدّ سحبة سريعة (Swipe).
 */
class GestureRecognizer(
    private val slopPx: Float = 24f,
    private val longPressMs: Long = 450L,
    private val swipeMinSpeed: Float = 900f,
) {
    private var down = false
    private var dragging = false
    private var longFired = false
    private var sx = 0f; private var sy = 0f
    private var lx = 0f; private var ly = 0f
    private var st = 0L
    private var lt = 0L
    private var vx = 0f; private var vy = 0f

    val isActive: Boolean get() = down

    fun down(x: Float, y: Float, tMs: Long): List<Gesture> {
        down = true; dragging = false; longFired = false
        sx = x; sy = y; lx = x; ly = y; st = tMs; lt = tMs; vx = 0f; vy = 0f
        return emptyList()
    }

    fun move(x: Float, y: Float, tMs: Long): List<Gesture> {
        if (!down) return emptyList()
        val out = ArrayList<Gesture>(2)
        val dt = (tMs - lt).coerceAtLeast(1L)
        // سرعة مُنعَّمة (متوسط أسّي) لتقليل ضجيج اللمس
        vx = vx * 0.6f + ((x - lx) * 1000f / dt) * 0.4f
        vy = vy * 0.6f + ((y - ly) * 1000f / dt) * 0.4f
        if (!dragging && !longFired && hypot(x - sx, y - sy) > slopPx) {
            dragging = true
            out.add(Gesture.DragStart(sx, sy))
        }
        if (dragging) out.add(Gesture.DragMove(x, y, x - sx, y - sy))
        lx = x; ly = y; lt = tMs
        return out
    }

    /** يُستدعى كل إطار؛ يطلق الضغط المطوّل إن انقضت مدته دون حركة. */
    fun tick(tMs: Long): List<Gesture> {
        if (down && !dragging && !longFired && tMs - st >= longPressMs) {
            longFired = true
            return listOf(Gesture.LongPress(sx, sy))
        }
        return emptyList()
    }

    fun up(x: Float, y: Float, tMs: Long): List<Gesture> {
        if (!down) return emptyList()
        val out = ArrayList<Gesture>(2)
        down = false
        when {
            longFired -> {}
            dragging -> {
                out.add(Gesture.DragEnd(x, y))
                val speed = hypot(vx, vy)
                if (speed >= swipeMinSpeed) {
                    val dir = if (abs(vx) >= abs(vy)) {
                        if (vx > 0) SwipeDir.Right else SwipeDir.Left
                    } else {
                        if (vy > 0) SwipeDir.Down else SwipeDir.Up
                    }
                    out.add(Gesture.Swipe(dir, speed))
                }
            }
            else -> out.add(Gesture.Tap(sx, sy))
        }
        dragging = false
        return out
    }

    /** يلغي الإيماءة الجارية (مثلًا عند ظهور نافذة) دون إطلاق شيء. */
    fun cancel() { down = false; dragging = false; longFired = false }
}
