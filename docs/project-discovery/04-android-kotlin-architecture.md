# ۰۴ — معماری Android و Kotlin

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.

## ۳. معماری Android و Kotlin

### ۳.۱ Gradle و بسته‌بندی native

پروژهٔ Gradle در `src/crates/capcraft-android/android/` است. نسخه‌های مشاهده‌شده در `gradle/libs.versions.toml`:

- Android Gradle Plugin: `9.2.1`
- Kotlin: `2.3.21`
- Compose BOM: `2026.09.00`
- Lifecycle: `2.9.4`
- Activity Compose: `1.11.0`
- Coroutines: `1.10.2`
- JNA: `5.19.1`
- JUnit: `4.13.2`

در `app/build.gradle.kts`:

- `compileSdk=37`، `minSdk=29` و `targetSdk=36` است.
- NDK نسخهٔ `29.0.14206865` تعیین شده است.
- ABI پیش‌فرض فقط `arm64-v8a` است و با property به نام `capcraft.abis` قابل تغییر است.
- task سفارشی `CargoNdkBuild` همیشه `cargo ndk ... build --release -p capcraft-android --lib` اجرا می‌کند و `outputs.upToDateWhen { false }` دارد؛ بنابراین حتی variant debug هم Rust release می‌سازد و خروجی Gradle cache نمی‌شود.
- پس از cargo-ndk، همهٔ `.so`ها به‌جز `libcapcraft_android.so` حذف می‌شوند و runtimeهای sherpa-onnx فقط برای `arm64-v8a` کپی می‌شوند. اگر ABI دیگری خواسته شود، این بخش runtime متناظر را کپی نمی‌کند.
- task `UniffiBindgen` بایندینگ Kotlin را در حالت library mode از `.so` اولین ABI تولید می‌کند.
- آیکون‌های Lucide و Material Symbols هنگام build از SVG به Kotlin/Compose تبدیل می‌شوند.
- release دارای minify و shrinkResources است. اگر keystore داده نشود، release با debug key امضا می‌شود و گزینهٔ unsigned برای F-Droid هم وجود دارد.
- در Manifest، `largeHeap=true` فعال است؛ این سقف heap جاوا را بالا می‌برد، اما بودجهٔ واقعی RAM و GPU اشتراکی موبایل را حل نمی‌کند.

Manifest یک `MainActivity` با `singleTask`، portrait و `configChanges` گسترده دارد. intentهای SEND/SEND_MULTIPLE/VIEW/EDIT برای ویدیو و عکس، `FileProvider` و `ExportService` با نوع `dataSync|mediaProcessing` تعریف شده‌اند. مجوزها شامل اینترنت، ضبط صدا، خواندن ویدیو/عکس/صدا، foreground service و notification هستند. `allowBackup=false` و `supportsRtl=true` نیز تنظیم شده‌اند.

### ۳.۲ شروع برنامه و تحویل Context

1. `CapCraftApplication` یک `CoroutineScope(SupervisorJob() + Dispatchers.IO)` دارد.
2. `engine` به‌صورت lazy و `Deferred<Result<Unit>>` ساخته می‌شود.
3. پیش از init، `TMPDIR` روی cacheDir و `HOME` روی filesDir گذاشته می‌شود و `cache/exports` ساخته می‌شود.
4. `NativeContext.start(applicationContext)` ابتدا `System.loadLibrary("capcraft_android")` را صدا می‌زند تا `JNI_OnLoad` اجرا شود، سپس external function به نام `init(context)` را صدا می‌زند.
5. در `src/crates/capcraft-android/src/android.rs`، JavaVM در `AtomicPtr` نگه داشته می‌شود، از Context یک global reference گرفته می‌شود و هر دو به `ndk-context` داده می‌شوند. global reference هرگز حذف نمی‌شود و برای عمر process باقی می‌ماند.
6. سپس UniFFI `init(filesDir, cacheDir)` صدا زده می‌شود.
7. `MainActivity` منتظر `app.engine.await()` می‌ماند و بعد Home یا Editor را با state سادهٔ Compose نشان می‌دهد؛ navigation library دیده نشد.

در `android.rs` یک تابع اختصاصی در `concat-media/src/ffi.rs` به نام `set_android_java_vm` برای دادن JavaVM به libavcodec وجود دارد، اما در مسیر init مشاهده‌شده فقط `ndk_context::initialize_android_context` صدا زده می‌شود. اگر caller دیگری در بخش‌های خوانده‌نشده نباشد، FFmpeg از JavaVM مطلع نمی‌شود و کشف MediaCodec می‌تواند روی بعضی SoCها ضعیف‌تر یا ناپایدارتر باشد.

### ۳.۳ UI و ViewModel

ساختار Kotlin شامل `CapCraftApplication.kt`، `MainActivity.kt`، `NativeContext.kt`، `engine/{Engine,ExportService,Media,ProjectBundle}.kt`، `ui/home/*`، `ui/editor/*`، بیش از پنجاه panel در `ui/editor/panels/`، `ui/common/{Common,MediaPicker}.kt`، `ui/export/ExportScreen.kt` و `ui/i18n/` است.

`EditorViewModel` یک `AndroidViewModel` بزرگ است و هم‌زمان این مسئولیت‌ها را دارد:

- نگه‌داری session و `TimelineView`
- state انتخاب، panel، dock، playhead و playback
- اجرای editها و autosave
- import/relink/collage/autocut/starter
- تنظیمات export و cover
- transcript، captions، beats و linkage
- بستن session و پاک‌کردن playback

فایل آن بیش از ۱۵۰۰ خط ادامه دارد و نقش god object دارد. در initializer، `setLinkage` سراسری Rust از نخ ساخت ViewModel صدا زده می‌شود و خطا با `runCatching` بلعیده می‌شود؛ همچنین `coverAt` هنگام ساخت ViewModel فایل `cover-time.txt` را می‌خواند. بعضی getterها مانند `beats`، `captions` و `fills` هنگام خواندن state، `session.extra(...)` یا `session.framing()` را صدا می‌زنند و JSON را parse می‌کنند؛ اگر این getterها در composition خوانده شوند، کار native و parse روی مسیر UI قرار می‌گیرد.

`EditorScreen` برای ViewModel یک `ViewModelStoreOwner` با `remember(path)` می‌سازد و در `DisposableEffect` آن را `clear()` می‌کند. بنابراین عمر session به عمر composition گره خورده است، نه فقط به navigation یا Activity. در `onCleared`، ذخیره، `clearPlaybackFor` و `destroy` به‌صورت مستقیم صدا زده می‌شوند؛ `onCleared` معمولاً روی main thread اجرا می‌شود و می‌تواند با عملیات در حال اجرای dispatcher فرمان‌ها رقابت کند.

### ۳.۴ حلقهٔ preview در Kotlin

در `EditorScreen.kt`، تابع `Preview` اندازهٔ نمایش را با سقف کیفیت preview محدود می‌کند. حالت Auto بر اساس RAM سقف ۳۶۰ یا ۷۲۰ پیکسل روی ضلع کوتاه می‌گذارد و اگر playback در پنجرهٔ دوسانیه‌ای کمتر از ۸۵٪ نرخ timeline فریم نشان دهد، یک پله پایین می‌رود و در همان session ویرایشگر پایین می‌ماند.

تابع `rememberFrames` دو مسیر دارد:

- هنگام playback، یک maker روی `Dispatchers.Default` شروع می‌شود، اما ساخت هر فریم با `withContext(Threads.preview)` انجام می‌شود. حداکثر دو فریم جلوتر ساخته می‌شود و نمایش روی main با `withFrameNanos` هماهنگ است. فریم‌های عقب‌افتاده کنار گذاشته می‌شوند تا تصویر با صدا هم‌زمان بماند.
- هنگام توقف یا scrub، `snapshotFlow { vm.playhead to vm.timeline?.revision }.conflate()` آخرین وضعیت را می‌گیرد. هنگام drag، فریم با نصف عرض و ارتفاع و `Motion.SCRUBBING` ساخته می‌شود؛ پس از ۱۵۰ میلی‌ثانیه سکون، فریم دقیق با `Motion.STILL` درخواست می‌شود.

خطاهای ساخت فریم با `runCatching { ... }.getOrNull()` بلعیده می‌شوند. در playback، اولین خطا maker را با `break` متوقف می‌کند؛ تصویر می‌تواند ثابت بماند درحالی‌که صدا ادامه دارد و هیچ retry یا پیام خطایی در این حلقه دیده نمی‌شود. در حالت توقف نیز خطا فقط باعث ماندن تصویر قبلی می‌شود.

Bitmapها در حلقه‌های کوچک بازیافت می‌شوند: سه بافر برای حالت توقف و پنج بافر برای playback. این از allocation مداوم کم می‌کند، اما مالکیت Bitmap نمایشی، `vm.lastFrame` و بافر بعدی باید دقیق بماند؛ هر استفادهٔ هم‌زمان تازه از همان بافر می‌تواند تصویر روی صفحه را وسط نمایش بازنویسی کند.

## Navigation و State
Navigation library دیده نشد؛ `MainActivity` با state ساده Home/Editor را نشان می‌دهد و وضعیت در برابر مرگ فرایند با `rememberSaveable` نگه داشته نمی‌شود. `EditorViewModel` مسئولیت‌های session، انتخاب، پنل، پخش، ذخیره، import، export، زیرنویس و بستن را یکجا دارد و god object است.

## Lifecycle و منابع
- `configChanges` گسترده و portrait قفل است؛ تبلت/تاشو/افقی محدود است.
- `onCleared` ذخیره و destroy را مستقیم صدا می‌زند و می‌تواند با dispatcher فرمان‌ها رقابت کند.
- `largeHeap=true` فشار حافظه را پنهان می‌کند، بودجه واقعی RAM/GPU را حل نمی‌کند.
- تست Kotlin/Android وجود ندارد؛ JUnit فقط وابستگی است.
