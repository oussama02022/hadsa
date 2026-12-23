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
            asset = o.optString("asset", ""),
            aspect = o.optDouble("imageAspectRatio", DEFAULT_SCENE_ASPECT),
            text = LevelText(
                title = t.getString("title"),
                instruction = t.getString("instruction"),
                hints = t.getJSONArray("hints").toStringList(),
                aha = t.getString("aha"),
                nudges = t.optJSONObject("nudges")?.let { n -> n.keys().asSequence().associateWith { n.getString(it) } }.orEmpty(),
                itemLabels = t.optJSONObject("itemLabels")?.let { n -> n.keys().asSequence().associateWith { n.getString(it) } }.orEmpty(),
            ),
            coins = o.getJSONObject("reward").getInt("coins"),
            touch = if (type == LevelType.TOUCH) parseTouch(o.getJSONObject("touch")) else null,
            drag = if (type == LevelType.DRAG) parseDrag(o.getJSONObject("drag")) else null,
            doubt = if (type == LevelType.DOUBT) parseDoubt(o.getJSONObject("doubt")) else null,
            scene = if (type == LevelType.SCENE) parseScene(o.getJSONObject("scene")) else null,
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

    private fun parseDrag(o: JSONObject): DragSpec {
        val items = o.getJSONArray("items")
        val slots = o.getJSONArray("slots")
        val warm = o.optJSONObject("warmRadii")?.let { WarmRadii(it.getDouble("near"), it.getDouble("close")) }
            ?: DEFAULT_DRAG_WARM
        val spec = DragSpec(
            items = List(items.length()) {
                val i = items.getJSONObject(it)
                DragItem(i.getString("id"), i.getDouble("startX"), i.getDouble("startY"))
            },
            slots = List(slots.length()) {
                val s = slots.getJSONObject(it)
                DragSlot(s.getString("id"), Circle(s.getDouble("x"), s.getDouble("y"), s.getDouble("radius")), s.getString("accepts"))
            },
            warm = warm,
        )
        // T-219: خطأ قراءة واضح بدل استثناء أثناء اللعب.
        val itemIds = spec.items.map { it.id }
        require(itemIds.toSet().size == itemIds.size) { "drag.items: معرّف عنصر مكرر" }
        itemIds.forEach { id -> require(spec.slots.any { it.accepts == id }) { "drag: العنصر $id بلا خانة تقبله" } }
        spec.slots.forEach { s -> require(s.accepts in itemIds) { "drag: الخانة ${s.id} تقبل عنصراً غير موجود (${s.accepts})" } }
        return spec
    }

    private fun parseScene(o: JSONObject): SceneSpec {
        val p = o.optJSONObject("params")
        val values = p?.keys()?.asSequence()?.associateWith { p.get(it) }
            ?.filterValues { it is Number || it is String || it is Boolean }
            .orEmpty()
        return SceneSpec(o.getString("id"), SceneParams(values))
    }

    private fun parseDoubt(o: JSONObject): DoubtSpec {
        val decoys = o.getJSONArray("decoys")
        val a = o.getJSONObject("answer")
        return DoubtSpec(
            decoys = List(decoys.length()) {
                val d = decoys.getJSONObject(it)
                Decoy(Circle(d.getDouble("x"), d.getDouble("y"), d.getDouble("radius")), d.getString("nudge"))
            },
            answer = Circle(a.getDouble("x"), a.getDouble("y"), a.getDouble("radius")),
        )
    }

    private fun JSONArray.toStringList(): List<String> = List(length()) { getString(it) }
}
