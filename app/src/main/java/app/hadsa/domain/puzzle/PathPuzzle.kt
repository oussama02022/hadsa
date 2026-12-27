package app.hadsa.domain.puzzle

sealed interface PathInput {
    /** يزور عقدة: الأولى أي عقدة، ثم يجب أن تكون مجاورة للحالية وغير مزورة. */
    data class Visit(val node: String) : PathInput
    /** يلغي آخر خطوة. */
    data object Undo : PathInput
    /** يبدأ من جديد. */
    data object Restart : PathInput
}

/**
 * محرك «المسار»: ارسم مسارًا واحدًا يمرّ بكل العقد مرة واحدة (مسار هاملتوني).
 * يتحقق عند الإنشاء أن للرسم حلًّا (بحث رجوعي؛ للرسوم الصغيرة ≤ 16 عقدة).
 * @param edges أضلاع غير موجّهة كأزواج معرّفات.
 */
class PathPuzzle(
    private val nodes: List<String>,
    edges: List<Pair<String, String>>,
    override val hints: HintSet,
) : Puzzle<PathInput> {
    private val adj: Map<String, Set<String>>

    init {
        require(nodes.size in 4..16 && nodes.toSet().size == nodes.size) { "4..16 عقدة فريدة" }
        val m = nodes.associateWith { mutableSetOf<String>() }
        for ((a, b) in edges) {
            require(a in m && b in m && a != b) { "ضلع غير صالح" }
            m.getValue(a).add(b); m.getValue(b).add(a)
        }
        adj = m
        require(solvable()) { "الرسم بلا حل" }
    }

    private val path = ArrayList<String>()

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    val visited: List<String> get() = path.toList()
    val current: String? get() = path.lastOrNull()

    /** عقد يمكن زيارتها الآن (لإبراز الخيارات). */
    fun options(): Set<String> = when {
        status != PuzzleStatus.Playing -> emptySet()
        path.isEmpty() -> nodes.toSet()
        else -> adj.getValue(path.last()).filter { it !in path }.toSet()
    }

    /** هل الوضع الحالي بلا مخرج (لا خيارات والمسار ناقص)؟ للعرض لاقتراح التراجع. */
    val isDeadEnd: Boolean get() = status == PuzzleStatus.Playing && path.isNotEmpty() && options().isEmpty()

    override fun apply(input: PathInput): Boolean {
        if (status != PuzzleStatus.Playing) return false
        return when (input) {
            is PathInput.Visit -> {
                if (input.node !in options()) return false
                path.add(input.node)
                if (path.size == nodes.size) status = PuzzleStatus.Solved
                true
            }
            PathInput.Undo -> path.removeLastOrNull() != null
            PathInput.Restart -> if (path.isEmpty()) false else { path.clear(); true }
        }
    }

    private fun solvable(): Boolean {
        val seen = HashSet<String>()
        fun dfs(n: String): Boolean {
            seen.add(n)
            if (seen.size == nodes.size) return true
            for (nb in adj.getValue(n)) if (nb !in seen && dfs(nb)) return true
            seen.remove(n)
            return false
        }
        return nodes.any { seen.clear(); dfs(it) }
    }
}
