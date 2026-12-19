package app.hadsa.domain

/** ماذا حدث عند آخر لمسة في لغز «اشكّ». */
sealed interface DoubtTap {
    /** لمس الجواب الصحيح. */
    data object Answer : DoubtTap

    /** لمس الجواب الظاهر الخاطئ؛ [nudge] مفتاح التلميح من ملف المرحلة. */
    data class Decoy(val nudge: String) : DoubtTap

    /** لمس مكاناً آخر. */
    data object Miss : DoubtTap
}

/** حالة لغز «اشكّ». بلا أي اعتماد على Android فتُختبر مباشرة. */
data class DoubtPuzzleState(
    val hintsShown: Int = 0,
    val tapCount: Int = 0,
    val lastTap: Pair<Double, Double>? = null,
    val lastResult: DoubtTap? = null,
    val solved: Boolean = false,
)

/**
 * الجواب له الأولوية لو تقاطعت دائرته مع فخ. لمس الفخ لا يعاقب، يعطي تلميحاً فقط.
 * بعد النجاح تُتجاهل أي لمسات، فلا تتكرر المكافأة.
 */
fun DoubtPuzzleState.onTap(level: Level, x: Double, y: Double): DoubtPuzzleState {
    if (solved) return this
    val spec = requireNotNull(level.doubt) { "المرحلة ليست من نوع doubt" }
    fun inside(c: Circle) = TouchLogic.distance(x, y, c.x, c.y, level.aspect) <= c.radius

    val result: DoubtTap = when {
        inside(spec.answer) -> DoubtTap.Answer
        else -> spec.decoys.firstOrNull { inside(it.circle) }?.let { DoubtTap.Decoy(it.nudge) } ?: DoubtTap.Miss
    }
    return copy(
        tapCount = tapCount + 1,
        lastTap = x to y,
        lastResult = result,
        solved = result == DoubtTap.Answer,
    )
}

fun DoubtPuzzleState.revealHint(level: Level): DoubtPuzzleState {
    if (solved) return this
    return copy(hintsShown = minOf(hintsShown + 1, level.text.hints.size))
}
