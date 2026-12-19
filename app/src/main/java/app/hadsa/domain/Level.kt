package app.hadsa.domain

enum class LevelType { TOUCH, DRAG, DOUBT }

/** دائرة بإحداثيات نسبية للصورة (0..1). نصف القطر نسبةٌ من **عرض** الصورة. */
data class Circle(val x: Double, val y: Double, val radius: Double)

data class WarmRadii(val near: Double, val close: Double)

data class TouchSpec(val target: Circle, val warm: WarmRadii)

data class LevelText(
    val title: String,
    val instruction: String,
    val hints: List<String>,
    val aha: String,
)

data class Level(
    val id: String,
    val packId: String,
    val order: Int,
    val type: LevelType,
    val difficulty: String,
    val asset: String,
    /** عرض ÷ ارتفاع. */
    val aspect: Double,
    val text: LevelText,
    val coins: Int,
    /** غير null فقط عندما يكون type == TOUCH. */
    val touch: TouchSpec?,
)
