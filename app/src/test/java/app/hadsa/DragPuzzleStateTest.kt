package app.hadsa

import app.hadsa.domain.Circle
import app.hadsa.domain.DragItem
import app.hadsa.domain.DragPuzzleState
import app.hadsa.domain.DragSlot
import app.hadsa.domain.DragSpec
import app.hadsa.domain.Level
import app.hadsa.domain.LevelText
import app.hadsa.domain.LevelType
import app.hadsa.domain.Proximity
import app.hadsa.domain.drop
import app.hadsa.domain.moveTo
import app.hadsa.domain.revealHint
import app.hadsa.domain.startDrag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DragPuzzleStateTest {
    // key1 يبدأ عند (0.25, 0.85) وخانته (0.30, 0.30)؛ key2 يبدأ عند (0.75, 0.85) وخانته (0.70, 0.30)
    private val level = Level(
        id = "t", packId = "t", order = 1, type = LevelType.DRAG, difficulty = "easy",
        asset = "x", aspect = 1.0, coins = 5,
        text = LevelText("t", "i", listOf("h1", "h2"), "aha"),
        touch = null,
        drag = DragSpec(
            items = listOf(DragItem("key1", 0.25, 0.85), DragItem("key2", 0.75, 0.85)),
            slots = listOf(
                DragSlot("door1", Circle(0.30, 0.30, 0.10), "key1"),
                DragSlot("door2", Circle(0.70, 0.30, 0.10), "key2"),
            ),
        ),
    )

    private fun fresh() = DragPuzzleState.initial(level)

    @Test fun startsUnsolvedWithAllItemsAtStart() {
        val s = fresh()
        assertFalse(s.solved)
        assertEquals(0.25 to 0.85, s.positions["key1"])
    }

    @Test fun touchingEmptySpaceStartsNoDrag() = assertNull(fresh().startDrag(level, 0.5, 0.5).dragging)

    @Test fun touchingItemStartsDrag() = assertEquals("key1", fresh().startDrag(level, 0.26, 0.84).dragging)

    @Test fun dropInsideCorrectSlotPlacesAndSnaps() {
        val s = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.32, 0.31).drop(level)
        assertTrue("key1" in s.placed)
        assertEquals(0.30 to 0.30, s.positions["key1"])
        assertNull(s.dragging)
        assertEquals(Proximity.HIT, s.proximity)
    }

    @Test fun dropInWrongSlotReturnsToStart() {
        val s = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.70, 0.30).drop(level)
        assertFalse("key1" in s.placed)
        assertEquals(0.25 to 0.85, s.positions["key1"])
    }

    @Test fun dropFarAwayReturnsToStartWithoutPenalty() {
        val s = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.9, 0.1).drop(level)
        assertFalse(s.solved)
        assertEquals(0, s.placed.size)
    }

    @Test fun midDragNeverClaimsFoundBeforeRelease() {
        val s = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.30, 0.30)
        assertEquals(Proximity.CLOSE, s.proximity)
    }

    @Test fun proximityGrowsWarmerWhileApproaching() {
        val far = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.9, 0.9).proximity
        val near = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.30, 0.55).proximity
        assertEquals(Proximity.FAR, far)
        assertEquals(Proximity.NEAR, near)
    }

    @Test fun solvedWhenAllPlaced() {
        var s = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.30, 0.30).drop(level)
        assertFalse(s.solved)
        s = s.startDrag(level, 0.75, 0.85).moveTo(level, 0.70, 0.30).drop(level)
        assertTrue(s.solved)
    }

    @Test fun placedItemCannotBePickedAgain() {
        val s = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.30, 0.30).drop(level)
        assertNull(s.startDrag(level, 0.30, 0.30).dragging)
    }

    @Test fun nothingHappensAfterSolve() {
        var s = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.30, 0.30).drop(level)
        s = s.startDrag(level, 0.75, 0.85).moveTo(level, 0.70, 0.30).drop(level)
        assertSame(s, s.startDrag(level, 0.5, 0.5))
        assertSame(s, s.revealHint(level))
    }

    @Test fun hintsCapAtAvailable() {
        var s = fresh()
        repeat(5) { s = s.revealHint(level) }
        assertEquals(2, s.hintsShown)
    }

    // --- T-122: لا ردّ قرب قديم بعد الإرجاع ---

    @Test fun wrongDropClearsStaleProximity() {
        val dragging = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.30, 0.31)
        assertEquals(Proximity.CLOSE, dragging.proximity) // كان سيبقى عالقاً بعد الإفلات
        val s = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.70, 0.30).drop(level)
        assertNull(s.proximity)
        assertFalse("key1" in s.placed)
    }

    @Test fun dropFarAwayClearsProximityToo() {
        val s = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.9, 0.1).drop(level)
        assertNull(s.proximity)
    }

    @Test fun startingNewDragClearsProximity() {
        val placed = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.30, 0.30).drop(level)
        assertEquals(Proximity.HIT, placed.proximity)
        val next = placed.startDrag(level, 0.75, 0.85)
        assertEquals("key2", next.dragging)
        assertNull(next.proximity)
    }

    @Test fun correctPlacementKeepsHitUntilNextDragStarts() {
        val placed = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.30, 0.30).drop(level)
        assertEquals(Proximity.HIT, placed.proximity)
        // لمس فراغ لا يبدأ سحباً: تبقى HIT كما هي
        assertEquals(Proximity.HIT, placed.startDrag(level, 0.5, 0.5).proximity)
    }

    @Test fun movingAfterNewDragStartShowsFreshProximity() {
        val placed = fresh().startDrag(level, 0.25, 0.85).moveTo(level, 0.30, 0.30).drop(level)
        val s = placed.startDrag(level, 0.75, 0.85).moveTo(level, 0.9, 0.9)
        assertEquals(Proximity.FAR, s.proximity)
    }
}
