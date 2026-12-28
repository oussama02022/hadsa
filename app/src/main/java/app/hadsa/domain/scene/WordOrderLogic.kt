package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/**
 * ترتيب كلمات مثل: الكلمات `w1..wN` مكتوبة بترتيبها الصحيح (من اليمين)، وتُعرض مبعثرة في الصينية.
 * يسحب اللاعب كل كلمة إلى خانة. حين تمتلئ الخانات وتكون صحيحة يفوز.
 */
data class WordOrderSpec(val words: List<String>) {
    val n get() = words.size

    companion object {
        fun from(p: SceneParams): WordOrderSpec {
            val ws = (1..6).map { p.string("w$it", "") }.takeWhile { it.isNotEmpty() }
            return WordOrderSpec(if (ws.size >= 3) ws else listOf("يد", "واحدة", "لا", "تصفق"))
        }
    }
}

/** حالة الترتيب: الكلمة i هي التي مكانها الصحيح i (0 = الخانة اليمنى). */
class WordOrderState(val n: Int, seed: Int) {
    /** trayOrder[pos] = الكلمة التي مكانها الأصلي في الصينية pos. */
    val trayOrder: IntArray = shuffled(n, seed)
    val slotOf = IntArray(n) { -1 }

    fun trayPos(chip: Int) = trayOrder.indexOf(chip)

    fun chipAtSlot(slot: Int): Int = slotOf.indexOf(slot)

    /** وضع كلمة في خانة؛ إن كانت مشغولة تُزاح شاغلتها إلى خانة الكلمة السابقة أو الصينية. */
    fun place(chip: Int, slot: Int): Int {
        val displaced = chipAtSlot(slot)
        val from = slotOf[chip]
        if (displaced == chip) return -1
        slotOf[chip] = slot
        if (displaced >= 0) slotOf[displaced] = from // -1 = الصينية
        return displaced
    }

    fun remove(chip: Int) { slotOf[chip] = -1 }

    val full get() = slotOf.all { it >= 0 }
    val correct get() = (0 until n).all { slotOf[it] == it }

    companion object {
        /** خلط ثابت بالبذرة، ولا يعيد الترتيب الصحيح أبداً. */
        fun shuffled(n: Int, seed: Int): IntArray {
            val a = IntArray(n) { it }
            var s = seed * 1103515245L + 12345L
            for (i in n - 1 downTo 1) {
                s = (s * 6364136223846793005L + 1442695040888963407L)
                val j = ((s ushr 33) % (i + 1)).toInt()
                val t = a[i]; a[i] = a[j]; a[j] = t
            }
            if (a.indices.all { a[it] == it }) { val t = a[0]; a[0] = a[1]; a[1] = t }
            return a
        }
    }
}

object WordOrderLayout {
    const val SLOT_TOP = 0.46
    const val TRAY_TOP = 0.70
    const val H = 0.10
    private const val LEFT = 0.05
    private const val RIGHT = 0.95
    private const val GAP = 0.02

    private fun row(pos: Int, n: Int, top: Double): CardRect {
        val cw = (RIGHT - LEFT - GAP * (n - 1)) / n
        val r = RIGHT - pos * (cw + GAP)
        return CardRect(r - cw, top, r, top + H)
    }

    fun slotRect(slot: Int, n: Int) = row(slot, n, SLOT_TOP)
    fun trayRect(pos: Int, n: Int) = row(pos, n, TRAY_TOP)

    /** أقرب خانة لمركز البطاقة، أو -1 إن كانت بعيدة. */
    fun nearestSlot(x: Double, y: Double, n: Int, aspect: Double): Int {
        var best = -1
        var bd = MAX_DIST
        for (i in 0 until n) {
            val r = slotRect(i, n)
            val d = TouchLogic.distance(x, y, r.cx, r.cy, aspect)
            if (d < bd) { bd = d; best = i }
        }
        return best
    }

    const val MAX_DIST = 0.16
}
