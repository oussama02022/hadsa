# art/library/vendor — مكتبات جاهزة مفتوحة الرخصة (2026-12-24)

> **قاعدة للوكلاء:** قبل أن تطلب صورة جديدة من المالك، **ابحث هنا أولاً**:
> `python3 tools/art_pipeline/vendor_catalog.py search <كلمة> [-p حزمة]` ثم `export <مسار> <اسم> -s 256 [--tint #RRGGBB]`.
> هذه المجلدات **لا تدخل الـ APK** تلقائياً؛ يدخل فقط ما صدّرتَه بـ `export` (إلى `res/drawable-nodpi/vendor_<اسم>.webp`).
> **كل قطعة تُستعمل فعلاً تُسجَّل في `docs/ASSETS.md`** (الحزمة تكفي)، وحزم CC BY تستلزم سطراً في شاشة «الشكر» (T-… في BACKLOG).

| المجلد | المحتوى | عدد | الرخصة | نسبة المصدر |
|---|---|---|---|---|
| `kenney_ui-pack` | أزرار ولوحات وخانات وأشرطة (ألوان Blue/Green/Grey/Red/Yellow + Extra)، خط | 871 | CC0 | لا تلزم |
| `kenney_boardgame-pack` | بطاقات، رقائق، نرد، قطع ألوان | 538 | CC0 | لا تلزم |
| `kenney_playing-cards-pack` | أوراق لعب بثلاثة أحجام | 283 | CC0 | لا تلزم |
| `kenney_game-icons` | أيقونات PNG عامة | 421 | CC0 | لا تلزم |
| `kenney_input-prompts` | مفاتيح لوحة المفاتيح والفأرة واللمس (نسخة Default فقط من 4 مجموعات) | 415 | CC0 | لا تلزم |
| `kenney_background-elements` | 8 خلفيات منظر طبيعي ناعمة (سماء/جبال/غابة/صحراء) وعناصر خلفية PNG | ~170 | CC0 | لا تلزم |
| `kenney_tiny-town` | بيوت وأشجار وأسوار وأثاث، **بكسل علوي 16px** | ~136 | CC0 | لا تلزم |
| `kenney_roguelike-indoors` | أثاث وجدران وأرضيات غرف، **بكسل علوي** (ورقة tilesheet واحدة) | 2 | CC0 | لا تلزم |
| `kenney_roguelike-modern-city` | مدينة حديثة، **بكسل علوي** | ~1040 | CC0 | لا تلزم |
| `game-icons-net` | 4180 أيقونة SVG (أبيض على شفاف/أسود، مجلد لكل مؤلف) | 4181 | **CC BY 3.0** (بعضها CC0، انظر `license.txt`) | **تلزم** (أسماء المؤلفين في `license.txt`) |
| `phosphor` | 1248 أيقونة SVG × 3 أوزان (regular, fill, bold) | 3745 | MIT | تُحفظ `LICENSE` |
| `fonts` | Cairo، Noto Naskh Arabic، Reem Kufi (ttf ثابتة + متغيرة) | 25 | OFL 1.1 | لا تلزم، تُحفظ `OFL.txt` |

- `catalog.json`: فهرس آلي لكل PNG/SVG (مسار، حزمة، أبعاد). يُعاد بناؤه بـ `vendor_catalog.py build`.
- **ما حُذف عمداً لتخفيف المستودع:** أصوات وملفات swf/ai/xml وأوراق المعاينة في حزم Kenney، ومجموعات منصات أجهزة التحكم في Input Prompts، وأوزان Phosphor الثلاثة (thin, light, duotone).
- **تنبيه أسلوب الحزم البكسلية (tiny-town, roguelike-*):** منظور علوي بكسلي، لا يناسب غرفاً جانبية لامعة؛ تصلح لمراحل خريطة/مدينة/شكل علوي أو كأيقونات صغيرة. الأنسب للخلفيات من هذه الدفعة: `kenney_background-elements/Backgrounds`.
- **الأسلوب:** هذه الأصول مسطّحة وليست بأسلوب «حدسة» اللامع. لتوحيدها: صدّر بـ `--tint` بلون الهوية، أو ضعها داخل لوحات/أزرار حدسة الأصلية؛ لا تخلط بينها وبين الأغراض الكبيرة (الشخصيات والخلفيات تبقى من ChatGPT).
- **حُذفت حزمة Lorc (2026-12-24)** لأن رخصتها لم تُثبَت؛ أيقونات Lorc الموثّقة موجودة داخل `game-icons-net/…/lorc/`.
- أصل الملفات: حزم أرسلها المالك (2026-12-24) من kenney.nl وgame-icons.net وgithub.com/phosphor-icons/core (v2.0.8) وGoogle Fonts، ولم تُعدَّل.
