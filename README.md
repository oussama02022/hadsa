# Hadsa | حدسة

لعبة ألغاز بصرية للهواتف Android، بالعربية والإنجليزية. الاسم مؤقت.

> **تعمل على المشروع؟ ابدأ من [`AGENTS.md`](AGENTS.md) ثم [`docs/MASTER_PLAN.md`](docs/MASTER_PLAN.md).**

- الخطة الرئيسية الشاملة: [`docs/MASTER_PLAN.md`](docs/MASTER_PLAN.md)
- سجل التسليم بين الوكلاء: [`docs/HANDOFF.md`](docs/HANDOFF.md)
- فكرة اللعبة: [`docs/GAME_DESIGN.md`](docs/GAME_DESIGN.md)
- صيغة المراحل: [`docs/LEVEL_SCHEMA.md`](docs/LEVEL_SCHEMA.md)
- أنواع الألغاز: [`docs/PUZZLE_TYPES.md`](docs/PUZZLE_TYPES.md)
- خط إنتاج المحتوى: [`docs/CONTENT_PIPELINE.md`](docs/CONTENT_PIPELINE.md)
- خطة البناء: [`docs/BUILD_PLAN.md`](docs/BUILD_PLAN.md)
- سجل الأصول: [`docs/ASSETS.md`](docs/ASSETS.md)

التقنية: Kotlin + Jetpack Compose، Android أصلي.

## فحص المراحل
```
python3 tools/validate_levels/validate_levels.py
python3 -m pytest tools/validate_levels
```
