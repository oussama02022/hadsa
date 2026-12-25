package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/**
 * «شبكة الحروف»: شبكة 4×4 (الخانة 0 = أعلى اليمين، تزيد نحو اليسار ثم الصف التالي).
 * يسحب اللاعب إصبعه على خانات متجاورة (8 جهات) بلا تكرار فيكوّن كلمة. المطلوب إيجاد كل الكلمات المستهدفة.
 * لا قاموس: الكلمة تُحتسب فقط إن كانت من قائمة المرحلة؛ غيرها = اهتزاز بلا أي إشارة (ADR-020).
 */
data class WordGridSpec(val letters: List<String>, val words: List<String>) {
    val n get() = 4

    companion object {
        fun from(p: SceneParams): WordGridSpec {
            val g = p.string("grid", "").filter { !it.isWhitespace() }
            val letters = g.map { it.toString() }
            val ws = p.string("words", "").split(",").map { it.trim() }.filter { it.isNotEmpty() }
            return if (letters.size == 16 && ws.isNotEmpty()) WordGridSpec(letters, ws)
            else WordGridSpec("فقذيسفاةابنجبراد".map { it.toString() }, listOf("باب", "سقف", "جدار", "نافذة"))
        }
    }
}

sealed interface GridResult {
    data class Found(val wordIndex: Int) : GridResult
    object AlreadyFound : GridResult
    object Wrong : GridResult
    object TooShort : GridResult
}

object WordGridLogic {
    const val N = 4
    const val CELL = 0.18   // ضلع الخانة بوحدة العرض
    const val GAP = 0.02
    const val TOP = 0.32    // أعلى الشبكة (نسبة من الارتفاع)

    private const val GRID_W = N * CELL + (N - 1) * GAP
    private const val LEFT = (1.0 - GRID_W) / 2

    fun row(cell: Int) = cell / N
    fun col(cell: Int) = cell % N

    /** مركز الخانة (x نسبة من العرض، y نسبة من الارتفاع). الخانة 0 أعلى اليمين. */
    fun center(cell: Int, aspect: Double): Pair<Double, Double> {
        val x = LEFT + GRID_W - CELL / 2 - col(cell) * (CELL + GAP)
        val yW = row(cell) * (CELL + GAP) + CELL / 2 // بوحدة العرض
        return x to TOP + yW * aspect
    }

    /** خانة تحت اللمس، بدائرة أصغر قليلاً من الخانة كي لا تُقطع الزوايا بالخطأ. */
    fun cellAt(x: Double, y: Double, aspect: Double): Int {
        for (c in 0 until N * N) {
            val (cx, cy) = center(c, aspect)
            if (TouchLogic.distance(x, y, cx, cy, aspect) <= CELL * 0.40) return c
        }
        return -1
    }

    fun adjacent(a: Int, b: Int): Boolean {
        val dr = Math.abs(row(a) - row(b))
        val dc = Math.abs(col(a) - col(b))
        return a != b && dr <= 1 && dc <= 1
    }

    /** يوسّع المسار بخانة جديدة: تراجع إن كانت قبل الأخيرة، تجاهل إن لم تجاور أو كُرّرت. */
    fun extend(path: List<Int>, cell: Int): List<Int> {
        if (cell < 0) return path
        if (path.isEmpty()) return listOf(cell)
        if (path.size >= 2 && path[path.size - 2] == cell) return path.dropLast(1)
        if (cell in path || !adjacent(path.last(), cell)) return path
        return path + cell
    }

    fun wordOf(path: List<Int>, letters: List<String>): String = path.joinToString("") { letters[it] }

    fun evaluate(path: List<Int>, spec: WordGridSpec, found: Set<Int>): GridResult {
        if (path.size < 2) return GridResult.TooShort
        val w = wordOf(path, spec.letters)
        val idx = spec.words.indexOf(w)
        return when {
            idx < 0 -> GridResult.Wrong
            idx in found -> GridResult.AlreadyFound
            else -> GridResult.Found(idx)
        }
    }

    /** هل يمكن تكوين الكلمة على الشبكة؟ (للتحقق من سلامة المراحل) */
    fun canForm(word: String, letters: List<String>): Boolean {
        fun dfs(path: List<Int>): Boolean {
            if (path.size == word.length) return true
            val need = word[path.size].toString()
            for (c in 0 until N * N) {
                if (c in path || letters[c] != need) continue
                if (path.isNotEmpty() && !adjacent(path.last(), c)) continue
                if (dfs(path + c)) return true
            }
            return false
        }
        return dfs(emptyList())
    }

    /** مسار الكلمة الأول إن وُجد (لرسم الخانات الملوّنة بعد إيجادها). */
    fun pathOf(word: String, letters: List<String>): List<Int>? {
        fun dfs(path: List<Int>): List<Int>? {
            if (path.size == word.length) return path
            val need = word[path.size].toString()
            for (c in 0 until N * N) {
                if (c in path || letters[c] != need) continue
                if (path.isNotEmpty() && !adjacent(path.last(), c)) continue
                dfs(path + c)?.let { return it }
            }
            return null
        }
        return dfs(emptyList())
    }
}
