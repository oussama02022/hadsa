#!/usr/bin/env python3
"""خط معالجة أصول واجهة «حدسة».

الأوامر:
  ingest  <مجلد_الوارد>   يقرأ الصور الخام بحسب الجدول MAP، يصلح الشفافية المزيفة،
                           يقصّ الهوامش الشفافة، ويكتب art/source/<name>.png
  derive                   يولّد أزرار البرتقالي والأزرق من الأخضر بتدوير اللون
  export                   يحوّل art/source إلى WebP صغير في app/src/main/res/drawable-nodpi/art_<name>.webp

المصدر الكامل (PNG بدقته الأصلية) في art/source، والنسخ المصغّرة وحدها تدخل الـ APK.
"""
import argparse
import colorsys
import json
import sys
from collections import deque
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "art" / "source"
REFERENCE = ROOT / "art" / "reference"
RES = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"

# الاسم النهائي ← (بادئة اسم الملف الخام, أقصى ضلع للتصدير, يُقصّ؟, يحتاج إصلاح الشفافية؟)
# أقصى ضلع 0 = لا يُصدَّر إلى التطبيق بعد (مرجع فقط).
MAP = {
    "brain_body": ("22be7bbb", 640, True, False),
    "glasses": ("0d85a5bc", 640, True, False),
    "eye_white_a": ("530ed9c3", 256, True, False),
    "eye_white_b": ("e052faa7", 256, True, False),
    "pupil": ("4e02ccc9", 192, True, False),
    "hand_point": ("58724cdc", 384, True, True),
    "bulb_off": ("4be80c1a", 384, True, False),
    "bulb_on": ("e186127c", 384, True, True),
    "mark_question": ("2de130e5", 256, True, False),
    "mark_exclaim": ("bb5dbb34", 256, True, False),
    "sign_wood": ("864b1c37", 768, True, False),
    "logo_hadsa": ("227cf1f2", 768, True, False),
    "magnifier": ("1c3e314a", 320, True, False),
    "btn_green": ("02611b87", 768, True, False),
    "btn_purple": ("2d065dca", 768, True, False),
    "bar_container": ("574beea2", 768, True, False),
    "bar_fill": ("c3c7dd9b", 768, True, False),
    "icon_star": ("e3535091", 192, True, False),
    "icon_coin": ("d0f90019", 192, True, False),
    "icon_gear": ("6fa83533", 192, True, False),
    "icon_trophy": ("c1822746", 192, True, False),
    "icon_gift": ("c3c80ae1", 192, True, False),
    "icon_share": ("5b9fa123", 192, True, False),
    "icon_exit": ("82a88e11", 192, True, False),
    "panel_round": ("aff16086", 512, True, False),
    "prop_rubik": ("440c938f", 384, True, False),
    "prop_knight": ("95670408", 384, True, False),
    "prop_puzzle_yellow": ("be661f57", 320, True, False),
    "prop_puzzle_blue": ("1fec93f3", 320, True, False),
    "prop_books": ("2bec1d34", 384, True, False),
    "prop_plant": ("c13b810d", 320, True, False),
    "bg_library_a": ("d14f09fc", 1536, False, False),
    "bg_library_table": ("2b44f5e5", 1536, False, False),
}
REFS = {"ref_home": "381bf964", "ref_loading_empty": "48597a2a", "ref_loading_65": "58ef08ca"}

# أزرار مشتقة من الأخضر: الاسم ← إزاحة اللون بالدرجات
DERIVED = {"btn_orange": -72, "btn_blue": 115}


def _find(inbox: Path, prefix: str) -> Path:
    hits = sorted(inbox.glob(f"{prefix}*"))
    if not hits:
        raise SystemExit(f"لم أجد ملفاً يبدأ بـ {prefix} في {inbox}")
    return hits[0]


def remove_fake_background(im: Image.Image) -> Image.Image:
    """يحوّل خلفية رمادية/بيضاء (رقعة شطرنج مرسومة داخل الصورة) المتصلة بالحافة إلى شفافة.

    المناطق البيضاء داخل الرسم (محاطة بخط داكن) تبقى كما هي."""
    im = im.convert("RGBA")
    w, h = im.size
    px = im.load()

    def is_bg(x, y):
        r, g, b, _ = px[x, y]
        return min(r, g, b) > 105 and (max(r, g, b) - min(r, g, b)) < 24

    seen = bytearray(w * h)
    q = deque()
    for x in range(w):
        for y in (0, h - 1):
            q.append((x, y))
    for y in range(h):
        for x in (0, w - 1):
            q.append((x, y))
    while q:
        x, y = q.popleft()
        if x < 0 or y < 0 or x >= w or y >= h or seen[y * w + x] or not is_bg(x, y):
            continue
        seen[y * w + x] = 1
        px[x, y] = (0, 0, 0, 0)
        q.extend(((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))
    # حافة: بكسلات رمادية باهتة ملاصقة للشفاف (بقايا تنعيم الحواف مع الرقعة)
    for _ in range(2):
        kill = []
        for y in range(1, h - 1):
            for x in range(1, w - 1):
                r, g, b, a = px[x, y]
                if a == 0 or min(r, g, b) < 70 or (max(r, g, b) - min(r, g, b)) > 30:
                    continue
                if px[x + 1, y][3] == 0 or px[x - 1, y][3] == 0 or px[x, y + 1][3] == 0 or px[x, y - 1][3] == 0:
                    kill.append((x, y))
        for x, y in kill:
            px[x, y] = (0, 0, 0, 0)
    return im


def trim(im: Image.Image, pad: int = 4) -> Image.Image:
    box = im.getchannel("A").point(lambda a: 255 if a > 8 else 0).getbbox()
    if not box:
        return im
    l, t, r, b = box
    return im.crop((max(0, l - pad), max(0, t - pad), min(im.width, r + pad), min(im.height, b + pad)))


def hue_shift(im: Image.Image, degrees: float) -> Image.Image:
    im = im.convert("RGBA")
    out = Image.new("RGBA", im.size)
    src, dst = im.load(), out.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = src[x, y]
            if a == 0:
                dst[x, y] = (0, 0, 0, 0)
                continue
            hh, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            hh = (hh + degrees / 360.0) % 1.0
            nr, ng, nb = colorsys.hsv_to_rgb(hh, s, v)
            dst[x, y] = (int(nr * 255), int(ng * 255), int(nb * 255), a)
    return out


def cmd_ingest(inbox: Path):
    SOURCE.mkdir(parents=True, exist_ok=True)
    REFERENCE.mkdir(parents=True, exist_ok=True)
    for name, (prefix, _max, do_trim, fix) in MAP.items():
        im = Image.open(_find(inbox, prefix))
        if fix:
            im = remove_fake_background(im)
        elif im.mode != "RGBA" and do_trim:
            im = im.convert("RGBA")
        if do_trim:
            im = trim(im)
        out = SOURCE / f"{name}.png"
        im.save(out, optimize=True)
        print(f"{name}: {im.size[0]}x{im.size[1]} {out.stat().st_size // 1024}KB")
    for name, prefix in REFS.items():
        im = Image.open(_find(inbox, prefix)).convert("RGB")
        im.save(REFERENCE / f"{name}.webp", quality=85)
        print(f"{name}: مرجع")


def cmd_derive():
    base = Image.open(SOURCE / "btn_green.png")
    for name, deg in DERIVED.items():
        hue_shift(base, deg).save(SOURCE / f"{name}.png", optimize=True)
        print(f"{name}: مشتق من btn_green بإزاحة {deg}°")


def cmd_export():
    RES.mkdir(parents=True, exist_ok=True)
    limits = {n: m for n, (_p, m, _t, _f) in MAP.items()}
    limits.update({n: 768 for n in DERIVED})
    total = 0
    for name, mx in sorted(limits.items()):
        src = SOURCE / f"{name}.png"
        if not src.exists() or mx == 0:
            continue
        im = Image.open(src)
        im.thumbnail((mx, mx), Image.LANCZOS)
        out = RES / f"art_{name}.webp"
        im.save(out, quality=88, method=6)
        total += out.stat().st_size
        print(f"art_{name}.webp {im.size[0]}x{im.size[1]} {out.stat().st_size // 1024}KB")
    print(f"المجموع: {total // 1024}KB")


def cmd_export_props(names, maxside=512):
    """ينسخ أغراضاً من art/library/props إلى res/drawable-nodpi باسم prop_<name>.webp (≤512px)."""
    src = ROOT / "art" / "library" / "props"
    RES.mkdir(parents=True, exist_ok=True)
    for n in names:
        im = Image.open(src / f"{n}.webp")
        im.thumbnail((maxside, maxside), Image.LANCZOS)
        out = RES / f"prop_{n}.webp"
        im.save(out, quality=90, method=6)
        print(f"prop_{n}.webp {im.size[0]}x{im.size[1]} {out.stat().st_size // 1024}KB")


def cmd_export_bg(names, maxside=1536):
    """ينسخ خلفيات من art/library/bg إلى res/drawable-nodpi باسم scene_bg_<name>.webp (≤1536px)."""
    src = ROOT / "art" / "library" / "bg"
    RES.mkdir(parents=True, exist_ok=True)
    for n in names:
        im = Image.open(src / f"{n}.webp").convert("RGB")
        im.thumbnail((maxside, maxside), Image.LANCZOS)
        out = RES / f"scene_{n}.webp"
        im.save(out, quality=82, method=6)
        print(f"scene_{n}.webp {im.size[0]}x{im.size[1]} {out.stat().st_size // 1024}KB")


def main(argv):
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = p.add_subparsers(dest="cmd", required=True)
    i = sub.add_parser("ingest")
    i.add_argument("inbox", type=Path)
    sub.add_parser("derive")
    sub.add_parser("export")
    e = sub.add_parser("export-props")
    e.add_argument("names", nargs="+")
    b = sub.add_parser("export-bg")
    b.add_argument("names", nargs="+")
    a = p.parse_args(argv)
    if a.cmd == "ingest":
        cmd_ingest(a.inbox)
    elif a.cmd == "export-bg":
        cmd_export_bg(a.names)
    elif a.cmd == "export-props":
        cmd_export_props(a.names)
    elif a.cmd == "derive":
        cmd_derive()
    else:
        cmd_export()


if __name__ == "__main__":
    main(sys.argv[1:])
