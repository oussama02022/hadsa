extends GameScreen
## شاشة اللعب: شبكة حروف تُمرَّر عليها الإصبع. المرحلة تأتي من levels.json.

const GAP := 24.0
const C_TILE := Color("fff3d6")
const C_TILE_SEL := Color("ffb703")
const C_TILE_OK := Color("2ec4b6")

var level_id := 1
var _cols := 3
var _rows := 3
var _tile := 250.0
var _letters: Array = []
var _targets: Array = []
var _tiles: Array[Panel] = []
var _centers: Array[Vector2] = []
var _path: Array = []
var _dragging := false
var _found: Array[String] = []
var _misses := 0
var _hints := 0
var _line: Line2D
var _word_label: Label
var _chips: Array[Label] = []
var _mascot: Mascot
var _hint_label: Label
var _win_layer: Control
var _done := false
var _bonus: Array = []
var _bonus_found: Array[String] = []
var _bonus_label: Label


func setup(args: Dictionary) -> void:
	level_id = int(args.get("id", 1))
	var lv := LevelsDB.get_level(level_id)
	_cols = int(lv["cols"])
	_rows = int(lv["rows"])
	_letters = lv["letters"]
	_targets = lv["targets"]
	_bonus = lv.get("bonus", [])


func _ready() -> void:
	var w := int(LevelsDB.get_level(level_id)["world"])
	var tops := [Color("1f6f86"), Color("2d6a45"), Color("2d1b69")]
	var bots := [Color("5fb7b0"), Color("7fb86a"), Color("8a3fa8")]
	add_child(UI.gradient_bg(tops[w % 3], bots[w % 3]))
	_build_header(w)
	_build_grid()
	_build_mascot()
	_build_win_layer()


func _build_header(w: int) -> void:
	var back := IconBtn.new().setup("back", 120)
	back.position = Vector2(850, 50)
	back.pressed.connect(func(): app.go("map", {"focus": level_id}))
	add_child(back)
	var title := UI.label("المرحلة " + UI.ar_num(level_id), 84, UI.GOLD)
	title.position = Vector2(150, 40)
	title.size = Vector2(780, 120)
	title.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.3))
	title.add_theme_constant_override("shadow_offset_y", 6)
	add_child(title)
	var sub := UI.label("عالم " + str(LevelsDB.worlds[w]["name"]), 42, Color(1, 1, 1, 0.8), false)
	sub.position = Vector2(150, 150)
	sub.size = Vector2(780, 60)
	add_child(sub)
	# خانات الكلمات المطلوبة
	var n := _targets.size()
	var per_row := n if n <= 3 else 2
	var chip_w := 300.0
	var chip_h := 92.0
	var rows := int(ceil(float(n) / per_row))
	for i in n:
		var r := i / per_row
		var c := i % per_row
		var in_row := mini(per_row, n - r * per_row)
		var x0 := (1080.0 - in_row * chip_w - (in_row - 1) * 24.0) / 2.0
		var chip := UI.label(_blank(_targets[i]), 54, Color(1, 1, 1, 0.7))
		chip.add_theme_stylebox_override("normal", UI.pill_style(Color(0, 0, 0, 0.28), 46))
		chip.size = Vector2(chip_w, chip_h)
		chip.position = Vector2(x0 + (in_row - 1 - c) * (chip_w + 24.0), 260.0 + r * (chip_h + 22.0))
		add_child(chip)
		_chips.append(chip)
	var y_after := 260.0 + rows * (chip_h + 22.0)
	_word_label = UI.label("", 120, Color.WHITE)
	_word_label.position = Vector2(0, y_after + 10)
	_word_label.size = Vector2(1080, 160)
	add_child(_word_label)
	if not _bonus.is_empty():
		_bonus_label = UI.label("", 38, Color(1, 1, 1, 0.85), false)
		_bonus_label.add_theme_stylebox_override("normal", UI.pill_style(Color(0, 0, 0, 0.25), 32))
		_bonus_label.position = Vector2(60, y_after + 24)
		_bonus_label.size = Vector2(270, 64)
		add_child(_bonus_label)
		_update_bonus_label()
	_hint_label = UI.label("", 42, UI.GOLD, false)
	_hint_label.position = Vector2(0, y_after + 165)
	_hint_label.size = Vector2(1080, 60)
	add_child(_hint_label)
	var hint := IconBtn.new().setup("bulb", 130)
	hint.position = Vector2(850, 1740)
	hint.pressed.connect(_use_hint)
	add_child(hint)


func _blank(word: String) -> String:
	return " ".join(PackedStringArray(Array(range(word.length())).map(func(_i): return "○")))


func _build_grid() -> void:
	_tile = minf(250.0, minf((1000.0 - GAP * (_cols - 1)) / _cols, (940.0 - GAP * (_rows - 1)) / _rows))
	var cy := 1235.0 if _rows <= 3 else 1215.0
	for i in _cols * _rows:
		var r := i / _cols
		var c := i % _cols
		var center := Vector2(
			540.0 + ((_cols - 1) / 2.0 - c) * (_tile + GAP),   # العمود 0 في أقصى اليمين
			cy + (r - (_rows - 1) / 2.0) * (_tile + GAP))
		_centers.append(center)
		var p := Panel.new()
		p.size = Vector2(_tile, _tile)
		p.position = center - p.size / 2.0
		p.pivot_offset = p.size / 2.0
		p.mouse_filter = Control.MOUSE_FILTER_IGNORE
		p.add_theme_stylebox_override("panel", _tile_style(C_TILE))
		var face := Control.new()
		face.size = Vector2(_tile, _tile)
		face.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var ch := str(_letters[i])
		var fs := int(_tile * 0.6)
		var tile_size := _tile
		face.draw.connect(func():
			# خط Cairo يهبط بالحرف؛ نرسمه بخط أساس محسوب ليتوسط البلاطة
			face.draw_string(UI.black(), Vector2(0, tile_size * 0.5 + fs * 0.24), ch, HORIZONTAL_ALIGNMENT_CENTER, tile_size, fs, UI.INK))
		p.add_child(face)
		add_child(p)
		_tiles.append(p)
		p.scale = Vector2.ZERO
		create_tween().tween_property(p, "scale", Vector2.ONE, 0.35).set_delay(0.03 * i).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	_line = Line2D.new()
	_line.width = _tile * 0.14
	_line.default_color = Color(1.0, 0.72, 0.01, 0.75)
	_line.joint_mode = Line2D.LINE_JOINT_ROUND
	_line.begin_cap_mode = Line2D.LINE_CAP_ROUND
	_line.end_cap_mode = Line2D.LINE_CAP_ROUND
	_line.z_index = 5
	add_child(_line)


func _tile_style(color: Color) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = color
	s.set_corner_radius_all(int(_tile * 0.22))
	s.shadow_color = Color(0, 0, 0, 0.35)
	s.shadow_size = 14
	s.shadow_offset = Vector2(0, 10)
	return s


func _build_mascot() -> void:
	_mascot = Mascot.new()
	_mascot.z_index = 20
	_mascot.position = Vector2(170, 1800)
	_mascot.scale = Vector2(0.52, 0.52)
	add_child(_mascot)


func _build_win_layer() -> void:
	_win_layer = Control.new()
	_win_layer.size = Vector2(1080, 1920)
	_win_layer.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_win_layer.visible = false
	_win_layer.z_index = 10
	add_child(_win_layer)


# ---------------------------------------------------------------- اللمس

func _input(event: InputEvent) -> void:
	if _done:
		return
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed:
			_begin(event.position - _stage_offset())
		else:
			_end()
	elif event is InputEventMouseMotion and _dragging:
		_move(event.position - _stage_offset())


func _stage_offset() -> Vector2:
	return get_global_rect().position


func _tile_at(pos: Vector2) -> int:
	for i in _centers.size():
		if pos.distance_to(_centers[i]) <= _tile * 0.42:
			return i
	return -1


func _begin(pos: Vector2) -> void:
	var i := _tile_at(pos)
	if i < 0:
		return
	_dragging = true
	_path = []
	_select(i)


func _move(pos: Vector2) -> void:
	var i := _tile_at(pos)
	if i < 0 or _path.is_empty():
		return
	match WordLogic.step(_path, i, _cols):
		"add":
			_select(i)
		"back":
			var last: int = _path.pop_back()
			_style_tile(last, C_TILE)
			_refresh_line()


func _select(i: int) -> void:
	_path.append(i)
	if SaveData.vibrate:
		Input.vibrate_handheld(12)
	_style_tile(i, C_TILE_SEL)
	var tw := create_tween()
	tw.tween_property(_tiles[i], "scale", Vector2(1.12, 1.12), 0.08)
	tw.tween_property(_tiles[i], "scale", Vector2.ONE, 0.12)
	_refresh_line()


func _refresh_line() -> void:
	_line.clear_points()
	for i in _path:
		_line.add_point(_centers[i])
	_word_label.text = WordLogic.word_from_path(_letters, _path)


func _style_tile(i: int, color: Color) -> void:
	_tiles[i].add_theme_stylebox_override("panel", _tile_style(color))


func _end() -> void:
	if not _dragging:
		return
	_dragging = false
	var word := WordLogic.word_from_path(_letters, _path)
	var used := _path.duplicate()
	if word in _targets and word not in _found:
		_accept(word, used)
	elif word in _bonus and word not in _bonus_found:
		_accept_bonus(word, used)
	else:
		_reject(word, used)
	_path = []
	_line.clear_points()


func _accept(word: String, used: Array) -> void:
	_found.append(word)
	if SaveData.vibrate:
		Input.vibrate_handheld(45)
	for i in used:
		_style_tile(i, C_TILE_OK)
		var tw := create_tween()
		tw.tween_property(_tiles[i], "scale", Vector2(1.2, 1.2), 0.12)
		tw.tween_property(_tiles[i], "scale", Vector2.ONE, 0.2).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		_burst(_centers[i])
	var idx := _targets.find(word)
	_chips[idx].text = word
	_chips[idx].add_theme_color_override("font_color", C_TILE_OK.lightened(0.35))
	_chips[idx].add_theme_stylebox_override("normal", UI.pill_style(Color(1, 1, 1, 0.9), 46))
	_chips[idx].add_theme_color_override("font_color", UI.INK)
	_hint_label.text = "أحسنت!"
	_mascot.react("happy")
	if _found.size() == _targets.size():
		_done = true
	await get_tree().create_timer(0.7).timeout
	for i in used:
		_style_tile(i, C_TILE)
	_word_label.text = ""
	_hint_label.text = ""
	if _done:
		_show_win()


func _update_bonus_label() -> void:
	_bonus_label.text = "إضافية %s/%s" % [UI.ar_num(_bonus_found.size()), UI.ar_num(_bonus.size())]


func _accept_bonus(word: String, used: Array) -> void:
	_bonus_found.append(word)
	SaveData.add_bonus(not app.get("no_save"))
	if SaveData.vibrate:
		Input.vibrate_handheld(30)
	_update_bonus_label()
	_hint_label.text = "كلمة إضافية!"
	_mascot.react("happy")
	for i in used:
		_style_tile(i, UI.GOLD)
		_burst(_centers[i])
	await get_tree().create_timer(0.6).timeout
	for i in used:
		_style_tile(i, C_TILE)
	_word_label.text = ""
	_hint_label.text = ""


func _reject(word: String, used: Array) -> void:
	# لا كلمة «خطأ»: الشخصية تنحني والحروف تهتز ثم تعود
	if word.length() >= 2:
		_misses += 1
		_hint_label.text = "جرّب كلمة أخرى"
		_mascot.react("oops")
	for i in used:
		var tw := create_tween()
		tw.tween_property(_tiles[i], "rotation_degrees", -6.0, 0.05)
		tw.tween_property(_tiles[i], "rotation_degrees", 6.0, 0.08)
		tw.tween_property(_tiles[i], "rotation_degrees", 0.0, 0.06)
		_style_tile(i, C_TILE)
	await get_tree().create_timer(0.9).timeout
	if _path.is_empty():
		_word_label.text = ""
		_hint_label.text = ""


func _use_hint() -> void:
	if _done:
		return
	for w in _targets:
		if w in _found:
			continue
		var p := WordLogic.find_path(_letters, _cols, w)
		if p.is_empty():
			return
		_hints += 1
		_hint_label.text = "ابدأ من هنا"
		for k in mini(2, p.size()):
			var tile := _tiles[p[k]]
			var tw := create_tween()
			tw.tween_property(tile, "modulate", Color(1, 0.8, 0.3), 0.25)
			tw.tween_property(tile, "modulate", Color.WHITE, 0.25)
			tw.tween_property(tile, "modulate", Color(1, 0.8, 0.3), 0.25)
			tw.tween_property(tile, "modulate", Color.WHITE, 0.4)
		return


func _burst(pos: Vector2) -> void:
	var p := CPUParticles2D.new()
	p.position = pos
	p.emitting = true
	p.one_shot = true
	p.explosiveness = 1.0
	p.amount = 14
	p.lifetime = 0.8
	p.direction = Vector2(0, -1)
	p.spread = 180.0
	p.initial_velocity_min = 180.0
	p.initial_velocity_max = 420.0
	p.gravity = Vector2(0, 700)
	p.scale_amount_min = 8.0
	p.scale_amount_max = 16.0
	p.color = UI.GOLD
	p.z_index = 10
	add_child(p)
	get_tree().create_timer(1.2).timeout.connect(p.queue_free)


func _earned_stars() -> int:
	var penalty := _misses + _hints * 2
	if penalty <= 1:
		return 3
	if penalty <= 4:
		return 2
	return 1


func _show_win() -> void:
	var earned := _earned_stars()
	SaveData.record_win(level_id, earned, LevelsDB.count(), not app.get("no_save"))
	_win_layer.visible = true
	_win_layer.mouse_filter = Control.MOUSE_FILTER_STOP
	var shade := ColorRect.new()
	shade.color = Color(0.1, 0.05, 0.25, 0.94)
	shade.position = Vector2(-500, -500)
	shade.size = Vector2(2080, 2920)
	_win_layer.add_child(shade)
	var t := UI.label("أحسنت!", 190, UI.GOLD)
	t.position = Vector2(0, 430)
	t.size = Vector2(1080, 260)
	t.pivot_offset = Vector2(540, 130)
	t.scale = Vector2.ZERO
	_win_layer.add_child(t)
	create_tween().tween_property(t, "scale", Vector2.ONE, 0.5).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	var stars := Control.new()
	stars.position = Vector2(540, 900)
	stars.size = Vector2(10, 10)
	stars.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_win_layer.add_child(stars)
	for i in 3:
		var holder := Control.new()
		holder.position = Vector2((i - 1) * 230.0, -(40.0 if i == 1 else 0.0))
		holder.size = Vector2(1, 1)
		holder.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var got := i < earned
		holder.draw.connect(func():
			UI.draw_star(holder, Vector2.ZERO, 105.0 if i == 1 else 88.0, UI.GOLD if got else Color(1, 1, 1, 0.18), UI.ORANGE if got else Color(1, 1, 1, 0.1)))
		holder.scale = Vector2.ZERO
		stars.add_child(holder)
		create_tween().tween_property(holder, "scale", Vector2.ONE, 0.45).set_delay(0.5 + i * 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	if not _bonus.is_empty():
		var bl := UI.label("كلمات إضافية: %s من %s" % [UI.ar_num(_bonus_found.size()), UI.ar_num(_bonus.size())], 48, Color(1, 1, 1, 0.85), false)
		bl.position = Vector2(0, 1085)
		bl.size = Vector2(1080, 70)
		_win_layer.add_child(bl)
	var has_next := level_id < LevelsDB.count()
	var y := 1240.0
	if has_next:
		var nb := BigButton.new().setup("التالي", UI.GOLD, UI.INK, Vector2(560, 160), 80)
		nb.position = Vector2(260, y)
		nb.pressed.connect(func(): app.go("level", {"id": level_id + 1}))
		_win_layer.add_child(nb)
		y += 200.0
	var mb := BigButton.new().setup("الخريطة", UI.TEAL, Color.WHITE, Vector2(560, 140), 66)
	mb.position = Vector2(260, y)
	mb.pressed.connect(func(): app.go("map", {"focus": mini(level_id + 1, LevelsDB.count())}))
	_win_layer.add_child(mb)
	_mascot.react("happy")


## للاختبارات ولقطات الشاشة فقط: يحاكي سحب مسار.
func debug_swipe(path: Array) -> void:
	_path = []
	_dragging = true
	for i in path:
		_select(i)
	_end()


func bonus_path(i: int) -> Array:
	if i >= _bonus.size():
		return []
	return WordLogic.find_path(_letters, _cols, _bonus[i])


func target_path(i: int) -> Array:
	return WordLogic.find_path(_letters, _cols, _targets[i])


func targets_count() -> int:
	return _targets.size()


func on_back() -> void:
	app.go("map", {"focus": level_id})
