# Hadsa | حدسة

لعبة ألغاز بصرية للهواتف Android، بالعربية والإنجليزية. الاسم مؤقت.

> **تعمل على المشروع؟ ابدأ من [`AGENTS.md`](AGENTS.md) ثم [`docs/INDEX.md`](docs/INDEX.md) ثم [`docs/MASTER_PLAN.md`](docs/MASTER_PLAN.md).**

**أهم الوثائق:**
- الخطة الرئيسية الشاملة: [`docs/MASTER_PLAN.md`](docs/MASTER_PLAN.md)
- المهام التفصيلية: [`docs/BACKLOG.md`](docs/BACKLOG.md) · سجل التسليم: [`docs/HANDOFF.md`](docs/HANDOFF.md)
- تدقيق الكود الحالي: [`docs/CODE_AUDIT.md`](docs/CODE_AUDIT.md) · المعمارية: [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)
- فكرة اللعبة: [`docs/GAME_DESIGN.md`](docs/GAME_DESIGN.md) · العمق: [`docs/GAME_DEPTH.md`](docs/GAME_DEPTH.md)
- صيغة المراحل: [`docs/LEVEL_SCHEMA.md`](docs/LEVEL_SCHEMA.md) · أنواع الألغاز: [`docs/PUZZLE_TYPES.md`](docs/PUZZLE_TYPES.md)
- سير العمل: [`docs/WORKFLOW.md`](docs/WORKFLOW.md) · الاختبار: [`docs/TESTING.md`](docs/TESTING.md)
- القرارات: [`docs/DECISIONS.md`](docs/DECISIONS.md)

التقنية: Kotlin + Jetpack Compose، Android أصلي.

## فحص المراحل
```
python3 tools/validate_levels/validate_levels.py
python3 -m pytest tools/validate_levels
```
