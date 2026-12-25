package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.MirrorClockLogic
import app.hadsa.domain.scene.MirrorClockSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MirrorClockLogicTest {
    @Test fun mirrorIsAnInvolutionAndMatchesRealReflection() {
        for (t in 0 until 720) assertEquals(t, MirrorClockLogic.mirror(MirrorClockLogic.mirror(t)))
        // 4:25 تُرى في المرآة 7:35
        assertEquals(7 * 60 + 35, MirrorClockLogic.mirror(4 * 60 + 25))
        // زاويتا العقارب تنعكسان فعلاً: مجموع الزاويتين 0 أو 360 (باقي القسمة)
        for (t in 0 until 720 step 7) {
            val mt = MirrorClockLogic.mirror(t).toDouble()
            for ((x, y) in listOf(MirrorClockLogic.hourAngle(t.toDouble()) to MirrorClockLogic.hourAngle(mt), MirrorClockLogic.minuteAngle(t.toDouble()) to MirrorClockLogic.minuteAngle(mt))) {
                val sum = (x + y) % 360.0
                assertTrue(sum < 1e-6 || kotlin.math.abs(sum - 360.0) < 1e-6)
            }
        }
    }

    @Test fun dragAngleAndDeltaMinutes() {
        assertEquals(0.0, MirrorClockLogic.angleOf(0.0, -10.0), 1e-9) // أعلى
        assertEquals(90.0, MirrorClockLogic.angleOf(10.0, 0.0), 1e-9) // يمين
        assertEquals(180.0, MirrorClockLogic.angleOf(0.0, 10.0), 1e-9) // أسفل
        assertEquals(270.0, MirrorClockLogic.angleOf(-10.0, 0.0), 1e-9) // يسار
        assertEquals(15.0, MirrorClockLogic.deltaMinutes(0.0, 90.0), 1e-9)
        assertEquals(1.0, MirrorClockLogic.deltaMinutes(359.0, 5.0), 1e-9) // عبور الأعلى
        assertEquals(-1.0, MirrorClockLogic.deltaMinutes(5.0, 359.0), 1e-9)
    }

    @Test fun matchingToleranceAndTrap() {
        val spec = MirrorClockSpec(4 * 60 + 25, 10 * 60 + 10, 1)
        assertTrue(MirrorClockLogic.matches(4 * 60 + 25.0, spec.realMin, 1))
        assertTrue(MirrorClockLogic.matches(4 * 60 + 26.0, spec.realMin, 1))
        assertFalse(MirrorClockLogic.matches(4 * 60 + 28.0, spec.realMin, 1))
        assertFalse(MirrorClockLogic.matches(10 * 60 + 25.0, spec.realMin, 1)) // الدقائق صحيحة والساعة خطأ
        assertTrue(MirrorClockLogic.isMirrorTrap(7 * 60 + 35.0, spec))
        assertFalse(MirrorClockLogic.isMirrorTrap(4 * 60 + 25.0, spec))
        assertTrue(MirrorClockLogic.matches(719.5, 0, 1)) // التفاف 12:00
    }

    @Test fun randomWigglingRarelySolves() {
        // احتمال الإصابة العشوائية: نافذة 3 دقائق من 720 = 0.4%
        val spec = MirrorClockSpec(4 * 60 + 25, 0, 1)
        val hits = (0 until 720).count { MirrorClockLogic.matches(it.toDouble(), spec.realMin, spec.tolerance) }
        assertTrue(hits <= 4)
    }

    @Test fun realLevelIsUnambiguousAndParses() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s016.json").readText(Charsets.UTF_8), "ar")
        assertEquals("mirror_clock", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val sp = MirrorClockSpec.from(l.scene!!.params)
        assertFalse(MirrorClockLogic.isAmbiguous(sp))
        assertFalse(MirrorClockLogic.matches(sp.startMin.toDouble(), sp.realMin, sp.tolerance))
        assertFalse(MirrorClockLogic.matches(sp.startMin.toDouble(), MirrorClockLogic.mirror(sp.realMin), sp.tolerance))
    }

    @Test fun defaultsAreUnambiguous() {
        assertFalse(MirrorClockLogic.isAmbiguous(MirrorClockSpec.from(SceneParams())))
    }
}
