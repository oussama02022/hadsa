package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.LampSwitchLogic
import app.hadsa.domain.scene.LampSwitchSpec
import app.hadsa.domain.scene.LampTouch
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LampSwitchLogicTest {
    private val spec = LampSwitchSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun switchBeatsLampBeatsWall() {
        assertEquals(LampTouch.SWITCH, LampSwitchLogic.classify(spec.switchX, spec.switchY, spec, aspect))
        assertEquals(LampTouch.LAMP, LampSwitchLogic.classify(spec.lampX, spec.lampY, spec, aspect))
        assertEquals(LampTouch.WALL, LampSwitchLogic.classify(0.1, 0.9, spec, aspect))
        val overlap = spec.copy(lampX = spec.switchX, lampY = spec.switchY)
        assertEquals(LampTouch.SWITCH, LampSwitchLogic.classify(spec.switchX, spec.switchY, overlap, aspect))
    }

    @Test fun nearnessGrowsTowardSwitchAndIsOneOnlyOnHit() {
        val far = LampSwitchLogic.nearness(0.1, 0.9, spec, aspect)
        val mid = LampSwitchLogic.nearness(spec.switchX - 0.3, spec.switchY, spec, aspect)
        val close = LampSwitchLogic.nearness(spec.switchX - 0.12, spec.switchY, spec, aspect)
        assertEquals(0f, far, 0f)
        assertTrue(far < mid && mid < close && close < 1f)
        assertEquals(1f, LampSwitchLogic.nearness(spec.switchX, spec.switchY, spec, aspect), 0f)
    }

    @Test fun missingParamsFallBackToDefaults() {
        assertEquals(0.9, spec.switchX, 0.0)
        val custom = LampSwitchSpec.from(SceneParams(mapOf("switchX" to 0.2, "switchY" to 0.6)))
        assertEquals(0.2, custom.switchX, 0.0)
    }

    @Test fun realSceneLevelParsesAndHitAreaIsReachable() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s001.json").readText(Charsets.UTF_8), "ar")
        assertEquals("lamp_switch", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val s = LampSwitchSpec.from(l.scene!!.params)
        assertTrue("المفتاح داخل اللوحة", s.switchX + s.radius <= 1.0 && s.switchX - s.radius >= 0.0)
        assertTrue("نصف قطر اللمس لا يقل عن 0.055", s.radius >= 0.055)
        assertEquals("المصباح لا يغطي المفتاح", LampTouch.SWITCH,
            LampSwitchLogic.classify(s.switchX, s.switchY, s, l.aspect))
    }
}
