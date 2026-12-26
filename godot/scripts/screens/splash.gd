extends GameScreen
## شاشة التحميل: الشخصية والشعار وشريط يتقدّم مع تحميل الموارد فعلاً.

const TIPS := ["اسحب إصبعك على الحروف المتجاورة", "كل مرحلة فيها كلمات مخبّأة", "لا تستعجل، فكّر قليلاً"]
const ASSETS := ["brain_body", "bulb_off", "bulb_on", "eye_white_a", "pupil", "glasses", "mark_exclaim"]

var _fill: Panel
var _mascot: Mascot
var _tip: Label
const BAR_W := 700.0


func _ready() -> void:
	add_child(UI.gradient_bg(Color("1d1050"), Color("6a2f8f")))
	_stars()
	_mascot = Mascot.new()
	_mascot.position = Vector2(540, 720)
	_mascot.scale = Vector2(1.35, 1.35)
	add_child(_mascot)
	var title := UI.label("حدسة", 230, UI.GOLD)
	title.position = Vector2(0, 930)
	title.size = Vector2(1080, 290)
	title.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.35))
	title.add_theme_constant_override("shadow_offset_y", 10)
	add_child(title)
	var sub := UI.label("لعبة الكلمات والألغاز", 46, Color(1, 1, 1, 0.8), false)
	sub.position = Vector2(0, 1275)
	sub.size = Vector2(1080, 70)
	add_child(sub)
	# شريط التحميل
	var track := Panel.new()
	track.position = Vector2((1080 - BAR_W) / 2.0, 1500)
	track.size = Vector2(BAR_W, 38)
	track.add_theme_stylebox_override("panel", UI.pill_style(Color(0, 0, 0, 0.35), 19))
	add_child(track)
	_fill = Panel.new()
	_fill.position = Vector2(0, 0)
	_fill.size = Vector2(38, 38)
	_fill.add_theme_stylebox_override("panel", UI.pill_style(UI.GOLD, 19))
	track.add_child(_fill)
	_tip = UI.label(TIPS[0], 40, Color(1, 1, 1, 0.75), false)
	_tip.position = Vector2(0, 1580)
	_tip.size = Vector2(1080, 70)
	add_child(_tip)
	_run()


func _stars() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 11
	for i in 30:
		var d := ColorRect.new()
		var sz := rng.randf_range(4.0, 9.0)
		d.size = Vector2(sz, sz)
		d.position = Vector2(rng.randf_range(10, 1070), rng.randf_range(10, 1900))
		d.color = Color(1, 1, 1, rng.randf_range(0.15, 0.55))
		d.mouse_filter = Control.MOUSE_FILTER_IGNORE
		add_child(d)
		var tw := create_tween().set_loops()
		tw.tween_property(d, "modulate:a", 0.2, rng.randf_range(0.8, 2.2))
		tw.tween_property(d, "modulate:a", 1.0, rng.randf_range(0.8, 2.2))


func _run() -> void:
	var total := ASSETS.size() + 1
	var done := 0
	var started := Time.get_ticks_msec()
	LevelsDB.load_all()
	done += 1
	await _progress(done, total)
	for a in ASSETS:
		load("res://assets/mascot/%s.webp" % a)
		done += 1
		await _progress(done, total)
	_tip.text = TIPS[1]
	# حدّ أدنى للعرض كي لا تومض الشاشة
	var wait := 1800 - (Time.get_ticks_msec() - started)
	if wait > 0:
		await get_tree().create_timer(wait / 1000.0).timeout
	_mascot.react("happy")
	await get_tree().create_timer(0.5).timeout
	app.go("menu")


func _progress(done: int, total: int) -> void:
	var w := lerpf(38.0, BAR_W, float(done) / total)
	var tw := create_tween()
	tw.tween_property(_fill, "size:x", w, 0.22).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	await tw.finished
