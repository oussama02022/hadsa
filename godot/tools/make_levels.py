#!/usr/bin/env python3
"""يولّد godot/data/levels.json: يضع كل كلمة على مسار متجاور داخل الشبكة، ثم يملأ الباقي بحروف.
البذرة ثابتة فيخرج الملف نفسه كل مرة. شغّله: python3 godot/tools/make_levels.py"""
import json, random, pathlib

# (العالم، [(عمود، صف، كلمات)])
WORLDS = [
 ("الشاطئ", [
  (3, 3, ["بحر", "رمل"]),
  (3, 3, ["موج", "سمك", "صدف"]),
  (3, 3, ["شمس", "ملح", "نخل"]),
  (3, 4, ["قارب", "صخر", "ريح"]),
  (3, 4, ["مرسى", "شاطئ", "غيم"]),
  (4, 4, ["بحر", "قمر", "نجم", "سفن"]),
 ]),
 ("الغابة", [
  (3, 3, ["شجر", "ورق"]),
  (3, 3, ["غصن", "ثمر", "عشب"]),
  (3, 4, ["زهر", "طير", "نهر", "جذر"]),
  (3, 4, ["ذئب", "نمر", "فهد", "قرد"]),
  (4, 4, ["ورد", "ندى", "تين", "عنب"]),
  (4, 4, ["جبل", "سهل", "غار", "كهف"]),
 ]),
 ("المدينة", [
  (3, 3, ["بيت", "باب"]),
  (3, 3, ["سقف", "جسر", "سور"]),
  (3, 4, ["برج", "ضوء", "شمع", "درب"]),
  (3, 4, ["سوق", "خبز", "لبن", "جبن"]),
  (4, 4, ["مطر", "برد", "ثلج", "رعد"]),
  (4, 4, ["قطار", "سيف", "كتب", "قلم"]),
 ]),
]
FILL = list("ابتحدرسعفقكلمنهوي")

def nbrs(i, cols, rows):
    r, c = divmod(i, cols)
    for dr in (-1, 0, 1):
        for dc in (-1, 0, 1):
            if (dr or dc) and 0 <= r+dr < rows and 0 <= c+dc < cols:
                yield (r+dr)*cols + c+dc

def place(words, cols, rows, rng):
    for _ in range(4000):
        grid = [None]*(cols*rows)
        ok = True
        for w in sorted(words, key=lambda x: -len(x)):
            def dfs(pos, idx, used):
                if pos == len(w): return used
                for n in ([idx] if pos == 0 else [m for m in nbrs(idx, cols, rows) if m not in used and grid[m] is None]):
                    if pos == 0 and grid[n] is not None: continue
                    r = dfs(pos+1, n, used+[n])
                    if r: return r
                return None
            starts = [i for i in range(cols*rows) if grid[i] is None]
            rng.shuffle(starts)
            path = None
            for s in starts:
                p = dfs_rand(w, s, grid, cols, rows, rng)
                if p: path = p; break
            if not path: ok = False; break
            for ch, i in zip(w, path): grid[i] = ch
        if ok:
            for i in range(len(grid)):
                if grid[i] is None: grid[i] = rng.choice(FILL)
            return grid
    raise SystemExit("تعذّر وضع " + str(words))

def dfs_rand(w, s, grid, cols, rows, rng):
    def go(pos, idx, used):
        if pos == len(w): return used
        cand = [m for m in nbrs(idx, cols, rows) if m not in used and grid[m] is None]
        rng.shuffle(cand)
        for n in cand:
            r = go(pos+1, n, used+[n])
            if r: return r
        return None
    return go(1, s, [s])

def findable(letters, cols, rows, w):
    def go(pos, idx, used):
        if letters[idx] != w[pos]: return False
        if pos == len(w)-1: return True
        return any(go(pos+1, n, used+[idx]) for n in nbrs(idx, cols, rows) if n not in used and n not in [idx])
    return any(go(0, s, []) for s in range(len(letters)))

SEED = [w.strip() for w in open(pathlib.Path(__file__).resolve().parent / "seed_words.txt", encoding="utf-8")
        if w.strip() and not w.startswith("#")]
SEED = sorted(set(w for w in SEED if 3 <= len(w) <= 5))

rng = random.Random(2026)
out = {"worlds": [], "levels": []}
n = 0
for wi, (wname, lv) in enumerate(WORLDS):
    out["worlds"].append({"name": wname, "first": n + 1, "count": len(lv)})
    for cols, rows, words in lv:
        words = [w for w in words if w]
        assert len(set(words)) == len(words), words
        assert sum(map(len, words)) <= cols*rows, words
        grid = place(words, cols, rows, rng)
        for w in words:
            assert findable(grid, cols, rows, w), w
        n += 1
        bonus = [w for w in SEED if w not in words and len(w) <= len(grid) and findable(grid, cols, rows, w)]
        bonus = bonus[:6]
        out["levels"].append({"id": n, "world": wi, "cols": cols, "rows": rows,
                              "letters": grid, "targets": words, "bonus": bonus})
p = pathlib.Path(__file__).resolve().parent.parent / "data" / "levels.json"
p.write_text(json.dumps(out, ensure_ascii=False, indent=1), encoding="utf-8")
print("levels:", n)
