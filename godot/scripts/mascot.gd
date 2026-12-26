class_name Mascot
extends Node2D
## الشخصية (دماغ بمصباح) مركّبة من طبقات كما في نسخة Android، بنسب من مربع بضلع SIZE.

const SIZE := 360.0

var _t := 0.0
var _body_root: Node2D
var _bulb_on: Sprite2D
var _eyes: Array[Sprite2D] = []
var _pupils: Array[Sprite2D] = []
var _excite := 0.0   # 0 هادئ .. 1 متحمس
var _tween: Tween
var _base := Vector2.ONE


func _ready() -> void:
	_base = scale
	_body_root = Node2D.new()
	add_child(_body_root)
	_spr("bulb_off", 0.5, 0.17, 0.22)
	_bulb_on = _spr("bulb_on", 0.5, 0.17, 0.22)
	_spr("brain_body", 0.5, 0.63, 0.78)
	for ex in [0.364, 0.636]:
		_eyes.append(_spr("eye_white_a", ex, 0.625, 0.165))
		_pupils.append(_spr("pupil", ex, 0.625, 0.075))
	_spr("glasses", 0.5, 0.625, 0.60)


func _spr(name: String, cx: float, cy: float, width_frac: float) -> Sprite2D:
	var s := Sprite2D.new()
	s.texture = load("res://assets/mascot/%s.webp" % name)
	s.position = Vector2((cx - 0.5) * SIZE, (cy - 0.5) * SIZE)
	var w := float(s.texture.get_width())
	s.scale = Vector2.ONE * (width_frac * SIZE / w)
	_body_root.add_child(s)
	return s


func _process(delta: float) -> void:
	_t += delta
	var bob := sin(_t * 2.0) * SIZE * (0.006 + 0.012 * _excite)
	_body_root.position.y = bob
	var glow := 0.55 + 0.45 * (0.5 + 0.5 * sin(_t * 3.0))
	_bulb_on.modulate.a = lerpf(0.25, 1.0, _excite) * glow
	for i in _pupils.size():
		var ex: float = [0.364, 0.636][i]
		_pupils[i].position = Vector2((ex - 0.5) * SIZE + sin(_t * 1.3) * SIZE * 0.014, (0.625 - 0.5) * SIZE - SIZE * 0.018)
		_eyes[i].scale = Vector2.ONE * (0.165 * SIZE / float(_eyes[i].texture.get_width())) * (1.0 + 0.12 * _excite)


## تفاعل لحظي: "happy" (فرح)، "oops" (كلمة غير موجودة: انحناء مرح)، "calm".
func react(kind: String) -> void:
	if _tween:
		_tween.kill()
	_tween = create_tween()
	match kind:
		"happy":
			_excite = 1.0
			_tween.tween_property(self, "scale", _base * Vector2(1.18, 0.88), 0.08)
			_tween.tween_property(self, "scale", _base * Vector2(0.92, 1.12), 0.12)
			_tween.tween_property(self, "scale", _base, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
			_tween.parallel().tween_property(self, "_excite", 0.3, 1.2)
		"oops":
			_tween.tween_property(self, "rotation_degrees", -9.0, 0.08)
			_tween.tween_property(self, "rotation_degrees", 8.0, 0.1)
			_tween.tween_property(self, "rotation_degrees", 0.0, 0.18).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		_:
			_tween.tween_property(self, "_excite", 0.0, 0.4)
