package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams

/** «أغلق النافذة»: نافذة منبثقة (نسب 0..1 من اللوحة) بأزرار مخادعة؛ الحل لمس ما خارجها. */
data class DialogEscapeSpec(
    val left: Double,
    val top: Double,
    val width: Double,
    val height: Double,
    val near: Double,
) {
    companion object {
        fun from(p: SceneParams) = DialogEscapeSpec(
            left = p.double("left", 0.1),
            top = p.double("top", 0.25),
            width = p.double("width", 0.8),
            height = p.double("height", 0.4),
            near = p.double("near", 0.25),
        )
    }
}

enum class DialogTouch { DECOY, BODY, OUTSIDE }

object DialogEscapeLogic {
    /** أزرار النافذة: صفّ في أسفلها (ثلاثة بعرض متساوٍ)؛ عددها وموضعها ثابتان في v1. */
    const val BUTTONS = 3
    const val BUTTON_ROW_FRACTION = 0.28 // ارتفاع الصف من ارتفاع النافذة

    fun inside(x: Double, y: Double, s: DialogEscapeSpec) =
        x >= s.left && x <= s.left + s.width && y >= s.top && y <= s.top + s.height

    fun classify(x: Double, y: Double, s: DialogEscapeSpec): DialogTouch = when {
        !inside(x, y, s) -> DialogTouch.OUTSIDE
        y >= s.top + s.height * (1 - BUTTON_ROW_FRACTION) -> DialogTouch.DECOY
        else -> DialogTouch.BODY
    }

    /** رقم الزر المخادع المضغوط (0..2) أو -1 إن لم تكن اللمسة على صفّ الأزرار. */
    fun decoyIndex(x: Double, y: Double, s: DialogEscapeSpec): Int {
        if (classify(x, y, s) != DialogTouch.DECOY) return -1
        return (((x - s.left) / s.width) * BUTTONS).toInt().coerceIn(0, BUTTONS - 1)
    }

    /** قرب اللمسة الداخلية من حافة النافذة: 0 في العمق، يقترب من 0.99 عند الحافة. */
    fun nearness(x: Double, y: Double, s: DialogEscapeSpec): Float {
        if (!inside(x, y, s)) return 1f
        val edge = minOf(x - s.left, s.left + s.width - x, y - s.top, s.top + s.height - y)
        return (1.0 - edge / s.near.coerceAtLeast(1e-6)).coerceIn(0.0, 0.99).toFloat()
    }
}
