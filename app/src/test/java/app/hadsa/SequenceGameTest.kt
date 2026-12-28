package app.hadsa

import app.hadsa.domain.scene.SequenceGame
import app.hadsa.domain.scene.SequenceGame.Result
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
}
