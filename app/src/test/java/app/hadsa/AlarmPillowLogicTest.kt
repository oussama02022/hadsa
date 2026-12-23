package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.AlarmPillowLogic
import app.hadsa.domain.scene.AlarmPillowSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmPillowLogicTest {
    private val spec = AlarmPillowSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun grabsOnlyNearTheClock() {
        assertTrue(AlarmPillowLogic.grabs(spec.alarmX, spec.alarmY, spec.alarmX, spec.alarmY, spec, aspect))
        assertFalse(AlarmPillowLogic.grabs(0.05, 0.95, spec.alarmX, spec.alarmY, spec, aspect))
    }

    @Test fun muffledOnlyInsidePillow() {
        assertTrue(AlarmPillowLogic.isMuffled(spec.pillowX, spec.pillowY, spec, aspect))
        assertFalse(AlarmPillowLogic.isMuffled(spec.alarmX, spec.alarmY, spec, aspect))
    }

    @Test fun nearnessGrowsAsClockApproachesPillowAndIsOneInside() {
        val start = AlarmPillowLogic.nearness(spec.alarmX, spec.alarmY, spec, aspect)
        val mid = AlarmPillowLogic.nearness(0.45, 0.6, spec, aspect)
        assertTrue(start < mid && mid < 1f)
        assertEquals(1f, AlarmPillowLogic.nearness(spec.pillowX, spec.pillowY, spec, aspect), 0f)
    }

    @Test fun tapsIncreaseMadnessUpToCap() {
        var m = AlarmPillowLogic.MIN_MADNESS
        repeat(20) { val n = AlarmPillowLogic.madnessAfterTap(m); assertTrue(n >= m); m = n }
        assertEquals(AlarmPillowLogic.MAX_MADNESS, m, 0f)
    }

    @Test fun shakeIsDeterministicBoundedAndZeroWhenCalm() {
        assertEquals(AlarmPillowLogic.shakeX(1.234, 0.8f, 0.01), AlarmPillowLogic.shakeX(1.234, 0.8f, 0.01), 0.0)
        for (i in 0..200) {
            val t = i * 0.037
            assertTrue(Math.abs(AlarmPillowLogic.shakeX(t, 1f, 0.01)) <= 0.01 + 1e-12)
            assertTrue(Math.abs(AlarmPillowLogic.shakeY(t, 0.5f, 0.01)) <= 0.005 + 1e-12)
        }
        assertEquals(0.0, AlarmPillowLogic.shakeX(2.0, 0f, 0.01), 0.0)
    }

    @Test fun realLevelGeometryIsReachable() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s004.json").readText(Charsets.UTF_8), "ar")
        assertEquals("alarm_pillow", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val s = AlarmPillowSpec.from(l.scene!!.params)
        assertFalse("المنبّه لا يبدأ مكتوماً", AlarmPillowLogic.isMuffled(s.alarmX, s.alarmY, s, l.aspect))
        assertTrue(s.pillowX - s.pillowRadius >= 0.0 && s.pillowX + s.pillowRadius <= 1.0)
        assertTrue(s.alarmRadius >= 0.1)
    }
}
