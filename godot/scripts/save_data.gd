class_name SaveData
extends RefCounted
## التقدّم المحفوظ: أعلى مرحلة مفتوحة ونجوم كل مرحلة.

static var path := "user://hadsa_save.json"
static var unlocked := 1
static var stars := {}   # "رقم المرحلة" -> نجوم (1..3)
static var _loaded := false


static func load_data() -> void:
	if _loaded:
		return
	_loaded = true
	if not FileAccess.file_exists(path):
		return
	var f := FileAccess.open(path, FileAccess.READ)
	var d = JSON.parse_string(f.get_as_text())
	if typeof(d) == TYPE_DICTIONARY:
		unlocked = maxi(1, int(d.get("unlocked", 1)))
		stars = d.get("stars", {})


static func save() -> void:
	var f := FileAccess.open(path, FileAccess.WRITE)
	if f:
		f.store_string(JSON.stringify({"unlocked": unlocked, "stars": stars}))


## للاختبارات ولقطات الشاشة: حالة معروفة بلا ملف.
static func set_state(u: int, s: Dictionary) -> void:
	_loaded = true
	unlocked = u
	stars = s


static func stars_of(id: int) -> int:
	return int(stars.get(str(id), 0))


static func total_stars() -> int:
	var t := 0
	for k in stars:
		t += int(stars[k])
	return t


static func record_win(id: int, earned: int, total_levels: int, persist := true) -> void:
	var key := str(id)
	stars[key] = maxi(int(stars.get(key, 0)), earned)
	unlocked = mini(maxi(unlocked, id + 1), total_levels)
	if persist:
		save()
