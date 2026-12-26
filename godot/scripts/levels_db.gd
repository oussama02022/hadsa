class_name LevelsDB
extends RefCounted
## يقرأ data/levels.json (يُولَّد بـ tools/make_levels.py).

static var worlds: Array = []
static var levels: Array = []


static func load_all() -> bool:
	if not levels.is_empty():
		return true
	var f := FileAccess.open("res://data/levels.json", FileAccess.READ)
	if f == null:
		return false
	var d = JSON.parse_string(f.get_as_text())
	if typeof(d) != TYPE_DICTIONARY:
		return false
	worlds = d["worlds"]
	levels = d["levels"]
	return not levels.is_empty()


static func count() -> int:
	return levels.size()


static func get_level(id: int) -> Dictionary:
	return levels[id - 1]
