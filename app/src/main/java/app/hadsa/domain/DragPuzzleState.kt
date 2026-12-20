package app.hadsa.domain

/** نصف قطر التقاط العنصر بالإصبع (نسبة من عرض الصورة). */
const val DRAG_PICK_RADIUS = 0.09

/** حالة لغز «اسحب». بلا أي اعتماد على Android. */
data class DragPuzzleState(
    val positions: Map<String, Pair<Double, Double>>,
    val total: Int,
    val placed: Set<String> = emptySet(),
    val dragging: String? = null,
    val proximity: Proximity? = null,
    val hintsShown: Int = 0,
) {
    val solved: Boolean get() = placed.size == total

    companion object {
        fun initial(level: Level): DragPuzzleState {
            val spec = requireNotNull(level.drag) { "المرحلة ليست من نوع drag" }
            return DragPuzzleState(
                positions = spec.items.associate { it.id to (it.startX to it.startY) },
                total = spec.items.size,
            )
        }
    }
}

private val DEFAULT_WARM = WarmRadii(near = 0.30, close = 0.15)

private fun DragSpec.slotFor(itemId: String): DragSlot = slots.first { it.accepts == itemId }

fun DragPuzzleState.startDrag(level: Level, x: Double, y: Double): DragPuzzleState {
    if (solved) return this
    val spec = requireNotNull(level.drag)
    val pick = spec.items
        .filter { it.id !in placed }
        .map { it.id to TouchLogic.distance(x, y, positions.getValue(it.id).first, positions.getValue(it.id).second, level.aspect) }
        .filter { it.second <= DRAG_PICK_RADIUS }
        .minByOrNull { it.second }
        ?: return this
    // T-122: بداية سحب جديد تمسح أي رد قرب قديم (بما فيه «أحسنت» من الوضع السابق).
    return copy(dragging = pick.first, proximity = null)
}

fun DragPuzzleState.moveTo(level: Level, x: Double, y: Double): DragPuzzleState {
    val id = dragging ?: return this
    val spec = requireNotNull(level.drag)
    val cx = x.coerceIn(0.0, 1.0)
    val cy = y.coerceIn(0.0, 1.0)
    val slot = spec.slotFor(id)
    val p = TouchLogic.classify(cx, cy, TouchSpec(slot.circle, DEFAULT_WARM), level.aspect)
    // أثناء السحب لا نعلن «وجدتها» قبل الإفلات؛ أقصى ما نقوله «قريب جداً».
    val shown = if (p == Proximity.HIT) Proximity.CLOSE else p
    return copy(positions = positions + (id to (cx to cy)), proximity = shown)
}

/** عند الإفلات: داخل الخانة الصحيحة يثبت العنصر، وإلا يعود لمكانه دون عقوبة. */
fun DragPuzzleState.drop(level: Level): DragPuzzleState {
    val id = dragging ?: return this
    val spec = requireNotNull(level.drag)
    val slot = spec.slotFor(id)
    val pos = positions.getValue(id)
    val inside = TouchLogic.distance(pos.first, pos.second, slot.circle.x, slot.circle.y, level.aspect) <= slot.circle.radius
    return if (inside) {
        copy(
            positions = positions + (id to (slot.circle.x to slot.circle.y)),
            placed = placed + id,
            dragging = null,
            proximity = Proximity.HIT,
        )
    } else {
        val start = spec.items.first { it.id == id }
        // T-122: الإفلات الخاطئ يعيد العنصر دون ترك نص قرب عالق («قريب جداً!») ولا عقوبة.
        copy(
            positions = positions + (id to (start.startX to start.startY)),
            dragging = null,
            proximity = null,
        )
    }
}

fun DragPuzzleState.revealHint(level: Level): DragPuzzleState {
    if (solved) return this
    return copy(hintsShown = minOf(hintsShown + 1, level.text.hints.size))
}
