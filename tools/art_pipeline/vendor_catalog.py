#!/usr/bin/env python3
"""فهرس المكتبات الجاهزة في art/library/vendor.

  build                      يعيد بناء art/library/vendor/catalog.json
  search <كلمات> [-p حزمة]   يبحث بالاسم/المسار (إنجليزي) ويطبع المسارات
  export <مسار> <اسم> [-s N] [--tint #RRGGBB]
                             ينسخ PNG إلى app/src/main/res/drawable-nodpi/vendor_<اسم>.webp
                             (أقصى ضلع N، الافتراضي 256؛ --tint يلوّن الأيقونات الأحادية)

SVG لا يُصدَّر هنا (لا أداة رسم متجهي)؛ للأيقونات استعمل نسخة PNG من kenney_game-icons
أو lorc-rpg-icons، أو حوّل SVG إلى VectorDrawable يدوياً.
"""
import argparse
import json
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
VENDOR = ROOT / "art" / "library" / "vendor"
CATALOG = VENDOR / "catalog.json"
RES = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
EXTS = {".png", ".svg"}


def cmd_build():
    items = []
    for pack in sorted(p for p in VENDOR.iterdir() if p.is_dir()):
        if pack.name == "fonts":
            continue
        for f in sorted(pack.rglob("*")):
            if f.suffix.lower() not in EXTS:
                continue
            rel = f.relative_to(VENDOR).as_posix()
            e = {"p": rel, "k": pack.name}
            if f.suffix.lower() == ".png":
                with Image.open(f) as im:
                    e["w"], e["h"] = im.size
            items.append(e)
    CATALOG.write_text(json.dumps(items, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"{len(items)} items -> {CATALOG.relative_to(ROOT)}")


def cmd_search(words, pack, limit):
    items = json.loads(CATALOG.read_text(encoding="utf-8"))
    ws = [w.lower() for w in words]
    n = 0
    for e in items:
        if pack and e["k"] != pack:
            continue
        low = e["p"].lower()
        if all(w in low for w in ws):
            size = f" {e['w']}x{e['h']}" if "w" in e else ""
            print(e["p"] + size)
            n += 1
            if n >= limit:
                break
    print(f"-- {n} shown")


def cmd_export(path, name, size, tint):
    src = VENDOR / path
    if src.suffix.lower() != ".png" or not src.is_file():
        sys.exit("المسار يجب أن يكون PNG موجوداً داخل vendor")
    im = Image.open(src).convert("RGBA")
    im.thumbnail((size, size), Image.LANCZOS)
    if tint:
        c = tuple(int(tint.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4))
        a = im.getchannel("A")
        im = Image.new("RGBA", im.size, c + (255,))
        im.putalpha(a)
    RES.mkdir(parents=True, exist_ok=True)
    out = RES / f"vendor_{name}.webp"
    im.save(out, "WEBP", quality=92)
    print(out.relative_to(ROOT))


def main(argv):
    ap = argparse.ArgumentParser()
    sub = ap.add_subparsers(dest="cmd", required=True)
    sub.add_parser("build")
    s = sub.add_parser("search")
    s.add_argument("words", nargs="+")
    s.add_argument("-p", "--pack")
    s.add_argument("-n", type=int, default=40)
    e = sub.add_parser("export")
    e.add_argument("path")
    e.add_argument("name")
    e.add_argument("-s", "--size", type=int, default=256)
    e.add_argument("--tint")
    a = ap.parse_args(argv)
    if a.cmd == "build":
        cmd_build()
    elif a.cmd == "search":
        cmd_search(a.words, a.pack, a.n)
    else:
        cmd_export(a.path, a.name, a.size, a.tint)


if __name__ == "__main__":
    main(sys.argv[1:])
