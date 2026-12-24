package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/** معاملات «الظلام والذاكرة»: مفتاح على الجدار، وخزنة لا تُرى إلا في الومضة. */
data class DarkMemorySpec(
    val switchX: Double, val switchY: Double, val switchRadius: Double,
    val safeX: Double, val safeY: Double, val safeRadius: Double,
    val holdMs: Long, val litMs: Long, val near: Double,
) {
    companion object {
        fun from(p: SceneParams) = DarkMemorySpec(
            switchX = p.double("switchX", 0.14), switchY = p.double("switchY", 0.3), switchRadius = p.double("switchRadius", 0.11),
            safeX = p.double("safeX", 0.72), safeY = p.double("safeY", 0.68), safeRadius = p.double("safeRadius", 0.13),
            holdMs = p.int("holdMs", 600).toLong().coerceAtLeast(200L),
            litMs = p.int("litMs", 2200).toLong().coerceAtLeast(1000L),
            near = p.double("near", 0.7),
        )
    }
}

object DarkMemoryLogic {
    const val RAMP_MS = 250L
    const val FADE_MS = 500L

    fun onSwitch(x: Double, y: Double, s: DarkMemorySpec, aspect: Double): Boolean =
        TouchLogic.distance(x, y, s.switchX, s.switchY, aspect) <= s.switchRadius * 1.2

    fun onSafe(x: Double, y: Double, s: DarkMemorySpec, aspect: Double): Boolean =
        TouchLogic.distance(x, y, s.safeX, s.safeY, aspect) <= s.safeRadius

    /** هل اكتمل الضغط المطوّل فيُضاء المكان؟ */
    fun triggers(heldMs: Long, s: DarkMemorySpec): Boolean = heldMs >= s.holdMs

    /** الإضاءة 0..1 بعد `sinceMs` من الإشعال: تصاعد قصير ثم ثبات ثم خفوت. سالب = معتم. */
    fun brightness(sinceMs: Long, s: DarkMemorySpec): Float = when {
        sinceMs < 0 -> 0f
        sinceMs < RAMP_MS -> sinceMs.toFloat() / RAMP_MS
        sinceMs < s.litMs -> 1f
        sinceMs < s.litMs + FADE_MS -> 1f - (sinceMs - s.litMs).toFloat() / FADE_MS
        else -> 0f
    }

    /** لمس الخزنة يُحسب فقط في العتمة (المطلوب لمسها «في الظلام»). */
    fun canSolve(brightness: Float): Boolean = brightness < 0.15f

    fun nearness(x: Double, y: Double, s: DarkMemorySpec, aspect: Double): Float {
        if (onSafe(x, y, s, aspect)) return 1f
        val d = TouchLogic.distance(x, y, s.safeX, s.safeY, aspect)
        val span = (s.near - s.safeRadius).coerceAtLeast(1e-6)
        return (1.0 - (d - s.safeRadius) / span).coerceIn(0.0, 0.99).toFloat()
    }
}
