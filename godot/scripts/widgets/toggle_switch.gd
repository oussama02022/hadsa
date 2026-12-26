class_name ToggleSwitch
extends Control
## مفتاح تشغيل/إيقاف مرسوم بالكود.

signal toggled(on: bool)

var on := true
var _knob := 1.0   # 0 = إيقاف، 1 = تشغيل (للحركة)


func setup(initial: bool) -> ToggleSwitch:
	on = initial
	_knob = 1.0 if initial else 0.0
	size = Vector2(170, 90)
	custom_minimum_size = size
	return self


func _draw() -> void:
	var track := UI.TEAL if on else Color(1, 1, 1, 0.25)
	draw_style_box(UI.pill_style(track, 45), Rect2(Vector2.ZERO, size))
	# المفتاح يتحرك لليسار عند التشغيل (RTL: التشغيل جهة اليمين)
	var x := lerpf(size.x - 45.0, 45.0, 1.0 - _knob)
	draw_circle(Vector2(x, 47), 34, Color(0, 0, 0, 0.25))
	draw_circle(Vector2(x, 45), 34, UI.CREAM)


func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and event.pressed:
		on = not on
		create_tween().tween_method(func(v: float): _knob = v; queue_redraw(), _knob, 1.0 if on else 0.0, 0.15)
		toggled.emit(on)
