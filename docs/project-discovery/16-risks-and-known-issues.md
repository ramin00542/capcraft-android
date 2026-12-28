# ۱۶ — ریسک‌ها و مشکلات شناخته‌شده

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.


## شمارش
۷۹ یافته: Critical ‏۰، High ‏۱۱، Medium ‏۴۴، Low ‏۲۲، Informational ‏۲. بعضی یافته‌ها هم‌پوشانی دارند (ABI، checksum زنجیره تأمین و امضای debug در چند بخش دیده شده‌اند)؛ برای اینکه شاهد گم نشود، در این سند حذف نشدند و شمارش خام ممیزی است.

## پنج ریسک اصلی
1. شکاف تأیید: ۱۰۹ قابلیت کد دارد ولی شاهد اجرای HEAD فعلی ندارد و CI تست اجرا نمی‌کند.
2. از دست رفتن کار/فایل: import بدون سقف، export بدون resume و retry مخرب، ذخیره و rollback ناقص.
3. حافظه و روانی: کپی RGBA، صف GPU نامحدود، کش‌های متعدد و largeHeap روی گوشی ضعیف.
4. امنیت ورودی و زنجیره تأمین: رسانه/پروژه نامطمئن، traversal، دانلود native بدون checksum.
5. واگرایی فورک: ۱۳۳ کامیت و ۱۴۰ فایل متفاوت؛ sync آینده upstream روی UI/i18n پرتعارض است.

## یافته‌های معماری A

### A-01 — race و side effect در `init`

- **severity:** Medium
- **path:** `src/crates/capcraft-android/src/lib.rs`
- **function:** `init`
- **evidence:** ابتدا `CONTEXT.get().is_some()` بررسی می‌شود؛ بعد پوشه، logging، hardware decode، نخ reader، lookها، Titles و نخ prefetch ساخته می‌شوند؛ در انتها نتیجهٔ `CONTEXT.set(...)` با `let _ =` نادیده گرفته می‌شود.
- **impact:** دو init هم‌زمان می‌توانند نخ‌ها و side effectها را دوبار بسازند. init دوم با مسیرهای متفاوت بی‌صدا نادیده گرفته می‌شود و caller تصور می‌کند مسیرهای خودش فعال شده‌اند.
- **repro:** دو نخ هم‌زمان `init` را با files/cache متفاوت صدا بزنند و تعداد نخ‌های reader/prefetch و مسیر فعال بررسی شود.
- **proposal:** ساخت Context زیر `OnceLock::get_or_init` یا mutex انجام شود و ناسازگاری مسیرها خطای صریح بدهد.
- **confidence:** بالا

### A-02 — `trim_memory` کمتر از قراردادش آزاد می‌کند

- **severity:** Medium
- **path:** `src/crates/capcraft-android/src/lib.rs`
- **function:** `trim_memory`
- **evidence:** فقط `context.monitor.clear()` صدا زده می‌شود.
- **impact:** playback cache، titles، shader cacheهای export/headless، صف‌ها و منابع دیگر الزاماً آزاد نمی‌شوند؛ در فشار حافظهٔ Android ممکن است کافی نباشد.
- **repro:** پس از preview، playback و export، `trim_memory` صدا زده و حافظهٔ native/GPU پیش و پس از آن اندازه‌گیری شود.
- **proposal:** برای هر cache سراسری سیاست trim سطح‌بندی‌شده تعریف و از پل صدا زده شود.
- **confidence:** بالا

### A-03 — traversal در `export_path`

- **severity:** Medium
- **path:** `src/crates/capcraft-android/src/lib.rs`
- **function:** `export_path`
- **evidence:** مسیر با `folder.join(name)` ساخته می‌شود و `..` یا مسیر مطلق رد نمی‌شود.
- **impact:** اگر name از ورودی نامطمئن بیاید، مسیر بیرون از cache exports برگردانده می‌شود و export یا حذف بعدی می‌تواند فایل بیرونی را هدف بگیرد.
- **repro:** `export_path("../x.mp4")` و یک مسیر مطلق داده و خروجی با پوشهٔ exports مقایسه شود.
- **proposal:** فقط یک file name ساده پذیرفته شود و canonical parent با پوشهٔ exports برابر باشد.
- **confidence:** بالا برای رفتار تابع، متوسط برای قابل‌استفاده‌بودن در caller فعلی

### A-04 — خطاهای رشته‌ای و از دست رفتن نوع خطا

- **severity:** Medium
- **path:** `src/crates/capcraft-android/src/lib.rs` و نقاط متعدد `concat-host` و `concat-export`
- **function:** `MobileError::Failed(String)`، `Monitor::frame`، `PreviewSources::pixels`
- **evidence:** خطای پل عمدتاً `Failed(String)` است و در host/export نیز `Result<_, String>` زیاد دیده می‌شود.
- **impact:** Kotlin نمی‌تواند خطای قابل retry، کمبود فضا، فایل گمشده، device lost و ورودی نامعتبر را مطمئن تشخیص دهد. پیام‌ها ممکن است مسیر فایل را لو بدهند یا برای ترجمه مناسب نباشند و تصمیم retry export بر اساس صرفِ `Err` گرفته می‌شود.
- **repro:** خطاهای دیسک پر، فایل گمشده و device lost در export ساخته و نوع برگشتی به Kotlin مقایسه شود.
- **proposal:** enum خطای typed با کد پایدار، قابلیت retry و جزئیات جدا از پیام نمایشی تعریف شود.
- **confidence:** بالا

### A-05 — نگه‌داشتن قفل session هنگام کارهای سنگین یا IO

- **severity:** High
- **path:** `src/crates/capcraft-android/src/session.rs`، `src/crates/capcraft-android/src/playback.rs`، `src/crates/capcraft-android/src/export.rs`
- **function:** `changed`، `apply_all`، `relink_media`، `playback::sync`، `export_request`
- **evidence:** `changed` زیر قفل session، `playback::sync` و `scrubs::see_to` را صدا می‌زند. sync ممکن است player/device صدا را بسازد، timeline را flatten کند و `set_clips` را صدا بزند. `relink_media` داخل قفل فایل‌ها را probe می‌کند و ساخت export request زیر قفل titles و background را آماده می‌کند.
- **impact:** برخلاف قرارداد ابتدای `lib.rs` که قفل فقط هنگام خواندن/ویرایش سند نگه داشته می‌شود، editها و viewها می‌توانند پشت probe، device یا title بمانند و latency یا deadlock غیرمستقیم بسازند.
- **repro:** relink چند فایل کند یا ساخت player کند هم‌زمان با edit و view انجام و زمان انتظار قفل اندازه‌گیری شود.
- **proposal:** snapshot زیر قفل گرفته شود و probe/device/title بیرون قفل انجام شود؛ نتیجه با revision بررسی و commit شود.
- **confidence:** بالا

### A-06 — عملیات چندمرحله‌ای session اتمی نیستند

- **severity:** High
- **path:** `src/crates/capcraft-android/src/session.rs`
- **function:** `place_many`، `add_sticker`، `duplicate`، `apply_all`
- **evidence:** درج track موفق و command بعدی ناموفق می‌تواند سند را تغییر دهد ولی `changed`/revision اجرا نشود. خطاهای `pack_main`، linkage follow، `copy_look` و `copy_notes` با `let _ =` نادیده گرفته می‌شوند. `state.names.after(...)` حتی وقتی نتیجهٔ command خطاست صدا زده می‌شود و undo/redo بدون تغییر هم revision را زیاد و playback/scrub sync را اجرا می‌کنند.
- **impact:** view و cache flatten می‌توانند با سند واقعی ناهم‌خوان شوند؛ کاربر خطا می‌بیند ولی بخشی از edit اعمال شده است.
- **repro:** عملیاتی ساخته شود که درج lane موفق و درج clip ناموفق باشد؛ سپس سند، revision، view و undo مقایسه شوند.
- **proposal:** عملیات چندمرحله‌ای روی staged editor اجرا یا در یک `Command::Batch` واقعی جمع شوند و خطای مرحله‌های فرعی برگردانده شود.
- **confidence:** بالا

### A-07 — قرارداد rollback در Editor بیش از پیاده‌سازی ادعا می‌کند

- **severity:** High
- **path:** `src/crates/concat-project/src/editor.rs` و `src/crates/concat-project/src/commands/mod.rs`
- **function:** `apply_within`، `Command::apply`
- **evidence:** مستندات می‌گویند command ناموفق project و history را دست‌نخورده می‌گذارد، اما command تکی مستقیم روی `self.project` اجرا می‌شود و در خطا snapshot قبلی برگردانده نمی‌شود. فقط `Batch` staged است و در batch ناموفق `IdMint` جلو رفته است.
- **impact:** اگر یک arm پیش از خطا بخشی از مدل را تغییر دهد، سند نیمه‌اعمال‌شده بدون undo step می‌ماند.
- **repro:** برای هر command یک ورودی نامعتبرِ دیرهنگام ساخته و برابری project پیش و پس از خطا تست شود.
- **proposal:** همهٔ commandها روی staged copy اجرا شوند یا snapshot پیش از اجرا در خطا برگردد؛ IdMint نیز بخشی از تراکنش شود.
- **confidence:** بالا برای شکاف قرارداد، متوسط برای رخداد مشخص

### A-08 — بلیت ذخیره‌سازی پس از snapshot ساخته می‌شود

- **severity:** Medium
- **path:** `src/crates/capcraft-android/src/session.rs` و `src/crates/concat-host/src/projects.rs`
- **function:** `MobileSession::save`، `MobileSession::rename`، `projects::save`، `projects::save_ordered`
- **evidence:** پل زیر قفل `prepare_save` را صدا می‌زند، قفل را آزاد می‌کند و بعد `projects::save` را صدا می‌زند. `projects::save` بلیت را همان لحظه می‌سازد، درحالی‌که `save_ordered` برای بلیتِ ساخته‌شده هنگام snapshot طراحی شده است.
- **impact:** snapshot قدیمی‌تری که پیش از رسیدن به `save` متوقف شده، بلیت جدیدتر می‌گیرد و می‌تواند روی سند جدیدتر بنویسد. دو save یا rename هم‌زمان می‌توانند خارج از ترتیب تمام شوند.
- **repro:** دو save هم‌زمان با توقف مصنوعی بین `prepare_save` و `projects::save` اجرا و سند نهایی بررسی شود.
- **proposal:** بلیت زیر همان قفل و هم‌زمان با snapshot ساخته و `save_ordered` صدا زده شود.
- **confidence:** بالا

### A-09 — بلعیدن خطای بازکردن manifest پروژه

- **severity:** Medium
- **path:** `src/crates/capcraft-android/src/session.rs`
- **function:** `MobileSession::open`
- **evidence:** خطای `concat_host::projects::open(&path)` با `unwrap_or_else` به ProjectInfo پیش‌فرض تبدیل می‌شود؛ نام خالی، اندازهٔ 1080×1920 و نرخ 30 جایگزین می‌شود و بعد `Session::open_info` صدا زده می‌شود.
- **impact:** خرابی manifest پنهان می‌شود و ممکن است نام یا ابعاد اشتباه در save بعدی تثبیت شود؛ هرچند خود سند خراب در host رد می‌شود.
- **repro:** manifest با video نامعتبر ولی سند قابل‌خواندن ساخته و پروژه باز و ذخیره شود.
- **proposal:** فقط نبودن manifest به پیش‌فرض تبدیل شود و خرابی یا ناسازگاری manifest خطای صریح بدهد.
- **confidence:** بالا

### A-10 — کلید cache فریم تخت‌شده کامل نیست

- **severity:** Medium
- **path:** `src/crates/capcraft-android/src/session.rs`
- **function:** `frame`
- **evidence:** cache `flat` فقط با revision و width/height سند معتبر شناخته می‌شود. تغییرات بیرونی mask، title، stabilize، proxy، scrub یا فایل‌های روی دیسک revision را عوض نمی‌کنند و `refreshed` راه دستی پاک‌کردن است.
- **impact:** preview می‌تواند پس از آماده‌شدن mask یا تغییر فایل، تصویر قدیمی نشان دهد.
- **repro:** بدون edit سند، فایل mask یا proxy جایگزین و همان فریم دوباره درخواست شود.
- **proposal:** generation منابع بیرونی یا fingerprint فایل‌های مؤثر به کلید cache افزوده شود.
- **confidence:** متوسط تا بالا

### A-11 — صف headless GPU نامحدود و بدون latest-wins

- **severity:** High
- **path:** `src/crates/concat-export/src/lib.rs`
- **function:** `headless_worker`، `headless`، `PreviewSources::pixels`
- **evidence:** کانال `mpsc::channel` نامحدود است و هر درخواست preview به‌صورت FIFO روی یک نخ GPU اجرا می‌شود. cancellation یا حذف درخواست stale در Rust دیده نشد.
- **impact:** هنگام scrub یا فشار GPU، فریم‌های قدیمی جلوتر از فریم جدید پردازش می‌شوند و حافظهٔ plan/source در صف نگه داشته می‌شود. dispatcher تک‌نخی Kotlin بخشی از مسئله را کم می‌کند، اما thumbnail، cover، export و چند session همچنان می‌توانند صف بسازند.
- **repro:** چند درخواست preview سنگین و سپس یک درخواست تازه فرستاده و زمان رسیدن فریم تازه اندازه‌گیری شود.
- **proposal:** صف bounded با اولویت و latest-wins برای preview تعریف شود و درخواست stale پیش از اجرا کنار گذاشته شود.
- **confidence:** بالا

### A-12 — `unsafe transmute` طول عمر در headless

- **severity:** Medium
- **path:** `src/crates/concat-export/src/lib.rs`
- **function:** `headless`
- **evidence:** closure دارای lifetime محیطی با `std::mem::transmute` به `HeadlessTask` با lifetime ایستا تبدیل می‌شود و ایمنی به WaitGuard و SignalDone وابسته است.
- **impact:** سطح unsafe حساس است. اگر `headless` از داخل خود worker صدا زده شود، درخواست پشت کار فعلی صف می‌شود و caller منتظر خودش می‌ماند؛ deadlock ممکن است.
- **repro:** در تست، از داخل task headless دوباره `headless` صدا زده شود و timeout بررسی شود.
- **proposal:** task مالک داده‌های لازم باشد یا reentrancy با thread-local و خطای صریح رد شود؛ transmute حذف شود.
- **confidence:** بالا برای وجود transmute و ریسک reentrancy، پایین‌تر برای رخداد فعلی

### A-13 — فریم سیاه یا خراب به‌جای خطا در compositor

- **severity:** Medium
- **path:** `src/crates/concat-render/src/compositor.rs`، `src/crates/concat-render/src/gpu.rs`، `src/crates/concat-export/src/lib.rs`
- **function:** `Compositor::render`، `WgpuCompositor::render`، `render_texture`، `PreviewSources::pixels`
- **evidence:** خروجی `render` فقط `Frame` است، نه `Result`. device مرده فریم سیاه برمی‌گرداند و فقط `lost()` آن را اعلام می‌کند. export پس از هر فریم lost را بررسی می‌کند، اما preview در `pixels()` پس از رسم آن را بررسی نمی‌کند. `render_texture` error scope ندارد و در خطای validation/OOM همچنان `Some(texture)` برمی‌گرداند و dead را تنظیم نمی‌کند.
- **impact:** preview می‌تواند یک یا چند فریم سیاه یا خراب را موفق گزارش کند.
- **repro:** device lost یا خطای validation هنگام preview تزریق و نتیجهٔ `pixels()` بررسی شود.
- **proposal:** render نتیجهٔ typed برگرداند و preview نیز lost و error scope را بررسی کند.
- **confidence:** بالا

### A-14 — بودجهٔ حافظهٔ GPU کامل حساب نمی‌شود

- **severity:** Medium
- **path:** `src/crates/concat-render/src/gpu.rs`
- **function:** `pool_budget_for`، `shrink_pool`، `retire`
- **evidence:** روی Android بودجهٔ pool بافت‌ها ۴۸MB و برای CPU adapter برابر ۳۲MB است، اما stagingها، target/readback، presentable ring سه‌تایی، stageهای transition و pipelineهای کامپایل‌شده بیرون این بودجه‌اند. cacheهای shader، transition و refused سقف عددی ندارند و `shrink_pool` فقط pool اصلی را کوچک می‌کند.
- **impact:** مصرف واقعی GPU/RAM اشتراکی موبایل می‌تواند بسیار بیشتر از بودجهٔ اعلامی باشد و با frame cache تا ۱۶۰MB، PCM cache و Bitmapها به فشار حافظه برسد.
- **repro:** timeline با effect و transitionهای متنوع در preview و export اجرا و حافظهٔ native/GPU اندازه‌گیری شود.
- **proposal:** همهٔ allocationهای پایدار در یک بودجهٔ واحد حساب و برای cacheهای pipeline سقف و eviction تعریف شود.
- **confidence:** بالا

### A-15 — `with_device` قرارداد device را کامل نمی‌کند

- **severity:** Medium
- **path:** `src/crates/concat-render/src/gpu.rs`
- **function:** `with_device`
- **evidence:** همیشه format کاری `Rgba16Float` فرض می‌شود. handler خطای uncaptured و device-lost callback که در مسیر ساخت device داخلی نصب می‌شوند، اینجا نصب نمی‌شوند و شمارندهٔ `uncaught` صفر می‌ماند.
- **impact:** روی device قرضی، خطاها می‌توانند panic پیش‌فرض wgpu یا فریم خراب بدون علامت lost بسازند.
- **repro:** compositor با device بیرونی و shader یا allocation نامعتبر ساخته و رفتار خطا بررسی شود.
- **proposal:** قرارداد device، format و handlerها در یک سازندهٔ مشترک اعمال شود.
- **confidence:** بالا

### A-16 — نام‌های موقت قطعی export

- **severity:** Medium
- **path:** `src/crates/concat-export/src/lib.rs`
- **function:** `render_on`
- **evidence:** فایل‌های موقت فقط بر اساس stem خروجی نام‌گذاری می‌شوند و شناسهٔ یکتا ندارند.
- **impact:** دو export هم‌زمان در دو process یا دو caller کتابخانه‌ای روی یک خروجی یا stem با هم برخورد می‌کنند. فایل یا symlink از پیش موجود می‌تواند بازنویسی شود. SingleFlight فقط داخل یک process و یک Exporter محافظت می‌کند.
- **repro:** دو process هم‌زمان روی یک stem export کنند و سلامت خروجی و فایل‌های موقت بررسی شود.
- **proposal:** نام موقت با process id و nonce و `create_new` ساخته شود، مانند ذخیره‌سازی manifest.
- **confidence:** بالا

### A-17 — retry کامل export برای هر خطا و حذف خروجی قبلی

- **severity:** High
- **path:** `src/crates/capcraft-android/src/export.rs`
- **function:** `start_export`
- **evidence:** هر خطای غیر alpha و غیر cancel، از جمله دیسک پر، فایل گمشده یا خطای mux، کل export را با codec دیگر تکرار می‌کند. پیش از retry و پس از شکست، `request.output` حذف می‌شود. اجرای اول داخل `catch_unwind` نیست ولی retry هست. panic در listener می‌تواند نخ را بدون on_done/on_failed تمام کند و stage «rendering in software» در `fraction_of` شناخته نمی‌شود و پیشرفت روی ۰٫۹ می‌ماند.
- **impact:** اتلاف زمان و باتری، حذف فایل قبلی هم‌نام، UI گیرکرده در panic و پیشرفت گمراه‌کننده.
- **repro:** export با دیسک پر یا فایل گمشده و خروجی قبلی هم‌نام اجرا و تعداد تلاش و وضعیت فایل بررسی شود.
- **proposal:** فقط خطای codec/encoder قابل retry باشد، خروجی در فایل موقت یکتا ساخته شود و listener با guard همیشه نتیجهٔ نهایی بگیرد.
- **confidence:** بالا

### A-18 — cache بر اساس مسیر، بدون نسخهٔ فایل

- **severity:** Medium
- **path:** `src/crates/concat-media/src/pool.rs`
- **function:** `locate`، `facts_for`، `forget`، `clear`، `hold_still`
- **evidence:** کلید cache و facts فقط path است و mtime، inode یا generation ندارد. `forget` و `clear` همهٔ cacheهای مرتبط را پاک نمی‌کنند.
- **impact:** جایگزینی فایل در همان مسیر می‌تواند فریم یا facts قدیمی بدهد و reader باز ممکن است از inode قدیمی بخواند.
- **repro:** فایل در همان مسیر با محتوای متفاوت جایگزین و بدون restart فریم و facts درخواست شود.
- **proposal:** fingerprint شامل اندازه، mtime و در صورت امکان inode به کلید افزوده و invalidation کامل تعریف شود.
- **confidence:** بالا

### A-19 — رفتار ناهماهنگ در poison و سقف reader

- **severity:** Medium
- **path:** `src/crates/concat-media/src/pool.rs`
- **function:** `reader`، `source_frame`، `frame_at`، `close_idle`، `clear`
- **evidence:** بعضی lockهای poison با `.ok()` بی‌صدا cache را از کار می‌اندازند. poison شدن reader مشخص به `NoFrame` تبدیل می‌شود و همان reader دوباره claim می‌شود. eviction می‌تواند reader در حال استفاده را از فهرست بردارد، ولی Arc آن زنده می‌ماند و سقف واقعی decoder یا MediaCodec session موقتاً رد می‌شود. دو caller هم‌زمان ممکن است هر دو reader باز کنند و یکی دور انداخته شود.
- **impact:** خطای دائمی برای یک فایل، مصرف بیش از سقف MediaCodec و بازکردن اضافی.
- **repro:** panic هنگام استفاده از reader و رقابت چند caller برای یک فایل تازه شبیه‌سازی شود.
- **proposal:** سیاست poison یکدست، جایگزینی reader خراب و شمارش readerهای در حال استفاده در سقف اعمال شود.
- **confidence:** بالا

### A-20 — eviction خطی FrameCache

- **severity:** Low
- **path:** `src/crates/concat-media/src/pool.rs`
- **function:** `FrameCache::insert`
- **evidence:** برای هر eviction کل HashMap پیمایش می‌شود تا کمترین tick پیدا شود.
- **impact:** با هزاران فریم کوچک، insert و roll-forward می‌تواند O(n²) شود. یک Arc مشترک زیر چند کلید نیز چند بار در بودجه شمرده می‌شود.
- **repro:** cache با چند هزار فریم کوچک پر و زمان insertهای بعدی اندازه‌گیری شود.
- **proposal:** ساختار LRU با صف یا heap تنبل و حساب‌کردن Arc مشترک یک بار استفاده شود.
- **confidence:** بالا

### A-21 — صف Prefetcher نامحدود، بدون aging و race در advance

- **severity:** Medium
- **path:** `src/crates/concat-media/src/prefetch.rs`
- **function:** `advance`، `submit`، `Lane::take`، `work`، `drain`
- **evidence:** laneهای submit نامحدودند، اولویت سخت است و aging ندارد. برای jobهای طولانی cancellation عمومی نیست. `advance` cursor و generation را پیش از گرفتن قفل queue عوض می‌کند. اگر ساخت workerها شکست بخورد، شمار workers همچنان ادعایی است.
- **impact:** کارهای Proxy یا Artwork می‌توانند گرسنه بمانند، حافظهٔ صف رشد کند، advanceهای هم‌زمان خارج از ترتیب اعمال شوند و drain منتظر بماند.
- **repro:** جریان مداوم Filmstrip همراه Proxy و دو advance هم‌زمان اجرا و ترتیب و زمان تکمیل بررسی شود.
- **proposal:** صف bounded، aging یا سهم تضمینی برای laneهای پایین، cancellation و به‌روزرسانی اتمی cursor/generation/queue اعمال شود.
- **confidence:** بالا

### A-22 — قفل verdict مدیاکدک هنگام آزمون دوثانیه‌ای

- **severity:** Low
- **path:** `src/crates/concat-media/src/hardware.rs`
- **function:** `Verdicts::works`، `mediacodec_works`
- **evidence:** mutex verdict در تمام مدت `try_it` نگه داشته می‌شود و deadline اولین تصویر دو ثانیه است.
- **impact:** اولین استفاده از یک codec می‌تواند readerهای codecهای دیگر را هم پشت همان قفل نگه دارد. سقف MediaCodec reader برابر سه است، درحالی‌که pool تا چهار reader گرم و export decoderهای جدا دارد و رقابت session واقعی است.
- **repro:** اولین decode دو codec متفاوت هم‌زمان انجام و زمان انتظار دومی اندازه‌گیری شود.
- **proposal:** قفل بر اساس codec یا وضعیت در حال آزمون جدا شود و نتیجه پس از آزمون commit شود.
- **confidence:** بالا

### A-23 — نقاط unsafe در FFI و فرض‌های اشاره‌گر

- **severity:** Medium
- **path:** `src/crates/concat-media/src/ffi.rs`
- **function:** `init`، `relay`، `read_only`، `rotation`، `sample_aspect`
- **evidence:** خطای `ffmpeg::init()` نادیده گرفته می‌شود. در `rotation` اشاره‌گر `codecpar` و آرایهٔ side data بدون بررسی کامل null یا منفی‌بودن count خوانده می‌شوند. `read_only` مستقیم فیلد discard استریم‌ها را تغییر می‌دهد و `relay` برای هر پیام `print_prefix=1` را از نو می‌گذارد.
- **impact:** فایل یا stream غیرعادی می‌تواند به deref نامعتبر برسد، هرچند قرارداد FFmpeg ممکن است بخشی از فرض‌ها را تضمین کند.
- **repro:** فایل‌های خراب و streamهای بدون codecpar یا side data غیرعادی با sanitizer یا fuzz کوتاه بررسی شوند.
- **proposal:** همهٔ اشاره‌گرها و countها پیش از deref بررسی و خطای init برگردانده یا ثبت شود.
- **confidence:** متوسط

### A-24 — invariantهای ناقص `Frame`

- **severity:** Low
- **path:** `src/crates/concat-core/src/frame.rs`
- **function:** `black`، `transparent`، `from_rgba`، `from_rgba64`، `fill`، `blit`، `set_pixel`، `rows`
- **evidence:** `MAX_SIDE=8192` در constructorها اعمال نمی‌شود. ابعاد صفر یا بسیار بزرگ می‌توانند allocation panic یا رفتار لبه‌ای بسازند. `rows` با width صفر به `chunks_exact(0)` می‌رسد و `fill`، `blit` و `set_pixel` قالب هشت‌بیتی را فرض می‌کنند و روی frame شانزده‌بیتی می‌توانند داده را خراب کنند.
- **impact:** ورودی مرزی می‌تواند panic یا خرابی بی‌صدای پیکسل بسازد.
- **repro:** ساخت frame با ابعاد صفر، بیش از MAX_SIDE و شانزده‌بیتی و صدا زدن عملیات هشت‌بیتی تست شود.
- **proposal:** constructorها invariant ابعاد و قالب را enforce کنند و عملیات نامتناسب خطا بدهند.
- **confidence:** بالا

### A-25 — playback سراسری و شکست دائمی device

- **severity:** Medium
- **path:** `src/crates/capcraft-android/src/playback.rs` و `src/crates/concat-host/src/playback.rs`
- **function:** `sync`، `clear_playback_for`
- **evidence:** sync پس از هر edit player را می‌سازد یا به‌روز می‌کند. شکست ساخت player در `FAILED` برای همیشه cache می‌شود. listener خارجی clear نمی‌شود. `clear_playback_for` بررسی مالکیت و پاک‌کردن را اتمی انجام نمی‌دهد. PCM با mmap خوانده می‌شود و truncate بیرونی می‌تواند SIGBUS بدهد.
- **impact:** یک شکست گذرای device صدا را تا restart process از کار می‌اندازد و race بین پروژه‌ها می‌تواند playback پروژهٔ تازه را پاک کند.
- **repro:** ساخت player یک بار ناموفق و سپس device سالم شود؛ همچنین clear پروژهٔ قدیمی هم‌زمان با sync پروژهٔ جدید اجرا شود.
- **proposal:** شکست با backoff قابل تلاش مجدد باشد، مالکیت با generation اتمی شود و listener عمر مشخص داشته باشد.
- **confidence:** بالا برای رفتار، متوسط برای رخداد truncate

### A-26 — overflow در تبدیل Picture به Bitmap

- **severity:** Low
- **path:** `src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/engine/Engine.kt`
- **function:** `Picture.intoBitmap`
- **evidence:** محاسبهٔ `w * h * 4` با Int انجام می‌شود و پیش از بررسی اندازهٔ rgba overflow می‌تواند رخ دهد.
- **impact:** ابعاد بزرگ غیرمنتظره می‌توانند بررسی را دور بزنند و به exception یا allocation سنگین برسند؛ ابعاد preview عادی احتمالاً محدودند.
- **repro:** Picture ساختگی با ابعاد نزدیک سقف Int و rgba کوتاه به `intoBitmap` داده شود.
- **proposal:** محاسبه با Long و سقف ابعاد پیش از allocation انجام شود.
- **confidence:** بالا برای کد، متوسط برای قابلیت رسیدن

### A-27 — state، navigation و چرخهٔ حیات شکننده در Kotlin

- **severity:** Medium
- **path:** `src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/MainActivity.kt`، `ui/editor/EditorScreen.kt`، `ui/editor/EditorViewModel.kt`
- **function:** `EditorScreen`، `EditorViewModel.onCleared`، `close`
- **evidence:** صفحهٔ فعلی با `remember` نگه داشته می‌شود و process death کاربر را به Home برمی‌گرداند. ViewModel بسیار بزرگ است. `EditorScreen` یک `ViewModelStoreOwner` با `remember(path)` می‌سازد و در dispose آن را clear می‌کند. `onCleared` ذخیره، پاک‌کردن playback و destroy را مستقیم صدا می‌زند. فایل‌های نشانه مانند `photo.txt` و `cover-time.txt` کنار پروژه بخشی از state را بیرون مدل سند نگه می‌دارند.
- **impact:** بازسازی composition یا process death می‌تواند session را ببندد و دوباره باز کند، ذخیره روی main thread انجام شود و با عملیات dispatcher فرمان‌ها رقابت کند. بازیابی کاربر به همان صفحه و وضعیت ویرایش تضمین‌شده نیست.
- **repro:** هنگام edit و save، Activity بازسازی و process کشته و دوباره باز شود؛ ترتیب save/destroy/open و وضعیت نهایی بررسی شود.
- **proposal:** مالکیت session در سطح navigation یا repository پایدار باشد، بستن روی dispatcher فرمان‌ها سری شود و state قابل بازیابی در SavedState یا سند نگه داشته شود.
- **confidence:** بالا

### A-28 — singletonهای سراسری و تداخل sessionها

- **severity:** Medium
- **path:** `src/crates/capcraft-android/src/lib.rs`، `src/crates/concat-host/src/lib.rs`، `src/crates/concat-export/src/lib.rs`
- **function:** `CONTEXT`، scheduler host، `headless`، playback سراسری
- **evidence:** Context پل، scheduler و ReaderPool host، headless GPU، playback و events، preference سخت‌افزار decode، Monitor و Exporter مشترک‌اند.
- **impact:** چند `MobileSession` هم‌زمان monitor plan، pool، playback و export slot را شریک می‌شوند. آخرین sync صدا برنده است، clear کردن pool توسط یک session روی دیگری اثر می‌گذارد و plan تک‌ورودی Monitor بین sessionها thrash می‌کند.
- **repro:** دو session هم‌زمان preview، playback و clear انجام دهند و اثر متقابل بررسی شود.
- **proposal:** مالکیت منابع بر اساس session یا project generation مشخص شود و اشتراک‌های عمدی مستند و تست شوند.
- **confidence:** بالا

### A-29 — تنزل بی‌صدا و اختلاف preview/export

- **severity:** Medium
- **path:** `src/crates/concat-export/src/flatten.rs`، `src/crates/concat-export/src/lib.rs`، `src/crates/capcraft-android/src/session.rs`
- **function:** `flatten_timeline_in`، `backdrop_of`، `preview_sources_of`، `apply_all`
- **evidence:** transition ناشناخته به cut ساده تبدیل می‌شود، backdrop خوانده‌نشده حذف می‌شود، shader ردشده لایه را بدون افکت رسم می‌کند، proxy خراب به فایل اصلی برمی‌گردد و در preview اگر فقط بعضی لایه‌ها decode شوند فریم ناقص موفق برگردانده می‌شود. خطاهای pack، linkage و copy در session نیز نادیده گرفته می‌شوند.
- **impact:** خروجی می‌تواند بدون هشدار واضح با انتظار کاربر یا export فرق کند و عیب‌یابی دشوار شود.
- **repro:** پروژه‌ای با transition ناشناخته، backdrop گمشده، shader نامعتبر و یک لایهٔ decodeناپذیر در preview و export مقایسه شود.
- **proposal:** هر تنزل یک diagnostic ساخت‌یافته و قابل نمایش داشته باشد و سیاست preview/export برای لایهٔ گمشده یکسان شود.
- **confidence:** بالا

### A-30 — فایل‌های غول‌پیکر و مرزهای ماژولی ضعیف

- **severity:** Low
- **path:** `src/crates/concat-export/src/lib.rs`، `src/crates/concat-render/src/gpu.rs`، `src/crates/concat-host/src/playback.rs`، `src/crates/capcraft-android/src/session.rs`، `ui/editor/EditorViewModel.kt`
- **function:** چندین مسئولیت در هر فایل
- **evidence:** `concat-export/src/lib.rs` بیش از ۴۷۰۰ خط، `concat-render/src/gpu.rs` حدود ۳۹۰۰ خط، `concat-host/src/playback.rs` بیش از ۲۴۰۰ خط، `session.rs` بیش از ۱۴۰۰ خط و `EditorViewModel.kt` بیش از ۱۵۰۰ خط است. این با قاعدهٔ داخلی حدود ۶۰۰ خط در `AGENTS.md` ناسازگار است.
- **impact:** تغییر امن، تست واحد و مالکیت مسئولیت‌ها سخت‌تر می‌شود؛ به‌خصوص export هم preview، transition، audio pieces، headless GPU و render loop را در یک فایل نگه می‌دارد.
- **repro:** برای یک تغییر کوچک در preview یا export، تعداد مسئولیت‌ها و تست‌های مرتبط در همان فایل بررسی شود.
- **proposal:** فایل‌ها بر اساس مسئولیت‌های موجود و بدون تغییر رفتار، مرحله‌ای جدا شوند و برای هر بخش تست مرزی افزوده شود.
- **confidence:** بالا

### A-31 — مدل زمان دوگانه و تبدیل‌های پراکنده

- **severity:** Low
- **path:** `src/crates/concat-core`، `src/crates/concat-project`، `src/crates/capcraft-android/src/lib.rs`
- **function:** `micros`، `seconds` و تبدیل‌های session/export/pool
- **evidence:** core زمان Rational را قرارداد اصلی می‌داند، project عمداً f64 ثانیه و String ID نگه می‌دارد و پل Android میکروثانیهٔ i64 می‌فرستد. تبدیل‌ها در چند نقطه انجام می‌شوند و quantise فریم در چند جا تعریف می‌شود. `micros` برای مقدار متناهی بسیار بزرگ به سقف i64 می‌رسد و برای NaN/Infinity صفر برمی‌گرداند.
- **impact:** خطر اختلاف یک فریم، گردکردن و رفتار لبه‌ای در زمان‌های بزرگ یا نامعتبر.
- **repro:** زمان‌های مرزی نرخ‌های ۲۴، ۳۰، ۶۰ و ۱۲۰ فریم و مقادیر NaN/Infinity در مسیر سند تا preview/export تست شوند.
- **proposal:** یک ماژول تبدیل زمان و سیاست quantise واحد تعریف و ورودی نامعتبر صریح رد شود.
- **confidence:** متوسط

### A-32 — API پل تا حدی JSON و stringly-typed است

- **severity:** Low
- **path:** `src/crates/capcraft-android/src/session.rs` و رکوردهای view/export
- **function:** `apply`، `apply_batch`، `add_text`، `add_shape`
- **evidence:** commandها و style متن و شکل JSON string هستند. kindها در رکوردهای view و stageهای export نیز در چند نقطه String هستند.
- **impact:** خطای schema فقط زمان اجرا دیده می‌شود و تغییر command در Rust الزاماً خطای compile در Kotlin نمی‌سازد.
- **repro:** نام یک فیلد command در Rust تغییر کند و بررسی شود که Kotlin بدون خطای compile همچنان ساخته می‌شود.
- **proposal:** commandهای پرکاربرد typed شوند یا schema و تست قرارداد مشترک بین Rust و Kotlin وجود داشته باشد.
- **confidence:** بالا

### A-33 — JavaVM به FFmpeg داده نمی‌شود و شکست init یک‌بار مصرف است

- **severity:** Medium
- **path:** `src/crates/capcraft-android/src/android.rs` و `src/crates/concat-media/src/ffi.rs`
- **function:** `Java_io_github_artcraftandroid_capcraft_NativeContext_init`، `set_android_java_vm`
- **evidence:** در `ffi.rs` تابع `set_android_java_vm` برای دادن JavaVM به libavcodec و کشف MediaCodec وجود دارد، اما init مشاهده‌شده فقط `ndk_context::initialize_android_context` را صدا می‌زند. همچنین `DONE: Once` حتی وقتی `NewGlobalRef` شکست می‌خورد مصرف می‌شود و فراخوانی بعدی دوباره تلاش نمی‌کند. exception معلق JNI نیز بررسی یا پاک نمی‌شود.
- **impact:** کشف MediaCodec روی بعضی SoCها می‌تواند ضعیف‌تر یا ناپایدارتر باشد. یک شکست گذرا در گرفتن global reference، تحویل Context را تا restart process از کار می‌اندازد.
- **repro:** همهٔ call siteهای `set_android_java_vm` بررسی و init با شکست مصنوعی NewGlobalRef و تلاش دوم تست شود.
- **proposal:** JavaVM در همان init به concat-media داده شود و Once فقط پس از موفقیت کامل مصرف شود؛ exception JNI بررسی و پاک شود.
- **confidence:** متوسط تا بالا؛ چون ممکن است caller دیگری در بخش خوانده‌نشده باشد

### A-34 — خطای preview در Kotlin بلعیده و maker متوقف می‌شود

- **severity:** Medium
- **path:** `src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/ui/editor/EditorScreen.kt`
- **function:** `rememberFrames`، `Preview`
- **evidence:** ساخت فریم با `runCatching { ... }.getOrNull()` انجام می‌شود. در playback، `val b = make(next) ?: break` maker را متوقف می‌کند. در حالت توقف نیز خطا فقط باعث بازگشت از `show` می‌شود.
- **impact:** تصویر می‌تواند ثابت یا قدیمی بماند درحالی‌که صدا ادامه دارد؛ کاربر و log ساخت‌یافته علت را نمی‌بینند و step-down کیفیت نیز از این خطا فعال نمی‌شود.
- **repro:** یک فریم preview به‌صورت مصنوعی خطا بدهد و ادامهٔ playback و پیام UI بررسی شود.
- **proposal:** خطا با شمارنده و backoff retry شود، پس از چند شکست کیفیت پایین بیاید و diagnostic قابل مشاهده ثبت شود.
- **confidence:** بالا

### A-35 — ترتیب start/stop playback و صدا زدن native از main

- **severity:** Medium
- **path:** `src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/ui/editor/EditorViewModel.kt`
- **function:** `start`، `stop`، `tick`، `scrub`
- **evidence:** `start` ابتدا coroutine روی main می‌سازد و بعد با `withContext(Threads.commands)` sync و play را اجرا می‌کند؛ `stop` مستقیم روی `Threads.commands` launch می‌شود. `tick` در هر فریم نمایش `positionUs()` و `isPlaying()` را صدا می‌زند.
- **impact:** start و stop سریع می‌توانند خارج از ترتیب به موتور برسند و صدا درحالی‌که UI متوقف است پخش شود. خواندن clock از main نیز قرارداد threading را شکننده می‌کند.
- **repro:** start و stop در فاصلهٔ بسیار کم چند بار تکرار و وضعیت واقعی player با `playing` مقایسه شود.
- **proposal:** همهٔ فرمان‌های playback از یک صف ترتیبی واحد با generation عبور کنند و clock از snapshot اتمی خوانده شود.
- **confidence:** بالا

### A-36 — build بومی همیشه release و بدون cache است و ABIهای دیگر runtime کامل ندارند

- **severity:** Low
- **path:** `src/crates/capcraft-android/android/app/build.gradle.kts`
- **function:** taskهای `CargoNdkBuild` و `UniffiBindgen`
- **evidence:** `CargoNdkBuild` همیشه `--release` اجرا می‌کند و `outputs.upToDateWhen { false }` دارد. پس از build، runtimeهای sherpa-onnx فقط برای `arm64-v8a` کپی می‌شوند، هرچند ABI با property قابل تغییر است.
- **impact:** build توسعه کند و پرهزینه است، debug native دشوار می‌شود و build برای ABI دیگر ممکن است در runtime به‌علت نبودن کتابخانهٔ sherpa-onnx شکست بخورد.
- **repro:** build debug و build با ABI غیر arm64 انجام و زمان، نوع Rust build و فایل‌های `.so` خروجی بررسی شوند.
- **proposal:** ورودی و خروجی task دقیق تعریف شود، variant debug از Rust debug استفاده کند و کپی runtime برای هر ABI یا رد صریح ABI پشتیبانی‌نشده انجام شود.
- **confidence:** بالا

### A-37 — ارجاع مردهٔ `concat-mcp` و featureهای GPU بی‌اثر

- **severity:** Low
- **path:** `src/Cargo.toml`، `src/crates/concat-render/Cargo.toml`، `src/crates/concat-export/Cargo.toml`، `src/crates/concat-host/Cargo.toml`
- **function:** تعریف workspace dependency و featureها
- **evidence:** در workspace ارجاع `concat-mcp` هست ولی پوشهٔ متناظر در `src/crates/` دیده نشد. feature `gpu` در render و export خالی است، درحالی‌که کامپوزیتور wgpu همیشه ساخته می‌شود. feature `gpu` در host آن دو را فعال می‌کند و اثر واقعی اصلی‌اش مسیر texture خود host است.
- **impact:** خواننده و ابزار build تصور می‌کنند GPU اختیاری یا crate دیگری وجود دارد؛ این ابهام می‌تواند به پیکربندی اشتباه و مستندات نادرست منجر شود.
- **repro:** featureها با و بدون `gpu` بررسی و وابستگی‌های فعال و ارجاع `concat-mcp` با فهرست crateها مقایسه شوند.
- **proposal:** ارجاع مرده حذف و نام feature host به معنای دقیق آن، مانند `window-texture`، تغییر کند یا GPU واقعاً اختیاری شود.
- **confidence:** بالا

## یافته‌های قابلیت B

### F-B-01 ـ شکاف تأیید (Verification gap) در تقریباً همه قابلیت‌ها
- شدت: بالا (برای تصمیم ریلیز)
- شاهد: از ۱۲۹ قابلیت فقط ۲ مورد شاهد گوشی دارند (B12/B13)؛ بقیه کد-محورند. تست Rust فراوان است ولی نتیجه اجرایش برای `d8300b22` در مخزن نیست و تست Kotlin وجود ندارد (`find src -path '*test*'` فقط فایل‌های Rust را نشان می‌دهد).
- اثر: «پیاده شده» با «روی گوشی کار می‌کند» یکی نیست؛ ریسک اصلی ریلیز همین است.
- پیشنهاد: چک‌لیست تست گوشی دسته‌ای (A تا H) روی بیلد همین HEAD + ثبت نتیجه CI/تست کنار هر ریلیز.

### F-B-02 ـ VP9 شفاف در موتور هست ولی کاربر به آن نمی‌رسد
- شدت: متوسط
- شاهد: `concat-media/encode.rs: VideoCodec::Vp9Alpha` در برابر فهرست ۴ کدکی `ExportSheet.kt:206`.
- اثر: قابلیت آماده موتور، بدون عرضه؛ یا باید به UI اضافه شود یا از ادعای قابلیت حذف شود.

### F-B-03 ـ کتابخانه صدای آماده به انتشار بیرونی وابسته است
- شدت: متوسط
- شاهد: `concat-host/sounds.rs: fetch_catalogue()` ـ پاسخ 404 یعنی «coming soon».
- اثر: روی گوشی ممکن است قفسه خالی دیده شود؛ قبل از ریلیز باید مانیفست منتشر و روی گوشی دیده شود.

### F-B-04 ـ زیرنویس فارسی و کلون صدا ادعای اثبات‌نشده‌اند
- شدت: متوسط
- شاهد: `transcribe.rs` مدل‌ها را «any language» معرفی می‌کند و هیچ تست/نمونه فارسی نیست؛ `chatterbox.rs` پشت feature است و `voices.rs` در لایه host است.
- اثر: برای کاربر فارسی‌زبان، این دو مورد باید جدا روی گوشی سنجیده شوند، نه با فرض چندزبانه‌بودن.

### F-B-05 ـ خروجی فقط صدا و XML/EDL وجود ندارد
- شدت: پایین تا متوسط (بسته به نیاز کاربر)
- شاهد: نبود مسیر audio-only در `ExportSheet.kt`/`export.rs` و نبود edl/fcpxml در کل `src`.
- اثر: کاربر برای MP3 یا انتقال پروژه به برنامه دیگر راه داخلی ندارد.

### F-B-06 ـ قدرت اصلی برنامه در عمق موتور است، نه در تأیید
- شدت: اطلاع‌رسانی
- شاهد: ۲۵۰ پکیج افکت/فیلتر در `concat-effects/packages`، موتور خروجی با fallback کدک و HDR/ProRes، و پوشش تقریباً کامل ابزارهای CapCutمانند در `Dock.kt`.
- اثر: اولویت بعدی نباید قابلیت تازه باشد؛ تأیید دسته‌ای روی گوشی و بستن Partialها بازده بیشتری دارد.

## یافته‌های Android/کارایی/امنیت C

### C-01 — پشتیبانی ABI عملاً فقط arm64 است و مسیر چند ABI ناقص به نظر می‌رسد

- **شدت:** بالا | **اطمینان:** زیاد
- **شاهد:** `gradle.properties` فقط `arm64-v8a` دارد؛ CI و Release هم فقط `aarch64-linux-android` و `-Pcapcraft.abis=arm64-v8a` می‌سازند. در `app/build.gradle.kts` مسیر sherpa به‌صورت ثابت `vendor/sherpa-onnx/jniLibs/arm64-v8a` است و `CargoNdkBuild.build()` کتابخانه‌های runtime را فقط وقتی `arm64-v8a` در فهرست باشد کپی می‌کند؛ برای `armeabi-v7a` یا `x86_64` کتابخانه‌های sherpa/ONNX متناظر کپی نمی‌شوند، هرچند کد نسخه‌بندی ABI برای آن‌ها وجود دارد.
- **اثر:** گوشی‌های ۳۲بیتی و بسیاری از امولاتورها/Chromebookهای x86_64 نصب نمی‌شوند یا در صورت ساخت چند ABI ممکن است هنگام بارگذاری کتابخانهٔ بومی کرش کنند. minSdk 29 نیز Android 9 و پایین‌تر را حذف می‌کند.
- **پیشنهاد:** یا رسماً «فقط arm64 و Android 10+» اعلام شود، یا برای هر ABI مسیر sherpa، FFmpeg، تست نصب و تست بارگذاری `.so` جدا ساخته شود. برای x86_64 مسیر `ORT_LIB_LOCATION` در `mobile-env.sh` هست ولی در Gradle/CI کامل نشده است.
- **آزمون:** ساخت جدا برای هر ABI و نصب روی دستگاه/امولاتور همان ABI؛ بررسی محتوای APK و اجرای زیرنویس، حذف پس‌زمینه و خروجی.

### C-02 — زنجیرهٔ ابزار بسیار تازه و compileSdk جلوتر از targetSdk است

- **شدت:** متوسط | **اطمینان:** متوسط
- **شاهد:** `compileSdk=37`، `targetSdk=36`، AGP `9.2.1`، Kotlin `2.3.21`، Compose BOM `2026.09.00`، NDK 29 و Rust `1.93.1` در `libs.versions.toml`، `app/build.gradle.kts` و `rust-toolchain.toml`.
- **اثر:** خطر ناسازگاری افزونه‌ها، تغییر رفتار APIهای تازه، دشواری بازتولید بیلد روی ماشین دیگر و وابستگی به SDK/NDK خاص بیشتر می‌شود. این به‌خودی‌خود باگ نیست، ولی هزینهٔ نگهداری و ریسک بیلد ریلیز را بالا می‌برد.
- **پیشنهاد:** ماتریس نسخه‌ها و دلیل انتخاب هرکدام ثبت شود؛ CI دست‌کم روی یک نسخهٔ پایدارتر/قدیمی‌تر هم smoke build داشته باشد؛ پیش از بالا بردن targetSdk، رفتار مجوزها، FGS و edge-to-edge روی نسخه‌های ۲۹ تا ۳۶ تست شود.
- **آزمون:** بیلد تمیز از صفر در CI و نصب روی APIهای ۲۹، ۳۱، ۳۳، ۳۴، ۳۵ و ۳۶.

### C-03 — قفل عمودی و `configChanges` گسترده، تبلت/تاشو/افقی را کنار می‌گذارد

- **شدت:** متوسط | **اطمینان:** زیاد
- **شاهد:** در `AndroidManifest.xml` اکتیویتی `screenOrientation="portrait"` است و `configChanges` شامل `orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|uiMode|density` می‌شود.
- **اثر:** ویرایش ویدیوی افقی روی تبلت، گوشی تاشو، حالت افقی و پنجرهٔ چندبخشی تجربهٔ محدودی دارد. سپردن همهٔ تغییر پیکربندی به برنامه یعنی تغییر تم، چگالی، زبان/جهت و اندازهٔ پنجره باید دستی درست مدیریت شود؛ در غیر این صورت UI کهنه یا بریده می‌ماند.
- **پیشنهاد:** دست‌کم برای عرض بزرگ اجازهٔ افقی داده شود و چیدمان دوپنله/واکنش‌گرا تست شود؛ موارد `configChanges` تا حد لازم کم شود تا Compose و منابع سیستمی خودشان بازسازی شوند.
- **آزمون:** چرخش، split-screen، تغییر تم و اندازهٔ فونت، تاشو در حالت باز/بسته و تبلت.

### C-04 — `largeHeap` و چند کش هم‌زمان می‌توانند فشار حافظه را پنهان و دیر آشکار کنند

- **شدت:** متوسط | **اطمینان:** متوسط
- **شاهد:** مانیفست `android:largeHeap="true"` دارد. کش نوار فیلم در `Thumbs.kt` تا ۳۲MB، کش انتخاب‌گر در `MediaPicker.kt` تا ۲۴MB است؛ علاوه بر آن کش فریم موتور بر اساس RAM کل در `concat-host/src/memory.rs` و `proxy.rs` اندازه می‌شود و مدل‌های ONNX/Whisper حافظهٔ بومی جدا می‌گیرند.
- **اثر:** روی گوشی کم‌RAM، برنامه دیرتر هشدار حافظه می‌گیرد ولی ممکن است ناگهانی توسط سیستم کشته شود؛ GC و jank هم بیشتر می‌شود. `largeHeap` جای بودجهٔ حافظهٔ واقعی را نمی‌گیرد.
- **پیشنهاد:** بودجهٔ مجموع کش‌ها بر اساس RAM و کلاس حافظهٔ دستگاه تعیین شود؛ هنگام خروجی/مدل سنگین کش بندانگشتی آزاد شود؛ نیاز واقعی به `largeHeap` با پروفایل روی گوشی ۴ تا ۶GB سنجیده شود.
- **آزمون:** پروژهٔ 4K چندلایه + حذف پس‌زمینه + خروجی، با ثبت peak PSS/RSS و شمار کشته‌شدن فرایند.

### C-05 — انتخاب‌گر رسانه کل گالری را یک‌جا می‌خواند و در UI فیلتر می‌کند

- **شدت:** متوسط | **اطمینان:** زیاد
- **شاهد:** `MediaPicker.kt` تابع `loadMedia()` بدون `LIMIT`/صفحه‌بندی همهٔ عکس و ویدیوهای `MediaStore.Files` را در `ArrayList` می‌ریزد؛ سپس در `MediaPickerPage` با `filter` و `chosen.indexOf(item)` برای هر خانه کار می‌کند.
- **اثر:** در گالری‌های ده‌ها هزارتایی، بازشدن انتخاب‌گر، مصرف حافظه و recomposition کند می‌شود؛ روی گوشی ضعیف احتمال jank و ANRِ غیرمستقیم بالا می‌رود، هرچند کوئری روی `Dispatchers.IO` است.
- **پیشنهاد:** صفحه‌بندی با `QUERY_ARG_LIMIT/OFFSET` یا کوئری جدا برای هر تب/آلبوم، نگه‌داشتن مجموعهٔ انتخاب‌شده به‌صورت `Set<Uri>` و بارگذاری تنبل بندانگشتی با لغو درخواست‌های خارج از صفحه.
- **آزمون:** گالری مصنوعی ۲۰هزار رسانه‌ای؛ زمان اولین نمایش، اسکرول و حافظه.

### C-06 — واردکردن رسانه سقف حجم و بررسی فضای آزاد ندارد و فایل نیمه‌کاره می‌ماند

- **شدت:** بالا | **اطمینان:** زیاد
- **شاهد:** `engine/Media.kt` تابع `importUri()` مستقیم `copyTo` می‌کند؛ نه `OpenableColumns.SIZE` خوانده می‌شود، نه فضای آزاد بررسی می‌شود و نه در خطا فایل مقصد حذف می‌شود. `uniqueFile()` هم بررسی وجود و ساخت فایل را اتمیک انجام نمی‌دهد.
- **اثر:** فایل بسیار بزرگ یا اشتراک‌گذاری مخرب می‌تواند حافظهٔ داخلی را پر کند، پروژه را خراب/نیمه‌کاره بگذارد و روی فضای کم بقیهٔ کارهای برنامه را هم مختل کند. دو واردکردن هم‌نام هم‌زمان می‌تواند روی یک مسیر رقابت کند.
- **پیشنهاد:** پیش از کپی اندازه و فضای آزاد با حاشیهٔ امن بررسی شود؛ کپی در فایل `.part` و rename اتمیک باشد؛ در خطا پاک‌سازی شود؛ سقف منطقی یا هشدار برای فایل‌های غول‌پیکر گذاشته شود.
- **آزمون:** واردکردن فایل بزرگ‌تر از فضای آزاد، قطع وسط کپی، دو فایل هم‌نام هم‌زمان و URI بدون اندازه.

### C-07 — خروجی اول در کش ساخته و بعد دوباره به MediaStore کپی می‌شود؛ پیش‌بررسی فضا نیست

- **شدت:** متوسط | **اطمینان:** زیاد
- **شاهد:** `ExportScreen.kt` خروجی موتور را در مسیر کش می‌گیرد و `publish()`/`publishGif()` آن را دوباره به Movies/Pictures کپی و سپس کش را حذف می‌کند. بررسی فضای آزاد پیش از شروع خروجی در این مسیر دیده نمی‌شود.
- **اثر:** برای خروجی چندگیگابایتی تقریباً دو برابر فضا و زمان I/O لازم است؛ نزدیک پر بودن حافظه، خروجی طولانی در انتها شکست می‌خورد. نگه‌داشتن صفحه روشن (`keepScreenOn`) هم مصرف باتری و گرما را زیاد می‌کند.
- **پیشنهاد:** برآورد حجم خروجی و فضای لازم پیش از شروع؛ در صورت امکان نوشتن مستقیم به MediaStore یا دست‌کم هشدار و پیشنهاد پاک‌کردن کش؛ `keepScreenOn` فقط وقتی لازم است.
- **آزمون:** خروجی 4K طولانی با فضای آزاد کم و اندازه‌گیری زمان کپی دوم و دما.

### C-08 — سرویس پیش‌زمینه از خروجی محافظت کامل نمی‌کند؛ مرگ فرایند یعنی از دست رفتن کار

- **شدت:** متوسط | **اطمینان:** زیاد
- **شاهد:** `ExportService.onStartCommand()` در شکست `startForeground` فقط `stopSelf()` می‌کند و `START_NOT_STICKY` برمی‌گرداند؛ `onTimeout()` هم فقط سرویس را متوقف می‌کند. خود خروجی روی نخ موتور است و checkpoint/resume یا WorkManager دیده نمی‌شود. شروع سرویس در `ExportService.start()` با `runCatching` بی‌صدا بلعیده می‌شود.
- **اثر:** پس از سهمیهٔ FGS در Android 15، بستن برنامه یا کشته‌شدن فرایند می‌تواند خروجی طولانی را بی‌صدا نابود کند، درحالی‌که کاربر تصور می‌کند در پس‌زمینه ادامه دارد.
- **پیشنهاد:** وضعیت خروجی پایدار ذخیره شود؛ در timeout/شکست FGS به کاربر گفته شود برنامه را باز نگه دارد یا خروجی متوقف/قابل ادامه شود؛ برای کارهای طولانی checkpoint یا دست‌کم فایل ناقص قابل شناسایی باشد.
- **آزمون:** شروع خروجی، رفتن به پس‌زمینه، کشتن فرایند، رد مجوز اعلان و شبیه‌سازی timeout سرویس.

### C-09 — وضعیت ناوبری و خروجی در برابر بازسازی اکتیویتی/مرگ فرایند شکننده است

- **شدت:** متوسط | **اطمینان:** متوسط
- **شاهد:** در `MainActivity.kt` صفحه با `remember { mutableStateOf<Screen>(Screen.Home) }` نگه داشته می‌شود، نه `rememberSaveable`/SavedState؛ `shared` هم فقط در حافظه است. در `ExportScreen.kt` شروع خروجی داخل `LaunchedEffect(attempt)` است و شناسهٔ پایدار کار خروجی دیده نمی‌شود.
- **اثر:** مرگ فرایند کاربر را به خانه برمی‌گرداند و ممکن است اشتراک ورودی یا زمینهٔ ویرایش گم شود. بازسازی صفحهٔ خروجی در شرایط خاص می‌تواند خطر شروع دوباره یا وضعیت نامشخص بسازد، هرچند `configChanges` بیشتر بازسازی‌ها را کم کرده است.
- **پیشنهاد:** مسیر پروژه و مرحلهٔ خروجی در SavedState/ViewModel پایدار شود؛ شروع خروجی idempotent و دارای job id باشد؛ intent اشتراکی پس از مصرف پاک شود.
- **آزمون:** «Don't keep activities»، کشتن فرایند در ویرایش/خروجی و بازگشت از Recents.

### C-10 — مجوزهای رسانه گسترده‌تر از نیاز هر عملیات خواسته می‌شوند

- **شدت:** متوسط | **اطمینان:** زیاد
- **شاهد:** مانیفست `READ_MEDIA_VIDEO`، `READ_MEDIA_IMAGES`، `READ_MEDIA_VISUAL_USER_SELECTED`، `READ_MEDIA_AUDIO` و `READ_EXTERNAL_STORAGE` تا API 32 دارد. `MediaPicker.permissions()` در Android 14+ هر سه مجوز تصویری را با هم می‌خواهد، حتی وقتی فقط ویدیو یا فقط عکس لازم است؛ `canRead()` با گرفتن هرکدام راضی می‌شود.
- **اثر:** اعتماد کاربر و بررسی فروشگاه سخت‌تر می‌شود؛ کاربر ممکن است برای انتخاب یک ویدیو با درخواست دسترسی به همهٔ عکس‌ها روبه‌رو شود. نکتهٔ مثبت این است که Photo Picker جایگزین وجود دارد و دسترسی محدود پشتیبانی می‌شود.
- **پیشنهاد:** مجوز دقیقاً بر اساس نوع درخواست خواسته شود؛ برای صدا فقط هنگام بازکردن Sounds؛ توضیح درون‌برنامه‌ای پیش از درخواست سیستمی نمایش داده شود.
- **آزمون:** رد هر مجوز به‌تنهایی، دسترسی محدود، لغو مجوز از تنظیمات و بازگشت به برنامه.

### C-11 — اکتیویتی exported هر رسانهٔ اشتراکی را می‌پذیرد، بدون اعتبارسنجی پیش از کپی

- **شدت:** متوسط | **اطمینان:** زیاد
- **شاهد:** `AndroidManifest.xml` برای `SEND`، `SEND_MULTIPLE`، `VIEW` و `EDIT` با `video/*` و `image/*` exported است؛ `MainActivity.sharedUris()` فقط URIها را جمع می‌کند. در مسیر واردکردن، پیش از کپی بررسی MIME واقعی، اندازه و تعداد مؤثر دیده نمی‌شود.
- **اثر:** برنامهٔ دیگر می‌تواند فایل جعلی با MIME ویدیویی، فایل عظیم یا تعداد زیاد URI بفرستد و هزینهٔ کپی/تجزیهٔ بومی را تحمیل کند. این بیشتر DoS محلی است تا دسترسی مستقیم به داده.
- **پیشنهاد:** سقف تعداد و حجم، بررسی نوع با resolver و probe سبک پیش از کپی کامل، و تأیید کاربر برای مجموعه‌های بزرگ.
- **آزمون:** اشتراک فایل متنی با MIME ویدیویی، ۱۰۰ URI، URI لغوشده و فایل چندگیگابایتی.

### C-12 — سطح حملهٔ تجزیه‌گرهای بومی بزرگ است و همه در فرایند اصلی اجرا می‌شوند

- **شدت:** بالا | **اطمینان:** زیاد
- **شاهد:** FFmpeg 8.1 به‌صورت static لینک می‌شود (`src/scripts/ffmpeg-mobile.sh`)؛ `concat-media/Cargo.toml` از `ffmpeg-the-third` استفاده می‌کند. Whisper، sherpa-onnx/ONNX Runtime، `resvg` برای SVG و فونت‌ها نیز در همان فرایندند. تنها unsafe صریح crate اندروید در `capcraft-android/src/android.rs` است، اما FFIهای JNA/UniFFI و کتابخانه‌های C/C++ مرز اعتماد بزرگی می‌سازند.
- **اثر:** فایل رسانه، زیرنویس، فونت، SVG یا مدل مخرب می‌تواند کرش، مصرف حافظهٔ شدید یا در بدترین حالت اجرای کد در سطح مجوزهای برنامه ایجاد کند. Rust بودن لایهٔ بالا این خطر را در FFmpeg/ONNX از بین نمی‌برد.
- **پیشنهاد:** به‌روزرسانی سریع FFmpeg/ONNX/Whisper، fuzzing ورودی‌های رسانه و زیرنویس، سقف ابعاد/نرخ فریم/مدت پیش از decode، و در بلندمدت جداسازی تجزیهٔ نامطمئن در فرایند جدا با مجوز کمتر.
- **آزمون:** مجموعه فایل‌های خراب/بریده، ابعاد افراطی، codecهای نادر و fuzz کوتاه روی probe/import.

### C-13 — دانلود مدل hash دارد، اما سقف حجم و محدودیت scheme کامل نیست

- **شدت:** متوسط | **اطمینان:** زیاد
- **شاهد:** `concat-host/src/models.rs` در `attempt()` هرقدر سرور بفرستد می‌نویسد و `estimate` را سقف نمی‌کند؛ بررسی فضای آزاد هم نیست. `sources_for()` نشانی پایهٔ سفارشی را بدون اجبار `https://` می‌پذیرد و `net::get()` اصولاً HTTP را هم می‌تواند بگیرد. digest نهایی جلوی نصب فایل جعلی مدل را می‌گیرد، ولی جلوی پرشدن دیسک را نمی‌گیرد.
- **اثر:** سرور/آینهٔ خراب یا بدخواه می‌تواند دیسک را پر کند؛ دانلود HTTP حریم خصوصی و دسترس‌پذیری را کم می‌کند، هرچند یکپارچگی مدل با SHA-256 حفظ می‌شود.
- **پیشنهاد:** سقف سخت بر اساس اندازهٔ جدول + حاشیه، بررسی فضای آزاد، فقط HTTPS برای منابع سفارشی و توقف فوری هنگام عبور از سقف.
- **آزمون:** سرور آزمایشی با Content-Length دروغین، پاسخ بی‌پایان و نشانی سفارشی HTTP.

### C-14 — پروژهٔ واردشده می‌تواند به فایل‌های بیرون پوشه اشاره کند و بعداً آن‌ها را در بستهٔ اشتراکی بیرون بدهد

- **شدت:** بالا | **اطمینان:** زیاد
- **شاهد:** `ProjectBundle.import()` مسیرهای مطلق موجود در `concat.json` را نگه می‌دارد و فقط مسیرهای نسبی/placeholder را به پوشهٔ تازه وصل می‌کند؛ `validate()` فقط وجود ابعاد و timeline را بررسی می‌کند. در جهت عکس، `ProjectBundle.export()` تابع `packReference()` هر فایل بیرونیِ ارجاع‌شده در سند را داخل zip کپی می‌کند.
- **اثر:** بستهٔ پروژهٔ مخرب می‌تواند به مسیرهای قابل خواندن توسط برنامه اشاره کند؛ اگر کاربر بعداً همان پروژه را برای اشتراک صادر کند، محتوای آن فایل‌ها ممکن است ناخواسته داخل بسته برود. همچنین پس‌زمینهٔ تصویری و ارجاع‌های دیگر در سند می‌توانند مسیر مطلق داشته باشند.
- **پیشنهاد:** هنگام import همهٔ مسیرها به داخل پوشهٔ پروژه محدود یا به‌صورت «رسانهٔ گمشده» علامت زده شوند؛ هنگام export فهرست فایل‌های بیرونی به کاربر نشان داده و تأیید گرفته شود.
- **آزمون:** ساخت بسته با مسیر مطلق به فایل آزمایشی بیرون پروژه، import و سپس export و بررسی محتوای zip.

### C-15 — گزارش کرش ممکن است مسیر فایل و جزئیات دستگاه را بدون پاک‌سازی نگه دارد

- **شدت:** کم | **اطمینان:** زیاد
- **شاهد:** `CapCraftApplication.kt` شیء `CrashReport` نسخه، مدل دستگاه و stack trace کامل را در `last-crash.txt` می‌نویسد؛ `MainActivity.CrashReportDialog()` متن را نشان می‌دهد و هشدار می‌دهد ممکن است نام فایل داشته باشد، سپس امکان کپی و بازکردن GitHub می‌دهد. ارسال خودکار وجود ندارد و `allowBackup=false` است.
- **اثر:** اگر کاربر بدون خواندن کپی/منتشر کند، نام پروژه یا مسیر رسانه لو می‌رود. فایل تا زمان ردکردن روی دستگاه می‌ماند.
- **پیشنهاد:** حذف مسیرهای مطلق و نام فایل‌ها به‌صورت پیش‌فرض، نمایش نسخهٔ پاک‌سازی‌شده و حذف خودکار پس از مدت کوتاه.
- **آزمون:** کرش هنگام بازبودن پروژه با نام حساس و بررسی متن گزارش.

### C-16 — `FileProvider` کل پوشهٔ external-files را قابل ارجاع می‌کند

- **شدت:** متوسط | **اطمینان:** زیاد
- **شاهد:** `res/xml/file_paths.xml` شامل `<external-files-path name="external_exports" path="." />` است؛ یعنی ریشهٔ کل پوشهٔ اختصاصی خارجی، نه فقط زیرپوشهٔ خروجی. provider exported نیست و grant موقت لازم دارد.
- **اثر:** اگر URIای با grant خواندن به برنامهٔ دیگر داده شود یا در آینده اشتباه استفاده شود، دامنهٔ قابل دسترسی بزرگ‌تر از نیاز اشتراک یک خروجی است.
- **پیشنهاد:** مسیر را به زیرپوشهٔ مشخص مثل `exports/` یا `CapCraft/` محدود کنید و برای هر اشتراک فقط همان فایل grant شود.
- **آزمون:** تلاش برنامهٔ آزمایشی برای خواندن فایل همسایه با URI خروجی.

### C-17 — بیلد release محلی بدون کلید، بی‌صدا با کلید debug امضا می‌شود

- **شدت:** کم | **اطمینان:** زیاد
- **شاهد:** `app/build.gradle.kts` اگر `CAPCRAFT_KEYSTORE` نباشد و unsigned هم نباشد، signingConfig ریلیز را debug می‌گذارد. گردش‌کار `release.yml` برای tag بدون کلید خطا می‌دهد و امضای debug را بررسی می‌کند، پس مسیر رسمی محافظت شده است.
- **اثر:** APK دستی ممکن است اشتباهی به‌عنوان ریلیز رسمی پخش شود و بعداً به‌روزرسانی با کلید اصلی روی آن نصب نشود.
- **پیشنهاد:** برای `assembleRelease` بدون کلید، مگر با فلگ صریح dry-run، بیلد متوقف شود یا نام خروجی و هشدار بسیار واضح داشته باشد.
- **آزمون:** بیلد محلی بدون متغیرهای کلید و بررسی گواهی خروجی.

### C-18 — زنجیرهٔ تأمین بومی checksum و pin کامل ندارد

- **شدت:** متوسط | **اطمینان:** زیاد
- **شاهد:** `ffmpeg-mobile.sh` آرشیو FFmpeg را با curl می‌گیرد و بدون checksum/امضا باز می‌کند؛ `sherpa-mobile.sh` نیز tarball کتابخانه‌های `.so` را بدون checksum می‌گیرد. در CI اکشن‌ها با tag نسخه‌ای آمده‌اند، نه SHA کامل؛ `cargo install cargo-ndk --version 4.1.2 --locked` بهتر است ولی خود باینری/منبع آن pin رمزنگاری‌شده ندارد. Dependabot هفتگی هست و طبق `dependabot.yml` به‌روزرسانی‌های minor/patch گروهی می‌آیند؛ گردش‌کار automerge نیز وجود دارد.
- **اثر:** سازش CDN/حساب انتشار یا جابه‌جایی tag می‌تواند کد بومی وارد APK کند؛ این کد با مجوزهای کامل برنامه اجرا می‌شود.
- **پیشنهاد:** SHA-256 ثابت برای FFmpeg و sherpa، pin اکشن‌ها با commit SHA، verification metadata برای Gradle و بازبینی انسانی برای automerge وابستگی‌های بومی/امنیتی.
- **آزمون:** تغییر عمدی یک بایت آرشیو در محیط آزمایشی باید بیلد را متوقف کند.

### C-19 — انتقال فریم پیش‌نمایش کپی RGBA دارد و محاسبهٔ اندازهٔ Bitmap محافظ سرریز ندارد

- **شدت:** کم | **اطمینان:** متوسط
- **شاهد:** `engine/Engine.kt` تابع `Picture.intoBitmap()` بررسی `rgba.size < w * h * 4` را با `Int` انجام می‌دهد؛ برای ابعاد افراطی ضرب می‌تواند سرریز شود. همان تابع Bitmap موجود را در صورت هم‌اندازه بودن reuse می‌کند که نکتهٔ مثبت است، اما دادهٔ RGBA از مرز UniFFI/JNA کپی می‌شود.
- **اثر:** در ابعاد غیرعادی احتمال خطا/کرش و در پیش‌نمایش پررزولوشن هزینهٔ تخصیص و کپی هر فریم بالاست.
- **پیشنهاد:** محاسبه با `Long` و سقف ابعاد پیش‌نمایش؛ در بلندمدت انتقال با direct buffer یا سطح GPU بدون کپی کامل.
- **آزمون:** ابعاد مرزی ساختگی و پروفایل تخصیص در پخش ۷۲۰p/1080p.

### C-20 — کارهای سنگین نخ جدا می‌سازند و لغو/اولویت یکپارچهٔ روشنی ندارند

- **شدت:** کم | **اطمینان:** متوسط
- **شاهد:** `capcraft-android/src/speech.rs` برای دانلود، زیرنویس، transcript و TTS هر بار `std::thread::Builder::spawn` می‌کند؛ `cancel_speech()` همهٔ کارهای گفتار را با هم لغو می‌کند. در Kotlin نیز `Threads` برای دستور، پیش‌نمایش و بندانگشتی dispatcher جدا دارد و پروکسی/خروجی/مدل هم‌زمان می‌توانند رقابت کنند.
- **اثر:** شروع چند کار سنگین می‌تواند گرما، باتری و کندی پیش‌نمایش ایجاد کند؛ لغو یک کار ممکن است کار دیگر را هم ببندد یا وضعیت UI را مبهم کند.
- **پیشنهاد:** صف کار واحد با اولویت، شناسه و لغو مستقل؛ هنگام خروجی، پروکسی و مدل‌های غیرضروری متوقف یا کم‌اولویت شوند.
- **آزمون:** هم‌زمانی خروجی + زیرنویس خودکار + ساخت پروکسی و ثبت دما/فریم‌ریت.

---

## یافته‌های بیلد D-B

### D-B1 — CI هیچ تستی اجرا نمی‌کند (بالا)
- **شاهد:** در `.github/workflows/ci.yml` و `release.yml` هیچ‌کدام از `cargo test`، ‏clippy، ‏`cargo fmt --check`، تست یونیت کاتلین، lint اندروید یا تست ابزاری نیست (جست‌وجوی این کلیدواژه‌ها در `.github/` خروجی ندارد). CI دو جاب دارد: `kotlin-guard` (اسکریپت پایتون) و `apk` (فقط `assembleRelease`).
- **زمینه:** در سورس ۱٬۰۳۲ ‏`#[test]` در ۱۱۳ فایل Rust هست (concat-project ‏193، concat-host ‏168 شامل ۱۸ تست یکپارچه در `tests/export.rs` و `tests/stabilize.rs`، concat-media ‏157، concat-render ‏111، capcraft-android ‏91 و بقیه) و ۲۵۰ پکیج افکت هرکدام `fixtures.toml` دارند. سمت کاتلین: `testImplementation(libs.junit)` در `app/build.gradle.kts` هست ولی `app/src/` فقط `main` دارد؛ هیچ تست کاتلینی وجود ندارد.
- **اثر:** رگرسیون رفتاری (موتور، تایم‌لاین، اکسپورت، زیرنویس) با CI سبز هم می‌تواند وارد main شود؛ «CI پاس شد» فقط یعنی کامپایل شد. این با سابقه‌ی ریپو مهم‌تر می‌شود: کامنت سر `ci.yml` می‌گوید بیلدهای ۹ و ۱۱ و ۱۴ روی main شکسته بودند چون PR قبل از مرج بیلد نمی‌شد؛ حالا آن سوراخ بسته شده ولی سوراخ تست باز است.
- **پیشنهاد:** دست‌کم یک جاب `cargo test` برای کریت‌های سبک/بدون FFmpeg دسکتاپ (مثل concat-core، concat-project، concat-effects، concat-text) و `cargo clippy`/`fmt --check` (کامپوننت‌هایشان از قبل در تول‌چین نصب می‌شوند)؛ تست‌های سنگین‌تر (concat-host/tests) می‌توانند شبانه یا دستی باشند، ولی باید صریحاً معلوم باشد کدام تست کجا اجرا می‌شود.

### D-B2 — مرج خودکار Dependabot روی همان CI بدون تست تکیه دارد (متوسط)
- **شاهد:** `.github/dependabot.yml` هفته‌ای (شنبه) برای gradle و cargo و github-actions آپدیت باز می‌کند (گروه‌های minor/patch، سقف ۵ PR)؛ `.github/workflows/dependabot-automerge.yml` بعد از موفقیت CI، آپدیت‌های غیر-major را squash-merge می‌کند. تشخیص major با regex روی عنوان PR است و اگر عنوان با الگوی «Bump x from A to B» نخواند، `major=false` فرض می‌شود و مرج انجام می‌شود (برای PRهای گروهی عنوان همین‌طور است و عمداً مرج می‌شوند، چون گروه فقط minor/patch دارد).
- **اثر:** آپدیت minor یک وابستگی Rust/AndroidX فقط با «APK کامپایل شد» وارد main می‌شود؛ تغییر رفتاری minorها گرفته نمی‌شود. ریسک دوم: اگر قالب عنوان Dependabot عوض شود، یک major هم ممکن است «غیر-major» تشخیص داده شود. ریسک سوم: ورک‌فلو سطح بالا `contents: write` و `pull-requests: write` دارد و کامنت خودش می‌گوید branch rule روی main نیست؛ یعنی پوش مستقیم به main هم CI را دور می‌زند (CI بعد از پوش اجرا می‌شود، نه قبلش).
- **پیشنهاد:** بعد از D-B1 این ریسک خیلی کم می‌شود. تا آن وقت، یا automerge فقط برای github-actions و پچ‌ها بماند، یا تشخیص major به‌جای عنوان از متادیتای Dependabot خوانده شود و در حالت نامشخص مرج انجام نشود (fail-closed).

### D-B3 — دانلودهای بیلد بدون checksum/امضا (متوسط)
- **شاهد:** `ffmpeg-mobile.sh:39-40` تاربال `ffmpeg-8.1.tar.xz` را از ffmpeg.org با curl می‌گیرد و بدون بررسی SHA-256/امضای GPG باز می‌کند؛ `sherpa-mobile.sh:42-43` آرشیو آماده‌ی `.so`ها را از ریلیز گیت‌هاب می‌گیرد و بدون checksum داخل APK می‌گذارد. در کل اسکریپت‌ها و ورک‌فلوها هیچ `sha256`/`gpg` نیست (تنها checksum موجود، توزیع Gradle است). افزون بر این `ort` با فیچر `download-binaries` در زمان بیلد باینری ONNX Runtime دانلود می‌کند (`src/Cargo.toml:48`) و whisper-rs سورس whisper.cpp را با cmake می‌سازد؛ درستی آن‌ها به مکانیزم خود کریت‌ها واگذار شده و در این ریپو چیزی ثبت نشده است.
- **اثر:** زنجیره‌ی تأمین (supply chain) بیلد ریلیز به TLS و سلامت سرور/حساب k2-fsa وابسته است؛ یک تاربال دست‌کاری‌شده مستقیم وارد APK امضاشده می‌شود. برای FFmpeg که از سورس ساخته می‌شود، checksum رسمی منتشر می‌شود و افزودنش ارزان است.
- **پیشنهاد:** SHA-256 مورد انتظار FFmpeg و sherpa-onnx (به‌ازای نسخه) در اسکریپت‌ها پین و قبل از بازکردن بررسی شود؛ نسخه‌ها هم از env قابل override نباشند یا override با checksum هماهنگ شود (نگاه کنید D-B4).

### D-B4 — کلید کش FFmpeg همه‌ی ورودی‌ها را پوشش نمی‌دهد (پایین)
- **شاهد:** کلید کش در `ci.yml:75` و `release.yml:89` فقط نسخه‌ی NDK و هش `ffmpeg-mobile.sh` است؛ ولی اسکریپت نسخه را از `FFMPEG_VERSION` (پیش‌فرض 8.1، خط ۲۷) و API را از `ANDROID_API` (پیش‌فرض ۲۶، خط ۳۰) می‌خواند. اگر کسی این envها را در ورک‌فلو ست کند، کش قدیمی بی‌سروصدا استفاده می‌شود. همچنین `ANDROID_API=26` با minSdk ‏29 و `--platform 29` در cargo-ndk یکی نیست؛ فعلاً بی‌ضرر است (FFmpeg برای API قدیمی‌تر ساخته می‌شود) ولی دو عدد متفاوت برای «حداقل API» در دو جا نگهداری می‌شود و کامنت `mobile-env.sh` هنوز از `--platform 26` و پکیج قدیمی `concat-android` حرف می‌زند.
- **پیشنهاد:** نسخه‌ی FFmpeg و API داخل کلید کش بیاید یا envها حذف و مقدارها ثابت شوند؛ کامنت‌های کهنه‌ی اسکریپت‌ها به‌روز شوند.

### D-B5 — چند ABI بودن Gradle اسمی است؛ sherpa فقط arm64 کپی می‌شود (متوسط)
- **شاهد:** `capcraft.abis` می‌تواند چند ABI بگیرد و `CargoNdkBuild` برای همه `cargo ndk -t` می‌زند، ولی `sherpaLibDir` همیشه پوشه‌ی `arm64-v8a` است (`app/build.gradle.kts:61-63`) و کپی کتابخانه‌های ران‌تایم فقط وقتی انجام می‌شود که `arm64-v8a` در فهرست باشد و فقط داخل همان پوشه (`app/build.gradle.kts:106-112`). بایندینگ UniFFI هم از `.so` اولین ABI ساخته می‌شود (`app/build.gradle.kts:337`). اسکریپت sherpa برای x86_64 وجود دارد ولی Gradle آن را نمی‌شناسد.
- **اثر:** بیلد `armeabi-v7a` یا `x86_64` یا چند ABI یا بدون کتابخانه‌های sherpa ساخته می‌شود (خرابی زمان اجرا در Isolate voice/TTS) یا اصلاً تست نشده است. CI و ریلیز فقط arm64 می‌سازند، پس امروز مشکلی در محصول نیست؛ خطر وقتی است که کسی به اتکای `gradle.properties` فکر کند چند ABI پشتیبانی می‌شود. versionCode هم برای چند ABI رقم ۰ می‌گذارد، یعنی این مسیر طراحی شده ولی کامل نشده است.
- **پیشنهاد:** یا پشتیبانی چند ABI کامل شود (sherpa به‌ازای ABI)، یا Gradle برای ABI غیر از arm64-v8a خطای صریح بدهد.

### D-B6 — نسخه‌های شناور در CI و نبود قفل وابستگی Gradle (متوسط)
- **شاهد:** اکشن‌ها با تگ major شناورند (`actions/checkout@v7`، ‏`setup-java@v6`، ‏`cache@v5`، ‏`upload-artifact@v7`، ‏`download-artifact@v8`، ‏`Swatinem/rust-cache@v2`) و به SHA پین نشده‌اند؛ `apt-get install -y cmake libclang-dev` بدون نسخه است (`ci.yml:53`)؛ رانر `ubuntu-24.04` و JDK ‏21 پچ‌شناورند؛ پلتفرم و build-tools اندروید از ایمیج رانر می‌آیند و در ریلیز `apksigner` از «جدیدترین build-tools نصب‌شده» برداشته می‌شود (`release.yml`، گام APK). سمت Gradle نه dependency locking هست نه `verification-metadata.xml`؛ نسخه‌های مستقیم در `libs.versions.toml` پین‌اند ولی وابستگی‌های transitive با قیدهای خودشان حل می‌شوند و قفلی برایشان نیست. سمت Cargo هم بیلد بدون `--locked`/`--frozen` اجرا می‌شود (`app/build.gradle.kts`، فرمان cargo ndk و cargo run bindgen)؛ لاک‌فایل هست ولی اجرایش اجباری نیست.
- **اثر:** همان کامیت در دو هفته‌ی متفاوت می‌تواند با تول‌چین/وابستگی متفاوت بیلد شود؛ بازتولید بیلد ریلیز و عیب‌یابی «روی CI من کار می‌کرد» سخت می‌شود.
- **پیشنهاد:** پین اکشن‌ها به SHA، افزودن `--locked` به هر دو فرمان cargo، و فعال‌کردن قفل/verification برای Gradle؛ نسخه‌ی cmake/libclang و build-tools دست‌کم در لاگ ریلیز ثبت شود.

### D-B7 — دو نسخه‌ی متفاوت برای یک محصول و نبود بررسی متقابل (پایین)
- **شاهد:** ورک‌اسپیس Cargo نسخه‌ی `0.2.8` دارد (`src/Cargo.toml:6`)، اپ `0.0.4-beta` (`gradle.properties:21`). ورک‌فلوی ریلیز فقط برابری تگ با `gradle.properties` را چک می‌کند و versionCode را Gradle از روی نسخه حساب و با مقدار ثبت‌شده مقابله می‌کند (`app/build.gradle.kts:24-48`) — این بخش خوب است — ولی هیچ‌جا رابطه‌ی نسخه‌ی Cargo با نسخه‌ی اپ تعریف یا بررسی نشده است.
- **اثر:** در گزارش باگ/لاگ معلوم نیست `0.2.8` دقیقاً کدام APK است؛ اگر روزی نسخه‌ی کریت‌ها جایی نمایش داده شود کاربر دو عدد می‌بیند.
- **پیشنهاد:** یا نسخه‌ی ورک‌اسپیس با اپ یکی شود، یا در README/NOTICE صریح نوشته شود که 0.2.8 نسخه‌ی موتور Concat است و نسخه‌ی محصول همان `capcraft.version` است.

### D-B8 — نگهبان کاتلین کمتر از چیزی است که مستندش می‌گوید (پایین)
- **شاهد:** داک‌استرینگ `scripts/check-kotlin-syntax.py` سه بررسی را وعده می‌دهد (ایمپورت tr/trf، پرانتز اضافه، و «متعادل‌بودن (){}[] در هر فایل») ولی کد فقط دو تای اول را دارد؛ بررسی تعادل اصلاً پیاده نشده است. همچنین `AGENTS.md` می‌گوید قبل از پوش با آرگومان `origin/main` اجرا شود (فقط فایل‌های تغییرکرده) ولی CI بدون آرگومان همه‌ی فایل‌های `.kt` را چک می‌کند؛ حالت آرگومان‌دار فایل‌های untracked را نمی‌بیند (`git diff --name-only`).
- **اثر:** اتکای کاذب به نگهبان؛ خطای تعادل پرانتز که اسمش در سند هست گرفته نمی‌شود و دیر، بعد از بیلد Rust، در کامپایل کاتلین معلوم می‌شود.
- **پیشنهاد:** یا بررسی سوم پیاده شود یا داک‌استرینگ اصلاح شود؛ رفتار CI و دستور AGENTS یکی شود.

### D-B9 — ریلیز: نقاط قوت و شکاف‌ها (اطلاع‌رسانی/پایین)
- **قوت‌ها (شاهد):** تگ `v*` ریلیز draft می‌سازد و دستی منتشر می‌شود؛ اجرای دستی dry-run است و چیزی منتشر نمی‌کند؛ اگر کلید ریلیز نباشد بیلد تگ‌دار خطا می‌دهد («ریلیز هرگز با کلید دیباگ امضا نمی‌شود») و بعد از بیلد هم گواهی APK با apksigner بررسی می‌شود تا دیباگ نباشد؛ کلید از secret به‌صورت base64 در `$RUNNER_TEMP` نوشته و در گام `always()` پاک می‌شود؛ concurrency ریلیز را وسط کار کنسل نمی‌کند؛ `--verify-tag` و `--generate-notes` استفاده می‌شود.
- **شکاف‌ها:** خروجی فقط یک APK ‏arm64 است (نه AAB، نه ABI دیگر)؛ فایل mapping ‏R8 آپلود نمی‌شود، پس کرش ریلیز بعداً deobfuscate نمی‌شود؛ checksum/SBOM/attestation برای APK منتشر نمی‌شود؛ artifact ریلیز retention مشخص ندارد (CI ‏۷ روز دارد)؛ یادداشت ریلیز خودکار از PRهاست و CHANGELOG دستی فقط خلاصه‌ی دو روز را دارد (نگاه کنید D-L5).
- **پیشنهاد:** آپلود mapping و SHA-256 ‏APK کنار ریلیز؛ بقیه انتخاب محصول است و باید آگاهانه باشد.

### D-B10 — بیلد محلی به «جدیدترین NDK نصب‌شده» برمی‌گردد (پایین)
- **شاهد:** هر سه اسکریپت `src/scripts/*.sh` اگر `ANDROID_NDK_HOME` ست نباشد جدیدترین پوشه‌ی زیر `$ANDROID_HOME/ndk/*` را برمی‌دارند؛ `mobile-env.sh` پلتفرم SDK را هم «جدیدترین android-*» می‌گیرد. در CI ‏NDK پین است، ولی محلی با نصب یک NDK تازه، بیلد بی‌سروصدا عوض می‌شود و با CI فرق می‌کند. README هم فقط می‌گوید SDK ‏API ‏37 و NDK ‏29.0.14206865، ولی اسکریپت اجبارش نمی‌کند.
- **پیشنهاد:** اسکریپت‌ها اگر NDK پیدا شده با نسخه‌ی مورد انتظار یکی نیست هشدار/خطا بدهند.

## یافته‌های لایسنس D-L

#### D-L1 — لایسنس وزیرمتن داخل APK هست ولی در صفحه‌ی لایسنس اپ دیده نمی‌شود (پایین)
- **شاهد:** `app/build.gradle.kts` فایل `LICENSE-Vazirmatn.txt` را به `licences/` داخل assets کپی می‌کند، ولی فهرست ثابت `LicencesScreen` در `AboutScreens.kt:209-215` فقط پنج مورد دارد (NOTICE.md، ‏LICENSE.txt، ‏THIRD_PARTY_NOTICES.md، ‏Lucide، ‏Material Symbols) و وزیرمتن در آن نیست. متن THIRD_PARTY_NOTICES هم کاربر را به `licences/LICENSE-Vazirmatn.txt` در اپ ارجاع می‌دهد که از رابط کاربری قابل رسیدن نیست.
- **اثر:** تعهد OFL برای همراه‌بودن لایسنس با فونت عملاً با حضور فایل در APK و ذکر در THIRD_PARTY_NOTICES پوشش داده شده، ولی ناسازگاری داخلی سند و رابط است و کاربر نمی‌تواند آن را ببیند.
- **پیشنهاد:** یک ردیف به فهرست `LicencesScreen` اضافه شود.

#### D-L2 — `libc++_shared.so` بدون هیچ ذکری داخل APK می‌رود (پایین)
- **شاهد:** `sherpa-mobile.sh:51-52` کتابخانه‌ی `libc++_shared.so` را از sysroot ‏NDK کپی می‌کند و Gradle آن را همراه بقیه‌ی `.so`های sherpa داخل APK می‌گذارد؛ در `NOTICE`، ‏`THIRD_PARTY_NOTICES.md` و `NOTICE.md` هیچ اشاره‌ای به libc++/LLVM نیست (جست‌وجو خروجی ندارد).
- **اثر:** یک جزء شخص ثالثِ توزیع‌شده بدون انتساب در مستندات است. لایسنس libc++ ‏(Apache-2.0 با استثنای LLVM) اجازه‌ی توزیع می‌دهد، ولی سند پروژه باید نامش را داشته باشد، مثل بقیه‌ی اجزا.
- **پیشنهاد:** یک خط در NOTICE.md و THIRD_PARTY_NOTICES برای ران‌تایم C++ ‏NDK اضافه شود.

#### D-L3 — جدول‌های خلاصه، sherpa-onnx را فقط Apache-2.0 نشان می‌دهند (متوسط، مستنداتی)
- **شاهد:** `NOTICE` و جدول `src/crates/capcraft-android/NOTICE.md` برای sherpa-onnx فقط «Apache-2.0» می‌نویسند؛ در حالی که `THIRD_PARTY_NOTICES.md` (بخش sherpa-onnx and Kokoro voices) درست توضیح می‌دهد که espeak-ng با GPL-3.0-or-later داخل همان کتابخانه‌هاست و بیلد توزیع‌شده باید GPL-3.0 را برای اثر ترکیبی رعایت کند و ترکیب با AGPL از مسیر بخش ۱۳ هر دو لایسنس مجاز است.
- **اثر:** چون THIRD_PARTY_NOTICES داخل اپ هم هست، اطلاعات کامل در دسترس است؛ ولی کسی که فقط جدول خلاصه را بخواند (مثلاً بازبین فروشگاه یا فورک‌کننده) تصویر ناقص می‌گیرد. همین الگو برای FFmpeg هم هست: NOTICE می‌گوید LGPL، و توضیح x264/GPL و لینک استاتیک فقط در سند کامل است — برای بیلد اندروید (بدون x264) LGPL درست است، ولی لینک استاتیک LGPL تعهد «امکان لینک مجدد/ارائه‌ی سورس و آبجکت‌ها» دارد که با AGPL و انتشار سورس این ریپو عملاً پوشش داده می‌شود و بهتر است صریح نوشته شود.
- **پیشنهاد:** در جدول‌های خلاصه کنار sherpa-onnx عبارت «Apache-2.0؛ همراه با espeak-ng ‏(GPL-3.0-or-later) و onnxruntime ‏(MIT) — نگاه کنید THIRD_PARTY_NOTICES» بیاید و برای FFmpeg استاتیک یک جمله‌ی صریح اضافه شود. (این ممیزی نظر حقوقی نیست؛ فقط ناسازگاری مستندات را گزارش می‌کند.)

#### D-L4 — بخش‌هایی از THIRD_PARTY_NOTICES به اجزای ناموجود در این ریپو ارجاع می‌دهند (پایین)
- **شاهد:** سند کامل بخش «Slint (used under GPL-3.0-only)» دارد و به `src/crates/concat`، ‏`src/patches/i-slint-renderer-skia` و `src/crates/concat/build.rs` ارجاع می‌دهد؛ هیچ‌کدام در این ریپو نیستند (اپ دسکتاپ Concat اینجا نیست). بخش «The model mirror» به `models/manifest.toml` و `.github/workflows/models.yml` ارجاع می‌دهد که آن‌ها هم در این ریپو نیستند. بخش ONNX Runtime و MSVC runtime هم سناریوهای دسکتاپ (لینوکس/ویندوز/مک اینتلی) را شرح می‌دهند که محصول این ریپو نیست.
- **اثر:** سند از Concat به ارث رسیده و برای موتور درست است، ولی خواننده‌ی این فورک نمی‌تواند تشخیص دهد کدام بخش‌ها به APK او مربوط‌اند؛ مثلاً ممکن است فکر کند Slint با GPL-3.0-only داخل اپ اندروید است (نیست، چون کریتش اینجا نیست) یا آینه‌ی مدل‌ها مال این ریپوست.
- **پیشنهاد:** بالای سند یک پاراگراف «دامنه در این ریپو» اضافه شود که بگوید بخش‌های Slint/MSVC/آینه‌ی مدل مربوط به Concat دسکتاپ‌اند و در APK اندروید نیستند؛ یا آن بخش‌ها به پیوست منتقل شوند. حذف کاملشان توصیه نمی‌شود، چون اگر روزی کریت دسکتاپ برگردد سابقه لازم است.

#### D-L5 — CHANGELOG همه‌ی تغییرهای فورک را پوشش نمی‌دهد (پایین)
- **شاهد:** `CHANGELOG.md` ‏(افزوده‌ی فورک، ۲۵ خط) برای ۲۸ دسامبر هشت مورد و برای ۲۷ دسامبر دو مورد (قابلیت‌های Forge) را فهرست می‌کند؛ ولی بیشتر تغییرهای ۲۷ و ۲۸ دسامبر — فارسی‌سازی، وزیرمتن، قالب‌ها، اکسپورت‌های تازه، پروکسی، قابلیت‌های ویرایش — در آن نیستند. سر فایل می‌گوید «Each change is dated, as the licence asks» و `AGENTS.md` هم افزودن خط تاریخ‌دار به CHANGELOG را قاعده کرده است.
- **اثر:** سند با قاعده‌ی خودش و با انتظار AGPL برای اعلام تغییرها (بخش 5a: اعلام برجسته‌ی تغییر و تاریخ) هم‌خوان نیست؛ تاریخچه‌ی گیت و یادداشت خودکار ریلیز این خلأ را تا حدی پر می‌کنند، ولی CHANGELOG به‌عنوان سند رسمی ناقص است.
- **پیشنهاد:** یا CHANGELOG به‌ازای هر PR خط بگیرد (همان قاعده‌ی AGENTS)، یا صریحاً «خلاصه‌ی برگزیده» نامیده شود و به تاریخچه‌ی گیت ارجاع دهد.

#### D-L6 — فهرست تک‌تک لایسنس وابستگی‌های Rust/Gradle در ریپو نیست (اطلاع‌رسانی)
- **شاهد:** برای ۴۹۵ پکیج Cargo و وابستگی‌های Gradle فایل NOTICE تولیدشده‌ای (مثل خروجی cargo-about یا افزونه‌ی لایسنس Gradle) در ریپو یا APK نیست؛ پوشش فعلی: سندهای دستی بالا + لایسنس‌های داخل خود پکیج‌ها. موارد غیرمعمول (UniFFI ‏MPL-2.0، ‏JNA، ‏gif/png) دستی ذکر شده‌اند.
- **اثر:** اگر وابستگی تازه‌ای با لایسنس ناسازگار وارد شود (مثلاً از مسیر Dependabot خودکار)، هیچ بررسی خودکاری آن را نمی‌گیرد.
- **پیشنهاد:** تولید خودکار فهرست لایسنس‌ها در CI و بررسی لایسنس‌های مجاز (allowlist)؛ دست‌کم برای آپدیت‌های Dependabot.

## موارد تأییدنشده
کارایی واقعی، برابری Preview/Export، کیفیت زیرنویس فارسی، کلون صدا، کتابخانه صدا، رفتار FGS در Android 15، سازگاری ABIهای دیگر و درستی حقوقی ترکیب لایسنس‌ها در این مرحله اثبات نشد.
