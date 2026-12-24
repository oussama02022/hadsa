package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** معاملات «العين تتبعك»: خمس لوحات، إحداها فقط عيناها تتبعان الإصبع. */
data class EyesFollowSpec(val tracker: Int, val frameRadius: Double, val near: Double) {
    companion object {
        const val COUNT = 5
        fun from(p: SceneParams) = EyesFollowSpec(
            tracker = p.int("tracker", 3).coerceIn(0, COUNT - 1),
            frameRadius = p.double("frameRadius", 0.13),
            near = p.double("near", 0.5),
        )
    }
}

object EyesFollowLogic {
    /** مراكز اللوحات: ثلاث في الصف العلوي واثنتان في السفلي. */
    private val centers = listOf(
        0.2 to 0.28, 0.5 to 0.24, 0.8 to 0.28,
        0.33 to 0.60, 0.67 to 0.60,
    )

    fun center(i: Int): Pair<Double, Double> = centers[i]

    /** اللوحة تحت اللمسة أو -1. */
    fun frameAt(x: Double, y: Double, s: EyesFollowSpec, aspect: Double): Int {
        var best = -1
        var bestD = Double.MAX_VALUE
        for (i in 0 until EyesFollowSpec.COUNT) {
            val c = centers[i]
            val d = TouchLogic.distance(x, y, c.first, c.second, aspect)
            if (d <= s.frameRadius && d < bestD) { best = i; bestD = d }
        }
        return best
    }

    /** اتجاه البؤبؤ (-1..1 لكل محور): المتتبّعة تنظر للإصبع، والبقية لها نظرة ثابتة مختلفة. */
    fun pupil(i: Int, s: EyesFollowSpec, touchX: Double?, touchY: Double?, aspect: Double): Pair<Double, Double> {
        if (i == s.tracker) {
            if (touchX == null || touchY == null) return 0.0 to 0.0
            val c = centers[i]
            val dx = (touchX - c.first) * aspect
            val dy = touchY - c.second
            val len = hypot(dx, dy)
            if (len < 1e-6) return 0.0 to 0.0
            val k = (len / 0.25).coerceAtMost(1.0)
            return dx / len * k to dy / len * k
        }
        // نظرات ثابتة موزّعة بزوايا مختلفة، إحداها للأمام.
        val angle = i * 1.3 + 0.4
        val amp = if (i % 2 == 0) 0.0 else 0.7
        return cos(angle) * amp to sin(angle) * amp
    }

    /** هل مالت نظرة هذه اللوحة بين لمستين مختلفتين؟ (تُظهر أنها تتبّع). */
    fun reacts(i: Int, s: EyesFollowSpec, a: Pair<Double, Double>, b: Pair<Double, Double>, aspect: Double): Boolean =
        pupil(i, s, a.first, a.second, aspect) != pupil(i, s, b.first, b.second, aspect)

    fun nearness(hitIndex: Int, s: EyesFollowSpec): Float = when {
        hitIndex == s.tracker -> 1f
        hitIndex >= 0 -> 0.45f
        else -> 0.2f
    }
}
