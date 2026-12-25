extends SceneTree
## godot --path godot -s tools/screenshot.gd -- out_dir   (يلزم عرض: xvfb-run)
## يلتقط لقطات للمشهد الرئيسي في عدة حالات لتراها أنا في المستودع.

func _initialize() -> void:
	root.size = Vector2i(1080, 1920)
	var out := "res://screens"
	for a in OS.get_cmdline_user_args():
		out = a
	DirAccess.make_dir_recursive_absolute(ProjectSettings.globalize_path(out) if out.begins_with("res://") else out)
	var main: Control = load("res://scenes/main.tscn").instantiate()
	root.add_child(main)
	await _frames(40)
	await _snap(out, "01_start")
	main.call("debug_swipe", [0, 1, 2])
	await _frames(14)
	await _snap(out, "02_found_first")
	main.call("debug_swipe", [3, 4, 8])
	await _frames(10)
	await _snap(out, "03_try_other_word")
	await _frames(70)
	main.call("debug_swipe", [3, 4, 2])
	await _frames(70)
	main.call("debug_swipe", [7, 5, 2])
	await _frames(100)
	await _snap(out, "04_win")
	quit(0)


func _frames(n: int) -> void:
	for i in n:
		await process_frame


func _snap(out: String, name: String) -> void:
	await RenderingServer.frame_post_draw
	var img := root.get_texture().get_image()
	var path := "%s/%s.png" % [out, name]
	img.save_png(ProjectSettings.globalize_path(path) if path.begins_with("res://") else path)
	print("saved ", path)
