#!/usr/bin/env python3
"""أدوات تسريع إنتاج المراحل.

  import  <levelId> <صورة>   يحوّل أي صورة (PNG/JPG/WebP، من ChatGPT مثلاً) إلى WebP بالنسبة والحجم المقبولين،
                            ويضعها في مسار الأصل المكتوب في ملف المرحلة، ويحدّث imageAspectRatio وcontentVersion.
  preview <levelId>          يرسم فوق صورة المرحلة الهدف والخانات والمضللات ونصف قطر القرب والهامش الآمن
                            لتتحقق بعينك أن الإحداثيات في JSON تطابق الصورة.

الاستعمال:
  python3 tools/level_tools/level_tools.py import p01_l001 ~/Downloads/scene.png
  python3 tools/level_tools/level_tools.py preview p01_l001 -o /tmp/p.png

يعتمد على Pillow. القواعد مأخوذة من docs/ART_STYLE.md وفاحص المراحل.
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

from PIL import Image, ImageDraw

MIN_RATIO = 3 / 4          # أطول نسبة مسموحة (عمودي 3:4)
MAX_RATIO = 4 / 3          # أعرض نسبة مسموحة (أفقي 4:3)
SHORT_SIDE = 1080          # الجهة الأقصر
MAX_BYTES = 150 * 1024     # حد الفاحص
TARGET_BYTES = 145 * 1024  # هامش أمان تحت الحد
SAFE_MARGIN = 0.05
DEFAULT_ASSETS = Path("app/src/main/assets")


class ToolError(Exception):
    pass


def find_level(assets: Path, level_id: str) -> tuple[Path, dict]:
    for f in sorted((assets / "levels").rglob("*.json")):
        try:
            d = json.loads(f.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError):
            continue
        if isinstance(d, dict) and d.get("id") == level_id:
            return f, d
    raise ToolError(f"لا توجد مرحلة بالمعرّف {level_id!r} تحت {assets / 'levels'}")


def _save_level(path: Path, data: dict) -> None:
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def fit_ratio(img: Image.Image, allow_crop: bool) -> tuple[Image.Image, str | None]:
    """يقصّ من المنتصف إذا كانت النسبة خارج 3:4..4:3. يرجع (الصورة، رسالة تحذير أو None)."""
    w, h = img.size
    ratio = w / h
    if MIN_RATIO - 1e-9 <= ratio <= MAX_RATIO + 1e-9:
        return img, None
    if not allow_crop:
        raise ToolError(f"نسبة الصورة {ratio:.3f} خارج المسموح (من 0.75 إلى 1.333). استعمل القصّ التلقائي أو أعد التوليد.")
    if ratio < MIN_RATIO:      # أطول من اللازم: نقصّ من الارتفاع
        new_h = round(w / MIN_RATIO)
        top = (h - new_h) // 2
        out = img.crop((0, top, w, top + new_h))
        cut = 100 * (h - new_h) / h
    else:                      # أعرض من اللازم: نقصّ من العرض
        new_w = round(h * MAX_RATIO)
        left = (w - new_w) // 2
        out = img.crop((left, 0, left + new_w, h))
        cut = 100 * (w - new_w) / w
    return out, f"قُصّت الصورة من المنتصف ({cut:.0f}% من البعد الأطول) لتصير النسبة مسموحة؛ تحقق أن الهدف لم يُقصّ."


def resize_short_side(img: Image.Image) -> Image.Image:
    w, h = img.size
    scale = SHORT_SIDE / min(w, h)
    if scale == 1:
        return img
    return img.resize((round(w * scale), round(h * scale)), Image.LANCZOS)


def encode_webp(img: Image.Image, dest: Path) -> int:
    """أعلى جودة تحقق الحجم ≤ TARGET_BYTES. يرجع الجودة المستعملة."""
    dest.parent.mkdir(parents=True, exist_ok=True)
    for q in range(90, 29, -5):
        img.save(dest, "WEBP", quality=q, method=6)
        if dest.stat().st_size <= TARGET_BYTES:
            return q
    dest.unlink(missing_ok=True)
    raise ToolError("تعذّر ضغط الصورة تحت 150KB حتى بجودة 30. الصورة معقّدة جداً؛ بسّط المشهد أو قلّل الحبيبات والتفاصيل الدقيقة.")


def cmd_import(args) -> int:
    assets = Path(args.assets)
    level_path, data = find_level(assets, args.level_id)
    src = Path(args.image)
    if not src.is_file():
        raise ToolError(f"الملف غير موجود: {src}")
    try:
        img = Image.open(src)
        img.load()
    except Exception as ex:  # Pillow يرمي أنواعاً كثيرة
        raise ToolError(f"تعذّرت قراءة الصورة: {ex}") from ex
    img = img.convert("RGB")
    original = img.size

    img, warn = fit_ratio(img, allow_crop=not args.no_crop)
    img = resize_short_side(img)

    asset_rel = data.get("asset")
    if not isinstance(asset_rel, str) or not asset_rel.endswith(".webp"):
        raise ToolError(f"حقل asset في المرحلة يجب أن ينتهي بـ .webp (الحالي: {asset_rel!r})")
    dest = assets / asset_rel
    quality = encode_webp(img, dest)
    size = dest.stat().st_size

    w, h = img.size
    data["imageAspectRatio"] = round(w / h, 4)
    data["contentVersion"] = int(data.get("contentVersion", 1)) + 1
    _save_level(level_path, data)

    print(f"تم: {args.level_id}")
    print(f"  الأصل: {original[0]}x{original[1]} ← الناتج: {w}x{h} (النسبة {data['imageAspectRatio']})")
    print(f"  الملف: {dest}  ({size // 1024}KB، جودة {quality})")
    print(f"  حُدِّث: imageAspectRatio وcontentVersion={data['contentVersion']} في {level_path}")
    if warn:
        print(f"  تحذير: {warn}")
    print("  الخطوات التالية: (1) preview لتتحقق من مكان الهدف، (2) عدّل الإحداثيات في JSON، "
          "(3) سجّل الصورة في docs/ASSETS.md بمصدرها وترخيصها، (4) شغّل validate_levels.py")
    return 0


def _circle(draw: ImageDraw.ImageDraw, cx, cy, r, color, width=3, label=None):
    draw.ellipse([cx - r, cy - r, cx + r, cy + r], outline=color, width=width)
    if label:
        draw.text((cx + r + 4, cy - r), label, fill=color)


def cmd_preview(args) -> int:
    assets = Path(args.assets)
    _, data = find_level(assets, args.level_id)
    img_path = assets / data["asset"]
    if not img_path.is_file():
        raise ToolError(f"صورة المرحلة غير موجودة: {img_path}")
    img = Image.open(img_path).convert("RGB")
    W, H = img.size
    aspect = W / H
    d = ImageDraw.Draw(img, "RGBA")

    # الهامش الآمن 5%
    m = SAFE_MARGIN
    d.rectangle([W * m, H * m, W * (1 - m), H * (1 - m)], outline=(255, 255, 255, 160), width=2)

    def px(x, y):
        return x * W, y * H

    t = data["type"]
    b = data[t]
    GREEN, RED, BLUE, YELLOW, ORANGE = (40, 200, 90), (230, 60, 60), (60, 120, 255), (250, 220, 40), (250, 140, 30)
    if t == "touch":
        cx, cy = px(b["target"]["x"], b["target"]["y"])
        _circle(d, cx, cy, b["warmRadii"]["near"] * W, YELLOW, 2, "near")
        _circle(d, cx, cy, b["warmRadii"]["close"] * W, ORANGE, 2, "close")
        _circle(d, cx, cy, b["target"]["radius"] * W, GREEN, 4, "target")
    elif t == "drag":
        for s in b["slots"]:
            cx, cy = px(s["x"], s["y"])
            _circle(d, cx, cy, s["radius"] * W, GREEN, 4, f'{s["id"]}←{s["accepts"]}')
        for i in b["items"]:
            cx, cy = px(i["startX"], i["startY"])
            _circle(d, cx, cy, 0.07 * W, BLUE, 3, i["id"])
    else:
        for dc in b["decoys"]:
            cx, cy = px(dc["x"], dc["y"])
            _circle(d, cx, cy, dc["radius"] * W, RED, 4, f'decoy:{dc["nudge"]}')
        a = b["answer"]
        cx, cy = px(a["x"], a["y"])
        _circle(d, cx, cy, a["radius"] * W, GREEN, 4, "answer")

    scale = min(1.0, args.max_side / max(W, H))
    if scale < 1:
        img = img.resize((round(W * scale), round(H * scale)), Image.LANCZOS)
    out = Path(args.output) if args.output else Path(f"preview_{args.level_id}.png")
    out.parent.mkdir(parents=True, exist_ok=True)
    img.save(out)
    print(f"كُتبت المعاينة: {out}  (الصورة {W}x{H}، النسبة {aspect:.3f})")
    return 0


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(description="أدوات تسريع إنتاج المراحل")
    p.add_argument("--assets", default=str(DEFAULT_ASSETS), help="مجلد assets (الافتراضي app/src/main/assets)")
    sub = p.add_subparsers(dest="cmd", required=True)
    i = sub.add_parser("import", help="استيراد صورة لمرحلة")
    i.add_argument("level_id")
    i.add_argument("image")
    i.add_argument("--no-crop", action="store_true", help="ارفض الصور ذات النسبة غير المسموحة بدل قصّها")
    i.set_defaults(fn=cmd_import)
    v = sub.add_parser("preview", help="رسم الإحداثيات فوق الصورة")
    v.add_argument("level_id")
    v.add_argument("-o", "--output")
    v.add_argument("--max-side", type=int, default=900)
    v.set_defaults(fn=cmd_preview)
    return p


def main(argv=None) -> int:
    args = build_parser().parse_args(argv)
    try:
        return args.fn(args)
    except ToolError as ex:
        print(f"خطأ: {ex}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
