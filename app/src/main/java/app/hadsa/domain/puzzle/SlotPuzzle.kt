package app.hadsa.domain.puzzle

sealed interface SlotInput {
    /** يضع عنصرًا في خانة فارغة (إن كان موضوعًا في خانة أخرى ينتقل). */
    data class Place(val item: String, val slot: String) : SlotInput
    /** يرفع العنصر من خانته. */
    data class Take(val item: String) : SlotInput
}

/**
 * محرك «السحب إلى خانة»: كل خانة تقبل مجموعة عناصر صحيحة ([accepts])؛ الحل = كل خانة ممتلئة بعنصر صحيح.
 * يمكن وضع عناصر مشتتة (ليست في أي قبول) في الخانات، لكنها لا تحلّ اللغز.
 * @param items كل العناصر المتاحة (تشمل المشتتات).
 */
class SlotPuzzle(
    private val items: Set<String>,
    private val accepts: Map<String, Set<String>>,
    override val hints: HintSet,
) : Puzzle<SlotInput> {
    init {
        require(accepts.size >= 2) { "خانتان على الأقل" }
        require(accepts.values.all { it.isNotEmpty() }) { "كل خانة تقبل عنصرًا واحدًا على الأقل" }
        require(accepts.values.flatten().all { it in items }) { "عنصر مقبول غير موجود في القائمة" }
    }

    private val placed = LinkedHashMap<String, String>() // slot -> item

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    fun itemIn(slot: String): String? = placed[slot]
    fun slotOf(item: String): String? = placed.entries.firstOrNull { it.value == item }?.key

    /** عدد الخانات الممتلئة بعنصر صحيح. */
    val correctCount: Int get() = placed.count { (s, i) -> i in accepts.getValue(s) }

    override fun apply(input: SlotInput): Boolean {
        if (status != PuzzleStatus.Playing) return false
        val changed = when (input) {
            is SlotInput.Place -> place(input)
            is SlotInput.Take -> placed.entries.removeIf { it.value == input.item }
        }
        if (changed && correctCount == accepts.size) status = PuzzleStatus.Solved
        return changed
    }

    private fun place(p: SlotInput.Place): Boolean {
        if (p.item !in items || p.slot !in accepts) return false
        if (placed.containsKey(p.slot)) return false
        placed.entries.removeIf { it.value == p.item }
        placed[p.slot] = p.item
        return true
    }
}
