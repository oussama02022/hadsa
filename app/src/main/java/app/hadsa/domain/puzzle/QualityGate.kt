package app.hadsa.domain.puzzle

import app.hadsa.domain.core.Rng

/**
 * مواصفة مرحلة للفحص الآلي قبل الدمج (docs/LEVEL_QUALITY.md): كيف نبني اللغز، وكيف يلمس لاعب عشوائي،
 * ووصفه الرقمي للصعوبة. الفحص الآلي لا يغني عن تجربة شخصين.
 */
class LevelSpec<I>(
    val id: String,
    val factory: () -> Puzzle<I>,
    val randomInput: (Rng) -> I,
    val profile: PuzzleProfile,
    val maxInputs: Int = 12,
)

data class QualityReport(val id: String, val randomRate: Double, val score: Int, val problems: List<String>) {
    val passed: Boolean get() = problems.isEmpty()
}

object QualityGate {
    /** أقل خطوات استدلال مقبولة (≥3 حسب LEVEL_QUALITY). */
    const val MIN_STEPS = 3

    fun <I> check(spec: LevelSpec<I>, runs: Int = 10_000, maxRandomRate: Double = 0.02): QualityReport {
        val problems = mutableListOf<String>()
        val fresh = spec.factory()
        if (fresh.status != PuzzleStatus.Playing) problems += "اللغز يبدأ منتهيًا"
        if (spec.profile.minSteps < MIN_STEPS) problems += "أقل من $MIN_STEPS خطوات استدلال"
        val h = fresh.hints
        if (h.ahaLine.length < 8) problems += "جملة «آها» قصيرة جدًا"
        val rep = FairnessGate.randomPlay(spec.factory, spec.randomInput, runs, spec.maxInputs, seed = spec.id.hashCode().toLong())
        if (!FairnessGate.passes(rep, maxRandomRate)) {
            problems += "يُحل باللمس العشوائي بنسبة ${"%.1f".format(rep.rate * 100)}%"
        }
        val s = Difficulty.score(spec.profile.copy(randomRate = rep.rate))
        return QualityReport(spec.id, rep.rate, s, problems)
    }

    /**
     * يفحص قائمة مراحل متتالية: كل واحدة تجتاز الفحص الفردي، ومنحنى الصعوبة لا ينزل.
     * يرجع كل التقارير ومشاكل المنحنى.
     */
    fun <I> checkSequence(specs: List<LevelSpec<I>>, tolerance: Int = 0): Pair<List<QualityReport>, List<Difficulty.Violation>> {
        val reports = specs.map { check(it) }
        val profiles = specs.zip(reports).map { (sp, r) -> sp.profile.copy(randomRate = r.randomRate) }
        return reports to Difficulty.checkCurve(profiles, tolerance)
    }
}
