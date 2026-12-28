# ۰۶ — خط لوله ویدیو و صدا

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.


## مسیر ویدیو
`MediaPicker/Media.importUri` → کپی رسانه به پروژه → probe در `concat-media` → سند `concat-project` → flatten در `concat-export` → `FramePlan` در `concat-render` → decode با ReaderPool/MediaCodec/FFmpeg → افکت WGSL و متن/ماسک → wgpu composite → Preview RGBA/Bitmap یا encode/mux خروجی.

## مسیر صدا
رسانه/ضبط/موسیقی → peaks و PCM cache در host/media → میکس، volume/keyframe، ducking، loudness، denoise/isolate → playback با cpal/AAudio یا mux در export. زیرنویس از استخراج صدا، VAD و Whisper می‌آید؛ TTS از sherpa/Kokoro و مدل‌های دانلودی.

## نقاط حساس
- واردکردن رسانه سقف حجم و بررسی فضای آزاد ندارد و فایل نیمه‌کاره می‌ماند (C-06).
- انتخاب‌گر کل گالری را یک‌جا می‌خواند (C-05).
- Preview کپی RGBA و Bitmap دارد؛ zero-copy SurfaceTexture نیست (C-19).
- مدل‌ها SHA-256 دارند، اما سقف حجم دانلود و scheme کامل نیست (C-13).
- تجزیه‌گرهای native در فرایند اصلی‌اند؛ فایل خراب/مخرب سطح حمله بزرگی دارد (C-12).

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
