package app.hadsa

import app.hadsa.domain.HintCooldown
import app.hadsa.domain.ceilSeconds
import app.hadsa.domain.cooldownsFor
import org.junit.Assert.assertEquals
import org.junit.Test

class HintCooldownHelpersTest {
    @Test fun ceilSecondsRoundsUp() {
        assertEquals(0, ceilSeconds(0))
        assertEquals(0, ceilSeconds(-5))
        assertEquals(1, ceilSeconds(1))
        assertEquals(1, ceilSeconds(1000))
        assertEquals(2, ceilSeconds(1001))
        assertEquals(20, ceilSeconds(20_000))
    }

    @Test fun cooldownsForThreeHintsMatchDefaults() =
        assertEquals(HintCooldown.DEFAULT_COOLDOWNS_MS, cooldownsFor(3))

    @Test fun cooldownsForFewerHintsTruncates() = assertEquals(listOf(0L, 20_000L), cooldownsFor(2))

    @Test fun cooldownsForMoreHintsRepeatsLast() =
        assertEquals(listOf(0L, 20_000L, 30_000L, 30_000L), cooldownsFor(4))

    @Test fun cooldownsForZeroHintsStillValid() {
        assertEquals(listOf(0L), cooldownsFor(0))
        HintCooldown({ 0L }, cooldownsFor(0)) // لا يرمي
    }
}
