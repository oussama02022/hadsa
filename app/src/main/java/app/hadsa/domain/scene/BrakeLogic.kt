package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * «زر المكابح»: نقطة تدور بسرعة على مسار دائري. ملاحقتها بالإصبع لا تنفع؛ في مركز المسار زر صغير «مكبح».
 * الحل: لمس الزر فتتوقف النقطة. أي لمسة على النقطة نفسها أو على المسار لا تحلّ.
 */
data class BrakeSpec(
    val cx: Double, val cy: Double, val orbit: Double, val dotR: Double, val buttonR: Double, val omega: Double,
) {
    companion object {
        fun from(p: SceneParams) = BrakeSpec(
            cx = p.double("cx", 0.5), cy = p.double("cy", 0.45), orbit = p.double("orbit", 0.30),
            dotR = p.double("dotR", 0.06), buttonR = p.double("buttonR", 0.07), omega = p.double("omega", 7.0),
        )
    }
}

sealed interface BrakeTap {
    object Brake : BrakeTap
    object ChasedDot : BrakeTap
    object None : BrakeTap
}

object BrakeLogic {
    /** زاوية النقطة (راديان) بعد ms من البداية؛ تتسارع في أول ثانية ثم تثبت على السرعة القصوى. */
    fun angle(spec: BrakeSpec, ms: Long): Double {
        val s = ms / 1000.0
        val ramp = 1.0
        val eased = if (s < ramp) s * s / (2 * ramp) else s - ramp / 2
        return spec.omega * eased
    }

    fun dotPos(spec: BrakeSpec, ms: Long, aspect: Double): Pair<Double, Double> = posAt(spec, angle(spec, ms), aspect)

    fun posAt(spec: BrakeSpec, a: Double, aspect: Double): Pair<Double, Double> {
        // نصف القطر بوحدة العرض؛ الرأسي يُحوَّل بالنسبة.
        return spec.cx + spec.orbit * cos(a) to spec.cy + spec.orbit * sin(a) * aspect
    }

    fun tap(x: Double, y: Double, spec: BrakeSpec, angle: Double, aspect: Double): BrakeTap {
        if (TouchLogic.distance(x, y, spec.cx, spec.cy, aspect) <= spec.buttonR) return BrakeTap.Brake
        val (dx, dy) = posAt(spec, angle, aspect)
        if (TouchLogic.distance(x, y, dx, dy, aspect) <= spec.dotR * 1.4) return BrakeTap.ChasedDot
        return BrakeTap.None
    }

    /** سرعة النقطة بوحدة العرض/ثانية: تبرّر أن الملاحقة لا تنفع. */
    fun speed(spec: BrakeSpec) = spec.omega * spec.orbit

    /** زاوية الدوران المتبقية ليهدأ الدوران بعد الضغط (تباطؤ سلس لا توقف مفاجئ). */
    fun slowdown(spec: BrakeSpec, sinceBrakeMs: Long): Double {
        val s = (sinceBrakeMs / 700.0).coerceIn(0.0, 1.0)
        return 1.0 - s * s * (3 - 2 * s)
    }

    val TWO_PI = 2 * PI
}
