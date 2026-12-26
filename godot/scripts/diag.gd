extends Control
## شاشة تشخيص مؤقتة للنسخ التجريبية: تعرض معلومات الجهاز والعرض، وزرّ يبدأ اللعبة الحقيقية.
## تُزال بعد حل مشكلة الشاشة الرمادية. التخطيط بالحاويات ليبقى ظاهراً مهما كان عرض الإطار.

var _info: Label


func _ready() -> void:
	layout_direction = Control.LAYOUT_DIRECTION_LTR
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
	title.text = "HADSA DIAG 2"
	title.add_theme_font_size_override("font_size", 56)
	box.add_child(title)
	_info = Label.new()
	_info.add_theme_font_size_override("font_size", 30)
	_info.autowrap_mode = TextServer.AUTOWRAP_ARBITRARY
	_info.size_flags_vertical = Control.SIZE_EXPAND_FILL
	box.add_child(_info)
	var b := Button.new()
	b.text = "START GAME"
	b.add_theme_font_size_override("font_size", 56)
	b.custom_minimum_size = Vector2(0, 180)
	b.pressed.connect(func(): get_tree().change_scene_to_file("res://scenes/main.tscn"))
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
	_info.text = "\n".join(lines)
