package app.hadsa.domain.puzzle

sealed interface CountInput {
    /** يعلّم/يلغي تعليم عنصر (مساعد للعدّ، لا يؤثر في الحل). */
    data class Mark(val item: String) : CountInput
    /** يقدّم جواب العدد. */
    data class Answer(val n: Int) : CountInput
}

/**
 * محرك «العدّ»: عدد صحيح مخفي يُستنتج من المشهد. الحل = جواب يساوي [correct].
 * @param items العناصر التي يمكن تعليمها (للمساعدة البصرية فقط).
 * @param maxAttempts عدد المحاولات للجواب قبل الفشل (الافتراضي 1: التخمين لا يُكافأ).
 * تحذير: مدى أجوبة صغير مع محاولات كثيرة يُحل بالتخمين؛ تكشفه بوابة العدالة.
 */
class CountPuzzle(
    private val correct: Int,
    private val items: Set<String>,
    override val hints: HintSet,
    private val maxAttempts: Int = 1,
) : Puzzle<CountInput> {
    init {
        require(correct >= 0)
        require(maxAttempts >= 1)
    }

    private val marked = LinkedHashSet<String>()

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    var attempts: Int = 0
        private set

    val markedCount: Int get() = marked.size
    fun isMarked(item: String): Boolean = item in marked

    override fun apply(input: CountInput): Boolean {
        if (status != PuzzleStatus.Playing) return false
        return when (input) {
            is CountInput.Mark -> {
                if (input.item !in items) return false
                if (!marked.add(input.item)) marked.remove(input.item)
                true
            }
            is CountInput.Answer -> {
                attempts++
                if (input.n == correct) status = PuzzleStatus.Solved
                else if (attempts >= maxAttempts) status = PuzzleStatus.Failed("attempts")
                true
            }
        }
    }
}
