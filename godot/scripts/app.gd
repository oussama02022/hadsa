extends Control
## جذر التطبيق: يبدّل الشاشات بتلاشٍ لطيف. الإطار ثابت 1080×1920 ويتوسّط على الهواتف الأطول.

const SCREENS := {
	"splash": preload("res://scripts/screens/splash.gd"),
	"menu": preload("res://scripts/screens/menu.gd"),
	"map": preload("res://scripts/screens/world_map.gd"),
	"level": preload("res://scripts/screens/level_screen.gd"),
	"settings": preload("res://scripts/screens/settings.gd"),
}

var current: GameScreen
var start_screen := "splash"
var start_args := {}
var no_save := false   # للاختبارات ولقطات الشاشة
var _stage: Control
var _fade: ColorRect
var _busy := false
var _logger := BootLogger.new()
var _err_label: Label
var _err_count := 0


func _ready() -> void:
	layout_direction = Control.LAYOUT_DIRECTION_LTR   # التخطيط ثابت؛ النص العربي يُعرَض RTL بنفسه
	OS.add_logger(_logger)
	_set_boot("scene ok")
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
	_err_label = Label.new()
	_err_label.position = Vector2(20, 20)
	_err_label.size = Vector2(1040, 10)
	_err_label.autowrap_mode = TextServer.AUTOWRAP_ARBITRARY
	_err_label.add_theme_font_size_override("font_size", 26)
	_err_label.add_theme_color_override("font_color", Color("ffdddd"))
	_err_label.add_theme_stylebox_override("normal", UI.pill_style(Color(0.35, 0, 0, 0.88), 12))
	_err_label.z_index = 1000
	_err_label.visible = false
	_err_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_err_label)
	go(start_screen, start_args, false)
	_set_boot("screen ok")
	var boot := get_node_or_null("Boot")
	if boot and _logger.lines.is_empty():
		boot.queue_free()


func _center() -> void:
	# الإطار 1080×1920 يُلائم عرض الشاشة الفعلي (ولو لم يطبّق المحرك التمدد)، ويتوسط رأسياً
	var vs := get_viewport_rect().size
	var k := vs.x / 1080.0 if vs.x > 0.0 else 1.0
	_stage.scale = Vector2(k, k)
	_stage.position = Vector2(0, maxf(0.0, (vs.y - 1920.0 * k) / 2.0))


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


func _set_boot(text: String) -> void:
	var b := get_node_or_null("Boot") as Label
	if b:
		b.text = "Hadsa: " + text


func _process(_delta: float) -> void:
	# أخطاء وقت التشغيل تظهر فوق الشاشة في النسخ التجريبية فقط
	if _err_label and OS.is_debug_build() and _logger.lines.size() != _err_count:
		_err_count = _logger.lines.size()
		_err_label.text = "ERRORS (%d)\n" % _err_count + "\n".join(_logger.lines.slice(0, 14))
		_err_label.size.y = 10
		_err_label.visible = true


func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST and current:
		current.on_back()
