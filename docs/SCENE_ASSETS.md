# أصول المشاهد القابلة لإعادة الاستعمال — وأوامر ChatGPT

> الكاتب: Claude (المسار B)، 2026-12-23. أُنتج الجدول آلياً من `docs/LEVEL_IDEAS_250.md`؛ عمود «المراحل» تقريبي (كلمات مفتاحية) ويُراجَع عند كتابة كل مرحلة.

## القاعدة (طلب المالك): لا يُعاد إنشاء أصل

1. **أصل واحد لكل شيء**: القطة، المصباح، الباب… تُرسم مرة واحدة وتُستعمل في كل مرحلة تحتاجها (بحركات مختلفة بالكود: اهتزاز، قفز، تدوير، تكبير).
2. الوضعيات المختلفة للشيء نفسه (قطة نائمة/جالسة، مصباح مضاء/مطفأ) تُطلب **معاً في ورقة واحدة** كي يتّسق الرسم.
3. الخلفيات الجاهزة (`art/library/bg/`، 6 خلفيات) تكفي للفصول الخمسة؛ الأصول هنا **عناصر شفافة فوقها**.
4. الأصول تُحفظ في `art/library/props/<id>.webp` (شفافة، حتى 768 بكسل) وتُسجَّل في `docs/ASSETS.md`. **قبل طلب أي أصل جديد تُراجَع هذه القائمة.**
5. أي مرحلة تحتاج أصلاً غير موجود هنا تُضيفه أولاً بصفّ جديد، ولا يُطلب ما يوجد أصله.

## كيف تطلب من ChatGPT (دروس من قسم A)

- ابدأ كل رسالة بكتلة الأسلوب في `docs/ART_PROMPTS.md` القسم 0.
- **اطلب خلفية صلبة بلون ماجنتا نقي `#FF00FF` بلا ظلال ولا انعكاسات** (لا «خلفية شفافة»: ChatGPT يرسم رقعة شطرنج وهمية). أنا أقصّ الماجنتا آلياً.
- ورقة لكل مجموعة، العناصر متباعدة ولا تتلامس، بلا نصوص ولا أرقام.
- أرسل لي الصور مع رقم المجموعة (P-01…).

## P-01 — البيت 1

**الأمر (بعد كتلة الأسلوب):**

```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text. Objects: (1) a table lamp, glowing warm yellow when on, and the same lamp switched off; (2) a small wall light switch plate with a toggle; (3) a water faucet and a separate empty glass with a green fill line; (4) a soft pillow, plain; (5) a classic twin-bell alarm clock; (6) a wooden door with a round knob, front view.
```

| # | المعرّف | الأصل | المراحل المرتبطة (تقريبي) |
|---|---|---|---|
| 1 | `lamp` | مصباح | 1، 79، 187، 200 |
| 2 | `wall_switch` | مفتاح حائط | — |
| 3 | `faucet_glass` | صنبور وكأس | 8، 176، 180، 228 |
| 4 | `pillow` | وسادة | 4، 5، 13 |
| 5 | `alarm_clock` | منبّه | 5 |
| 6 | `door` | باب | 6، 15، 21، 76، 82، 84، 97، 154، 174 |

## P-02 — البيت 2

**الأمر (بعد كتلة الأسلوب):**

```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text. Objects: (1) a window with curtains, front view; (2) a cute chubby cat in three poses: sitting, sleeping, peeking; (3) a fridge with open door and tiny light inside; (4) an old TV with antenna; (5) a round patterned rug; (6) a steel safe with a number dial.
```

| # | المعرّف | الأصل | المراحل المرتبطة (تقريبي) |
|---|---|---|---|
| 1 | `window` | نافذة وستارة | 7، 12، 14، 80، 94، 151، 174 |
| 2 | `cat` | قطة | 2، 6، 13، 14، 20، 25، 71، 81، 85، 97، 101، 110، 125، 129 … |
| 3 | `fridge` | ثلاجة | 2، 14، 23 |
| 4 | `tv` | تلفاز | 3 |
| 5 | `rug` | سجادة | 9، 14، 17 |
| 6 | `safe` | خزنة | 3، 10، 25 |

## P-03 — السوق

**الأمر (بعد كتلة الأسلوب):**

```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text. Objects: (1) separate fruits: red apple, orange, grapes bunch, banana bunch, watermelon, green apple; (2) a wooden crate and a woven basket, empty; (3) gold coins pile, a single gold coin, a banknote; (4) a two-pan balance scale, level; (5) a clay jar, a teapot, a spice jar with a blank label, a pot; (6) a wooden barrel with metal bands.
```

| # | المعرّف | الأصل | المراحل المرتبطة (تقريبي) |
|---|---|---|---|
| 1 | `fruits` | فاكهة | 26، 42، 47، 55، 57، 70، 193 |
| 2 | `crate_basket` | صندوق وسلة | 29، 32، 42، 50، 55، 59، 63، 171، 181 |
| 3 | `coin_note` | عملات | 28، 29، 37، 39، 40، 43، 55، 63، 64، 66، 68، 73، 193 |
| 4 | `scale` | ميزان | 27، 35، 49، 52، 54، 58، 59 |
| 5 | `jar_pot` | أواني | 42، 55، 62 |
| 6 | `barrel` | برميل | 61، 73 |

## P-04 — الحارة

**الأمر (بعد كتلة الأسلوب):**

```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text. Objects: (1) a hanging lantern lit warm glow, and an unlit one; (2) a single lit candle and a short unlit candle; (3) a full moon and a few stars separately; (4) a cute dog sleeping and the same dog awake; (5) a small bird perched and a bird flying; (6) an old brass key, large and clear.
```

| # | المعرّف | الأصل | المراحل المرتبطة (تقريبي) |
|---|---|---|---|
| 1 | `lantern` | فانوس | 76، 77، 79، 81، 82، 86، 87، 89، 95، 98، 100، 207، 245 |
| 2 | `candle` | شمعة | 91، 149 |
| 3 | `moon_stars` | قمر ونجوم | 7، 78، 85، 92، 96، 99، 116، 119، 164، 198 |
| 4 | `dog` | كلب | 84 |
| 5 | `bird` | طائر | 7، 93، 160، 218 |
| 6 | `old_key` | مفتاح قديم | — |

## P-05 — الرحلة

**الأمر (بعد كتلة الأسلوب):**

```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text. Objects: (1) a small steam train side view with carriages; (2) a stone arch bridge piece and a wooden signpost with two arrows; (3) a camping tent with stakes; (4) a bicycle and a small old car side view; (5) a windmill with spinning blades; (6) a turtle and a rabbit, cute.
```

| # | المعرّف | الأصل | المراحل المرتبطة (تقريبي) |
|---|---|---|---|
| 1 | `train` | قطار | 101، 110، 125 |
| 2 | `bridge_sign` | جسر ولافتة | 26، 30، 32، 33، 38، 40، 51، 104، 105 |
| 3 | `tent` | خيمة | 116 |
| 4 | `bike_car` | دراجة وسيارة | 102، 107 |
| 5 | `windmill` | طاحونة | 115 |
| 6 | `turtle_rabbit` | سلحفاة وأرنب | 71، 103 |

## P-06 — المكتبة

**الأمر (بعد كتلة الأسلوب):**

```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text. Objects: (1) separate books of different colors, one closed thick book, one open book; (2) a tall wooden library ladder; (3) a red pencil with cap off, a quill pen, an ink bottle with spill; (4) a magnifying glass and a light bulb on/off; (5) wooden alphabet blocks with Arabic letters ب ت ث ج ح خ; (6) a globe and a three-candle candelabra.
```

| # | المعرّف | الأصل | المراحل المرتبطة (تقريبي) |
|---|---|---|---|
| 1 | `books` | كتب | 26، 36، 44، 45، 64، 66، 74، 94، 96، 101، 117، 126، 127، 128 … |
| 2 | `ladder` | سلّم خشبي | 137، 232 |
| 3 | `pen_ink` | قلم وحبر | 136 |
| 4 | `magnifier_bulb` | عدسة ومصباح فكرة | — |
| 5 | `letters` | حروف خشبية | 112، 127، 129، 130، 131، 136، 138، 139، 140، 141، 146، 233، 246 |
| 6 | `globe_candelabra` | كرة أرضية وشمعدان | 149 |

## P-07 — الهاتف والمختبر

**الأمر (بعد كتلة الأسلوب):**

```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text. Objects: (1) 6 glossy round and pill buttons in different colors, no text; (2) an empty popup dialog box frame with a close X; (3) three test tubes with colored liquids, a flask, a beaker; (4) a horseshoe magnet and a battery with charge bars; (5) a red balloon small and inflated, and a flame torch; (6) a pendulum weight and a glossy ball.
```

| # | المعرّف | الأصل | المراحل المرتبطة (تقريبي) |
|---|---|---|---|
| 1 | `ui_buttons` | أزرار واجهة | 24، 59، 151، 153، 154، 161، 173، 198، 243 |
| 2 | `dialog_box` | نافذة منبثقة | 157 |
| 3 | `test_tube` | أنابيب اختبار | 180 |
| 4 | `magnet_battery` | مغناطيس وبطارية | 115، 179، 187، 190 |
| 5 | `balloon_flame` | بالونة ولهب | 191، 223 |
| 6 | `pendulum_ball` | بندول وكرة | 10، 34، 54، 63، 65، 87، 177، 178، 194، 195، 200 |

## P-08 — الزمن والمرآة

**الأمر (بعد كتلة الأسلوب):**

```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text. Objects: (1) a wall clock with separate hour and minute hands, and a stopped one; (2) a sand hourglass upright; (3) a wall calendar page and a brass bell; (4) an ornate standing mirror and a hand mirror; (5) a plain sun, a rain cloud, a snowflake; (6) a snow globe and a spiral spring.
```

| # | المعرّف | الأصل | المراحل المرتبطة (تقريبي) |
|---|---|---|---|
| 1 | `wall_clock` | ساعة | 11، 201، 204، 206، 208، 209، 210، 217، 220، 221، 224، 225 |
| 2 | `hourglass` | ساعة رملية | 204، 217 |
| 3 | `calendar_bell` | تقويم وجرس | 15، 46، 209، 216 |
| 4 | `mirror_frame` | مرآة | 78، 230، 233، 250 |
| 5 | `sun_cloud` | شمس وسحاب | 51، 108، 146، 184، 207، 220 |
| 6 | `snowglobe_spiral` | كرة ثلج ولولب | 186، 234 |

## P-09 — المرآة (فيل وفأر)

**الأمر (بعد كتلة الأسلوب):**

```
A single sheet with 3 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text. Objects: (1) a cute elephant standing side view, and the same elephant front view, big and clear; (2) a tiny cute mouse; (3) a wooden ruler with tick marks, no numbers.
```

| # | المعرّف | الأصل | المراحل المرتبطة (تقريبي) |
|---|---|---|---|
| 1 | `elephant` | فيل | 237، 245 |
| 2 | `mouse` | فأر | 6، 245 |
| 3 | `ruler` | مسطرة | 226 |

## صفحة المراحل (خريطة الفصول) — المواصفة للمسار البصري

الهدف: صفحة جميلة ومتحركة تليق بـ 250 مرحلة.
1. **عرض الفصول:** بطاقة لكل فصل بشارته (`emblem_*`) وخلفيته (`bg_*`) وعنوانه وحلقة تقدّم (م/25) ونجوم؛ الفصول غير المفتوحة مقفلة بـ `lock_chained` مع تلميح «أنهِ الفصل السابق».
2. **داخل الفصل:** طريق متعرّج مرسوم (`map_path`) بعُقد `node_*` (مقفلة/مفتوحة/مكتملة بنجمة)، وعقدة الزعيم (المرحلة 25) أكبر ومميّزة، والتمرير السلس مع بارالاكس للخلفية.
3. **حركة:** نبض العقدة الحالية، شخصية الدماغ تقف عندها وتتحرك إلى التالية بعد الحل، توهّج عند فتح فصل، وتأثير جسيمات خفيف.
4. **بلا عقاب:** لا تُقفل مرحلة بسبب فشل؛ القفل بالترتيب فقط (ويمكن تجاوز مرحلة واحدة بتلميح مدفوع لاحقاً — يُناقش).
5. التنفيذ للوكيل البصري؛ الأصول الجاهزة في `art/library/ui` و`bg`. المعايير: 60 إطاراً/ث، عربي RTL، لا تحميل كل الصور دفعة واحدة (T-112/T-120).

## جدول إنتاج المراحل (يُملأ مع كل مرحلة)

كل مرحلة مشهد تُسجَّل في `docs/LEVEL_IDEAS_250.md` (الفكرة والحيلة)، وفي ملف مرحلتها JSON (النصوص)، وفي `scenes.json` (معرّف المشهد). وتضيف إلى هذه القائمة أي أصل جديد. ترتيب الإنتاج: الفصل 1 كاملاً (25) ← بعد موافقة المالك على إحساسه الفصول التالية.


## حالة الإنتاج (2026-12-23)
تم تركيب P-01…P-09 وP-03b وP-08b في `art/library/props/` (انظر `props/README.md`). **كلها ✅ مطابقة للمواصفات الحرفية** باستثناء ما ذُكر في الملف المذكور. لم تُستعمل في أي مشهد بعد (لا 📱). الأصل الجديد يُضاف هنا أولاً قبل طلبه.

---

## جرد الأصول الواصلة (2026-12-23) — المعرّف القديم ← الملفات الفعلية في `art/library/props/`

أصول P-01…P-09 **وصلت كلها** (دفعة B، `index.json`). هذا جدول الربط لمن يبني المراحل:

| المعرّف في الخطة | الملفات الفعلية |
|---|---|
| lamp | `lamp_on`، `lamp_off` |
| wall_switch، pillow، alarm_clock، door، safe، barrel، tent، train، windmill، ladder، mouse، ruler، hourglass | نفس الاسم |
| faucet_glass | `faucet`، `glass_green` |
| window | `window_curtains` |
| cat | `cat_sit`، `cat_sleep`، `cat_peek` |
| fridge، tv، rug | `fridge_open`، `tv_old`، `rug_round` |
| fruits | `apple_red`، `apple_green`، `orange`، `grapes`، `bananas`، `watermelon` |
| crate_basket | `crate`، `basket` |
| coin_note | `coins_pile`، `coins_pile_small`، `coin_front`، `coin_tilted`، `banknote` |
| scale | `scale_balance` |
| jar_pot | `jar_clay`، `teapot`، `spice_jar`، `pot_blue` |
| lantern | `lantern_lit`، `lantern_unlit` |
| candle | `candle_lit`، `candle_short` |
| moon_stars | `moon_full`، `star_a…d` |
| dog | `dog_sleep`، `dog_awake` |
| bird | `bird_perched`، `bird_flying` |
| old_key | `key_old` |
| bridge_sign | `bridge_stone`، `signpost` |
| bike_car | `bicycle`، `car_old` |
| turtle_rabbit | `turtle`، `rabbit` |
| books | `books_stack` |
| pen_ink | `pencil_red`، `pencil_cap`، `quill`، `ink_bottle` |
| magnifier_bulb | `magnifier`، `bulb_on`، `bulb_off` |
| letters | `letter_blocks` |
| globe_candelabra | `globe`، `candelabra` |
| ui_buttons | `pill_yellow`، `pill_purple`، `pill_cyan`، `btn_red`، `btn_green`، `btn_blue` |
| dialog_box | `dialog_frame` |
| test_tube | `test_tubes_rack`، `flask`، `beaker` |
| magnet_battery | `magnet`، `battery` |
| balloon_flame | `balloon_red`، `torch` |
| pendulum_ball | `pendulum`، `ball_blue` |
| wall_clock | `wall_clock`، `wall_clock_running`، `wall_clock_stopped` |
| calendar_bell | `calendar_page`، `bell_brass` |
| mirror_frame | `mirror_standing`، `mirror_hand` |
| sun_cloud | `sun`، `rain_cloud`، `raindrop`، `snowflake` |
| snowglobe_spiral | `snow_globe`، `spring` |
| elephant | `elephant_side`، `elephant_front` |
| hand_point (المرحلة 27) | `art/source/hand_point.png` (موجود أصلاً) |

## أصول ناقصة اكتُشفت بمراجعة نصوص المراحل (2026-12-23)

بعد قراءة الـ 250 مرحلة وجدتُ أغراضاً تُذكر فيها ولا أصل لها. **ما يُرسم بالكود (أطر صور، شرائح، فقاعات، عجلة حظ، أزرار واجهة) لا يُطلب.** الباقي في أربع أوراق جديدة؛ يُستعمل فيها الأسلوب نفسه والخلفية الماجنتا الصلبة `#FF00FF`:

| الورقة | الأغراض | المراحل المستفيدة |
|---|---|---|
| P-10 السوق | `coin_purse` كيس نقود، `weights_set` أوزان نحاسية بلا أرقام، `gavel` مطرقة منادٍ، `digital_scale` ميزان رقمي بشاشة فارغة وزر صفر، `porter` حمّال بكيس، `slingshot` مقلاع خشبي | 39، 51، 54، 58–59، 61، 63 |
| P-11 الحارة والرحلة | `lighthouse` منارة، `boat_small` قارب صغير، `paper_boat` قارب ورقي، `cabin` كوخ بمدخنة، `fuse_box` صندوق قواطع كهرباء، `fence_wood` سياج خشبي | 23، 88، 111، 112، 118، 124، 20 |
| P-12 المختبر | `dominoes` قطع دومينو، `paper_clips` مشابك (معدنية وواحد بلاستيكي)، `thermometer` مقياس حرارة بلا أرقام، `crystal` بلورة، `cork` فلينة، `seashell` صدفة | 181، 179، 183، 188، 193، 198 |
| P-13 الزمن | `microscope_slide` شريحة بخلايا، `egg` بيضة، `sundial` مزولة، `gears` تروس | 196، 211، 220، 225 |

### أوامر ChatGPT (بعد كتلة الأسلوب)

**P-10**
```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text, no numbers. Objects: (1) a small drawstring coin purse, round and plump; (2) a set of 4 brass weights of increasing size with no numbers on them; (3) a wooden auctioneer gavel (small mallet) only; (4) a digital kitchen scale with a blank empty screen and a single small round button on the front; (5) a cute porter character from the side carrying a big sack on the back, simple friendly cartoon, no face details beyond dots for eyes; (6) a wooden Y-shaped slingshot with a rubber band.
```

**P-11**
```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text. Objects: (1) a striped lighthouse tower with a glowing lamp on top; (2) a small wooden rowing boat; (3) a folded white paper boat; (4) a small stone cabin with a chimney (no smoke) and a wooden door; (5) a gray metal electrical fuse box with its door closed and one small red lever; (6) a short section of wooden fence with 4 posts.
```

**P-12**
```
A single sheet with 6 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text, no numbers. Objects: (1) a row of 6 standing dominoes with plain dots-free faces, all upright; (2) three metal paper clips and one bright yellow plastic paper clip, clearly different material, spread apart; (3) a glass thermometer with a red liquid column and plain tick marks without numbers; (4) a faceted blue crystal with 6 clear facets; (5) a round cork stopper; (6) a spiral seashell.
```

**P-13**
```
A single sheet with 4 separate game objects, widely spaced, none touching, each fully visible. Solid flat pure magenta #FF00FF background everywhere, no shadows, no floor, no reflections, no text, no numbers. Objects: (1) a rectangular microscope glass slide showing a pattern of about 12 round pink cells with dark dots inside; (2) a white egg, plain; (3) a stone sundial with a triangular gnomon casting a short shadow, plain face without numbers; (4) a set of 3 interlocking brass gears of different sizes.
```

> الدروس نفسها: لا تطلب «شفافة»؛ اطلب الماجنتا. لو تداخلت الأغراض أعد التوليد بإضافة «increase spacing between objects».

## تحديث (2026-12-23 ليلاً): وصلت P-10…P-13 (+ ورقة إضافية P-14)

أُضيفت 28 قصاصة إلى `art/library/props/` (انظر README هناك). لم يبقَ أصل ناقص من القائمة أعلاه. معرّفات الملفات الفعلية: `coin_purse`، `weights_set`، `gavel`، `digital_scale`، `porter`، `slingshot`، `lighthouse`، `boat_small`، `paper_boat`، `cabin`، `fuse_box`، `fence_wood`، `dominoes`، `paper_clips`، `thermometer`، `crystal`، `cork`، `seashell`، `microscope_slide`، `egg`، `sundial`، `gears`، وإضافية: `hourglass_alt`، `pocket_watch`، `wall_clock_blue`، `sundial_flat`، `cuckoo_clock`، `alarm_clock_digital`.
