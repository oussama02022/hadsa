# المعمارية: الحالية والمستهدفة

> هذه الوثيقة تصف **ما هو موجود** (مُتحقَّق منه بقراءة الكود في `CODE_AUDIT.md`) و**ما نريد الوصول إليه**، وكيف ننتقل بينهما **تدريجياً دون إعادة كتابة شاملة**. القاعدة: لا نعيد هيكلة شيء قبل أن تفرض ذلك مهمة حقيقية.

## 1. المبادئ

1. **المحتوى بيانات لا كود.** كل مرحلة ملف JSON. إضافة مرحلة لا تغيّر Kotlin.
2. **المنطق نقي.** كل ما يقرر نجاح اللاعب يقع في `domain` بلا اعتماد على Android، ويُختبر بوحدات اختبار.
3. **الواجهة رقيقة.** الشاشة تترجم لمسة اللاعب إلى حدث، وتعرض حالة. لا قرارات لعب داخلها.
4. **الحالة تنجو من تغيّر الإعدادات.** لا تضيع مرحلة اللاعب بتدوير الهاتف.
5. **الفشل لا ينهار.** مرحلة معطوبة لا تُسقط التطبيق ولا تختفي بصمت في نسخة debug.
6. **بلا إفراط.** لا Hilt ولا وحدات متعددة ولا Clean Architecture احتفالية. نضيف بنية حين يظهر الألم.

## 2. الوضع الحالي (مُتحقَّق منه)

```
app/src/main/java/app/hadsa/
  MainActivity.kt        شاشة بـ enum محلي + remember؛ يبني المستودعات يدوياً
  AppLanguage.kt         اللغات (ARABIC / ENGLISH) و tag
  LanguageStore.kt       حفظ اختيار اللغة
  domain/
    Level.kt             نماذج: Level, LevelType{TOUCH,DRAG,DOUBT}, Circle, ...
    LevelParser.kt       JSON -> Level (للغة واحدة)
    LevelMap.kt          نموذج الخريطة
    Progress.kt          Progress + LevelProgress (فتح/أول مرحلة مفتوحة)
    TouchLogic.kt        تصنيف القرب Proximity{FAR,NEAR,CLOSE,HIT}
    TouchPuzzleState.kt / DragPuzzleState.kt / DoubtPuzzleState.kt
  data/
    LevelRepository.kt   يقرأ assets/levels/<pack>/*.json
    ProgressRepository.kt DataStore (completed_levels, coins)
  ui/
    PlayScreen.kt        يختار الشاشة حسب النوع
    TouchPuzzleScreen / DragPuzzleScreen / DoubtPuzzleScreen
    PuzzleCommon.kt      PuzzleScaffold + ألوان/أحجام الوهج + نصوص القرب
    LevelMapScreen.kt, Haptics.kt
```

**الاعتماديات الحالية:** core-ktx، appcompat، activity-compose، compose BOM (ui، foundation، material3)، datastore-preferences. اختبارات: junit وorg.json. **لا يوجد:** lifecycle-viewmodel، navigation، صور (Coil)، اختبارات Compose، Hilt.

**البناء:** Gradle (إصدار 8.11.1 يُثبَّت في CI)، `minSdk 26`، `targetSdk/compileSdk 36`، Java 17.

## 3. البنية المستهدفة

```
app.hadsa
  app/         MainActivity، AppNav (مسارات)، AppContainer (تجميع يدوي للاعتماديات)
  core/        Dispatchers، Clock، Logger، Result مساعد
  domain/
    model/     Level, Chapter, Pack, Circle, ...
    content/   LevelParser, ManifestParser, LoadReport
    puzzle/    PuzzleEngine + (TouchEngine, DragEngine, DoubtEngine, ...) + FeedbackCue
    progress/  Progress, LevelProgress, LevelRecord (نجوم/تلميحات)
  data/
    content/   ContentSource (Assets الآن، Play Asset Delivery لاحقاً)
    progress/  ProgressRepository (+ ترحيل المخطط)
    settings/  SettingsRepository
    image/     ImageLoader (تصغير + ذاكرة مؤقتة)
  feedback/    FeedbackPlayer، HapticProfile، SoundPlayer
  ui/
    home/ map/ play/ journal/ settings/ components/ theme/
```

**لا يُنفَّذ هذا التحويل دفعة واحدة.** الانتقال مرتب في القسم 9.

## 4. عقد محرك اللغز (PuzzleEngine)

المشكلة: لكل نوع الآن ملف حالة وملف شاشة، وكل نوع جديد سيضيف ملفين ويعدّل `PlayScreen` و`LevelRepository.SUPPORTED`. العقد المقترح يجعل إضافة نوع = **محرك + شاشة + تسجيل واحد**.

```kotlin
/** مدخلات اللاعب بعد تحويلها من اللمس الخام إلى أحداث لغزية. */
sealed interface PuzzleInput
data class Tap(val x: Double, val y: Double) : PuzzleInput          // إحداثيات نسبية 0..1
data class DragMove(val itemId: String, val x: Double, val y: Double) : PuzzleInput
data class DragRelease(val itemId: String, val x: Double, val y: Double) : PuzzleInput
data object RevealHint : PuzzleInput

/** إشارات الإحساس التي يحوّلها FeedbackPlayer إلى اهتزاز/صوت/وهج حسب الإعدادات. */
enum class FeedbackCue {
    FAR, NEAR, CLOSE, HIT,
    NUDGE, SLOT_GLOW, ITEM_PLACED, ITEM_RETURNED, HINT_REVEALED
}

sealed interface Outcome { data object Solved : Outcome }

data class Reduction<S>(
    val state: S,
    val cues: List<FeedbackCue> = emptyList(),
    val outcome: Outcome? = null,
)

interface PuzzleEngine<S> {
    fun initial(level: Level): S
    fun reduce(level: Level, state: S, input: PuzzleInput): Reduction<S>
}
```

**قواعد العقد:**
- `reduce` دالة **نقية**: نفس الدخل ينتج نفس الخرج، بلا وقت ولا عشوائية ولا Android.
- الحالة `S` غير قابلة للتعديل (data class).
- الإشارات `cues` هي **الوحيدة** التي تتحدث مع الحواس؛ المحرك لا يعرف الاهتزاز.
- `Outcome.Solved` يُرسَل مرة واحدة؛ الطبقة العليا هي التي تضمن idempotent عبر `Progress.complete`.

**الانتقال من الكود الحالي:** المنطق الموجود (دوال `onTap` و`revealHint` كامتدادات على `TouchPuzzleState`) يبقى كما هو ويُغلَّف بمحوِّل (`TouchEngine`) **دون تغيير الاختبارات القائمة**. الاختبارات الحالية هي شبكة الأمان.

**سجل الأنواع:**
```kotlin
object PuzzleRegistry {
    val engines: Map<LevelType, PuzzleEngine<*>>
    val screens: Map<LevelType, @Composable (PuzzleScreenArgs) -> Unit>
}
```
يحلّ محل `when (level.type)` في `PlayScreen` ومحل `SUPPORTED` في `LevelRepository`.

## 5. الحالة والملاحة

### 5.1 الحل السريع (P1، T-110 وT-111)
- استبدال `remember` بـ `rememberSaveable` لـ `screen` و`startIndex`، وإضافة `BackHandler` في كل شاشة غير الرئيسية: لعب → خريطة → رئيسية → (الخروج). 
- قفل الاتجاه على **عمودي** للهواتف (`android:screenOrientation="portrait"` أو `sensorPortrait`) إلى أن نقرر دعم الأفقي (قرار D10 في `DECISIONS.md`). هذا يحل A-02 بأقل تكلفة ويحمي تصميم اللوحات.
- `levels` تُعاد قراءتها من `LevelRepository` عند الحاجة بدل حفظها.

### 5.2 الهدف (P2)
- إضافة `lifecycle-viewmodel-compose` و`navigation-compose`.
- `PlayViewModel` يملك: المرحلة الحالية، حالة المحرك، ويستقبل `PuzzleInput`، ويُصدر `StateFlow<PlayUiState>` وقناة أحداث لمرة واحدة (`Solved`).
- المسارات: `picker`، `home`، `chapters`، `map/{chapterId}`، `play/{levelId}`، `journal`، `settings`.
- الحالة في الـ ViewModel تنجو من التدوير ولا تنجو من قتل العملية، وهذا **مقبول**: التقدم يُحفظ عند النجاح فقط، والمرحلة غير المكتملة تبدأ من جديد.

قرار الانتقال إلى Navigation Compose مؤجل لحين وجود أكثر من خمس شاشات (ADR-007).

## 6. المحتوى

### 6.1 ملف الفهرس (manifest)
يُضاف `app/src/main/assets/levels/manifest.json` كمصدر وحيد للترتيب والفصول (T-120):
```json
{
  "manifestVersion": 1,
  "chapters": [
    { "id": "ch01", "order": 1, "packId": "pack01",
      "title": { "ar": "البيت", "en": "Home" },
      "levels": ["p01_l001", "p01_l002"] }
  ]
}
```
الترتيب يُقرأ من الفهرس لا من `order` في كل ملف (يُبقى الحقل للتوافق ويُفحص تطابقه). هذا يجعل إعادة ترتيب المراحل تعديل ملف واحد.

### 6.2 تقرير التحميل
`LevelRepository.loadLevels` ترجع `LoadReport(levels, problems)` بدل قائمة صامتة. في نسخة debug تظهر `problems` على الشاشة الرئيسية بشريط أحمر. في release تُسجَّل فقط.

### 6.3 مصدر المحتوى
`ContentSource` واجهة صغيرة (`list(dir)`، `open(path)`) بتنفيذ `AssetContentSource`. حين يتجاوز المحتوى الحد المقبول للحجم يُضاف تنفيذ ثانٍ للحزم القابلة للتنزيل (Play Asset Delivery أو ما يعادلها وقتها) **دون تغيير المستهلكين**.

## 7. الصور

- `ImageLoader` يحسب `inSampleSize` من عرض اللوحة الفعلي بالبكسل، ويفك الترميز على `Dispatchers.IO`، ويخزن في `LruCache` بحجم (ذاكرة التطبيق ÷ 8).
- يُحمَّل أول المرحلة التالية مسبقاً أثناء عرض «آه!».
- في الواجهة: `produceState` يعرض هيكلاً (placeholder) حتى يجهز.
- قرار: **تنفيذ ذاتي صغير** أم **Coil**؟ التوصية: Coil إن لم تكن هناك مشكلة ترخيص أو حجم (ADR-008)؛ هو مجرَّب في الإنتاج ويتولى الذاكرة والتصغير. يتحقق الوكيل من الإصدار الحالي وقت التنفيذ.

## 8. التخزين

### 8.1 التقدم
`DataStore Preferences` (الحالي) يبقى. يُضاف:
- المفتاح `schema_version` (عدد صحيح، يبدأ بـ 1 للبيانات الحالية).
- ترحيل: قائمة `migrations` مرتبة؛ كل ترحيل يرفع النسخة بدالة نقية قابلة للاختبار.
- سجل لكل مرحلة (نجوم، تلميحات مستعملة) كنص مضغوط تحت مفتاح لكل مرحلة، أو كائن JSON واحد: **بنية واحدة يختارها منفّذ T-501** مع اختبارات ترحيل من النسخة الحالية.
- لا نغيّر أسماء المفاتيح الحالية (`completed_levels`, `coins`) لأن تغييرها يُضيّع تقدم من جرّب.

### 8.2 الإعدادات
`SettingsRepository` منفصل عن التقدم (`DataStore` ثانٍ): اهتزاز، صوت، موسيقى، تقليل الحركة، (اللغة تبقى في `LanguageStore` حالياً ثم تُدمج).

### 8.3 النسخ الاحتياطي
`allowBackup="true"` الآن. القرار (D12): هل نريد أن يُستعاد تقدم اللاعب على جهاز جديد؟ التوصية: **نعم** مع قاعدة ثبات المعرّفات. تُحدَّد قواعد `dataExtractionRules` لاستثناء ملفات الإعدادات المرتبطة بالجهاز إن لزم.

## 9. طبقة الإحساس (Feedback)

الاهتزاز والصوت والوهج ثلاث قنوات للإشارة نفسها. تُفصَل في `FeedbackPlayer`:

```kotlin
interface FeedbackPlayer { fun play(cue: FeedbackCue) }
```
- `HapticProfile`: جدول `FeedbackCue -> VibrationSpec` قابل للضبط من لوحة المعايرة (T-106) ويحمل بدائل للأجهزة بلا تحكم في الشدة.
- `SoundPlayer` يعتمد `SoundPool` للمؤثرات القصيرة (T-209).
- كل شيء يحترم `SettingsRepository` ويمكن استبداله بنسخة وهمية في الاختبار.
- الوهج البصري يبقى في Compose (لا يمر عبر `FeedbackPlayer`) لكنه يقرأ نفس `FeedbackCue`، فتتطابق القنوات الثلاث دائماً.

## 10. الخيوط والأداء (قواعد صلبة)

1. لا قراءة ملفات ولا فك صور ولا JSON على الخيط الرئيسي.
2. لا تخصيص كائنات داخل `pointerInput` عند كل حركة سحب (أعِد استعمال الكائنات).
3. `reduce` يجب أن يكتمل في أقل من 1 مللي ثانية على جهاز ضعيف (تُقاس في اختبار).
4. صورة واحدة فقط مفكوكة في الذاكرة + التالية مسبقاً.
5. لا رسوم متحركة غير قابلة للإيقاف عند تفعيل «تقليل الحركة».

## 11. الأخطاء والتسجيل

- لا `!!` في الكود الجديد. لا `catch (e: Exception)` صامت: إما تسجيل بوسم `Hadsa/<Class>` أو إظهار في `LoadReport`.
- لا بيانات شخصية في السجل. لا معرّفات جهاز.
- مرحلة معطوبة: تُتجاهل مع تسجيل (release) أو شريط تحذير (debug)، ولا تُسقط الخريطة.

## 12. حقن الاعتماديات

`AppContainer` كائن بسيط يُنشأ في `Application` ويحمل: `LevelRepository`, `ProgressRepository`, `SettingsRepository`, `ImageLoader`, `FeedbackPlayer`. تصل الـ ViewModels إليه عبر `ViewModelProvider.Factory`. **لا Hilt/Dagger/Koin** (ADR-009) إلى أن يكبر الرسم البياني فعلاً.

## 12ب. أدوات التطوير (نسخة debug فقط)

- شاشة مخفية «معايرة» (T-106): ضبط مدة وشدة كل مستوى اهتزاز، ومعاينة الوهج، ورؤية نصف القطر `near/close/target` فوق الصورة.
- تراكب لإظهار منطقة الهدف (دوائر) على كل لغز.
- زر «افتح كل المراحل» و«امسح التقدم».
- تُعزل بـ `BuildConfig.DEBUG` ولا تدخل release أبداً.

## 13. أسلوب الكود

- Kotlin الرسمي. المعرّفات بالإنجليزية. التعليقات في `domain` بالعربية (كما هو سائد الآن) ويُحافَظ على ذلك لتجانس الملفات.
- اسم الملف = اسم الصنف الرئيسي. لا ملفات «Utils».
- كل دالة منطق جديدة في `domain` لها اختبار في `app/src/test/java/app/hadsa/` بنفس نمط التسمية الحالي (`XxxTest.kt`).
- لا تعديل لاختبار قائم ليمرّ؛ إن كان الاختبار خاطئاً صحّحه وفسّر السبب في الـ PR.

## 14. خريطة ملكية الملفات (لتجنب التعارض)

| الملف/المجلد | المسار الأساسي | ملاحظة |
|---|---|---|
| `domain/**` | A | تعديل منطق اللعب فقط من A |
| `ui/**` | A | |
| `data/**` | A | |
| `app/src/main/assets/levels/**` | B (محتوى) | A لا تعدّل المراحل إلا لإصلاح خطأ |
| `app/src/main/res/values*/strings.xml` | مشترك | انظر قاعدة النصوص في `WORKFLOW.md` |
| `app/src/main/assets/**` (صور) و`docs/ASSETS.md` | C | |
| `tools/**` و`.github/**` | D | |
| `docs/MASTER_PLAN.md`, `docs/DECISIONS.md` | صاحب المشروع / وكيل التخطيط | الوكلاء الآخرون يقترحون ولا يغيّرون |
| `docs/HANDOFF.md` | الجميع (إضافة فقط) | |
| `docs/RELEASE_CHECKLIST.md`, متجر | E | |

## 15. سياسة الاعتماديات

إضافة اعتمادية = قرار صغير يُسجَّل في `DECISIONS.md` مع: الغرض، البديل بلا مكتبة، الحجم المضاف، الترخيص، وإصدار مُتحقَّق منه وقت التنفيذ. المرشحة المتوقعة: `lifecycle-viewmodel-compose`، `navigation-compose`، Coil، مكتبات اختبار Compose (`ui-test-junit4`) و`androidx.test`. ممنوع: مكتبات الإعلانات والتحليلات قبل P7/P6 وقرار المالك.

## 16. خطة الانتقال التدريجي

| الخطوة | المهمة | يغيّر | يكسر شيئاً؟ |
|---|---|---|---|
| 1 | T-110، T-111 | `MainActivity`، Manifest | لا |
| 2 | T-112 | `LevelRepository`، `rememberLevelImage` | لا |
| 3 | T-120 | فهرس المحتوى | لا (متوافق) |
| 4 | T-113 | `SettingsRepository`، `Haptics` | لا |
| 5 | T-305 | `PuzzleEngine` + سجل | **لا** إن حُميت الاختبارات الحالية |
| 6 | ViewModel + Navigation | `ui/**` | لا |
| 7 | تقسيم الحزم إلى المجلدات المستهدفة | كل الملفات | نقل فقط، بلا تغيير سلوك |

الخطوة 7 تُنفَّذ في PR مخصَّص لا يحتوي على أي تغيير آخر (نقل ملفات فقط) ليسهل مراجعته.
