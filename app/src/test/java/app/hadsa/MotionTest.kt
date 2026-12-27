package app.hadsa

import app.hadsa.domain.motion.Easings
import app.hadsa.domain.motion.Spring
import app.hadsa.domain.motion.SpringState
import app.hadsa.domain.motion.Timeline
import app.hadsa.domain.motion.Tween
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {
    private val all = mapOf(
        "linear" to Easings.Linear, "inQuad" to Easings.InQuad, "outQuad" to Easings.OutQuad,
        "inOutQuad" to Easings.InOutQuad, "outCubic" to Easings.OutCubic, "outBack" to Easings.OutBack,
        "outBounce" to Easings.OutBounce, "outElastic" to Easings.OutElastic,
    )

    @Test
    fun `every easing starts at 0 and ends at 1`() {
        for ((name, e) in all) {
            assertEquals("$name start", 0f, e.at(0f), 1e-4f)
            assertEquals("$name end", 1f, e.at(1f), 1e-4f)
        }
    }

    @Test
    fun `outQuad is monotonic`() {
        var prev = -1f
        for (i in 0..100) { val v = Easings.OutQuad.at(i / 100f); assertTrue(v >= prev); prev = v }
    }

    @Test
    fun `outBack overshoots then lands`() {
        val peak = (0..100).maxOf { Easings.OutBack.at(it / 100f) }
        assertTrue(peak > 1.05f)
    }

    @Test
    fun `outBounce never exceeds 1`() {
        assertTrue((0..200).all { Easings.OutBounce.at(it / 200f) <= 1.0001f })
    }

    @Test
    fun `tween clamps before and after`() {
        val t = Tween(10f, 20f, durationMs = 100, easing = Easings.Linear, delayMs = 50)
        assertEquals(10f, t.valueAt(0), 1e-4f)
        assertEquals(10f, t.valueAt(50), 1e-4f)
        assertEquals(15f, t.valueAt(100), 1e-4f)
        assertEquals(20f, t.valueAt(150), 1e-4f)
        assertEquals(20f, t.valueAt(9999), 1e-4f)
        assertEquals(150L, t.totalMs)
        assertTrue(t.isDone(150) && !t.isDone(149))
    }

    @Test
    fun `zero duration tween jumps at delay`() {
        val t = Tween(0f, 1f, 0, delayMs = 30)
        assertEquals(0f, t.valueAt(29), 1e-4f)
        assertEquals(1f, t.valueAt(30), 1e-4f)
    }

    @Test
    fun `timeline then is sequential`() {
        val tl = Timeline.build {
            then("a", Tween(0f, 1f, 100, Easings.Linear))
            then("b", Tween(0f, 1f, 100, Easings.Linear))
        }
        assertEquals(200L, tl.durationMs)
        val mid = tl.sample(50)
        assertEquals(0.5f, mid.getValue("a"), 1e-4f)
        assertEquals(0f, mid.getValue("b"), 1e-4f)
        val later = tl.sample(150)
        assertEquals(1f, later.getValue("a"), 1e-4f)
        assertEquals(0.5f, later.getValue("b"), 1e-4f)
    }

    @Test
    fun `timeline with runs in parallel`() {
        val tl = Timeline.build {
            then("a", Tween(0f, 1f, 100, Easings.Linear))
            with("b", Tween(0f, 10f, 200, Easings.Linear))
        }
        assertEquals(200L, tl.durationMs)
        val s = tl.sample(100)
        assertEquals(1f, s.getValue("a"), 1e-4f)
        assertEquals(5f, s.getValue("b"), 1e-4f)
    }

    @Test
    fun `timeline wait delays what follows`() {
        val tl = Timeline.build {
            then("a", Tween(0f, 1f, 100, Easings.Linear))
            wait(50)
            then("b", Tween(0f, 1f, 100, Easings.Linear))
        }
        assertEquals(0f, tl.sample(120).getValue("b"), 1e-4f)
        assertTrue(tl.sample(400).getValue("b") == 1f)
    }

    @Test
    fun `reduce motion gives final values immediately`() {
        val tl = Timeline.build {
            then("a", Tween(0f, 1f, 500))
            then("a", Tween(1f, 7f, 500))
        }
        assertEquals(7f, tl.sample(0, reduceMotion = true).getValue("a"), 1e-4f)
    }

    @Test
    fun `same key chained tweens hand over values`() {
        val tl = Timeline.build {
            then("x", Tween(0f, 10f, 100, Easings.Linear))
            then("x", Tween(10f, 0f, 100, Easings.Linear))
        }
        assertEquals(10f, tl.sample(100).getValue("x"), 1e-3f)
        assertEquals(5f, tl.sample(150).getValue("x"), 1e-3f)
    }

    @Test
    fun `spring converges and settles`() {
        val sp = Spring(220f, 24f)
        var st = SpringState(0f)
        repeat(300) { st = sp.step(st, 1f, 16) }
        assertTrue(sp.isSettled(st, 1f))
    }

    @Test
    fun `underdamped spring overshoots`() {
        val sp = Spring(300f, 6f)
        var st = SpringState(0f)
        var peak = 0f
        repeat(120) { st = sp.step(st, 1f, 16); if (st.x > peak) peak = st.x }
        assertTrue(peak > 1.1f)
    }

    @Test
    fun `spring is deterministic and frame-rate independent enough`() {
        val sp = Spring()
        var a = SpringState(0f); var b = SpringState(0f)
        repeat(60) { a = sp.step(a, 1f, 16) }
        repeat(60) { b = sp.step(b, 1f, 16) }
        assertEquals(a, b)
        var c = SpringState(0f)
        repeat(30) { c = sp.step(c, 1f, 32) }
        assertEquals(a.x, c.x, 0.02f)
    }
}
