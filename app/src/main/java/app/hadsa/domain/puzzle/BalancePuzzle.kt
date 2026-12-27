package app.hadsa.domain.puzzle

enum class WeighResult { LeftHeavier, RightHeavier, Equal }

sealed interface BalanceInput {
    /** يزن مجموعتين متساويتي العدد ومنفصلتين. */
    data class Weigh(val left: Set<String>, val right: Set<String>) : BalanceInput
    /** يحدد العنصر الأثقل (نهائي). */
    data class Guess(val item: String) : BalanceInput
}

/**
 * محرك «الميزان»: عنصر واحد أثقل من الباقين المتماثلين؛ اعثر عليه بأقل عدد وزنات.
 * @param maxWeighings أقصى عدد وزنات؛ بعدها لا يبقى سوى التخمين.
 * التخمين الخاطئ ينهي اللغز بالفشل.
 */
class BalancePuzzle(
    private val items: List<String>,
    private val heavy: String,
    private val maxWeighings: Int,
    override val hints: HintSet,
) : Puzzle<BalanceInput> {
    init {
        require(items.size >= 3 && items.toSet().size == items.size) { "3 عناصر فريدة على الأقل" }
        require(heavy in items)
        require(maxWeighings >= 1)
    }

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    private val log = ArrayList<WeighResult>()

    /** نتائج الوزنات السابقة بالترتيب. */
    val history: List<WeighResult> get() = log.toList()
    val weighingsLeft: Int get() = maxWeighings - log.size

    override fun apply(input: BalanceInput): Boolean {
        if (status != PuzzleStatus.Playing) return false
        return when (input) {
            is BalanceInput.Weigh -> {
                val l = input.left; val r = input.right
                if (weighingsLeft <= 0 || l.isEmpty() || l.size != r.size) return false
                if (l.intersect(r).isNotEmpty() || !items.containsAll(l) || !items.containsAll(r)) return false
                log += when {
                    heavy in l -> WeighResult.LeftHeavier
                    heavy in r -> WeighResult.RightHeavier
                    else -> WeighResult.Equal
                }
                true
            }
            is BalanceInput.Guess -> {
                if (input.item !in items) return false
                status = if (input.item == heavy) PuzzleStatus.Solved else PuzzleStatus.Failed("wrong")
                true
            }
        }
    }
}
