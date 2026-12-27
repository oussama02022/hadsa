package app.hadsa.domain.puzzle

/** إدخال كاسر الشيفرة: تخمين شيفرة كاملة. */
data class GuessCode(val code: List<Int>)

/** تغذية راجعة: [exact] رموز في مكانها، [misplaced] رموز صحيحة في مكان خاطئ. */
data class CodeFeedback(val exact: Int, val misplaced: Int)

/**
 * محرك «كاسر الشيفرة» (استنتاج): شيفرة سرية بطول [length] من رموز 0..symbols-1 (التكرار مسموح).
 * كل تخمين يعيد تغذية راجعة، واللاعب يستنتج. محاولات قصوى [maxGuesses].
 */
class CodePuzzle(
    private val secret: List<Int>,
    private val symbols: Int,
    private val maxGuesses: Int,
    override val hints: HintSet,
) : Puzzle<GuessCode> {
    init {
        require(secret.size >= 3 && symbols >= 3) { "طول 3 ورموز 3 على الأقل" }
        require(secret.all { it in 0 until symbols })
        require(maxGuesses >= 2)
    }

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    private val log = ArrayList<Pair<List<Int>, CodeFeedback>>()
    val history: List<Pair<List<Int>, CodeFeedback>> get() = log.toList()
    val guessesLeft: Int get() = maxGuesses - log.size

    override fun apply(input: GuessCode): Boolean {
        if (status != PuzzleStatus.Playing) return false
        val g = input.code
        if (g.size != secret.size || g.any { it !in 0 until symbols }) return false
        val fb = feedback(g)
        log += g to fb
        when {
            fb.exact == secret.size -> status = PuzzleStatus.Solved
            log.size >= maxGuesses -> status = PuzzleStatus.Failed("guesses")
        }
        return true
    }

    private fun feedback(g: List<Int>): CodeFeedback {
        var exact = 0
        val sc = IntArray(symbols); val gc = IntArray(symbols)
        for (i in g.indices) {
            if (g[i] == secret[i]) exact++ else { sc[secret[i]]++; gc[g[i]]++ }
        }
        val misplaced = (0 until symbols).sumOf { minOf(sc[it], gc[it]) }
        return CodeFeedback(exact, misplaced)
    }
}
