class_name BigButton
extends Control
## زر كبير بشكل حلوى: ظلّ سفلي سميك ويغوص عند اللمس.

signal pressed

var _style: StyleBoxFlat
var _label: Label
var _down := false


func setup(text: String, color: Color, text_color: Color, size_px: Vector2, font_size := 78) -> BigButton:
	size = size_px
	custom_minimum_size = size_px
	pivot_offset = size_px / 2.0
	_style = UI.pill_style(color, int(size_px.y / 2.0), 16.0, color.darkened(0.35))
	_label = UI.label(text, font_size, text_color)
	_label.set_anchors_preset(Control.PRESET_FULL_RECT)
	_label.offset_bottom = -font_size * 0.42
	add_child(_label)
	return self


func _draw() -> void:
	var r := Rect2(Vector2(0, 8 if _down else 0), size - Vector2(0, 8 if _down else 0))
	draw_style_box(_style, r)
	# لمعة علوية خفيفة
	draw_rect(Rect2(size.x * 0.12, 14, size.x * 0.76, 8), Color(1, 1, 1, 0.28), true)


func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed:
			_down = true
			scale = Vector2(0.96, 0.96)
			queue_redraw()
		elif _down:
			_down = false
			scale = Vector2.ONE
			queue_redraw()
			if Rect2(Vector2.ZERO, size).has_point(event.position):
				pressed.emit()
