package app.hadsa

import app.hadsa.domain.generateStars
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarsTest {
    @Test fun sameSeedGivesSameStars() = assertEquals(generateStars(40, 7), generateStars(40, 7))

    @Test fun differentSeedGivesDifferentStars() = assertTrue(generateStars(40, 7) != generateStars(40, 8))

    @Test fun countIsRespectedAndNegativeIsEmpty() {
        assertEquals(55, generateStars(55, 1).size)
        assertEquals(0, generateStars(-3, 1).size)
    }

    @Test fun valuesAreInRange() {
        generateStars(200, 3).forEach {
            assertTrue(it.x in 0f..1f && it.y in 0f..1f)
            assertTrue(it.radiusDp in 0.6f..2.2f)
            assertTrue(it.brightness in 0.35f..1f)
            assertTrue(it.speed in 1..3)
            assertTrue(it.phase in 0f..6.2831855f)
        }
    }
}
