extends GameScreen
## خريطة العالم: طريق متعرّج صاعد من المرحلة ١، عوالم بمناظرها، تمرير بالإصبع.

const BAND := 2300.0
const STEP := 330.0
const TOP := 250.0

var focus_id := 0
var _content: Control
var _scroll_y := 0.0
var _max_scroll := 0.0
var _vel := 0.0
var _pressing := false
var _moved := false
var _press_pos := Vector2.ZERO
var _last_y := 0.0
var _points: Array[Vector2] = []   # موقع كل مرحلة (فهرس = رقم المرحلة - 1)
var _nodes: Array[LevelNode] = []
var _toast: Label
var _hud_title: Label


func setup(args: Dictionary) -> void:
	focus_id = int(args.get("focus", 0))


func _ready() -> void:
	LevelsDB.load_all()
	var worlds := LevelsDB.worlds
	var nw := worlds.size()
	var h := TOP + nw * BAND + 200.0
	_max_scroll = maxf(0.0, h - 1920.0)
	_content = Control.new()
	_content.size = Vector2(1080, h)
	_content.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_content)
	# العوالم: الأول في الأسفل. نضيف من الأسفل للأعلى فيغطي الأعلى حافة الأسفل.
	for w in nw:
		var band_top := TOP + (nw - 1 - w) * BAND
		var sc := Scenery.new().setup(w, BAND, w == 0)
		sc.position = Vector2(0, band_top)
		if w == 0:
			sc.size.y = BAND + 200.0
		_content.add_child(sc)
	var top_theme: Dictionary = Scenery.THEMES[(nw - 1) % Scenery.THEMES.size()]
	var cap := ColorRect.new()
	cap.color = (top_theme["stops"] as Array)[0]
	cap.position = Vector2(0, -800)
	cap.size = Vector2(1080, 800 + TOP + 80)
	cap.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_content.add_child(cap)
	_content.move_child(cap, 0)
	# مواقع المراحل
	for lv in LevelsDB.levels:
		var w := int(lv["world"])
		var k := int(lv["id"]) - int(worlds[w]["first"])
		var band_top := TOP + (nw - 1 - w) * BAND
		var y := band_top + BAND - 330.0 - k * STEP
		var x := 540.0 + 290.0 * sin(k * 1.1 + w * 0.7)
		_points.append(Vector2(x, y))
	_build_path()
	_build_banners()
	_build_nodes()
	_build_hud()
	var scroll_catcher := Control.new()
	scroll_catcher.size = Vector2(1080, 1920)
	scroll_catcher.gui_input.connect(_on_input)
	add_child(scroll_catcher)
	move_child(scroll_catcher, 1)
	_toast = UI.label("", 44, UI.INK, false)
	_toast.add_theme_stylebox_override("normal", UI.pill_style(UI.CREAM, 40))
	_toast.size = Vector2(760, 90)
	_toast.position = Vector2(160, 1700)
	_toast.modulate.a = 0.0
	add_child(_toast)
	var cur := focus_id if focus_id > 0 else mini(SaveData.unlocked, LevelsDB.count())
	_scroll_y = clampf(_points[cur - 1].y - 1250.0, 0.0, _max_scroll)
	_apply_scroll()


func _build_path() -> void:
	var smooth := _smooth(_points)
	var cur := mini(SaveData.unlocked, LevelsDB.count())
	for pass_i in 3:
		var l := Line2D.new()
		l.joint_mode = Line2D.LINE_JOINT_ROUND
		l.begin_cap_mode = Line2D.LINE_CAP_ROUND
		l.end_cap_mode = Line2D.LINE_CAP_ROUND
		l.antialiased = true
		match pass_i:
			0:
				l.width = 62.0
				l.default_color = Color(0, 0, 0, 0.22)
			1:
				l.width = 40.0
				l.default_color = Color(1, 0.96, 0.85, 0.55)
			_:
				l.width = 40.0
				l.default_color = Color("ffd166")
		var pts := smooth
		if pass_i == 2:
			pts = smooth.slice(0, maxi(2, int(float(smooth.size()) * float(cur - 1) / float(maxi(1, _points.size() - 1)))))
		for p in pts:
			l.add_point(p)
		_content.add_child(l)


func _smooth(pts: Array[Vector2]) -> Array[Vector2]:
	var out: Array[Vector2] = []
	for i in range(pts.size() - 1):
		var p0 := pts[maxi(i - 1, 0)]
		var p1 := pts[i]
		var p2 := pts[i + 1]
		var p3 := pts[mini(i + 2, pts.size() - 1)]
		for s in 16:
			var t := s / 16.0
			var t2 := t * t
			var t3 := t2 * t
			out.append(0.5 * ((2.0 * p1) + (-p0 + p2) * t + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2 + (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3))
	out.append(pts[pts.size() - 1])
	return out


func _build_banners() -> void:
	var nw := LevelsDB.worlds.size()
	for w in nw:
		var band_top := TOP + (nw - 1 - w) * BAND
		var rib := Control.new()
		rib.position = Vector2(140, band_top + 20)
		rib.size = Vector2(800, 130)
		rib.draw.connect(func():
			rib.draw_colored_polygon(PackedVector2Array([Vector2(0, 30), Vector2(60, 30), Vector2(60, 130), Vector2(0, 130)]), Color("c9923a"))
			rib.draw_colored_polygon(PackedVector2Array([Vector2(800, 30), Vector2(740, 30), Vector2(740, 130), Vector2(800, 130)]), Color("c9923a"))
			rib.draw_style_box(UI.pill_style(UI.GOLD, 28, 10.0, Color("c9923a")), Rect2(40, 0, 720, 112)))
		rib.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_content.add_child(rib)
		var t := UI.label("عالم " + str(LevelsDB.worlds[w]["name"]), 66, UI.INK)
		t.size = Vector2(720, 112)
		t.position = Vector2(40, 0)
		t.offset_bottom = -26
		t.add_theme_constant_override("line_spacing", 0)
		rib.add_child(t)


func _build_nodes() -> void:
	var unlocked := mini(SaveData.unlocked, LevelsDB.count())
	for lv in LevelsDB.levels:
		var id := int(lv["id"])
		var st := "locked"
		if id < unlocked or (id == unlocked and SaveData.stars_of(id) > 0):
			st = "done"
		elif id == unlocked:
			st = "open"
		var n := LevelNode.new().setup(id, st, SaveData.stars_of(id))
		n.position = _points[id - 1] - Vector2(110, 100)
		_content.add_child(n)
		_nodes.append(n)
		if st == "open":
			var m := Mascot.new()
			m.scale = Vector2(0.5, 0.5)
			m.position = _points[id - 1] + Vector2(-200, -70)
			m.z_index = 5
			_content.add_child(m)


func _build_hud() -> void:
	var bar := Control.new()
	bar.size = Vector2(1080, 210)
	bar.mouse_filter = Control.MOUSE_FILTER_IGNORE
	bar.draw.connect(func():
		for i in 14:
			bar.draw_rect(Rect2(0, i * 15, 1080, 15), Color(0.1, 0.05, 0.25, 0.62 * (1.0 - i / 14.0))))
	add_child(bar)
	var home := IconBtn.new().setup("home", 120)
	home.position = Vector2(930 - 90, 50)
	home.pressed.connect(func(): app.go("menu"))
	add_child(home)
	var pill := Control.new()
	pill.position = Vector2(60, 56)
	pill.size = Vector2(300, 108)
	pill.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var total := SaveData.total_stars()
	pill.draw.connect(func():
		pill.draw_style_box(UI.pill_style(Color(0, 0, 0, 0.38), 54), Rect2(Vector2.ZERO, pill.size))
		UI.draw_star(pill, Vector2(56, 54), 34.0, UI.GOLD, UI.ORANGE))
	add_child(pill)
	var cnt := UI.label(UI.ar_num(total), 58, Color.WHITE)
	cnt.position = Vector2(110, 0)
	cnt.size = Vector2(170, 108)
	cnt.offset_bottom = -18
	pill.add_child(cnt)
	_hud_title = UI.label("", 56, Color.WHITE)
	_hud_title.position = Vector2(300, 52)
	_hud_title.size = Vector2(480, 110)
	_hud_title.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.4))
	_hud_title.add_theme_constant_override("shadow_offset_y", 5)
	add_child(_hud_title)


func _current_world() -> int:
	var center_y := _scroll_y + 960.0
	var nw := LevelsDB.worlds.size()
	for w in nw:
		var band_top := TOP + (nw - 1 - w) * BAND
		if center_y >= band_top and center_y < band_top + BAND:
			return w
	return 0 if center_y > TOP else nw - 1


func _apply_scroll() -> void:
	_scroll_y = clampf(_scroll_y, 0.0, _max_scroll)
	_content.position.y = -_scroll_y
	_hud_title.text = str(LevelsDB.worlds[_current_world()]["name"])


func _process(delta: float) -> void:
	if not _pressing and absf(_vel) > 8.0:
		_scroll_y += _vel * delta
		_vel = lerpf(_vel, 0.0, minf(1.0, delta * 4.0))
		_apply_scroll()


func _on_input(event: InputEvent) -> void:
	if event is InputEventMouseButton:
		if event.button_index == MOUSE_BUTTON_WHEEL_UP and event.pressed:
			_scroll_y -= 320.0
			_apply_scroll()
		elif event.button_index == MOUSE_BUTTON_WHEEL_DOWN and event.pressed:
			_scroll_y += 320.0
			_apply_scroll()
		elif event.button_index == MOUSE_BUTTON_LEFT:
			if event.pressed:
				_pressing = true
				_moved = false
				_vel = 0.0
				_press_pos = event.position
				_last_y = event.position.y
			else:
				_pressing = false
				if not _moved:
					_tap(event.position)
	elif event is InputEventMouseMotion and _pressing:
		if event.position.distance_to(_press_pos) > 22.0:
			_moved = true
		if _moved:
			var dy: float = event.position.y - _last_y
			_scroll_y -= dy
			_vel = lerpf(_vel, -dy * 60.0, 0.5)
			_apply_scroll()
		_last_y = event.position.y


func _tap(pos: Vector2) -> void:
	var p := pos + Vector2(0, _scroll_y)
	for i in _points.size():
		if p.distance_to(_points[i]) <= 95.0:
			_open(i + 1)
			return


func _open(id: int) -> void:
	if id > SaveData.unlocked:
		_say("أنهِ المرحلة السابقة أولاً")
		var n := _nodes[id - 1]
		var tw := create_tween()
		tw.tween_property(n, "rotation_degrees", -6.0, 0.05)
		tw.tween_property(n, "rotation_degrees", 6.0, 0.08)
		tw.tween_property(n, "rotation_degrees", 0.0, 0.06)
		return
	app.go("level", {"id": id})


func _say(text: String) -> void:
	_toast.text = text
	var tw := create_tween()
	tw.tween_property(_toast, "modulate:a", 1.0, 0.12)
	tw.tween_interval(1.4)
	tw.tween_property(_toast, "modulate:a", 0.0, 0.3)


func on_back() -> void:
	app.go("menu")
