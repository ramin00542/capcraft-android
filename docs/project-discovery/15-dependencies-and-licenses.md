# ۱۵ — وابستگی‌ها و لایسنس‌ها

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.

## ۷) لایسنس‌ها و دارایی‌های شخص ثالث

### ۷٫۱) موجودی (شاهد)

| جزء | لایسنس | کجا مستند شده | داخل APK/باینری؟ |
|---|---|---|---|
| خود CapCraft و موتور Concat | AGPL-3.0-or-later | `LICENSE` (متن کامل AGPLv3)، `NOTICE`، `src/Cargo.toml:9`، README، صفحه‌ی About | بله؛ LICENSE و NOTICE کریت و THIRD_PARTY داخل assets کپی و در اپ قابل خواندن‌اند |
| FFmpeg ‏8.1 (اندروید) | LGPL-2.1-or-later (بدون x264/GPL؛ استاتیک لینک می‌شود) | `THIRD_PARTY_NOTICES.md` بخش FFmpeg، `NOTICE` | بله، استاتیک داخل `libcapcraft_android.so` |
| whisper.cpp + ggml | MIT | THIRD_PARTY_NOTICES | بله، کامپایل‌شده داخل کتابخانه |
| مدل Silero VAD ‏v6.2.0 | MIT | THIRD_PARTY_NOTICES | بله، `concat-speech/assets/ggml-silero-v6.2.0.bin` ‏(۸۸۵KB) با `include_bytes!` |
| sherpa-onnx ‏1.13.7 | Apache-2.0؛ همراهش onnxruntime ‏(MIT)، piper-phonemize ‏(MIT)، espeak-ng ‏(**GPL-3.0-or-later**) | THIRD_PARTY_NOTICES بخش sherpa (کامل)؛ جدول‌های خلاصه فقط Apache-2.0 (یافته‌ی D-L3) | بله، `.so`های آماده + `libc++_shared.so` از NDK |
| ONNX Runtime (از طریق ort) | MIT (کریت ort: ‏MIT OR Apache-2.0) | THIRD_PARTY_NOTICES بخش ONNX Runtime | بله، لینک/همراه باینری |
| UniFFI ‏0.32.2 | MPL-2.0 | `NOTICE`، `capcraft-android/NOTICE.md`، کامنت Cargo.toml | بله (کریت)؛ بایندینگ تولیدی کامیت نمی‌شود |
| JNA ‏5.19.1 | Apache-2.0 (از دوگانه‌ی Apache/LGPL انتخاب شده) | `NOTICE`، NOTICE.md، کامنت libs.versions.toml | بله (AAR) |
| AndroidX/Compose/Material3/coroutines/Kotlin | Apache-2.0 | `NOTICE`، NOTICE.md | بله |
| آیکون‌های Lucide ‏(۱۶۸ SVG) | ISC | `assets/icons/LICENSE-lucide.txt` + NOTICE.md؛ لایسنس داخل APK کپی و در اپ فهرست شده | بله، به‌صورت مسیر Compose تولیدی |
| Material Symbols ‏(۷ SVG) + گلیف دوربین آیکون لانچر | Apache-2.0 | `assets/icons-material/LICENSE-material-symbols.txt` + NOTICE.md؛ داخل APK و فهرست اپ | بله |
| فونت‌های عنوان: ۵۴ فایل فونت، ۳۸ فایل لایسنس کنارشان | عمدتاً SIL OFL 1.1؛ Permanent Marker و Kosugi Maru ‏Apache-2.0؛ Notoها زیرمجموعه (subset) با ذکر روش و منبع | `concat-text/fonts/LICENSE-*.txt` برای هر خانواده + فهرست کامل در THIRD_PARTY_NOTICES | بله، با `include_bytes!` داخل باینری (پوشه حدود ۱۶MB؛ بزرگ‌ترین فایل KosugiMaru ‏۳٫۵MB) |
| وزیرمتن v33.003 (افزوده‌ی فورک) | SIL OFL 1.1 | THIRD_PARTY_NOTICES (خط تازه‌ی فورک)، دو نسخه‌ی `LICENSE-Vazirmatn.txt`، کامنت `Theme.kt` و `concat-text/src/lib.rs` | بله، سه نسخه‌ی base64 (متغیر UI + ‏Regular/Bold عنوان)؛ لایسنس داخل APK کپی می‌شود ولی در فهرست اپ نیست (D-L1) |
| مدل selfie-segmentation ‏(MediaPipe) | Apache-2.0 (مدل و تبدیل ONNX) | `concat-vision/models/NOTICE.md` + THIRD_PARTY_NOTICES | بله، `selfie-segmentation.onnx` ‏(۴۶۲KB) با `include_bytes!` |
| عکس کارت‌های افکت (`card-still.jpg`) | Unsplash License (عکاس: Sou Jest) | THIRD_PARTY_NOTICES بخش پایانی | بله، داخل `concat-host/assets/` |
| ۲۵۰ پکیج افکت (`effect.toml`/`effect.wgsl`) | زیر AGPL پروژه (نمونه‌ها صریحاً «Written for CapCraft for Android (AGPL-3.0-or-later)» دارند؛ فیلد لایسنس جداگانه در مانیفست‌ها نیست) | خود فایل‌ها | بله |
| مدل‌های دانلودی زمان اجرا (Whisper، Kokoro، Pocket TTS، Chatterbox، RVM، IS-Net، SlimSAM، Real-ESRGAN، GTCRN و…) | به‌ترتیب MIT، Apache-2.0، CC-BY-4.0، MIT، GPL-3.0، Apache-2.0، Apache-2.0، BSD-3-Clause، MIT | THIRD_PARTY_NOTICES بخش‌های مدل‌ها و آینه؛ NOTICE.md برای GTCRN | نه؛ فقط با درخواست کاربر دانلود می‌شوند |
| اسکرین‌شات‌های `docs/images/` و آیکون ۵۱۲ | دارایی خود پروژه (آیکون: بازطراحی از گلیف Material، Apache-2.0) | `NOTICE` | نه (فقط ریپو/README) |
| وابستگی‌های Rust ‏(۴۹۵ پکیج لاک‌فایل) | عمدتاً MIT/Apache-2.0/BSD؛ موارد خاص در کامنت‌ها آمده (مثلاً gif/png ‏MIT OR Apache-2.0) | فهرست کامل تک‌تک در ریپو نیست؛ THIRD_PARTY_NOTICES برای Slint می‌گوید «predominantly MIT/Apache-2.0/BSD» و به `cargo tree` ارجاع می‌دهد | بله |

### ۷٫۲) یافته‌های لایسنس

#### D-L1 — لایسنس وزیرمتن داخل APK هست ولی در صفحه‌ی لایسنس اپ دیده نمی‌شود (پایین)
- **شاهد:** `app/build.gradle.kts` فایل `LICENSE-Vazirmatn.txt` را به `licences/` داخل assets کپی می‌کند، ولی فهرست ثابت `LicencesScreen` در `AboutScreens.kt:209-215` فقط پنج مورد دارد (NOTICE.md، ‏LICENSE.txt، ‏THIRD_PARTY_NOTICES.md، ‏Lucide، ‏Material Symbols) و وزیرمتن در آن نیست. متن THIRD_PARTY_NOTICES هم کاربر را به `licences/LICENSE-Vazirmatn.txt` در اپ ارجاع می‌دهد که از رابط کاربری قابل رسیدن نیست.
- **اثر:** تعهد OFL برای همراه‌بودن لایسنس با فونت عملاً با حضور فایل در APK و ذکر در THIRD_PARTY_NOTICES پوشش داده شده، ولی ناسازگاری داخلی سند و رابط است و کاربر نمی‌تواند آن را ببیند.
- **پیشنهاد:** یک ردیف به فهرست `LicencesScreen` اضافه شود.

#### D-L2 — `libc++_shared.so` بدون هیچ ذکری داخل APK می‌رود (پایین)
- **شاهد:** `sherpa-mobile.sh:51-52` کتابخانه‌ی `libc++_shared.so` را از sysroot ‏NDK کپی می‌کند و Gradle آن را همراه بقیه‌ی `.so`های sherpa داخل APK می‌گذارد؛ در `NOTICE`، ‏`THIRD_PARTY_NOTICES.md` و `NOTICE.md` هیچ اشاره‌ای به libc++/LLVM نیست (جست‌وجو خروجی ندارد).
- **اثر:** یک جزء شخص ثالثِ توزیع‌شده بدون انتساب در مستندات است. لایسنس libc++ ‏(Apache-2.0 با استثنای LLVM) اجازه‌ی توزیع می‌دهد، ولی سند پروژه باید نامش را داشته باشد، مثل بقیه‌ی اجزا.
- **پیشنهاد:** یک خط در NOTICE.md و THIRD_PARTY_NOTICES برای ران‌تایم C++ ‏NDK اضافه شود.

#### D-L3 — جدول‌های خلاصه، sherpa-onnx را فقط Apache-2.0 نشان می‌دهند (متوسط، مستنداتی)
- **شاهد:** `NOTICE` و جدول `src/crates/capcraft-android/NOTICE.md` برای sherpa-onnx فقط «Apache-2.0» می‌نویسند؛ در حالی که `THIRD_PARTY_NOTICES.md` (بخش sherpa-onnx and Kokoro voices) درست توضیح می‌دهد که espeak-ng با GPL-3.0-or-later داخل همان کتابخانه‌هاست و بیلد توزیع‌شده باید GPL-3.0 را برای اثر ترکیبی رعایت کند و ترکیب با AGPL از مسیر بخش ۱۳ هر دو لایسنس مجاز است.
- **اثر:** چون THIRD_PARTY_NOTICES داخل اپ هم هست، اطلاعات کامل در دسترس است؛ ولی کسی که فقط جدول خلاصه را بخواند (مثلاً بازبین فروشگاه یا فورک‌کننده) تصویر ناقص می‌گیرد. همین الگو برای FFmpeg هم هست: NOTICE می‌گوید LGPL، و توضیح x264/GPL و لینک استاتیک فقط در سند کامل است — برای بیلد اندروید (بدون x264) LGPL درست است، ولی لینک استاتیک LGPL تعهد «امکان لینک مجدد/ارائه‌ی سورس و آبجکت‌ها» دارد که با AGPL و انتشار سورس این ریپو عملاً پوشش داده می‌شود و بهتر است صریح نوشته شود.
- **پیشنهاد:** در جدول‌های خلاصه کنار sherpa-onnx عبارت «Apache-2.0؛ همراه با espeak-ng ‏(GPL-3.0-or-later) و onnxruntime ‏(MIT) — نگاه کنید THIRD_PARTY_NOTICES» بیاید و برای FFmpeg استاتیک یک جمله‌ی صریح اضافه شود. (این ممیزی نظر حقوقی نیست؛ فقط ناسازگاری مستندات را گزارش می‌کند.)

#### D-L4 — بخش‌هایی از THIRD_PARTY_NOTICES به اجزای ناموجود در این ریپو ارجاع می‌دهند (پایین)
- **شاهد:** سند کامل بخش «Slint (used under GPL-3.0-only)» دارد و به `src/crates/concat`، ‏`src/patches/i-slint-renderer-skia` و `src/crates/concat/build.rs` ارجاع می‌دهد؛ هیچ‌کدام در این ریپو نیستند (اپ دسکتاپ Concat اینجا نیست). بخش «The model mirror» به `models/manifest.toml` و `.github/workflows/models.yml` ارجاع می‌دهد که آن‌ها هم در این ریپو نیستند. بخش ONNX Runtime و MSVC runtime هم سناریوهای دسکتاپ (لینوکس/ویندوز/مک اینتلی) را شرح می‌دهند که محصول این ریپو نیست.
- **اثر:** سند از Concat به ارث رسیده و برای موتور درست است، ولی خواننده‌ی این فورک نمی‌تواند تشخیص دهد کدام بخش‌ها به APK او مربوط‌اند؛ مثلاً ممکن است فکر کند Slint با GPL-3.0-only داخل اپ اندروید است (نیست، چون کریتش اینجا نیست) یا آینه‌ی مدل‌ها مال این ریپوست.
- **پیشنهاد:** بالای سند یک پاراگراف «دامنه در این ریپو» اضافه شود که بگوید بخش‌های Slint/MSVC/آینه‌ی مدل مربوط به Concat دسکتاپ‌اند و در APK اندروید نیستند؛ یا آن بخش‌ها به پیوست منتقل شوند. حذف کاملشان توصیه نمی‌شود، چون اگر روزی کریت دسکتاپ برگردد سابقه لازم است.

#### D-L5 — CHANGELOG همه‌ی تغییرهای فورک را پوشش نمی‌دهد (پایین)
- **شاهد:** `CHANGELOG.md` ‏(افزوده‌ی فورک، ۲۵ خط) برای ۲۸ دسامبر هشت مورد و برای ۲۷ دسامبر دو مورد (قابلیت‌های Forge) را فهرست می‌کند؛ ولی بیشتر تغییرهای ۲۷ و ۲۸ دسامبر — فارسی‌سازی، وزیرمتن، قالب‌ها، اکسپورت‌های تازه، پروکسی، قابلیت‌های ویرایش — در آن نیستند. سر فایل می‌گوید «Each change is dated, as the licence asks» و `AGENTS.md` هم افزودن خط تاریخ‌دار به CHANGELOG را قاعده کرده است.
- **اثر:** سند با قاعده‌ی خودش و با انتظار AGPL برای اعلام تغییرها (بخش 5a: اعلام برجسته‌ی تغییر و تاریخ) هم‌خوان نیست؛ تاریخچه‌ی گیت و یادداشت خودکار ریلیز این خلأ را تا حدی پر می‌کنند، ولی CHANGELOG به‌عنوان سند رسمی ناقص است.
- **پیشنهاد:** یا CHANGELOG به‌ازای هر PR خط بگیرد (همان قاعده‌ی AGENTS)، یا صریحاً «خلاصه‌ی برگزیده» نامیده شود و به تاریخچه‌ی گیت ارجاع دهد.

#### D-L6 — فهرست تک‌تک لایسنس وابستگی‌های Rust/Gradle در ریپو نیست (اطلاع‌رسانی)
- **شاهد:** برای ۴۹۵ پکیج Cargo و وابستگی‌های Gradle فایل NOTICE تولیدشده‌ای (مثل خروجی cargo-about یا افزونه‌ی لایسنس Gradle) در ریپو یا APK نیست؛ پوشش فعلی: سندهای دستی بالا + لایسنس‌های داخل خود پکیج‌ها. موارد غیرمعمول (UniFFI ‏MPL-2.0، ‏JNA، ‏gif/png) دستی ذکر شده‌اند.
- **اثر:** اگر وابستگی تازه‌ای با لایسنس ناسازگار وارد شود (مثلاً از مسیر Dependabot خودکار)، هیچ بررسی خودکاری آن را نمی‌گیرد.
- **پیشنهاد:** تولید خودکار فهرست لایسنس‌ها در CI و بررسی لایسنس‌های مجاز (allowlist)؛ دست‌کم برای آپدیت‌های Dependabot.

## وابستگی‌های کلیدی
Rust workspace نسخه 0.2.8، UniFFI ‏=0.32.2، FFmpeg 8.1 LGPL در Android، sherpa-onnx 1.13.7، whisper-rs، ort ‏=2.0.0-rc.13، Kotlin 2.3.21، AGP 9.2.1، Compose BOM 2026.09.00، JNA 5.19.1. Cargo.lock ‏۴۹۵ پکیج دارد؛ فهرست تک‌تک لایسنس‌ها در مخزن تولید نمی‌شود.
