package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import kotlin.math.sin

/** معاملات «اخنق المنبّه». الإحداثيات نسب 0..1 من عرض اللوحة (y بنسبة الارتفاع). */
data class AlarmPillowSpec(
    val pillowX: Double,
    val pillowY: Double,
    val pillowRadius: Double,
    val alarmX: Double,
    val alarmY: Double,
    val alarmRadius: Double,
    val near: Double,
) {
    companion object {
        fun from(p: SceneParams) = AlarmPillowSpec(
            pillowX = p.double("pillowX", 0.25),
            pillowY = p.double("pillowY", 0.78),
            pillowRadius = p.double("pillowRadius", 0.17),
            alarmX = p.double("alarmX", 0.7),
            alarmY = p.double("alarmY", 0.4),
            alarmRadius = p.double("alarmRadius", 0.13),
            near = p.double("near", 0.7),
        )
    }
}

object AlarmPillowLogic {
    const val MIN_MADNESS = 0.45f
    const val MAX_MADNESS = 1f
    private const val MADNESS_STEP = 0.15f

    /** هل المنبّه أُمسك؟ (لمسة داخل دائرته). */
    fun grabs(x: Double, y: Double, ax: Double, ay: Double, s: AlarmPillowSpec, aspect: Double): Boolean =
        TouchLogic.distance(x, y, ax, ay, aspect) <= s.alarmRadius * 1.25

    /** يُكتم المنبّه حين يصير مركزه داخل دائرة الوسادة. */
    fun isMuffled(ax: Double, ay: Double, s: AlarmPillowSpec, aspect: Double): Boolean =
        TouchLogic.distance(ax, ay, s.pillowX, s.pillowY, aspect) <= s.pillowRadius

    /** القرب: 0 بعيد … 0.99 قرب الحافة، 1 داخل الوسادة. */
    fun nearness(ax: Double, ay: Double, s: AlarmPillowSpec, aspect: Double): Float {
        val d = TouchLogic.distance(ax, ay, s.pillowX, s.pillowY, aspect)
        if (d <= s.pillowRadius) return 1f
        val span = (s.near - s.pillowRadius).coerceAtLeast(1e-6)
        return (1.0 - (d - s.pillowRadius) / span).coerceIn(0.0, 0.99).toFloat()
    }

    /** كل نقرة عابرة على المنبّه تزيد جنونه (اللمس يزيده جنوناً)، حتى حدّ أعلى. */
    fun madnessAfterTap(current: Float): Float = (current + MADNESS_STEP).coerceIn(MIN_MADNESS, MAX_MADNESS)

    /** ارتجاج حتمي (بلا عشوائية ولا تخصيص): إزاحة أفقية بنسبة من [maxAmp] بحسب الزمن والجنون. */
    fun shakeX(tSeconds: Double, madness: Float, maxAmp: Double): Double =
        maxAmp * madness.coerceIn(0f, 1f) * (0.6 * sin(tSeconds * 53.0) + 0.4 * sin(tSeconds * 31.0 + 1.3))

    fun shakeY(tSeconds: Double, madness: Float, maxAmp: Double): Double =
        maxAmp * madness.coerceIn(0f, 1f) * (0.6 * sin(tSeconds * 47.0 + 0.7) + 0.4 * sin(tSeconds * 29.0))

    /** يبقي مركز المنبّه داخل اللوحة. */
    fun clamp(v: Double, margin: Double, max: Double): Double = v.coerceIn(margin, max - margin)
}
