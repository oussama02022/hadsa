package app.hadsa

import app.hadsa.domain.DoubtPuzzleState
import app.hadsa.domain.DoubtTap
import app.hadsa.domain.LevelParser
import app.hadsa.domain.LevelType
import app.hadsa.domain.onTap
import app.hadsa.domain.revealHint
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubtPuzzleStateTest {
    private val level = LevelParser.parse(
        File("src/test/fixtures/levels/pack01/l003.json").readText(Charsets.UTF_8), "en",
    )
    private val spec = level.doubt!!
    private val decoy = spec.decoys.first()

    @Test fun parserReadsDoubtSpec() {
        assertEquals(LevelType.DOUBT, level.type)
        assertNotNull(level.doubt)
        assertEquals("close_to_camera", decoy.nudge)
        assertEquals(0.08, spec.answer.radius, 0.0)
    }

    @Test fun decoyGivesNudgeWithoutSolvingOrPenalty() {
        val s = DoubtPuzzleState().onTap(level, decoy.circle.x, decoy.circle.y)
        assertFalse(s.solved)
        assertEquals(DoubtTap.Decoy("close_to_camera"), s.lastResult)
        assertEquals(1, s.tapCount)
    }

    @Test fun missIsNeutral() {
        val s = DoubtPuzzleState().onTap(level, 0.02, 0.98)
        assertFalse(s.solved)
        assertEquals(DoubtTap.Miss, s.lastResult)
    }

    @Test fun answerSolves() {
        val s = DoubtPuzzleState().onTap(level, spec.answer.x, spec.answer.y)
        assertTrue(s.solved)
        assertEquals(DoubtTap.Answer, s.lastResult)
    }

    @Test fun mistakeBeforeAnswerDoesNotBlockSolving() {
        val s = DoubtPuzzleState()
            .onTap(level, decoy.circle.x, decoy.circle.y)
            .onTap(level, spec.answer.x, spec.answer.y)
        assertTrue(s.solved)
        assertEquals(2, s.tapCount)
    }

    @Test fun tapsAfterSolveAreIgnored() {
        val solved = DoubtPuzzleState().onTap(level, spec.answer.x, spec.answer.y)
        assertSame(solved, solved.onTap(level, decoy.circle.x, decoy.circle.y))
        assertEquals(1, solved.tapCount)
    }

    @Test fun hintsRevealOneByOneAndCap() {
        var s = DoubtPuzzleState()
        repeat(5) { s = s.revealHint(level) }
        assertEquals(level.text.hints.size, s.hintsShown)
    }

    @Test fun noHintsAfterSolve() {
        val solved = DoubtPuzzleState().onTap(level, spec.answer.x, spec.answer.y)
        assertSame(solved, solved.revealHint(level))
    }
}
