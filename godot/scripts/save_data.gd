class_name SaveData
extends RefCounted
## التقدّم المحفوظ: أعلى مرحلة مفتوحة ونجوم كل مرحلة.

static var path := "user://hadsa_save.json"
static var unlocked := 1
static var stars := {}   # "رقم المرحلة" -> نجوم (1..3)
static var vibrate := true
static var sound := true
static var coins := 40
static var bonus_total := 0   # كل الكلمات الإضافية المكتشفة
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
		vibrate = bool(d.get("vibrate", true))
		sound = bool(d.get("sound", true))
		bonus_total = int(d.get("bonus_total", 0))
		coins = int(d.get("coins", 40))


static func save() -> bool:
	DirAccess.make_dir_recursive_absolute(path.get_base_dir())
	var f := FileAccess.open(path, FileAccess.WRITE)
	if f == null:
		push_warning("SaveData: cannot open %s (error %d)" % [path, FileAccess.get_open_error()])
		return false
	f.store_string(JSON.stringify({"unlocked": unlocked, "stars": stars, "vibrate": vibrate, "sound": sound, "bonus_total": bonus_total, "coins": coins}))
	f.close()
	return true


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


static func reset_progress(persist := true) -> void:
	unlocked = 1
	stars = {}
	coins = 40
	if persist:
		save()


## للاختبارات: يعيد القراءة من الملف.
static func reload_from_disk() -> void:
	_loaded = false
	unlocked = 1
	stars = {}
	vibrate = true
	sound = true
	bonus_total = 0
	coins = 40
	load_data()


static func add_bonus(persist := true) -> void:
	bonus_total += 1
	if persist:
		save()


static func earn(n: int, persist := true) -> void:
	coins += n
	if persist:
		save()


## يخصم إن كان الرصيد يكفي ويعيد true.
static func spend(n: int, persist := true) -> bool:
	if coins < n:
		return false
	coins -= n
	if persist:
		save()
	return true
