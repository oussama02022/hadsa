package app.hadsa.domain.puzzle

/**
 * محرك «التسلسل»: يجب إدخال معرّفات بترتيب محدد. لا يعرف شيئًا عن شكل العناصر.
 * @param code الترتيب الصحيح (معرّفات العناصر).
 * @param resetOnWrong عند الخطأ: true يعيد التقدم للصفر، false يتجاهل الإدخال فقط.
 * @param maxMistakes إن حُدد وتجاوزه اللاعب يفشل اللغز (null = بلا حد).
 */
class SequencePuzzle(
    private val code: List<String>,
    override val hints: HintSet,
    private val resetOnWrong: Boolean = true,
    private val maxMistakes: Int? = null,
) : Puzzle<String> {
    init {
        require(code.size >= 2) { "التسلسل يحتاج عنصرين على الأقل" }
        require(maxMistakes == null || maxMistakes > 0)
    }

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    /** عدد الخطوات الصحيحة المتتالية حاليًا. */
    var progress: Int = 0
        private set
    var mistakes: Int = 0
        private set

    val length: Int get() = code.size

    /** معرّف العنصر المطلوب تاليًا (للتلميح الأوضح)، أو null بعد الانتهاء. */
    fun expectedNext(): String? = if (status == PuzzleStatus.Playing) code[progress] else null

    override fun apply(input: String): Boolean {
        if (status != PuzzleStatus.Playing) return false
        if (input == code[progress]) {
            progress++
            if (progress == code.size) status = PuzzleStatus.Solved
            return true
        }
        mistakes++
        if (resetOnWrong) progress = 0
        if (maxMistakes != null && mistakes >= maxMistakes) status = PuzzleStatus.Failed("mistakes")
        return true
    }
}
