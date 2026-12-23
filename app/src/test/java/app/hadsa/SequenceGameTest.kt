package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.CatOrderLogic
import app.hadsa.domain.scene.CatOrderSpec
import app.hadsa.domain.scene.SequenceGame
import app.hadsa.domain.scene.SequenceGame.Result
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SequenceGameTest {
    @Test fun correctSequenceSolves() {
        val g = SequenceGame(listOf(0, 1, 2))
        assertEquals(Result.CORRECT, g.tap(0))
        assertEquals(Result.CORRECT, g.tap(1))
        assertEquals(Result.DONE, g.tap(2))
        assertTrue(g.solved)
        assertEquals(1f, g.nearness(), 0f)
    }

    @Test fun wrongTapResetsProgressOnlyAndCountsReset() {
        val g = SequenceGame(listOf(0, 1, 2))
        g.tap(0)
        assertEquals(Result.RESET, g.tap(2))
        assertEquals(0, g.progress)
        assertEquals(1, g.resets)
        assertFalse(g.solved)
        assertEquals(Result.CORRECT, g.tap(0)) // يمكن البدء من جديد
    }

    @Test fun tapsAfterSolveAreIgnored() {
        val g = SequenceGame(listOf(1))
        assertEquals(Result.DONE, g.tap(1))
        assertEquals(Result.IGNORED, g.tap(0))
        assertTrue(g.solved)
    }

    @Test fun nearnessGrowsWithProgressAndStaysBelowOne() {
        val g = SequenceGame(listOf(0, 1, 2))
        assertEquals(0f, g.nearness(), 0f)
        g.tap(0); val a = g.nearness()
        g.tap(1); val b = g.nearness()
        assertTrue(0f < a && a < b && b < 1f)
    }

    @Test fun parseOrderIsRobust() {
        assertEquals(listOf(0, 1, 2), SequenceGame.parseOrder("012", 3))
        assertEquals(listOf(2, 0), SequenceGame.parseOrder("2x0", 3))
        assertEquals(listOf(0, 1, 2), SequenceGame.parseOrder("", 3))
        assertEquals(listOf(0, 1, 2), SequenceGame.parseOrder("789", 3))
    }

    @Test fun realCatOrderLevelHasDistinctReachableItems() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s007.json").readText(Charsets.UTF_8), "ar")
        assertEquals("cat_order", l.scene!!.id)
        val s = CatOrderSpec.from(l.scene!!.params)
        for (i in 0 until 3) assertEquals(i, CatOrderLogic.itemAt(s.xs[i], s.ys[i], s, l.aspect))
        assertEquals(-1, CatOrderLogic.itemAt(0.02, 0.98, s, l.aspect))
        assertEquals(3, s.order.size)
        assertTrue(s.hitRadius >= 0.055)
    }

    @Test fun itemAtPicksTheNearestWhenOverlapping() {
        val s = CatOrderSpec.from(SceneParams()).copy(hitRadius = 1.0)
        assertEquals(1, CatOrderLogic.itemAt(s.xs[1], s.ys[1], s, 0.75))
    }
}
