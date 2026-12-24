package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.FlipDigitsLogic
import app.hadsa.domain.scene.FlipDigitsSpec
import app.hadsa.domain.scene.IdleHint
import app.hadsa.domain.scene.StopRainLogic
import app.hadsa.domain.scene.StopRainSpec
import app.hadsa.domain.scene.SunsetRoomLogic
import app.hadsa.domain.scene.SunsetRoomSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V2TricksLogicTest {
    private val rain = StopRainSpec.from(SceneParams())
    private val room = SunsetRoomSpec.from(SceneParams())
    private val flip = FlipDigitsSpec.from(SceneParams())

    // ---- تلميح الخمول ----
    @Test fun idleHintIsSilentUntilDelayThenPulsesWithinRange() {
        assertEquals(0f, IdleHint.strength(5000, 0, 9000), 0f)
        assertEquals(0f, IdleHint.strength(9000, 0, 9000), 0f)
        for (t in 9100L..12000L step 97L) {
            val v = IdleHint.strength(t, 0, 9000)
            assertTrue("t=$t v=$v", v in 0f..1f)
        }
        assertTrue(IdleHint.strength(12000, 0, 9000) > 0f)
    }

    @Test fun touchingResetsIdleHint() {
        assertTrue(IdleHint.strength(12000, 0, 9000) > 0f)
        assertEquals(0f, IdleHint.strength(12000, 11500, 9000), 0f)
    }

    // ---- أوقف المطر ----
    @Test fun rainStopsOnlyWhenWordIsFarEnough() {
        assertFalse(StopRainLogic.released(0.1, 0.0, rain, 0.5))
        assertTrue(StopRainLogic.released(rain.releaseDist + 0.01, 0.0, rain, 0.5))
    }

    @Test fun tappingCloudMakesRainHeavierButCapped() {
        val l0 = StopRainLogic.rainLevel(0.0, 0, rain)
        val l2 = StopRainLogic.rainLevel(0.0, 2, rain)
        val l99 = StopRainLogic.rainLevel(0.0, 99, rain)
        assertTrue(l2 > l0)
        assertEquals(StopRainLogic.rainLevel(0.0, rain.maxTaps, rain), l99, 1e-9)
    }

    @Test fun rainFadesToZeroWithProgress() {
        assertEquals(0.0, StopRainLogic.rainLevel(1.0, 3, rain), 1e-9)
        assertTrue(StopRainLogic.rainLevel(0.5, 0, rain) < StopRainLogic.rainLevel(0.0, 0, rain))
        assertTrue(StopRainLogic.nearness(1.0) < 1f)
    }

    // ---- أطفئ الغرفة ----
    @Test fun sunsetNeedsSunDownAndLampOff() {
        val sy = room.horizonY
        assertTrue(SunsetRoomLogic.solved(sy, false, room))
        assertFalse(SunsetRoomLogic.solved(sy, true, room))
        assertFalse(SunsetRoomLogic.solved(room.sunStartY, false, room))
    }

    @Test fun sunStaysInsideWindowAndNearHorizon() {
        val (x, y) = SunsetRoomLogic.clampSun(5.0, 5.0, room)
        assertTrue(x <= room.winRight && y <= room.horizonY + room.sunRadius * 1.5)
        val (x2, y2) = SunsetRoomLogic.clampSun(-5.0, -5.0, room)
        assertTrue(x2 >= room.winLeft && y2 >= room.winTop)
    }

    @Test fun lampAddsBrightnessAndSunsetReducesIt() {
        val day = SunsetRoomLogic.brightness(room.sunStartY, false, room)
        val night = SunsetRoomLogic.brightness(room.horizonY, false, room)
        assertTrue(night < day)
        assertTrue(SunsetRoomLogic.brightness(room.horizonY, true, room) > night)
    }

    @Test fun sunsetNearnessSteps() {
        assertEquals(0.8f, SunsetRoomLogic.nearness(room.horizonY, true, room), 0f)
        assertEquals(1f, SunsetRoomLogic.nearness(room.horizonY, false, room), 0f)
        assertTrue(SunsetRoomLogic.nearness(room.sunStartY, false, room) < 0.1f)
    }

    // ---- ٦ أكبر من ٩ ----
    @Test fun rotatingTheExpressionGivesTheTarget() {
        assertEquals("6>9", FlipDigitsLogic.rotate180("6<9"))
        assertEquals("9<6", FlipDigitsLogic.rotate180("9>6"))
        assertEquals(null, FlipDigitsLogic.rotate180("6<7"))
    }

    @Test fun realLevelTargetIsRotationOfExpression() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s003.json").readText(Charsets.UTF_8), "ar")
        val s = FlipDigitsSpec.from(l.scene!!.params)
        assertEquals(s.target, FlipDigitsLogic.rotate180(s.expr))
        assertNotEquals(s.expr, s.target)
    }

    private fun assertNotEquals(a: Any?, b: Any?) = assertTrue(a != b)

    @Test fun flippedOnlyNear180Degrees() {
        assertTrue(FlipDigitsLogic.isFlipped(180.0, flip))
        assertTrue(FlipDigitsLogic.isFlipped(-175.0, flip))
        assertFalse(FlipDigitsLogic.isFlipped(0.0, flip))
        assertFalse(FlipDigitsLogic.isFlipped(90.0, flip))
    }

    @Test fun deltaHandlesWraparound() {
        assertEquals(20.0, FlipDigitsLogic.delta(350.0, 10.0), 1e-9)
        assertEquals(-20.0, FlipDigitsLogic.delta(10.0, 350.0), 1e-9)
    }

    @Test fun flipNearnessRisesTowardHalfTurn() {
        assertTrue(FlipDigitsLogic.nearness(0.0) < FlipDigitsLogic.nearness(90.0))
        assertTrue(FlipDigitsLogic.nearness(90.0) < FlipDigitsLogic.nearness(170.0))
        assertTrue(FlipDigitsLogic.nearness(180.0) < 1f)
    }
}
