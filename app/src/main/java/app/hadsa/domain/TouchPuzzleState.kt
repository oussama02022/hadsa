package app.hadsa.domain

/** حالة لغز «المس» الواحد. بلا أي اعتماد على Android فتُختبر مباشرة. */
data class TouchPuzzleState(
    val hintsShown: Int = 0,
    val tapCount: Int = 0,
    val lastTap: Pair<Double, Double>? = null,
    val proximity: Proximity? = null,
    val solved: Boolean = false,
)

/** بعد النجاح تُتجاهل أي لمسات إضافية، فلا تتكرر المكافأة. */
fun TouchPuzzleState.onTap(level: Level, x: Double, y: Double): TouchPuzzleState {
    if (solved) return this
    val spec = requireNotNull(level.touch) { "المرحلة ليست من نوع touch" }
    val p = TouchLogic.classify(x, y, spec, level.aspect)
    return copy(
        tapCount = tapCount + 1,
        lastTap = x to y,
        proximity = p,
        solved = p == Proximity.HIT,
    )
}

fun TouchPuzzleState.revealHint(level: Level): TouchPuzzleState {
    if (solved) return this
    return copy(hintsShown = minOf(hintsShown + 1, level.text.hints.size))
}
