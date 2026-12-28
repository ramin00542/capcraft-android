# ۰۷ — تایم‌لاین و پیش‌نمایش

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.

## ۶. مدل پروژه، command و undo

`concat-host::Session` مسیر پروژه، settings و `concat_project::Editor` را نگه می‌دارد. سند خراب یا ناقص رد می‌شود تا با پروژهٔ خالی جایگزین نشود؛ سند settings-only پروژهٔ تازه محسوب می‌شود و نسخهٔ سند جدیدتر از `DOCUMENT_VERSION` رد می‌شود. هنگام بازکردن، لینک افکت‌های بازنشسته و maskهای قدیمی upgrade و فیلدهای بازنشسته حذف می‌شوند.

`concat-project::Editor` undo را بر پایهٔ snapshot کامل Project نگه می‌دارد و Arcها snapshot را ارزان می‌کنند. عمق undo برابر ۲۰۰ است و gestureهای هم‌نام در یک undo step ادغام می‌شوند. view state مانند انتخاب timeline در history ثبت نمی‌شود. `Command::Batch` روی staged copy اجرا و فقط در موفقیت commit می‌شود؛ اما `IdMint` staged نیست و در batch ناموفق هم جلو می‌رود.

در پل Android، بیشتر عملیات ویرایش commandهای `concat-project` هستند و قرار است هر عملیات یک undo step باشد. بااین‌حال بعضی عملیات پل چندمرحله‌ای‌اند: درج track، درج clip، pack کردن main track، linkage follow و copy کردن look/notes جدا جدا اجرا می‌شوند و خطای بعضی مرحله‌ها با `let _ =` نادیده گرفته می‌شود. بنابراین قرارداد «هر عملیات یک گام اتمی» در همهٔ مسیرهای پل برقرار نیست.

ذخیره‌سازی در `concat-host/src/projects.rs` طراحی خوبی دارد: فایل موقت یکتا با `create_new` ساخته می‌شود، `sync_all` انجام می‌شود، backup آخرین سند parseشده نگه داشته می‌شود و rename اتمی است. برای ترتیب snapshotها نیز `Ticket` و `save_ordered` وجود دارد. اما `MobileSession::save` و `rename` در `session.rs` ابتدا زیر قفل `prepare_save` را صدا می‌زنند و بعد `concat_host::projects::save` را صدا می‌زنند؛ تابع `save` بلیت را همان لحظهٔ نوشتن می‌سازد، نه لحظهٔ گرفتن snapshot. پس زیرساخت ترتیب وجود دارد، ولی پل Android از آن به شکل درست استفاده نمی‌کند.

## ۷. مسیر preview/render

مسیر فعلی Android:

1. Kotlin از `MobileSession.frame(timeUs, width, height, motion)` فریم می‌خواهد.
2. Rust زیر قفل session، در صورت نیاز لیست `ExportClip` تخت‌شده را می‌سازد و با کلید revision و width/height سند cache می‌کند.
3. قفل آزاد می‌شود.
4. `FrameSpec` بر اساس motion ساخته می‌شود:
   - `Still`: فایل اصلی و prefetch دو فریم؛
   - `Playing`: proxy در صورت وجود و prefetch تا `concat_media::prefetch::AHEAD = 8`؛
   - `Scrubbing`: scrub copy یا proxy و بدون prefetch.
5. `Monitor::frame` در `concat-host/src/preview.rs`، `PreviewPlan` را بر اساس clips/size/rate/color/canvas cache می‌کند، `concat_export::preview_sources_of` را صدا می‌زند و سپس `PreviewSources::pixels()` را اجرا می‌کند.
6. `preview_sources_of` plan فریم را می‌سازد، هر لایه را از `ReaderPool` می‌خواند و backdrop، treatment و transition را آماده می‌کند. اگر بعضی لایه‌ها decode نشوند ولی دست‌کم یکی موفق باشد، فریم ناقص برگردانده می‌شود؛ فقط وقتی همهٔ لایه‌های برنامه‌ریزی‌شده شکست بخورند خطا داده می‌شود.
7. `pixels()` به `headless` در `concat-export/src/lib.rs` می‌رود.
8. نخ سراسری `concat-headless-gpu` با یک `WgpuCompositor` فریم را ترکیب و readback می‌کند.
9. فریم به `Vec<u8>` تبدیل، از UniFFI عبور و در Kotlin داخل Bitmap کپی می‌شود.

`capcraft-android` feature به نام `gpu` مربوط به `concat-host` را فعال نمی‌کند. بنابراین در Android، Monitor بدون GPU device پنجره‌ای ساخته می‌شود و مسیر texture مستقیم استفاده نمی‌شود. مسیر texture در host برای frontend پنجره‌ای دسکتاپ طراحی شده است.

در `concat-render/src/plan.rs`، `FramePlan` قرارداد بین مدل و اجراکننده است: لایه‌ها از پایین به بالا، زمان منبع، placement، opacity، blend، crop، flip، effect، mask و transition در plan توصیف می‌شوند و compositor نباید مدل سند را بشناسد. این مرز خوب است و باعث می‌شود preview و export هندسه و وزن‌دهی را یکسان محاسبه کنند.

در `concat-export/src/flatten.rs`، متن و شکل در flatten اصلی حذف می‌شوند و جداگانه raster و به‌صورت image clip برگردانده می‌شوند. کلیپی که media یا track آن ناپدید شده باشد بی‌صدا skip می‌شود؛ background نامعتبر نیز به «بدون background» تبدیل می‌شود. این تحمل خطا برای بازکردن پروژه‌های قدیمی مفید است، اما اگر بدون هشدار رخ دهد، خروجی با سند مورد انتظار کاربر فرق می‌کند.

مستندات بعضی بخش‌ها با پیاده‌سازی هم‌خوان نیستند: `concat-export` هنوز از CPU compositor به‌عنوان fallback حرف می‌زند، درحالی‌که `concat-render` می‌گوید GPU تنها اجراکننده است و CPU reference فقط در تست‌هاست. doc تابع `preview_frame` دربارهٔ fadeها نیز با پیاده‌سازی فعلی transition shapeها کاملاً هم‌خوان نیست.

## ۸. ReaderPool و Prefetcher

`ReaderPool` دو cache منبع و treated دارد که هر دو LRU بر اساس بایت هستند. proxy و scrub copy با نام خودشان cache می‌شوند. readerها قفل جدا دارند تا decode یک فایل، decode فایل دیگر را نگه ندارد. فریم‌های مسیر roll-forward نیز cache می‌شوند و برای VFR و فریم‌های نگه‌داشته‌شده منطق held/ahead وجود دارد. اگر seek از انتها رد شود، با گام‌های ۳۰، ۲۴۰ و از ابتدا دوباره تلاش می‌شود.

کلید cache و facts فقط path است و mtime، inode یا generation ندارد. `forget` فریم‌ها و facts را حذف می‌کند، اما readerهای گرم، proxy، scrub و stillهای حافظه را نه. `clear` reader، facts، cache، proxy و scrub را پاک می‌کند، اما memory stillها را نه. جایگزینی فایل در همان مسیر می‌تواند فریم یا facts قدیمی بدهد و reader باز ممکن است از inode قدیمی بخواند.

eviction در `FrameCache::insert` برای پیدا کردن کمترین tick کل HashMap را می‌پیماید. با هزاران فریم کوچک، insert و roll-forward می‌تواند O(n²) شود. همچنین یک Arc مشترک زیر چند کلید چند بار در بودجه شمرده می‌شود و cache را محافظه‌کارانه کوچک می‌کند.

`Prefetcher` روی Android دو worker دارد و اولویت‌های Playback، Filmstrip، Poster، Waveform، Artwork و Proxy را اعمال می‌کند. یک worker از کارهای background کنار گذاشته می‌شود و proxy فقط یکی هم‌زمان اجرا می‌شود. playback با cursor و generation کارهای قدیمی را کنار می‌گذارد و فریم‌های decodeشده جلوتر pin می‌شوند تا eviction آن‌ها را نگیرد. panic job با `catch_unwind` مهار و شمارنده‌ها با guard برگردانده می‌شوند.

بااین‌حال laneهای submit نامحدودند، اولویت سخت است و aging ندارد؛ کارهای Proxy یا Artwork می‌توانند زیر جریان مداوم Filmstrip/Poster گرسنه بمانند. برای jobهای طولانی cancellation عمومی نیست. `advance` cursor و generation را پیش از گرفتن قفل queue عوض می‌کند؛ دو advance هم‌زمان می‌توانند خارج از ترتیب صف را پاک یا پر کنند. اگر ساخت workerها شکست بخورد، شمار workers همچنان ادعایی است و drain می‌تواند منتظر بماند.

## دقت زمانی
سند `f64`، پل میکروثانیه و رندر Rational است. تبدیل‌ها باید در مرزها گرد شوند؛ تست رفت‌وبرگشت طولانی و split/trim مکرر برای اثبات عدم drift در این ممیزی اجرا نشد.

## اختلاف Preview و Export
| سناریو | اختلاف محتمل | وضعیت |
|---|---|---|
| کیفیت Auto/360/540/720 | Preview کم‌رزولوشن و پروکسی؛ Export اصل رسانه | عمدی، ولی جزئیات ریز دیده نمی‌شود |
| scrub سریع | فریم نصف‌اندازه و Motion.SCRUBBING؛ پس از سکون فریم دقیق | عمدی |
| خطای ساخت فریم | تصویر ثابت و صدا ادامه‌دار، بدون پیام/retry | یافته معماری |
| افکت سنگین | صف GPU FIFO و فریم عقب‌افتاده حذف می‌شود | تست گوشی لازم |
| رنگ/HDR | Preview مسیر نمایش گوشی؛ Export می‌تواند HDR/full-range باشد | برابری اثبات نشده |
