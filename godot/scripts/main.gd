extends Control
## شاشة اللعب: شبكة حروف عربية 3×3 تُمرَّر عليها الإصبع. كل شيء يُبنى بالكود.

const COLS := 3
const ROWS := 3
const TILE := 250.0
const GAP := 24.0
const LETTERS := ["ب", "ح", "ر", "ق", "م", "و", "ه", "ن", "ا"]
const TARGETS := ["بحر", "قمر", "نور"]

const C_BG_TOP := Color("2d1b69")
const C_BG_BOTTOM := Color("8a3fa8")
const C_TILE := Color("fff3d6")
const C_TILE_SEL := Color("ffb703")
const C_TILE_OK := Color("2ec4b6")
const C_INK := Color("2d1b69")

var _font_black: FontFile
var _font_bold: FontFile
var _tiles: Array[Panel] = []
var _centers: Array[Vector2] = []
var _path: Array = []
var _dragging := false
var _found: Array[String] = []
var _line: Line2D
var _word_label: Label
var _chips: Array[Label] = []
var _mascot: Mascot
var _hint_label: Label
var _win_layer: Control


func _ready() -> void:
	_font_black = load("res://assets/fonts/Cairo-Black.ttf")
	_font_bold = load("res://assets/fonts/Cairo-Bold.ttf")
	_build_background()
	_build_header()
	_build_grid()
	_build_mascot()
	_build_win_layer()


# ---------------------------------------------------------------- بناء المشهد

func _build_background() -> void:
	var grad := Gradient.new()
	grad.set_color(0, C_BG_TOP)
	grad.set_color(1, C_BG_BOTTOM)
	var tex := GradientTexture2D.new()
	tex.gradient = grad
	tex.fill_from = Vector2(0.5, 0.0)
	tex.fill_to = Vector2(0.5, 1.0)
	tex.width = 8
	tex.height = 256
	var bg := TextureRect.new()
	bg.texture = tex
	bg.stretch_mode = TextureRect.STRETCH_SCALE
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(bg)
	# نجوم خافتة تتلألأ
	var rng := RandomNumberGenerator.new()
	rng.seed = 7
	for i in 26:
		var star := ColorRect.new()
		var sz := rng.randf_range(4.0, 9.0)
		star.size = Vector2(sz, sz)
		star.position = Vector2(rng.randf_range(20, 1060), rng.randf_range(20, 1900))
		star.color = Color(1, 1, 1, rng.randf_range(0.15, 0.5))
		star.mouse_filter = Control.MOUSE_FILTER_IGNORE
		add_child(star)
		var tw := create_tween().set_loops()
		tw.tween_property(star, "modulate:a", 0.15, rng.randf_range(0.8, 2.2))
		tw.tween_property(star, "modulate:a", 1.0, rng.randf_range(0.8, 2.2))


func _label(text: String, size: int, color: Color, font: FontFile) -> Label:
	var l := Label.new()
	l.text = text
	l.add_theme_font_override("font", font)
	l.add_theme_font_size_override("font_size", size)
	l.add_theme_color_override("font_color", color)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	l.text_direction = Control.TEXT_DIRECTION_RTL
	l.language = "ar"
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return l


func _build_header() -> void:
	var title := _label("حدسة", 120, Color("ffd166"), _font_black)
	title.position = Vector2(0, 70)
	title.size = Vector2(1080, 150)
	add_child(title)
	var sub := _label("اسحب على الحروف وكوّن كلمة", 44, Color(1, 1, 1, 0.8), _font_bold)
	sub.position = Vector2(0, 215)
	sub.size = Vector2(1080, 70)
	add_child(sub)
	# خانات الكلمات المطلوبة
	var chips_root := HBoxContainer.new()
	chips_root.alignment = BoxContainer.ALIGNMENT_CENTER
	chips_root.position = Vector2(0, 330)
	chips_root.size = Vector2(1080, 90)
	chips_root.add_theme_constant_override("separation", 28)
	chips_root.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(chips_root)
	for t in TARGETS:
		var c := _label(_blank(t), 64, Color(1, 1, 1, 0.55), _font_black)
		c.custom_minimum_size = Vector2(230, 90)
		chips_root.add_child(c)
		_chips.append(c)
	_word_label = _label("", 130, Color("ffffff"), _font_black)
	_word_label.position = Vector2(0, 450)
	_word_label.size = Vector2(1080, 170)
	add_child(_word_label)
	_hint_label = _label("", 40, Color("ffd166"), _font_bold)
	_hint_label.position = Vector2(0, 625)
	_hint_label.size = Vector2(1080, 60)
	add_child(_hint_label)


func _blank(word: String) -> String:
	return " ".join(PackedStringArray(Array(range(word.length())).map(func(_i): return "▢")))


func _build_grid() -> void:
	var cx := 540.0
	var cy := 1160.0
	for i in COLS * ROWS:
		var r := i / COLS
		var c := i % COLS
		var center := Vector2(
			cx + ((COLS - 1) / 2.0 - c) * (TILE + GAP),   # العمود 0 في أقصى اليمين
			cy + (r - (ROWS - 1) / 2.0) * (TILE + GAP))
		_centers.append(center)
		var p := Panel.new()
		p.size = Vector2(TILE, TILE)
		p.position = center - p.size / 2.0
		p.pivot_offset = p.size / 2.0
		p.mouse_filter = Control.MOUSE_FILTER_IGNORE
		p.add_theme_stylebox_override("panel", _tile_style(C_TILE))
		var l := _label(LETTERS[i], 150, C_INK, _font_black)
		l.set_anchors_preset(Control.PRESET_FULL_RECT)
		l.offset_bottom = -70.0   # خط Cairo يهبط بالحرف قليلاً؛ نرفعه ليتوسط البلاطة
		p.add_child(l)
		add_child(p)
		_tiles.append(p)
		# ظهور متتابع مرح
		p.scale = Vector2.ZERO
		create_tween().tween_property(p, "scale", Vector2.ONE, 0.35).set_delay(0.04 * i).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	_line = Line2D.new()
	_line.width = 34.0
	_line.default_color = Color(1.0, 0.72, 0.01, 0.75)
	_line.joint_mode = Line2D.LINE_JOINT_ROUND
	_line.begin_cap_mode = Line2D.LINE_CAP_ROUND
	_line.end_cap_mode = Line2D.LINE_CAP_ROUND
	_line.z_index = 5
	add_child(_line)


func _tile_style(color: Color) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = color
	s.set_corner_radius_all(56)
	s.shadow_color = Color(0, 0, 0, 0.35)
	s.shadow_size = 14
	s.shadow_offset = Vector2(0, 10)
	return s


func _build_mascot() -> void:
	_mascot = Mascot.new()
	_mascot.z_index = 20
	_mascot.position = Vector2(200, 1745)
	_mascot.scale = Vector2(0.85, 0.85)
	add_child(_mascot)


func _build_win_layer() -> void:
	_win_layer = Control.new()
	_win_layer.set_anchors_preset(Control.PRESET_FULL_RECT)
	_win_layer.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_win_layer.visible = false
	add_child(_win_layer)


# ---------------------------------------------------------------- اللمس

func _input(event: InputEvent) -> void:
	if _win_layer.visible:
		return
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed:
			_begin(event.position)
		else:
			_end()
	elif event is InputEventMouseMotion and _dragging:
		_move(event.position)


func _tile_at(pos: Vector2) -> int:
	for i in _centers.size():
		if pos.distance_to(_centers[i]) <= TILE * 0.42:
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
	match WordLogic.step(_path, i, COLS):
		"add":
			_select(i)
		"back":
			var last: int = _path.pop_back()
			_style_tile(last, C_TILE)
			_refresh_line()


func _select(i: int) -> void:
	_path.append(i)
	_style_tile(i, C_TILE_SEL)
	var tw := create_tween()
	tw.tween_property(_tiles[i], "scale", Vector2(1.12, 1.12), 0.08)
	tw.tween_property(_tiles[i], "scale", Vector2.ONE, 0.12)
	_refresh_line()


func _refresh_line() -> void:
	_line.clear_points()
	for i in _path:
		_line.add_point(_centers[i])
	_word_label.text = WordLogic.word_from_path(LETTERS, _path)


func _style_tile(i: int, color: Color) -> void:
	_tiles[i].add_theme_stylebox_override("panel", _tile_style(color))


func _end() -> void:
	if not _dragging:
		return
	_dragging = false
	var word := WordLogic.word_from_path(LETTERS, _path)
	var used := _path.duplicate()
	if word in TARGETS and word not in _found:
		_accept(word, used)
	else:
		_reject(word, used)
	_path = []
	_line.clear_points()


func _accept(word: String, used: Array) -> void:
	_found.append(word)
	for i in used:
		_style_tile(i, C_TILE_OK)
		var tw := create_tween()
		tw.tween_property(_tiles[i], "scale", Vector2(1.2, 1.2), 0.12)
		tw.tween_property(_tiles[i], "scale", Vector2.ONE, 0.2).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		_burst(_centers[i])
	var idx := TARGETS.find(word)
	_chips[idx].text = word
	_chips[idx].add_theme_color_override("font_color", C_TILE_OK)
	_hint_label.text = "أحسنت!"
	_mascot.react("happy")
	await get_tree().create_timer(0.7).timeout
	for i in used:
		_style_tile(i, C_TILE)
	_word_label.text = ""
	_hint_label.text = ""
	if _found.size() == TARGETS.size():
		_show_win()


func _reject(word: String, used: Array) -> void:
	# لا كلمة «خطأ»: الشخصية تنحني مرحاً والحروف تهتزّ ثم تعود
	if word.length() >= 2:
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
	p.color = Color("ffd166")
	p.z_index = 10
	add_child(p)
	get_tree().create_timer(1.2).timeout.connect(p.queue_free)


func _show_win() -> void:
	_win_layer.visible = true
	var shade := ColorRect.new()
	shade.color = Color(0.1, 0.05, 0.25, 0.78)
	shade.set_anchors_preset(Control.PRESET_FULL_RECT)
	_win_layer.add_child(shade)
	var t := _label("أحسنت!", 190, Color("ffd166"), _font_black)
	t.position = Vector2(0, 700)
	t.size = Vector2(1080, 260)
	t.pivot_offset = Vector2(540, 130)
	t.scale = Vector2.ZERO
	_win_layer.add_child(t)
	create_tween().tween_property(t, "scale", Vector2.ONE, 0.5).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	var s := _label("وجدت الكلمات الثلاث", 56, Color.WHITE, _font_bold)
	s.position = Vector2(0, 980)
	s.size = Vector2(1080, 90)
	_win_layer.add_child(s)
	_mascot.react("happy")


## للاختبارات ولقطات الشاشة فقط: يحاكي سحب مسار.
func debug_swipe(path: Array) -> void:
	_path = []
	_dragging = true
	for i in path:
		_select(i)
	_end()
