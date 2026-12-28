import copy
import json
import shutil
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).parent))
import validate_levels as v  # noqa: E402

# المراحل القديمة (pack01) صارت ثوابت اختبار فقط؛ المحتوى الحيّ في main/assets.
ASSETS = Path(__file__).resolve().parents[2] / "app/src/test/fixtures"
REAL = Path(__file__).resolve().parents[2] / "app/src/main/assets"


def load(n):
    return json.loads((ASSETS / f"levels/pack01/l{n:03d}.json").read_text(encoding="utf-8"))


def errs(d):
    return v.validate_level(d, ASSETS)


def test_real_levels_pass():
    report = v.validate_assets(ASSETS)
    assert report and all(not e for e in report.values()), report


@pytest.mark.parametrize("n", [1, 2, 3])
def test_each_sample_level_valid(n):
    assert errs(load(n)) == []


def test_missing_field():
    d = load(1); del d["difficulty"]
    assert any("difficulty" in e for e in errs(d))


def test_unknown_type():
    d = load(1); d["type"] = "swipe"
    assert any("type" in e for e in errs(d))


def test_missing_image():
    d = load(1); d["asset"] = "images/pack01/nope.webp"
    assert any("الصورة غير موجودة" in e for e in errs(d))


def test_coordinate_out_of_range():
    d = load(1); d["touch"]["target"]["x"] = 1.5
    assert any("touch.target.x" in e for e in errs(d))


def test_empty_arabic_text():
    d = load(1); d["text"]["ar"]["aha"] = "  "
    assert any("text.ar.aha" in e for e in errs(d))


def test_missing_english():
    d = load(1); del d["text"]["en"]
    assert any("text.en" in e for e in errs(d))


def test_hint_count_mismatch():
    d = load(1); d["text"]["en"]["hints"] = ["only one"]
    assert any("عدد التلميحات" in e for e in errs(d))


def test_too_many_hints():
    d = load(1); d["text"]["ar"]["hints"] = ["a", "b", "c", "d"]
    assert any("text.ar.hints" in e for e in errs(d))


def test_warm_radii_order():
    d = load(1); d["touch"]["warmRadii"] = {"near": 0.1, "close": 0.2}
    assert any("near > close" in e for e in errs(d))


def test_drag_slot_accepts_unknown_item():
    d = load(2); d["drag"]["slots"][0]["accepts"] = "ghost"
    assert any("ghost" in e for e in errs(d))


def test_drag_item_without_slot():
    d = load(2); d["drag"]["items"].append({"id": "key3", "startX": 0.5, "startY": 0.9})
    assert any("key3" in e for e in errs(d))


def test_doubt_missing_answer():
    d = load(3); del d["doubt"]["answer"]
    assert any("doubt.answer" in e for e in errs(d))


def test_doubt_empty_nudge():
    d = load(3); d["doubt"]["decoys"][0]["nudge"] = ""
    assert any("nudge" in e for e in errs(d))


def test_missing_type_block():
    d = load(3); del d["doubt"]
    assert any("الكتلة" in e for e in errs(d))


def test_duplicate_id_and_order_across_files(tmp_path):
    root = tmp_path / "assets"
    shutil.copytree(ASSETS, root)
    dup = load(1)
    (root / "levels/pack01/l099.json").write_text(json.dumps(dup, ensure_ascii=False), encoding="utf-8")
    report = v.validate_assets(root)
    msgs = " ".join(" ".join(e) for e in report.values())
    assert "المعرّف مكرر" in msgs and "الترتيب مكرر" in msgs


def test_invalid_json(tmp_path):
    root = tmp_path / "assets"
    (root / "levels").mkdir(parents=True)
    (root / "levels/bad.json").write_text("{not json", encoding="utf-8")
    report = v.validate_assets(root)
    assert any("JSON غير صالح" in e for errs_ in report.values() for e in errs_)


def test_no_levels_is_allowed(tmp_path):
    # قرار المالك 2026-12-28: اللعبة بلا مراحل مؤقتًا؛ ليس خطأً.
    (tmp_path / "levels").mkdir()
    assert not any(v.validate_assets(tmp_path).values())


# ---------------------------------------------------------------- الفاحص v1.1 (T-114)

import struct  # noqa: E402


def copy_assets(tmp_path):
    root = tmp_path / "assets"
    shutil.copytree(ASSETS, root)
    return root


# 1. الدائرة داخل الصورة
def test_circle_outside_image_horizontally():
    d = load(1); d["touch"]["target"].update(x=0.97, radius=0.07)
    assert any("تخرج من الصورة أفقياً" in e for e in errs(d))


def test_circle_outside_image_vertically_uses_aspect():
    d = load(4)  # imageAspectRatio 0.8: الارتفاع الفعلي للنصف قطر = r * 0.8
    d["touch"]["target"].update(y=0.04, radius=0.06)  # 0.04 - 0.048 < 0
    assert any("تخرج من الصورة عمودياً" in e for e in errs(d))


def test_circle_touching_edges_is_allowed():
    d = load(1); d["touch"]["target"].update(x=0.93, radius=0.07)  # x + r = 1.0
    assert not any("تخرج" in e for e in errs(d))


def test_doubt_decoy_outside_image():
    d = load(3); d["doubt"]["decoys"][0].update(x=0.99)
    assert any("doubt.decoys[0]" in e and "تخرج" in e for e in errs(d))


# 2. الحد الأدنى لنصف قطر الهدف
def test_target_radius_too_small():
    d = load(1); d["touch"]["target"]["radius"] = 0.05
    assert any("touch.target.radius" in e and "الحد الأدنى" in e for e in errs(d))


def test_target_radius_at_minimum_is_ok():
    d = load(1); d["touch"]["target"]["radius"] = v.MIN_TARGET_RADIUS
    assert not any("الحد الأدنى" in e for e in errs(d))


def test_drag_slot_radius_too_small():
    d = load(2); d["drag"]["slots"][0]["radius"] = 0.04
    assert any("drag.slots[0].radius" in e for e in errs(d))


def test_doubt_answer_radius_too_small():
    d = load(3); d["doubt"]["answer"]["radius"] = 0.03
    assert any("doubt.answer.radius" in e for e in errs(d))


# 3. التداخل
def test_doubt_decoy_overlaps_answer():
    d = load(3)
    d["doubt"]["decoys"][0].update(x=d["doubt"]["answer"]["x"], y=d["doubt"]["answer"]["y"])
    assert any("يتداخل مع doubt.answer" in e for e in errs(d))


def test_drag_slots_overlap():
    d = load(2)
    s0 = d["drag"]["slots"][0]
    d["drag"]["slots"][1].update(x=s0["x"], y=s0["y"])
    assert any("متداخلتان" in e for e in errs(d))


# 4. ملف الصورة
def test_read_image_size_real_webp():
    assert v.read_image_size(ASSETS / "images/pack01/l004.webp") == (800, 1000)
    assert v.read_image_size(ASSETS / "images/pack01/l001.webp") == (1080, 1080)


def test_read_image_size_png_and_jpeg(tmp_path):
    png = tmp_path / "a.png"
    png.write_bytes(b"\x89PNG\r\n\x1a\n" + struct.pack(">I", 13) + b"IHDR" + struct.pack(">II", 640, 480) + b"\0" * 20)
    assert v.read_image_size(png) == (640, 480)
    jpg = tmp_path / "a.jpg"
    jpg.write_bytes(b"\xff\xd8\xff\xc0" + struct.pack(">HBHH", 17, 8, 300, 400) + b"\0" * 20)
    assert v.read_image_size(jpg) == (400, 300)
    bad = tmp_path / "a.bin"
    bad.write_bytes(b"not an image at all, just text")
    assert v.read_image_size(bad) is None


def test_aspect_ratio_mismatch(tmp_path):
    d = load(1); d["imageAspectRatio"] = 1.5
    assert any("لا يطابق الأبعاد الفعلية" in e for e in errs(d))


def test_aspect_ratio_within_tolerance():
    d = load(1); d["imageAspectRatio"] = 1.005
    assert not any("imageAspectRatio" in e for e in errs(d))


def test_image_too_large(tmp_path):
    root = copy_assets(tmp_path)
    img = root / "images/pack01/l001.webp"
    img.write_bytes(img.read_bytes() + b"\0" * (v.MAX_IMAGE_BYTES + 1))
    e = v.validate_level(load(1), root)
    assert any("يتجاوز" in x and "KB" in x for x in e)


def test_unsupported_image_format(tmp_path):
    root = copy_assets(tmp_path)
    shutil.copy(root / "images/pack01/l001.webp", root / "images/pack01/l001.gif")
    d = load(1); d["asset"] = "images/pack01/l001.gif"
    assert any("غير مدعومة" in e for e in v.validate_level(d, root))


def test_unreadable_image_header(tmp_path):
    root = copy_assets(tmp_path)
    (root / "images/pack01/l001.webp").write_bytes(b"x" * 100)
    assert any("تعذّر قراءة أبعاد" in e for e in v.validate_level(load(1), root))


# 5. نمط المعرّف
def test_bad_id_pattern():
    d = load(1); d["id"] = "level-1"
    assert any("id:" in e and "النمط" in e for e in errs(d))


def test_bad_pack_pattern():
    d = load(1); d["packId"] = "pack1"
    assert any("packId" in e for e in errs(d))


def test_id_must_start_with_pack_id():
    d = load(1); d["packId"] = "p02"
    assert any("لا يبدأ بـ packId" in e for e in errs(d))


def test_id_must_match_filename():
    d = load(1)
    assert v.validate_level(d, ASSETS, filename="l001.json") == []
    assert any("اسم الملف" in e for e in v.validate_level(d, ASSETS, filename="l002.json"))


# 6. order متسلسل
def test_order_gap_detected(tmp_path):
    root = copy_assets(tmp_path)
    (root / "levels/pack01/l005.json").unlink()
    msgs = " ".join(" ".join(e) for e in v.validate_assets(root).values())
    assert "غير متسلسل" in msgs and "5" in msgs


def test_real_orders_are_sequential():
    assert not any("غير متسلسل" in " ".join(e) for e in v.validate_assets(ASSETS).values())


# 8. حدود الطول
def test_instruction_too_long():
    d = load(1); d["text"]["ar"]["instruction"] = "ا" * (v.MAX_LEN["instruction"] + 1)
    assert any("text.ar.instruction" in e for e in errs(d))


def test_hint_too_long():
    d = load(1); d["text"]["en"]["hints"][0] = "a" * (v.MAX_LEN["hint"] + 1)
    assert any("text.en.hints[0]" in e for e in errs(d))


def test_aha_too_long():
    d = load(1); d["text"]["en"]["aha"] = "a" * (v.MAX_LEN["aha"] + 1)
    assert any("text.en.aha" in e for e in errs(d))


def test_lengths_at_limit_are_ok():
    d = load(1)
    d["text"]["en"]["instruction"] = "a" * v.MAX_LEN["instruction"]
    d["text"]["en"]["hints"][0] = "a" * v.MAX_LEN["hint"]
    d["text"]["en"]["aha"] = "a" * v.MAX_LEN["aha"]
    assert not any("حرفاً" in e for e in errs(d))


# 7 و9. التحذيرات (لا تُفشل الفحص)
def test_real_levels_have_no_warnings():
    assert v.collect_warnings(ASSETS) == {}


def test_first_hint_giving_away_solution_warns():
    d = load(1)
    d["text"]["en"]["hints"][0] = d["text"]["en"]["aha"]
    w = v.level_warnings(d)
    assert any("text.en.hints[0]" in x and "يكشف الحل" in x for x in w)
    assert errs(d) == []  # تحذير لا خطأ


def test_length_mismatch_between_languages_warns():
    d = load(1)
    d["text"]["ar"]["instruction"] = "ا" * 60
    d["text"]["en"]["instruction"] = "a" * 10
    assert any("text.instruction" in x and "متباعد" in x for x in v.level_warnings(d))


def test_short_texts_do_not_trigger_length_warning():
    d = load(1)
    d["text"]["ar"]["title"] = "ا"
    d["text"]["en"]["title"] = "a" * 15
    assert not any("text.title" in x for x in v.level_warnings(d))


# T-120: ملف الفهرس
def _manifest(root):
    return json.loads((root / "levels/manifest.json").read_text(encoding="utf-8"))


def _save_manifest(root, m):
    (root / "levels/manifest.json").write_text(json.dumps(m, ensure_ascii=False), encoding="utf-8")


def test_real_manifest_valid():
    assert v.validate_manifest(ASSETS) == []


def test_manifest_is_not_validated_as_a_level(tmp_path):
    root = copy_assets(tmp_path)
    assert "levels/manifest.json" not in v.validate_assets(root)


def test_manifest_missing(tmp_path):
    root = copy_assets(tmp_path)
    (root / "levels/manifest.json").unlink()
    assert any("غير موجود" in e for e in v.validate_manifest(root))


def test_manifest_lists_missing_level_file(tmp_path):
    root = copy_assets(tmp_path)
    m = _manifest(root)
    m["chapters"][0]["levels"].append("p01_l999")
    _save_manifest(root, m)
    assert any("p01_l999" in e and "غير موجود" in e for e in v.validate_manifest(root))


def test_manifest_unlisted_level_file(tmp_path):
    root = copy_assets(tmp_path)
    m = _manifest(root)
    m["chapters"][0]["levels"].remove("p01_l010")
    _save_manifest(root, m)
    assert any("غير مذكور" in e and "l010" in e for e in v.validate_manifest(root))


def test_manifest_duplicate_level(tmp_path):
    root = copy_assets(tmp_path)
    m = _manifest(root)
    m["chapters"][0]["levels"].append("p01_l001")
    _save_manifest(root, m)
    assert any("مكررة" in e for e in v.validate_manifest(root))


def test_manifest_order_mismatch(tmp_path):
    root = copy_assets(tmp_path)
    m = _manifest(root)
    lv = m["chapters"][0]["levels"]
    lv[0], lv[1] = lv[1], lv[0]
    _save_manifest(root, m)
    assert any("order" in e for e in v.validate_manifest(root))


def test_manifest_bad_version_and_title(tmp_path):
    root = copy_assets(tmp_path)
    m = _manifest(root)
    m["chapters"][0]["title"] = {"ar": "", "en": "x"}
    _save_manifest(root, m)
    assert any("title" in e for e in v.validate_manifest(root))
    m["manifestVersion"] = 2
    _save_manifest(root, m)
    assert v.validate_manifest(root) == ["manifestVersion يجب أن يكون 1"]


# T-120: المصنع يسجّل المراحل الجديدة في الفهرس
def test_factory_register_in_manifest_is_idempotent(tmp_path):
    pytest.importorskip("PIL")
    sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "level_factory"))
    import factory
    root = copy_assets(tmp_path)
    assert factory.register_in_manifest(root, ["p01_l001", "p01_l500"]) == ["p01_l500"]
    assert factory.register_in_manifest(root, ["p01_l500"]) == []
    assert _manifest(root)["chapters"][0]["levels"].count("p01_l500") == 1


# T-218: نصوص تلميح الفخ في ملف المرحلة
def _doubt_level():
    for n in range(1, 60):
        p = ASSETS / f"levels/pack01/l{n:03d}.json"
        if p.exists():
            d = json.loads(p.read_text(encoding="utf-8"))
            if d["type"] == "doubt":
                return d
    raise AssertionError("no doubt level")


def test_doubt_nudge_text_missing_in_one_language_fails():
    d = _doubt_level()
    key = d["doubt"]["decoys"][0]["nudge"]
    del d["text"]["en"]["nudges"][key]
    assert any("text.en.nudges" in e for e in errs(d))


def test_doubt_nudges_missing_entirely_fails():
    d = _doubt_level()
    del d["text"]["ar"]["nudges"]
    assert any("text.ar.nudges" in e for e in errs(d))


def test_doubt_blank_nudge_text_fails():
    d = _doubt_level()
    key = d["doubt"]["decoys"][0]["nudge"]
    d["text"]["ar"]["nudges"][key] = "  "
    assert any("text.ar.nudges" in e for e in errs(d))


def test_doubt_nudge_too_long_fails():
    d = _doubt_level()
    key = d["doubt"]["decoys"][0]["nudge"]
    d["text"]["en"]["nudges"][key] = "x" * 121
    assert any("أطول" in e for e in errs(d))


def test_every_real_doubt_level_has_nudge_texts_in_both_languages():
    for p in sorted((ASSETS / "levels/pack01").glob("*.json")):
        d = json.loads(p.read_text(encoding="utf-8"))
        if d["type"] != "doubt":
            continue
        for lang in ("ar", "en"):
            for dec in d["doubt"]["decoys"]:
                assert d["text"][lang]["nudges"][dec["nudge"]].strip(), p.name


# T-219: warmRadii اختياري في «اسحب»
def _drag_level():
    for p in sorted((ASSETS / "levels/pack01").glob("*.json")):
        d = json.loads(p.read_text(encoding="utf-8"))
        if d["type"] == "drag":
            return d
    raise AssertionError("no drag level")


def test_drag_warm_radii_optional_and_valid_when_present():
    d = _drag_level()
    assert errs(d) == []
    d["drag"]["warmRadii"] = {"near": 0.3, "close": 0.15}
    assert errs(d) == []


def test_drag_warm_radii_invalid_fails():
    d = _drag_level()
    d["drag"]["warmRadii"] = {"near": 0.1, "close": 0.2}
    assert any("drag.warmRadii" in e for e in errs(d))


# T-217: تسميات عناصر «اسحب»
def _labelled_drag():
    d = _drag_level()
    ids = [i["id"] for i in d["drag"]["items"]]
    for lang in ("ar", "en"):
        d["text"][lang]["itemLabels"] = {k: f"x{n}" for n, k in enumerate(ids, 1)}
    return d


def test_item_labels_optional_and_valid():
    assert errs(_drag_level()) == []
    assert errs(_labelled_drag()) == []


def test_item_labels_in_one_language_only_fails():
    d = _labelled_drag()
    del d["text"]["en"]["itemLabels"]
    assert any("لغة واحدة" in e for e in errs(d))


def test_item_labels_missing_item_fails():
    d = _labelled_drag()
    d["text"]["ar"]["itemLabels"].popitem()
    assert any("text.ar.itemLabels" in e for e in errs(d))


def test_item_labels_empty_or_too_long_fails():
    d = _labelled_drag()
    k = next(iter(d["text"]["en"]["itemLabels"]))
    d["text"]["en"]["itemLabels"][k] = " "
    assert any("فارغ" in e for e in errs(d))
    d["text"]["en"]["itemLabels"][k] = "12345"
    assert any("أطول" in e for e in errs(d))


# ---------------------------------------------------------------- مرحلة المشهد (S-1، ADR-019)

def scene_level():
    return {
        "schemaVersion": 1, "id": "p02_s001", "packId": "p02", "order": 1, "type": "scene",
        "difficulty": "easy", "languageDependent": True, "contentVersion": 1,
        "reward": {"coins": 5},
        "text": {"ar": {"title": "اطفئ النور", "instruction": "الغرفة مضاءة. أطفئها.",
                        "hints": ["فكّر في الجدار"], "aha": "المفتاح على الجدار."}},
        "scene": {"id": "tap_target", "params": {"x": 0.5, "y": 0.5, "radius": 0.1}},
    }


def test_scenes_json_is_valid():
    assert v.validate_scenes_file(REAL) == []


def test_scene_level_valid_without_asset_aspect_or_english():
    assert v.validate_level(scene_level(), REAL) == []


def test_scene_unknown_scene_id_rejected():
    d = scene_level()
    d["scene"]["id"] = "no_such_scene"
    assert any("غير مدرج" in e for e in v.validate_level(d, REAL))


def test_scene_bad_scene_id_format():
    d = scene_level()
    d["scene"]["id"] = "Bad Id"
    assert any("scene.id" in e for e in errs(d))


def test_scene_requires_scene_block():
    d = scene_level()
    del d["scene"]
    assert any("الكتلة" in e for e in errs(d))


def test_scene_id_pattern_is_s_not_l():
    d = scene_level()
    d["id"] = "p02_l001"
    assert any("p##_s###" in e for e in errs(d))


def test_scene_must_not_declare_asset():
    d = scene_level()
    d["asset"] = "images/x.webp"
    assert any("لا تستعمل صورة" in e for e in errs(d))


def test_scene_arabic_text_still_required():
    d = scene_level()
    d["text"]["ar"]["hints"] = []
    assert any("hints" in e for e in errs(d))
    d = scene_level()
    del d["text"]["ar"]
    assert any("text.ar" in e for e in errs(d))


def test_scene_params_must_be_scalars():
    d = scene_level()
    d["scene"]["params"]["bad"] = [1, 2]
    assert any("scene.params.bad" in e for e in errs(d))


def test_touch_level_still_requires_asset_and_english():
    d = load(1)
    del d["asset"]
    assert any("asset" in e for e in errs(d))
    d = load(1)
    del d["text"]["en"]
    assert any("text.en" in e for e in errs(d))


def test_scenes_file_rejects_duplicates_and_bad_ids(tmp_path):
    (tmp_path / "scenes.json").write_text(
        json.dumps({"scenesVersion": 1, "scenes": ["a_b", "a_b", "Bad"]}), encoding="utf-8")
    msgs = " ".join(v.validate_scenes_file(tmp_path))
    assert "مكررة" in msgs and "غير صالح" in msgs
