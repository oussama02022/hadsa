package app.hadsa

import app.hadsa.domain.HapticPlan
import app.hadsa.domain.Proximity
import app.hadsa.domain.hapticPlan
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticPlanTest {
    @Test fun disabledMeansNoVibrationAtAnyProximity() {
        Proximity.entries.forEach { assertNull("$it", hapticPlan(enabled = false, proximity = it)) }
    }

    @Test fun enabledGivesAPlanForEveryProximity() {
        Proximity.entries.forEach { assertNotNull("$it", hapticPlan(enabled = true, proximity = it)) }
    }

    @Test fun intensityEscalatesFarToNearToClose() {
        fun amp(p: Proximity) = (hapticPlan(true, p) as HapticPlan.OneShot).amplitude
        assertTrue(amp(Proximity.FAR) < amp(Proximity.NEAR))
        assertTrue(amp(Proximity.NEAR) < amp(Proximity.CLOSE))
    }

    @Test fun durationEscalatesToo() {
        fun dur(p: Proximity) = (hapticPlan(true, p) as HapticPlan.OneShot).durationMs
        assertTrue(dur(Proximity.FAR) < dur(Proximity.NEAR))
        assertTrue(dur(Proximity.NEAR) < dur(Proximity.CLOSE))
    }

    @Test fun amplitudesAreInValidAndroidRange() {
        listOf(Proximity.FAR, Proximity.NEAR, Proximity.CLOSE).forEach {
            val a = (hapticPlan(true, it) as HapticPlan.OneShot).amplitude
            assertTrue("$it amplitude=$a", a in 1..255)
        }
    }

    @Test fun successIsADistinctPatternNotAPlainPulse() {
        assertTrue(hapticPlan(true, Proximity.HIT) is HapticPlan.Waveform)
    }
}
