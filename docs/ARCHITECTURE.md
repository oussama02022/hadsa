# البنية (Godot)

```
godot/
  project.godot            1080x1920، keep_width، GL Compatibility
  export_presets.cfg       Android (APK debug يُوقَّع في CI)
  scenes/main.tscn         جذر التطبيق → scripts/app.gd
  scripts/
    app.gd                 مبدّل الشاشات + تجميع الأخطاء للنسخ التجريبية
    game_screen.gd         أساس الشاشات
    screens/               splash, menu, world_map, level_screen
    widgets/               big_button, icon_btn, level_node, scenery
    ui.gd                  ألوان وخطوط وأدوات رسم
    word_logic.gd          منطق نقي: جيران، مسارات، بحث
    levels_db.gd           قراءة data/levels.json
    save_data.gd           التقدم المحفوظ
    mascot.gd              الشخصية
    boot_logger.gd         أخطاء على الشاشة (debug)
  data/levels.json         مراحل (يُولَّد بـ tools/make_levels.py)
  tests/run_tests.gd       اختبارات headless
  tools/screenshot.gd      لقطات CI
  tools/make_levels.py     مولّد مراحل مؤقت (سيحل محله مولّد P2)
  ci/debug.keystore        مفتاح debug عام (ليس سراً)
```

## المبادئ
- **الشاشات تُبنى بالكود** (ملف `.tscn` الوحيد صغير). كل شاشة `GameScreen` فيها `setup(args)` و`app.go("اسم", {...})`.
- **المنطق النقي** في ملفات بلا واجهة (مثل `word_logic.gd`) ويُختبر في headless.
- **البيانات** في JSON، تُقرأ عبر `LevelsDB`. صيغة المرحلة الحالية: `{id, world, cols, rows, letters[], targets[]}`. سيتوسّع في P2 (كلمات إضافية، قيود، نوع المرحلة `kind`).
- **الإطار 1080×1920 ثابت** يتوسط الشاشة الأطول. الخلفيات تمتد خارجه.
- **اللمس:** أحداث الفأرة (محاكاة اللمس مفعّلة افتراضياً). السحب على الخريطة يميّز النقر من التمرير بعتبة 22px.
- أخطاء `SCRIPT ERROR` تُفشل CI.

## نقاط معروفة
- خط Cairo يهبط بالحرف: حروف البلاطات تُرسم بخط أساس محسوب (`level_screen.gd`).
- `Label` لا يتوسط الحروف العربية رأسياً بدقة، فاستعمل `draw_string` عند الحاجة لتوسّط دقيق.
