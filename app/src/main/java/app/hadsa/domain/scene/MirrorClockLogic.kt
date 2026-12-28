package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

/**
 * «الساعة في المرآة»: المرآة تعكس ساعة حائط خلفك. الوقت الذي تراه في المرآة ليس الوقت الحقيقي
 * (المرآة تقلب يساراً بيميناً). اضبط ساعة يدك على الوقت الحقيقي ثم اضغط «تأكيد».
 * الدقائق الكلية من 0 إلى 719 (12 ساعة). انعكاس الوقت t هو (720 - t) mod 720.
 */
data class MirrorClockSpec(val realMin: Int, val startMin: Int, val tolerance: Int) {
    companion object {
        fun from(p: SceneParams): MirrorClockSpec {
            val h = p.int("realH", 4).coerceIn(1, 12) % 12
            val m = p.int("realM", 25).coerceIn(0, 59)
            val sh = p.int("startH", 10).coerceIn(1, 12) % 12
            val sm = p.int("startM", 10).coerceIn(0, 59)
            return MirrorClockSpec(h * 60 + m, sh * 60 + sm, p.int("tolerance", 1).coerceIn(0, 5))
        }
    }
}

object MirrorClockLogic {
    fun wrap(m: Double): Double = ((m % 720.0) + 720.0) % 720.0

    fun mirror(m: Int): Int = (720 - m % 720) % 720

    fun hourAngle(m: Double): Double = wrap(m) / 720.0 * 360.0
    fun minuteAngle(m: Double): Double = (wrap(m) % 60.0) * 6.0

    /** زاوية نقطة (dx,dy بالبكسل من المركز) بالدرجات مع عقارب الساعة بدءاً من الأعلى. */
    fun angleOf(dx: Double, dy: Double): Double {
        val a = atan2(dx, -dy) * 180.0 / PI
        return if (a < 0) a + 360.0 else a
    }

    /** فرق الزاوية الأقصر بين لمستين (−180..180) محوّلاً إلى دقائق (360° = 60 دقيقة). */
    fun deltaMinutes(prevAngle: Double, curAngle: Double): Double {
        var d = curAngle - prevAngle
        while (d > 180.0) d -= 360.0
        while (d < -180.0) d += 360.0
        return d / 6.0
    }

    private fun circDist(a: Double, b: Double): Double {
        val d = abs(wrap(a) - wrap(b))
        return minOf(d, 720.0 - d)
    }

    fun matches(player: Double, target: Int, tol: Int): Boolean = circDist(player, target.toDouble()) <= tol + 0.5

    /** هل ضبط اللاعب ما تقوله المرآة بدل الوقت الحقيقي؟ (فخ اللغز) */
    fun isMirrorTrap(player: Double, spec: MirrorClockSpec): Boolean = matches(player, mirror(spec.realMin), spec.tolerance)

    /** الوقت لا يُعرف بالانعكاس إن تطابق مع نفسه (6:00، 12:00…): تُرفض مثل هذه المراحل. */
    fun isAmbiguous(spec: MirrorClockSpec): Boolean = circDist(spec.realMin.toDouble(), mirror(spec.realMin).toDouble()) <= 15.0
}
