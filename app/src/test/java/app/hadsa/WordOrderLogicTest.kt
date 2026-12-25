package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.WordOrderLayout
import app.hadsa.domain.scene.WordOrderSpec
import app.hadsa.domain.scene.WordOrderState
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordOrderLogicTest {
    @Test fun shuffleIsAPermutationAndNeverIdentity() {
        for (n in 3..6) for (seed in 0..60) {
            val a = WordOrderState.shuffled(n, seed)
            assertEquals((0 until n).toList(), a.sorted())
            assertFalse((0 until n).all { a[it] == it })
        }
    }

    @Test fun placingInOrderIsCorrect() {
        val st = WordOrderState(4, 1)
        for (i in 0 until 4) st.place(i, i)
        assertTrue(st.full)
        assertTrue(st.correct)
    }

    @Test fun wrongOrderIsFullButNotCorrect() {
        val st = WordOrderState(4, 1)
        st.place(1, 0); st.place(0, 1); st.place(2, 2); st.place(3, 3)
        assertTrue(st.full)
        assertFalse(st.correct)
    }

    @Test fun occupiedSlotSwapsOccupantBackToTrayOrToOldSlot() {
        val st = WordOrderState(4, 1)
        st.place(0, 2)
        assertEquals(0, st.place(1, 2)) // 0 عادت إلى الصينية
        assertEquals(-1, st.slotOf[0])
        assertEquals(2, st.slotOf[1])
        // سحب من خانة إلى خانة مشغولة: التبادل
        st.place(3, 0)
        assertEquals(3, st.place(1, 0))
        assertEquals(2, st.slotOf[3])
        assertEquals(0, st.slotOf[1])
    }

    @Test fun layoutHasNoOverlapAndRightToLeft() {
        val n = 4
        for (i in 0 until n - 1) assertTrue(WordOrderLayout.slotRect(i, n).left > WordOrderLayout.slotRect(i + 1, n).right)
        val r = WordOrderLayout.slotRect(2, n)
        assertEquals(2, WordOrderLayout.nearestSlot(r.cx, r.cy, n, 0.75))
        assertEquals(-1, WordOrderLayout.nearestSlot(0.5, 0.95, n, 0.75))
        assertTrue(WordOrderLayout.H >= 0.055)
    }

    @Test fun defaultsAndRealLevel() {
        assertEquals(4, WordOrderSpec.from(SceneParams()).n)
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s011.json").readText(Charsets.UTF_8), "ar")
        assertEquals("one_hand", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        assertEquals(4, WordOrderSpec.from(l.scene!!.params).n)
    }
}
