# صندوق طلبات الصور (للمالك)

**كل وكيل يحتاج صورة لأي واجهة أو تصميم يكتب طلبه هنا بالقالب** ثم يتابع عمله بمؤقّت واضح التسمية (لا ينتظر).
**أي وكيل يستطيع إرسال الطلبات المتراكمة للمالك** حين تبلغ 8 طلبات «مطلوب» أو يطلب المالك: يجمع نصوص التوليد في ملف نصي واحد مرتّب (`SendUserFile`) ويكتب في HANDOFF أنه أُرسل. بعد وصول الصور تُعالَج وتُضاف إلى `art/library/` ثم تُصدَّر بأداة `tools/art_pipeline` وتُسجَّل في `ASSETS.md` وتصير الحالة «وصل».

## القالب
```
### R-<رقم> — <اسم الأصل>
- الاستعمال: (أي شاشة، أين يوضع)
- المقاس والشكل: (مثلاً 1080×2400 عمودي، شفاف/غير شفاف، طبقات)
- ما يُترك فارغاً: (مناطق للنص أو العناصر المرسومة بالكود)
- نص التوليد (إنجليزي): 
- الحالة: مطلوب / مرسل / وصل / مركّب
```

## قفل الأسلوب (يُلصق في بداية كل نص توليد)
`STYLE LOCK: premium mobile game illustration, hand-painted flat vector look with rich detail, warm cinematic lighting, soft shadows, deep indigo and violet night palette with warm gold accents, Arabic-Islamic geometric ornament influence, mature and elegant tone (not childish, not chibi), no text, no letters, no watermark, no logos, no people's faces in close-up, clean edges for game use.`

## الطلبات

### R-01 — مشهد القائمة الرئيسية
- الاستعمال: خلفية القائمة الرئيسية (الشخصية والعنوان يوضعان بالكود فوقها).
- المقاس: 1080×2400 عمودي، غير شفاف.
- يُترك فارغاً: الثلث الأعلى (للعنوان)، وهالة وسطية للشخصية، والثلث الأسفل (الزر).
- نص التوليد: `STYLE LOCK. Vertical key art, an ancient desert night: huge crescent-lit sky with stars, layered golden dunes in the distance, a silhouette of an old walled city with domes and a tall minaret glowing warm, subtle floating Arabic geometric patterns in the sky, center area calm and uncluttered, 1080x2400.`
- الحالة: مرسل

### R-02 — خلفية عالم «صحراء الرمل» (طبقات)
- الاستعمال: خلفية خريطة العالم الأول، تمرير رأسي طويل.
- المقاس: 1080×4800 عمودي، **أربع طبقات منفصلة** (سماء، كثبان بعيدة، كثبان قريبة، عناصر أمامية) PNG.
- يُترك فارغاً: مسار متعرج في المنتصف (عرض 500px تقريباً).
- نص التوليد: `STYLE LOCK. Vertical scrolling world-map background, endless dunes at golden hour, warm sand palette with violet shadows, tiny caravans and distant palms, rock formations, empty winding band in the middle for a path, 1080x4800, deliver as 4 separate transparent layers: sky, far dunes, near dunes, foreground details.`
- الحالة: مرسل

### R-03 — خلفية عالم «الواحة»
- الاستعمال/المقاس/الطبقات: كما R-02.
- نص التوليد: `STYLE LOCK. Vertical scrolling world-map background, a lush oasis at dusk, date palms, a still turquoise pool reflecting stars, mudbrick houses with lit windows, teal and green palette with gold light, empty winding band in the middle, 1080x4800, 4 transparent layers.`
- الحالة: مرسل

### R-04 — خلفية عالم «السوق القديم»
- نص التوليد: `STYLE LOCK. Vertical scrolling world-map background, an old covered souk at night, arched alleys, hanging brass lanterns glowing amber, spice stalls, patterned rugs on walls, deep red and indigo palette, empty winding band in the middle, 1080x4800, 4 transparent layers.`
- الحالة: مرسل (الاستعمال والمقاس كما R-02)

### R-05 — عنوان وشعار اللعبة
- الاستعمال: شاشة التحميل والقائمة والمتجر.
- المقاس: 2048×1024 شفاف.
- يُترك: الحروف العربية «حدسة» **تُكتب بالكود** بخط Reem Kufi؛ المطلوب فقط إطار/تاج زخرفي يحيط بالاسم وشعاع ضوء.
- نص التوليد: `STYLE LOCK. An ornate gold geometric frame and crown ornament designed to hold a centered Arabic title, eight-pointed star motifs, subtle light rays behind, transparent background, symmetrical, 2048x1024, no text.`
- الحالة: مرسل

### R-06 — الشخصية (الدماغ بمصباح) بنبرة أنضج
- الاستعمال: رمز اللعبة.
- المقاس: 6 وضعيات (هادئ، فكّر، فرح، مندهش، مرتبك، نائم) شفاف 1024×1024 لكل وضع.
- نص التوليد: `STYLE LOCK (character version). A stylized glowing brain with a small lightbulb on top, refined elegant design, subtle gold ornament lines on the surface, expressive but restrained eyes with round glasses, six poses: calm, thinking, joyful, surprised, puzzled, sleeping, consistent proportions, transparent background.`
- الحالة: مرسل (ينتظر قرار Q4 قبل الاستعمال)

### R-07 — أيقونة التطبيق ومتجر Play
- الاستعمال: أيقونة 512×512 + صورة الميزة 1024×500 للمتجر.
- نص التوليد: `STYLE LOCK. App icon: bold simple silhouette of a glowing lightbulb merged with an eight-pointed Arabic star, indigo-to-violet gradient, gold glow, centered, rounded square safe area, 1024x1024. Plus a feature graphic 1024x500 with the same motif and a night desert skyline.`
- الحالة: مرسل

### R-08 — شاشة الفوز الكبرى
- الاستعمال: خلفية احتفالية بعد كل مرحلة وبعد نهاية العالم.
- المقاس: 1080×1920.
- نص التوليد: `STYLE LOCK. Celebration backdrop: radiating golden light burst from the center, drifting golden sparks and star shapes, soft indigo vignette, empty center for stars and text, 1080x1920.`
- الحالة: مرسل
