# ۰۳ — معماری موتور Rust

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.


## مسئولیت کریت‌ها
| کریت | مسئولیت | وابستگی کلیدی |
|---|---|---|
| concat-core | زمان Rational، فریم، ماسک، retime/animate | std-only |
| concat-project | سند، command، placement، undo | core/serde |
| concat-media | تنها مرز اصلی FFmpeg، decode/encode/pool/proxy | ffmpeg-the-third |
| concat-render | FramePlan و wgpu compositor | core/wgpu |
| concat-export | flatten، preview sources، render/mux | media/render/project/effects/vision |
| concat-effects | کاتالوگ manifest+WGSL | naga |
| concat-text | shaping/raster و فونت | rustybuzz/tiny-skia |
| concat-vision | mask/cutout/stabilize/ONNX | ort |
| concat-host | session/playback/export/jobs/projects/models | بیشتر کریت‌ها |
| concat-speech | Whisper/sherpa/TTS | host/media |
| capcraft-android | UniFFI/JNI و عملیات موبایل | host/speech |

## حافظه، نخ و خطا
- زمان سه نمایش دارد: میکروثانیه `i64` در پل، `f64` ثانیه در سند و `Rational` در رندر.
- Singletonهای Context/Monitor/Exporter/ReaderPool/Prefetcher/playback برای تک‌پروژه مناسب‌اند، اما چند session هم‌زمان منابع مشترک را شریک می‌شوند.
- قفل session پس از poison بازیابی می‌شود؛ اگر panic وسط mutation باشد وضعیت نیمه‌اعمال‌شده ممکن است بماند.
- صف headless GPU نامحدود و FIFO است؛ latest-wins/cancellation روشن ندارد.
- خطاها عمدتاً `String` و `MobileError::Failed(String)` هستند؛ نوع خطا برای retry/ترجمه گم می‌شود.
- ۱۲۶ رخداد `unsafe` در جست‌وجوی متنی دیده شد؛ مهم‌ترین‌ها JNI، crash handler و `transmute` طول عمر headless‌اند. این عدد به‌تنهایی باگ نیست.

## ۵. وضعیت سراسری، threading و مالکیت منابع

### ۵.۱ Context و singletonها

در `src/crates/capcraft-android/src/lib.rs`، یک `static CONTEXT: OnceLock<Context>` وجود دارد. Context شامل مسیرها، `Titles`، `Monitor`، کانال prefetch با ظرفیت یک و نخ `capcraft-prefetch`، `Exporter` و `playback: Mutex<Option<Arc<Playback>>>` است.

`init` پوشه‌ها را می‌سازد، logging و panic catching را شروع می‌کند، hardware decode را روشن می‌کند، نخ `capcraft-readers` را هر پنج ثانیه برای بستن readerهای بیکار بیش از ده ثانیه اجرا می‌کند، lookهای واردشده را نصب می‌کند و Titles، Monitor، Exporter و نخ prefetch را می‌سازد.

singletonهای مهم دیگر:

- scheduler سراسری `Prefetcher` در `concat-host`
- `ReaderPool` مشترک
- نخ و کامپوزیتور headless GPU در `concat-export`
- player و listener سراسری playback
- preference سخت‌افزار decode در `concat-media`
- Monitor و Exporter مشترک در Context پل

این اشتراک برای یک ویرایشگر تک‌پروژه‌ای روی موبایل قابل فهم است، اما چند `MobileSession` هم‌زمان plan تک‌ورودی Monitor، pool، playback و export slot را شریک می‌شوند. آخرین sync صدا برنده است و clear کردن pool توسط یک session روی session دیگر اثر می‌گذارد.

### ۵.۲ نخ‌ها و قفل‌ها

| مسیر | نخ / dispatcher | قفل یا مالکیت | نکته |
|---|---|---|---|
| edit و save در Kotlin | `Threads.commands`: `Dispatchers.IO.limitedParallelism(1)` | `MobileSession.state: Mutex<State>` | قرارداد اجرایی است، نه enforcement در API؛ caller دیگر می‌تواند مستقیم از نخ دیگر صدا بزند. |
| preview در Kotlin | `Threads.preview`: `Dispatchers.Default.limitedParallelism(1)` | قفل session فقط برای ساخت/cache لیست flatten؛ سپس Monitor و headless GPU | ساخت فریم‌های playback و still روی همین dispatcher سری می‌شود، اما thumbnail/cover/export می‌توانند از مسیرهای دیگر وارد شوند. |
| thumbnailها | `Threads.thumbnails`: `Dispatchers.IO.limitedParallelism(2)` | ReaderPool و Prefetcher | با preview بر سر decoder و MediaCodec رقابت می‌کند. |
| prefetch پل | نخ `capcraft-prefetch` و کانال ظرفیت یک | درخواست‌های آماده‌سازی | ظرفیت کم جلوی انباشت را می‌گیرد، اما سیاست drop/coalesce باید برای caller روشن باشد. |
| scheduler host | روی Android دو worker | laneهای اولویت‌دار نامحدود | اولویت‌ها Playback، Filmstrip، Poster، Waveform، Artwork و Proxy هستند؛ aging دیده نشد. |
| headless GPU | یک نخ سراسری `concat-headless-gpu` با stack هشت مگابایت | یک `WgpuCompositor` و کانال mpsc نامحدود | درخواست‌ها FIFO اجرا می‌شوند و latest-wins یا cancellation در Rust دیده نشد. |
| export | نخ `capcraft-export` | slot تک‌export و کامپوزیتور جدا | export با preview بر سر GPU، decoder و حافظه رقابت می‌کند، هرچند کامپوزیتورش جداست. |
| playback | cpal stream و decode worker؛ روی Android یک decode worker | player سراسری و PCM mmap | clock از شمارندهٔ نمونهٔ دستگاه صدا می‌آید و UI آن را هموار می‌کند. |
| reader cleanup | نخ `capcraft-readers` هر پنج ثانیه | ReaderPool | readerهای بیکار بیش از ده ثانیه بسته می‌شوند. |

قفل session با بازیابی از poison گرفته می‌شود: `PoisonError::into_inner`. این انتخاب پروژه را پس از panic یک عملیات زنده نگه می‌دارد، اما اگر panic وسط mutation رخ داده باشد، وضعیت نیمه‌اعمال‌شده می‌تواند باقی بماند. در `ReaderPool` رفتار poison یکدست نیست: بعضی lockها با `.ok()` بی‌صدا cache را از کار می‌اندازند و poison شدن reader مشخص به `NoFrame` تبدیل می‌شود و همان reader دوباره claim می‌شود.

### ۵.۳ منابع native و حافظه

- روی Android بودجهٔ پیش‌فرض frame cache در ReaderPool حدود ۱۲۸MB و بر اساس RAM بین ۶۴ تا ۱۶۰MB است؛ حداکثر چهار reader گرم نگه داشته می‌شود.
- حداکثر reader برای هر key روی Android دو و در غیر آن سه است.
- بودجهٔ pool بافت‌های GPU روی Android ۴۸MB و برای CPU adapter برابر ۳۲MB است؛ اما stagingها، target/readback، presentable ring سه‌تایی، stageهای transition و pipelineهای کامپایل‌شده بیرون این بودجه‌اند.
- cacheهای shader، transition و refused در `concat-render/src/gpu.rs` سقف عددی روشن ندارند.
- PCM playback روی Android حداکثر ۱۶ mapping اضافی و بودجهٔ دیسک cache صدا ۵۱۲MB دارد.
- `trim_memory` در پل فقط `context.monitor.clear()` را صدا می‌زند؛ playback cache، titles، shader cacheهای export/headless و صف‌ها الزاماً آزاد نمی‌شوند.
- فونت‌ها در `frames.rs::font_faces` با نوشتن فایل `.part` و rename جایگزین می‌شوند تا mmap فایل قدیمی وسط کار truncate نشود؛ این نمونهٔ خوبی از توجه به ایمنی mmap است.
- در playback نیز PCM با mmap خوانده می‌شود و ایمنی آن بر فرض truncate نشدن فایل cache است؛ حذف فایل امن است، اما truncate بیرونی می‌تواند SIGBUS بدهد.

## فایل موقت
فونت با `.part` و rename جایگزین می‌شود که نمونه خوب ایمنی mmap است. در مقابل نام موقت export قطعی، cache مبتنی بر مسیر بدون نسخه فایل و retry کامل export برای هر خطا ریسک دارند؛ جزئیات در سند ۱۶، یافته‌های A-16 تا A-18.
