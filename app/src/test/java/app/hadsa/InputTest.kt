package app.hadsa

import app.hadsa.domain.input.Gesture
import app.hadsa.domain.input.GestureRecognizer
import app.hadsa.domain.input.HitTarget
import app.hadsa.domain.input.HitTest
import app.hadsa.domain.input.SwipeDir
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InputTest {
    @Test
    fun `quick press is a tap at the start point`() {
        val r = GestureRecognizer()
        r.down(10f, 20f, 0)
        r.move(12f, 21f, 30) // ضمن السماحية
        assertEquals(listOf<Gesture>(Gesture.Tap(10f, 20f)), r.up(12f, 21f, 60))
    }

    @Test
    fun `long press fires once and no tap afterwards`() {
        val r = GestureRecognizer(longPressMs = 400)
        r.down(5f, 5f, 0)
        assertTrue(r.tick(399).isEmpty())
        assertEquals(listOf<Gesture>(Gesture.LongPress(5f, 5f)), r.tick(400))
        assertTrue(r.tick(900).isEmpty())
        assertTrue(r.up(5f, 5f, 1000).isEmpty())
    }

    @Test
    fun `moving past slop starts a drag and cancels long press`() {
        val r = GestureRecognizer(slopPx = 20f)
        r.down(0f, 0f, 0)
        val g = r.move(30f, 0f, 50)
        assertEquals(Gesture.DragStart(0f, 0f), g[0])
        assertEquals(Gesture.DragMove(30f, 0f, 30f, 0f), g[1])
        assertTrue(r.tick(1000).isEmpty())
        assertTrue(r.up(30f, 0f, 1100).any { it is Gesture.DragEnd })
    }

    @Test
    fun `fast horizontal drag ends with swipe right`() {
        val r = GestureRecognizer()
        r.down(0f, 0f, 0)
        var t = 0L
        for (i in 1..6) { t += 16; r.move(i * 40f, 2f, t) } // ~2500 px/s
        val out = r.up(240f, 2f, t + 8)
        val sw = out.filterIsInstance<Gesture.Swipe>().single()
        assertEquals(SwipeDir.Right, sw.dir)
    }

    @Test
    fun `slow drag has no swipe`() {
        val r = GestureRecognizer()
        r.down(0f, 0f, 0)
        var t = 0L
        for (i in 1..10) { t += 100; r.move(0f, i * 10f, t) } // 100 px/s
        assertTrue(r.up(0f, 100f, t + 100).none { it is Gesture.Swipe })
    }

    @Test
    fun `vertical swipe directions`() {
        val r = GestureRecognizer()
        r.down(0f, 300f, 0)
        var t = 0L
        for (i in 1..6) { t += 16; r.move(0f, 300f - i * 40f, t) }
        val sw = r.up(0f, 60f, t + 8).filterIsInstance<Gesture.Swipe>().single()
        assertEquals(SwipeDir.Up, sw.dir)
    }

    @Test
    fun `events without down are ignored and cancel clears`() {
        val r = GestureRecognizer()
        assertTrue(r.move(1f, 1f, 0).isEmpty())
        assertTrue(r.up(1f, 1f, 1).isEmpty())
        r.down(0f, 0f, 0)
        r.cancel()
        assertTrue(!r.isActive)
        assertTrue(r.up(0f, 0f, 10).isEmpty())
    }

    @Test
    fun `small target is expanded to minimum touch size`() {
        val min = HitTest.minTouchPx(2f) // 96
        assertEquals(96f, min, 0f)
        val t = listOf(HitTarget("a", 100f, 100f, 20f, 20f))
        assertEquals("a", HitTest.hit(100f + 45f, 100f, t, min))
        assertNull(HitTest.hit(100f + 50f, 100f, t, min))
    }

    @Test
    fun `overlap picks nearest center and miss gives null`() {
        val t = listOf(
            HitTarget("a", 100f, 100f, 20f, 20f),
            HitTarget("b", 140f, 100f, 20f, 20f),
        )
        assertEquals("a", HitTest.hit(115f, 100f, t, 96f))
        assertEquals("b", HitTest.hit(125f, 100f, t, 96f))
        assertNull(HitTest.hit(1000f, 1000f, t, 96f))
    }

    @Test
    fun `large target keeps its own size`() {
        val t = listOf(HitTarget("big", 500f, 500f, 400f, 400f))
        assertEquals("big", HitTest.hit(690f, 500f, t, 96f))
        assertNull(HitTest.hit(710f, 500f, t, 96f))
    }
}
