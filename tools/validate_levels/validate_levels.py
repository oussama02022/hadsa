#!/usr/bin/env python3
"""فاحص ملفات المراحل (LEVEL_SCHEMA v1، الفاحص v1.1). بلا اعتماديات خارجية.

الاستخدام:  python3 tools/validate_levels/validate_levels.py [مجلد_assets]
يرجع 0 إذا كل شيء سليم، و1 إذا وُجدت أخطاء.
"""
from __future__ import annotations

import json
import re
import struct
import sys
from pathlib import Path

TYPES = {"touch", "drag", "doubt", "scene"}
BLOCK_TYPES = {"touch", "drag", "doubt", "scene"}
SCENES_FILE = "scenes.json"
DIFFICULTIES = {"easy", "medium", "hard"}
LANGS = ("ar", "en")
TEXT_FIELDS = ("title", "instruction", "aha")
# --- حدود الفاحص v1.1 (T-114) ---
MIN_TARGET_RADIUS = 0.055          # أصغر نصف قطر هدف مقبول (نسبة من عرض الصورة)
MAX_IMAGE_BYTES = 150 * 1024
MAX_NUDGE = 120                    # أقصى طول لنص تلميح الفخ
IMAGE_EXTENSIONS = {".webp", ".png", ".jpg", ".jpeg"}
ASPECT_TOLERANCE = 0.01            # 1%
MAX_LEN = {"instruction": 90, "hint": 120, "aha": 100}
LENGTH_RATIO_WARN = 2.5
ID_RE = re.compile(r"^p\d{2}_l\d{3}$")
SCENE_ID_RE = re.compile(r"^p\d{2}_s\d{3}$")
SCENE_NAME_RE = re.compile(r"^[a-z][a-z0-9_]{1,40}$")
PACK_RE = re.compile(r"^p\d{2}$")
COMMON_REQUIRED = (
    "schemaVersion", "id", "packId", "order", "type", "difficulty", "asset",
    "imageAspectRatio", "languageDependent", "text", "reward", "contentVersion",
)
# مرحلة المشهد بلا صورة (ADR-019): تُعفى من asset وimageAspectRatio ويكفي النص العربي.
SCENE_REQUIRED = tuple(k for k in COMMON_REQUIRED if k not in ("asset", "imageAspectRatio"))


def load_scene_ids(assets_root: Path):
    """معرّفات المشاهد المعتمدة من assets/scenes.json، أو None إن لم يوجد/تلف."""
    try:
        d = json.loads((assets_root / SCENES_FILE).read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError, UnicodeDecodeError):
        return None
    ids = d.get("scenes") if isinstance(d, dict) else None
    if isinstance(ids, list) and all(isinstance(i, str) for i in ids):
        return set(ids)
    return None


def validate_scenes_file(assets_root: Path) -> list[str]:
    """أخطاء assets/scenes.json: صيغة صحيحة، معرّفات صالحة وبلا تكرار."""
    path = assets_root / SCENES_FILE
    if not path.exists():
        return [f"غير موجود: {SCENES_FILE}"]
    try:
        d = json.loads(path.read_text(encoding="utf-8"))
    except (json.JSONDecodeError, UnicodeDecodeError) as ex:
        return [f"JSON غير صالح: {ex}"]
    if not isinstance(d, dict) or d.get("scenesVersion") != 1:
        return ["scenesVersion يجب أن يكون 1"]
    ids = d.get("scenes")
    if not isinstance(ids, list):
        return ["scenes يجب أن تكون قائمة"]
    errs = [f"scenes: معرّف غير صالح {i!r} (a-z وأرقام و_)" for i in ids
            if not (isinstance(i, str) and SCENE_NAME_RE.match(i))]
    if len(set(map(str, ids))) != len(ids):
        errs.append("scenes: معرّفات مكررة")
    return errs


def _in01(v) -> bool:
    return isinstance(v, (int, float)) and not isinstance(v, bool) and 0 <= v <= 1


def _check_circle(obj, where, errs, require_radius=True):
    if not isinstance(obj, dict):
        errs.append(f"{where}: يجب أن يكون كائناً")
        return
    for k in ("x", "y"):
        if not _in01(obj.get(k)):
            errs.append(f"{where}.{k}: يجب أن يكون رقماً بين 0 و1")
    if require_radius:
        r = obj.get("radius")
        if not (_in01(r) and r > 0):
            errs.append(f"{where}.radius: يجب أن يكون رقماً موجباً بين 0 و1")


def _distance(ax, ay, bx, by, aspect) -> float:
    """نفس مقياس TouchLogic.distance في التطبيق: المسافة بوحدة عرض الصورة."""
    return (((ax - bx) ** 2) + (((ay - by) / aspect) ** 2)) ** 0.5


def _circle_ok(c) -> bool:
    return (isinstance(c, dict) and _in01(c.get("x")) and _in01(c.get("y"))
            and _in01(c.get("radius")) and c["radius"] > 0)


def _check_inside_image(c, where, aspect, errs):
    """الدائرة كلها داخل الصورة: x±r ضمن [0,1] وy±r·aspect ضمن [0,1]."""
    if not _circle_ok(c):
        return
    r = c["radius"]
    if c["x"] - r < 0 or c["x"] + r > 1:
        errs.append(f"{where}: الدائرة تخرج من الصورة أفقياً (x±radius خارج 0..1)")
    ry = r * aspect
    if c["y"] - ry < 0 or c["y"] + ry > 1:
        errs.append(f"{where}: الدائرة تخرج من الصورة عمودياً (y±radius·aspect خارج 0..1)")


def _check_target_size(c, where, errs):
    if _circle_ok(c) and c["radius"] < MIN_TARGET_RADIUS:
        errs.append(f"{where}.radius: {c['radius']} أصغر من الحد الأدنى {MIN_TARGET_RADIUS}")


def read_image_size(path: Path):
    """يقرأ (عرض، ارتفاع) من رأس PNG/WebP/JPEG بلا مكتبات. يرجع None إن لم يُتعرَّف على الصيغة."""
    try:
        head = path.read_bytes()
    except OSError:
        return None
    if head[:8] == b"\x89PNG\r\n\x1a\n" and len(head) >= 24:
        return struct.unpack(">II", head[16:24])
    if head[:4] == b"RIFF" and head[8:12] == b"WEBP" and len(head) >= 30:
        kind = head[12:16]
        if kind == b"VP8 ":
            return struct.unpack("<HH", head[26:30])[0] & 0x3FFF, struct.unpack("<HH", head[26:30])[1] & 0x3FFF
        if kind == b"VP8L":
            bits = struct.unpack("<I", head[21:25])[0]
            return (bits & 0x3FFF) + 1, ((bits >> 14) & 0x3FFF) + 1
        if kind == b"VP8X":
            w = int.from_bytes(head[24:27], "little") + 1
            h = int.from_bytes(head[27:30], "little") + 1
            return w, h
        return None
    if head[:2] == b"\xff\xd8":
        i = 2
        while i + 9 < len(head):
            if head[i] != 0xFF:
                i += 1
                continue
            marker = head[i + 1]
            if marker in (0xD8, 0x01) or 0xD0 <= marker <= 0xD7:
                i += 2
                continue
            if 0xC0 <= marker <= 0xCF and marker not in (0xC4, 0xC8, 0xCC):
                h, w = struct.unpack(">HH", head[i + 5:i + 9])
                return w, h
            i += 2 + struct.unpack(">H", head[i + 2:i + 4])[0]
    return None


def _check_image_file(data, assets_root: Path, errs):
    asset = data.get("asset")
    if not isinstance(asset, str) or not asset.strip():
        return
    f = assets_root / asset
    if not f.is_file():
        return
    if f.suffix.lower() not in IMAGE_EXTENSIONS:
        errs.append(f"asset: صيغة الصورة {f.suffix!r} غير مدعومة (webp/png/jpg فقط)")
        return
    size = f.stat().st_size
    if size > MAX_IMAGE_BYTES:
        errs.append(f"asset: حجم الصورة {size // 1024}KB يتجاوز {MAX_IMAGE_BYTES // 1024}KB")
    dims = read_image_size(f)
    if dims is None:
        errs.append(f"asset: تعذّر قراءة أبعاد الصورة (رأس الملف غير معروف أو تالف): {asset}")
        return
    declared = data.get("imageAspectRatio")
    if isinstance(declared, (int, float)) and not isinstance(declared, bool) and declared > 0 and dims[1] > 0:
        actual = dims[0] / dims[1]
        if abs(actual - declared) / declared > ASPECT_TOLERANCE:
            errs.append(
                f"imageAspectRatio: المعلن {declared} لا يطابق الأبعاد الفعلية "
                f"{dims[0]}×{dims[1]} (= {actual:.4f}) بتسامح 1%"
            )


def _check_ids(data, filename, errs):
    lid, pack = data.get("id"), data.get("packId")
    scene = data.get("type") == "scene"
    id_re = SCENE_ID_RE if scene else ID_RE
    if isinstance(pack, str) and not PACK_RE.match(pack):
        errs.append(f"packId: {pack!r} لا يطابق النمط p## (مثل p01)")
    if isinstance(lid, str):
        if not id_re.match(lid):
            errs.append(f"id: {lid!r} لا يطابق النمط " + ("p##_s### (مثل p02_s001)" if scene else "p##_l### (مثل p01_l001)"))
        elif isinstance(pack, str) and not lid.startswith(pack + "_"):
            errs.append(f"id: {lid!r} لا يبدأ بـ packId ({pack!r})")
        elif filename is not None and Path(filename).stem != lid.split("_", 1)[1]:
            errs.append(f"id: {lid!r} لا يطابق اسم الملف {Path(filename).name!r} (المتوقع {lid.split('_', 1)[1]}.json)")


def _check_text_lengths(text, errs):
    for lang in LANGS:
        t = text.get(lang)
        if not isinstance(t, dict):
            continue
        if isinstance(t.get("instruction"), str) and len(t["instruction"]) > MAX_LEN["instruction"]:
            errs.append(f"text.{lang}.instruction: {len(t['instruction'])} حرفاً (الحد {MAX_LEN['instruction']})")
        if isinstance(t.get("aha"), str) and len(t["aha"]) > MAX_LEN["aha"]:
            errs.append(f"text.{lang}.aha: {len(t['aha'])} حرفاً (الحد {MAX_LEN['aha']})")
        for i, h in enumerate(t.get("hints") or []):
            if isinstance(h, str) and len(h) > MAX_LEN["hint"]:
                errs.append(f"text.{lang}.hints[{i}]: {len(h)} حرفاً (الحد {MAX_LEN['hint']})")


def _words(s: str) -> set[str]:
    out = set()
    for w in re.findall(r"[\w\u0600-\u06FF]+", s.lower()):
        if w.startswith("ال") and len(w) > 4:
            w = w[2:]
        if len(w) >= 3:
            out.add(w)
    return out


def level_warnings(data: dict) -> list[str]:
    """تحذيرات لا تُفشل الفحص: التلميح الأول يكشف الحل، وتباعد طول النصين."""
    warns: list[str] = []
    text = data.get("text") if isinstance(data, dict) else None
    if not isinstance(text, dict):
        return warns
    for lang in LANGS:
        t = text.get(lang)
        if not isinstance(t, dict):
            continue
        hints, aha = t.get("hints"), t.get("aha")
        if isinstance(hints, list) and hints and isinstance(hints[0], str) and isinstance(aha, str):
            solution = _words(aha)
            if solution and solution <= _words(hints[0]):
                warns.append(f"text.{lang}.hints[0]: يبدو أنه يكشف الحل (كل كلمات جملة «آه» موجودة فيه)")
    a, e = text.get("ar"), text.get("en")
    if isinstance(a, dict) and isinstance(e, dict):
        pairs = [(k, a.get(k), e.get(k)) for k in ("title", "instruction", "aha")]
        for i, (ha, he) in enumerate(zip(a.get("hints") or [], e.get("hints") or [])):
            pairs.append((f"hints[{i}]", ha, he))
        for name, x, y in pairs:
            if isinstance(x, str) and isinstance(y, str) and x.strip() and y.strip():
                longer, shorter = max(len(x), len(y)), min(len(x), len(y))
                if longer >= 20 and longer / shorter > LENGTH_RATIO_WARN:
                    warns.append(f"text.{name}: طول النصين ar/en متباعد ({len(x)} مقابل {len(y)})")
    return warns


def validate_level(data: dict, assets_root: Path, filename: str | None = None) -> list[str]:
    errs: list[str] = []
    if not isinstance(data, dict):
        return ["الملف ليس كائن JSON"]

    is_scene = data.get("type") == "scene"
    for k in (SCENE_REQUIRED if is_scene else COMMON_REQUIRED):
        if k not in data:
            errs.append(f"حقل مفقود: {k}")
    if errs:
        return errs

    if data["schemaVersion"] != 1:
        errs.append("schemaVersion يجب أن يكون 1")
    for k in ("id", "packId"):
        if not isinstance(data[k], str) or not data[k].strip():
            errs.append(f"{k}: نص فارغ")
    if not isinstance(data["order"], int) or isinstance(data["order"], bool) or data["order"] < 1:
        errs.append("order: عدد صحيح >= 1")
    if data["type"] not in TYPES:
        errs.append(f"type غير معروف: {data['type']!r}")
    if data["difficulty"] not in DIFFICULTIES:
        errs.append(f"difficulty غير معروف: {data['difficulty']!r}")
    if not isinstance(data["languageDependent"], bool):
        errs.append("languageDependent: يجب أن يكون true/false")
    ar = data.get("imageAspectRatio")
    if not is_scene and not (isinstance(ar, (int, float)) and not isinstance(ar, bool) and ar > 0):
        errs.append("imageAspectRatio: رقم موجب")
    if is_scene and "imageAspectRatio" in data and not (
            isinstance(ar, (int, float)) and not isinstance(ar, bool) and ar > 0):
        errs.append("imageAspectRatio: رقم موجب")
    coins = data["reward"].get("coins") if isinstance(data["reward"], dict) else None
    if not (isinstance(coins, int) and not isinstance(coins, bool) and coins >= 0):
        errs.append("reward.coins: عدد صحيح >= 0")
    if not isinstance(data["contentVersion"], int) or data["contentVersion"] < 1:
        errs.append("contentVersion: عدد صحيح >= 1")

    _check_ids(data, filename, errs)

    asset = data.get("asset")
    if is_scene:
        if asset not in (None, ""):
            errs.append("asset: مرحلة المشهد لا تستعمل صورة")
    elif not isinstance(asset, str) or not asset.strip():
        errs.append("asset: نص فارغ")
    elif not (assets_root / asset).is_file():
        errs.append(f"الصورة غير موجودة: {asset}")
    else:
        _check_image_file(data, assets_root, errs)

    text = data["text"]
    if not isinstance(text, dict):
        errs.append("text: يجب أن يكون كائناً")
    else:
        for lang in LANGS:
            t = text.get(lang)
            if not isinstance(t, dict):
                if not (is_scene and lang == "en"):  # المشاهد: العربية فقط مطلوبة (D4)
                    errs.append(f"text.{lang} مفقود")
                continue
            for f in TEXT_FIELDS:
                if not isinstance(t.get(f), str) or not t[f].strip():
                    errs.append(f"text.{lang}.{f}: فارغ أو مفقود")
            hints = t.get("hints")
            if not (isinstance(hints, list) and 1 <= len(hints) <= 3
                    and all(isinstance(h, str) and h.strip() for h in hints)):
                errs.append(f"text.{lang}.hints: من 1 إلى 3 تلميحات غير فارغة")
        a, e = text.get("ar"), text.get("en")
        if isinstance(a, dict) and isinstance(e, dict):
            if len(a.get("hints") or []) != len(e.get("hints") or []):
                errs.append("عدد التلميحات يجب أن يتساوى بين ar وen")
        _check_text_lengths(text, errs)

    aspect = ar if isinstance(ar, (int, float)) and not isinstance(ar, bool) and ar > 0 else None

    t = data["type"]
    if t in BLOCK_TYPES and t not in data:
        errs.append(f"الكتلة '{t}' مفقودة")
        return errs

    if t == "touch":
        b = data["touch"]
        tg = b.get("target") if isinstance(b, dict) else None
        _check_circle(tg, "touch.target", errs)
        w = b.get("warmRadii") if isinstance(b, dict) else None
        if not isinstance(w, dict) or not all(_in01(w.get(k)) for k in ("near", "close")):
            errs.append("touch.warmRadii: يلزم near وclose بين 0 و1")
        elif isinstance(tg, dict) and _in01(tg.get("radius")):
            if not (w["near"] > w["close"] >= tg["radius"]):
                errs.append("يجب أن يكون near > close >= target.radius")
        _check_target_size(tg, "touch.target", errs)
        if aspect:
            _check_inside_image(tg, "touch.target", aspect, errs)

    elif t == "drag":
        b = data["drag"]
        items = b.get("items") if isinstance(b, dict) else None
        slots = b.get("slots") if isinstance(b, dict) else None
        if not (isinstance(items, list) and items):
            errs.append("drag.items: قائمة غير فارغة")
            items = []
        if not (isinstance(slots, list) and slots):
            errs.append("drag.slots: قائمة غير فارغة")
            slots = []
        w = b.get("warmRadii") if isinstance(b, dict) else None
        if w is not None and (not isinstance(w, dict) or not all(_in01(w.get(k)) for k in ("near", "close"))
                              or not w["near"] > w["close"]):
            errs.append("drag.warmRadii: يلزم near وclose بين 0 و1 وnear > close")
        _check_item_labels(data, items, errs)
        item_ids = []
        for i, it in enumerate(items):
            _check_circle(it and {"x": it.get("startX"), "y": it.get("startY")},
                          f"drag.items[{i}](start)", errs, require_radius=False)
            item_ids.append(it.get("id"))
        if len(set(item_ids)) != len(item_ids) or any(not x for x in item_ids):
            errs.append("drag.items: معرّفات مكررة أو فارغة")
        slot_ids, accepts = [], []
        for i, s in enumerate(slots):
            _check_circle(s, f"drag.slots[{i}]", errs)
            slot_ids.append(s.get("id"))
            accepts.append(s.get("accepts"))
        if len(set(slot_ids)) != len(slot_ids) or any(not x for x in slot_ids):
            errs.append("drag.slots: معرّفات مكررة أو فارغة")
        for a_ in accepts:
            if a_ not in item_ids:
                errs.append(f"drag.slots.accepts يشير إلى عنصر غير موجود: {a_!r}")
        for iid in item_ids:
            if iid not in accepts:
                errs.append(f"العنصر {iid!r} ليس له خانة")
        for i, sl in enumerate(slots):
            _check_target_size(sl, f"drag.slots[{i}]", errs)
            if aspect:
                _check_inside_image(sl, f"drag.slots[{i}]", aspect, errs)
        if aspect:
            for i in range(len(slots)):
                for j in range(i + 1, len(slots)):
                    a_, b_ = slots[i], slots[j]
                    if _circle_ok(a_) and _circle_ok(b_) and _distance(
                            a_["x"], a_["y"], b_["x"], b_["y"], aspect) < a_["radius"] + b_["radius"]:
                        errs.append(f"drag.slots[{i}] وdrag.slots[{j}] متداخلتان")

    elif t == "scene":
        b = data["scene"]
        sid = b.get("id") if isinstance(b, dict) else None
        if not (isinstance(sid, str) and SCENE_NAME_RE.match(sid)):
            errs.append("scene.id: معرّف مشهد غير صالح (a-z وأرقام و_)")
        else:
            known = load_scene_ids(assets_root)
            if known is None:
                errs.append(f"scene.id: تعذّرت قراءة {SCENES_FILE}")
            elif sid not in known:
                errs.append(f"scene.id: المشهد {sid!r} غير مدرج في {SCENES_FILE}")
        params = b.get("params") if isinstance(b, dict) else None
        if params is not None:
            if not isinstance(params, dict):
                errs.append("scene.params: يجب أن يكون كائناً")
            else:
                for k, val in params.items():
                    if not isinstance(val, (int, float, str, bool)):
                        errs.append(f"scene.params.{k}: يجب أن يكون رقماً أو نصاً أو true/false")

    elif t == "doubt":
        b = data["doubt"]
        _check_circle(b.get("answer") if isinstance(b, dict) else None, "doubt.answer", errs)
        decoys = b.get("decoys") if isinstance(b, dict) else None
        if not (isinstance(decoys, list) and decoys):
            errs.append("doubt.decoys: قائمة غير فارغة")
        else:
            for i, d in enumerate(decoys):
                _check_circle(d, f"doubt.decoys[{i}]", errs)
                if not isinstance(d.get("nudge"), str) or not d["nudge"].strip():
                    errs.append(f"doubt.decoys[{i}].nudge: فارغ")
                else:
                    for lang in ("ar", "en"):
                        nt = ((data.get("text") or {}).get(lang) or {}).get("nudges")
                        txt = nt.get(d["nudge"]) if isinstance(nt, dict) else None
                        if not isinstance(txt, str) or not txt.strip():
                            errs.append(f"text.{lang}.nudges[{d['nudge']!r}]: نص تلميح الفخ ناقص (T-218)")
                        elif len(txt) > MAX_NUDGE:
                            errs.append(f"text.{lang}.nudges[{d['nudge']!r}]: أطول من {MAX_NUDGE} حرفاً")
        ans = b.get("answer") if isinstance(b, dict) else None
        _check_target_size(ans, "doubt.answer", errs)
        if aspect:
            _check_inside_image(ans, "doubt.answer", aspect, errs)
            for i, d in enumerate(decoys if isinstance(decoys, list) else []):
                _check_inside_image(d, f"doubt.decoys[{i}]", aspect, errs)
                if _circle_ok(ans) and _circle_ok(d) and _distance(
                        ans["x"], ans["y"], d["x"], d["y"], aspect) < ans["radius"] + d["radius"]:
                    errs.append(f"doubt.decoys[{i}] يتداخل مع doubt.answer")

    return errs


MANIFEST_NAME = "manifest.json"


def _level_files(assets_root: Path) -> list[Path]:
    """ملفات المراحل (كل json تحت levels عدا الفهرس)."""
    return sorted(f for f in (assets_root / "levels").rglob("*.json") if f.name != MANIFEST_NAME)


MAX_ITEM_LABEL = 4  # أقصى طول لتسمية عنصر «اسحب» (T-217)


def _check_item_labels(data: dict, items: list, errs: list) -> None:
    """text.<lang>.itemLabels اختياري: إن وُجد في لغة وجب في الأخرى، ويغطي كل معرّفات العناصر بنص ≤ 4 حروف."""
    text = data.get("text") if isinstance(data.get("text"), dict) else {}
    present = {lang: isinstance(text.get(lang), dict) and "itemLabels" in text[lang] for lang in ("ar", "en")}
    if not any(present.values()):
        return
    if not all(present.values()):
        errs.append("text.itemLabels: موجود في لغة واحدة فقط (يلزم ar وen)")
    ids = {it.get("id") for it in items if isinstance(it, dict)}
    for lang in ("ar", "en"):
        if not present[lang]:
            continue
        labels = text[lang]["itemLabels"]
        if not isinstance(labels, dict):
            errs.append(f"text.{lang}.itemLabels: يجب أن يكون كائناً")
            continue
        if set(labels) != ids:
            errs.append(f"text.{lang}.itemLabels: المفاتيح يجب أن تطابق معرّفات العناصر {sorted(i for i in ids if i)}")
        for k, v in labels.items():
            if not isinstance(v, str) or not v.strip():
                errs.append(f"text.{lang}.itemLabels[{k!r}]: فارغ")
            elif len(v) > MAX_ITEM_LABEL:
                errs.append(f"text.{lang}.itemLabels[{k!r}]: أطول من {MAX_ITEM_LABEL} حروف")


def validate_manifest(assets_root: Path) -> list[str]:
    """أخطاء ملف الفهرس levels/manifest.json (T-120): كل مرحلة مذكورة موجودة، وكل ملف مذكور،
    بلا تكرار، وorder داخل كل حزمة يطابق ترتيب الفهرس (1..n)."""
    path = assets_root / "levels" / MANIFEST_NAME
    if not path.exists():
        return [f"الفهرس غير موجود: levels/{MANIFEST_NAME}"]
    try:
        m = json.loads(path.read_text(encoding="utf-8"))
    except (json.JSONDecodeError, UnicodeDecodeError) as ex:
        return [f"JSON غير صالح: {ex}"]
    errs: list[str] = []
    if not isinstance(m, dict) or m.get("manifestVersion") != 1:
        return ["manifestVersion يجب أن يكون 1"]
    chapters = m.get("chapters")
    if not isinstance(chapters, list):
        return ["chapters يجب أن تكون قائمة"]
    if not chapters:
        # لعبة بلا مراحل (قرار المالك 2026-12-28): مقبول ما دامت لا ملفات مراحل يتيمة.
        return [f"{f.name}: ملف مرحلة غير مذكور في الفهرس" for f in _level_files(assets_root)]
    chapter_ids: set = set()
    chapter_orders: set = set()
    listed: dict[str, str] = {}
    listed_files: set[Path] = set()
    per_pack: dict[str, int] = {}
    for i, ch in enumerate(chapters):
        where = f"chapters[{i}]"
        if not isinstance(ch, dict):
            errs.append(f"{where}: ليس كائناً")
            continue
        for key in ("id", "packId", "dir"):
            if not isinstance(ch.get(key), str) or not ch[key]:
                errs.append(f"{where}: الحقل {key} مفقود")
        if not isinstance(ch.get("order"), int) or isinstance(ch.get("order"), bool):
            errs.append(f"{where}: order يجب أن يكون عدداً صحيحاً")
        elif ch["order"] in chapter_orders:
            errs.append(f"{where}: order الفصل مكرر")
        else:
            chapter_orders.add(ch["order"])
        if ch.get("id") in chapter_ids:
            errs.append(f"{where}: معرّف الفصل مكرر")
        chapter_ids.add(ch.get("id"))
        title = ch.get("title")
        if not isinstance(title, dict) or not all(isinstance(title.get(k), str) and title[k].strip() for k in ("ar", "en")):
            errs.append(f"{where}: title يحتاج ar وen غير فارغين")
        ids = ch.get("levels")
        if not isinstance(ids, list) or not ids:
            errs.append(f"{where}: levels يجب أن تكون قائمة غير فارغة")
            continue
        if not isinstance(ch.get("dir"), str) or not isinstance(ch.get("packId"), str):
            continue
        for lid in ids:
            if not isinstance(lid, str) or "_" not in lid:
                errs.append(f"{where}: معرّف مرحلة غير صالح {lid!r}")
                continue
            if lid in listed:
                errs.append(f"{where}: المرحلة {lid} مكررة (أول ظهور في {listed[lid]})")
                continue
            listed[lid] = where
            f = assets_root / "levels" / ch["dir"] / (lid.split("_", 1)[1] + ".json")
            listed_files.add(f.resolve())
            if not f.exists():
                errs.append(f"{where}: ملف المرحلة {lid} غير موجود ({f.relative_to(assets_root)})")
                continue
            try:
                d = json.loads(f.read_text(encoding="utf-8"))
            except (json.JSONDecodeError, UnicodeDecodeError):
                continue  # يُبلَّغ عنه في فحص الملف نفسه
            if d.get("id") != lid:
                errs.append(f"{where}: {f.name} معرّفه {d.get('id')!r} لا {lid!r}")
            if d.get("packId") != ch["packId"]:
                errs.append(f"{where}: {lid} packId={d.get('packId')!r} لا {ch['packId']!r}")
            per_pack[ch["packId"]] = per_pack.get(ch["packId"], 0) + 1
            if d.get("order") != per_pack[ch["packId"]]:
                errs.append(
                    f"{where}: {lid} order={d.get('order')!r} لا يطابق موضعه في الفهرس ({per_pack[ch['packId']]})"
                )
    for f in _level_files(assets_root):
        if f.resolve() not in listed_files:
            errs.append(f"ملف مرحلة غير مذكور في الفهرس: {f.relative_to(assets_root)}")
    return errs


def validate_assets(assets_root: Path) -> dict[str, list[str]]:
    """يرجع {مسار_الملف: [أخطاء]} لكل ملفات المراحل، مع فحص التكرار بين الملفات."""
    report: dict[str, list[str]] = {}
    seen_ids: dict[str, str] = {}
    seen_orders: dict[tuple, str] = {}
    files = _level_files(assets_root)
    # لا خطأ إن لم توجد مراحل: اللعبة بلا مراحل مؤقتًا (قرار المالك 2026-12-28).
    for f in files:
        rel = str(f.relative_to(assets_root))
        try:
            data = json.loads(f.read_text(encoding="utf-8"))
        except (json.JSONDecodeError, UnicodeDecodeError) as ex:
            report[rel] = [f"JSON غير صالح: {ex}"]
            continue
        errs = validate_level(data, assets_root, filename=f.name)
        if isinstance(data, dict):
            lid = data.get("id")
            if isinstance(lid, str):
                if lid in seen_ids:
                    errs.append(f"المعرّف مكرر مع {seen_ids[lid]}")
                seen_ids.setdefault(lid, rel)
            key = (data.get("packId"), data.get("order"))
            if None not in key:
                if key in seen_orders:
                    errs.append(f"الترتيب مكرر داخل الحزمة مع {seen_orders[key]}")
                seen_orders.setdefault(key, rel)
        report[rel] = errs
    _check_sequential_orders(files, assets_root, report)
    return report


def _check_sequential_orders(files, assets_root: Path, report: dict[str, list[str]]) -> None:
    """order متسلسل بلا فجوات داخل كل حزمة (1..n)."""
    by_pack: dict[str, list[tuple[int, str]]] = {}
    for f in files:
        try:
            d = json.loads(f.read_text(encoding="utf-8"))
        except (json.JSONDecodeError, UnicodeDecodeError):
            continue
        if isinstance(d, dict) and isinstance(d.get("packId"), str) and isinstance(d.get("order"), int) \
                and not isinstance(d["order"], bool):
            by_pack.setdefault(d["packId"], []).append((d["order"], str(f.relative_to(assets_root))))
    for pack, items in by_pack.items():
        orders = sorted(o for o, _ in items)
        expected = list(range(1, len(orders) + 1))
        if len(set(orders)) == len(orders) and orders != expected:
            missing = sorted(set(range(1, max(orders) + 1)) - set(orders))
            first = sorted(items)[0][1]
            report.setdefault(first, []).append(
                f"order في الحزمة {pack!r} غير متسلسل (يجب أن يكون 1..{len(orders)}؛ الفجوات: {missing})"
            )


def collect_warnings(assets_root: Path) -> dict[str, list[str]]:
    """تحذيرات (لا تُفشل الفحص) لكل ملف مرحلة."""
    out: dict[str, list[str]] = {}
    for f in _level_files(assets_root):
        try:
            data = json.loads(f.read_text(encoding="utf-8"))
        except (json.JSONDecodeError, UnicodeDecodeError):
            continue
        w = level_warnings(data)
        if w:
            out[str(f.relative_to(assets_root))] = w
    return out


def main(argv: list[str]) -> int:
    root = Path(argv[1]) if len(argv) > 1 else Path("app/src/main/assets")
    report = validate_assets(root)
    report[f"levels/{MANIFEST_NAME}"] = validate_manifest(root)
    report[SCENES_FILE] = validate_scenes_file(root)
    bad = 0
    for rel, errs in report.items():
        if errs:
            bad += 1
            print(f"FAIL {rel}")
            for e in errs:
                print(f"   - {e}")
        else:
            print(f"PASS {rel}")
    warns = collect_warnings(root)
    for rel, ws in warns.items():
        print(f"WARN {rel}")
        for w in ws:
            print(f"   - {w}")
    print(f"\n{len(report) - bad} سليم، {bad} فيه أخطاء، {sum(len(w) for w in warns.values())} تحذير")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
