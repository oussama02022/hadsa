package app.hadsa.domain.puzzle

/** إدخال محرك القرص: إدارة قرص بموضعه (من 0) خطوة واحدة. */
data class Turn(val dial: Int)

/**
 * محرك «الأقراص» (قفل مترابط): كل قرص قيمته 0..modulus-1. إدارة قرص تزيده 1 (دائريًا)
 * وتزيد معه الأقراص المرتبطة به في [links]. الحل = كل الأقراص على 0.
 * البداية تُبنى بإدارات من الحل ([scramble]) فهي قابلة للحل دائمًا.
 */
class DialPuzzle(
    val count: Int,
    val modulus: Int,
    private val links: Map<Int, List<Int>>,
    scramble: List<Int>,
    override val hints: HintSet,
    private val maxTurns: Int? = null,
) : Puzzle<Turn> {
    private val v = IntArray(count)

    init {
        require(count >= 3 && modulus >= 3) { "3 أقراص و3 قيم على الأقل" }
        require(links.all { (k, l) -> k in 0 until count && l.all { it in 0 until count && it != k } }) { "ترابط غير صالح" }
        require(maxTurns == null || maxTurns >= 1)
        require(scramble.all { it in 0 until count }) { "قرص خارج النطاق" }
        scramble.forEach { turn(it) }
        require(v.any { it != 0 }) { "البداية لا يجوز أن تكون محلولة" }
    }

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    var turns: Int = 0
        private set

    fun valueOf(dial: Int): Int = v[dial]

    override fun apply(input: Turn): Boolean {
        if (status != PuzzleStatus.Playing) return false
        if (input.dial !in 0 until count) return false
        turn(input.dial)
        turns++
        when {
            v.all { it == 0 } -> status = PuzzleStatus.Solved
            maxTurns != null && turns >= maxTurns -> status = PuzzleStatus.Failed("turns")
        }
        return true
    }

    private fun turn(d: Int) {
        v[d] = (v[d] + 1) % modulus
        links[d]?.forEach { v[it] = (v[it] + 1) % modulus }
    }
}
