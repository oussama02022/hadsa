# صيغة ملف المرحلة (LEVEL_SCHEMA) — الإصدار 1

> مسودة. تُثبَّت نهائياً في الخطوة 2 مع الاختبارات وأداة الفحص `tools/validate_levels`.

## قواعد عامة
- كل مرحلة ملف JSON مستقل. المحتوى منفصل عن الكود.
- **الإحداثيات نسبية للصورة من 0 إلى 1** (لا بكسلات).
- النصوص بنسختين: `ar` و`en`، ويعرض التطبيق لغة اللاعب فقط.
- المعرّف `id` ثابت ولا يعتمد على الترتيب؛ الترتيب في `order`.
- المحتوى المحلي قابل للاستخراج من التطبيق؛ لا يُعامَل كسرّ.

## الحقول المشتركة
| الحقل | النوع | ملاحظة |
|---|---|---|
| `schemaVersion` | int | 1 |
| `id` | string | فريد، مثل `p01_l001` |
| `packId` | string | |
| `order` | int | الترتيب داخل الحزمة |
| `type` | `touch` \| `drag` \| `doubt` | |
| `difficulty` | `easy` \| `medium` \| `hard` | |
| `asset` | string | مسار الصورة (WebP) |
| `imageAspectRatio` | number | عرض ÷ ارتفاع |
| `languageDependent` | bool | `true` إن اعتمد اللغز على لغة بعينها |
| `text.ar` / `text.en` | object | `title`, `instruction`, `hints[]`, `aha` |
| `reward.coins` | int | |
| `contentVersion` | int | |

## `touch`
```json
"touch": {
  "target": { "shape": "circle", "x": 0.72, "y": 0.34, "radius": 0.055 },
  "warmRadii": { "near": 0.15, "close": 0.08 }
}
```
مناطق القرب: بعيد ← قريب (`near`) ← قريب جداً (`close`) ← نجاح داخل `target`.

## `drag`
```json
"drag": {
  "items": [ { "id": "key1", "startX": 0.2, "startY": 0.8 } ],
  "slots": [ { "id": "door1", "x": 0.6, "y": 0.3, "radius": 0.07, "accepts": "key1" } ]
}
```

## `doubt`
```json
"doubt": {
  "decoys": [ { "x": 0.5, "y": 0.5, "radius": 0.1, "nudge": "key" } ],
  "answer": { "shape": "circle", "x": 0.2, "y": 0.7, "radius": 0.08 }
}
```
الضغط على `decoy` يعطي تلميحاً (`nudge`) لا عقوبة.

## قواعد أداة الفحص (الخطوة 2)
معرّفات مكررة، صور مفقودة، حقول فارغة في أي من اللغتين، إحداثيات خارج 0..1، تلميحات ناقصة، `answer` غير موجود.

## معادلة اللمس
تحويل إحداثيات اللمس من الشاشة إلى الصورة مع حساب مساحة الرسم الفعلية (fit/letterbox)، ثم القسمة على أبعاد الصورة المرسومة. تُكتب لها اختبارات للحواف وتغيير الاتجاه والمقاسات.
