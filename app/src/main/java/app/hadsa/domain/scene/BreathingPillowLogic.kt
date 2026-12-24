package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/** معاملات «من يتنفّس؟»: أربع وسائد بنظام 2×2، تحت إحداها قطة. */
data class BreathingPillowSpec(val catIndex: Int, val radius: Double, val holdMs: Long, val near: Double) {
    companion object {
        const val COUNT = 4
        fun from(p: SceneParams) = BreathingPillowSpec(
            catIndex = p.int("catIndex", 2).coerceIn(0, COUNT - 1),
            radius = p.double("radius", 0.17),
            holdMs = p.int("holdMs", 900).toLong().coerceAtLeast(300L),
            near = p.double("near", 0.4),
        )
    }
}

object BreathingPillowLogic {
    private val centers = listOf(0.28 to 0.38, 0.72 to 0.38, 0.28 to 0.64, 0.72 to 0.64)

    fun center(i: Int): Pair<Double, Double> = centers[i]

    /** الوسادة تحت اللمسة أو -1. */
    fun pillowAt(x: Double, y: Double, s: BreathingPillowSpec, aspect: Double): Int {
        var best = -1
        var bestD = Double.MAX_VALUE
        for (i in 0 until BreathingPillowSpec.COUNT) {
            val c = centers[i]
            val d = TouchLogic.distance(x, y, c.first, c.second, aspect)
            if (d <= s.radius && d < bestD) { best = i; bestD = d }
        }
        return best
    }

    /** تقدّم الضغط المطوّل 0..1. */
    fun progress(heldMs: Long, s: BreathingPillowSpec): Float = (heldMs.toFloat() / s.holdMs).coerceIn(0f, 1f)

    /** اهتزاز الوسادة: لا اهتزاز إلا لوسادة القطة، ويشتد مع الوقت. */
    fun tremor(index: Int, heldMs: Long, s: BreathingPillowSpec): Float =
        if (index == s.catIndex && heldMs > 0) 0.35f + 0.65f * progress(heldMs, s) else 0f

    fun revealed(index: Int, heldMs: Long, s: BreathingPillowSpec): Boolean =
        index == s.catIndex && heldMs >= s.holdMs

    /** القرب أثناء الضغط: 1 لا يُبلَّغ قبل الكشف. */
    fun nearness(index: Int, heldMs: Long, s: BreathingPillowSpec): Float = when {
        index < 0 -> 0.1f
        index != s.catIndex -> 0.2f
        revealed(index, heldMs, s) -> 1f
        else -> (0.5f + 0.49f * progress(heldMs, s)).coerceAtMost(0.99f)
    }
}
