# نصوص توليد الصور (ART_PROMPTS) — تُرسَل إلى ChatGPT

> للمالك: انسخ **«كتلة الأسلوب»** مرة واحدة في بداية كل محادثة جديدة مع ChatGPT، ثم ألصق نص الصورة المطلوبة وراءها. بعد أن تصلك الصورة أرسلها لي مع **رقمها** (مثل `A-05` أو `L-007`) وسأركّبها وأسجّلها في `ASSETS.md`.
> الكتابة بالإنجليزية لأن ChatGPT يلتزم بها أدق، والعناوين بالعربية لك. **لا نص مخبوز في أي صورة** إلا الشعار (موجود). الأرقام الإنجليزية 1 2 3 مسموحة حيث ذُكرت.

## 0) كتلة الأسلوب (الصقها أولاً في كل محادثة)

```
Art direction for a whole mobile puzzle game called "Hadsa". Keep EVERY image in this exact style:
glossy 2D cartoon mobile-game art, vibrant saturated colors, thick dark-purple outlines,
soft gradient shading with glossy white highlights, friendly cute look, high contrast and very readable at small size.
Mood: a cozy magical night library, warm lamp light against deep blue and purple, with a pink cartoon brain mascot wearing round black glasses.
Rules: no text, no letters and no numbers unless I say so; no watermark or signature; no real brands, no existing game characters,
no real people; nothing offensive; clean shapes without tiny noisy details; no extra objects I did not ask for.
```

## قواعد عامة لكل الصور

- **الأصول المنفصلة (أيقونات، أزرار، أجزاء):** اطلب «PNG with transparent background». إن ظهرت **رقعة شطرنج مرسومة** (خلفية مزيفة)، أعد الطلب بإضافة: `Plain flat solid white background, no shadow on the ground, nothing else in the frame.` وسأزيل الخلفية برمجياً.
- **مشاهد الألغاز:** مربعة 1024×1024 (أضمن نسبة)، ليس فيها شفافية. الهدف المخفي **حجمه لا يقل عن 6% من عرض الصورة**، **واحد فقط**، **بعيد عن الحواف 8% على الأقل**.
- **اسم الصورة** عند إرسالها لي: رقمها من هذا الملف (مثلاً `L-004`). لو أرسلت عدة صور رتّبها وسمّها.
- **التدقيق قبل إرسالها لي:** لا أصابع مشوّهة، لا نص غريب، لا أكثر من حلّ للغز. إن ظهر أي خلل أعد التوليد ولا ترسله.
- **مشاهد الألغاز لا تُبنى قبل أن أعطيك الإحداثيات؟** بل العكس: أنا من يقرأ الصورة بعد وصولها ويكتب إحداثيات الهدف في الـ JSON. لذلك اطلب **المكان التقريبي** المذكور في النص ولا تقلق من الدقة.

---

## A) أصول الواجهة الناقصة (شفافة)

> الموجود حالياً في `art/source/`: الدماغ والنظارة والعينان والبؤبؤ واليد واللمبتان وعلامتا الاستفهام والتعجب واللوحة الخشبية والشعار والعدسة والأزرار الأربعة وشريط التقدم والأيقونات (عملة، نجمة، كأس، هدية، ترس، مشاركة، خروج) والأغراض (كتب، حصان، نبتة، بازل، روبيك) والخلفيتان. ما يلي هو الناقص.

**A-01 قفل مراحل (مقفلة)** — `Single icon: a chunky golden padlock, closed, with a dark-purple outline and a glossy highlight. Centered, transparent PNG, square 1024x1024.`

**A-02 علامة صح (مكتملة)** — `Single icon: a bold green round badge with a thick white check mark, glossy, dark-purple outline. Transparent PNG, 1024x1024.`

**A-03 زر رجوع** — `Single round button, purple glossy, with a thick white arrow pointing to the right (Arabic reading direction: back goes right), dark-purple outline. Transparent PNG, 1024x1024.`

**A-04 زر تلميح** — `Single round yellow-orange glossy button with a glowing light bulb icon in the center, small sparkle lines around it, dark-purple outline. Transparent PNG, 1024x1024.`

**A-05 لوحة معلومات مستطيلة** — `A wide rounded-rectangle panel, empty, deep purple with a thin golden inner border and a soft inner glow, glossy top edge. No text. Transparent PNG, 1536x768.`

**A-06 شريط «أحسنت!» (فارغ)** — `A wide festive ribbon banner, golden-yellow with orange folds at the ends, glossy, empty (no text). Transparent PNG, 1536x512.`

**A-07 ثلاث نجوم (فارغة/ممتلئة)** — `Two separate images: (1) three empty gray-purple star outlines in a row, (2) the same three stars filled with glossy gold. Same size and position in both. Transparent PNG, 1536x512 each.`

**A-08 صندوق المكافأة** — `Two images: a closed wooden treasure chest with golden trim, and the same chest open with golden coins and sparkles rising out. Dark-purple outline, glossy. Transparent PNG, 1024x1024 each.`

**A-09 كومة عملات** — `A small pile of glossy gold coins (about 8), with a couple of coins floating above it and tiny sparkles. Transparent PNG, 1024x1024.`

**A-10 انفجار احتفال** — `A burst of colorful confetti and sparkles radiating from the center (stars, ribbons, circles in yellow, pink, cyan, green, orange), nothing else. Transparent PNG, 1536x1536.`

**A-11 عُقد خريطة المراحل (3 حالات)** — `Three separate round level-node buttons, same size: (1) locked: dull gray-purple with no decoration, (2) open: glowing orange-yellow with a bright rim, (3) completed: green with a gold star badge on top. No numbers. Dark-purple outline. Transparent PNG, 1024x1024 each.`

**A-12 مسار الخريطة** — `A winding dotted-line path segment, golden dots, soft glow, S-shaped, to connect level nodes on a map. Transparent PNG, 1024x1536.`

**A-13 شارات الإنجازات (6)** — `Six separate round achievement badges in one sheet (3 columns x 2 rows, even spacing, same size): a flame, a lightning bolt, a magnifying glass over a star, a key, a crown, a puzzle piece. Each glossy gold-and-purple medal with a dark-purple outline. No text. Transparent PNG, 1536x1024.`

**A-14 ملصق «قفل مع سلسلة»** — `A golden padlock with two short chains crossing in front of it, to cover locked content. Transparent PNG, 1024x1024.`

**A-15 توهج** — `A soft round glow: bright warm yellow center fading to fully transparent edges, no shape, no outline. Transparent PNG, 1024x1024.` *(ثلاثة ألوان: أصفر، أخضر، أزرق: أعد الطلب بتغيير اللون.)*

**A-16 فم الدماغ (4 تعابير)** — `Four small separate cartoon mouths in one sheet (2x2, even spacing): a happy smile, a wide open surprised mouth, a small worried wavy mouth, a sleepy small flat mouth with a tiny drool bubble. Dark-purple lines, light-pink inner color. Transparent PNG, 1536x1536.`

**A-17 حواجب الدماغ (4)** — `Four pairs of separate cartoon eyebrows in a sheet (2x2): neutral, raised in surprise, angry-curious slanted, sad. Thick dark-purple strokes. Transparent PNG, 1536x1536.`

**A-18 الدماغ بأوضاع (للاحتفال والنوم والتلميح)** — `The same pink cartoon brain mascot with round black glasses and big cute eyes, in 3 separate poses (one image each): (1) both small white-gloved hands raised in celebration with a big smile, (2) sleeping with closed eyes and a floating "Z"-shaped puff (no letters), (3) pointing one gloved finger up with a glowing light bulb above. Same face style as the reference I attach. Transparent PNG, 1024x1024 each.` *(ألصق مع الطلب صورة `art/source/brain_body.png` ولقطة الشاشة الرئيسية كمرجع.)*

**A-19 أيقونة التطبيق** — `A square app icon, 1024x1024, full-bleed: the pink cartoon brain mascot with round black glasses, big cute eyes and a glowing light bulb above it, on a deep purple-blue background with a few small stars. Bold, simple, readable at 48 pixels. No text.`

**A-20 رسم المتجر (Feature Graphic)** — `Wide game banner 1536x768: the brain mascot on the right thinking with finger on chin, glowing light bulb, floating yellow question marks, a cozy night library with bookshelves and warm lamp on the left, deep purple-blue palette. Leave the center-left area calmer for a title. No text.`

**A-21 شعارات الفصول الخمسة** — `Five separate round emblem icons in one sheet (5 emblems, even spacing, same size), glossy with dark-purple outline: (1) a cozy house with warm orange window, (2) a colorful market stall awning with fruit, (3) a narrow old alley lamp at night in deep blue, (4) a small travel suitcase with a compass, teal-green, (5) a stack of books with a candle, brown. No text. Transparent PNG, 1536x1536.`

**A-22 مقص ستارة التحميل: نصائح** — `A small round speech bubble in purple with a golden border, empty, tail pointing down-left. No text. Transparent PNG, 1024x768.`

---

## B) خلفيات الفصول (للخريطة) — 1024×1536 بلا شفافية

> نفس عائلة الخلفيتين الموجودتين (مكتبة ليلية). كل خلفية **هادئة في الوسط** لأن عقد المراحل تُرسم فوقها.

**B-01 البيت** — `Portrait background, 1024x1536: a warm cozy home interior seen from the front, wooden floor, a big rug in the middle (calm empty area in the middle third), shelves with plants and books on both sides, warm orange lamp light, evening mood, purple-blue shadows at the edges. No people, no text.`

**B-02 السوق** — `Portrait background, 1024x1536: a colorful old-town market street with striped awnings, crates of fruit and vegetables along both sides, string lights overhead, calm empty paved path in the middle third, golden afternoon light. No people, no text.`

**B-03 الحارة ليلاً** — `Portrait background, 1024x1536: a narrow old alley at night, deep blue stone walls, wooden doors, hanging lanterns, a few softly lit windows, a faint moon, calm empty cobbled path in the middle third. No people, no text.`

**B-04 الرحلة** — `Portrait background, 1024x1536: a teal-green countryside road trip scene, rolling hills, a winding road in the middle third (kept calm and simple), a tiny far-away train and trees on the sides, soft sunset sky. No people, no text.`

**B-05 المكتبة** — `Portrait background, 1024x1536: a grand quiet library, tall brown bookshelves on both sides, a ladder, candles and glowing lamps, a calm empty carpet area in the middle third, warm brown and gold palette with deep purple shadows. No people, no text.`

---

## C) مشاهد المراحل الحالية (1–10) لاستبدال الصور البديلة

> كل مشهد **مربع 1024×1024** إلا ما ذُكر. أكتب لك **أين** الهدف بالنسبة العرض/الارتفاع (x من اليسار، y من الأعلى) كي يطابق ما في الـ JSON، لكنني سأعيد الحساب من الصورة نفسها إن اختلف قليلاً. **لا تضع نصاً** إلا الأرقام المذكورة.

**L-001 كوب الشاي (لمس)** — `Square 1024x1024. A cozy kitchen table in front view: a big teapot at the center-left, a plate of cookies, a sugar bowl, a few glasses, a small vase, a tray. ONE small glass tea cup is almost completely hidden behind the teapot, only a part of its rim and handle visible; place the cup at about 62% from the left and 41% from the top. All other cups and glasses are clearly different shapes. Warm kitchen colors.`

**L-002 مفاتيح الجار (سحب)** — `Square 1024x1024. A hallway wall in front view with two wooden doors side by side in the upper half (door centers at about 30% and 70% from the left, 30% from the top). Above each door a round brass plate with a big digit: the left door plate shows "1", the right door plate shows "2". The lower 30% of the image is an empty clean floor (nothing on it). No keys drawn.`

**L-003 الأكبر (شكّ)** — `Square 1024x1024. Forced-perspective scene: a SMALL toy-sized flower pot very close to the camera at about 30% from the left and 60% from the top, looking big because it is close; far away at about 78% from the left and 32% from the top a REALLY huge tall tree or tower that looks small because it is far. A road leading to it, same lighting. Clear depth.`

**L-004 حبل الغسيل (لمس)** — `Portrait 1024x1280. A rooftop clothesline with many colorful clothes hanging: shirts, socks, towels, dresses. ONE cat is almost hidden between two shirts, only its tail and an ear visible, at about 55% from the left and 38% from the top. No other animals. Blue sky.`

**L-005 المائدة (سحب)** — `Square 1024x1024. A dinner table in front view. Three seated friendly cartoon characters (different colors, not real people) behind the table at about 20%, 50% and 80% from the left, 30% from the top. Each holds a small card in front of them with a big digit: left character "2", middle "3", right "1". The table surface in the lower half is empty (no plates), plain cloth. No text other than the digits.`

**L-006 المصباح (شكّ)** — `Square 1024x1024. A bright living room in the daytime: strong sunlight comes in through a big window with a curtain pulled open at about 80% from the left and 35% from the top. A floor lamp at 25% from the left and 50% from the top and a ceiling light at the top center 50%/30%, both clearly switched off. The room is lit only by the sun.`

**L-007 السوق (لمس)** — `Square 1024x1024. A fruit stall seen from the front with crates of apples, oranges, peaches, pears and red apples arranged densely. ONE pomegranate sits among the red apples in the lower crate at about 35% from the left and 70% from the top; it is only slightly darker and a bit different in shape (crown on top), not obviously highlighted.`

**L-008 الساعة المعطلة (سحب)** — `Square 1024x1024. A wall in front view with a large round wall clock that has NO hands and no numbers missing (all 12 numbers in Arabic-Indic digits are NOT used; use simple tick marks instead), clock center at about 50% from the left and 40% from the top. To its left, at about 20% from the left and 40% from the top, a small paper note pinned to the wall with a hand-drawn tiny clock showing 2:45. Lower part of the image: empty wooden shelf.`

**L-009 الحارة ليلاً (لمس)** — `Portrait 1024x1280. A narrow old alley at night seen from below, deep blue, many windows on both walls, ALL dark except ONE faintly lit warm window on the top floor at about 70% from the left and 12% from the top. Lanterns on the street are off. No people.`

**L-010 الجواب الصحيح (شكّ)** — `Square 1024x1024. A friendly quiz-show stage: a big question board at the top, three large answer panels in the middle at 25%, 50%, 75% from the left and 45% from the top, each showing a simple drawing of a different object (a key, a sock, a spoon), all obviously unrelated to each other. At the bottom center (50% from the left, 82% from the top) a small round blue button with a large "no entry" circle-and-slash symbol. No text.`

---

## D) قالب لأي مشهد جديد (للمستقبل)

الصق بعد كتلة الأسلوب، وعوّض الأقواس:

```
Square 1024x1024 puzzle scene: [SCENE, one sentence].
Crowded enough to be interesting, but every object has a clear silhouette.
Hidden/important thing: [WHAT], ONE only, at about [X]% from the left and [Y]% from the top,
size about [S]% of the image width, [HOW hidden: partly behind X / same color as Y / tiny but visible].
No other object that could be mistaken for it. No text. Soft even lighting.
```

### أفكار مشاهد جاهزة للدفعات القادمة (أرسل ما تريد منها)

| الرقم | الفكرة | اللغز |
|---|---|---|
| L-101 | غرفة طفل فوضوية | لمس: الجورب الوحيد المقلوب |
| L-102 | رف مكتبة | لمس: الكتاب المقلوب رأساً على عقب |
| L-103 | مطبخ | لمس: الملعقة الوحيدة المختلفة الشكل |
| L-104 | حديقة | لمس: الفراشة المموّهة على الزهور |
| L-105 | شاطئ | لمس: الصدفة الوحيدة المغلقة |
| L-106 | مرآب | لمس: المفتاح المعلّق بين مفاتيح كثيرة |
| L-107 | صيدلية الجدة | لمس: العلبة التي تختلف زاويتها |
| L-108 | مدخل بيوت (3 أبواب بأرقام) | سحب: ضع المفتاح عند الباب المطابق |
| L-109 | رفوف بثلاث صناديق بألوان | سحب: صنّف الأغراض حسب اللون |
| L-110 | طاولة حفلة | سحب: ضع الكأس أمام صاحبه (رموز لا أسماء) |
| L-111 | غرفة بمصباحين وستارة | شكّ: أطفئ النور (الشمس) |
| L-112 | ثلاث بوابات | شكّ: اختر الباب (لا باب صحيح، وراء الشجرة طريق) |
| L-113 | بركة بانعكاسات | شكّ: أين السمكة (الانعكاس لا الأصل) |
| L-114 | ميزان بكرتين | شكّ: الأثقل (الأخف حجماً أثقل) |
| L-115 | سطح بيت بأنابيب | لمس: الأنبوب المنفصل |
| L-116 | قطار | لمس: النافذة المختلفة |
| L-117 | مكتب موظف | لمس: القلم الأزرق بين أقلام سوداء |
| L-118 | غرفة مفاتيح الضوء | شكّ: أي مفتاح يضيء (لا أحد؛ الكهرباء مقطوعة، العلبة في الزاوية) |
| L-119 | مدرسة | لمس: الدفتر المفتوح الوحيد |
| L-120 | مقهى | لمس: الكوب الذي بلا بخار |

> أي فكرة تختارها أكتب لك نصها الكامل بالقالب وبمكان الهدف، أو أعطني الرقم وأنا أُعدّ النص.

---

## ملاحظات للوكلاء

- لا تعدّلوا هذا الملف بإزالة بنود؛ أضيفوا في آخره فقط، ولا تدمجوا صوراً مولَّدة قبل تسجيلها في `docs/ASSETS.md` بالأداة وتاريخها ونص الطلب (رقمه هنا).
- هذه النصوص لا تُلصَق في الكود. هي مادة المالك مع ChatGPT.
