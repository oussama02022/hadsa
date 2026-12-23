package app.hadsa.domain.scene

import app.hadsa.domain.Level
import app.hadsa.domain.Proximity

/** يحوّل «قرب» المشهد (0..1) إلى [Proximity] للتغذية الراجعة المشتركة (توهّج/اهتزاز/نص). */
fun proximityForNearness(nearness: Float): Proximity = when {
    nearness.isNaN() -> Proximity.FAR
    nearness >= 1f -> Proximity.HIT
    nearness >= NEARNESS_CLOSE -> Proximity.CLOSE
    nearness >= NEARNESS_NEAR -> Proximity.NEAR
    else -> Proximity.FAR
}

const val NEARNESS_NEAR = 0.4f
const val NEARNESS_CLOSE = 0.75f

/**
 * حالة مرحلة مشهد واحدة. بلا Android فتُختبر مباشرة.
 * [solved] تُضبط مرة واحدة؛ ما بعدها يُتجاهل (فلا تتكرر المكافأة).
 */
data class SceneProgress(
    val hintsShown: Int = 0,
    val nearness: Float = 0f,
    val proximity: Proximity? = null,
    val solved: Boolean = false,
)

fun SceneProgress.reportNearness(value: Float): SceneProgress {
    if (solved) return this
    val n = if (value.isNaN()) 0f else value.coerceIn(0f, 1f)
    val p = proximityForNearness(n)
    if (n == nearness && p == proximity) return this
    return copy(nearness = n, proximity = p)
}

fun SceneProgress.solve(): SceneProgress =
    if (solved) this else copy(nearness = 1f, proximity = Proximity.HIT, solved = true)

fun SceneProgress.revealHint(level: Level): SceneProgress {
    if (solved) return this
    return copy(hintsShown = minOf(hintsShown + 1, level.text.hints.size))
}
