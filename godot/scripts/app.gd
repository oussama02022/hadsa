extends Control
## جذر التطبيق: يبدّل الشاشات بتلاشٍ لطيف. الإطار ثابت 1080×1920 ويتوسّط على الهواتف الأطول.

const SCREENS := {
	"splash": preload("res://scripts/screens/splash.gd"),
	"menu": preload("res://scripts/screens/menu.gd"),
	"map": preload("res://scripts/screens/world_map.gd"),
	"level": preload("res://scripts/screens/level_screen.gd"),
}

var current: GameScreen
var start_screen := "splash"
var start_args := {}
var no_save := false   # للاختبارات ولقطات الشاشة
var _stage: Control
var _fade: ColorRect
var _busy := false


func _ready() -> void:
	SaveData.load_data()
	LevelsDB.load_all()
	set_anchors_preset(Control.PRESET_FULL_RECT)
	_stage = Control.new()
	_stage.size = Vector2(1080, 1920)
	_stage.mouse_filter = Control.MOUSE_FILTER_PASS
	add_child(_stage)
	_fade = ColorRect.new()
	_fade.color = Color(0.1, 0.05, 0.25, 1.0)
	_fade.position = Vector2(-500, -500)
	_fade.size = Vector2(2080, 2920)
	_fade.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_fade.modulate.a = 0.0
	_fade.z_index = 100
	_stage.add_child(_fade)
	get_viewport().size_changed.connect(_center)
	_center()
	go(start_screen, start_args, false)


func _center() -> void:
	var vh := get_viewport_rect().size.y
	_stage.position = Vector2(0, maxf(0.0, (vh - 1920.0) / 2.0))


func go(screen_name: String, args := {}, fade := true) -> void:
	if _busy:
		return
	_busy = true
	if fade:
		var t := create_tween()
		t.tween_property(_fade, "modulate:a", 1.0, 0.2)
		await t.finished
	if current:
		current.queue_free()
	var s: GameScreen = SCREENS[screen_name].new()
	s.app = self
	s.size = Vector2(1080, 1920)
	s.setup(args)
	_stage.add_child(s)
	_stage.move_child(s, 0)
	current = s
	if fade:
		var t2 := create_tween()
		t2.tween_property(_fade, "modulate:a", 0.0, 0.25)
		await t2.finished
	_busy = false
