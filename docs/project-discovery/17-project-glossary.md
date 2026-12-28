# ۱۷ — واژه‌نامه پروژه

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.


| اصطلاح | معنی در این پروژه |
|---|---|
| Concat | موتور Rust زیرین CapCraft |
| CapCraft | اپ Android و نام محصول این فورک |
| UniFFI | تولید binding Kotlin از API Rust |
| JNA | فراخوانی کتابخانه native از Kotlin/Java |
| MobileSession | شیء UniFFI نگه‌دارنده session ویرایش |
| TimelineView | نمای کامل تایم‌لاین برگشتی به UI |
| FramePlan | برنامه ترکیب لایه‌ها برای یک لحظه |
| ReaderPool | pool decoderها و cache فریم |
| Prefetcher | زمان‌بند آماده‌سازی فریم/بندانگشتی/پروکسی |
| Proxy | نسخه سبک رسانه برای Preview روان |
| Flatten | تبدیل سند تایم‌لاین به کلیپ‌های قابل رندر |
| Monitor | مسیر ساخت فریم Preview در host |
| Exporter | slot و نخ اجرای خروجی |
| MediaCodec | codec سخت‌افزاری Android |
| sherpa-onnx | runtime گفتار/TTS و مدل‌های ONNX |
| Whisper | مدل رونویسی گفتار روی گوشی |
| VAD | تشخیص بخش‌های گفتار برای زمان‌بندی زیرنویس |
| WGSL | زبان shader افکت‌ها و کامپوزیتور wgpu |
| LUFS | واحد بلندی صدای ادراکی |
| Ducking | کم‌کردن موسیقی زیر گفتار |
| Relink | اتصال دوباره رسانه گمشده به فایل |
| Consolidate | یکپارچه‌سازی چند کلیپ انتخابی |
| FGS | Foreground Service اندروید |
| ABI | معماری باینری CPU؛ خروجی فعلی arm64-v8a |
| Upstream | مخزن اصلی bearcraft-studios |
| Fork | نسخه ramin00542 با ۱۳۳ کامیت جلوتر |
