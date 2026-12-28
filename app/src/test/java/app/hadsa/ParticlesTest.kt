package app.hadsa

import app.hadsa.domain.core.Rng
import app.hadsa.domain.particles.Burst
import app.hadsa.domain.particles.ParticleSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParticlesTest {
    private fun sys(cap: Int = 50, seed: Long = 1L) = ParticleSystem(cap, Rng(seed))

    @Test
    fun `emit never exceeds capacity`() {
        val s = sys(50)
        assertEquals(30, s.emit(Burst(0f, 0f, 30)))
        assertEquals(20, s.emit(Burst(0f, 0f, 100)))
        assertEquals(0, s.emit(Burst(0f, 0f, 10)))
        assertEquals(50, s.aliveCount)
    }

    @Test
    fun `particles die after their life and free slots`() {
        val s = sys()
        s.emit(Burst(0f, 0f, 10, lifeMs = 300))
        repeat(10) { s.step(16) }
        assertEquals(10, s.aliveCount)
        repeat(10) { s.step(16) }
        assertEquals(0, s.aliveCount)
        assertEquals(5, s.emit(Burst(0f, 0f, 5)))
    }

    @Test
    fun `reduce motion emits nothing`() {
        val s = sys(); s.reduceMotion = true
        assertEquals(0, s.emit(Burst(0f, 0f, 20)))
        assertEquals(0, s.aliveCount)
    }

    @Test
    fun `same seed gives same positions`() {
        fun run(): List<Float> {
            val s = sys(seed = 7)
            s.emit(Burst(100f, 100f, 20))
            repeat(20) { s.step(16) }
            return (0 until s.aliveCount).map { s.x(it) + s.y(it) }
        }
        assertEquals(run(), run())
    }

    @Test
    fun `gravity pulls down and alpha fades`() {
        val s = sys()
        s.emit(Burst(0f, 0f, 1, speedMin = 0f, speedMax = 0f, gravity = 500f, lifeMs = 1000))
        repeat(20) { s.step(16) }
        assertTrue(s.y(0) > 10f)
        var a = 1f
        s.forEach { _, _, _, alpha, _ -> a = alpha }
        assertTrue(a < 1f && a > 0f)
    }

    @Test
    fun `huge dt is capped and zero dt is a no-op`() {
        val s = sys()
        s.emit(Burst(0f, 0f, 3, lifeMs = 150))
        s.step(0)
        assertEquals(3, s.aliveCount)
        s.step(100_000) // يُقصّ إلى 100ms فلا يُقتل الجسيم بقفزة غير منطقية بل يتقدّم 100ms فقط
        assertEquals(3, s.aliveCount)
    }

    @Test
    fun `clear empties the system`() {
        val s = sys(); s.emit(Burst(0f, 0f, 9)); s.clear()
        assertEquals(0, s.aliveCount)
    }
}
