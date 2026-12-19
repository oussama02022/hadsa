#!/usr/bin/env python3
"""فاحص ملفات المراحل (LEVEL_SCHEMA v1). بلا اعتماديات خارجية.

الاستخدام:  python3 tools/validate_levels/validate_levels.py [مجلد_assets]
يرجع 0 إذا كل شيء سليم، و1 إذا وُجدت أخطاء.
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

TYPES = {"touch", "drag", "doubt"}
DIFFICULTIES = {"easy", "medium", "hard"}
LANGS = ("ar", "en")
TEXT_FIELDS = ("title", "instruction", "aha")
COMMON_REQUIRED = (
    "schemaVersion", "id", "packId", "order", "type", "difficulty", "asset",
    "imageAspectRatio", "languageDependent", "text", "reward", "contentVersion",
)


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


def validate_level(data: dict, assets_root: Path) -> list[str]:
    errs: list[str] = []
    if not isinstance(data, dict):
        return ["الملف ليس كائن JSON"]

    for k in COMMON_REQUIRED:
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
    ar = data["imageAspectRatio"]
    if not (isinstance(ar, (int, float)) and not isinstance(ar, bool) and ar > 0):
        errs.append("imageAspectRatio: رقم موجب")
    coins = data["reward"].get("coins") if isinstance(data["reward"], dict) else None
    if not (isinstance(coins, int) and not isinstance(coins, bool) and coins >= 0):
        errs.append("reward.coins: عدد صحيح >= 0")
    if not isinstance(data["contentVersion"], int) or data["contentVersion"] < 1:
        errs.append("contentVersion: عدد صحيح >= 1")

    asset = data["asset"]
    if not isinstance(asset, str) or not asset.strip():
        errs.append("asset: نص فارغ")
    elif not (assets_root / asset).is_file():
        errs.append(f"الصورة غير موجودة: {asset}")

    text = data["text"]
    if not isinstance(text, dict):
        errs.append("text: يجب أن يكون كائناً")
    else:
        for lang in LANGS:
            t = text.get(lang)
            if not isinstance(t, dict):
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

    t = data["type"]
    if t in TYPES and t not in data:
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

    return errs


def validate_assets(assets_root: Path) -> dict[str, list[str]]:
    """يرجع {مسار_الملف: [أخطاء]} لكل ملفات المراحل، مع فحص التكرار بين الملفات."""
    report: dict[str, list[str]] = {}
    seen_ids: dict[str, str] = {}
    seen_orders: dict[tuple, str] = {}
    files = sorted((assets_root / "levels").rglob("*.json"))
    if not files:
        report["(levels)"] = ["لا توجد ملفات مراحل"]
    for f in files:
        rel = str(f.relative_to(assets_root))
        try:
            data = json.loads(f.read_text(encoding="utf-8"))
        except (json.JSONDecodeError, UnicodeDecodeError) as ex:
            report[rel] = [f"JSON غير صالح: {ex}"]
            continue
        errs = validate_level(data, assets_root)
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
    return report


def main(argv: list[str]) -> int:
    root = Path(argv[1]) if len(argv) > 1 else Path("app/src/main/assets")
    report = validate_assets(root)
    bad = 0
    for rel, errs in report.items():
        if errs:
            bad += 1
            print(f"FAIL {rel}")
            for e in errs:
                print(f"   - {e}")
        else:
            print(f"PASS {rel}")
    print(f"\n{len(report) - bad} سليم، {bad} فيه أخطاء")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
