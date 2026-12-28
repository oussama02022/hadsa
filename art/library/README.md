# art/library — أصول جاهزة لم تُركَّب بعد (دفعة A من ChatGPT، 2026-12-22)

صور ولّدها المالك بنصوص `docs/ART_PROMPTS.md` (القسم A وB-01)، **نظّفتُها وقسّمتُها** ولم أغيّر رسمها. أي وكيل يريد استعمال أصل منها: انسخه إلى `art/source/` وأضفه في `art/manifest.json` ثم شغّل `art_pipeline.py export` (لا تُصدَّر هذه المجلدات تلقائياً إلى التطبيق كي لا يتضخم الـ APK).

## ما فعلتُه على الملفات المستلمة
- **خمس صور وصلت بخلفية رقعة شطرنج مرسومة** (شريط، أفواه، شخصية الاحتفال الكبيرة، الزر الدائري الفارغ، شارات الفصول): أُزيلت الرقعة برمجياً (تعبئة من الحواف + تنعيم 1 بكسل)؛ راجعتُ النتيجة بصرياً على خلفية بنفسجية.
- **الأوراق المجمّعة قُسّمت** إلى ملفات منفصلة وقُصّت الهوامش (6 بكسل). القصاصات الصغيرة (قصاصات الاحتفال، علامات التعجب) تُنسب لأقرب شخصية.
- **التصغير:** الحد الأقصى للضلع 768 بكسل (الواجهة تحتاج أقل)، وصور المتجر/الخلفيات WebP جودة 92. لم يُعاد توليد أي شيء.
- الأسماء أصلها من الملفات العشوائية (`file_0000…png`)، أُعيدت تسميتها بحسب رقم النص في `ART_PROMPTS.md`.

## الفهرس
**ui/** (واجهة): `icon_lock` (A-01)، `icon_check` (A-02)، `btn_back` (A-03، يشير يميناً)، `btn_hint` (A-04)، `panel_wide` (A-05)، `ribbon_empty` (A-06)، `star_filled_lavender` (A-07، نجمة بيضاء بإطار بنفسجي)، `chest_closed`/`chest_open` (A-08)، `coins_pile` (A-09)، `confetti_burst` (A-10)، `map_path` (A-12)، `badge_*` ×6 (A-13: نار، برق، عدسة بنجمة، مفتاح، تاج، قطعة بازل)، `lock_chained` (A-14)، `emblem_*` ×5 (A-21: بيت، سوق، حارة، رحلة، مكتبة؛ كلها بدقة 768 بكسل منذ 2026-12-23)، `bubble_empty` (A-22)، `btn_round_blank` (زر دائري بلا رمز).
**mascot/** (الشخصية): `mouth_*` ×4 (A-16: ابتسامة، فم مفتوح، قلق، نعاس)، `eyebrows_set2_1..8` و`eyebrows_set3_1..16` (A-17 بنفسجي داكن) ووضعيات (A-18): `pose_idea_big`، `pose_celebrate_big`، `pose_celebrate_legs` (بحذاء)، `pose_sleep_big`، و`pose_set1_{celebrate,sleep,idea}` (المجموعة المعتمدة؛ حُذفت المجموعات 2–6 والحواجب الملوّنة في 2026-12-23 بقرار المحافظة على الحجم).
**bg/**: `bg_home_cozy` (B-01)، `bg_market_day` (B-02)، `bg_alley_night` (B-03)، `bg_journey_sunset` (B-04)، `bg_library` (B-05)، `bg_market_flags_alt` (بديل للسوق براياتٍ ملوّنة)، كلها 1024×1536، `splash_brain_library_portrait` (شاشة عمودية للدماغ في المكتبة).
**store/**: `app_icon_brain` (A-19)، `feature_graphic_brain_library` (A-20، 1774×887).

## أُعيد توليدها وصحّت (2026-12-23)
`ui/glow_yellow|green|blue` (A-15، توهج ناعم شفاف؛ حافة الأصفر حبيبية قليلاً)، `ui/node_locked` و`ui/node_open_blue_star` و`ui/node_completed_star_check` (A-11، منفصلة وبلا أرقام؛ المفتوحة زرقاء بنجمة والمكتملة نجمة بعلامة صح، وهذا يخالف وصف النص الأصلي لكنه متسق)، `ui/star_gold_filled` (A-07)، حُذف `star_outline_gold_hollow`.

## ما تبقّى
`ui/_ref_map_nodes_with_numbers.png` مرجع فقط (أرقام مخبوزة). لا توجد مشاكل أخرى في قسم A.


## دفعة B (2026-12-23): أغراض المشاهد وتصحيحات الواجهة
مولّدة بـ ChatGPT بنصوص `docs/ART_PROMPTS.md` وملف التصحيحات، وسلّمها المالك. أُزيلت الماجنتا برمجياً (`tools/art_pipeline/library_ingest.py`) ولم يُغيَّر الرسم.
- **props/** (هذا المجلد الجديد): 104 غرضاً شفافاً من P-01…P-09 (انظر `props/README.md` و`props/index.json`).
- **ui/**: `emblem_scales/phone/lab/clock/mirror` (E-02: شارات الفصول 3 و7 و8 و9 و10)، `stars_empty_row` و`stars_gold_row` (A-07، ثلاث نجوم في صف) و`star_outline_purple` و`star_gold_glossy` (نجمة مفردة)، `node_locked_plain` و`node_open_orange` و`node_completed_green_star` (A-11 بالألوان الحرفية)، `map_path_dots_s` (A-12: مسار S منقّط طولي).
- **mascot/**: `pose_sleep_cloud` (A-18c: نوم بلا حروف)، `brow_{neutral,surprise,angry,sad}_{l,r}` (A-17: أربعة أزواج).
- **bg/**: `bg_alley_stone_night` (B-03 مصحَّحة: حجر وأبواب وفوانيس بلا فاكهة)، `bg_phone_inside` (B-06)، `bg_lab` (B-07) و`bg_lab_alt` (بديل)، `bg_clock_workshop` (B-08 بلا أرقام)، `bg_mirror_hall` (B-09).
- **ما قدّمته الدفعة القديمة وصار بديلاً:** `bg_alley_night.webp` (فيه مظلات وفاكهة) و`ui/node_open_blue_star` و`ui/node_completed_star_check` و`ui/map_path.png` و`star_filled_lavender`/`star_gold_filled` تبقى كما هي (لا تُحذف)، والجديدة أقرب للمواصفة الأصلية.
- **عيوب معروفة:** `map_path_dots_s` فيها جسور وردية رفيعة بين بعض النقاط (بقايا التوهّج على الماجنتا). `node_completed_green_star` بإطار بنفسجي أسمك من أختيها. إعادة التوليد غير مطلوبة إلا إن أزعجتك.
- **غير مرفوع عمداً:** صور وصلت ولا تطابق أي طلب (أوراق شارات مواسم، أوراق ساعات/مختبر/هاتف مخالفة لـ P-07 وP-08، هاتف على منصة).

## دفعة C (2026-12-27): خلفيات عمودية وأيقونة جديدة وأوراق أغراض
من ChatGPT بطلب `M-1…M-5` (ملف `ChatGPT_missing_images`) وأوراق إضافية سلّمها المالك. لم يُغيَّر الرسم؛ أُزيلت الماجنتا ورقعة الخلفية فقط.
- **bg/** (941×1672 عمودي): `bg_desert_day`، `bg_desert_1..3`، `bg_oasis_1..3`، `bg_souk_1..3`، `bg_attic`، `bg_study_night`، `bg_kitchen`، `bg_workshop_gears`، `bg_night_path`، `bg_victory_burst` (إشعاع قوي للفوز الكبير)، `bg_victory_soft` (أهدأ لفوز كل مرحلة). كل خلفية **مشهد كامل بسمائها**، لا تُرصّ رأسياً.
- **store/**: `app_icon_lightbulb` (1254×1254)، `feature_graphic_lightbulb` (1774×887).
- **props_c/**: 109 قصاصة، انظر `props_c/README.md`.
- **لم تُدخل عمداً:** صورة فوز فيها نصوص مرسومة (YOU WIN)، صورة سوق أفقية، ورقات مكررة، أوراق ببقايا رقعة سميكة (تحتاج إعادة توليد إن لزمت).
