#!/usr/bin/env python3
"""يُدخل صور دفعة ChatGPT (خلفية ماجنتا #FF00FF) إلى art/library: أوراق مصدر، قصاصات شفافة، خلفيات.

الاستعمال: python tools/art_pipeline/library_ingest.py <مجلد_الصور_المصدر> [--only P-01,B-03]
المصدر: ملف JSON باسم MAP أدناه (رمز الطلب ← ملف). لا يغيّر الرسم؛ يزيل الماجنتا ويقصّ فقط.
"""
import json, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as ndi

ROOT = Path(__file__).resolve().parents[2]
LIB = ROOT / "art" / "library"


def key_magenta(im: Image.Image) -> Image.Image:
    """يحوّل خلفية الماجنتا إلى شفافية مع إزالة الانسكاب اللوني عن الحواف."""
    a = np.asarray(im.convert("RGB")).astype(np.float32)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    m = np.minimum(r, b) - g                    # «ماجنتية» البكسل
    base = np.minimum(r, b)
    alpha = 1.0 - np.clip((m - 120.0) / 80.0, 0, 1)
    alpha = np.where(base < 150, 1.0, alpha)    # الداكن لا يُحذف أبداً
    key = np.array([255.0, 0.0, 255.0], dtype=np.float32)
    al = np.clip(alpha, 1e-3, 1.0)[..., None]
    out = (a - (1 - al) * key) / al             # فكّ مزج الخلفية عن الحواف
    out = np.clip(out, 0, 255)
    rgba = np.dstack([out, alpha * 255.0]).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def cut(rgba: Image.Image, gap: int, min_area: int = 1200):
    """يقصّ الأغراض المنفصلة. كل قصاصة تحتفظ ببكسلات غرضها فقط (لا أجزاء من الجيران)."""
    arr = np.asarray(rgba)
    al = arr[..., 3] > 40
    lab, n = ndi.label(ndi.binary_dilation(al, iterations=gap))
    items = []
    for i, sl in enumerate(ndi.find_objects(lab), start=1):
        own = al & (lab == i)
        if int(own[sl].sum()) < min_area:
            continue
        reg = arr[sl].copy()
        reg[..., 3] = np.where(lab[sl] == i, reg[..., 3], 0)
        box = (sl[1].start, sl[0].start, sl[1].stop, sl[0].stop)
        items.append((box, Image.fromarray(reg, "RGBA")))
    items.sort(key=lambda t: (round((t[0][1] + t[0][3]) / 2 / 220), t[0][0]))
    return items


def split_cols(item, n: int):
    """يشطر قصاصة عريضة التصقت فيها n أغراض أفقياً عند أعمق أودية الكثافة."""
    (x0, y0, x1, y1), im = item
    a = np.asarray(im)[..., 3].astype(np.float32).sum(0)
    w = len(a)
    k = np.convolve(a, np.ones(9) / 9, mode="same")
    cuts = []
    for _ in range(n - 1):
        m = k.copy()
        m[: int(w * 0.08)] = 1e12; m[int(w * 0.92):] = 1e12
        for c in cuts:
            m[max(0, c - int(w * 0.12)): c + int(w * 0.12)] = 1e12
        cuts.append(int(m.argmin()))
    cuts = [0] + sorted(cuts) + [w]
    out = []
    for lo, hi in zip(cuts, cuts[1:]):
        part = im.crop((lo, 0, hi, im.height))
        if part.getbbox():
            out.append(((x0 + lo, y0, x0 + hi, y1), part))
    return out


def trim(im: Image.Image, pad=6):
    bb = im.getbbox()
    if not bb:
        return im
    x0, y0, x1, y1 = bb
    return im.crop((max(0, x0 - pad), max(0, y0 - pad), min(im.width, x1 + pad), min(im.height, y1 + pad)))


def save_webp(im: Image.Image, path: Path, q=92):
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path, "WEBP", quality=q, method=6)


def preview(sprites, out: Path):
    cell = 260
    cols = 6
    rows = (len(sprites) + cols - 1) // cols
    S = Image.new("RGB", (cols * cell, rows * (cell + 20)), (80, 80, 100))
    d = ImageDraw.Draw(S)
    for i, (_, sp) in enumerate(sprites):
        t = sp.copy(); t.thumbnail((cell - 8, cell - 8))
        x, y = (i % cols) * cell, (i // cols) * (cell + 20)
        S.paste(t, (x + 4, y + 20), t)
        d.text((x + 4, y + 4), f"{i + 1:02d}", fill="yellow")
    out.parent.mkdir(parents=True, exist_ok=True)
    S.convert("RGB").save(out, "JPEG", quality=80)


def split_at(item, xs):
    """يشطر قصاصة عند إحداثيات x مطلقة (من الورقة) حين لا يكفي وادي الكثافة."""
    (x0, y0, x1, y1), im = item
    cuts = [0] + [x - x0 for x in xs] + [im.width]
    out = []
    for lo, hi in zip(cuts, cuts[1:]):
        part = im.crop((lo, 0, hi, im.height))
        if part.getbbox():
            out.append(((x0 + lo, y0, x0 + hi, y1), part))
    return out


def fit(im: Image.Image, maxside: int):
    if max(im.size) > maxside:
        im = im.copy(); im.thumbnail((maxside, maxside), Image.LANCZOS)
    return im
