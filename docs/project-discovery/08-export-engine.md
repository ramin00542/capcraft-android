# ۰۸ — موتور خروجی

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.


## قابلیت مشاهده‌شده در کد
رزولوشن و FPS و بیت‌ریت قابل تنظیم؛ H.264، HEVC، AV1، ProRes 4444 شفاف، HDR ده‌بیتی، full-range، فشرده‌سازی و حجم هدف، GIF، عکس/کاور، سرویس پس‌زمینه و اعلان، progress و cancel، fallback کدک AV1→HEVC→H.264. VP9 شفاف در موتور هست ولی در UI عرضه نمی‌شود. خروجی فقط صدا، XML/EDL و پیش‌رندر حین تدوین نیست.

## مسیر و خطا
`ExportSheet.kt` تنظیم را می‌سازد؛ `capcraft-android/src/export.rs::export_request` آن را به `ExportRequest` تبدیل می‌کند؛ `concat-export::render` رندر و mux می‌کند؛ `ExportService.kt` foreground service است؛ `ExportScreen.kt` فایل کش را با `IS_PENDING` در MediaStore منتشر و طول کپی را بررسی می‌کند.

## ریسک‌ها
- خروجی اول در کش و بعد کپی دوم به MediaStore است؛ فضای تقریباً دو برابر و پیش‌بررسی کامل فضا نیست (C-07).
- مرگ فرایند/timeout سرویس resume ندارد و کار می‌تواند بی‌صدا از دست برود (C-08).
- retry برای هر خطا و حذف خروجی قبلی می‌تواند کار سالم را نابود کند (A-17).
- نام موقت قطعی و traversal در `export_path` باید بسته شود (A-03/A-16).
- برآورد حجم و زمان باقی‌مانده روی گوشی و فایل واقعی در این مرحله اندازه‌گیری نشد.

## H ـ موتور خروجی (Export engine)

| # | قابلیت | وضعیت | شاهد کد (مسیر/تابع) |
|---|---|---|---|
| H1 | تنظیم رزولوشن/فریم‌ریت/بیت‌ریت خروجی | Implemented but Not Verified | ui/editor/ExportSheet.kt؛ EditorViewModel export* fields |
| H2 | خروجی H.264 (MP4) | Implemented but Not Verified | ExportSheet.kt codec list؛ concat-media/encode.rs: VideoCodec::H264 |
| H3 | خروجی HEVC | Implemented but Not Verified | encode.rs: Hevc؛ ExportSheet «hevc» |
| H4 | خروجی AV1 | Implemented but Not Verified | encode.rs: Av1 (با fallback به HEVC در export.rs) |
| H5 | خروجی ProRes 4444 شفاف (.mov) | Implemented but Not Verified | encode.rs: ProRes4444؛ ExportSheet هشدار حجم/پخش گالری |
| H6 | خروجی VP9 شفاف (.webm) | Partially Implemented | موتور دارد (encode.rs: Vp9Alpha) اما ExportSheet فقط ۴ کدک عرضه می‌کند؛ از UI قابل انتخاب نیست |
| H7 | خروجی HDR ده‌بیتی BT.2020 | Implemented but Not Verified | ExportSheet: exportHdr؛ capcraft-android/export.rs: ten_bit/hdr |
| H8 | محدوده رنگ کامل (Full range) | Implemented but Not Verified | ExportSheet: exportFullRange؛ export.rs: color_range |
| H9 | فشرده‌سازی حرفه‌ای/حجم هدف (MB) | Implemented but Not Verified | ExportSheet: exportCompression (target…) + برآورد حجم و چک فضای آزاد |
| H10 | خروجی GIF | Implemented but Not Verified | ExportSheet: GIF_SIZES/GIF_RATES؛ gif.rs |
| H11 | خروجی عکس/کاور | Implemented but Not Verified | ExportSheet تب Photo؛ EditorViewModel.exportPhoto/photoTab |
| H12 | خروجی پس‌زمینه با سرویس و اعلان | Implemented but Not Verified | engine/ExportService.kt؛ ui/export/ExportScreen.kt |
| H13 | پیشرفت و لغو خروجی | Implemented but Not Verified | export.rs: job.cancelled()؛ ExportScreen.kt |
| H14 | Fallback خودکار کدک هنگام خطا | Implemented but Not Verified | export.rs: fallback_of() (AV1→HEVC→H.264) + تست واحد همان فایل |
| H15 | خروجی فقط صدا (MP3/WAV) | Not Implemented | در ExportSheet/ExportScreen/export.rs مسیر audio-only نیست |
| H16 | خروجی XML/EDL برای برنامه‌های دیگر | Not Implemented | جست‌وجوی edl/fcpxml/xml-export بی‌نتیجه؛ شکاف زمینه |
| H17 | پیش‌رندر خروجی حین تدوین | Not Implemented | مسیر کد ندارد؛ شکاف شناخته‌شده زمینه |
