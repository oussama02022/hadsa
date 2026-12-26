extends SceneTree
## godot --path godot -s tools/screenshot.gd -- out_dir   (يلزم عرض: xvfb-run)
## يلتقط لقطات لكل شاشة في حالات معروفة لأراجعها بعيني.

var _app: Control


func _initialize() -> void:
	root.size = Vector2i(1080, 1920)
	var out := "res://screens"
	for a in OS.get_cmdline_user_args():
		out = a
	DirAccess.make_dir_recursive_absolute(out)
	LevelsDB.load_all()
	SaveData.set_state(7, {"1": 3, "2": 2, "3": 3, "4": 1, "5": 2, "6": 3})
	# 1) شاشة التحميل
	await _start("splash")
	await _frames(28)
	await _snap(out, "01_splash")
	# 2) القائمة
	await _start("menu")
	await _frames(60)
	await _snap(out, "02_menu")
	# 3) الخريطة عند المرحلة الحالية
	await _start("map")
	await _frames(20)
	await _snap(out, "03_map_current")
	_app.current.set("_scroll_y", 99999.0)
	_app.current.call("_apply_scroll")
	await _frames(6)
	await _snap(out, "04_map_start")
	_app.current.set("_scroll_y", 0.0)
	_app.current.call("_apply_scroll")
	await _frames(6)
	await _snap(out, "05_map_top")
	# 4) اللعب: شبكة 3×3 ثم 4×4
	await _start("level", {"id": 1})
	await _frames(40)
	await _snap(out, "06_level1")
	var lvl: Control = _app.current
	var bp: Array = lvl.call("bonus_path", 0)
	if not bp.is_empty():
		lvl.call("debug_swipe", bp)
		await _frames(14)
		await _snap(out, "06b_level1_bonus")
		await _frames(50)
	lvl.call("_use_shuffle")
	await _frames(30)
	await _snap(out, "06c_level1_shuffled")
	lvl.call("_use_reveal")
	await _frames(10)
	await _snap(out, "06d_level1_reveal")
	lvl.call("debug_swipe", lvl.call("target_path", 0))
	await _frames(20)
	await _snap(out, "07_level1_found")
	await _frames(60)
	lvl.call("debug_swipe", lvl.call("target_path", 1))
	await _frames(110)
	await _snap(out, "08_level1_win")
	await _start("level", {"id": 6})
	await _frames(40)
	await _snap(out, "09_level6_4x4")
	await _start("settings")
	await _frames(30)
	await _snap(out, "10_settings")
	quit(0)


func _start(screen: String, args := {}) -> void:
	if _app:
		_app.queue_free()
		await process_frame
	var packed: PackedScene = load("res://scenes/main.tscn")
	_app = packed.instantiate()
	_app.set("start_screen", screen)
	_app.set("no_save", true)
	if screen == "level":
		_app.set("start_args", args)
	root.add_child(_app)
	await process_frame


func _frames(n: int) -> void:
	for i in n:
		await process_frame


func _snap(out: String, name: String) -> void:
	await RenderingServer.frame_post_draw
	var img := root.get_texture().get_image()
	var path := "%s/%s.png" % [out, name]
	img.save_png(path)
	print("saved ", path)
