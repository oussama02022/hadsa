package app.hadsa

import app.hadsa.domain.HintCooldown
import app.hadsa.domain.MonotonicClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HintCooldownTest {
    private class FakeClock(var now: Long = 1_000L) : MonotonicClock {
        override fun nowMs(): Long = now
    }

    private val clock = FakeClock()
    private val cooldown = HintCooldown(clock)

    @Test fun firstHintIsAvailableImmediately() {
        assertEquals(0L, cooldown.remainingMs())
        assertTrue(cooldown.canReveal())
        assertTrue(cooldown.reveal())
        assertEquals(1, cooldown.revealedCount)
    }

    @Test fun secondHintWaitsTwentySecondsFromFirst() {
        cooldown.reveal()
        assertFalse(cooldown.canReveal())
        assertEquals(20_000L, cooldown.remainingMs())

        clock.now += 19_999L
        assertEquals(1L, cooldown.remainingMs())
        assertFalse(cooldown.reveal())
        assertEquals(1, cooldown.revealedCount)

        clock.now += 1L
        assertEquals(0L, cooldown.remainingMs())
        assertTrue(cooldown.reveal())
        assertEquals(2, cooldown.revealedCount)
    }

    @Test fun thirdHintIsMeasuredFromSecondNotFirst() {
        cooldown.reveal()
        clock.now += 25_000L // تأخر اللاعب قبل طلب الثاني
        assertTrue(cooldown.reveal())
        assertEquals(30_000L, cooldown.remainingMs())

        clock.now += 29_999L
        assertFalse(cooldown.canReveal())
        clock.now += 1L
        assertTrue(cooldown.reveal())
        assertEquals(3, cooldown.revealedCount)
    }

    @Test fun nothingRemainingOnceAllRevealed() {
        repeat(3) {
            assertTrue(cooldown.reveal())
            clock.now += 60_000L
        }
        assertTrue(cooldown.allRevealed)
        assertNull(cooldown.remainingMs())
        assertFalse(cooldown.canReveal())
        assertFalse(cooldown.reveal())
        assertEquals(3, cooldown.revealedCount)
    }

    @Test fun failedRevealDoesNotRestartTheTimer() {
        cooldown.reveal()
        clock.now += 10_000L
        assertFalse(cooldown.reveal())
        assertEquals(10_000L, cooldown.remainingMs())
    }

    @Test fun clockGoingBackwardsNeverUnlocksEarlyOrCrashes() {
        cooldown.reveal()
        clock.now -= 5_000L
        assertEquals(20_000L, cooldown.remainingMs())
        assertFalse(cooldown.canReveal())
    }

    @Test fun resetStartsAFreshLevel() {
        cooldown.reveal()
        cooldown.reveal().also { assertFalse(it) }
        cooldown.reset()
        assertEquals(0, cooldown.revealedCount)
        assertTrue(cooldown.canReveal())
        assertTrue(cooldown.reveal())
    }

    @Test fun customCooldownsAreHonoured() {
        val custom = HintCooldown(clock, listOf(0L, 5_000L))
        assertEquals(2, custom.totalHints)
        custom.reveal()
        assertEquals(5_000L, custom.remainingMs())
        clock.now += 5_000L
        assertTrue(custom.reveal())
        assertTrue(custom.allRevealed)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyCooldownsAreRejected() {
        HintCooldown(clock, emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun firstHintMustBeFree() {
        HintCooldown(clock, listOf(1_000L, 2_000L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeCooldownsAreRejected() {
        HintCooldown(clock, listOf(0L, -1L))
    }
}
