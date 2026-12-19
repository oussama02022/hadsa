package app.hadsa.domain

import org.json.JSONArray
import org.json.JSONObject

/** يحوّل ملف مرحلة JSON (LEVEL_SCHEMA v1) إلى [Level] بنصوص لغة واحدة. */
object LevelParser {

    fun parse(json: String, languageTag: String): Level {
        val o = JSONObject(json)
        require(o.getInt("schemaVersion") == 1) { "schemaVersion غير مدعوم" }

        val type = LevelType.valueOf(o.getString("type").uppercase())
        val t = o.getJSONObject("text").getJSONObject(languageTag)

        return Level(
            id = o.getString("id"),
            packId = o.getString("packId"),
            order = o.getInt("order"),
            type = type,
            difficulty = o.getString("difficulty"),
            asset = o.getString("asset"),
            aspect = o.getDouble("imageAspectRatio"),
            text = LevelText(
                title = t.getString("title"),
                instruction = t.getString("instruction"),
                hints = t.getJSONArray("hints").toStringList(),
                aha = t.getString("aha"),
            ),
            coins = o.getJSONObject("reward").getInt("coins"),
            touch = if (type == LevelType.TOUCH) parseTouch(o.getJSONObject("touch")) else null,
        )
    }

    private fun parseTouch(o: JSONObject): TouchSpec {
        val tg = o.getJSONObject("target")
        val w = o.getJSONObject("warmRadii")
        return TouchSpec(
            target = Circle(tg.getDouble("x"), tg.getDouble("y"), tg.getDouble("radius")),
            warm = WarmRadii(w.getDouble("near"), w.getDouble("close")),
        )
    }

    private fun JSONArray.toStringList(): List<String> = List(length()) { getString(it) }
}
