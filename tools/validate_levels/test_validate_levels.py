import copy
import json
import shutil
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).parent))
import validate_levels as v  # noqa: E402

ASSETS = Path(__file__).resolve().parents[2] / "app/src/main/assets"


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


def test_no_levels(tmp_path):
    (tmp_path / "levels").mkdir()
    assert v.validate_assets(tmp_path)["(levels)"]
