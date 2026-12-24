package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/**
 * «الوسادة الثقيلة»: خمس وسائد في صف. الخفيفة تتبع الإصبع كاملاً ولا تخفي شيئاً،
 * والثقيلة تتحرك بجزء من حركة الإصبع (مطاطية) فتحتاج سحباً طويلاً. إن لم تصل إلى [revealDist]
 * ارتدّت عند رفع الإصبع. المفتاح تحتها؛ لمسه بعد كشفه يحلّ المرحلة.
 * الإحداثيات نسب من العرض (y بنسبة الارتفاع وتُقاس بـ aspect).
 */
data class HeavyPillowSpec(
    val xs: List<Double>,
    val y: Double,
    val radius: Double,
    val heavy: Int,
    val ratio: Double,
    val revealDist: Double,
    val keyRadius: Double,
) {
    companion object {
        fun from(p: SceneParams): HeavyPillowSpec {
            val xs = p.string("xs", "0.14,0.32,0.5,0.68,0.86").split(",").mapNotNull { it.trim().toDoubleOrNull() }
                .ifEmpty { listOf(0.5) }
            return HeavyPillowSpec(
                xs = xs,
                y = p.double("y", 0.55),
                radius = p.double("radius", 0.09),
                heavy = p.int("heavy", 2).coerceIn(0, xs.size - 1),
                ratio = p.double("ratio", 0.3).coerceIn(0.05, 1.0),
                revealDist = p.double("revealDist", 0.2),
                keyRadius = p.double("keyRadius", 0.06),
            )
        }
    }
}

object HeavyPillowLogic {
    /** فهرس الوسادة المُلمَسة (العليا أولاً: ذات الفهرس الأكبر) أو -1. [offsets] إزاحات حالية (dx, dy) لكل وسادة. */
    fun hit(x: Double, y: Double, spec: HeavyPillowSpec, offsets: List<Pair<Double, Double>>, aspect: Double): Int {
        for (i in spec.xs.indices.reversed()) {
            val o = offsets.getOrNull(i) ?: (0.0 to 0.0)
            if (TouchLogic.distance(x, y, spec.xs[i] + o.first, spec.y + o.second, aspect) <= spec.radius) return i
        }
        return -1
    }

    /** إزاحة الوسادة من إزاحة الإصبع: الثقيلة تتناسب بـ [HeavyPillowSpec.ratio]. */
    fun offsetFor(index: Int, fingerDx: Double, fingerDy: Double, spec: HeavyPillowSpec): Pair<Double, Double> {
        val k = if (index == spec.heavy) spec.ratio else 1.0
        return fingerDx * k to fingerDy * k
    }

    fun length(o: Pair<Double, Double>, aspect: Double): Double = kotlin.math.hypot(o.first, o.second / aspect)

    /** هل أُزيحت الثقيلة بما يكفي لتبقى مكشوفة؟ */
    fun revealed(heavyOffset: Pair<Double, Double>, spec: HeavyPillowSpec, aspect: Double): Boolean =
        length(heavyOffset, aspect) >= spec.revealDist

    /** لمس المفتاح (تحت مكان الوسادة الثقيلة الأصلي). */
    fun keyHit(x: Double, y: Double, spec: HeavyPillowSpec, aspect: Double): Boolean =
        TouchLogic.distance(x, y, spec.xs[spec.heavy], spec.y, aspect) <= spec.keyRadius * 1.6

    /** قرب الحل: تقدّم سحب الثقيلة حتى 0.9، والكشف 0.95. */
    fun nearness(heavyOffset: Pair<Double, Double>, spec: HeavyPillowSpec, aspect: Double): Float {
        val f = (length(heavyOffset, aspect) / spec.revealDist).coerceIn(0.0, 1.0)
        return (f * (if (f >= 1.0) 0.95 else 0.9)).toFloat()
    }
}
