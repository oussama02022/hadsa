package app.hadsa

import app.hadsa.domain.HapticPlan
import app.hadsa.domain.HapticProfile
import app.hadsa.domain.Proximity
import app.hadsa.domain.Pulse
import app.hadsa.domain.Screen
import app.hadsa.domain.backTarget
import app.hadsa.domain.hapticPlan
import app.hadsa.domain.sanitizeRestored
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticProfileTest {
    @Test fun defaultsAreTheValuesThatShippedBeforeTuning() {
        val d = HapticProfile.DEFAULT
        assertEquals(Pulse(15, 40), d.far)
        assertEquals(Pulse(30, 110), d.near)
        assertEquals(Pulse(55, 190), d.close)
    }

    @Test fun hitIsNotATunablePulse() = assertNull(HapticProfile.DEFAULT.pulseFor(Proximity.HIT))

    @Test fun withReplacesOnlyTheRequestedLevel() {
        val p = HapticProfile.DEFAULT.with(Proximity.NEAR, Pulse(99, 200))
        assertEquals(Pulse(99, 200), p.near)
        assertEquals(HapticProfile.DEFAULT.far, p.far)
        assertEquals(HapticProfile.DEFAULT.close, p.close)
    }

    @Test fun withHitChangesNothing() =
        assertEquals(HapticProfile.DEFAULT, HapticProfile.DEFAULT.with(Proximity.HIT, Pulse(10, 10)))

    @Test(expected = IllegalArgumentException::class) fun zeroAmplitudeIsRejected() { Pulse(10, 0) }

    @Test(expected = IllegalArgumentException::class) fun amplitudeAbove255IsRejected() { Pulse(10, 256) }

    @Test(expected = IllegalArgumentException::class) fun negativeDurationIsRejected() { Pulse(-5, 100) }

    @Test(expected = IllegalArgumentException::class) fun tooLongDurationIsRejected() { Pulse(Pulse.MAX_DURATION_MS + 1, 100) }

    @Test fun boundaryValuesAreAccepted() {
        Pulse(1, 1)
        Pulse(Pulse.MAX_DURATION_MS, 255)
    }

    @Test fun planFollowsTheProfile() {
        val custom = HapticProfile.DEFAULT.with(Proximity.FAR, Pulse(77, 33))
        assertEquals(HapticPlan.OneShot(77, 33), hapticPlan(true, Proximity.FAR, custom))
    }

    @Test fun disabledStillMeansNothingEvenWithACustomProfile() {
        val custom = HapticProfile.DEFAULT.with(Proximity.CLOSE, Pulse(300, 255))
        Proximity.entries.forEach { assertNull(hapticPlan(false, it, custom)) }
    }

    @Test fun successPatternIgnoresTheProfile() {
        val custom = HapticProfile.DEFAULT.with(Proximity.CLOSE, Pulse(300, 255))
        assertEquals(hapticPlan(true, Proximity.HIT), hapticPlan(true, Proximity.HIT, custom))
    }

    @Test fun textExportListsAllThreeLevels() {
        assertEquals("far=15ms/40 near=30ms/110 close=55ms/190", HapticProfile.DEFAULT.asText())
    }

    @Test fun tuningScreenIsNotRestoredInRelease() {
        assertEquals(Screen.HOME, sanitizeRestored(Screen.TUNING, debugBuild = false))
        assertEquals(Screen.TUNING, sanitizeRestored(Screen.TUNING, debugBuild = true))
    }

    @Test fun otherScreensAreNeverChangedBySanitize() {
        Screen.entries.filter { it != Screen.TUNING }.forEach {
            assertEquals(it, sanitizeRestored(it, debugBuild = false))
            assertEquals(it, sanitizeRestored(it, debugBuild = true))
        }
    }

    @Test fun tuningGoesBackToHome() = assertTrue(backTarget(Screen.TUNING, languageChosen = true) == Screen.HOME)
}
