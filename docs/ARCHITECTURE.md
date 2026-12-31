# ARCHITECTURE.md — التصميم المعماري
**الإصدار:** 0.1 — **المنصة:** Android Native — **النمط:** Modular Offline-first

## 1. القرارات المعمارية
- Kotlin وJetpack Compose وMaterial 3.
- Modular monolith كبداية؛ لا حاجة إلى Microservices في الإصدار الأول.
- طبقات Presentation / Domain / Data.
- Room مصدر القراءة المحلي للبيانات المنظمة.
- DataStore للإعدادات.
- WorkManager للتحديثات المؤجلة.
- Coroutines وFlow وViewModel.
- Navigation Compose.
- Coil للصور.
- AndroidX Media3 (ExoPlayer) لتشغيل البث داخل التطبيق، بما في ذلك HLS.
- لا حساب إلزامياً في الإصدار الأول.
- لا Backend إلا عند ثبوت الحاجة؛ المشاركة العائلية تؤجل.

## 2. مخطط الطبقات
```mermaid
flowchart TB
 UI[Compose UI] --> VM[ViewModels / StateFlow]
 VM --> UC[Domain Use Cases]
 UC --> R[Repository Interfaces]
 R --> L[Local Sources]
 R --> N[Remote Sources]
 L --> DB[(Room)]
 L --> FS[(Offline Files / Map Packs)]
 L --> DS[(DataStore)]
 N --> API[Approved Official APIs]
 N --> WEB[Official Pages / Deep Links]
 N --> MED[Licensed Media Providers]
 W[WorkManager] --> SYNC[Refresh / Sync]
 SYNC --> R
```
لا تتصل الشاشات مباشرة بالشبكة أو Room. كل Repository يقرأ محلياً ويحدّث البيانات من المصدر الخارجي عند توفره.

## 3. وحدات Gradle المقترحة
```text
:app
:core:common
:core:model
:core:designsystem
:core:ui
:core:database
:core:datastore
:core:network
:core:media
:core:maps
:core:location
:core:notifications
:core:testing
:data:trip
:data:rituals
:data:religiouscontent
:data:crowding
:data:maps
:data:media
:data:officialdirectory
:data:prayer
:feature:onboarding
:feature:home
:feature:trips
:feature:packing
:feature:rituals
:feature:counter
:feature:crowding
:feature:maps
:feature:media
:feature:library
:feature:officialhelp
:feature:prayer
:feature:settings
```
يمكن دمج الوحدات الصغيرة في بداية التنفيذ مع الحفاظ على حدود المسؤولية وواجهات الاعتماد.

## 4. مسؤوليات الطبقات
- Presentation: Compose Screens وViewModels وحالات UI والأحداث.
- Domain: Use Cases وقواعد الأعمال ونماذج مستقلة عن Android.
- Data: Repositories وRoom DAOs ومهايئات الشبكة وMappers.
- Core: التصميم والشبكة وقاعدة البيانات والموقع والخرائط والوسائط والإشعارات.

## 5. التقنيات المقترحة
Kotlin، Compose، Material 3، Navigation Compose، ViewModel، StateFlow، Coroutines، Room، DataStore، WorkManager، Kotlinx Serialization، Retrofit أو Ktor (اختيار واحد بعد تجربة إثبات مفهوم)، Coil، Media3 عند السماح، Hilt أو Koin (اختيار واحد)، JUnit، Turbine، MockWebServer، Compose UI Tests، Macrobenchmark وBaseline Profiles.

## 6. نماذج البيانات الرئيسية
```kotlin
data class Trip(
    val id: String,
    val title: String,
    val tripType: TripType,
    val startDate: Instant?,
    val endDate: Instant?,
    val activeStageId: String?,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class FlightSegment(
    val id: String,
    val tripId: String,
    val airline: String?,
    val flightNumber: String?,
    val departureAirport: String,
    val arrivalAirport: String,
    val departureAt: Instant?,
    val arrivalAt: Instant?,
    val routePolyline: String?,
    val routeSource: String?,
    val routeFetchedAt: Instant?,
    val routeConfidence: String?
)

data class Stay(
    val id: String,
    val tripId: String,
    val city: City,
    val propertyName: String,
    val address: String?,
    val latitude: Double?,
    val longitude: Double?,
    val checkIn: Instant?,
    val checkOut: Instant?
)

data class Transfer(
    val id: String,
    val tripId: String,
    val mode: TransportMode,
    val from: String,
    val to: String,
    val departureAt: Instant?,
    val arrivalAt: Instant?,
    val officialBookingUrl: String?
)

data class CounterSession(
    val id: String,
    val tripId: String?,
    val counterType: CounterType, // TAWAF or SAI
    val count: Int,               // 0..7
    val startedAt: Instant,
    val updatedAt: Instant
)

data class LiveStatus(
    val id: String,
    val locationId: String,
    val crowdLevel: CrowdLevel?,
    val statusKind: StatusKind, // LIVE, ESTIMATED, CACHED, UNAVAILABLE
    val sourceId: String,
    val observedAt: Instant?,
    val fetchedAt: Instant?,
    val expiresAt: Instant?
)

data class MediaItem(
    val id: String,
    val title: String,
    val category: MediaCategory,
    val providerName: String,
    val canonicalUrl: String,
    val playbackMode: PlaybackMode,
    val liveState: LiveState,
    val language: String?,
    val rightsVerifiedAt: Instant?
)
```
يجب أن يتضمن نموذج المحتوى الشرعي النص، النوع، المصدر الأصلي، الكتاب والباب والرقم/الطبعة، الراوي، التخريج، الدرجة، اسم الحاكم، المذهب، الجهة/العالم، حالة المراجعة، المراجع وتاريخ المراجعة. لا يكفي تخزين درجة الحديث دون نسبتها إلى من حكم عليه.

## 7. جداول Room المقترحة
trips، flight_segments، stays، transfers، packing_items، ritual_guides، ritual_progress، counter_sessions، counter_events، religious_contents، religious_translations، religious_sources، source_records، map_packs، points_of_interest، live_status، media_items، official_agencies، agency_contacts، favorites، sync_metadata.

- استخدام Foreign Keys وIndices وMigrations مختبرة.
- تنفيذ Transaction لتحديث العداد وسجل الحدث معاً.
- حفظ الصور والخرائط كملفات، لا كـ BLOB داخل Room.
- الاحتفاظ بتاريخ نسخ المحتوى الشرعي المعتمد.

## 8. Offline-first والمزامنة
- Room والملفات المحلية مصدر القراءة الأساسي.
- الشبكة للتحديث فقط؛ لا تنتظر الواجهة الشبكة لعرض المحتوى المحلي.
- كل Repository يجمع Local وRemote.
- WorkManager للتحديث وفق الشبكة والبطارية.
- تنزيل الخرائط باختيار المستخدم مع عرض الحجم والمساحة المطلوبة.
- لا polling متكرر في الخلفية لحالة الازدحام.
- كل بيانات متغيرة تحمل fetchedAt وexpiresAt وحالة stale.
- الرحلة والعدادات والحقيبة محلية.
- الازدحام والبث يحتاجان اتصالاً؛ Offline يعرض آخر حالة محفوظة بتاريخها، ولا يدعي أنها مباشرة.

## 9. التكاملات ومصادرها

### 9.1 الازدحام
الأولوية API رسمي موثق ومسموح، ثم اتفاق أو تغذية بيانات معتمدة. عند عدم توفر ذلك، تعرض الشاشة داخل التطبيق حالة «غير متاح» دون تخمين ودون تحويل المستخدم إلى متصفح خارجي. لا scraping.
روابط الاستكشاف التي قدمها المالك:
- https://makkahlive.org/tools/makkah-map
- https://makkahlive.org/tools/madinah-map
- https://alharamain.gov.sa/public/?page=home_ar
وجود صفحة عامة لا يعني وجود API أو حق إعادة استخدام بياناتها.

### 9.2 الخرائط
اختبار مزود يدعم Offline والترخيص. خيارات الدراسة: MapLibre مع بيانات مرخصة، أو مزود تجاري يدعم Offline وفق شروطه. فصل واجهة الخريطة عن مصدر البلاطات. لا نسخ لخرائط طرف ثالث دون إذن.

### 9.3 المرئيات
- قناة شؤون الأئمة والمؤذنين: https://www.youtube.com/@Emam_moathen/videos
- التحقق من القنوات الرسمية وروابط بث مكة والمدينة والصلوات قبل النشر.
- البث: مشغل Media3 داخل التطبيق يشغّل روابط HLS لقناتي القرآن الكريم والسنة النبوية، مع رابط احتياطي لكل قناة (قرار مالك المنتج، 31 ديسمبر 2026).
- عند تعذر التشغيل، يجرب المشغل الرابط الاحتياطي ثم يعرض رسالة خطأ داخل التطبيق.
- لا تنزيل ولا تسجيل للبث.
- لا يتم ضبط Live state إلا بناءً على بيانات موثوقة من المصدر.

### 9.4 الطيران والميقات
Flight Provider Adapter اختياري بعد مراجعة الترخيص والتغطية. رقم الرحلة لا يحدد المسار الفعلي. GPS قد لا يتاح. التنبيه تقديري ومبكر ويعرض المصدر والثقة. تعليمات الطاقم والجهة الشرعية مقدمة.

### 9.5 الجهات الرسمية
كل رقم مربوط بجهة ومصدر وتاريخ تحقق ونطاق جغرافي. لا تحديث تلقائي من مصادر غير رسمية. يجب إظهار أن بعض الأرقام المجانية قد لا تعمل من خارج السعودية.

## 10. سجل المصادر والتوثيق الشرعي
لكل مصدر: sourceId، الاسم، الرابط، نوع المصدر، مستوى السلطة، الترخيص/الإذن، تاريخ آخر تحقق، وملاحظات.

سير اعتماد المحتوى:
```mermaid
flowchart LR
 D[Draft] --> V[Source Verification]
 V --> R[Religious Review]
 R --> T[Translation Review]
 T --> A[Approval]
 A --> P[Publish Version]
 P --> H[Audit History]
```
لا نشر آلي من الذكاء الاصطناعي. كل تعديل يحتفظ بالنسخة السابقة، ويمكن سحب مادة مع تسجيل السبب، ولا يُخفى اختلاف العلماء.

## 11. الخصوصية والأمان
- لا حساب إلزامياً.
- تخزين الرحلات والعدادات محلياً.
- الموقع عند الحاجة وبأقل صلاحية مناسبة؛ لا تتبع دائم.
- لا رفع افتراضي لبيانات الجواز أو الحجوزات.
- Android Keystore عند الحاجة لمفاتيح أو نسخ مشفرة.
- عدم وضع أسرار API داخل APK.
- HTTPS، مراجعة Dependencies، وعدم تسجيل بيانات شخصية في Logs.
- سياسة حذف وخصوصية واضحة، وData Safety مطابق للسلوك الفعلي.

## 12. الإشعارات والخدمات الخلفية
WorkManager للمهام المؤجلة؛ AlarmManager فقط للتنبيهات الدقيقة التي تستحق وتستوفي سياسات Android. لا GPS مستمر. تنبيه الميقات يحتاج آلية احتياطية وتوضيح أنه تقديري. احترام Doze وقيود الخلفية والأذونات.

## 13. الاختبارات
- Unit: Timeline، المناطق الزمنية، العدادات 0..7، Undo، freshness، وقواعد المصادر.
- Integration: Room migrations، repositories، انقطاع الشبكة، استعادة الحالة، وحزم الخرائط.
- UI: RTL/LTR، الخطوط، الشاشات الصغيرة والكبيرة، TalkBack، Offline/Error، واستخدام العداد بيد واحدة.
- Performance: Startup، Macrobenchmark، الذاكرة والبطارية، الأجهزة الاقتصادية، وحجم التطبيق.
- Release: الأذونات، الثغرات في المكتبات، Data Safety، Target API المطلوب وقت النشر، Closed Testing ثم طرح تدريجي.

## 14. هيكل المستودع المقترح
```text
Umr/
├── app/
├── core/
│   ├── common/
│   ├── model/
│   ├── designsystem/
│   ├── ui/
│   ├── database/
│   ├── datastore/
│   ├── network/
│   ├── media/
│   ├── maps/
│   ├── location/
│   ├── notifications/
│   └── testing/
├── data/
│   ├── trip/
│   ├── rituals/
│   ├── religiouscontent/
│   ├── crowding/
│   ├── maps/
│   ├── media/
│   ├── officialdirectory/
│   └── prayer/
├── feature/
│   ├── onboarding/
│   ├── home/
│   ├── trips/
│   ├── packing/
│   ├── rituals/
│   ├── counter/
│   ├── crowding/
│   ├── maps/
│   ├── media/
│   ├── library/
│   ├── officialhelp/
│   ├── prayer/
│   └── settings/
├── docs/
│   ├── REQUIREMENTS.md
│   ├── SPEC-KIT.md
│   └── ARCHITECTURE.md
└── README.md
```

## 15. مراحل البناء
0. Discovery: حقوق البث والخرائط، APIs الازدحام، الطيران، والمصادر الشرعية.
1. Foundation: Compose، الوحدات، Room، Design System، Localization.
2. Journey: الرحلات والفنادق والانتقالات والحقيبة وPDF.
3. Rituals: دليل المناسك والمكتبة والعدادات.
4. Maps & Services: الخرائط والخدمات والازدحام.
5. Media: بث مكة والمدينة والصلوات والأرشيف.
6. Hardening: الخصوصية والأمان والأداء وإمكانية الوصول.
7. Release: Google Play، اختبار مغلق، وطرح تدريجي.

## 16. المخاطر والقرارات المفتوحة
| الموضوع | الخطر | المعالجة |
|---|---|---|
| API الازدحام | قد لا يتوفر تكامل عام | اتفاق رسمي أو فتح المصدر؛ لا scraping |
| حقوق البث | منع التضمين أو إعادة الاستخدام | تحقق من الشروط قبل المشغل |
| YouTube | قيود API والتضمين | الالتزام بسياسات المنصة |
| مسار الطيران | اختلاف المسار الفعلي | تقدير موضح المصدر والثقة |
| المحتوى الشرعي | خطأ النقل أو النسبة | مراجعة بشرية متخصصة |
| خرائط Offline | الترخيص وحجم الملفات | حزم اختيارية مرخصة |
| تعدد اللغات | أخطاء الترجمة | مراجعة لغوية وشرعية |
| الأرقام الرسمية | تغير الأرقام | مصدر وتاريخ تحقق ومراجعة دورية |
| Android background | استهلاك البطارية وقيود النظام | تجنب GPS والمهام غير الضرورية |

## 17. بوابة بدء التنفيذ
لا يبدأ تطوير التطبيق قبل اعتماد هذه الوثائق، وتأكيد الاسم، وحسم مصادر وحقوق الخرائط والبث والازدحام، وتحديد جهة المراجعة الشرعية، ومراجعة أي ملفات أو تطبيق قائم يراد البناء عليه. هذه الدفعة تأسيس وثائق فقط، ولا تنشئ تطبيقاً أو تكاملات حية.


## 18. قرارات Phase 0 — 31 ديسمبر 2026
- تم توثيق نتائج التحقق من خدمات الازدحام والبث والخرائط وتراخيص المحتوى في docs/PHASE-0-FOUNDATION.md.
- لا يوجد تكامل API ازدحام معتمد حتى الآن؛ عند عدم توفر ذلك، تعرض الشاشة داخل التطبيق حالة «غير متاح» دون تخمين ودون تحويل المستخدم إلى متصفح خارجي.
- البث: مشغل Media3 داخل التطبيق يشغّل روابط HLS لقناتي القرآن الكريم والسنة النبوية، مع رابط احتياطي لكل قناة (قرار مالك المنتج، 31 ديسمبر 2026).
- MapLibre مرشح طبقة العرض، لكن مزود Vector Tiles وترخيص Offline لم يُحسما. يمنع استخدام خوادم OSM العامة لتنزيل مناطق Offline.
- محتوى Tanzil لا يُستخدم إلا دون تعديل مع النسبة وإشعار الترخيص؛ باقي المحتوى يمر بمراجعة بشرية موثقة.
- بدأ هيكل Android بموديول app واحد لتقليل التعقيد المبكر. تفكيك الموديولات يتم مع نمو الوظائف.
- لا صلاحيات موقع أو إشعارات أو مفاتيح API أو خدمات خلفية في النواة الأولى.
- لا يعتبر المشروع جاهزاً للبناء أو النشر قبل اختبار Gradle Sync وBuild في Android Studio وتوفير Gradle Wrapper الكامل.
