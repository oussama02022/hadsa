package app.hadsa.domain.puzzle

sealed interface SelectInput {
    data class Toggle(val item: String) : SelectInput
    data object Submit : SelectInput
}

/**
 * محرك «الاختيار»: اختر كل العناصر التي تحقق قاعدة مخفية ([correct]) ثم أكّد.
 * يخدم «اعثر على الشاذ» (مجموعة من عنصر) و«اختر كل ما…» (عدة عناصر).
 * @param maxAttempts محاولات التأكيد قبل الفشل (الافتراضي 2).
 * التأكيد بمجموعة فارغة يُتجاهل (لا يُحسب محاولة).
 */
class SelectPuzzle(
    private val items: Set<String>,
    private val correct: Set<String>,
    override val hints: HintSet,
    private val maxAttempts: Int = 2,
) : Puzzle<SelectInput> {
    init {
        require(items.size >= 3) { "ثلاثة عناصر على الأقل" }
        require(correct.isNotEmpty() && correct.size < items.size) { "الصحيح جزء فعلي من العناصر" }
        require(items.containsAll(correct))
        require(maxAttempts >= 1)
    }

    private val selected = LinkedHashSet<String>()

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    var attempts: Int = 0
        private set

    fun isSelected(item: String): Boolean = item in selected
    val selectedCount: Int get() = selected.size

    override fun apply(input: SelectInput): Boolean {
        if (status != PuzzleStatus.Playing) return false
        return when (input) {
            is SelectInput.Toggle -> {
                if (input.item !in items) return false
                if (!selected.add(input.item)) selected.remove(input.item)
                true
            }
            SelectInput.Submit -> {
                if (selected.isEmpty()) return false
                attempts++
                if (selected == correct) status = PuzzleStatus.Solved
                else if (attempts >= maxAttempts) status = PuzzleStatus.Failed("attempts")
                true
            }
        }
    }
}
