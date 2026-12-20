# level_tools

```
python3 tools/level_tools/level_tools.py import p01_l001 my_image.png
python3 tools/level_tools/level_tools.py preview p01_l001 -o /tmp/prev.png
python3 tools/validate_levels/validate_levels.py
```
`import` يحوّل الصورة إلى WebP (ضلع قصير 1080، ≤150KB) ويحدّث JSON. `--no-crop` يرفض النسب غير المسموحة.
`preview` يرسم الهدف والدوائر والهامش لقياس الإحداثيات. بعدها سجّل الصورة في `docs/ASSETS.md`.
