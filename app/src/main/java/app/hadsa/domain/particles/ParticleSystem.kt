package app.hadsa.domain.particles

import app.hadsa.domain.core.Rng
import kotlin.math.cos
import kotlin.math.sin

/** وصف دفعة جسيمات. الزوايا بالراديان (0 = يمين، π/2 = أسفل في إحداثيات الشاشة). */
data class Burst(
    val x: Float,
    val y: Float,
    val count: Int,
    val speedMin: Float = 80f,
    val speedMax: Float = 260f,
    val angleMin: Float = 0f,
    val angleMax: Float = (2 * Math.PI).toFloat(),
    val lifeMs: Long = 700L,
    val size: Float = 8f,
    val gravity: Float = 400f,   // بكسل/ث² نحو الأسفل
    val drag: Float = 1.5f,      // تخميد السرعة في الثانية
    val kind: Int = 0,           // يحدّد الشكل/اللون في طبقة العرض
)

/**
 * جسيمات بسعة قصوى صلبة وبلا تخصيص ذاكرة أثناء التحديث (مصفوفات ثابتة).
 * حتمية بالبذرة. مع [reduceMotion] لا يُطلق شيء.
 */
class ParticleSystem(val capacity: Int = 200, private val rng: Rng) {
    init { require(capacity > 0) }

    var reduceMotion: Boolean = false

    private val px = FloatArray(capacity); private val py = FloatArray(capacity)
    private val vx = FloatArray(capacity); private val vy = FloatArray(capacity)
    private val age = LongArray(capacity); private val life = LongArray(capacity)
    private val size0 = FloatArray(capacity); private val grav = FloatArray(capacity)
    private val drg = FloatArray(capacity); private val kinds = IntArray(capacity)
    var aliveCount: Int = 0
        private set

    /** يطلق حتى [Burst.count] جسيم ضمن المتاح؛ يرجع العدد الفعلي. الفائض يُهمل (لا يطرد القديم). */
    fun emit(b: Burst): Int {
        if (reduceMotion || b.count <= 0) return 0
        val n = minOf(b.count, capacity - aliveCount)
        repeat(n) {
            val i = aliveCount++
            val a = b.angleMin + (b.angleMax - b.angleMin) * rng.nextDouble().toFloat()
            val s = b.speedMin + (b.speedMax - b.speedMin) * rng.nextDouble().toFloat()
            px[i] = b.x; py[i] = b.y
            vx[i] = cos(a) * s; vy[i] = sin(a) * s
            age[i] = 0; life[i] = b.lifeMs
            size0[i] = b.size; grav[i] = b.gravity; drg[i] = b.drag; kinds[i] = b.kind
        }
        return n
    }

    fun step(dtMs: Long) {
        val dt = dtMs.coerceIn(0L, 100L)
        if (dt == 0L) return
        val h = dt / 1000f
        var i = 0
        while (i < aliveCount) {
            age[i] += dt
            if (age[i] >= life[i]) { remove(i); continue }
            vy[i] += grav[i] * h
            val k = (1f - drg[i] * h).coerceAtLeast(0f)
            vx[i] *= k; vy[i] *= k
            px[i] += vx[i] * h; py[i] += vy[i] * h
            i++
        }
    }

    /** يمرّر كل جسيم حي: (x, y, حجم متناقص، شفافية 1→0، kind). */
    inline fun forEach(block: (x: Float, y: Float, size: Float, alpha: Float, kind: Int) -> Unit) {
        for (i in 0 until aliveCount) {
            val t = progress(i)
            block(x(i), y(i), size(i) * (1f - 0.5f * t), 1f - t, kind(i))
        }
    }

    fun x(i: Int) = px[i]
    fun y(i: Int) = py[i]
    fun size(i: Int) = size0[i]
    fun kind(i: Int) = kinds[i]
    fun progress(i: Int): Float = age[i].toFloat() / life[i].toFloat()

    fun clear() { aliveCount = 0 }

    private fun remove(i: Int) {
        val l = --aliveCount
        if (i != l) {
            px[i] = px[l]; py[i] = py[l]; vx[i] = vx[l]; vy[i] = vy[l]
            age[i] = age[l]; life[i] = life[l]; size0[i] = size0[l]
            grav[i] = grav[l]; drg[i] = drg[l]; kinds[i] = kinds[l]
        }
    }
}
