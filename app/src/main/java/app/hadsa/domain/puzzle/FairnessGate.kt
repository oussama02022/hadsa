package app.hadsa.domain.puzzle

import app.hadsa.domain.core.Rng

/**
 * بوابة العدالة: تحاكي لاعبًا يلمس عشوائيًا وتقيس نسبة نجاحه.
 * لغز يحلّه التخمين العشوائي ≥ [maxRate] يُرفض (docs/LEVEL_QUALITY.md: أقل من 2%).
 */
object FairnessGate {
    data class Report(val runs: Int, val solved: Int) {
        val rate: Double get() = if (runs == 0) 0.0 else solved.toDouble() / runs
    }

    fun <I> randomPlay(
        factory: () -> Puzzle<I>,
        sampler: (Rng) -> I,
        runs: Int = 10_000,
        maxInputs: Int = 12,
        seed: Long = 1L,
    ): Report {
        require(runs > 0 && maxInputs > 0)
        val rng = Rng(seed)
        var solved = 0
        repeat(runs) {
            val p = factory()
            var n = 0
            while (n < maxInputs && !p.status.isFinished) {
                p.apply(sampler(rng)); n++
            }
            if (p.status == PuzzleStatus.Solved) solved++
        }
        return Report(runs, solved)
    }

    fun passes(report: Report, maxRate: Double = 0.02): Boolean = report.rate < maxRate
}
