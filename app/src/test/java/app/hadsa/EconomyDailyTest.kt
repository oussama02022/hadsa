package app.hadsa

import app.hadsa.domain.daily.Daily
import app.hadsa.domain.economy.HintEconomy
import app.hadsa.domain.economy.HintOutcome
import app.hadsa.domain.economy.Wallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EconomyDailyTest {
    @Test
    fun `wallet earn and spend with no negative balance`() {
        val w = Wallet(10)
        assertTrue(w.earn(5, "win")); assertEquals(15, w.balance)
        assertFalse(w.spend(16, "x")); assertEquals(15, w.balance)
        assertTrue(w.spend(15, "x")); assertEquals(0, w.balance)
        assertFalse(w.earn(0, "z")); assertFalse(w.earn(-3, "z")); assertFalse(w.spend(0, "z"))
        assertFalse(Wallet(Int.MAX_VALUE).earn(1, "overflow"))
    }

    @Test
    fun `ledger is bounded and signed`() {
        val w = Wallet(0, maxLedger = 3)
        repeat(5) { w.earn(1, "e$it") }
        assertEquals(3, w.ledger.size)
        assertEquals("e4", w.ledger.last().reason)
        w.spend(2, "s")
        assertEquals(-2, w.ledger.last().delta)
    }

    @Test
    fun `first hint is free and later ones are charged`() {
        val e = HintEconomy(); val w = Wallet(30)
        assertEquals(HintOutcome.GrantedFree, e.request(1, w, adAvailable = false))
        assertEquals(30, w.balance)
        assertEquals(HintOutcome.GrantedPaid(20), e.request(2, w, false))
        assertEquals(10, w.balance)
    }

    @Test
    fun `not enough coins offers ad or denies`() {
        val e = HintEconomy(); val w = Wallet(10)
        assertEquals(HintOutcome.NeedsAd(50), e.request(3, w, adAvailable = true))
        assertEquals(HintOutcome.Denied(50), e.request(3, w, adAvailable = false))
        assertEquals(10, w.balance)
        assertTrue(e.rewardAd(w)); assertEquals(35, w.balance)
    }

    @Test
    fun `bad price table is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { HintEconomy(costs = mapOf(1 to 0, 2 to -1, 3 to 5)) }
        assertThrows(IllegalArgumentException::class.java) { HintEconomy(costs = mapOf(1 to 0)) }
    }

    @Test
    fun `daily seed is stable per day and differs between days`() {
        val d = Daily.epochDay(2026, 12, 28)
        assertEquals(Daily.seedFor(d), Daily.seedFor(d))
        assertNotEquals(Daily.seedFor(d), Daily.seedFor(d + 1))
        assertEquals(d + 1, Daily.epochDay(2026, 12, 29))
    }

    @Test
    fun `streak grows on consecutive days and resets on gap`() {
        var s = Daily.Streak(null, 0)
        s = s.completed(100); assertEquals(1, s.count)
        s = s.completed(100); assertEquals(1, s.count)
        s = s.completed(101); assertEquals(2, s.count)
        s = s.completed(105); assertEquals(1, s.count)
        s = s.completed(90); assertEquals(1, s.count) // تاريخ أقدم يُتجاهل
    }

    @Test
    fun `active streak is zero after a missed day`() {
        val s = Daily.Streak(100, 4)
        assertEquals(4, s.activeOn(100))
        assertEquals(4, s.activeOn(101))
        assertEquals(0, s.activeOn(102))
        assertEquals(0, Daily.Streak(null, 0).activeOn(5))
    }
}
