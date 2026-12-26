extends Control
## شاشة تشخيص مؤقتة للنسخ التجريبية: تثبت أن العرض يعمل على الجهاز وتعرض معلوماته،
## ثم زرّ يبدأ اللعبة الحقيقية. تُزال بعد حل مشكلة الشاشة الرمادية.

var _info: Label


func _ready() -> void:
	var bg := ColorRect.new()
	bg.color = Color("2d1b69")
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(bg)
	var title := Label.new()
	title.text = "HADSA DIAG"
	title.add_theme_font_size_override("font_size", 64)
	title.position = Vector2(40, 90)
	add_child(title)
	_info = Label.new()
	_info.add_theme_font_size_override("font_size", 34)
	_info.position = Vector2(40, 220)
	_info.size = Vector2(1000, 1300)
	_info.autowrap_mode = TextServer.AUTOWRAP_ARBITRARY
	add_child(_info)
	var b := Button.new()
	b.text = "START GAME"
	b.add_theme_font_size_override("font_size", 64)
	b.position = Vector2(100, 1560)
	b.size = Vector2(880, 200)
	b.pressed.connect(func(): get_tree().change_scene_to_file("res://scenes/main.tscn"))
	add_child(b)
	_update()
	var t := Timer.new()
	t.wait_time = 0.5
	t.autostart = true
	t.timeout.connect(_update)
	add_child(t)


func _update() -> void:
	var lines := PackedStringArray()
	lines.append("godot: " + str(Engine.get_version_info().get("string", "?")))
	lines.append("os: %s  model: %s" % [OS.get_name(), OS.get_model_name()])
	lines.append("locale: " + OS.get_locale())
	lines.append("renderer: " + RenderingServer.get_current_rendering_method())
	lines.append("gpu: %s / %s" % [RenderingServer.get_video_adapter_vendor(), RenderingServer.get_video_adapter_name()])
	lines.append("window: " + str(DisplayServer.window_get_size()))
	lines.append("screen: %s scale %s" % [str(DisplayServer.screen_get_size()), str(DisplayServer.screen_get_scale())])
	lines.append("orientation: " + str(DisplayServer.screen_get_orientation()))
	lines.append("viewport: " + str(get_viewport_rect()))
	lines.append("safe area: " + str(DisplayServer.get_display_safe_area()))
	lines.append("rtl layout: " + str(is_layout_rtl()))
	lines.append("this control: " + str(get_global_rect()))
	_info.text = "\n".join(lines)
