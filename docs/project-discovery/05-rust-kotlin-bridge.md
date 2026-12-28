# ۰۵ — پل Rust و Kotlin

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.

## ۱. نمای کلی

CapCraft یک ویرایشگر ویدیوی Android با هستهٔ Rust است. مدل سند و فرمان‌های ویرایش در Rust نگه داشته می‌شوند، Kotlin رابط کاربری Compose و چرخهٔ حیات Android را اداره می‌کند و UniFFI مرز بین این دو است. مسیر تصویر عمداً برای preview و export تا حد زیادی مشترک است: timeline به `ExportClip` تخت می‌شود، برای هر لحظه `FramePlan` ساخته می‌شود، فریم‌ها از `ReaderPool` خوانده می‌شوند و کامپوزیتور wgpu لایه‌ها را ترکیب می‌کند.

نکتهٔ مرکزی معماری Android این است که preview مستقیماً روی Surface یا texture پنجره‌ای رسم نمی‌شود. فریم روی GPU ترکیب، به حافظهٔ CPU readback، به‌صورت `Picture { width, height, rgba: Vec<u8> }` از UniFFI عبور و در Kotlin داخل `Bitmap` کپی می‌شود. این انتخاب مرز را ساده و قابل‌حمل می‌کند، اما هزینهٔ کپی و صف‌بندی آن در روانی preview و مصرف حافظه اثر مستقیم دارد.

```mermaid
flowchart TD
    UI["Kotlin / Jetpack Compose<br/>MainActivity, EditorScreen, EditorViewModel"]
    Threads["Threads<br/>commands=1, preview=1, thumbnails=2"]
    Bridge["capcraft-android<br/>UniFFI objects/records + JNI context"]
    Session["MobileSession<br/>Mutex&lt;State&gt;, revision, flat cache"]
    Host["concat-host<br/>Session, Monitor, Exporter, playback, jobs"]
    Project["concat-project<br/>document model, commands, undo"]
    Export["concat-export<br/>flatten, resolve, preview sources, render loop"]
    Render["concat-render<br/>FramePlan + wgpu compositor"]
    Media["concat-media<br/>FFmpeg decode/encode, ReaderPool, Prefetcher"]
    Effects["concat-effects<br/>manifest + WGSL catalogue"]
    Text["concat-text<br/>font shaping/raster"]
    Vision["concat-vision<br/>mask/cutout/stabilize/ONNX"]
    Speech["concat-speech<br/>Whisper/Sherpa/TTS"]
    Core["concat-core<br/>Rational time, frame, timeline primitives"]
    Android["Android<br/>Bitmap, MediaCodec, cpal/AAudio, foreground service"]

    UI --> Threads --> Bridge
    Bridge --> Session
    Session --> Host
    Session --> Project
    Host --> Project
    Host --> Export
    Host --> Media
    Host --> Text
    Host --> Vision
    Export --> Project
    Export --> Effects
    Export --> Render
    Export --> Media
    Render --> Core
    Media --> Core
    Project --> Core
    Effects --> Project
    Vision --> Project
    Speech --> Host
    Speech --> Media
    Bridge --> Speech
    Media --> Android
    Host --> Android
    Bridge --> Android
```

جهت وابستگی `concat-speech -> concat-host` مهم است: speech افزونه‌ای جدا از host نیست و برای کارش به لایهٔ میانی host تکیه دارد؛ در نتیجه مرز قابلیت‌های گفتار با session/jobs/media درهم‌تنیده‌تر از یک ماژول مستقل است.

## ۴. پل UniFFI و قرارداد داده

نام پکیج Kotlin در `uniffi.toml` برابر `io.github.artcraftandroid.capcraft.core` و نام cdylib برابر `capcraft_android` است. `MobileSession` یک UniFFI Object و `TimelineView`، `Picture`، `PackageInfo` و رکوردهای مشابه UniFFI Record هستند.

قراردادهای مهم مرز:

- زمان از Kotlin به Rust به‌صورت میکروثانیهٔ صحیح `i64` عبور می‌کند.
- داخل سند پروژه زمان f64 ثانیه است و تبدیل در مرز انجام می‌شود.
- `concat-core` زمان `Rational` را قرارداد دقیق می‌داند؛ پس سه نمایش زمانی وجود دارد: میکروثانیهٔ پل، f64 سند و Rational موتور رندر.
- `Picture` شامل `width`، `height` و `rgba: Vec<u8>` است؛ هر فریم preview یک آرایهٔ بایت کامل از پل عبور می‌کند.
- هر edit معمولاً کل `TimelineView` را برمی‌گرداند؛ این کار هماهنگی UI را ساده می‌کند، اما برای timeline بزرگ هزینهٔ ساخت و عبور کل view در هر gesture وجود دارد.
- بخشی از API typed نیست: `MobileSession.apply(command: String, gesture: Option<String>)` و `apply_batch(commands: String)` commandها را JSON می‌گیرند. style متن و شکل نیز JSON string هستند و kindها و stageهای export در چند نقطه String هستند.
- خطای پل `MobileError` فقط سه حالت دارد: `Failed(String)`، `NotStarted` و `Busy(String)`. در host و export نیز `Result<_, String>` زیاد دیده می‌شود.

نتیجه این است که تغییر schema command در Rust الزاماً خطای compile در Kotlin نمی‌سازد و Kotlin نمی‌تواند خطای قابل retry، دیسک پر، فایل گمشده، device lost و ورودی نامعتبر را به‌صورت مطمئن از هم تشخیص دهد. پیام‌های رشته‌ای ممکن است مسیر فایل داشته باشند و برای ترجمه یا تصمیم خودکار مناسب نیستند.

## قرارداد عملی
| جهت | داده | نکته |
|---|---|---|
| Kotlin → Rust | مسیر پروژه/رسانه، command JSON، زمان میکروثانیه، تنظیم export | بخشی typed نیست |
| Rust → Kotlin | `TimelineView` کامل، `Picture` RGBA، progress callback، `MobileError` | هر edit و هر فریم هزینه عبور دارد |
| خطا | `Failed(String)` / `NotStarted` / `Busy(String)` | retry و علت دقیق مشخص نیست |
| نخ | commands=1، preview=1، thumbnails=2 | قرارداد caller است، enforcement کامل API نیست |
| منابع native | UniFFI Object و JNA؛ global Context تا پایان process | آزادسازی session باید با destroy صریح باشد |

## ریسک Freeze
UI مستقیم منتظر عملیات سنگین نمی‌ماند، چون dispatcher جدا هست؛ اما صف فرمان تک‌نخی، قفل session هنگام IO و صف GPU نامحدود می‌توانند پاسخ ویرایش/preview را دیر کنند. این Freeze کامل UI نیست، ولی حس هنگ‌کردن می‌سازد.
