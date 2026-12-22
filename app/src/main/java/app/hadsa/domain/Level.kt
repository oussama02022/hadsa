package app.hadsa.domain

enum class LevelType { TOUCH, DRAG, DOUBT }

/** دائرة بإحداثيات نسبية للصورة (0..1). نصف القطر نسبةٌ من **عرض** الصورة. */
data class Circle(val x: Double, val y: Double, val radius: Double)

data class WarmRadii(val near: Double, val close: Double)

data class TouchSpec(val target: Circle, val warm: WarmRadii)

data class DragItem(val id: String, val startX: Double, val startY: Double)

data class DragSlot(val id: String, val circle: Circle, val accepts: String)

/** [warm] اختياري في ملف المرحلة؛ الافتراضي [DEFAULT_DRAG_WARM] (T-219). */
data class DragSpec(val items: List<DragItem>, val slots: List<DragSlot>, val warm: WarmRadii = DEFAULT_DRAG_WARM)

val DEFAULT_DRAG_WARM = WarmRadii(near = 0.30, close = 0.15)

/** الجواب الظاهر الخاطئ؛ الضغط عليه يعطي تلميحاً [nudge] (مفتاح) لا عقوبة. */
data class Decoy(val circle: Circle, val nudge: String)

data class DoubtSpec(val decoys: List<Decoy>, val answer: Circle)

data class LevelText(
    val title: String,
    val instruction: String,
    val hints: List<String>,
    val aha: String,
    /** نصوص تلميح الفخ بمفتاح `nudge` (T-218)؛ المفتاح الناقص يرجع للنص العام الاحتياطي في الواجهة. */
    val nudges: Map<String, String> = emptyMap(),
    /** تسميات قصيرة لعناصر «اسحب» بمعرّف العنصر (T-217)؛ الاحتياطي رقم العنصر. */
    val itemLabels: Map<String, String> = emptyMap(),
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
    /** غير null فقط عندما يكون type == DRAG. */
    val drag: DragSpec? = null,
    /** غير null فقط عندما يكون type == DOUBT. */
    val doubt: DoubtSpec? = null,
)
