# ۱۲ — امنیت و حریم خصوصی

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.

## ۴) امنیت، حریم خصوصی و شبکه — جمع‌بندی

### خوب

- `allowBackup=false`، provider غیرexported، PendingIntent تغییرناپذیر در `ExportService` و نبود `usesCleartextTraffic=true` در مانیفست.
- دانلود مدل با SHA-256، resume و رد digest خالی؛ مانیفست صدا با `Trust::Shipped` و سقف خواندن ۴MB در `concat-host/src/sounds.rs`.
- فهرست صداهای دانلودی فقط ورودی CC0 با نام ساده و digest معتبر را می‌پذیرد: `Listed::is_offered()`.
- زیرنویس SRT/VTT برچسب‌ها را پاک می‌کند و cue نامعتبر را رد می‌کند: `capcraft-android/src/subtitles.rs`، توابع `parse()` و `clean()`؛ اما سقف تعداد cue/حجم متن در این لایه دیده نشد.

### نیازمند اصلاح

1. مسیر مطلق در پروژهٔ واردشده و نشت احتمالی هنگام export بسته (C-14).
2. نبود سقف حجم/فضا در import رسانه و دانلود (C-06 و C-13).
3. سطح حملهٔ FFmpeg/ONNX/Whisper در فرایند اصلی (C-12).
4. دامنهٔ پهن `FileProvider` و مجوزهای رسانه (C-10 و C-16).
5. checksum نداشتن آرشیوهای بومی زمان بیلد (C-18).

---

## نقاط قوت
`allowBackup=false`، FileProvider غیر exported، دانلود مدل با SHA-256 و `.part`، TLS محدود، محافظت zip-slip در باندل پروژه و انتشار MediaStore با IS_PENDING.

## ریسک‌های اصلی
واردکردن بدون سقف، intent اشتراکی بدون اعتبارسنجی پیش از کپی، اشاره پروژه واردشده به فایل بیرونی، گزارش کرش بدون پاک‌سازی، FileProvider گسترده، traversal در export_path و زنجیره تأمین native بدون checksum. جزئیات C-06، C-11 تا C-18 و A-03 در سند ۱۶ است.
