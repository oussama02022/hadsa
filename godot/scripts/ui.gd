class_name UI
extends RefCounted
## أدوات مشتركة للواجهة: خطوط وألوان وتسميات ونجوم، كلها بالكود.

const GOLD := Color("ffd166")
const INK := Color("2d1b69")
const CREAM := Color("fff3d6")
const TEAL := Color("2ec4b6")
const CORAL := Color("ff6b6b")
const ORANGE := Color("ffb703")

static var _black: FontFile
static var _bold: FontFile


static func black() -> FontFile:
	if _black == null:
		_black = load("res://assets/fonts/Cairo-Black.ttf")
	return _black


static func bold() -> FontFile:
	if _bold == null:
		_bold = load("res://assets/fonts/Cairo-Bold.ttf")
	return _bold


static func ar_num(n: int) -> String:
	const D := "٠١٢٣٤٥٦٧٨٩"
	var s := ""
	for ch in str(n):
		s += D[int(ch)]
	return s


static func label(text: String, size: int, color: Color, heavy := true) -> Label:
	var l := Label.new()
	l.text = text
	l.add_theme_font_override("font", black() if heavy else bold())
	l.add_theme_font_size_override("font_size", size)
	l.add_theme_color_override("font_color", color)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	l.text_direction = Control.TEXT_DIRECTION_RTL
	l.language = "ar"
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return l


## خلفية متدرّجة أكبر من الشاشة قليلاً ليبقى الشكل سليماً على الهواتف الأطول.
static func gradient_bg(top: Color, bottom: Color) -> TextureRect:
	var grad := Gradient.new()
	grad.set_color(0, top)
	grad.set_color(1, bottom)
	var tex := GradientTexture2D.new()
	tex.gradient = grad
	tex.fill_from = Vector2(0.5, 0.0)
	tex.fill_to = Vector2(0.5, 1.0)
	tex.width = 8
	tex.height = 256
	var bg := TextureRect.new()
	bg.texture = tex
	bg.stretch_mode = TextureRect.STRETCH_SCALE
	bg.position = Vector2(0, -500)
	bg.size = Vector2(1080, 2920)
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return bg


static func star_points(c: Vector2, r_out: float, r_in := -1.0, rot := -PI / 2.0) -> PackedVector2Array:
	if r_in < 0.0:
		r_in = r_out * 0.46
	var pts := PackedVector2Array()
	for i in 10:
		var r := r_out if i % 2 == 0 else r_in
		var a := rot + i * PI / 5.0
		pts.append(c + Vector2(cos(a), sin(a)) * r)
	return pts


## نجمة بحافّة مدوّرة قليلاً: نرسمها مرتين (حدّ ثم حشو).
static func draw_star(ci: CanvasItem, c: Vector2, r: float, fill: Color, edge: Color) -> void:
	var pts := star_points(c, r)
	var loop := pts.duplicate()
	loop.append(pts[0])
	ci.draw_colored_polygon(pts, fill)
	ci.draw_polyline(loop, edge, maxf(2.0, r * 0.12), true)


static func pill_style(color: Color, radius := 60, depth := 0.0, depth_color := Color.BLACK) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = color
	s.set_corner_radius_all(radius)
	if depth > 0.0:
		s.border_width_bottom = int(depth)
		s.border_color = depth_color
	return s
