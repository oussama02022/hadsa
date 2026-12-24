package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.ThirdShadowLogic
import app.hadsa.domain.scene.ThirdShadowSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThirdShadowLogicTest {
    private val s = ThirdShadowSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun shadowsFollowTheLampButCurtainShadowDoesNot() {
        val a = ThirdShadowLogic.shadowOf(s.catX, s.catY, 0.3, 0.2, s.stretch)
        val b = ThirdShadowLogic.shadowOf(s.catX, s.catY, 0.7, 0.2, s.stretch)
        assertTrue(a.first > b.first) // المصباح يميناً → الظل يسار
        // ظلّ الستارة لا يعتمد على المصباح أصلاً: دالة وقت فقط.
        assertEquals(ThirdShadowLogic.curtainShadow(s, 1.0), ThirdShadowLogic.curtainShadow(s, 1.0))
    }

    @Test fun curtainShadowSwaysWithinAmplitude() {
        for (i in 0..40) {
            val c = ThirdShadowLogic.curtainShadow(s, i * 0.1)
            assertTrue(kotlin.math.abs(c.first - s.curtainX) <= s.sway + 1e-9)
            assertEquals(s.curtainY, c.second, 0.0)
        }
        assertEquals(s.curtainX, ThirdShadowLogic.curtainShadow(s, 0.0).first, 1e-9)
    }

    @Test fun hitAndNearness() {
        val c = ThirdShadowLogic.curtainShadow(s, 0.0)
        assertTrue(ThirdShadowLogic.hitsCurtain(c.first, c.second, s, 0.0, aspect))
        assertEquals(1f, ThirdShadowLogic.nearness(c.first, c.second, s, 0.0, aspect), 0f)
        assertFalse(ThirdShadowLogic.hitsCurtain(0.1, 0.9, s, 0.0, aspect))
        val far = ThirdShadowLogic.nearness(0.05, 0.95, s, 0.0, aspect)
        val mid = ThirdShadowLogic.nearness(c.first - 0.25, c.second, s, 0.0, aspect)
        assertTrue(far < mid && mid < 1f)
    }

    @Test fun lampGrab() {
        assertTrue(ThirdShadowLogic.grabsLamp(s.lampX, s.lampY, s.lampX, s.lampY, s, aspect))
        assertFalse(ThirdShadowLogic.grabsLamp(0.9, 0.9, s.lampX, s.lampY, s, aspect))
    }

    @Test fun realLevelParses() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s112.json").readText(Charsets.UTF_8), "ar")
        assertEquals("third_shadow", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val sp = ThirdShadowSpec.from(l.scene!!.params)
        assertTrue(sp.shadowRadius >= 0.055 && sp.lampRadius >= 0.055)
        assertTrue(sp.curtainX - sp.sway - sp.shadowRadius >= 0 && sp.curtainX + sp.sway + sp.shadowRadius <= 1)
    }
}
