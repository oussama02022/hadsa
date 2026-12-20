# AGENTS.md — تعليمات لأي وكيل يعمل على حدسة

أنت تعمل على **حدسة | Hadsa**: لعبة ألغاز بصرية وتفكير للهواتف (Android، Kotlin + Jetpack Compose)، بالعربية والإنجليزية، تهدف لأن تصبح لعبة كبيرة بمئات المراحل وأنواع ألغاز متعددة وعمق حقيقي في التصميم.

## اقرأ بهذا الترتيب قبل أي عمل

1. `docs/INDEX.md` — خريطة كل الوثائق (ابدأ منها إن ضعت).
2. `docs/MASTER_PLAN.md` — الخطة الكبرى والمراحل والبوابات. **المرجع الأعلى.**
3. `docs/HANDOFF.md` — المرحلة الحالية، ما قيد العمل، الأسئلة المفتوحة، آخر ما فعله الوكلاء.
4. `docs/BACKLOG.md` — بطاقات المهام التفصيلية بمعايير القبول.
5. `docs/WORKFLOW.md` — كيف نعمل: مسارات، فروع، PR، تعريف الإنجاز.
6. حسب مهمتك:
   - كود: `docs/ARCHITECTURE.md` + `docs/CODE_AUDIT.md` + `docs/TESTING.md`
   - محتوى: `docs/GAME_DEPTH.md` + `docs/CONTENT_PIPELINE.md` + `docs/LEVEL_SCHEMA_V2.md`
   - واجهة: `docs/UX_SPEC.md`
   - فن/صوت: `docs/ART_STYLE.md` + `docs/AUDIO.md` + `docs/ASSETS.md`
   - اقتصاد: `docs/ECONOMY.md`
   - إطلاق: `docs/RELEASE_CHECKLIST.md`
7. `docs/GAME_DESIGN.md` و`docs/LEVEL_SCHEMA.md` — الأصل في الإحساس والبيانات.

## القواعد الصلبة

1. **لا تأخذ شيئاً من لعبة أخرى.** لا صور ولا نصوص ولا أسماء ولا ترتيب مراحل. نستلهم *نوع التفاعل* فقط.
2. **اللعبة لا تقول «أخطأت».** تقول «كم اقتربت». لا عقاب ولا خسارة تقدم. كل نوع لغز يجب أن يعرّف إشارة قرب.
3. **المحتوى في JSON خارج الكود.** المراحل تمر على `tools/validate_levels`.
4. **المنطق النقي في `domain`** بلا اعتماد على Android وبحزمة اختبارات.
5. **الصدق في الحالة.** مفردات الحالة: ⬜ 🔄 🔧 📱 ✅ (في `MASTER_PLAN.md` 15.3). لا تكتب 📱 أو ✅ دون تأكيد المالك أنه جرّب على هاتف.
6. **لغتان متكافئتان.** كل نص بالعربية والإنجليزية، والاتجاه RTL/LTR يعمل.
7. **كل أصل مسجَّل** في `docs/ASSETS.md` بمصدره وترخيصه.
8. **لا أسرار في المستودع.**
9. **لا تتخطَّ البوابات.** لا تبدأ مرحلة قبل عبور بوابة سابقتها.
10. **القرارات الكبرى للمالك** (`docs/DECISIONS.md` قسم المفتوحة): اطرح سؤالاً في `HANDOFF.md` وتابع مهمة لا تعتمد عليه. لا تخمّن.
11. **لا يتجاوز تدقيق الكود:** أخطاء `docs/CODE_AUDIT.md` من الدرجة P1 تُعالج قبل ميزات جديدة.

## كيف تعمل

- اختر **مهمة واحدة** جاهزة من `docs/BACKLOG.md` ضمن المرحلة الحالية وضمن مسارك. اكتب في `HANDOFF.md` أنك أخذتها.
- فرع من `main` الأحدث: `feature/t301-...`، `fix/t110-...`، `content/...`، `art/...`، `docs/...`، `chore/...`.
- خطوات صغيرة، واختبر قبل أن تقول «تم».
- **PR صغير يستهدف `main` مباشرة** (لا PR فوق PR)، بالقالب الموجود في `.github/PULL_REQUEST_TEMPLATE.md`.
- حدّث `BUILD_PLAN.md` و`HANDOFF.md` في نفس الـ PR.
- لا تدمج PR بنفسك إلا إن فُوِّضتَ صراحة.

## أوامر مفيدة

```
python3 tools/validate_levels/validate_levels.py
python3 -m pip install pytest && python3 -m pytest tools/validate_levels -q
gradle testDebugUnitTest      # CI يستعمل gradle 8.11.1؛ لا يوجد gradlew في المستودع بعد (T-121)
gradle assembleDebug
```

إن لم يتوفر Android SDK في بيئتك فاعتمد على GitHub Actions (`.github/workflows/android-ci.yml`) وأرفق رابط التشغيل في الـ PR. **لا تدّعِ أنك شغّلت البناء إن لم تفعل.**

## بنية الكود (مُتحقَّق منها)

`app/src/main/java/app/hadsa/` تضم `domain` (منطق نقي) و`data` (مستودعات المراحل والتقدم) و`ui` (شاشات Compose) والمراحل JSON في `app/src/main/assets/levels/`. التفاصيل والمعمارية المستهدفة في `docs/ARCHITECTURE.md`، ونقاط الضعف الموثّقة في `docs/CODE_AUDIT.md`.

## إن كنت في شك

اقرأ `docs/INDEX.md`، ثم اكتب سؤالاً في `HANDOFF.md`، ثم اختر مهمة لا تعتمد على الجواب.
