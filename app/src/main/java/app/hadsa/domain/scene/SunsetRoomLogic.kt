package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/**
 * «أطفئ الغرفة»: الضوء يأتي من الشمس خلف النافذة. اسحب الشمس إلى ما وراء الأفق فيحلّ الليل.
 * المصباح خدعة: لمسه يشعله فقط (يجب أن يبقى مطفأً). الإحداثيات نسب (y بنسبة الارتفاع).
 */
data class SunsetRoomSpec(
    val winLeft: Double, val winTop: Double, val winRight: Double, val winBottom: Double,
    val horizonY: Double, val sunRadius: Double, val sunStartX: Double, val sunStartY: Double,
    val lampX: Double, val lampY: Double, val lampRadius: Double,
) {
    companion object {
        fun from(p: SceneParams) = SunsetRoomSpec(
            winLeft = p.double("winLeft", 0.18), winTop = p.double("winTop", 0.10),
            winRight = p.double("winRight", 0.82), winBottom = p.double("winBottom", 0.50),
            horizonY = p.double("horizonY", 0.40), sunRadius = p.double("sunRadius", 0.085),
            sunStartX = p.double("sunStartX", 0.5), sunStartY = p.double("sunStartY", 0.22),
            lampX = p.double("lampX", 0.78), lampY = p.double("lampY", 0.66), lampRadius = p.double("lampRadius", 0.09),
        )
    }
}

object SunsetRoomLogic {
    fun hitsSun(x: Double, y: Double, sx: Double, sy: Double, spec: SunsetRoomSpec, aspect: Double): Boolean =
        TouchLogic.distance(x, y, sx, sy, aspect) <= spec.sunRadius * 1.5

    fun hitsLamp(x: Double, y: Double, spec: SunsetRoomSpec, aspect: Double): Boolean =
        TouchLogic.distance(x, y, spec.lampX, spec.lampY, aspect) <= spec.lampRadius

    /** الشمس تتحرك داخل النافذة فقط، ولا تنزل أكثر من نصف قطر تحت الأفق. */
    fun clampSun(x: Double, y: Double, spec: SunsetRoomSpec): Pair<Double, Double> =
        x.coerceIn(spec.winLeft + spec.sunRadius, spec.winRight - spec.sunRadius) to
            y.coerceIn(spec.winTop + spec.sunRadius, spec.horizonY + spec.sunRadius * 1.4)

    /** هبوط الشمس: 0 في مكانها الأول، 1 عند الأفق. */
    fun setProgress(sunY: Double, spec: SunsetRoomSpec): Double =
        ((sunY - spec.sunStartY) / (spec.horizonY - spec.sunStartY)).coerceIn(0.0, 1.0)

    fun sunDown(sunY: Double, spec: SunsetRoomSpec): Boolean = sunY >= spec.horizonY

    /** الحل: الشمس غابت والمصباح مطفأ. */
    fun solved(sunY: Double, lampOn: Boolean, spec: SunsetRoomSpec): Boolean = sunDown(sunY, spec) && !lampOn

    fun nearness(sunY: Double, lampOn: Boolean, spec: SunsetRoomSpec): Float = when {
        solved(sunY, lampOn, spec) -> 1f
        sunDown(sunY, spec) -> 0.8f
        else -> (setProgress(sunY, spec) * 0.7).toFloat()
    }

    /** سطوع الغرفة 0..1 (يُرسم): الشمس فوق = 1، ومصباح مشتعل يضيف. */
    fun brightness(sunY: Double, lampOn: Boolean, spec: SunsetRoomSpec): Double =
        ((1.0 - setProgress(sunY, spec)) * 0.85 + if (lampOn) 0.35 else 0.0).coerceIn(0.0, 1.0)
}
