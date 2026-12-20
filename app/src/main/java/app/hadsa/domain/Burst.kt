package app.hadsa.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** جسيم واحد في انفجار الاحتفال. الزاوية بالراديان، والسرعة كسر من نصف عرض اللوحة. */
data class Particle(val angle: Float, val speed: Float, val size: Float, val colorIndex: Int)

/** جسيمات حتمية (نفس البذرة = نفس الشكل) كي تُختبر. */
fun burstParticles(count: Int, colors: Int, seed: Int = 7): List<Particle> {
    require(count > 0 && colors > 0)
    val rnd = Random(seed)
    return List(count) { i ->
        Particle(
            angle = (i * 2 * PI / count).toFloat() + (rnd.nextFloat() - 0.5f) * 0.3f,
            speed = 0.45f + rnd.nextFloat() * 0.55f,
            size = 0.6f + rnd.nextFloat() * 0.8f,
            colorIndex = rnd.nextInt(colors),
        )
    }
}

/** موضع الجسيم عند التقدم [t] من 0 إلى 1 (انطلاق سريع ثم تباطؤ)، بإزاحة عن المركز. */
fun particleOffset(p: Particle, t: Float): Pair<Float, Float> {
    val c = t.coerceIn(0f, 1f)
    val eased = 1f - (1f - c) * (1f - c)
    return Pair(cos(p.angle) * p.speed * eased, sin(p.angle) * p.speed * eased)
}

/** شفافية الجسيم: ثابت أول نصف الوقت ثم يتلاشى. */
fun particleAlpha(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return if (c < 0.5f) 1f else (1f - (c - 0.5f) * 2f)
}
