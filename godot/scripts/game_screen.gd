class_name GameScreen
extends Control
## أساس كل شاشة. التطبيق (app.gd) يضع المرجع قبل الإضافة ثم يستدعي setup.

var app: Node


func setup(_args: Dictionary) -> void:
	pass


## زر الرجوع في النظام (أندرويد). الشاشات تتجاوزه.
func on_back() -> void:
	pass
