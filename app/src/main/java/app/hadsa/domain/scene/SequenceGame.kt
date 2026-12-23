package app.hadsa.domain.scene

/**
 * لعبة «كرّر التسلسل» النقية (مرحلة ترتيب القطة وغيرها): اللاعب يلمس العناصر بنفس الترتيب الذي رآه.
 * اللمسة الخاطئة تعيد العدّ من الصفر فقط (لا عقوبة)، ويُبلَّغ ليُعاد عرض التسلسل.
 */
class SequenceGame(private val order: List<Int>) {
    init { require(order.isNotEmpty()) { "التسلسل فارغ" } }

    enum class Result { CORRECT, RESET, DONE, IGNORED }

    var progress = 0; private set
    var resets = 0; private set
    val solved: Boolean get() = progress >= order.size
    val size: Int get() = order.size

    fun tap(item: Int): Result {
        if (solved) return Result.IGNORED
        return if (item == order[progress]) {
            progress++
            if (solved) Result.DONE else Result.CORRECT
        } else {
            progress = 0
            resets++
            Result.RESET
        }
    }

    /** القرب = نسبة ما أُصيب من التسلسل (دون 1 قبل الحل). */
    fun nearness(): Float = if (solved) 1f else (progress.toFloat() / order.size * 0.95f).coerceIn(0f, 0.99f)

    companion object {
        /** يقرأ نص مثل "012" إلى قائمة أرقام؛ ما ليس رقماً أو خارج [0, count) يُهمل، وإن فرغ يُرجع الترتيب الطبيعي. */
        fun parseOrder(text: String, count: Int): List<Int> {
            val l = text.mapNotNull { it.digitToIntOrNull() }.filter { it in 0 until count }
            return l.ifEmpty { (0 until count).toList() }
        }
    }
}
