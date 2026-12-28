# ۱۰ — سازگاری Android

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.

## ۱) تصویر کلی سازگاری

| مورد | وضعیت مشاهده‌شده | شاهد |
|---|---|---|
| minSdk | ۲۹، یعنی Android 10 به بالا | `app/build.gradle.kts`: `minApi = 29` و `minSdk = minApi` |
| targetSdk / compileSdk | به‌ترتیب ۳۶ و ۳۷ | `app/build.gradle.kts`: بخش `android` |
| NDK | `29.0.14206865` | `app/build.gradle.kts`: `ndkVersion`؛ همان نسخه در `.github/workflows/ci.yml` و `release.yml` |
| ABI پیش‌فرض | فقط `arm64-v8a` | `android/gradle.properties`: `capcraft.abis=arm64-v8a` |
| Java/Kotlin/AGP | Java 17، Kotlin `2.3.21`، AGP `9.2.1`، Compose BOM `2026.09.00` | `app/build.gradle.kts` و `android/gradle/libs.versions.toml` |
| Rust | نسخهٔ قفل‌شدهٔ `1.93.1`، edition 2024 | `src/rust-toolchain.toml` و `src/Cargo.toml` |
| صفحهٔ ۱۶KB | برای کتابخانهٔ Rust و FFmpeg فلگ `-Wl,-z,max-page-size=16384` هست و `jniLibs.useLegacyPackaging=false` | `src/scripts/mobile-env.sh`، `src/scripts/ffmpeg-mobile.sh`، `app/build.gradle.kts` |
| جهت صفحه | فقط عمودی | `AndroidManifest.xml`: `android:screenOrientation="portrait"` |
| پشتیبان‌گیری | خاموش | `AndroidManifest.xml`: `android:allowBackup="false"` |
| سرویس پس‌زمینه | Foreground Service با نوع‌های `dataSync|mediaProcessing` | `AndroidManifest.xml` و `engine/ExportService.kt` |
| کوچک‌سازی ریلیز | R8 و shrink resources روشن؛ baseline profile برای بازتولیدپذیری خاموش | `app/build.gradle.kts` |

### نقاط قوت قابل اتکا

1. **دسترسی محدود به رسانه در Android 14+** درست دیده شده است: `READ_MEDIA_VISUAL_USER_SELECTED` در مانیفست هست و `MediaPicker.kt` توابع `permissions()`، `canRead()` و `limited()` را دارد؛ در صورت رد مجوز، Photo Picker سیستمی جایگزین می‌شود.
2. **انتشار در MediaStore** با `IS_PENDING` انجام می‌شود، موفقیت `update` بررسی می‌شود، فایل ناقص حذف می‌شود و طول کپی با فایل اصلی مقایسه می‌شود: `ui/export/ExportScreen.kt`، توابع `writeMediaStore()`، `publish()` و `publishGif()`.
3. **دانلود مدل‌ها** SHA-256 اجباری، ادامهٔ دانلود با Range، فایل `.part` و رد فایل بدون digest دارد: `concat-host/src/models.rs`، توابع `fetch()`، `attempt()` و `verify()`.
4. **TLS** به TLS 1.2/1.3 محدود است؛ مانیفست‌هایی که digest را تعیین می‌کنند فقط ریشه‌های همراه برنامه را می‌پذیرند (`Trust::Shipped`) و فایل‌های دارای digest معلوم می‌توانند ریشه‌های سیستم را هم بپذیرند (`Trust::System`): `concat-host/src/net.rs`.
5. **واردکردن بستهٔ پروژه** در برابر zip-slip، ورودی اضافی، تعداد ورودی و کمبود فضا تا حد زیادی محافظت شده و در خطا پوشهٔ نیمه‌کاره حذف می‌شود: `engine/ProjectBundle.kt`، تابع `unpack()`.
6. **حافظهٔ کم** تا حدی مدیریت می‌شود: `CapCraftApplication.onTrimMemory()` کش بندانگشتی‌ها و انتخاب‌گر رسانه را خالی و به موتور `trimMemory()` می‌فرستد.
7. **پروکسی پیش‌نمایش، کیفیت تطبیقی و کش محدود** وجود دارد: `concat-host/src/proxy.rs`، `ui/PreviewQuality.kt`، `ui/editor/Thumbs.kt`.

---

## ماتریس دستگاه
| گروه | وضعیت |
|---|---|
| arm64، Android 10+ | مسیر اصلی و تنها ABI بیلد فعلی |
| 32-bit / x86_64 / Chromebook | پشتیبانی اثبات نشده؛ sherpa فقط arm64 کپی می‌شود |
| گوشی ضعیف | پروکسی و کیفیت تطبیقی هست، اما largeHeap و کش‌ها ریسک OOM دارند |
| میان‌رده کاربر | Xiaomi 11 Lite 5G NE؛ رفع لگ شاهد دارد، بقیه قابلیت‌ها نه |
| پرچم‌دار | انتظار بهتر، اما اندازه‌گیری در این ممیزی نیست |
| تبلت/تاشو/افقی | portrait و configChanges گسترده، تجربه محدود |

## Permission و Storage
اینترنت، ضبط صدا، خواندن ویدیو/عکس/صدا، foreground service و notification در Manifest است. Photo Picker و دسترسی محدود Android 14 دیده شد. بااین‌حال مجوز رسانه گسترده‌تر از نیاز هر عملیات و import بدون سقف حجم است.
