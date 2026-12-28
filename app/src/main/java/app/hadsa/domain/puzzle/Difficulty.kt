package app.hadsa.domain.puzzle

import kotlin.math.ln

/**
 * وصف رقمي للغز يستخرجه مؤلف المرحلة أو أداة (لا يخص آلية بعينها).
 * @param minSteps أقل عدد خطوات استدلال/إدخال للحل.
 * @param branching متوسط الخيارات أمام اللاعب في كل خطوة (≥1).
 * @param traps عدد الفخاخ المعقولة (خيارات تبدو صحيحة وليست كذلك).
 * @param randomRate نسبة نجاح اللمس العشوائي من FairnessGate (0..1).
 */
data class PuzzleProfile(
    val id: String,
    val minSteps: Int,
    val branching: Double,
    val traps: Int = 0,
    val randomRate: Double = 0.0,
) {
    init {
        require(minSteps >= 1 && branching >= 1.0 && traps >= 0 && randomRate in 0.0..1.0)
    }
}

object Difficulty {
    /** حجم فضاء البحث بالبتّات: خطوات × log2(خيارات). */
    fun searchBits(p: PuzzleProfile): Double = p.minSteps * ln(p.branching) / ln(2.0)

    /**
     * درجة 0..100: فضاء البحث (حتى 60) + الفخاخ (حتى 25) + ندرة النجاح العشوائي (حتى 15).
     * مقياس تقريبي للترتيب والمقارنة، لا حكم نهائي: يعايره المالك بالتجربة على أشخاص.
     */
    fun score(p: PuzzleProfile): Int {
        val search = (searchBits(p) * 4.0).coerceAtMost(60.0)
        val trap = (p.traps * 6.0).coerceAtMost(25.0)
        val rare = (1.0 - p.randomRate / 0.02).coerceIn(0.0, 1.0) * 15.0
        return (search + trap + rare).toInt().coerceIn(0, 100)
    }

    data class Violation(val index: Int, val id: String, val score: Int, val previous: Int)

    /**
     * يفحص منحنى مراحل متتالية: الدرجة يجب ألا تقل عن السابقة بأكثر من [tolerance].
     * يرجع قائمة المخالفات (فارغة = المنحنى سليم).
     */
    fun checkCurve(profiles: List<PuzzleProfile>, tolerance: Int = 0): List<Violation> {
        val out = mutableListOf<Violation>()
        var prev: Int? = null
        profiles.forEachIndexed { i, p ->
            val s = score(p)
            if (prev != null && s < prev!! - tolerance) out += Violation(i, p.id, s, prev!!)
            prev = s
        }
        return out
    }
}
