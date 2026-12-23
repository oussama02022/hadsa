package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.Proximity
import app.hadsa.domain.TouchPuzzleState
import app.hadsa.domain.onTap
import app.hadsa.domain.revealHint
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchPuzzleStateTest {
    private val level = LevelParser.parse(
        File("src/test/fixtures/levels/pack01/l001.json").readText(Charsets.UTF_8), "en",
    )
    private val tx = level.touch!!.target.x
    private val ty = level.touch!!.target.y

    @Test fun missDoesNotSolve() {
        val s = TouchPuzzleState().onTap(level, 0.05, 0.95)
        assertFalse(s.solved)
        assertEquals(Proximity.FAR, s.proximity)
        assertEquals(1, s.tapCount)
    }

    @Test fun hitSolves() {
        val s = TouchPuzzleState().onTap(level, tx, ty)
        assertTrue(s.solved)
        assertEquals(Proximity.HIT, s.proximity)
    }

    @Test fun tapsAfterSolveAreIgnored() {
        val solved = TouchPuzzleState().onTap(level, tx, ty)
        val again = solved.onTap(level, 0.05, 0.95)
        assertSame(solved, again)
        assertEquals(1, again.tapCount)
    }

    @Test fun hintsRevealOneByOneAndCap() {
        var s = TouchPuzzleState()
        repeat(5) { s = s.revealHint(level) }
        assertEquals(level.text.hints.size, s.hintsShown)
    }

    @Test fun noHintsAfterSolve() {
        val solved = TouchPuzzleState().onTap(level, tx, ty)
        assertSame(solved, solved.revealHint(level))
    }
}
