package app.hadsa.domain.puzzle

/** إدخال محرك التبديل: ضغط خلية بموضعها (صف*أعمدة+عمود). */
data class Press(val cell: Int)

/**
 * محرك «التبديل» (مصابيح): ضغط خلية يقلب حالتها وحالة جيرانها (أعلى/أسفل/يمين/يسار).
 * الحل = كل الخلايا مطفأة. الحالة الابتدائية تُبنى بضغطات من الحل فتكون قابلة للحل دائمًا.
 * @param scramble الخلايا التي تُضغط على لوحة مطفأة لتوليد البداية (يجب ألا تُنتج لوحة مطفأة).
 */
class TogglePuzzle(
    val rows: Int,
    val cols: Int,
    scramble: List<Int>,
    override val hints: HintSet,
    private val maxPresses: Int? = null,
) : Puzzle<Press> {
    private val on = BooleanArray(rows * cols)

    init {
        require(rows >= 2 && cols >= 2) { "لوحة 2×2 على الأقل" }
        require(scramble.all { it in on.indices }) { "خلية خارج اللوحة" }
        require(maxPresses == null || maxPresses >= 1)
        scramble.forEach { flip(it) }
        require(on.any { it }) { "البداية لا يجوز أن تكون محلولة" }
    }

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    var presses: Int = 0
        private set

    fun isOn(cell: Int): Boolean = on[cell]
    val litCount: Int get() = on.count { it }

    override fun apply(input: Press): Boolean {
        if (status != PuzzleStatus.Playing) return false
        if (input.cell !in on.indices) return false
        flip(input.cell)
        presses++
        when {
            on.none { it } -> status = PuzzleStatus.Solved
            maxPresses != null && presses >= maxPresses -> status = PuzzleStatus.Failed("presses")
        }
        return true
    }

    private fun flip(cell: Int) {
        val r = cell / cols
        val c = cell % cols
        toggle(r, c); toggle(r - 1, c); toggle(r + 1, c); toggle(r, c - 1); toggle(r, c + 1)
    }

    private fun toggle(r: Int, c: Int) {
        if (r in 0 until rows && c in 0 until cols) on[r * cols + c] = !on[r * cols + c]
    }
}
