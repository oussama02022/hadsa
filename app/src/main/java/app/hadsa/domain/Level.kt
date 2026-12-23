package app.hadsa.domain

enum class LevelType { TOUCH, DRAG, DOUBT, SCENE }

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

/** معاملات مشهد من JSON (أرقام/نصوص/منطقيات). القراءة بقيمة افتراضية فلا ينهار المشهد على حقل ناقص. */
data class SceneParams(val values: Map<String, Any> = emptyMap()) {
    fun double(key: String, default: Double): Double = (values[key] as? Number)?.toDouble() ?: default
    fun int(key: String, default: Int): Int = (values[key] as? Number)?.toInt() ?: default
    fun string(key: String, default: String): String = values[key] as? String ?: default
    fun bool(key: String, default: Boolean): Boolean = values[key] as? Boolean ?: default
}

/** مرحلة من نوع scene: [id] مشهد مسجّل في SceneRegistry (ADR-019) و[params] خاصة به. */
data class SceneSpec(val id: String, val params: SceneParams = SceneParams())

/** نسبة الصندوق الافتراضية لمرحلة مشهد (لا صورة فيها). */
const val DEFAULT_SCENE_ASPECT = 0.75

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
    /** غير null فقط عندما يكون type == SCENE. */
    val scene: SceneSpec? = null,
)
