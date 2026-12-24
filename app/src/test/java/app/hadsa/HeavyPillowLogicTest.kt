package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.HeavyPillowLogic
import app.hadsa.domain.scene.HeavyPillowSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeavyPillowLogicTest {
    private val spec = HeavyPillowSpec.from(SceneParams())
    private val none = List(spec.xs.size) { 0.0 to 0.0 }

    @Test fun hitFindsPillowAndMissesGaps() {
        assertEquals(2, HeavyPillowLogic.hit(0.5, spec.y, spec, none, 1.0))
        assertEquals(0, HeavyPillowLogic.hit(0.14, spec.y, spec, none, 1.0))
        assertEquals(-1, HeavyPillowLogic.hit(0.5, 0.05, spec, none, 1.0))
    }

    @Test fun lightFollowsFingerHeavyIsDamped() {
        assertEquals(0.3 to 0.0, HeavyPillowLogic.offsetFor(0, 0.3, 0.0, spec))
        val h = HeavyPillowLogic.offsetFor(spec.heavy, 0.3, 0.0, spec)
        assertEquals(0.3 * spec.ratio, h.first, 1e-9)
    }

    @Test fun heavyNeedsLongDragToReveal() {
        // سحب إصبع بقدر revealDist وحده لا يكفي لأن الوسادة تتحرك بجزء منه.
        val short = HeavyPillowLogic.offsetFor(spec.heavy, spec.revealDist, 0.0, spec)
        assertFalse(HeavyPillowLogic.revealed(short, spec, 1.0))
        val long = HeavyPillowLogic.offsetFor(spec.heavy, spec.revealDist / spec.ratio + 0.01, 0.0, spec)
        assertTrue(HeavyPillowLogic.revealed(long, spec, 1.0))
    }

    @Test fun revealDragIsReachableOnScreen() {
        // يجب أن يكون السحب المطلوب أقل من عرض الشاشة وإلا استحال الحل.
        assertTrue(spec.revealDist / spec.ratio < 1.0)
    }

    @Test fun nearnessGrowsAndStaysBelowOneUntilKey() {
        assertEquals(0f, HeavyPillowLogic.nearness(0.0 to 0.0, spec, 1.0), 0f)
        val mid = HeavyPillowLogic.nearness(spec.revealDist / 2 to 0.0, spec, 1.0)
        assertTrue(mid > 0.3f && mid < 0.6f)
        assertTrue(HeavyPillowLogic.nearness(1.0 to 0.0, spec, 1.0) < 1f)
    }

    @Test fun keyHitOnlyAtHeavyOriginalSpot() {
        assertTrue(HeavyPillowLogic.keyHit(spec.xs[spec.heavy], spec.y, spec, 1.0))
        assertFalse(HeavyPillowLogic.keyHit(spec.xs[0], spec.y, spec, 1.0))
    }

    @Test fun realLevelParses() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s012.json").readText(Charsets.UTF_8), "ar")
        assertEquals("heavy_pillow", l.scene!!.id)
        val s = HeavyPillowSpec.from(l.scene!!.params)
        assertEquals(5, s.xs.size)
        assertTrue(s.revealDist / s.ratio < 1.0)
    }
}
