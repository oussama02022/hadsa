package app.hadsa.domain

import kotlin.random.Random

/** نجمة في خلفية الشاشات: [x] و[y] نسبة من العرض/الارتفاع، [radiusDp] نصف القطر، [speed] عدد صحيح (1..3) لسرعة الوميض، [phase] إزاحة بالراديان. */
data class Star(val x: Float, val y: Float, val radiusDp: Float, val brightness: Float, val speed: Int, val phase: Float)

/** نجوم الخلفية: ثابتة لنفس [seed] فلا تتغير بين إعادات الرسم. */
fun generateStars(count: Int, seed: Int): List<Star> {
    val rnd = Random(seed)
    return List(count.coerceAtLeast(0)) {
        Star(
            x = rnd.nextFloat(),
            y = rnd.nextFloat(),
            radiusDp = 0.6f + rnd.nextFloat() * 1.6f,
            brightness = 0.35f + rnd.nextFloat() * 0.65f,
            speed = 1 + rnd.nextInt(3),
            phase = rnd.nextFloat() * 6.2831855f,
        )
    }
}
