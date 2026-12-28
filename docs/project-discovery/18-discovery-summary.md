# ۱۸ — خلاصه Discovery

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.


## گزارش پایانی
| مورد | نتیجه |
|---|---:|
| فایل tracked بررسی‌شده در شمارش و ساختار | ۱٬۲۹۷ |
| ماژول شناسایی‌شده | ۱۳ |
| قابلیت فهرست‌شده | ۱۲۹ |
| Implemented & Verified | ۲ |
| Implemented but Not Verified | ۱۰۹ |
| Partially Implemented | ۷ |
| Not Implemented | ۱۱ |
| Unknown | ۰ |
| یافته‌ها | ۷۹: Critical ۰، High ۱۱، Medium ۴۴، Low ۲۲، Informational ۲ |
| تست Rust موجود در سورس | ۱٬۰۳۲ در ۱۱۳ فایل |
| تست Kotlin/Android | ۰ |

## تست اجراشده
- نگهبان Kotlin: OK روی ۸۳ فایل.
- چهار بسته زبان: JSON معتبر و هرکدام ۴۶۹ کلید.
- شمارش فایل، ماژول، تست و مقایسه Git: انجام شد.

## تست اجراشده‌نشده و علت
- cargo test/check و clippy/fmt: cargo در محیط نبود.
- Gradle/APK: java و Android SDK/NDK در محیط نبود.
- نصب و تست گوشی/emulator و profiler: دستگاه و شتاب سخت‌افزاری در دسترس نبود.
- CI زنده و artifact منتشرشده: در دامنه خواندن مخزن نبود و نتیجه HEAD فعلی داخل مخزن ثبت نشده است.

## بخش‌های فاقد دسترسی
تنظیمات سمت GitHub، secretها، branch protection، محتوای artifactها، رفتار واقعی دستگاه‌های مختلف و نظر حقوقی لایسنس.

## تفاوت مهم فورک و upstream
فورک ۱۳۳ کامیت جلو و ۰ کامیت عقب است؛ upstream جد مستقیم است. تفاوت ۱۴۰ فایل، ‎+22,773/‎-4,096 خط، ۴۳ فایل تازه و ۹۷ فایل تغییرکرده است. فارسی‌سازی/RTL، وزیرمتن، CI، قابلیت‌های export و ویرایش و ساختار ماژولار UI باید حفظ شوند.

## پنج ریسک اصلی
شکاف تأیید و CI بدون تست؛ از دست رفتن کار در import/export/save؛ حافظه و صف Preview؛ امنیت ورودی و زنجیره تأمین؛ تعارض sync آینده upstream.

## اولویت PARTهای بعدی
1. دروازه تست: cargo test کریت‌های سبک، clippy/fmt و تست Kotlin حداقلی در CI؛ محدودکردن automerge تا آن زمان.
2. تست گوشی دسته‌ای همین HEAD برای A تا H و ثبت عدد لگ/export/حافظه.
3. بستن Highها: سقف import، export resume/فضا، traversal، صف GPU، cache key و rollback.
4. checksum دانلودهای native، pin اکشن‌ها و `--locked`.
5. تعیین تکلیف ABI و اصلاح مستندات لایسنس/CHANGELOG.
6. فقط بعد از پایداری: Partialها و قابلیت‌های Not Implemented بر اساس نیاز واقعی.

## توقف مرحله
این مرحله فقط Discovery و مستندسازی بود؛ هیچ کد اجرایی، API، وابستگی یا workflow تغییر نکرد. کار در همین نقطه متوقف می‌شود و ادامه اصلاحی نیازمند تأیید جداگانه است.
