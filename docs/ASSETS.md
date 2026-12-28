# سجل الأصول (Assets)

كل صورة أو صوت يدخل المشروع يُسجَّل هنا بمصدره وترخيصه. لا أصول من «ضربة معلم» أو أي لعبة أخرى، ولا صور من نتائج بحث عشوائية.

| الملف | الوصف | المصدر | الترخيص | الحالة |
|---|---|---|---|---|
| `app/src/test/fixtures/images/pack01/*` (49 صورة PLACEHOLDER) | ألوان مسطّحة مع كتابة PLACEHOLDER | مولَّدة برمجياً بـ PIL | مُلك المشروع | **سُحبت من اللعبة (2026-12-23 بقرار المالك)؛ ثوابت اختبار فقط، لا تُشحن في التطبيق** |

## أصول الواجهة (art/)

> قرار المالك (2026-12-22): مصدر هذه الأصول يُرفع إلى المستودع في `art/source/` (يتجاوز بند «ملفات المصدر لا تُرفع» في `ART_STYLE.md` لأنها واجهة لا مشاهد ألغاز، وحجمها 35MB مقبول). التفاصيل في `art/README.md` و`art/manifest.json`.

| الملفات | المصدر | الترخيص | الحالة |
|---|---|---|---|
| `art/source/*.png` (33 أصلاً: الدماغ، النظارة، العينان، البؤبؤ، اليد، اللمبتان، علامتا الاستفهام والتعجب، اللوحة الخشبية، الشعار، العدسة، الأزرار، شريط التقدم، الأيقونات، الأغراض، الخلفيتان) | مولَّدة بـ ChatGPT (توليد الصور، نسخة 2026-12) بتعليمات المالك؛ نص التعليمات الكامل في محادثة المشروع (22 ديسمبر 2026) | شروط خدمة OpenAI: المخرجات ملك المستخدم بحسب الشروط وقت التوليد. **المالك يتحقق من الشروط الحالية قبل النشر العام** (لم أتحقق من الرابط) | مُستلمة. حالة الفن: مرشّحة نهائية، بانتظار موافقة المالك على الأسلوب (D2) |
| `art/source/btn_orange.png`, `btn_blue.png` | مشتقتان برمجياً من `btn_green.png` بتدوير اللون (`tools/art_pipeline`) | مُلك المشروع | مؤقتتان، تُستبدلان بأصل أصلي إن توفر |
| `art/source/hand_point.png`, `bulb_on.png` | كما فوق + إزالة رقعة شطرنج مخبوزة برمجياً | كما فوق | قد تحتاج تنظيف حواف |
| `art/library/**` (83 ملفاً: قفل، صح، أزرار، لوحات، صندوق، عملات، احتفال، شارات ×6، شارات فصول ×5، أفواه ×4، حواجب، وضعيات الشخصية، خلفيات الفصول B-01…B-05 + بديل سوق، أيقونة التطبيق، رسم المتجر) | مولَّدة بـ ChatGPT بنصوص `docs/ART_PROMPTS.md` (القسم A وB-01) وسلّمها المالك 2026-12-22؛ نظّفتها وقسّمتها دون تغيير الرسم (انظر `art/library/README.md`) | شروط OpenAI وقت التوليد؛ **المالك يتحقق قبل النشر العام** (لم أتحقق) | مُستلمة وغير مركَّبة في التطبيق؛ الأصول الثلاثة المرفوضة أُعيد توليدها وأُضيفت (توهج، عُقد خريطة، نجمة ذهبية) في 2026-12-23 |
| `art/library/props/**` (104 غرضاً شفافاً من P-01…P-09)، `art/library/ui/emblem_{scales,phone,lab,clock,mirror}.png`، `stars_*_row`، `node_*_plain/orange/green_star`، `map_path_dots_s`، `mascot/pose_sleep_cloud` و`brow_*` (8)، `bg/{bg_alley_stone_night,bg_phone_inside,bg_lab,bg_lab_alt,bg_clock_workshop,bg_mirror_hall}.webp` | مولَّدة بـ ChatGPT بنصوص `docs/ART_PROMPTS.md` وملف التصحيحات (2026-12-23)؛ أُزيلت الماجنتا بـ `tools/art_pipeline/library_ingest.py` دون تغيير الرسم | شروط OpenAI وقت التوليد؛ **المالك يتحقق قبل النشر العام** (لم أتحقق) | مُستلمة ومركّبة في المستودع، **لم تُستعمل في اللعبة بعد ولم تُرَ على هاتف** |
| `art/reference/*.webp` | لقطات تصميم مرجعية من المالك (ناتجة عن ChatGPT) | للمرجع الداخلي فقط، لا تدخل التطبيق | مرجع |
| `app/src/main/res/drawable-nodpi/art_*.webp` (35) | مصغّرات مُصدَّرة من `art/source` بـ `art_pipeline.py export` | تبعٌ لمصدرها | تدخل الـ APK |
| `art/library/props/` — P-10…P-14 (28 قصاصة) + `_sheets/` (5 أوراق أصلية) | مولَّدة بـ ChatGPT من `docs/ART_PROMPTS_FRESH_CHAT.md` (P-14 ورقة إضافية جاءت بلا طلب)، سلّمها المالك 2026-12-23؛ قصصتُها آلياً (إزالة ماجنتا) دون تغيير الرسم | شروط OpenAI وقت التوليد؛ **المالك يتحقق قبل النشر العام** (لم أتحقق) | مُستلمة وغير مركَّبة في التطبيق |
| `art/library/props/glass_empty.webp` + `prop_glass_empty.webp` | مشتق برمجياً من `glass_green.webp` بـ `tools/art_pipeline/derive_glass_empty.py` (يمدّد صف الزجاج فوق السائل مكان السائل الأخضر) | تبعٌ لمصدره | يدخل الـ APK (مرحلة الكأس) |


> **أُضيفت 2026-12-25:** `twemoji` (CC BY 4.0، 1386 رمزاً: حيوانات وكتب ولوحات وأغراض). أُخذت من `jdecked/twemoji` عبر GitHub (الوحيد المتاح للوكلاء من الشبكة؛ kenney.nl وraw.githubusercontent محجوبان). تلزم الإشارة لها في شاشة «الشكر» عند أول استعمال.

## مكتبات جاهزة (art/library/vendor، 2026-12-24)

أرسلها المالك وأُدخلت كما هي (بعد حذف الأصوات والملفات غير الصورية). التفاصيل والأعداد والرخص في `art/library/vendor/README.md`. **لا تُشحن في التطبيق**؛ يدخل فقط ما صُدِّر بـ `vendor_catalog.py export` (ملفات `vendor_*.webp`) ويُسجَّل أدناه عند أول استعمال.

| الحزمة | المصدر | الرخصة | ملاحظة |
|---|---|---|---|
| Kenney UI Pack، Boardgame Pack، Playing Cards Pack، Game Icons، Input Prompts 1.5 | kenney.nl | CC0 | لا نسبة مطلوبة |
| Kenney Tiny Town، Roguelike Indoors، Roguelike Modern City، Background Elements Remastered | kenney.nl | CC0 | لا نسبة مطلوبة (أُدخلت 2026-12-24) |
| game-icons.net (SVG كاملة) | game-icons.net | CC BY 3.0 (بعضها CC0) | **تلزم نسبة المؤلفين في شاشة الشكر** |
| Phosphor Icons core 2.0.8 (regular, fill, bold) | github.com/phosphor-icons/core | MIT | يُحفظ `LICENSE` |
| Cairo، Noto Naskh Arabic، Reem Kufi | Google Fonts | OFL 1.1 | ملفات OFL.txt محفوظة |

حُذفت حزمة Lorc RPG (رخصة غير مثبتة) بقرار المالك 2026-12-24.

**الاستعمال الفعلي حتى الآن:** خط Cairo فقط (السطر الأخير).

| خط Cairo (Regular/Bold/Black) | `app/src/main/res/font/cairo_*.ttf` | مصدره `art/library/vendor/fonts/Cairo` (Google Fonts) | OFL 1.1 (لا تلزم الإشارة، `OFL.txt` محفوظ في المكتبة) | واجهة كاملة + عناوين المشاهد |

## دفعة C من ChatGPT (2026-12-27)
| الأصل | المسار | المصدر | الرخصة/الملكية |
|---|---|---|---|
| خلفيات عمودية (صحراء، واحة، سوق، غرف، فوز) | `art/library/bg/bg_desert_*`, `bg_oasis_*`, `bg_souk_*`, `bg_attic`, `bg_study_night`, `bg_kitchen`, `bg_workshop_gears`, `bg_night_path`, `bg_victory_*` | ولّدها المالك بـChatGPT | ملك المالك؛ لا تُشحن في التطبيق قبل التصدير |
| أيقونة وصورة المتجر | `art/library/store/app_icon_lightbulb.webp`, `feature_graphic_lightbulb.webp` | ChatGPT | ملك المالك |
| أغراض وواجهة وشخصية مقصوصة | `art/library/props_c/*` | ChatGPT | ملك المالك |
