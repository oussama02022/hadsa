class_name BootLogger
extends Logger
## يجمع أخطاء المحرك والسكربتات ليعرضها App على الشاشة في النسخ التجريبية،
## فنعرف سبب أي شاشة فارغة على الهاتف من لقطة واحدة.

var lines: PackedStringArray = PackedStringArray()


func _log_error(function: String, file: String, line: int, code: String, rationale: String, _editor_notify: bool, _error_type: int, _script_backtraces: Array[ScriptBacktrace]) -> void:
	if lines.size() < 40:
		lines.append("%s:%d %s %s" % [file.get_file(), line, code.left(90), rationale.left(120)])


func _log_message(_message: String, _error: bool) -> void:
	pass
