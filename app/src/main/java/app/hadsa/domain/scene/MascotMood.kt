package app.hadsa.domain.scene

import app.hadsa.domain.Proximity

/** حالات وجه الشخصية: Showcase هي الحركة الكاملة القديمة للشاشات الرئيسية؛ البقية لتفاعل المراحل. */
enum class MascotMood { Showcase, Calm, Surprised, Excited, Happy }

/** مقادير الرسم لكل حالة (بلا Android فتُختبر). marks = نسبة علامات التعجب الظاهرة 0..1. */
data class MascotLook(val eyeScale: Float, val bulb: Float, val marks: Float, val bob: Float, val questions: Boolean) {
    companion object {
        fun of(m: MascotMood): MascotLook = when (m) {
            MascotMood.Showcase -> MascotLook(1f, 1f, 1f, 1f, true)
            MascotMood.Calm -> MascotLook(1f, 0.35f, 0f, 0.4f, false)
            MascotMood.Surprised -> MascotLook(1.14f, 0.6f, 0.5f, 0.8f, false)
            MascotMood.Excited -> MascotLook(1.1f, 0.9f, 1f, 1.8f, false)
            MascotMood.Happy -> MascotLook(1f, 1f, 1f, 2.4f, false)
        }
    }
}

/** القرب الذي تبلّغ عنه المرحلة → حالة وجه الشخصية. لا «خطأ» هنا: الابتعاد يعني الهدوء فقط. */
fun moodFor(proximity: Proximity?, solved: Boolean): MascotMood = when {
    solved -> MascotMood.Happy
    proximity == Proximity.HIT -> MascotMood.Happy
    proximity == Proximity.CLOSE -> MascotMood.Excited
    proximity == Proximity.NEAR -> MascotMood.Surprised
    else -> MascotMood.Calm
}
