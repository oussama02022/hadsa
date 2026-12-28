package app.hadsa.domain.puzzle

/** إدخال محرك الذاكرة: لمس لوحة (pad) بمعرّفها. */
data class Pad(val id: String)

/**
 * محرك «الذاكرة» (سايمون): يُعرض تسلسل يطول جولة بعد جولة، واللاعب يكرره.
 * العرض يقرأ [toShow] ويشغّله بالوقت الذي يريد؛ المنطق لا يعرف الزمن.
 * @param lives محاولات الخطأ؛ الخطأ يعيد الجولة الحالية، وبانتهائها يفشل اللغز.
 */
class MemoryPuzzle(
    private val sequence: List<String>,
    private val pads: Set<String>,
    override val hints: HintSet,
    private val lives: Int = 1,
) : Puzzle<Pad> {
    init {
        require(sequence.size >= 4) { "4 خطوات على الأقل" }
        require(pads.size >= 3 && pads.containsAll(sequence)) { "3 ألواح على الأقل وكل الخطوات منها" }
        require(lives >= 1)
    }

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    /** الجولة الحالية (1..طول التسلسل): طول ما يُعرض ويُكرَّر. */
    var round: Int = 1
        private set
    private var pos = 0
    var livesLeft: Int = lives
        private set

    /** ما يجب عرضه الآن. */
    val toShow: List<String> get() = sequence.take(round)

    /** كم خطوة أدخلها اللاعب في هذه الجولة. */
    val entered: Int get() = pos

    override fun apply(input: Pad): Boolean {
        if (status != PuzzleStatus.Playing) return false
        if (input.id !in pads) return false
        if (input.id == sequence[pos]) {
            pos++
            if (pos == round) {
                if (round == sequence.size) status = PuzzleStatus.Solved
                else { round++; pos = 0 }
            }
        } else {
            livesLeft--
            pos = 0
            if (livesLeft <= 0) status = PuzzleStatus.Failed("wrong")
        }
        return true
    }
}
