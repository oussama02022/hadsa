package app.hadsa.domain.puzzle

/** إدخال محرك المطابقة: قلب بطاقة بموضعها (من 0). */
data class Flip(val index: Int)

/**
 * محرك «المطابقة» (ذاكرة أزواج): [faces] مفتاح مطابقة لكل بطاقة؛ كل مفتاح يظهر مرتين بالضبط.
 * بطاقتان مقلوبتان بمفتاح واحد تثبتان. غير المتطابقتين تبقيان مكشوفتين حتى القلب التالي
 * فتُخفيان (لا توقيت داخل المنطق: العرض يؤخّر الإخفاء كما يشاء).
 * @param maxFlips حد أقصى للقلبات الصالحة (اختياري).
 */
class MatchPuzzle(
    private val faces: List<String>,
    override val hints: HintSet,
    private val maxFlips: Int? = null,
) : Puzzle<Flip> {
    init {
        require(faces.size >= 4 && faces.size % 2 == 0) { "عدد زوجي من البطاقات، 4 على الأقل" }
        require(faces.groupingBy { it }.eachCount().values.all { it == 2 }) { "كل مفتاح مرتان بالضبط" }
        require(maxFlips == null || maxFlips >= faces.size / 2)
    }

    private val matched = BooleanArray(faces.size)
    private val open = ArrayList<Int>(2) // مكشوفة وغير مثبتة

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    var flips: Int = 0
        private set

    val size: Int get() = faces.size

    fun isMatched(i: Int): Boolean = matched[i]
    fun isFaceUp(i: Int): Boolean = matched[i] || i in open

    /** مفتاح البطاقة إن كانت مكشوفة، وإلا null (لا تسرّب المخفي). */
    fun faceOf(i: Int): String? = if (isFaceUp(i)) faces[i] else null

    /** هل في يد اللاعب بطاقتان مكشوفتان غير متطابقتين الآن؟ (العرض يستعملها لتأخير الإخفاء). */
    val hasMismatchPending: Boolean get() = open.size == 2

    override fun apply(input: Flip): Boolean {
        if (status != PuzzleStatus.Playing) return false
        val i = input.index
        if (i !in faces.indices || isFaceUp(i)) return false
        if (open.size == 2) open.clear()
        open.add(i)
        flips++
        if (open.size == 2 && faces[open[0]] == faces[open[1]]) {
            matched[open[0]] = true; matched[open[1]] = true
            open.clear()
        }
        when {
            matched.all { it } -> status = PuzzleStatus.Solved
            maxFlips != null && flips >= maxFlips -> status = PuzzleStatus.Failed("flips")
        }
        return true
    }
}
