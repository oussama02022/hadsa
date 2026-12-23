package app.hadsa

import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.DialogEscapeLogic
import app.hadsa.domain.scene.DialogEscapeSpec
import app.hadsa.domain.scene.DialogTouch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DialogEscapeLogicTest {
    private val s = DialogEscapeSpec.from(SceneParams())

    @Test fun classifiesOutsideBodyAndButtons() {
        assertEquals(DialogTouch.OUTSIDE, DialogEscapeLogic.classify(0.02, 0.02, s))
        assertEquals(DialogTouch.BODY, DialogEscapeLogic.classify(0.5, s.top + 0.05, s))
        assertEquals(DialogTouch.DECOY, DialogEscapeLogic.classify(0.5, s.top + s.height - 0.02, s))
    }

    @Test fun decoyIndexSplitsRowIntoThree() {
        val y = s.top + s.height - 0.02
        assertEquals(0, DialogEscapeLogic.decoyIndex(s.left + 0.01, y, s))
        assertEquals(1, DialogEscapeLogic.decoyIndex(0.5, y, s))
        assertEquals(2, DialogEscapeLogic.decoyIndex(s.left + s.width - 0.01, y, s))
        assertEquals(-1, DialogEscapeLogic.decoyIndex(0.5, s.top + 0.05, s))
    }

    @Test fun nearnessGrowsTowardEdgeAndIsOneOutside() {
        val deep = DialogEscapeLogic.nearness(0.5, s.top + s.height / 2, s)
        val nearEdge = DialogEscapeLogic.nearness(s.left + 0.02, s.top + s.height / 2, s)
        assertTrue(deep < nearEdge && nearEdge < 1f)
        assertEquals(1f, DialogEscapeLogic.nearness(0.02, 0.02, s), 0f)
    }

    @Test fun edgeIsInside() {
        assertTrue(DialogEscapeLogic.inside(s.left, s.top, s))
        assertEquals(DialogTouch.OUTSIDE, DialogEscapeLogic.classify(s.left - 0.001, s.top + 0.1, s))
    }
}
