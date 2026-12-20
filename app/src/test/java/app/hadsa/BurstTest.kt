package app.hadsa

import app.hadsa.domain.burstParticles
import app.hadsa.domain.particleAlpha
import app.hadsa.domain.particleOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BurstTest {
    @Test
    fun sameSeedGivesSameParticles() {
        assertEquals(burstParticles(20, 4, seed = 1), burstParticles(20, 4, seed = 1))
    }

    @Test
    fun countAndColorsInRange() {
        val ps = burstParticles(30, 3)
        assertEquals(30, ps.size)
        assertTrue(ps.all { it.colorIndex in 0..2 && it.speed in 0.45f..1f })
    }

    @Test
    fun startsAtCenterAndMovesOutward() {
        val p = burstParticles(8, 2)[0]
        assertEquals(0f, particleOffset(p, 0f).first, 1e-6f)
        val (x, y) = particleOffset(p, 1f)
        assertTrue(x * x + y * y > 0.1f)
    }

    @Test
    fun alphaFadesOut() {
        assertEquals(1f, particleAlpha(0.3f), 1e-6f)
        assertEquals(0f, particleAlpha(1f), 1e-6f)
        assertTrue(particleAlpha(0.75f) in 0.4f..0.6f)
    }
}
