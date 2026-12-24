package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/** معاملات مشهد «اجذب القطة»، كلها نسب 0..1 من عرض اللوحة، بقيم افتراضية آمنة. */
data class CatFridgeSpec(
    val fridgeX: Double,
    val fridgeY: Double,
    val fridgeRadius: Double,
    val catX: Double,
    val catY: Double,
    val catRadius: Double,
    val keyX: Double,
    val keyY: Double,
    val keyRadius: Double,
    val near: Double,
) {
    companion object {
        fun from(p: SceneParams) = CatFridgeSpec(
            fridgeX = p.double("fridgeX", 0.2),
            fridgeY = p.double("fridgeY", 0.5),
            fridgeRadius = p.double("fridgeRadius", 0.16),
            catX = p.double("catX", 0.64),
            catY = p.double("catY", 0.66),
            catRadius = p.double("catRadius", 0.14),
            keyX = p.double("keyX", 0.64),
            keyY = p.double("keyY", 0.7),
            keyRadius = p.double("keyRadius", 0.09),
            near = p.double("near", 0.6),
        )
    }
}

enum class CatFridgeTouch { FRIDGE, CAT, KEY, OTHER }

/** ASLEEP: القطة نائمة فوق المفتاح. LURING: القطة تمشي نحو الثلاجة. REVEALED: المفتاح ظاهر. SOLVED: أُخذ المفتاح. */
enum class CatFridgePhase { ASLEEP, LURING, REVEALED, SOLVED }

object CatFridgeLogic {
    /** ماذا لمس اللاعب؟ بعد كشف المفتاح يغلب المفتاح؛ قبله الثلاجة تغلب القطة لو تداخلتا. */
    fun classify(x: Double, y: Double, s: CatFridgeSpec, aspect: Double, phase: CatFridgePhase): CatFridgeTouch {
        fun hit(cx: Double, cy: Double, r: Double) = TouchLogic.distance(x, y, cx, cy, aspect) <= r
        return when {
            phase == CatFridgePhase.REVEALED && hit(s.keyX, s.keyY, s.keyRadius) -> CatFridgeTouch.KEY
            phase == CatFridgePhase.ASLEEP && hit(s.fridgeX, s.fridgeY, s.fridgeRadius) -> CatFridgeTouch.FRIDGE
            phase == CatFridgePhase.ASLEEP && hit(s.catX, s.catY, s.catRadius) -> CatFridgeTouch.CAT
            else -> CatFridgeTouch.OTHER
        }
    }

    /** انتقال الحالة عند اللمس. لمس القطة وحده لا يغيّر شيئاً (تتمطّى وتعود). */
    fun onTouch(phase: CatFridgePhase, touch: CatFridgeTouch): CatFridgePhase = when {
        phase == CatFridgePhase.ASLEEP && touch == CatFridgeTouch.FRIDGE -> CatFridgePhase.LURING
        phase == CatFridgePhase.REVEALED && touch == CatFridgeTouch.KEY -> CatFridgePhase.SOLVED
        else -> phase
    }

    /** عند انتهاء حركة القطة تنكشف الجائزة. */
    fun lureFinished(phase: CatFridgePhase): CatFridgePhase =
        if (phase == CatFridgePhase.LURING) CatFridgePhase.REVEALED else phase

    /** كم اقتربت من الخطوة المطلوبة الآن: الثلاجة قبل الفتح، ثم المفتاح. لا تبلغ 1 إلا بالإصابة. */
    fun nearness(x: Double, y: Double, s: CatFridgeSpec, aspect: Double, phase: CatFridgePhase): Float {
        val (tx, ty, r) = when (phase) {
            CatFridgePhase.ASLEEP -> Triple(s.fridgeX, s.fridgeY, s.fridgeRadius)
            CatFridgePhase.REVEALED -> Triple(s.keyX, s.keyY, s.keyRadius)
            else -> return 0.9f
        }
        val d = TouchLogic.distance(x, y, tx, ty, aspect)
        if (d <= r) return 1f
        val span = (s.near - r).coerceAtLeast(1e-6)
        return (1.0 - (d - r) / span).coerceIn(0.0, 0.99).toFloat()
    }
}
