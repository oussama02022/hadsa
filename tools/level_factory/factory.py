"""مصنع مراحل «المس»: كل فكرة دالة ترسم مشهداً حقيقياً بـ PIL وتُرجع موضع الهدف والنصوص.

الاستعمال:  python3 tools/level_factory/factory.py app/src/main/assets <رقم الدفعة>
ينشئ مراحل الدفعة ابتداءً من رقمها الثابت (ملف JSON + صورة WebP لكل مرحلة)، ثم شغّل الفاحص.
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


# ---------- ألغاز «اسحب»: الخانة ترسم ما يساوي رقم العنصر (العناصر تُرقَّم 1..3 في التطبيق) ----------
DRAG_X = (0.2, 0.5, 0.8)


def drag_scene(rng, bg, draw_slot, tray=(225, 225, 230)):
    """draw_slot(d, cx, cy, value) يرسم تمثيل الرقم value (1..3) داخل الخانة. يُرجع الصورة وقائمة القيم."""
    img, d = canvas(bg)
    d.rounded_rectangle([40, 810, 760, 960], radius=40, fill=tray)
    vals = [1, 2, 3]
    rng.shuffle(vals)
    for x, v in zip(DRAG_X, vals):
        cx, cy = x * W, 0.3 * H
        d.ellipse([cx - 95, cy - 95, cx + 95, cy + 95], fill=(255, 255, 255), outline=(120, 120, 140), width=6)
        draw_slot(d, cx, cy, v)
    return img, vals


def drag_spec(vals):
    return {"type": "drag", "items": [{"id": f"i{k}", "startX": DRAG_X[k - 1], "startY": 0.88} for k in (1, 2, 3)],
            "slots": [{"id": f"s{k}", "x": DRAG_X[k], "y": 0.3, "radius": 0.09, "accepts": f"i{v}"} for k, v in enumerate(vals)]}


def drag_arith(rng):
    exprs = {1: ["2-1", "0+1"], 2: ["1+1", "4-2"], 3: ["1+2", "5-2"]}
    def slot(d, cx, cy, v): d.text((cx, cy), rng.choice(exprs[v]), fill=(40, 40, 70), anchor="mm", font=FONT)
    img, vals = drag_scene(rng, (240, 245, 255), slot)
    return img, drag_spec(vals), "easy", T("حساب سريع", "ضع كل رقم في الخانة التي تساوي نتيجتها.", ["حلّ العملية في رأسك.", "الأرقام على الأزرار هي النتائج.", "ابدأ بالعملية الأسهل."], "كل رقم كان نتيجة عملية."), T("Quick math", "Put each number in the slot whose result equals it.", ["Solve each sum in your head.", "The numbers on the tokens are results.", "Start with the easiest one."], "Each number was a result.")


def drag_dice(rng):
    pos = {1: [(0, 0)], 2: [(-30, -30), (30, 30)], 3: [(-34, -34), (0, 0), (34, 34)]}
    def slot(d, cx, cy, v):
        for dx, dy in pos[v]: d.ellipse([cx + dx - 13, cy + dy - 13, cx + dx + 13, cy + dy + 13], fill=(40, 40, 70))
    img, vals = drag_scene(rng, (250, 240, 235), slot)
    return img, drag_spec(vals), "easy", T("نقاط النرد", "ضع كل رقم تحت العدد المطابق من النقاط.", ["عدّ النقاط في كل خانة.", "العدد هو رقم الزر.", "نقطة واحدة هي الأولى."], "عدد النقاط هو الرقم."), T("Dice dots", "Put each number under the matching count of dots.", ["Count the dots in each slot.", "The count is the token's number.", "One dot means the first."], "The dot count was the number.")


def drag_roman(rng):
    names = {1: "I", 2: "II", 3: "III"}
    def slot(d, cx, cy, v): d.text((cx, cy), names[v], fill=(120, 40, 40), anchor="mm", font=FONT)
    img, vals = drag_scene(rng, (245, 238, 225), slot)
    return img, drag_spec(vals), "medium", T("أرقام الرومان", "ضع كل رقم في الخانة المكتوبة بالرومانية.", ["هذه الرموز ليست أرقامنا المعتادة.", "عدّ الخطوط.", "كل خط يساوي واحداً."], "عدد الخطوط هو الرقم."), T("Roman numerals", "Put each number in the slot written in Roman numerals.", ["These symbols aren't our usual digits.", "Count the strokes.", "Each stroke is one."], "The stroke count was the number.")


def drag_bars(rng):
    def slot(d, cx, cy, v):
        h = 30 * v
        d.rectangle([cx - 28, cy + 50 - h, cx + 28, cy + 50], fill=(70, 140, 110))
    img, vals = drag_scene(rng, (232, 245, 238), slot)
    return img, drag_spec(vals), "medium", T("الأعمدة", "رتّب الأرقام: الأقصر أولاً.", ["قارن ارتفاع الأعمدة.", "الأقصر هو الأول.", "الأطول هو الثالث."], "ترتيب الارتفاع هو الرقم."), T("The bars", "Order the numbers: shortest first.", ["Compare the bar heights.", "The shortest is first.", "The tallest is third."], "Height rank was the number.")


def drag_letters(rng):
    names = {1: "A", 2: "B", 3: "C"}
    def slot(d, cx, cy, v): d.text((cx, cy), names[v], fill=(50, 70, 130), anchor="mm", font=FONT)
    img, vals = drag_scene(rng, (238, 238, 252), slot)
    return img, drag_spec(vals), "medium", T("الأبجدية", "ضع كل رقم تحت الحرف الذي ترتيبه مثله.", ["فكّر في ترتيب الحروف.", "الحرف الأول هو الأول.", "A ثم B ثم C."], "ترتيب الحرف في الأبجدية هو الرقم."), T("The alphabet", "Put each number under the letter in the same position.", ["Think about letter order.", "The first letter is first.", "A, then B, then C."], "The letter's position was the number.")


# ---------- ألغاز «اشكّ»: الخيارات الظاهرة كلها خاطئة والجواب في مكان غير متوقع ----------
def doubt_scene(bg, decoys, answer_pos, draw_answer, draw_decoy):
    img, d = canvas(bg)
    for (x, y) in decoys: draw_decoy(d, x * W, y * H)
    draw_answer(d, answer_pos[0] * W, answer_pos[1] * H)
    return img


# نصوص تلميح الفخ لمفتاح "all_wrong" التي يولّدها المصنع (T-218)؛ تُكتب في text.<lang>.nudges.
NUDGES = {
    "all_wrong": {
        "ar": "كل الخيارات هنا خاطئة. ابحث خارجها.",
        "en": "Every option here is wrong. Look beyond them.",
    },
}


def doubt_spec(decoys, ans, r_decoy=0.1, r_ans=0.07):
    return {"type": "doubt", "decoys": [{"x": x, "y": y, "radius": r_decoy, "nudge": "all_wrong"} for x, y in decoys],
            "answer": {"shape": "circle", "x": ans[0], "y": ans[1], "radius": r_ans}}


def doubt_red_button(rng):
    ans = rng.choice([(0.88, 0.1), (0.12, 0.92), (0.9, 0.9)])
    decoys = [(0.3, 0.3), (0.7, 0.3), (0.5, 0.6)]
    img = doubt_scene((235, 235, 240), decoys, ans,
                      lambda d, x, y: d.ellipse([x - 24, y - 24, x + 24, y + 24], fill=(220, 40, 40)),
                      lambda d, x, y: d.ellipse([x - 90, y - 90, x + 90, y + 90], fill=(90, 100, 120)))
    return img, doubt_spec(decoys, ans), "medium", T("الزر الأحمر", "اضغط الزر الأحمر.", ["الأزرار الكبيرة ليست حمراء.", "هل نظرتَ إلى الزوايا؟", "الأحمر صغير جداً."], "الزر الأحمر كان صغيراً في الزاوية."), T("The red button", "Press the red button.", ["The big buttons aren't red.", "Did you look at the corners?", "The red one is very small."], "The red button was tiny, in a corner.")


def doubt_sun(rng):
    ans = rng.choice([(0.9, 0.9), (0.1, 0.92)])
    decoys = [(0.5, 0.35)]
    img = doubt_scene((15, 20, 50), decoys, ans,
                      lambda d, x, y: (d.ellipse([x - 30, y - 30, x + 30, y + 30], fill=(255, 200, 40))),
                      lambda d, x, y: d.ellipse([x - 120, y - 120, x + 120, y + 120], fill=(235, 235, 220)))
    return img, doubt_spec(decoys, ans, 0.15), "medium", T("أين الشمس؟", "اضغط على الشمس.", ["هذا القرص الكبير ليس هي.", "الليل يخفي الدفء.", "ابحث عن لون ذهبي صغير."], "الشمس كانت صغيرة عند الحافة، والقرص الكبير قمر."), T("Where is the sun?", "Touch the sun.", ["That big disc isn't it.", "Night hides the warmth.", "Look for a small golden color."], "The sun was small at the edge; the big disc was the moon.")


def doubt_exit(rng):
    ans = rng.choice([(0.9, 0.08), (0.1, 0.08)])
    decoys = [(0.25, 0.55), (0.5, 0.55), (0.75, 0.55)]
    def door(d, x, y):
        d.rectangle([x - 70, y - 130, x + 70, y + 130], fill=(150, 100, 60), outline=(60, 40, 25), width=6)
        d.rectangle([x - 20, y - 15, x + 20, y + 15], fill=(60, 60, 60))
    def sign(d, x, y):
        d.rectangle([x - 45, y - 28, x + 45, y + 28], fill=(40, 170, 90))
        d.polygon([(x - 15, y - 14), (x + 20, y), (x - 15, y + 14)], fill=(255, 255, 255))
    img = doubt_scene((235, 228, 215), decoys, ans, sign, door)
    return img, doubt_spec(decoys, ans, 0.1, 0.07), "medium", T("المخرج", "اضغط على المخرج.", ["الأبواب كلها مقفلة.", "ابحث عن لافتة.", "اللافتة أعلى الجدار."], "المخرج كان لافتة خضراء في الأعلى."), T("The exit", "Touch the exit.", ["The doors are all locked.", "Look for a sign.", "The sign is high on the wall."], "The exit was a green sign up high.")


def doubt_green(rng):
    ans = rng.choice([(0.88, 0.9), (0.1, 0.1)])
    decoys = [(0.3, 0.3), (0.7, 0.3), (0.3, 0.65), (0.7, 0.65)]
    cols = [(220, 60, 60), (70, 110, 220)]
    img = doubt_scene((250, 245, 235), decoys, ans,
                      lambda d, x, y: d.ellipse([x - 22, y - 22, x + 22, y + 22], fill=(40, 180, 80)),
                      lambda d, x, y: d.ellipse([x - 75, y - 75, x + 75, y + 75], fill=rng.choice(cols)))
    return img, doubt_spec(decoys, ans, 0.09), "easy", T("النقطة الخضراء", "اضغط على الدائرة الخضراء.", ["الدوائر الكبيرة ليست خضراء.", "الأخضر صغير.", "انظر إلى الأطراف."], "الدائرة الخضراء كانت صغيرة عند الطرف."), T("The green dot", "Touch the green circle.", ["The big circles aren't green.", "The green one is small.", "Look at the edges."], "The green circle was small, at the edge.")


def doubt_even(rng):
    ans = rng.choice([(0.88, 0.9), (0.12, 0.9)])
    decoys = [(0.25, 0.3), (0.75, 0.3), (0.25, 0.6), (0.75, 0.6)]
    nums = iter(["1", "3", "5", "7"])
    img = doubt_scene((240, 240, 250), decoys, ans,
                      lambda d, x, y: d.text((x, y), "8", fill=(200, 60, 60), anchor="mm", font=ImageFont.load_default(size=44)),
                      lambda d, x, y: d.text((x, y), next(nums), fill=(60, 60, 110), anchor="mm", font=ImageFont.load_default(size=150)))
    return img, doubt_spec(decoys, ans, 0.1), "hard", T("الزوجي الوحيد", "اضغط على الرقم الزوجي.", ["الأرقام الكبيرة كلها فردية.", "ابحث عن رقم صغير.", "هل تذكر 8؟"], "الرقم الزوجي كان صغيراً في الزاوية."), T("The only even", "Touch the even number.", ["The big numbers are all odd.", "Look for a small number.", "Do you remember 8?"], "The even number was small, in a corner.")


# ترتيب الدفعة 1 (المراحل 11–30): لمس/سحب/شكّ بالتناوب كي لا يتجاور نوعان متشابهان.
IDEAS = [odd_color, drag_arith, odd_shape, doubt_red_button, arrow_flip, drag_dice, missing_dot, doubt_sun,
         smallest, drag_roman, brightest_window, doubt_exit, mirrored_letter, drag_bars, sad_face, doubt_green,
         clock_odd, drag_letters, fish_turn, doubt_even]
# أفكار «المس» جاهزة للدفعة التالية (تحتاج أفكار سحب/شكّ تفصل بينها):


# ================= الدفعة 2 =================
def tilted_square(rng):
    def cell(d, x, y, t, s):
        ang = math.radians(14 if t else 0)
        pts = [(x + s * math.hypot(1, 1) * math.cos(ang + math.radians(45 + 90 * k)), y + s * math.hypot(1, 1) * math.sin(ang + math.radians(45 + 90 * k))) for k in range(4)]
        d.polygon(pts, fill=(90, 150, 120))
    img, pos = grid_idea(rng, (240, 248, 242), 4, 5, cell)
    return img, pos, "medium", T("مربع مائل", "أيّ مربع مائل قليلاً؟", ["الحواف المستقيمة تخدع العين.", "انظر إلى أضلاع الأعلى.", "واحد فقط ليس مستقيماً."], "كان مائلاً بزاوية صغيرة."), T("Tilted square", "Which square is tilted a little?", ["Straight edges can fool the eye.", "Look at the top edges.", "Only one isn't upright."], "It was tilted by a small angle.")


def dot_count(rng):
    img, d = canvas((245, 240, 250))
    g = cells(3, 4, 120, 140)
    ti, tj = pick(rng, g)
    for j, row in enumerate(g):
        for i, (x, y) in enumerate(row):
            n = 7 if (i, j) == (ti, tj) else 6
            spots = [(-40, -40), (40, -40), (-40, 0), (40, 0), (-40, 40), (40, 40), (0, 0)][:n] if n == 7 else [(-40, -40), (40, -40), (-40, 0), (40, 0), (-40, 40), (40, 40)]
            for dx, dy in spots: d.ellipse([x + dx - 12, y + dy - 12, x + dx + 12, y + dy + 12], fill=(140, 80, 190))
    return img, norm(*g[tj][ti]), "hard", T("نقطة زائدة", "أيّ مجموعة فيها نقاط أكثر؟", ["عدّ نقاط مجموعة واحدة أولاً.", "كل المجموعات ستّ نقاط إلا واحدة.", "ابحث عن نقطة في المنتصف."], "كان في وسطها نقطة زائدة."), T("One extra dot", "Which group has more dots?", ["Count one group first.", "All have six dots but one.", "Look for a dot in the middle."], "It had an extra dot in the middle.")


def drag_stars(rng):
    def star(d, x, y, r=17):
        pts = []
        for k in range(10):
            rr = r if k % 2 == 0 else r * 0.45
            a = math.radians(-90 + 36 * k)
            pts.append((x + rr * math.cos(a), y + rr * math.sin(a)))
        d.polygon(pts, fill=(240, 180, 40))
    layout = {1: [(0, 0)], 2: [(-30, 0), (30, 0)], 3: [(-34, 20), (34, 20), (0, -30)]}
    def slot(d, cx, cy, v):
        for dx, dy in layout[v]: star(d, cx + dx, cy + dy)
    img, vals = drag_scene(rng, (28, 32, 62), slot, (60, 66, 110))
    return img, drag_spec(vals), "easy", T("عدّ النجوم", "ضع كل رقم تحت عدد النجوم المطابق.", ["عدّ النجوم في كل دائرة.", "العدد هو رقم الزر.", "نجمة واحدة تعني الأول."], "عدد النجوم هو الرقم."), T("Count the stars", "Put each number under the matching count of stars.", ["Count the stars in each circle.", "The count is the token's number.", "One star means the first."], "The star count was the number.")


def drag_clock(rng):
    def slot(d, cx, cy, v):
        r = 70
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=(60, 60, 60), width=4)
        for k in range(12):
            a = math.radians(30 * k)
            d.line([cx + (r - 10) * math.sin(a), cy - (r - 10) * math.cos(a), cx + r * math.sin(a), cy - r * math.cos(a)], fill=(60, 60, 60), width=3)
        a = math.radians(30 * v)
        d.line([cx, cy, cx + r * 0.5 * math.sin(a), cy - r * 0.5 * math.cos(a)], fill=(200, 40, 40), width=8)
        d.line([cx, cy, cx, cy - r * 0.85], fill=(60, 60, 60), width=5)
    img, vals = drag_scene(rng, (248, 244, 232), slot)
    return img, drag_spec(vals), "medium", T("الساعة", "ضع كل رقم تحت الساعة التي تشير إليه.", ["العقرب الأقصر يشير إلى الساعة.", "العقرب الطويل على الاثني عشر.", "الأحمر هو عقرب الساعات."], "العقرب الأحمر كان يشير إلى الرقم."), T("The clock", "Put each number under the clock showing that hour.", ["The short hand shows the hour.", "The long hand points to twelve.", "The red one is the hour hand."], "The red hand pointed to the number.")


def drag_pie(rng):
    def slot(d, cx, cy, v):
        r = 62
        for k in range(3):
            fill = (230, 120, 70) if k < v else (235, 235, 235)
            d.pieslice([cx - r, cy - r, cx + r, cy + r], -90 + 120 * k, 30 + 120 * k, fill=fill, outline=(90, 60, 40), width=4)
    img, vals = drag_scene(rng, (252, 240, 232), slot)
    return img, drag_spec(vals), "easy", T("قطع الفطيرة", "ضع كل رقم تحت عدد القطع الملوّنة.", ["الفطيرة مقسومة إلى ثلاث.", "عدّ القطع البرتقالية.", "قطعة ملوّنة واحدة تعني الأول."], "القطع الملوّنة كانت الرقم."), T("Pie slices", "Put each number under the matching count of colored slices.", ["The pie is split into three.", "Count the orange slices.", "One colored slice means the first."], "The colored slices were the number.")


def drag_binary(rng):
    bits = {1: (0, 0, 1), 2: (0, 1, 0), 3: (0, 1, 1)}
    def slot(d, cx, cy, v):
        for k, b in enumerate(bits[v]):
            x = cx + (k - 1) * 48
            d.ellipse([x - 17, cy - 17, x + 17, cy + 17], fill=(50, 60, 90) if b else (255, 255, 255), outline=(50, 60, 90), width=4)
    img, vals = drag_scene(rng, (232, 236, 250), slot)
    return img, drag_spec(vals), "hard", T("اللغة الثنائية", "الدوائر المظلمة تعني واحداً. ضع كل رقم في موضعه.", ["الدائرة اليمنى تساوي 1.", "الدائرة التي تليها تساوي 2.", "اجمع الدوائر المظلمة."], "كل دائرة مظلمة لها قيمة، والمجموع هو الرقم."), T("Binary", "Dark circles mean one. Put each number in its place.", ["The right circle is worth 1.", "The next one is worth 2.", "Add up the dark circles."], "Each dark circle had a value; the sum was the number.")


def doubt_key(rng):
    ans = rng.choice([(0.5, 0.62), (0.3, 0.8), (0.72, 0.78)])
    decoys = [(0.25, 0.25), (0.5, 0.25), (0.75, 0.25)]
    def lock(d, x, y):
        d.rectangle([x - 60, y - 40, x + 60, y + 60], fill=(70, 70, 90))
        d.arc([x - 40, y - 100, x + 40, y - 10], 180, 360, fill=(70, 70, 90), width=14)
    def key(d, x, y):
        c = (212, 202, 188)
        d.ellipse([x - 40, y - 18, x - 4, y + 18], outline=c, width=7)
        d.line([x - 4, y, x + 50, y], fill=c, width=7)
        d.line([x + 36, y, x + 36, y + 20], fill=c, width=7)
    img = doubt_scene((222, 212, 198), decoys, ans, key, lock)
    return img, doubt_spec(decoys, ans, 0.1, 0.08), "hard", T("المفتاح المتخفّي", "اضغط على المفتاح.", ["الأقفال كلها بلا مفاتيح.", "المفتاح بلون الجدار تقريباً.", "حدّق في المساحة الفارغة."], "المفتاح كان بلون الجدار تقريباً."), T("The camouflaged key", "Touch the key.", ["The locks all lack keys.", "The key is almost the wall's color.", "Stare at the empty space."], "The key was almost the wall's color.")


def doubt_big_circle(rng):
    decoys = [(0.25, 0.3), (0.5, 0.55), (0.3, 0.8)]
    img, d = canvas((235, 245, 240))
    for x, y in decoys: d.ellipse([x * W - 85, y * H - 85, x * W + 85, y * H + 85], fill=(80, 150, 130))
    d.ellipse([W - 90, 500 - 380, W + 670, 500 + 380], fill=(60, 110, 170))
    return img, doubt_spec(decoys, (0.92, 0.5), 0.1, 0.06), "hard", T("الأكبر حقاً", "اضغط على أكبر دائرة.", ["الدوائر الظاهرة ليست الأكبر.", "الأكبر لا تتسع لها الصفحة.", "انظر إلى الحافة."], "الدائرة الأكبر كانت تخرج من الحافة."), T("Truly biggest", "Touch the biggest circle.", ["The visible circles aren't the biggest.", "The biggest doesn't fit on the page.", "Look at the edge."], "The biggest circle ran off the edge.")


def doubt_hill_flag(rng):
    decoys = [(0.25, 0.6), (0.5, 0.45), (0.78, 0.65)]
    img, d = canvas((200, 225, 245))
    d.polygon([(0, 1000), (150, 560), (330, 1000)], fill=(110, 160, 100))
    d.polygon([(250, 1000), (400, 470), (550, 1000)], fill=(95, 145, 90))
    d.polygon([(480, 1000), (620, 600), (800, 1000)], fill=(110, 160, 100))
    d.polygon([(0, 1000), (0, 120), (110, 160), (170, 1000)], fill=(110, 160, 100)) if False else None
    d.line([90, 120, 90, 200], fill=(70, 70, 70), width=5)
    d.polygon([(90, 120), (140, 140), (90, 160)], fill=(220, 50, 50))
    return img, doubt_spec(decoys, (0.11, 0.16), 0.1, 0.07), "medium", T("أعلى نقطة", "اضغط على أعلى نقطة في الصورة.", ["الجبال الثلاثة ليست الأعلى.", "ما يرتفع فوقها صغير.", "ابحث عن راية."], "أعلى نقطة كانت راية فوق كل شيء."), T("The highest point", "Touch the highest point in the picture.", ["The three hills aren't the highest.", "What rises above them is small.", "Look for a flag."], "The highest point was a flag above everything.")


def doubt_negative(rng):
    decoys = [(0.25, 0.3), (0.75, 0.3), (0.5, 0.58)]
    nums = iter(["5", "3", "8"])
    ans = rng.choice([(0.12, 0.9), (0.88, 0.9)])
    img = doubt_scene((250, 245, 232), decoys, ans,
                      lambda d, x, y: d.text((x, y), "-1", fill=(40, 90, 160), anchor="mm", font=ImageFont.load_default(size=50)),
                      lambda d, x, y: d.text((x, y), next(nums), fill=(120, 60, 50), anchor="mm", font=ImageFont.load_default(size=170)))
    return img, doubt_spec(decoys, ans, 0.1), "hard", T("الأصغر", "اضغط على أصغر رقم.", ["الأرقام الكبيرة موجبة.", "هل يوجد ما هو أقل من الصفر؟", "ابحث عن علامة ناقص."], "الأصغر كان الرقم السالب الصغير."), T("The smallest", "Touch the smallest number.", ["The big numbers are positive.", "Is anything below zero?", "Look for a minus sign."], "The smallest was the small negative number.")


def doubt_window(rng):
    decoys = [(0.22, 0.65), (0.5, 0.7), (0.78, 0.65)]
    img, d = canvas((28, 30, 44))
    for x, y in decoys:
        d.line([x * W, y * H - 160, x * W, y * H - 40], fill=(120, 120, 130), width=6)
        d.polygon([(x * W - 60, y * H - 40), (x * W + 60, y * H - 40), (x * W + 35, y * H - 100), (x * W - 35, y * H - 100)], fill=(70, 70, 85))
        d.rectangle([x * W - 8, y * H - 40, x * W + 8, y * H + 60], fill=(70, 70, 85))
    wx, wy = 0.82, 0.14
    d.rectangle([wx * W - 80, wy * H - 90, wx * W + 80, wy * H + 90], fill=(255, 235, 150), outline=(90, 70, 50), width=8)
    d.rectangle([wx * W - 80, wy * H - 90, wx * W - 25, wy * H + 90], fill=(120, 40, 60))
    return img, doubt_spec(decoys, (wx, wy), 0.11, 0.1), "medium", T("الغرفة المظلمة", "أضئ الغرفة.", ["المصابيح لا تستجيب.", "هل يوجد نور من مصدر آخر؟", "ابحث عن ستارة."], "النافذة كانت وراء الستارة، فالضوء من خارج الغرفة."), T("The dark room", "Light up the room.", ["The lamps don't respond.", "Is there light from another source?", "Look for a curtain."], "The window was behind the curtain: the light came from outside.")


IDEAS_BATCH2 = [flower_petals, drag_stars, open_door, doubt_key, six_nine, drag_clock, shadow_side, doubt_big_circle,
                broken_line, drag_pie, hidden_ring, doubt_hill_flag, stripe_flip, drag_binary, tiny_star, doubt_negative,
                cracked_tile, doubt_window, tilted_square]
POOL_TOUCH_NEXT = [dot_count]
BATCHES = {"1": (11, IDEAS), "2": (31, IDEAS_BATCH2)}


def register_in_manifest(root, ids, pack_id="p01"):
    """يضيف معرّفات المراحل الجديدة إلى آخر فصل للحزمة في levels/manifest.json (T-120).
    آمن لإعادة التشغيل: ما كان مذكوراً لا يُكرَّر. يرجع المعرّفات التي أُضيفت فعلاً."""
    path = Path(root) / "levels/manifest.json"
    manifest = json.loads(path.read_text(encoding="utf-8"))
    chapters = [c for c in manifest["chapters"] if c["packId"] == pack_id]
    if not chapters:
        raise SystemExit(f"لا فصل للحزمة {pack_id} في الفهرس؛ أضف فصلاً يدوياً أولاً")
    chapter = max(chapters, key=lambda c: c["order"])
    known = {lid for c in manifest["chapters"] for lid in c["levels"]}
    added = [lid for lid in ids if lid not in known]
    chapter["levels"].extend(added)
    path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return added


def build(root, start, ideas):
    root = Path(root)
    out = []
    for k, idea in enumerate(ideas):
        n = start + k
        rng = random.Random(n * 7919)
        img, spec, diff, ar, en = idea(rng)
        if not isinstance(spec, dict):
            x, y = spec
            spec = {"type": "touch", "x": x, "y": y}
        kind = spec["type"]
        lvl = {
            "schemaVersion": 1, "id": f"p01_l{n:03d}", "packId": "p01", "order": n, "type": kind,
            "difficulty": diff, "asset": f"images/pack01/l{n:03d}.webp", "imageAspectRatio": ASPECT,
            "languageDependent": idea in (mirrored_letter, six_nine, drag_arith, drag_roman, drag_letters),
            "text": {"ar": ar, "en": en},
            "reward": {"coins": 5 if diff == "easy" else 8 if diff == "medium" else 12}, "contentVersion": 1,
        }
        if kind == "doubt":
            for lang in ("ar", "en"):
                lvl["text"][lang] = dict(lvl["text"][lang])
                lvl["text"][lang]["nudges"] = {
                    k: NUDGES[k][lang] for k in sorted({d["nudge"] for d in spec["decoys"]})
                }
        if kind == "touch":
            lvl["touch"] = {"target": {"shape": "circle", "x": spec["x"], "y": spec["y"], "radius": 0.07},
                            "warmRadii": {"near": 0.3, "close": 0.15}}
        elif kind == "drag":
            lvl["drag"] = {"items": spec["items"], "slots": spec["slots"]}
        else:
            lvl["doubt"] = {"decoys": spec["decoys"], "answer": spec["answer"]}
        (root / "levels/pack01" / f"l{n:03d}.json").write_text(json.dumps(lvl, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        img.save(root / lvl["asset"], "WEBP", quality=70)
        out.append(lvl["id"])
    register_in_manifest(root, out)
    return out


if __name__ == "__main__":
    # python3 factory.py app/src/main/assets 2   ← رقم الدفعة؛ كل دفعة تبدأ من رقمها الثابت في BATCHES
    start, ideas = BATCHES[sys.argv[2]]
    print("generated", build(sys.argv[1], start, ideas))
