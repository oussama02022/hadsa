package app.hadsa.domain.puzzle

/** إدخال محرك الانزلاق: لمس بلاطة بموضعها (صف*أعمدة+عمود)؛ تتحرك إن جاورت الفراغ. */
data class Slide(val cell: Int)

/**
 * محرك «الانزلاق» (بلاطات + فراغ). الحل: البلاطات 1..n-1 مرتبة والفراغ في الزاوية الأخيرة.
 * البداية تُبنى بحركات للفراغ من الوضع المحلول ([scramble]: مواضع يتحرك إليها الفراغ بالتتابع)،
 * فهي قابلة للحل دائمًا. كل خطوة في [scramble] يجب أن تجاور موضع الفراغ حينها.
 */
class SlidePuzzle(
    val rows: Int,
    val cols: Int,
    scramble: List<Int>,
    override val hints: HintSet,
    private val maxMoves: Int? = null,
) : Puzzle<Slide> {
    private val n = rows * cols
    private val tiles = IntArray(n) { (it + 1) % n } // 0 = فراغ في الآخر
    private var blank = n - 1

    init {
        require(rows >= 2 && cols >= 2) { "2×2 على الأقل" }
        require(maxMoves == null || maxMoves >= 1)
        for (target in scramble) {
            require(target in 0 until n && adjacent(target, blank)) { "خطوة تقليب غير صالحة" }
            swapWithBlank(target)
        }
        require(!isSolvedNow()) { "البداية لا يجوز أن تكون محلولة" }
    }

    override var status: PuzzleStatus = PuzzleStatus.Playing
        private set

    var moves: Int = 0
        private set

    /** قيمة الخلية (0 = فراغ). */
    fun tileAt(cell: Int): Int = tiles[cell]
    val blankCell: Int get() = blank

    /** عدد البلاطات في موضعها الصحيح (دون الفراغ). */
    val correctCount: Int get() = (0 until n - 1).count { tiles[it] == it + 1 }

    override fun apply(input: Slide): Boolean {
        if (status != PuzzleStatus.Playing) return false
        val c = input.cell
        if (c !in 0 until n || !adjacent(c, blank)) return false
        swapWithBlank(c)
        moves++
        when {
            isSolvedNow() -> status = PuzzleStatus.Solved
            maxMoves != null && moves >= maxMoves -> status = PuzzleStatus.Failed("moves")
        }
        return true
    }

    private fun adjacent(a: Int, b: Int): Boolean {
        val ar = a / cols; val ac = a % cols; val br = b / cols; val bc = b % cols
        return (ar == br && kotlin.math.abs(ac - bc) == 1) || (ac == bc && kotlin.math.abs(ar - br) == 1)
    }

    private fun swapWithBlank(c: Int) {
        tiles[blank] = tiles[c]; tiles[c] = 0; blank = c
    }

    private fun isSolvedNow(): Boolean = blank == n - 1 && (0 until n - 1).all { tiles[it] == it + 1 }
}
