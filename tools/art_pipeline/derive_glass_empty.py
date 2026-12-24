"""يشتق art/library/props/glass_empty.webp (كأس فارغ) من glass_green.webp بإزالة لون السائل الأخضر.
مشتق برمجياً (يُسجَّل في docs/ASSETS.md). التشغيل: python3 tools/art_pipeline/derive_glass_empty.py"""
import colorsys
from pathlib import Path
from PIL import Image

REF_Y = 86
ROOT = Path(__file__).resolve().parents[2]
src = ROOT / "art" / "library" / "props"


def main():
    im = Image.open(src / "glass_green.webp").convert("RGBA")
    px = im.load()
    ref = [px[x, REF_Y] for x in range(im.width)]  # صف فوق سطح السائل مباشرة: يمدّد لون/انعكاسات الزجاج الفارغ
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if 0.25 <= h <= 0.55 and s > 0.2:  # سائل أخضر/فيروزي ← لون داخل الكأس الفارغ (بنفسجي الجزء العلوي)
                px[x, y] = ref[x]
    im.save(src / "glass_empty.webp", quality=92, method=6)
    print("glass_empty.webp", im.size)


if __name__ == "__main__":
    main()
