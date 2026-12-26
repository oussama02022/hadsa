extends SceneTree
## تشغيل: godot --headless --path godot -s tests/run_tests.gd

var _failed := 0


func _check(cond: bool, name: String) -> void:
	if cond:
		print("PASS ", name)
	else:
		print("FAIL ", name)
		_failed += 1


func _initialize() -> void:
	var letters := ["ب", "ح", "ر", "ق", "م", "و", "ه", "ن", "ا"]
	_check(WordLogic.adjacent(0, 1, 3), "adjacent horizontal")
	_check(WordLogic.adjacent(4, 2, 3), "adjacent diagonal")
	_check(not WordLogic.adjacent(0, 2, 3), "not adjacent two apart")
	_check(not WordLogic.adjacent(3, 3, 3), "tile not adjacent to itself")
	_check(not WordLogic.adjacent(2, 3, 3), "no wrap between rows (idx 2 and 3)")
	_check(WordLogic.step([0, 1], 2, 3) == "add", "step add")
	_check(WordLogic.step([0, 1], 0, 3) == "back", "step back to previous")
	_check(WordLogic.step([0, 1], 8, 3) == "none", "step far tile ignored")
	_check(WordLogic.step([0, 1, 4], 0, 3) == "none", "no reuse of older tile")
	_check(WordLogic.word_from_path(letters, [0, 1, 2]) == "بحر", "word from path")
	_check(WordLogic.findable(letters, 3, "قمر"), "findable قمر")
	_check(not WordLogic.findable(letters, 3, "بحرق"), "non-word not findable")
	_check(not WordLogic.findable(letters, 3, "ببر"), "no tile reuse inside a word")
	_check(WordLogic.find_path(letters, 3, "بحر") == [0, 1, 2], "find_path بحر")
	_check(WordLogic.find_path(letters, 3, "ببر").is_empty(), "find_path none")

	# المراحل: كل كلمة يمكن كتابتها فعلاً، والأرقام متسلسلة
	_check(LevelsDB.load_all(), "levels load")
	var ids_ok := true
	for i in LevelsDB.levels.size():
		var lv: Dictionary = LevelsDB.levels[i]
		if int(lv["id"]) != i + 1:
			ids_ok = false
		var cells: int = int(lv["cols"]) * int(lv["rows"])
		_check(lv["letters"].size() == cells, "level %d cell count" % (i + 1))
		for w in lv["targets"]:
			_check(WordLogic.findable(lv["letters"], int(lv["cols"]), w), "level %d word %s findable" % [i + 1, w])
		for bw in lv.get("bonus", []):
			_check(WordLogic.findable(lv["letters"], int(lv["cols"]), bw) and bw not in lv["targets"], "level %d bonus %s valid" % [i + 1, bw])
	_check(ids_ok, "level ids sequential")
	var covered := 0
	for w in LevelsDB.worlds:
		covered += int(w["count"])
	_check(covered == LevelsDB.levels.size(), "worlds cover all levels")

	# الحفظ
	SaveData.set_state(1, {})
	SaveData.record_win(1, 2, 18, false)
	_check(SaveData.unlocked == 2 and SaveData.stars_of(1) == 2, "win unlocks next + stars")
	SaveData.record_win(1, 1, 18, false)
	_check(SaveData.stars_of(1) == 2, "stars never go down")
	SaveData.record_win(18, 3, 18, false)
	_check(SaveData.unlocked == 18, "unlocked capped at last level")
	_check(SaveData.total_stars() == 5, "total stars")
	_check(UI.ar_num(1205) == "١٢٠٥", "arabic digits")

	# الإعدادات والحفظ على ملف
	SaveData.path = "user://test_save.json"
	SaveData.set_state(5, {"1": 3})
	SaveData.vibrate = false
	SaveData.save()
	SaveData.reload_from_disk()
	_check(SaveData.unlocked == 5 and SaveData.stars_of(1) == 3 and not SaveData.vibrate, "save round trip incl. vibrate")
	SaveData.add_bonus(false)
	_check(SaveData.bonus_total == 1, "bonus counter")
	SaveData.reset_progress(false)
	_check(SaveData.unlocked == 1 and SaveData.total_stars() == 0, "reset progress")
	DirAccess.remove_absolute(SaveData.path)

	# مساعدات: العملات والخلط
	SaveData.set_state(1, {})
	SaveData.coins = 30
	_check(SaveData.spend(25, false) and SaveData.coins == 5, "spend coins")
	_check(not SaveData.spend(10, false) and SaveData.coins == 5, "spend refuses when short")
	SaveData.earn(7, false)
	_check(SaveData.coins == 12, "earn coins")
	var rng := RandomNumberGenerator.new()
	rng.seed = 1
	var lv1: Dictionary = LevelsDB.levels[0]
	var sh := WordLogic.shuffle_keeping(lv1["letters"], int(lv1["cols"]), lv1["targets"], rng)
	_check(not sh.is_empty() and sh != lv1["letters"], "shuffle returns a different grid")
	var all_ok := true
	for w in lv1["targets"]:
		all_ok = all_ok and WordLogic.findable(sh, int(lv1["cols"]), w)
	_check(all_ok, "shuffle keeps targets findable")
	var sorted_a: Array = lv1["letters"].duplicate()
	var sorted_b: Array = sh.duplicate()
	sorted_a.sort()
	sorted_b.sort()
	_check(sorted_a == sorted_b, "shuffle keeps the same letters")

	print("FAILED: ", _failed)
	quit(1 if _failed > 0 else 0)
