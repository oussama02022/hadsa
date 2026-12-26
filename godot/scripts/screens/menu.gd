extends GameScreen
## القائمة الرئيسية: حروف تطفو في الخلفية، الشخصية، وزرّ واحد واضح.

const FLOATERS := ["ا", "ب", "ت", "ح", "د", "ر", "س", "ع", "ق", "ك", "ل", "م", "ن", "ه", "و", "ي"]

var _mascot: Mascot


func _ready() -> void:
	add_child(UI.gradient_bg(Color("2d1b69"), Color("8a3fa8")))
	_floating_letters()
	var glow := Control.new()
	glow.position = Vector2(540, 800)
	glow.draw.connect(func():
		for i in 6:
			glow.draw_circle(Vector2.ZERO, 360.0 - i * 48.0, Color(1, 0.82, 0.4, 0.05 + i * 0.012)))
	glow.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(glow)
	var title := UI.label("حدسة", 260, UI.GOLD)
	title.position = Vector2(0, 200)
	title.size = Vector2(1080, 330)
	title.pivot_offset = Vector2(540, 165)
	title.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.35))
	title.add_theme_constant_override("shadow_offset_y", 12)
	add_child(title)
	title.scale = Vector2.ZERO
	create_tween().tween_property(title, "scale", Vector2.ONE, 0.6).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	_mascot = Mascot.new()
	_mascot.position = Vector2(540, 830)
	_mascot.scale = Vector2(1.5, 1.5)
	add_child(_mascot)
	var lvl := mini(SaveData.unlocked, maxi(1, LevelsDB.count()))
	var btn := BigButton.new().setup("العب" if lvl == 1 else "تابع", UI.GOLD, UI.INK, Vector2(640, 180), 92)
	btn.position = Vector2(220, 1260)
	btn.pivot_offset = btn.size / 2.0
	add_child(btn)
	btn.pressed.connect(func(): app.go("map"))
	var tween := create_tween().set_loops()
	tween.tween_property(btn, "scale", Vector2(1.04, 1.04), 0.8).set_trans(Tween.TRANS_SINE)
	tween.tween_property(btn, "scale", Vector2.ONE, 0.8).set_trans(Tween.TRANS_SINE)
	var info := UI.label("المرحلة %s   ·   النجوم %s" % [UI.ar_num(lvl), UI.ar_num(SaveData.total_stars())], 44, Color(1, 1, 1, 0.85), false)
	info.position = Vector2(0, 1480)
	info.size = Vector2(1080, 70)
	add_child(info)
	_mascot.react("calm")
	var gear := IconBtn.new().setup("gear", 120)
	gear.position = Vector2(60, 50)
	gear.pressed.connect(func(): app.go("settings"))
	add_child(gear)


func _floating_letters() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 5
	for i in 20:
		var l := UI.label(FLOATERS[rng.randi() % FLOATERS.size()], rng.randi_range(90, 220), Color(1, 1, 1, rng.randf_range(0.05, 0.12)))
		l.size = Vector2(240, 300)
		l.position = Vector2(rng.randf_range(-40, 900), rng.randf_range(-100, 1800))
		l.rotation_degrees = rng.randf_range(-25, 25)
		add_child(l)
		var tw := create_tween().set_loops()
		var drift := rng.randf_range(120, 260)
		var dur := rng.randf_range(5.0, 9.0)
		tw.tween_property(l, "position:y", l.position.y - drift, dur).set_trans(Tween.TRANS_SINE)
		tw.tween_property(l, "position:y", l.position.y, dur).set_trans(Tween.TRANS_SINE)


func on_back() -> void:
	get_tree().quit()
