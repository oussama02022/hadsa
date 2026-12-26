class_name IconBtn
extends Control
## زر دائري صغير برمز مرسوم بالكود: back, home, bulb.

signal pressed

var kind := "back"
var _down := false


func setup(k: String, diameter := 120.0) -> IconBtn:
	kind = k
	size = Vector2(diameter, diameter)
	custom_minimum_size = size
	pivot_offset = size / 2.0
	return self


func _draw() -> void:
	var c := size / 2.0
	var r := size.x / 2.0 - 4.0
	draw_circle(c + Vector2(0, 6), r, Color(0, 0, 0, 0.28))
	draw_circle(c, r, UI.CREAM if not _down else UI.CREAM.darkened(0.1))
	var ink := UI.INK
	match kind:
		"back":   # سهم يشير لليمين (الرجوع في العربية)
			var a := r * 0.46
			draw_colored_polygon(PackedVector2Array([c + Vector2(a, 0), c + Vector2(-a * 0.3, -a), c + Vector2(-a * 0.3, -a * 0.38), c + Vector2(-a, -a * 0.38), c + Vector2(-a, a * 0.38), c + Vector2(-a * 0.3, a * 0.38), c + Vector2(-a * 0.3, a)]), ink)
		"home":
			var a := r * 0.5
			draw_colored_polygon(PackedVector2Array([c + Vector2(0, -a), c + Vector2(a * 1.1, -a * 0.1), c + Vector2(-a * 1.1, -a * 0.1)]), ink)
			draw_rect(Rect2(c + Vector2(-a * 0.75, -a * 0.1), Vector2(a * 1.5, a * 1.1)), ink)
			draw_rect(Rect2(c + Vector2(-a * 0.2, a * 0.35), Vector2(a * 0.4, a * 0.65)), UI.CREAM)
		"gear":
			var g := r * 0.5
			for k in 8:
				var a := k * TAU / 8.0
				draw_line(c + Vector2(cos(a), sin(a)) * g * 0.8, c + Vector2(cos(a), sin(a)) * g * 1.25, ink, r * 0.2, true)
			draw_circle(c, g, ink)
			draw_circle(c, g * 0.45, UI.CREAM)
		"reveal":   # بطاقة حرف مكشوف
			var a := r * 0.46
			draw_style_box(UI.pill_style(ink, 10), Rect2(c - Vector2(a, a), Vector2(a * 2, a * 2)))
			draw_style_box(UI.pill_style(UI.CREAM, 6), Rect2(c - Vector2(a * 0.7, a * 0.7), Vector2(a * 1.4, a * 1.4)))
			draw_circle(c + Vector2(0, a * 0.1), a * 0.28, UI.ORANGE)
		"shuffle":
			var a := r * 0.46
			draw_line(c + Vector2(-a, -a * 0.5), c + Vector2(a * 0.6, a * 0.5), ink, r * 0.14, true)
			draw_line(c + Vector2(-a, a * 0.5), c + Vector2(a * 0.6, -a * 0.5), ink, r * 0.14, true)
			for sgn in [-1.0, 1.0]:
				var tip := c + Vector2(a, sgn * a * 0.55)
				draw_colored_polygon(PackedVector2Array([tip, tip + Vector2(-a * 0.55, -a * 0.3), tip + Vector2(-a * 0.3, a * 0.5)]), ink)
		"bulb":
			var a := r * 0.42
			draw_circle(c + Vector2(0, -a * 0.2), a, UI.ORANGE)
			draw_rect(Rect2(c + Vector2(-a * 0.5, a * 0.6), Vector2(a, a * 0.55)), ink)
			draw_arc(c + Vector2(0, -a * 0.2), a, PI * 1.1, PI * 1.6, 12, Color(1, 1, 1, 0.8), 4.0, true)


func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed:
			_down = true
			scale = Vector2(0.92, 0.92)
			queue_redraw()
		elif _down:
			_down = false
			scale = Vector2.ONE
			queue_redraw()
			if Rect2(Vector2.ZERO, size).has_point(event.position):
				pressed.emit()
