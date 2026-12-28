package app.hadsa

import app.hadsa.domain.core.GameSettings
import app.hadsa.domain.core.MemoryStore
import app.hadsa.domain.core.VersionedSave
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveSettingsTest {
    @Test
    fun `first run stamps current version and returns empty`() {
        val s = MemoryStore()
        val save = VersionedSave(s, 2)
        assertTrue(save.load().isEmpty())
        assertEquals("2", s.get(VersionedSave.VERSION_KEY))
    }

    @Test
    fun `write then load roundtrip`() {
        val s = MemoryStore()
        val save = VersionedSave(s, 1)
        save.load()
        save.write("coins", "40")
        assertEquals(mapOf("coins" to "40"), VersionedSave(s, 1).load())
    }

    @Test
    fun `migration runs step by step`() {
        val s = MemoryStore()
        s.put(VersionedSave.VERSION_KEY, "1")
        s.put("coins", "5")
        val save = VersionedSave(
            s, 3,
            mapOf(
                1 to { m: Map<String, String> -> m + ("gems" to "0") },
                2 to { m: Map<String, String> -> m.mapValues { (k, v) -> if (k == "coins") (v.toInt() * 10).toString() else v } },
            ),
        )
        val out = save.load()
        assertEquals("50", out["coins"])
        assertEquals("0", out["gems"])
        assertEquals("3", s.get(VersionedSave.VERSION_KEY))
        assertEquals("50", s.get("coins"))
    }

    @Test
    fun `corrupt version is quarantined not crashed`() {
        val s = MemoryStore()
        s.put(VersionedSave.VERSION_KEY, "abc")
        s.put("coins", "9")
        val out = VersionedSave(s, 1).load()
        assertTrue(out.isEmpty())
        assertEquals("9", s.get("backup.coins"))
        assertNull(s.get("coins"))
        assertEquals("1", s.get(VersionedSave.VERSION_KEY))
    }

    @Test
    fun `newer version than app is quarantined`() {
        val s = MemoryStore()
        s.put(VersionedSave.VERSION_KEY, "9")
        s.put("x", "1")
        assertTrue(VersionedSave(s, 2).load().isEmpty())
        assertEquals("1", s.get("backup.x"))
    }

    @Test
    fun `missing migration step is quarantined`() {
        val s = MemoryStore()
        s.put(VersionedSave.VERSION_KEY, "1")
        s.put("x", "1")
        assertTrue(VersionedSave(s, 2).load().isEmpty())
        assertEquals("1", s.get("backup.x"))
    }

    @Test
    fun `reserved keys are refused`() {
        val save = VersionedSave(MemoryStore(), 1)
        var failed = false
        try { save.write(VersionedSave.VERSION_KEY, "7") } catch (e: IllegalArgumentException) { failed = true }
        assertTrue(failed)
    }

    @Test
    fun `settings defaults and roundtrip`() {
        val d = GameSettings()
        assertTrue(d.sound && d.haptics && !d.reduceMotion)
        val custom = GameSettings(sound = false, reduceMotion = true, idleHintDelayMs = 12_000)
        assertEquals(custom, GameSettings.fromMap(custom.toMap()))
    }

    @Test
    fun `settings tolerate bad values`() {
        val s = GameSettings.fromMap(mapOf("sound" to "maybe", "idleHintDelayMs" to "999999999", "haptics" to "false"))
        assertTrue(s.sound)
        assertFalse(s.haptics)
        assertEquals(GameSettings.MAX_IDLE_MS, s.idleHintDelayMs)
        assertEquals(GameSettings.MIN_IDLE_MS, GameSettings.fromMap(mapOf("idleHintDelayMs" to "5")).idleHintDelayMs)
    }
}
