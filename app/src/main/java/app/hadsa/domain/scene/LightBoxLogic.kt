package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams

/**
 * «الصندوق الخفيف»: ملصق على الصندوق مكتوب فيه «ثقيل جداً». الكلمتان بطاقتان قابلتان للسحب.
 * إسقاط كلمة «ثقيل» في السلّة = لم يعد الصندوق ثقيلاً فيرتفع ببالونات. إسقاط «جداً» لا يغيّر شيئاً (ما زال ثقيلاً).
 */
data class LightBoxSpec(val heavy: String, val very: String) {
    companion object {
        fun from(p: SceneParams) = LightBoxSpec(heavy = p.string("heavy", "ثقيل"), very = p.string("very", "جداً"))
    }
}

sealed interface DropResult {
    object Lifted : DropResult
    object WrongWord : DropResult
    object Back : DropResult
}

object LightBoxLogic {
    /** 0 = كلمة «ثقيل» (يمين)، 1 = «جداً» (يسار). المستطيلات نسب. */
    val CHIPS = listOf(CardRect(0.50, 0.505, 0.72, 0.595), CardRect(0.27, 0.505, 0.47, 0.595))
    val BOX = CardRect(0.22, 0.36, 0.78, 0.68)
    val BIN = CardRect(0.70, 0.74, 0.96, 0.95)
    const val GRAB_PAD = 0.02

    fun chipAt(x: Double, y: Double): Int {
        for (i in CHIPS.indices) {
            val c = CHIPS[i]
            if (x in (c.left - GRAB_PAD)..(c.right + GRAB_PAD) && y in (c.top - GRAB_PAD)..(c.bottom + GRAB_PAD)) return i
        }
        return -1
    }

    fun onBox(x: Double, y: Double) = BOX.contains(x, y)

    /** نقطة مركز البطاقة بعد السحب بإزاحة (dx,dy). */
    fun dropAt(chip: Int, dx: Double, dy: Double): DropResult {
        val c = CHIPS[chip]
        val cx = c.cx + dx
        val cy = c.cy + dy
        if (!BIN.contains(cx, cy)) return DropResult.Back
        return if (chip == 0) DropResult.Lifted else DropResult.WrongWord
    }

    /** ارتفاع الصندوق (نسبة من الارتفاع) بعد k∈[0,1] من حركة الطيران: يصعد حتى يخرج من الشاشة. */
    fun boxLift(k: Double): Double = -(k * k) * 0.75

    /** عدد اللمسات العشوائية التي تحلّ المرحلة دون سحب = 0. */
    fun solvesByTapAlone(): Boolean = false
}
