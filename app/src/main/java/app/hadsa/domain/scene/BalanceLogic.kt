package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams

/**
 * «الميزان»: تسع عملات متطابقة، واحدة منها أثقل قليلاً. لديك وزنتان فقط على ميزان كفّتين.
 * بعد استعمال الوزنتين تختار العملة الأثقل. اختيار خاطئ = تُعاد اللعبة والعملة الثقيلة تتغيّر
 * (فلا ينفع حفظ المكان). الحل بالتخمين الكامل 1/9 لكن لا يُقبَل الاختيار قبل استعمال الوزنتين.
 */
data class BalanceSpec(val coins: Int, val weighings: Int, val maxPerPan: Int, val seed: Int) {
    companion object {
        fun from(p: SceneParams) = BalanceSpec(
            coins = p.int("coins", 9).coerceIn(3, 12),
            weighings = p.int("weighings", 2).coerceIn(1, 3),
            maxPerPan = p.int("maxPerPan", 4).coerceIn(1, 6),
            seed = p.int("seed", 7),
        )
    }
}

enum class Tilt { Left, Right, Level }

sealed interface AnswerResult {
    object Correct : AnswerResult
    object Wrong : AnswerResult
    object NotYet : AnswerResult
}

class BalanceState(val spec: BalanceSpec, val attempt: Int) {
    val heavy: Int = heavyFor(spec, attempt)
    val left = mutableSetOf<Int>()
    val right = mutableSetOf<Int>()
    var weighingsLeft: Int = spec.weighings
        private set

    fun placeLeft(c: Int): Boolean = place(c, left, right)
    fun placeRight(c: Int): Boolean = place(c, right, left)

    private fun place(c: Int, into: MutableSet<Int>, other: MutableSet<Int>): Boolean {
        if (c !in 0 until spec.coins) return false
        other.remove(c)
        if (c in into) return true
        if (into.size >= spec.maxPerPan) return false
        into.add(c)
        return true
    }

    fun remove(c: Int) { left.remove(c); right.remove(c) }

    fun canWeigh() = weighingsLeft > 0 && left.isNotEmpty() && right.isNotEmpty()

    /** يستهلك وزنة ويعيد اتجاه الميل، أو null إن لم تصحّ الوزنة. */
    fun weigh(): Tilt? {
        if (!canWeigh()) return null
        weighingsLeft--
        val l = left.sumOf { weight(it) }
        val r = right.sumOf { weight(it) }
        return when { l > r -> Tilt.Left; r > l -> Tilt.Right; else -> Tilt.Level }
    }

    fun weight(c: Int) = if (c == heavy) 2 else 1

    fun answer(c: Int): AnswerResult = when {
        weighingsLeft > 0 -> AnswerResult.NotYet
        c == heavy -> AnswerResult.Correct
        else -> AnswerResult.Wrong
    }

    companion object {
        /** العملة الثقيلة لمحاولة معيّنة: ثابتة بالبذرة وتتغيّر بين المحاولات ولا تتكرر مباشرة. */
        fun heavyFor(spec: BalanceSpec, attempt: Int): Int {
            var s = (spec.seed.toLong() + 31L * attempt) * 6364136223846793005L + 1442695040888963407L
            s = s xor (s ushr 29)
            val base = ((s ushr 7) % spec.coins).toInt().let { if (it < 0) it + spec.coins else it }
            return base
        }
    }
}
