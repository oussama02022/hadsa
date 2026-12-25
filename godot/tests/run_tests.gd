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
	_check(WordLogic.step([0, 1, 4], 1, 3) == "none", "no reuse of older tile")
	_check(WordLogic.word_from_path(letters, [0, 1, 2]) == "بحر", "word from path")
	for w in ["بحر", "قمر", "نور"]:
		_check(WordLogic.findable(letters, 3, w), "level word findable: " + w)
	_check(not WordLogic.findable(letters, 3, "بحرق"), "non-word not findable")
	_check(not WordLogic.findable(letters, 3, "ببر"), "no tile reuse inside a word")
	print("FAILED: ", _failed)
	quit(1 if _failed > 0 else 0)
