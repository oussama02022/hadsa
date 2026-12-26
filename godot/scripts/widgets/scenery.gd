class_name Scenery
extends Control
## خلفية عالم واحد على الخريطة، مرسومة بالكود. أسفل الحافة متموّج ليغطي ما تحته.

const W := 1080.0
const THEMES := [
	{ # الشاطئ: رمل ثم بحر ثم سماء (من الأسفل للأعلى)
		"stops": [Color("8fdcec"), Color("48b9d2"), Color("f6dfae")], "at": [0.0, 0.55, 1.0]},
	{ # الغابة
		"stops": [Color("a8d98f"), Color("4f9a62"), Color("2e6a45")], "at": [0.0, 0.5, 1.0]},
	{ # المدينة ليلاً
		"stops": [Color("1d1650"), Color("5a3a97"), Color("e8735a")], "at": [0.0, 0.55, 1.0]},
]

var world := 0
var band_h := 2300.0
var extend := 60.0
var flat_bottom := false


func setup(w: int, h: float, flat: bool) -> Scenery:
	world = w
	band_h = h
	flat_bottom = flat
	size = Vector2(W, h + extend)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	return self


func _wave_y(x: float, base: float) -> float:
	return base + sin(x * 0.011 + world) * 22.0 + sin(x * 0.027) * 10.0


func _draw() -> void:
	var th: Dictionary = THEMES[world % THEMES.size()]
	var stops: Array = th["stops"]
	var at: Array = th["at"]
	var bottom := band_h + extend
	var xs := PackedFloat32Array()
	var x := 0.0
	while x <= W + 40.0:
		xs.append(x)
		x += 40.0
	# تدرّج لوني بشرائح؛ الحافة السفلية متموّجة فتغطي العالم الذي تحته
	var strips := 48
	for si in strips:
		var y0 := bottom * si / strips
		var y1 := bottom * (si + 1) / strips + 1.0
		var col := _grad(stops, at, (y0 + y1) * 0.5 / band_h)
		if flat_bottom or y1 < band_h - 36.0:
			draw_rect(Rect2(0, y0, W, y1 - y0), col)
			continue
		var poly := PackedVector2Array()
		for xx in xs:
			poly.append(Vector2(xx, y0 if flat_bottom else minf(y0, _wave_y(xx, band_h))))
		for k in range(xs.size() - 1, -1, -1):
			poly.append(Vector2(xs[k], y1 if flat_bottom else minf(y1, _wave_y(xs[k], band_h))))
		if not flat_bottom and y0 >= band_h + 40.0:
			continue
		draw_colored_polygon(poly, col)
	var rng := RandomNumberGenerator.new()
	rng.seed = 100 + world
	match world % 3:
		0: _shore(rng)
		1: _forest(rng)
		_: _city(rng)


func _grad(stops: Array, at: Array, t: float) -> Color:
	t = clampf(t, 0.0, 1.0)
	for i in range(at.size() - 1):
		if t <= at[i + 1]:
			var k: float = (float(t) - float(at[i])) / (float(at[i + 1]) - float(at[i]))
			return (stops[i] as Color).lerp(stops[i + 1], k)
	return stops[stops.size() - 1]


func _side_x(rng: RandomNumberGenerator) -> float:
	return rng.randf_range(20.0, 210.0) if rng.randf() < 0.5 else rng.randf_range(870.0, 1060.0)


# ---------------------------------------------------------------- الشاطئ

func _shore(rng: RandomNumberGenerator) -> void:
	# شمس في الأعلى
	var sun := Vector2(840, 230)
	draw_circle(sun, 150, Color(1, 0.95, 0.7, 0.25))
	draw_circle(sun, 96, Color("ffe28a"))
	# أمواج بيضاء في منطقة البحر
	for i in 26:
		var p := Vector2(rng.randf_range(40, 1040), rng.randf_range(band_h * 0.18, band_h * 0.52))
		var w := rng.randf_range(50, 110)
		draw_arc(p, w, PI * 1.15, PI * 1.85, 14, Color(1, 1, 1, 0.38), 6.0, true)
	# قوارب
	for i in 2:
		var b := Vector2(rng.randf_range(120, 900), band_h * (0.28 + 0.1 * i))
		draw_colored_polygon(PackedVector2Array([b + Vector2(-70, 0), b + Vector2(70, 0), b + Vector2(46, 30), b + Vector2(-46, 30)]), Color("c0583a"))
		draw_line(b + Vector2(0, 0), b + Vector2(0, -110), Color("6b4a2f"), 6.0)
		draw_colored_polygon(PackedVector2Array([b + Vector2(8, -104), b + Vector2(8, -10), b + Vector2(64, -10)]), Color("fff3d6"))
	# نخيل على الرمل
	for i in 7:
		var base := Vector2(_side_x(rng), rng.randf_range(band_h * 0.72, band_h - 60))
		_palm(base, rng.randf_range(0.8, 1.3), rng)
	# أصداف
	for i in 18:
		var p := Vector2(rng.randf_range(30, 1050), rng.randf_range(band_h * 0.68, band_h))
		draw_circle(p, rng.randf_range(7, 13), Color("ffb8a1", 0.85))
		draw_arc(p, 11, PI, TAU, 8, Color("e8856c"), 3.0)


func _palm(base: Vector2, s: float, rng: RandomNumberGenerator) -> void:
	var lean := rng.randf_range(-40, 40) * s
	var top := base + Vector2(lean, -230 * s)
	var mid := base + Vector2(lean * 0.2, -120 * s)
	draw_polyline(PackedVector2Array([base, mid, top]), Color("8a5a35"), 20.0 * s, true)
	for k in 6:
		var a := -PI / 2.0 + (k - 2.5) * 0.55
		var tip := top + Vector2(cos(a), sin(a) * 0.5 + 0.25) * 130 * s
		var ctrl := top + Vector2(cos(a), sin(a)) * 70 * s + Vector2(0, -26 * s)
		draw_colored_polygon(PackedVector2Array([top, ctrl + Vector2(0, -16 * s), tip, ctrl + Vector2(0, 14 * s)]), Color("2f9e6a"))


# ---------------------------------------------------------------- الغابة

func _forest(rng: RandomNumberGenerator) -> void:
	for i in 22:
		var base := Vector2(_side_x(rng), rng.randf_range(160, band_h - 40))
		_pine(base, rng.randf_range(0.7, 1.4), rng.randf() < 0.5)
	for i in 14:
		var p := Vector2(rng.randf_range(60, 1020), rng.randf_range(200, band_h - 60))
		for k in 3:
			draw_circle(p + Vector2(k * 26 - 26, -abs(k - 1) * 10), rng.randf_range(24, 34), Color("3d8b57", 0.8))
	for i in 9:
		var p := Vector2(_side_x(rng), rng.randf_range(300, band_h - 50))
		draw_rect(Rect2(p + Vector2(-7, 0), Vector2(14, 34)), Color("f3e5c8"))
		draw_arc(p + Vector2(0, 2), 34, PI, TAU, 14, Color("e24a4a"), 30.0, true)
		draw_circle(p + Vector2(-12, -16), 5, Color.WHITE)
		draw_circle(p + Vector2(12, -20), 6, Color.WHITE)
	for i in 36:
		var p := Vector2(rng.randf_range(20, 1060), rng.randf_range(80, band_h - 80))
		draw_circle(p, rng.randf_range(4, 8), Color(1, 0.92, 0.45, 0.55))


func _pine(base: Vector2, s: float, dark: bool) -> void:
	var g := Color("2c7a4b") if dark else Color("3f9a5f")
	draw_rect(Rect2(base + Vector2(-9, -30) * s, Vector2(18, 40) * s), Color("6b4a2f"))
	for k in 3:
		var w := (96.0 - k * 22.0) * s
		var y := base.y - (30 + k * 58) * s
		draw_colored_polygon(PackedVector2Array([Vector2(base.x - w, y), Vector2(base.x + w, y), Vector2(base.x, y - 92 * s)]), g.lightened(0.06 * k))


# ---------------------------------------------------------------- المدينة

func _city(rng: RandomNumberGenerator) -> void:
	for i in 70:
		draw_circle(Vector2(rng.randf_range(10, 1070), rng.randf_range(10, band_h * 0.45)), rng.randf_range(2, 4.5), Color(1, 1, 1, rng.randf_range(0.3, 0.9)))
	draw_circle(Vector2(230, 240), 90, Color(1, 0.95, 0.8, 0.18))
	draw_circle(Vector2(230, 240), 62, Color("fff0c9"))
	draw_circle(Vector2(208, 222), 11, Color("e8d9b0"))
	draw_circle(Vector2(250, 262), 8, Color("e8d9b0"))
	# مبانٍ على الجانبين
	for side in 2:
		var y := band_h
		var x := 0.0 if side == 0 else 1080.0
		while y > 360.0:
			var bw := rng.randf_range(110, 190)
			var bh := rng.randf_range(160, 420)
			var bx := x if side == 0 else x - bw
			var rect := Rect2(bx, y - bh, bw, bh)
			draw_rect(rect, Color("1f1a4d", 0.92) if rng.randf() < 0.6 else Color("2c2468", 0.92))
			var wy := rect.position.y + 24.0
			while wy < y - 30.0:
				var wx := rect.position.x + 16.0
				while wx < rect.end.x - 24.0:
					if rng.randf() < 0.55:
						draw_rect(Rect2(wx, wy, 16, 20), Color("ffd166", 0.9))
					wx += 34.0
				wy += 44.0
			y -= bh + rng.randf_range(10, 120)
