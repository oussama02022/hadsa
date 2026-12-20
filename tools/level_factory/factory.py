"""مصنع مراحل «المس»: كل فكرة دالة ترسم مشهداً حقيقياً بـ PIL وتُرجع موضع الهدف والنصوص.

الاستعمال:  python3 tools/level_factory/factory.py app/src/main/assets 11
ينشئ المراحل ابتداءً من الرقم المعطى (ملف JSON + صورة WebP لكل مرحلة)، ثم شغّل الفاحص.
لإضافة فكرة جديدة: اكتب دالة بالتوقيع نفسه وأضفها إلى IDEAS في الأسفل. لا تعدّل ترتيب القائمة الموجودة
(الترتيب يحدد رقم المرحلة، وتغييره يغيّر مراحل منشورة).
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

W, H = 800, 1000
ASPECT = W / H
FONT = ImageFont.load_default(size=70)


def canvas(bg):
    img = Image.new("RGB", (W, H), bg)
    return img, ImageDraw.Draw(img)


def cells(cols, rows, mx=90, my=110):
    xs = [mx + (W - 2 * mx) * (i + 0.5) / cols for i in range(cols)]
    ys = [my + (H - 2 * my) * (j + 0.5) / rows for j in range(rows)]
    return [[(x, y) for x in xs] for y in ys]


def pick(rng, grid):
    j = rng.randrange(len(grid))
    i = rng.randrange(len(grid[0]))
    return i, j


def norm(x, y):
    return round(x / W, 3), round(y / H, 3)


def T(title, ins, hints, aha):
    return {"title": title, "instruction": ins, "hints": hints, "aha": aha}


def grid_idea(rng, bg, cols, rows, draw_cell):
    """يرسم شبكة؛ draw_cell(d, x, y, is_target, size) ويُرجع موضع الهدف."""
    img, d = canvas(bg)
    g = cells(cols, rows)
    ti, tj = pick(rng, g)
    size = min((W - 180) / cols, (H - 220) / rows) * 0.36
    for j, row in enumerate(g):
        for i, (x, y) in enumerate(row):
            draw_cell(d, x, y, (i, j) == (ti, tj), size)
    return img, norm(*g[tj][ti])


# ---------- الأفكار ----------
def odd_color(rng):
    base, odd = (70, 130, 210), (70, 160, 190)
    def cell(d, x, y, t, s): d.ellipse([x - s, y - s, x + s, y + s], fill=odd if t else base)
    img, pos = grid_idea(rng, (245, 245, 235), 4, 5, cell)
    return img, pos, "easy", T("لون شارد", "أيّ دائرة لونها مختلف قليلاً؟", ["لا تنظر إلى الشكل، انظر إلى اللون.", "الفرق نحو الأخضر.", "ابحث عن دائرة أقل زرقة."], "كانت أميل إلى الأخضر."), T("Odd shade", "Which circle is a slightly different color?", ["Ignore the shape; look at the color.", "The difference leans toward green.", "Look for the one that is less blue."], "It leaned a little toward green.")


def odd_shape(rng):
    def cell(d, x, y, t, s):
        if t: d.polygon([(x, y - s), (x + s, y + s), (x - s, y + s)], fill=(220, 90, 80))
        else: d.rectangle([x - s, y - s, x + s, y + s], fill=(220, 90, 80))
    img, pos = grid_idea(rng, (250, 240, 230), 4, 5, cell)
    return img, pos, "easy", T("شكل غريب", "أيّ شكل ليس مربعاً؟", ["عدّ الزوايا.", "واحد فقط له ثلاث زوايا.", "ابحث عن القمة المدببة."], "كان المثلث بين المربعات."), T("Odd shape", "Which shape is not a square?", ["Count the corners.", "Only one has three corners.", "Look for the pointed top."], "The triangle was among the squares.")


def arrow_flip(rng):
    def cell(d, x, y, t, s):
        k = -1 if t else 1
        d.polygon([(x + k * s, y), (x - k * s * 0.2, y - s * 0.8), (x - k * s * 0.2, y + s * 0.8)], fill=(60, 120, 90))
        d.rectangle(sorted([x - k * s * 0.9, x + k * s * 0.0]) + [0, 0] if False else [min(x - k * s * 0.9, x), y - s * 0.28, max(x - k * s * 0.9, x), y + s * 0.28], fill=(60, 120, 90))
    img, pos = grid_idea(rng, (235, 245, 238), 4, 5, cell)
    return img, pos, "easy", T("عكس الاتجاه", "أيّ سهم يشير عكس البقية؟", ["كلها تتجه معاً إلا واحداً.", "انظر إلى رؤوس الأسهم.", "ابحث عن السهم الذي يعاند."], "كان يشير إلى الجهة المعاكسة."), T("Against the flow", "Which arrow points the opposite way?", ["All go one way except one.", "Look at the arrowheads.", "Find the arrow that disagrees."], "It pointed the other way.")


def missing_dot(rng):
    img, d = canvas((30, 35, 60))
    g = cells(5, 6)
    ti, tj = pick(rng, g)
    for j, row in enumerate(g):
        for i, (x, y) in enumerate(row):
            if (i, j) != (ti, tj): d.ellipse([x - 28, y - 28, x + 28, y + 28], fill=(250, 220, 120))
    return img, norm(*g[tj][ti]), "easy", T("النجمة الغائبة", "أين النقطة الناقصة؟", ["الصف الكامل يخدعك.", "ابحث عن فراغ في النمط.", "كل شيء منتظم إلا مكاناً واحداً."], "كان هناك فراغ في النمط."), T("The missing dot", "Where is the missing dot?", ["A full row can fool you.", "Look for a gap in the pattern.", "Everything is regular except one spot."], "There was a gap in the pattern.")


def smallest(rng):
    img, d = canvas((240, 235, 250))
    g = cells(4, 5)
    ti, tj = pick(rng, g)
    for j, row in enumerate(g):
        for i, (x, y) in enumerate(row):
            s = 40 if (i, j) == (ti, tj) else 62
            d.ellipse([x - s, y - s, x + s, y + s], fill=(130, 90, 190))
    return img, norm(*g[tj][ti]), "easy", T("الصغيرة", "أيّ دائرة أصغر من البقية؟", ["قارن الأحجام.", "واحدة فقط أنحف.", "ابحث عن الدائرة التي تترك فراغاً أكبر حولها."], "كانت أصغر بقليل."), T("The small one", "Which circle is smaller than the rest?", ["Compare the sizes.", "Only one is a bit thinner.", "Find the one with more space around it."], "It was slightly smaller.")


def brightest_window(rng):
    img, d = canvas((25, 28, 50))
    g = cells(4, 6, 130, 150)
    ti, tj = pick(rng, g)
    for j, row in enumerate(g):
        for i, (x, y) in enumerate(row):
            on = (i, j) == (ti, tj)
            d.rectangle([x - 45, y - 55, x + 45, y + 55], fill=(255, 235, 150) if on else (70, 78, 110))
    return img, norm(*g[tj][ti]), "easy", T("النافذة المضاءة", "أيّ نافذة مضاءة؟", ["معظم الليل مظلم.", "ابحث عن الدفء بين البرودة.", "نور واحد فقط."], "كانت الوحيدة المضاءة."), T("The lit window", "Which window is lit?", ["Most of the night is dark.", "Look for warmth among the cold.", "Only one light."], "It was the only lit one.")


def mirrored_letter(rng):
    def cell(d, x, y, t, s):
        im = Image.new("L", (160, 160), 0)
        ImageDraw.Draw(im).text((80, 80), "R", fill=255, anchor="mm", font=FONT)
        if t: im = im.transpose(Image.FLIP_LEFT_RIGHT)
        d._image.paste((60, 60, 60), (int(x - 80), int(y - 80)), im)
    img, pos = grid_idea(rng, (250, 248, 240), 4, 5, cell)
    return img, pos, "medium", T("حرف في المرآة", "أيّ حرف معكوس كأنه في مرآة؟", ["انظر إلى اتجاه البطن.", "الساق تبقى مكانها والبطن ينقلب.", "ابحث عن حرف يشير للجهة الأخرى."], "كان الحرف معكوساً أفقياً."), T("Mirror letter", "Which letter is mirrored?", ["Look at which way the bowl faces.", "The leg stays; the bowl flips.", "Find the letter facing the other way."], "It was flipped horizontally.")


def sad_face(rng):
    def cell(d, x, y, t, s):
        d.ellipse([x - s, y - s, x + s, y + s], fill=(255, 215, 90), outline=(120, 90, 20), width=4)
        d.ellipse([x - s * 0.45, y - s * 0.35, x - s * 0.2, y - s * 0.1], fill=(70, 50, 10))
        d.ellipse([x + s * 0.2, y - s * 0.35, x + s * 0.45, y - s * 0.1], fill=(70, 50, 10))
        box = [x - s * 0.5, y + (0.1 if t else -0.15) * s, x + s * 0.5, y + (0.7 if t else 0.55) * s]
        d.arc(box, 200 if t else 20, 340 if t else 160, fill=(70, 50, 10), width=6)
    img, pos = grid_idea(rng, (255, 250, 235), 4, 5, cell)
    return img, pos, "easy", T("وجه حزين", "أيّ وجه لا يبتسم؟", ["ابحث عن الفم.", "قوسه ينحني للأسفل.", "واحد فقط يعبس."], "كان فمه ينحني للأسفل."), T("The sad one", "Which face is not smiling?", ["Look at the mouth.", "Its curve bends downward.", "Only one is frowning."], "Its mouth curved downward.")


def clock_odd(rng):
    def cell(d, x, y, t, s):
        d.ellipse([x - s, y - s, x + s, y + s], fill=(255, 255, 255), outline=(40, 40, 40), width=5)
        a = math.radians(-90 + (60 if t else 0))
        d.line([x, y, x + s * 0.7 * math.cos(a), y + s * 0.7 * math.sin(a)], fill=(200, 40, 40), width=6)
        b = math.radians(-90 + 90)
        d.line([x, y, x + s * 0.45 * math.cos(b), y + s * 0.45 * math.sin(b)], fill=(40, 40, 40), width=8)
    img, pos = grid_idea(rng, (230, 238, 250), 3, 4, cell)
    return img, pos, "medium", T("ساعة شاردة", "أيّ ساعة تشير إلى وقت مختلف؟", ["العقرب الطويل هو المفتاح.", "كلها متشابهة إلا في اتجاه عقرب.", "انظر إلى العقرب الأحمر."], "عقربها الأحمر كان مائلاً."), T("Odd clock", "Which clock shows a different time?", ["The long hand is the key.", "All match except for one hand.", "Watch the red hand."], "Its red hand was tilted.")


def fish_turn(rng):
    def cell(d, x, y, t, s):
        k = -1 if t else 1
        d.ellipse([x - s, y - s * 0.6, x + s, y + s * 0.6], fill=(240, 140, 60))
        d.polygon([(x - k * s, y), (x - k * s * 1.6, y - s * 0.55), (x - k * s * 1.6, y + s * 0.55)], fill=(240, 140, 60))
        d.ellipse([x + k * s * 0.45 - 7, y - 14, x + k * s * 0.45 + 7, y], fill=(30, 30, 30))
    img, pos = grid_idea(rng, (190, 225, 245), 3, 5, cell)
    return img, pos, "easy", T("سمكة عنيدة", "أيّ سمكة تسبح عكس التيار؟", ["الأذناب تدلّ على الاتجاه.", "كلها إلى جهة واحدة إلا واحدة.", "انظر أين العيون."], "كانت تسبح إلى الجهة الأخرى."), T("Stubborn fish", "Which fish swims against the current?", ["The tails show the direction.", "All face one way but one.", "Look where the eyes are."], "It swam the other way.")


def flower_petals(rng):
    def cell(d, x, y, t, s):
        n = 7 if t else 6
        for k in range(n):
            a = 2 * math.pi * k / n
            px, py = x + s * 0.6 * math.cos(a), y + s * 0.6 * math.sin(a)
            d.ellipse([px - s * 0.38, py - s * 0.38, px + s * 0.38, py + s * 0.38], fill=(240, 120, 170))
        d.ellipse([x - s * 0.25, y - s * 0.25, x + s * 0.25, y + s * 0.25], fill=(250, 220, 80))
    img, pos = grid_idea(rng, (230, 245, 225), 4, 5, cell)
    return img, pos, "medium", T("بتلة زائدة", "أيّ زهرة لها بتلات أكثر؟", ["عدّ البتلات في زهرة واحدة.", "كلها ستّ إلا واحدة.", "ابحث عن زهرة أكثر ازدحاماً."], "كان لها سبع بتلات."), T("Extra petal", "Which flower has more petals?", ["Count the petals on one flower.", "All have six but one.", "Look for the more crowded flower."], "It had seven petals.")


def open_door(rng):
    def cell(d, x, y, t, s):
        d.rectangle([x - s * 0.7, y - s, x + s * 0.7, y + s], fill=(40, 25, 15) if t else (150, 100, 60), outline=(70, 45, 25), width=5)
        if not t: d.ellipse([x + s * 0.3, y - 6, x + s * 0.5, y + 14], fill=(240, 200, 80))
    img, pos = grid_idea(rng, (240, 230, 215), 4, 4, cell)
    return img, pos, "easy", T("الباب المفتوح", "أيّ باب مفتوح؟", ["الظلام يسكن خلف واحد.", "لا مقبض في المفتوح.", "ابحث عن الباب الأسود."], "كان مفتوحاً على الظلام."), T("The open door", "Which door is open?", ["Darkness lives behind one.", "The open one shows no knob.", "Look for the black door."], "It was open onto the dark.")


def six_nine(rng):
    def cell(d, x, y, t, s):
        im = Image.new("L", (160, 160), 0)
        ImageDraw.Draw(im).text((80, 80), "6", fill=255, anchor="mm", font=FONT)
        if t: im = im.rotate(180)
        d._image.paste((50, 70, 120), (int(x - 80), int(y - 80)), im)
    img, pos = grid_idea(rng, (250, 245, 235), 4, 5, cell)
    return img, pos, "medium", T("ستة وتسعة", "أيّ رقم ليس ستة؟", ["انظر إلى الدائرة الصغيرة.", "الدائرة في الأعلى لا في الأسفل.", "اقلب الصفحة بعينيك."], "كان تسعة بين الستات."), T("Six and nine", "Which number is not a six?", ["Look at the small loop.", "The loop is on top, not at the bottom.", "Turn the page upside down in your mind."], "It was a nine among the sixes.")


def shadow_side(rng):
    def cell(d, x, y, t, s):
        sx = -s * 0.7 if t else s * 0.7
        d.ellipse([x + sx - s * 0.7, y + s * 0.65, x + sx + s * 0.7, y + s * 0.95], fill=(160, 160, 160))
        d.ellipse([x - s * 0.7, y - s * 0.7, x + s * 0.7, y + s * 0.7], fill=(235, 190, 60))
    img, pos = grid_idea(rng, (245, 245, 245), 3, 5, cell)
    return img, pos, "hard", T("ظل مخالف", "أيّ كرة ظلّها في الجهة الخاطئة؟", ["الضوء يأتي من جهة واحدة.", "الظل يسقط بعيداً عن الضوء.", "انظر إلى جهة الظل في كل كرة."], "ظلها سقط نحو الضوء."), T("Wrong shadow", "Which ball's shadow falls the wrong way?", ["The light comes from one side.", "Shadows fall away from the light.", "Check each ball's shadow side."], "Its shadow fell toward the light.")


def broken_line(rng):
    img, d = canvas((245, 240, 250))
    g = cells(1, 8, 100, 130)
    tj = rng.randrange(1, 7)
    for j, row in enumerate(g):
        x, y = row[0]
        d.line([120, y, 680, y], fill=(90, 80, 160), width=16)
    x, y = g[tj][0]
    d.rectangle([x - 40, y - 12, x + 40, y + 12], fill=(245, 240, 250))
    return img, norm(x, y), "medium", T("الخط المقطوع", "أين انقطع الخط؟", ["كل الخطوط تبدو متصلة.", "انظر إلى المنتصف.", "ابحث عن ثغرة صغيرة."], "كان في خط ثغرة صغيرة."), T("The broken line", "Where is the line broken?", ["All lines seem connected.", "Look near the middle.", "Find a tiny gap."], "One line had a small gap.")


def hidden_ring(rng):
    img, d = canvas((235, 225, 210))
    g = cells(4, 5)
    ti, tj = pick(rng, g)
    for j, row in enumerate(g):
        for i, (x, y) in enumerate(row):
            d.ellipse([x - 55, y - 55, x + 55, y + 55], fill=(200, 100, 70))
            if (i, j) == (ti, tj): d.ellipse([x - 22, y - 22, x + 22, y + 22], fill=(235, 225, 210))
    return img, norm(*g[tj][ti]), "easy", T("ثقب في المنتصف", "أيّ دائرة لها ثقب؟", ["الكل ممتلئ إلا واحدة.", "انظر إلى مراكز الدوائر.", "ابحث عن حلقة بين الأقراص."], "كانت حلقة لا قرصاً."), T("A hole in the middle", "Which circle has a hole?", ["All are solid but one.", "Look at the centers.", "Find a ring among the discs."], "It was a ring, not a disc.")


def stripe_flip(rng):
    def cell(d, x, y, t, s):
        d.rectangle([x - s, y - s, x + s, y + s], fill=(250, 250, 250), outline=(50, 50, 50), width=3)
        for k in range(-3, 4):
            if t: d.line([x - s, y + k * s / 4, x + s, y + k * s / 4], fill=(50, 50, 50), width=7)
            else: d.line([x + k * s / 4, y - s, x + k * s / 4, y + s], fill=(50, 50, 50), width=7)
    img, pos = grid_idea(rng, (235, 235, 245), 4, 5, cell)
    return img, pos, "medium", T("خطوط مقلوبة", "أيّ مربع خطوطه أفقية؟", ["الباقي عمودي.", "انظر إلى اتجاه الخطوط.", "واحد يستلقي."], "كانت خطوطه أفقية."), T("Flipped stripes", "Which square has horizontal stripes?", ["The rest are vertical.", "Look at the stripe direction.", "One lies down."], "Its stripes were horizontal.")


def tiny_star(rng):
    img, d = canvas((20, 22, 45))
    star = rng.choice([(0.3, 0.3), (0.72, 0.62), (0.45, 0.78), (0.2, 0.7)])
    for _ in range(90):
        x, y = rng.uniform(40, 760), rng.uniform(60, 940)
        if math.hypot(x / W - star[0], y / H - star[1]) < 0.1: continue
        r = rng.choice([2, 3, 4])
        d.ellipse([x - r, y - r, x + r, y + r], fill=(200, 205, 230))
    sx, sy = star[0] * W, star[1] * H
    pts = []
    for k in range(10):
        r = 30 if k % 2 == 0 else 13
        a = math.radians(-90 + 36 * k)
        pts.append((sx + r * math.cos(a), sy + r * math.sin(a)))
    d.polygon(pts, fill=(255, 220, 90))
    return img, norm(sx, sy), "medium", T("النجمة الذهبية", "أين النجمة الذهبية؟", ["الكل نقاط إلا واحدة.", "ابحث عن لون دافئ.", "لها خمس رؤوس."], "كانت ذات خمسة رؤوس ذهبية."), T("The gold star", "Where is the golden star?", ["All are dots but one.", "Look for a warm color.", "It has five points."], "It had five golden points.")


def cracked_tile(rng):
    img, d = canvas((225, 230, 235))
    g = cells(4, 5)
    ti, tj = pick(rng, g)
    for j, row in enumerate(g):
        for i, (x, y) in enumerate(row):
            d.rectangle([x - 60, y - 60, x + 60, y + 60], fill=(130, 170, 190), outline=(90, 125, 145), width=3)
            if (i, j) == (ti, tj):
                d.line([x - 50, y - 40, x - 10, y, x - 25, y + 20, x + 30, y + 50], fill=(40, 60, 75), width=4)
    return img, norm(*g[tj][ti]), "medium", T("بلاطة متشققة", "أيّ بلاطة فيها شقّ؟", ["الشق رفيع.", "كلها سليمة إلا واحدة.", "ابحث عن خط متعرّج."], "كان فيها شق متعرّج."), T("Cracked tile", "Which tile has a crack?", ["The crack is thin.", "All are intact but one.", "Look for a jagged line."], "It had a jagged crack.")


IDEAS = [odd_color, odd_shape, arrow_flip, missing_dot, smallest, brightest_window, mirrored_letter, sad_face,
         clock_odd, fish_turn, flower_petals, open_door, six_nine, shadow_side, broken_line, hidden_ring,
         stripe_flip, tiny_star, cracked_tile]


def build(root, start):
    root = Path(root)
    out = []
    for k, idea in enumerate(IDEAS):
        n = start + k
        rng = random.Random(n * 7919)
        img, (x, y), diff, ar, en = idea(rng)
        radius = 0.07
        lvl = {
            "schemaVersion": 1, "id": f"p01_l{n:03d}", "packId": "p01", "order": n, "type": "touch",
            "difficulty": diff, "asset": f"images/pack01/l{n:03d}.webp", "imageAspectRatio": ASPECT,
            "languageDependent": idea in (mirrored_letter, six_nine), "text": {"ar": ar, "en": en},
            "reward": {"coins": 5 if diff == "easy" else 8 if diff == "medium" else 12}, "contentVersion": 1,
            "touch": {"target": {"shape": "circle", "x": x, "y": y, "radius": radius}, "warmRadii": {"near": 0.3, "close": 0.15}},
        }
        (root / "levels/pack01" / f"l{n:03d}.json").write_text(json.dumps(lvl, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        img.save(root / lvl["asset"], "WEBP", quality=70)
        out.append(lvl["id"])
    return out


if __name__ == "__main__":
    print("generated", build(sys.argv[1], int(sys.argv[2])))
