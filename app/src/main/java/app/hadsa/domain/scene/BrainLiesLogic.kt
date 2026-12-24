package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams

/**
 * «الدماغ يكذب»: ثلاثة أزرار ملوّنة والدماغ يحذّر من واحد منها. الحل ضغط الزر المحذَّر منه.
 * [order] ألوان الأزرار من اليسار لليمين، و[target] لون الزر الصحيح، و[lines] عبارات الدماغ بالتدرّج.
 */
data class BrainLiesSpec(
    val order: List<String>,
    val target: String,
    val lines: List<String>,
    val winLine: String,
) {
    val targetIndex: Int get() = order.indexOf(target)

    companion object {
        fun from(p: SceneParams): BrainLiesSpec {
            val order = p.string("order", "green,red,blue").split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val lines = listOf(p.string("line0", ""), p.string("line1", ""), p.string("line2", "")).filter { it.isNotEmpty() }
            return BrainLiesSpec(
                order = order,
                target = p.string("target", "red"),
                lines = lines.ifEmpty { listOf("...") },
                winLine = p.string("winLine", "..."),
            )
        }
    }
}

sealed interface BrainPress {
    data object Target : BrainPress
    data class Decoy(val index: Int) : BrainPress
}

object BrainLiesLogic {
    fun press(index: Int, s: BrainLiesSpec): BrainPress =
        if (index == s.targetIndex) BrainPress.Target else BrainPress.Decoy(index)

    /** عبارة الدماغ بعد [decoyPresses] ضغطة على أزرار خادعة؛ الأخيرة تتكرر ولا تنفد. */
    fun lineFor(decoyPresses: Int, s: BrainLiesSpec): String =
        s.lines[decoyPresses.coerceAtLeast(0).coerceAtMost(s.lines.lastIndex)]
}
