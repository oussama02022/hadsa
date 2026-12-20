import json
import shutil
import sys
from pathlib import Path

import pytest
from PIL import Image, ImageChops, ImageDraw

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(HERE.parent / "validate_levels"))
import level_tools as lt  # noqa: E402
import validate_levels as v  # noqa: E402

REAL_ASSETS = HERE.parents[1] / "app/src/main/assets"


@pytest.fixture()
def assets(tmp_path):
    dst = tmp_path / "assets"
    shutil.copytree(REAL_ASSETS, dst)
    return dst


def scene(path: Path, size=(1024, 1536)):
    """صورة مشهد معقولة (تدرّج + أشكال) تُضغط ضغطاً واقعياً، لا ضجيجاً عشوائياً."""
    w, h = size
    im = Image.new("RGB", size)
    px = im.load()
    for y in range(h):
        for x in range(0, w, 8):
            c = (int(200 * x / w) + 20, int(180 * y / h) + 30, 120)
            for k in range(8):
                if x + k < w:
                    px[x + k, y] = c
    d = ImageDraw.Draw(im)
    for i in range(12):
        d.ellipse([60 + i * 70, 200 + (i % 4) * 250, 160 + i * 70, 300 + (i % 4) * 250], fill=(240 - i * 10, 90, 60 + i * 12))
    im.save(path)
    return path


def level_json(assets, lid):
    f, d = lt.find_level(assets, lid)
    return f, d


def run(*argv):
    return lt.main(list(argv))


def test_import_crops_tall_image_to_allowed_ratio(assets, tmp_path):
    src = scene(tmp_path / "s.png", (1024, 1536))  # 2:3 (أطول من 3:4)
    assert run("--assets", str(assets), "import", "p01_l001", str(src)) == 0
    _, d = level_json(assets, "p01_l001")
    assert d["imageAspectRatio"] == pytest.approx(0.75, abs=0.001)
    out = Image.open(assets / d["asset"])
    assert out.size[0] == 1080 and out.size[1] == 1440


def test_import_square_stays_square_at_1080(assets, tmp_path):
    src = scene(tmp_path / "s.png", (1024, 1024))
    assert run("--assets", str(assets), "import", "p01_l001", str(src)) == 0
    _, d = level_json(assets, "p01_l001")
    assert d["imageAspectRatio"] == 1.0
    assert Image.open(assets / d["asset"]).size == (1080, 1080)


def test_output_is_within_150kb(assets, tmp_path):
    src = scene(tmp_path / "s.png", (1536, 1024))
    assert run("--assets", str(assets), "import", "p01_l001", str(src)) == 0
    _, d = level_json(assets, "p01_l001")
    assert (assets / d["asset"]).stat().st_size <= 150 * 1024


def test_import_bumps_content_version(assets, tmp_path):
    _, before = level_json(assets, "p01_l001")
    src = scene(tmp_path / "s.png", (1024, 1024))
    run("--assets", str(assets), "import", "p01_l001", str(src))
    _, after = level_json(assets, "p01_l001")
    assert after["contentVersion"] == before["contentVersion"] + 1


def test_imported_level_passes_the_real_validator(assets, tmp_path):
    src = scene(tmp_path / "s.png", (1024, 1024))
    run("--assets", str(assets), "import", "p01_l001", str(src))
    report = v.validate_assets(assets)
    assert not any(report.values()), report


def test_no_crop_flag_rejects_bad_ratio(assets, tmp_path, capsys):
    src = scene(tmp_path / "s.png", (1024, 1536))
    assert run("--assets", str(assets), "import", "p01_l001", str(src), "--no-crop") == 1
    assert "خارج المسموح" in capsys.readouterr().err


def test_unknown_level_fails(assets, tmp_path, capsys):
    src = scene(tmp_path / "s.png", (1024, 1024))
    assert run("--assets", str(assets), "import", "p99_l999", str(src)) == 1
    assert "لا توجد مرحلة" in capsys.readouterr().err


def test_missing_image_fails(assets, capsys):
    assert run("--assets", str(assets), "import", "p01_l001", "/nope.png") == 1
    assert "غير موجود" in capsys.readouterr().err


def test_not_an_image_fails(assets, tmp_path, capsys):
    bad = tmp_path / "x.png"
    bad.write_text("hello")
    assert run("--assets", str(assets), "import", "p01_l001", str(bad)) == 1
    assert "تعذّرت قراءة" in capsys.readouterr().err


def test_failed_import_leaves_level_unchanged(assets, tmp_path):
    f, before = level_json(assets, "p01_l001")
    raw = f.read_text(encoding="utf-8")
    run("--assets", str(assets), "import", "p01_l001", "/nope.png")
    assert f.read_text(encoding="utf-8") == raw


def test_incompressible_image_is_refused_not_oversized(assets, tmp_path, capsys):
    import os
    noise = Image.frombytes("RGB", (1200, 1200), os.urandom(1200 * 1200 * 3))
    p = tmp_path / "noise.png"
    noise.save(p)
    assert run("--assets", str(assets), "import", "p01_l001", str(p)) == 1
    assert "150KB" in capsys.readouterr().err


@pytest.mark.parametrize("lid", ["p01_l001", "p01_l002", "p01_l003"])  # touch / drag / doubt
def test_preview_draws_for_each_level_type(assets, tmp_path, lid):
    out = tmp_path / f"{lid}.png"
    assert run("--assets", str(assets), "preview", lid, "-o", str(out)) == 0
    pv = Image.open(out)
    _, d = level_json(assets, lid)
    original = Image.open(assets / d["asset"]).convert("RGB").resize(pv.size)
    assert pv.size[0] <= 900 and pv.size[1] <= 900
    assert ImageChops.difference(pv.convert("RGB"), original).getbbox() is not None  # رُسم شيء فوق الصورة
