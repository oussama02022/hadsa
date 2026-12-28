package app.hadsa.domain.puzzle

/** إدخال محرك الترتيب: تبديل عنصرين بموضعيهما (من 0). */
data class Swap(val a: Int, val b: Int)

/**
 * محرك «الترتيب»: رتّب العناصر لتطابق [target] بتبديل عنصرين كل مرة.
 * @param start الترتيب الابتدائي؛ يجب أن يكون تبديلًا لعناصر [target] ويخالفه.
 * @param moveLimit عدد تبديلات أقصى اختياري؛ تجاوزه دون حل = فشل.
 */
class OrderPuzzle(
    private val target: List<String>,
    start: List<String>,
    override val hints: HintSet,
    private val moveLimit: Int? = null,
) : Puzzle<Swap> {
    init {
        require(target.size >= 3) { "الترتيب يحتاج 3 عناصر على الأقل" }
        require(target.toSet().size == target.size) { "العناصر يجب أن تكون فريدة" }
        require(start.sorted() == target.sorted()) { "البداية يجب أن تحوي العناصر نفسها" }
        require(start != target) { "البداية لا يجوز أن تكون محلولة" }
        require(moveLimit == null || moveLimit > 0)
    }

    private val items = start.toMutableList()

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    var moves: Int = 0
        private set

    val current: List<String> get() = items.toList()

    /** عدد العناصر في موضعها الصحيح (لتقدّم بصري دون كشف الحل). */
    val correctCount: Int get() = items.indices.count { items[it] == target[it] }

    /** أقل عدد تبديلات للحل من الوضع الحالي (= n − عدد الدورات). */
    fun minMovesLeft(): Int {
        val pos = target.withIndex().associate { it.value to it.index }
        val seen = BooleanArray(items.size)
        var cycles = 0
        for (i in items.indices) {
            if (seen[i]) continue
            cycles++
            var j = i
            while (!seen[j]) { seen[j] = true; j = pos.getValue(items[j]) }
        }
        return items.size - cycles
    }

    override fun apply(input: Swap): Boolean {
        if (status != PuzzleStatus.Playing) return false
        val (a, b) = input
        if (a == b || a !in items.indices || b !in items.indices) return false
        val t = items[a]; items[a] = items[b]; items[b] = t
        moves++
        when {
            items == target -> status = PuzzleStatus.Solved
            moveLimit != null && moves >= moveLimit -> status = PuzzleStatus.Failed("moves")
        }
        return true
    }
}
