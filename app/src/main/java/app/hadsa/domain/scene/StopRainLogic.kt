package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import kotlin.math.hypot

/**
 * «أوقف المطر»: الجملة نفسها جزء من المشهد. كلمة «المطر» قابلة للسحب؛ إبعادها عن الجملة يوقف المطر.
 * الإحداثيات نسب من العرض (y بنسبة الارتفاع، وتُحوَّل بـ aspect = عرض/ارتفاع).
 */
data class StopRainSpec(val releaseDist: Double, val maxTaps: Int, val tapRain: Double) {
    companion object {
        fun from(p: SceneParams) = StopRainSpec(
            releaseDist = p.double("releaseDist", 0.32).coerceIn(0.1, 0.9),
            maxTaps = p.int("maxTaps", 4).coerceAtLeast(0),
            tapRain = p.double("tapRain", 0.25).coerceIn(0.0, 1.0),
        )
    }
}

object StopRainLogic {
    /** بُعد الكلمة عن موضعها الأصلي بوحدة العرض. */
    fun length(dx: Double, dy: Double, aspect: Double): Double = hypot(dx, dy / aspect)

    /** تقدّم الإبعاد 0..1. */
    fun progress(dx: Double, dy: Double, spec: StopRainSpec, aspect: Double): Double =
        (length(dx, dy, aspect) / spec.releaseDist).coerceIn(0.0, 1.0)

    fun released(dx: Double, dy: Double, spec: StopRainSpec, aspect: Double): Boolean =
        length(dx, dy, aspect) >= spec.releaseDist

    /** كثافة المطر 0..2: تزيد بلمس السحابة (تضليل) وتنقص بإبعاد الكلمة. */
    fun rainLevel(progress: Double, taps: Int, spec: StopRainSpec): Double {
        val base = 1.0 + spec.tapRain * taps.coerceIn(0, spec.maxTaps)
        return (base * (1.0 - progress)).coerceAtLeast(0.0)
    }

    /** القرب: تقدّم الإبعاد، ولا يبلغ 1 قبل الحل. */
    fun nearness(progress: Double): Float = (progress * 0.95).toFloat()
}
