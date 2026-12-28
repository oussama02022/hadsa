package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams

/**
 * معاملات «بطاقات الذكاء» (GAME_V2 نوع «ذكاء»): سؤال قصير بخدعة، وأربع بطاقات (2–6).
 * كل شيء يأتي من JSON: `n`، `o1..oN` (النص)، `i1..iN` (رمز الأيقونة)، `r1..rN` (تعليق الشخصية عند اختيار
 * هذه البطاقة خطأً)، `correct` (1..n)، `win` (تعليق الفوز).
 */
data class ChoiceSpec(
    val n: Int,
    val labels: List<String>,
    val icons: List<String>,
    val reactions: List<String>,
    val correct: Int,
    val win: String,
    val idle: String,
) {
    companion object {
        fun from(p: SceneParams): ChoiceSpec {
            val n = p.int("n", 4).coerceIn(2, 6)
            fun list(prefix: String) = (1..n).map { p.string("$prefix$it", "") }
            return ChoiceSpec(
                n = n,
                labels = list("o"),
                icons = list("i"),
                reactions = list("r"),
                correct = p.int("correct", 1).coerceIn(1, n) - 1,
                win = p.string("win", ""),
                idle = p.string("idle", "همم… فكّر جيداً."),
            )
        }
    }
}

/** مستطيل بطاقة بنسب اللوحة. */
data class CardRect(val left: Double, val top: Double, val right: Double, val bottom: Double) {
    fun contains(x: Double, y: Double) = x in left..right && y in top..bottom
    val cx get() = (left + right) / 2
    val cy get() = (top + bottom) / 2
}

sealed interface ChoiceResult {
    object Correct : ChoiceResult
    data class Wrong(val reaction: String) : ChoiceResult
}

object ChoiceCardsLogic {
    const val COLS = 2
    const val LOCK_MS = 700L
    /** بعد هذا العدد من الأخطاء تُعاد خلط أماكن البطاقات فلا ينفع حفظ المواضع. */
    const val RESHUFFLE_EVERY = 2

    private const val LEFT = 0.07
    private const val RIGHT = 0.93
    private const val TOP = 0.30
    private const val BOTTOM = 0.84
    private const val GAP = 0.04

    fun rows(n: Int) = (n + COLS - 1) / COLS

    /** مستطيل الخانة [slot] (0..n-1) بترتيب القراءة من اليمين إلى اليسار (RTL). */
    fun slotRect(slot: Int, n: Int): CardRect {
        val rows = rows(n)
        val cellW = (RIGHT - LEFT - GAP * (COLS - 1)) / COLS
        val cellH = (BOTTOM - TOP - GAP * (rows - 1)) / rows
        val row = slot / COLS
        val colFromRight = slot % COLS
        val r = RIGHT - colFromRight * (cellW + GAP)
        val t = TOP + row * (cellH + GAP)
        return CardRect(r - cellW, t, r, t + cellH)
    }

    /** الخانة تحت اللمسة أو -1. */
    fun slotAt(x: Double, y: Double, n: Int): Int = (0 until n).firstOrNull { slotRect(it, n).contains(x, y) } ?: -1

    /** تبديل مواضع حتمي (بذرة) لا يُبقي أي بطاقة في مكانها حين يمكن ذلك. يعيد: slot ← رقم الخيار. */
    fun shuffled(n: Int, seed: Int): IntArray {
        val a = IntArray(n) { it }
        var s = seed * 2654435761L.toInt() + 12345
        for (i in n - 1 downTo 1) {
            s = s * 1103515245 + 12345
            val j = ((s ushr 8) and 0x7fffffff) % (i + 1)
            val tmp = a[i]; a[i] = a[j]; a[j] = tmp
        }
        // دوران خفيف إن بقيت كلها في مكانها.
        if (n > 1 && a.indices.all { a[it] == it }) { val f = a[0]; for (i in 0 until n - 1) a[i] = a[i + 1]; a[n - 1] = f }
        return a
    }

    fun choose(option: Int, spec: ChoiceSpec): ChoiceResult =
        if (option == spec.correct) ChoiceResult.Correct
        else ChoiceResult.Wrong(spec.reactions.getOrNull(option).orEmpty().ifBlank { "ليس هذا." })

    /** هل البطاقات مقفلة بعد خطأ (وقت الشخصية لتعلّق)؟ */
    fun locked(sinceWrongMs: Long): Boolean = sinceWrongMs in 0 until LOCK_MS

    fun shouldReshuffle(wrongCount: Int): Boolean = wrongCount > 0 && wrongCount % RESHUFFLE_EVERY == 0

    /** عدد الأحرف الظاهرة من تعليق يُكتب تدريجياً. */
    fun typed(text: String, sinceMs: Long, msPerChar: Long = 32L): Int =
        if (sinceMs < 0) 0 else (sinceMs / msPerChar).toInt().coerceAtMost(text.length)
}
