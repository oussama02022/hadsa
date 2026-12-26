extends Control
## شاشة تشخيص مؤقتة للنسخ التجريبية: تعرض معلومات الجهاز والعرض، وزرّ يبدأ اللعبة الحقيقية.
## تُزال بعد حل مشكلة الشاشة الرمادية. التخطيط بالحاويات ليبقى ظاهراً مهما كان عرض الإطار.

var _info: Label
var _logger := BootLogger.new()
var _load_report := PackedStringArray()
var _game: Node

const CHECK := [
	"res://scripts/ui.gd", "res://scripts/game_screen.gd", "res://scripts/word_logic.gd", "res://scripts/levels_db.gd",
	"res://scripts/save_data.gd", "res://scripts/mascot.gd", "res://scripts/boot_logger.gd",
	"res://scripts/widgets/big_button.gd", "res://scripts/widgets/icon_btn.gd", "res://scripts/widgets/level_node.gd",
	"res://scripts/widgets/scenery.gd", "res://scripts/widgets/toggle_switch.gd",
	"res://scripts/screens/splash.gd", "res://scripts/screens/menu.gd", "res://scripts/screens/world_map.gd",
	"res://scripts/screens/level_screen.gd", "res://scripts/screens/settings.gd", "res://scripts/app.gd",
	"res://scenes/main.tscn", "res://assets/fonts/Cairo-Black.ttf", "res://assets/fonts/Cairo-Bold.ttf",
	"res://assets/mascot/brain_body.webp", "res://assets/mascot/bulb_on.webp",
]


func _ready() -> void:
	layout_direction = Control.LAYOUT_DIRECTION_LTR
	OS.add_logger(_logger)
	_run_load_checks()
	var bg := ColorRect.new()
	bg.color = Color("2d1b69")
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(bg)
	var margin := MarginContainer.new()
	margin.set_anchors_preset(Control.PRESET_FULL_RECT)
	for side in ["left", "right", "top", "bottom"]:
		margin.add_theme_constant_override("margin_" + side, 30)
	add_child(margin)
	var box := VBoxContainer.new()
	box.add_theme_constant_override("separation", 20)
	margin.add_child(box)
	var title := Label.new()
	title.text = "HADSA DIAG 3"
	title.add_theme_font_size_override("font_size", 56)
	box.add_child(title)
	_info = Label.new()
	_info.add_theme_font_size_override("font_size", 24)
	_info.autowrap_mode = TextServer.AUTOWRAP_ARBITRARY
	_info.size_flags_vertical = Control.SIZE_EXPAND_FILL
	box.add_child(_info)
	var b := Button.new()
	b.text = "START GAME (inside diag)"
	b.add_theme_font_size_override("font_size", 56)
	b.custom_minimum_size = Vector2(0, 180)
	b.pressed.connect(_start_game)
	box.add_child(b)
	_update()
	var t := Timer.new()
	t.wait_time = 0.5
	t.autostart = true
	t.timeout.connect(_update)
	add_child(t)


func _update() -> void:
	var win := get_window()
	var lines := PackedStringArray()
	lines.append("godot: " + str(Engine.get_version_info().get("string", "?")))
	lines.append("os: %s  model: %s" % [OS.get_name(), OS.get_model_name()])
	lines.append("locale: " + OS.get_locale())
	lines.append("renderer: " + RenderingServer.get_current_rendering_method())
	lines.append("gpu: %s / %s" % [RenderingServer.get_video_adapter_vendor(), RenderingServer.get_video_adapter_name()])
	lines.append("window size: " + str(win.size))
	lines.append("content_scale_size: %s factor: %s mode: %s aspect: %s" % [str(win.content_scale_size), str(win.content_scale_factor), str(win.content_scale_mode), str(win.content_scale_aspect)])
	lines.append("display window: " + str(DisplayServer.window_get_size()))
	lines.append("screen: %s scale %s" % [str(DisplayServer.screen_get_size()), str(DisplayServer.screen_get_scale())])
	lines.append("orientation: " + str(DisplayServer.screen_get_orientation()))
	lines.append("viewport rect: " + str(get_viewport_rect()))
	lines.append("visible rect: " + str(get_viewport().get_visible_rect()))
	lines.append("safe area: " + str(DisplayServer.get_display_safe_area()))
	lines.append("rtl layout: " + str(is_layout_rtl()))
	lines.append("this control: " + str(get_global_rect()))
	lines.append("-- load checks --")
	lines.append_array(_load_report)
	lines.append("-- engine errors (%d) --" % _logger.lines.size())
	for l in _logger.lines.slice(0, 12):
		lines.append(l)
	_info.text = "\n".join(lines)


func _run_load_checks() -> void:
	for path in CHECK:
		var r = load(path)
		var status := "OK" if r != null else "NULL"
		if r is GDScript and not (r as GDScript).can_instantiate():
			status = "cannot-instantiate"
		_load_report.append("%s  %s" % [status, path.trim_prefix("res://")])


func _start_game() -> void:
	var packed = load("res://scenes/main.tscn")
	if packed == null:
		_load_report.append(">> main.tscn load = NULL")
		return
	var inst = packed.instantiate()
	if inst == null:
		_load_report.append(">> instantiate = NULL")
		return
	_load_report.append(">> game instantiated, adding")
	_game = inst
	add_child(inst)
	move_child(inst, 0)
	# شاشة المعلومات تبقى فوق اللعبة
	_info.get_parent().get_parent().z_index = 50
	_info.get_parent().get_parent().modulate.a = 0.82
