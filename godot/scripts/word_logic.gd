class_name WordLogic
extends RefCounted
## منطق شبكة الكلمات: نقي بلا واجهة فيُختبر في وضع headless.
## الفهرس = صف * أعمدة + عمود. الصف 0 في الأعلى والعمود 0 في أقصى اليمين (عربي).

static func adjacent(a: int, b: int, cols: int) -> bool:
	if a == b:
		return false
	var ra := a / cols
	var ca := a % cols
	var rb := b / cols
	var cb := b % cols
	return absi(ra - rb) <= 1 and absi(ca - cb) <= 1


## يمكن مدّ المسار إلى [idx]؟ (جار للأخير وغير مستعمل).
static func can_extend(path: Array, idx: int, cols: int) -> bool:
	if path.is_empty():
		return true
	if idx in path:
		return false
	return adjacent(path[path.size() - 1], idx, cols)


## نتيجة لمس خلية أثناء السحب: "add" أو "back" (الرجوع خطوة) أو "none".
static func step(path: Array, idx: int, cols: int) -> String:
	if path.size() >= 2 and path[path.size() - 2] == idx:
		return "back"
	if can_extend(path, idx, cols):
		return "add"
	return "none"


static func word_from_path(letters: Array, path: Array) -> String:
	var s := ""
	for i in path:
		s += str(letters[i])
	return s


## هل توجد طريقة لكتابة [word] على الشبكة بمسار صالح؟ (للتحقق من تصميم المراحل)
static func findable(letters: Array, cols: int, word: String) -> bool:
	for start in letters.size():
		if _dfs(letters, cols, word, 0, start, []):
			return true
	return false


static func _dfs(letters: Array, cols: int, word: String, pos: int, idx: int, used: Array) -> bool:
	if str(letters[idx]) != word.substr(pos, 1):
		return false
	if pos == word.length() - 1:
		return true
	var next_used := used.duplicate()
	next_used.append(idx)
	for n in letters.size():
		if n in next_used or not adjacent(idx, n, cols):
			continue
		if _dfs(letters, cols, word, pos + 1, n, next_used):
			return true
	return false


## أول مسار صالح لكتابة [word]، أو مصفوفة فارغة. يُستعمل في التلميح.
static func find_path(letters: Array, cols: int, word: String) -> Array:
	for start in letters.size():
		var r := _path_dfs(letters, cols, word, 0, start, [])
		if not r.is_empty():
			return r
	return []


static func _path_dfs(letters: Array, cols: int, word: String, pos: int, idx: int, used: Array) -> Array:
	if str(letters[idx]) != word.substr(pos, 1):
		return []
	var next_used := used.duplicate()
	next_used.append(idx)
	if pos == word.length() - 1:
		return next_used
	for n in letters.size():
		if n in next_used or not adjacent(idx, n, cols):
			continue
		var r := _path_dfs(letters, cols, word, pos + 1, n, next_used)
		if not r.is_empty():
			return r
	return []


## يخلط الحروف بحيث تبقى كل الكلمات في [required] قابلة للكتابة. فارغ إن فشل.
static func shuffle_keeping(letters: Array, cols: int, required: Array, rng: RandomNumberGenerator) -> Array:
	for _attempt in 400:
		var cand := letters.duplicate()
		# خلط فيشر-ييتس بمولّد قابل للتحكم (لاختبار حتمي)
		for i in range(cand.size() - 1, 0, -1):
			var j := rng.randi_range(0, i)
			var tmp = cand[i]
			cand[i] = cand[j]
			cand[j] = tmp
		if cand == letters:
			continue
		var ok := true
		for w in required:
			if not findable(cand, cols, w):
				ok = false
				break
		if ok:
			return cand
	return []
