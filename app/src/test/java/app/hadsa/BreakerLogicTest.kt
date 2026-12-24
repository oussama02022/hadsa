package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.BreakerLogic
import app.hadsa.domain.scene.BreakerSpec
import app.hadsa.domain.scene.BreakerTouch
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BreakerLogicTest {
    private val spec = BreakerSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun turningOffLightsTheNeighborAndWrapsAround() {
        val n = spec.count
        val m = BreakerLogic.toggle(BreakerLogic.allOn(n), 2, n)
        assertTrue(BreakerLogic.isLit(m, 3))
        assertEquals(n - 1, BreakerLogic.litCount(m))
        val m2 = BreakerLogic.toggle(m, 3, n) // يطفئ 3 فيضيء 4 (مضاء أصلاً)
        assertFalse(BreakerLogic.isLit(m2, 3))
        assertTrue(BreakerLogic.isLit(m2, 4))
        val m3 = BreakerLogic.toggle(m, n - 1, n) // الأخير يُشعل الأول
        assertTrue(BreakerLogic.isLit(m3, 0))
    }

    @Test fun allOffIsUnreachableByAnySequenceOfToggles() {
        val n = spec.count
        val seen = HashSet<Int>()
        val queue = ArrayDeque<Int>()
        queue.add(BreakerLogic.allOn(n)); seen.add(BreakerLogic.allOn(n))
        while (queue.isNotEmpty()) {
            val m = queue.removeFirst()
            for (i in 0 until n) {
                val nx = BreakerLogic.toggle(m, i, n)
                if (seen.add(nx)) queue.add(nx)
            }
        }
        assertFalse(seen.contains(0))
    }

    @Test fun breakerOnlyWorksAfterFridgeSlid() {
        val closed = BreakerLogic.classify(spec.fridgeX, spec.fridgeY, spec, aspect, 0.0)
        assertEquals(BreakerTouch.Fridge, closed)
        val partial = BreakerLogic.classify(spec.fridgeX, spec.fridgeY, spec, aspect, 0.5)
        assertTrue(partial != BreakerTouch.Breaker)
        assertEquals(BreakerTouch.Breaker, BreakerLogic.classify(spec.fridgeX, spec.fridgeY, spec, aspect, 1.0))
    }

    @Test fun bulbsAreClassifiedAndTrapGivesNoNearness() {
        for (i in 0 until spec.count) {
            assertEquals(BreakerTouch.Bulb(i), BreakerLogic.classify(spec.bulbX(i), spec.bulbY(i), spec, aspect, 0.0))
        }
        assertEquals(0f, BreakerLogic.nearness(BreakerTouch.Bulb(0)), 0f)
        assertEquals(1f, BreakerLogic.nearness(BreakerTouch.Breaker), 0f)
    }

    @Test fun realLevelHasNoOverlapBetweenBulbsAndFridge() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s010.json").readText(Charsets.UTF_8), "ar")
        assertEquals("breaker", l.scene!!.id)
        val s = BreakerSpec.from(l.scene!!.params)
        for (i in 0 until s.count) {
            val t = BreakerLogic.classify(s.bulbX(i), s.bulbY(i), s, l.aspect, 0.0)
            assertEquals(BreakerTouch.Bulb(i), t)
        }
        assertTrue(s.fridgeCenterX(1.0) - s.fridgeW / 2 > 0.0)
        assertTrue(s.fridgeCenterX(1.0) + s.fridgeW / 2 < s.fridgeX - s.breakerRadius) // القاطع منكشف كلياً
    }
}
