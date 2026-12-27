package app.hadsa

import app.hadsa.domain.core.EventBus
import app.hadsa.domain.core.GameEvent
import app.hadsa.domain.core.ManualClock
import app.hadsa.domain.core.Rng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreFoundationTest {
    @Test
    fun `same seed gives same sequence`() {
        val a = Rng(42); val b = Rng(42)
        repeat(100) { assertEquals(a.nextInt(1000), b.nextInt(1000)) }
    }

    @Test
    fun `different seeds differ`() {
        val a = Rng(1); val b = Rng(2)
        val sa = List(20) { a.nextInt(1_000_000) }
        val sb = List(20) { b.nextInt(1_000_000) }
        assertNotEquals(sa, sb)
    }

    @Test
    fun `nextInt stays in range and covers all values`() {
        val r = Rng(7)
        val seen = HashSet<Int>()
        repeat(2000) {
            val v = r.nextInt(6)
            assertTrue(v in 0..5)
            seen.add(v)
        }
        assertEquals(6, seen.size)
    }

    @Test
    fun `nextDouble is in unit interval`() {
        val r = Rng(9)
        repeat(1000) { val d = r.nextDouble(); assertTrue(d >= 0.0 && d < 1.0) }
    }

    @Test
    fun `shuffled keeps elements and does not touch original`() {
        val src = (1..20).toList()
        val out = Rng(5).shuffled(src)
        assertEquals(src, (1..20).toList())
        assertEquals(src.toSet(), out.toSet())
        assertEquals(20, out.size)
        assertNotEquals(src, out)
    }

    @Test
    fun `shuffled is deterministic by seed`() {
        val src = (1..10).toList()
        assertEquals(Rng(3).shuffled(src), Rng(3).shuffled(src))
    }

    @Test
    fun `fork does not disturb parent sequence`() {
        val a = Rng(11); val b = Rng(11)
        a.fork("hints").nextInt(100)
        assertEquals(b.nextInt(1000), a.nextInt(1000))
    }

    @Test
    fun `fork with different labels differs`() {
        val r = Rng(11)
        val x = List(10) { r.fork("a").nextInt(1000) }.distinct().size
        val y = r.fork("a").nextInt(1_000_000)
        val z = r.fork("b").nextInt(1_000_000)
        assertEquals(1, x)
        assertNotEquals(y, z)
    }

    @Test
    fun `manual clock moves only when advanced`() {
        val c = ManualClock(100)
        assertEquals(100, c.nowMs())
        c.advance(250)
        assertEquals(350, c.nowMs())
    }

    @Test
    fun `bus delivers by type in subscription order`() {
        val bus = EventBus()
        val log = mutableListOf<String>()
        bus.on<GameEvent.Solved> { log.add("a:" + it.levelId) }
        bus.on<GameEvent.Solved> { log.add("b:" + it.levelId) }
        bus.on<GameEvent.Failed> { log.add("f") }
        bus.emit(GameEvent.Solved("L1", 900))
        assertEquals(listOf("a:L1", "b:L1"), log)
    }

    @Test
    fun `cancel stops delivery and frees the listener`() {
        val bus = EventBus()
        var n = 0
        val sub = bus.on<GameEvent.Touched> { n++ }
        bus.emit(GameEvent.Touched(0.1f, 0.2f))
        sub.cancel()
        bus.emit(GameEvent.Touched(0.1f, 0.2f))
        assertEquals(1, n)
        assertEquals(0, bus.listenerCount())
    }

    @Test
    fun `cancel during delivery is safe`() {
        val bus = EventBus()
        var second = 0
        lateinit var s2: EventBus.Subscription
        bus.on<GameEvent.Failed> { s2.cancel() }
        s2 = bus.on<GameEvent.Failed> { second++ }
        bus.emit(GameEvent.Failed("L", "x"))
        assertEquals(0, second)
    }

    @Test
    fun `subscribe during delivery starts from next event`() {
        val bus = EventBus()
        var late = 0
        bus.on<GameEvent.HintUsed> {
            bus.on<GameEvent.HintUsed> { late++ }
        }
        bus.emit(GameEvent.HintUsed("L", 1))
        assertEquals(0, late)
        bus.emit(GameEvent.HintUsed("L", 2))
        assertEquals(1, late)
    }
}
