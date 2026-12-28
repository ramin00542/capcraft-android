# ۰۲ — معماری مخزن

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.


## ساختار سطح بالا
| مسیر | وظیفه | ورودی/خروجی | تست/ریسک |
|---|---|---|---|
| `.github/` | CI، Release، Dependabot | PR/tag → APK/artifact | CI تست اجرا نمی‌کند |
| `docs/` | مستندات و تصاویر | Markdown/PNG | بخشی از THIRD_PARTY ارجاع دسکتاپ دارد |
| `scripts/` | نگهبان نحوی Kotlin | فایل‌های `.kt` → خطا/OK | فقط دو بررسی regex |
| `src/Cargo.toml` | workspace Rust | ۱۱ کریت + bindgen | ارجاع بلااستفاده `concat-mcp` |
| `src/crates/` | موتور و پل Android | سند/رسانه → فریم/خروجی | ۱٬۰۳۲ تست Rust، بدون دروازه CI |
| `src/scripts/` | FFmpeg/sherpa/mobile env | دانلود/بیلد native | checksum ندارد |
| ریشه | LICENSE/NOTICE/CHANGELOG/README | سند انتشار | CHANGELOG ناقص است |

## توزیع فایل
۱٬۲۹۷ فایل tracked: `src` ‏۱٬۲۷۲، `docs` ‏۱۲، `.github` ‏۴ و بقیه ریشه/اسکریپت. پسوندهای مهم: TOML ‏۵۱۷ (بیشتر پکیج افکت)، WGSL ‏۲۰۱، SVG ‏۱۷۵، Rust ‏۱۵۶، Kotlin ‏۸۳، فونت TTF ‏۵۱.

## ۲. ساختار مخزن و ماژول‌ها

ریشه شامل `README.md`، `AGENTS.md`، `CHANGELOG.md`، `LICENSE`، `NOTICE`، `THIRD_PARTY_NOTICES.md`، `docs/`، `scripts/` و `src/` است. workspace Rust در `src/Cargo.toml` تعریف شده، نسخهٔ workspace برابر `0.2.8`، edition برابر `2024` و `rust-version = "1.93"` است. پروفایل release دارای `opt-level=3`، `lto="thin"` و `codegen-units=1` است؛ وابستگی‌های dev نیز با `opt-level=2` ساخته می‌شوند.

| ماژول | مسیر | نقش | وابستگی‌های کلیدی / نکتهٔ معماری |
|---|---|---|---|
| `concat-core` | `src/crates/concat-core` | زمان دقیق `Rational`، فریم، ماسک، retime، animate، timeline primitives | بدون وابستگی خارجی و عمداً std-only؛ قرارداد اعلامی آن پرهیز از f64 برای زمان است. |
| `concat-project` | `src/crates/concat-project` | مدل سند، commandها، placement، speed، SRT، undo/redo | وابسته به core و serde؛ زمان سند f64 ثانیه و IDها String هستند. |
| `concat-media` | `src/crates/concat-media` | تنها مرز اصلی FFmpeg؛ decode/encode، probe، pool، prefetch، hardware، peaks، scrub/proxy | `ffmpeg-the-third` نسخهٔ ۶؛ روی Android کتابخانه‌های `z`، `m`، `atomic`، `android`، `mediandk` و `camera2ndk` لینک می‌شوند. |
| `concat-render` | `src/crates/concat-render` | `FramePlan` و کامپوزیتور wgpu | feature به نام `gpu` خالی است و کامپوزیتور همیشه ساخته می‌شود؛ CPU reference فقط در تست‌هاست. |
| `concat-export` | `src/crates/concat-export` | flatten، حل transition، preview sources، render loop، ترکیب صدا و mux | به core/media/render/project/effects/vision وابسته است؛ فایل اصلی آن بیش از ۴۷۰۰ خط است. |
| `concat-effects` | `src/crates/concat-effects` | کاتالوگ effect/filter/transition/generator از `effect.toml` و WGSL | از naga برای اعتبارسنجی WGSL استفاده می‌کند؛ هر پکیج در `packages/<id>/` قرار دارد. |
| `concat-text` | `src/crates/concat-text` | شکل‌دهی و رستر متن، فونت‌های داخلی و Vazirmatn | fontdb، rustybuzz، ttf-parser، memmap2، unicode-bidi/linebreak/script و tiny-skia. |
| `concat-vision` | `src/crates/concat-vision` | mask، cutout، enhance، stabilize و inference | ONNX Runtime پشت feature `infer` است؛ روی Android feature `nnapi` فعال می‌شود. |
| `concat-host` | `src/crates/concat-host` | لایهٔ میانی frontend و موتور: session، preview، playback، export، jobs، projects، proxy، titles، models و crash/log | حدود ۳۲ فایل در `src/`؛ feature `gpu` مسیر texture پنجره‌ای را فعال می‌کند، اما Android آن را فعال نمی‌کند. |
| `concat-speech` | `src/crates/concat-speech` | رونویسی و گفتار با Whisper/Sherpa و قابلیت‌های اختیاری Chatterbox | به host و media وابسته است؛ روی Android/iOS/Windows از sherpa-onnx shared استفاده می‌شود. |
| `capcraft-android` | `src/crates/capcraft-android` | پل UniFFI و JNI، session موبایل، export/playback/frames/library و عملیات قابلیت‌ها | `crate-type = ["cdylib", "lib"]` و `uniffi = "=0.32.2"`؛ ۳۶ فایل Rust در `src/` دیده شد. |
| `capcraft-android-bindgen` | `src/crates/capcraft-android/bindgen` | تولید بایندینگ Kotlin از کتابخانهٔ ساخته‌شده | عضو workspace است و در Gradle با task `UniffiBindgen` اجرا می‌شود. |
| اپ Android | `src/crates/capcraft-android/android/app` | UI Compose، ViewModel، Media import، ExportService و i18n | فقط یک ماژول Gradle به نام `app` وجود دارد؛ پوشهٔ تست Android/Kotlin در فهرست `app/src` مشاهده نشد. |

در `src/Cargo.toml` وابستگی workspace به نام `concat-mcp` و توضیحاتی دربارهٔ آن هست، اما در فهرست `src/crates/` پوشه‌ای با این نام دیده نشد. این احتمالاً ارجاع قدیمی است؛ چون workspace dependency استفاده‌نشده الزاماً build را خراب نمی‌کند، در یافته‌ها با severity پایین آمده است.

## کد تکراری و پیچیدگی
- `concat-export/src/lib.rs` بیش از ۴٬۷۰۰ خط و `EditorViewModel.kt` بیش از ۱٬۵۰۰ خط است؛ هر دو نقطه تغییر پرریسک‌اند.
- JSON رشته‌ای در command/style و خطای `String` قرارداد تایپ‌دار را ضعیف می‌کند.
- ۲۵۰ پکیج افکت داده‌محورند؛ این تکرار داده است، نه الزاماً کد تکراری، اما اعتبارسنجی فیکسچرها در CI اجرا نمی‌شود.
