class_name LevelNode
extends Control
## عقدة مرحلة على الخريطة: مقفلة / مفتوحة (الحالية تنبض) / منجزة بنجومها.

const R := 74.0

var number := 1
var state := "locked"   # locked | open | done
var stars_n := 0
var _t := 0.0


func setup(n: int, st: String, st_stars: int) -> LevelNode:
	number = n
	state = st
	stars_n = st_stars
	size = Vector2(220, 250)
	pivot_offset = Vector2(110, 100)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	set_process(st == "open")
	return self


func _process(delta: float) -> void:
	_t += delta
	queue_redraw()


func _draw() -> void:
	var c := Vector2(110, 100)
	var pulse := 0.0
	if state == "open":
		pulse = 0.5 + 0.5 * sin(_t * 3.2)
		draw_circle(c, R + 26.0 + pulse * 14.0, Color(1, 0.72, 0.01, 0.22 * (1.0 - pulse * 0.5)))
	draw_circle(c + Vector2(0, 11), R, Color(0, 0, 0, 0.3))
	var fill: Color
	match state:
		"done": fill = UI.TEAL
		"open": fill = UI.CORAL
		_: fill = Color("8c80b8")
	draw_circle(c + Vector2(0, 7), R, fill.darkened(0.3))
	draw_circle(c, R, fill)
	draw_arc(c, R - 5.0, PI * 1.05, PI * 1.55, 18, fill.lightened(0.45), 7.0, true)
	draw_arc(c, R, 0, TAU, 40, UI.CREAM if state != "locked" else Color("c9c0e6"), 7.0, true)
	if state == "locked":
		_draw_lock(c)
	else:
		var font := UI.black()
		draw_string(font, Vector2(0, c.y + 30), UI.ar_num(number), HORIZONTAL_ALIGNMENT_CENTER, size.x, 84, Color.WHITE)
	# النجوم تحت العقدة
	if state == "done" or stars_n > 0:
		for i in 3:
			var sc := Vector2(c.x + (i - 1) * 56.0, 215.0 - (14.0 if i == 1 else 0.0))
			var got := i < stars_n
			UI.draw_star(self, sc, 24.0 if i == 1 else 20.0, UI.GOLD if got else Color(0, 0, 0, 0.28), UI.ORANGE if got else Color(0, 0, 0, 0.1))


func _draw_lock(c: Vector2) -> void:
	var col := Color("fff3d6")
	draw_arc(c + Vector2(0, -12), 20.0, PI, TAU, 16, col, 8.0, true)
	draw_line(c + Vector2(-20, -12), c + Vector2(-20, 0), col, 8.0)
	draw_line(c + Vector2(20, -12), c + Vector2(20, 0), col, 8.0)
	var body := UI.pill_style(col, 8)
	draw_style_box(body, Rect2(c + Vector2(-30, -2), Vector2(60, 46)))
	draw_circle(c + Vector2(0, 18), 6.0, Color("8c80b8"))
