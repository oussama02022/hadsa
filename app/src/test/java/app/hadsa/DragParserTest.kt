package app.hadsa

import app.hadsa.domain.DEFAULT_DRAG_WARM
import app.hadsa.domain.LevelParser
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-219: صلابة محلل مراحل «اسحب». */
class DragParserTest {
    private val dragJson: String = File("src/main/assets/levels/pack01").listFiles { f -> f.name.endsWith(".json") }!!
        .sortedBy { it.name }.map { it.readText(Charsets.UTF_8) }
        .first { JSONObject(it).getString("type") == "drag" }

    private fun message(json: String): String =
        try { LevelParser.parse(json, "en"); "" } catch (e: IllegalArgumentException) { e.message.orEmpty() }

    @Test fun realDragLevelParsesWithDefaultWarmRadii() {
        assertEquals(DEFAULT_DRAG_WARM, LevelParser.parse(dragJson, "en").drag!!.warm)
    }

    @Test fun warmRadiiFromLevelAreUsed() {
        val o = JSONObject(dragJson)
        o.getJSONObject("drag").put("warmRadii", JSONObject().put("near", 0.4).put("close", 0.2))
        val warm = LevelParser.parse(o.toString(), "en").drag!!.warm
        assertEquals(0.4, warm.near, 1e-9)
        assertEquals(0.2, warm.close, 1e-9)
    }

    @Test fun itemWithoutSlotFailsAtParseTime() {
        val o = JSONObject(dragJson)
        o.getJSONObject("drag").getJSONArray("slots").getJSONObject(0).put("accepts", "no_such_item")
        assertTrue(message(o.toString()).isNotBlank())
    }

    @Test fun duplicateItemIdFailsAtParseTime() {
        val o = JSONObject(dragJson)
        val items = o.getJSONObject("drag").getJSONArray("items")
        items.getJSONObject(1).put("id", items.getJSONObject(0).getString("id"))
        assertTrue(message(o.toString()).contains("مكرر"))
    }
}
