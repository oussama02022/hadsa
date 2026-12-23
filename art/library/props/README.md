# art/library/props — أغراض المشاهد (شفافة)

قُصَّت من أوراق ChatGPT (خلفية ماجنتا `#FF00FF`) بـ `tools/art_pipeline/library_ingest.py`: إزالة الماجنتا مع فكّ مزج الحواف، ثم قصّ كل غرض منفصل (WebP جودة 92، أقصى ضلع 640). `index.json` يربط كل ملف برمز الورقة (P-01…) في `docs/SCENE_ASSETS.md`.

| الورقة | العدد | الملفات |
|---|---|---|
| P-01 | 8 | `lamp_on`، `lamp_off`، `wall_switch`، `faucet`، `glass_green`، `pillow`، `alarm_clock`، `door` |
| P-02 | 8 | `window_curtains`، `cat_sit`، `cat_sleep`، `cat_peek`، `fridge_open`، `tv_old`، `rug_round`، `safe` |
| P-03 | 16 | `apple_red`، `orange`، `grapes`، `bananas`، `watermelon`، `apple_green`، `crate`، `basket`، `scale_balance`، `coins_pile`، `banknote`، `jar_clay`، `teapot`، `spice_jar`، `pot_blue`، `barrel` |
| P-03b | 3 | `coin_front`، `coin_tilted`، `coins_pile_small` |
| P-04 | 14 | `lantern_lit`، `lantern_unlit`، `candle_lit`، `candle_short`، `moon_full`، `star_a`، `star_b`، `star_c`، `star_d`، `dog_sleep`، `dog_awake`، `bird_perched`، `bird_flying`، `key_old` |
| P-05 | 9 | `train`، `bridge_stone`، `tent`، `bicycle`، `signpost`، `car_old`، `windmill`، `turtle`، `rabbit` |
| P-06 | 12 | `books_stack`، `ladder`، `pencil_red`، `pencil_cap`، `quill`، `ink_bottle`، `magnifier`، `bulb_on`، `bulb_off`، `letter_blocks`، `globe`، `candelabra` |
| P-07 | 16 | `pill_yellow`، `pill_purple`، `pill_cyan`، `btn_red`، `btn_green`، `btn_blue`، `dialog_frame`، `test_tubes_rack`، `flask`، `beaker`، `magnet`، `battery`، `torch`، `pendulum`، `balloon_red`، `ball_blue` |
| P-08 | 12 | `wall_clock`، `hourglass`، `calendar_page`، `bell_brass`، `sun`، `rain_cloud`، `raindrop`، `mirror_standing`، `mirror_hand`، `snowflake`، `snow_globe`، `spring` |
| P-08b | 2 | `wall_clock_running`، `wall_clock_stopped` |
| P-09 | 4 | `elephant_side`، `elephant_front`، `mouse`، `ruler` |
| P-10 | 6 | `coin_purse`، `weights_set`، `gavel`، `digital_scale`، `porter`، `slingshot` |
| P-11 | 6 | `lighthouse`، `boat_small`، `paper_boat`، `cabin`، `fuse_box`، `fence_wood` |
| P-12 | 6 | `dominoes` (6 قطع في قصاصة واحدة)، `paper_clips` (5 مشابك: 4 معدنية وواحد أصفر)، `thermometer`، `crystal`، `cork`، `seashell` (محارة مروحية لا لولبية) |
| P-13 | 4 | `microscope_slide`، `egg`، `sundial`، `gears` (3 تروس متداخلة في قصاصة واحدة) |
| P-14 (إضافية جاءت من ChatGPT) | 6 | `hourglass_alt`، `pocket_watch`، `wall_clock_blue` (تشير 3:00)، `sundial_flat`، `cuckoo_clock`، `alarm_clock_digital` (شاشة فارغة) |

## ملاحظات صادقة
- **لم تُستعمل في اللعبة بعد** ولم تُرَ على هاتف. هي مادة جاهزة لوكلاء المشاهد.
- `flask` و`beaker` كانتا متداخلتين في الورقة: قُطعتا عند حدّ تقريبي، فقد تجد حافة صغيرة مقصوصة عند قاعدة الدورق/جدار الكأس.
- `wall_clock` (P-08) والساعتان `wall_clock_running`/`wall_clock_stopped` (P-08b): الأولى من ورقة P-08 والأخريان من التصحيح الذي طُلب لأن P-08 فيها ساعة واحدة فقط.
- `coin_front` و`coin_tilted` و`coins_pile_small` (P-03b) تكمّل P-03 (العملة المفردة المطلوبة).
- `raindrop` قطرة منفصلة خرجت من السحابة بالقصّ؛ السحابة `rain_cloud` تحمل قطرتين.
- `star_a…d` في P-04 نجوم متفرقة بأحجام مختلفة (النص يقول «a few stars»).
- `pencil_cap` غطاء القلم الأحمر (النص: قلم أحمر بلا غطاء).
- الحروف على `letter_blocks` هي الاستثناء الوحيد المسموح للنص (ب ت ث ج ح خ).
- **P-10…P-14 (2026-12-23):** قُصَّت بـ `key_magenta` و`cut` من `tools/art_pipeline/library_ingest.py` مع ترتيب يدوي للصفوف؛ ورقة P-12 قُصَّت بمستطيلات يدوية لأن الدومينو والمشابك أغراض متعددة تُعدّ غرضاً واحداً. الأوراق الأصلية محفوظة في `_sheets/` (WebP جودة 85) لإعادة القصّ.
- `paper_clips`: خمسة مشابك لا أربعة (الأمر طلب 3 معدنية + 1 بلاستيكية)، والأصفر هو البلاستيكي.
- `sundial` و`sundial_flat` متشابهتان (ورقتان مختلفتان)؛ `sundial` أقرب لما طلبتُ، وعليها ظلّ مرسوم على اللوح.
- لم تُرَ على هاتف.
