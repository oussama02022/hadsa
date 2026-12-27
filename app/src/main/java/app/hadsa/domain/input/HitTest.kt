package app.hadsa.domain.input

import kotlin.math.hypot
import kotlin.math.max

/** هدف قابل للّمس: مركز وحجم بالبكسل. */
data class HitTarget(val id: String, val cx: Float, val cy: Float, val w: Float, val h: Float)

object HitTest {
    /** 48dp بالبكسل لكثافة معيّنة (أقل حجم لمس موصى به). */
    fun minTouchPx(density: Float): Float = 48f * density

    /**
     * يرجع id أقرب هدف يحتوي النقطة بعد توسيعه إلى [minSizePx] على الأقل في كل بُعد.
     * عند تداخل أهداف صغيرة يفوز الأقرب مركزًا؛ ويرجع null إن لم تقع في أي هدف.
     */
    fun hit(x: Float, y: Float, targets: List<HitTarget>, minSizePx: Float): String? {
        var best: HitTarget? = null
        var bestD = Float.MAX_VALUE
        for (t in targets) {
            val hw = max(t.w, minSizePx) / 2f
            val hh = max(t.h, minSizePx) / 2f
            if (x < t.cx - hw || x > t.cx + hw || y < t.cy - hh || y > t.cy + hh) continue
            val d = hypot(x - t.cx, y - t.cy)
            if (d < bestD) { bestD = d; best = t }
        }
        return best?.id
    }
}
