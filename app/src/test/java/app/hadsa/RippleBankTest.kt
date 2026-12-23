package app.hadsa

import app.hadsa.domain.scene.RippleBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RippleBankTest {
    @Test fun emptyBankHasNoActiveRipples() {
        val b = RippleBank()
        assertFalse(b.anyActive(0))
        assertEquals(-1f, b.progress(0, 0), 0f)
    }

    @Test fun progressRunsFromZeroToOneThenEnds() {
        val b = RippleBank(capacity = 2, lifetimeMs = 600)
        b.add(0.2f, 0.8f, 1000)
        assertEquals(0f, b.progress(0, 1000), 1e-6f)
        assertEquals(0.5f, b.progress(0, 1300), 1e-6f)
        assertEquals(-1f, b.progress(0, 1600), 0f)
        assertTrue(b.anyActive(1599))
        assertFalse(b.anyActive(1600))
        assertEquals(0.2f, b.x(0), 0f)
        assertEquals(0.8f, b.y(0), 0f)
    }

    @Test fun oldestIsReplacedWhenFull() {
        val b = RippleBank(capacity = 2, lifetimeMs = 600)
        b.add(0.1f, 0.1f, 0)
        b.add(0.2f, 0.2f, 10)
        b.add(0.3f, 0.3f, 20)
        assertEquals(0.3f, b.x(0), 0f)
        assertEquals(0.2f, b.x(1), 0f)
    }
}
