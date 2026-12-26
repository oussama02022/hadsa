extends GameScreen
## الإعدادات: اهتزاز، صوت، وإعادة التقدّم بتأكيد.

var _reset_btn: BigButton
var _reset_armed := false


func _ready() -> void:
	add_child(UI.gradient_bg(Color("2d1b69"), Color("6a2f8f")))
	var back := IconBtn.new().setup("back", 120)
	back.position = Vector2(850, 50)
	back.pressed.connect(on_back)
	add_child(back)
	var title := UI.label("الإعدادات", 90, UI.GOLD)
	title.position = Vector2(100, 60)
	title.size = Vector2(700, 130)
	add_child(title)
	_row("الاهتزاز", 330, SaveData.vibrate, func(v: bool):
		SaveData.vibrate = v
		SaveData.save()
		if v:
			Input.vibrate_handheld(40))
	_row("الصوت", 530, SaveData.sound, func(v: bool):
		SaveData.sound = v
		SaveData.save())
	_reset_btn = BigButton.new().setup("إعادة التقدّم", UI.CORAL, Color.WHITE, Vector2(640, 150), 64)
	_reset_btn.position = Vector2(220, 900)
	_reset_btn.pressed.connect(_on_reset)
	add_child(_reset_btn)
	var note := UI.label("تُمسح النجوم والمراحل المفتوحة", 40, Color(1, 1, 1, 0.65), false)
	note.position = Vector2(0, 1070)
	note.size = Vector2(1080, 60)
	add_child(note)


func _row(text: String, y: float, initial: bool, cb: Callable) -> void:
	var panel := Panel.new()
	panel.position = Vector2(80, y)
	panel.size = Vector2(920, 150)
	panel.add_theme_stylebox_override("panel", UI.pill_style(Color(0, 0, 0, 0.28), 40))
	add_child(panel)
	var l := UI.label(text, 64, Color.WHITE)
	l.position = Vector2(300, 0)
	l.size = Vector2(580, 150)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	l.offset_bottom = -22
	panel.add_child(l)
	var sw := ToggleSwitch.new().setup(initial)
	sw.position = Vector2(40, 30)
	sw.toggled.connect(cb)
	panel.add_child(sw)


func _on_reset() -> void:
	if not _reset_armed:
		_reset_armed = true
		var lab := _reset_btn.get_child(0) as Label
		lab.text = "اضغط مرة أخرى للتأكيد"
		lab.add_theme_font_size_override("font_size", 50)
		await get_tree().create_timer(3.0).timeout
		if is_instance_valid(_reset_btn) and _reset_armed:
			_reset_armed = false
			lab.text = "إعادة التقدّم"
			lab.add_theme_font_size_override("font_size", 64)
		return
	SaveData.reset_progress(not app.get("no_save"))
	_reset_armed = false
	app.go("menu")


func on_back() -> void:
	app.go("menu")
