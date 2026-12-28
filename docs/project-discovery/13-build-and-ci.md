# ۱۳ — بیلد و CI

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.

## ۱) موجودی تول‌چین و نسخه‌ها (شاهد)

| جزء | نسخه/مقدار | شاهد |
|---|---|---|
| Rust | کانال پین‌شده‌ی `1.93.1` + کامپوننت‌های rustfmt و clippy | `src/rust-toolchain.toml:6-7` |
| Edition / MSRV / resolver | ‏2024 / ‏`rust-version = "1.93"` / ‏resolver ‏3 | `src/Cargo.toml:2,7-8` |
| نسخه‌ی ورک‌اسپیس Cargo | `0.2.8` (با نسخه‌ی اپ یکی نیست؛ یافته‌ی D-B7) | `src/Cargo.toml:6` |
| پروفایل release | ‏opt-level ‏3، ‏LTO نازک (thin)، ‏codegen-units ‏1 | `src/Cargo.toml:58-60` |
| پروفایل dev | همه‌ی پکیج‌ها opt-level ‏2، incremental خاموش | `src/Cargo.toml:62-72` |
| Cargo.lock | کامیت‌شده، ۴٬۸۳۴ خط، ۴۹۵ پکیج | `src/Cargo.lock` |
| cargo-ndk | `4.1.2` با `--locked` (فقط در CI و README؛ محلی اجبار نمی‌شود) | `.github/workflows/ci.yml:64`، `release.yml:78`، `README.md:169` |
| Android NDK | `29.0.14206865` هم در ورک‌فلوها هم در Gradle | `ci.yml:26`، `release.yml:34`، `app/build.gradle.kts:264` |
| JDK در CI | Temurin ‏21 (پچ شناور)؛ README می‌گوید «JDK 17 or newer»؛ compileOptions جاوا ۱۷ | `ci.yml:47-50`، `README.md:171`، `app/build.gradle.kts:309-312` |
| Gradle | ‏9.5.1 با `distributionSha256Sum` | `gradle/wrapper/gradle-wrapper.properties:3-4` |
| AGP / Kotlin / Compose BOM | ‏9.2.1 / ‏2.3.21 / ‏2026.09.00 | `gradle/libs.versions.toml:2-4` |
| AndroidX و بقیه | core-ktx ‏1.17.0، lifecycle ‏2.9.4، activity-compose ‏1.11.0، coroutines ‏1.10.2، JNA ‏5.19.1، JUnit ‏4.13.2 | `gradle/libs.versions.toml:5-11` |
| SDK | compileSdk ‏37، targetSdk ‏36، minSdk ‏29 | `app/build.gradle.kts:263,268-269` |
| نسخه‌ی اپ | `capcraft.version=0.0.4-beta`، ‏`versionCode=401` (پیش از رقم ABI) | `gradle.properties:21-22` |
| UniFFI | دقیقاً `=0.32.2` در کریت اصلی و در bindgen؛ بایندینگ کاتلین در زمان بیلد از روی `.so` ساخته می‌شود (library mode) و کامیت نمی‌شود | `capcraft-android/Cargo.toml` (وابستگی uniffi)، `bindgen/Cargo.toml`، `app/build.gradle.kts:116-140`، `uniffi.toml` |
| FFmpeg | پیش‌فرض 8.1، از سورس، استاتیک+PIC، LGPL (بدون `--enable-gpl`/x264)، ‏MediaCodec+JNI، فقط zlib از کتابخانه‌های خارجی | `src/scripts/ffmpeg-mobile.sh:27,52-65,90` |
| بایندینگ FFmpeg | `ffmpeg-the-third` نسخه‌ی `6.0.0+ffmpeg-9.0` در لاک‌فایل، فیچرهای codec/filter/format/swresample/swscale، بدون device | `concat-media/Cargo.toml`، `src/Cargo.lock` |
| sherpa-onnx | کریت `1.13` (لاک: 1.13.7)؛ روی اندروید shared و کتابخانه‌های آماده‌ی k2-fsa دانلود می‌شوند؛ نسخه‌ی دانلود از Cargo.lock خوانده می‌شود | `concat-speech/Cargo.toml`، `capcraft-android/Cargo.toml`، `src/scripts/sherpa-mobile.sh:24` |
| whisper.cpp | از طریق `whisper-rs` ‏0.16 (لاک: whisper-rs-sys ‏0.15.0)، با cmake در زمان بیلد کامپایل می‌شود؛ `GGML_NATIVE=OFF` | `concat-speech/Cargo.toml`، `ci.yml:25` |
| ONNX Runtime | کریت `ort` دقیقاً `=2.0.0-rc.13` با فیچر `download-binaries`؛ روی اندروید NNAPI و API-27 | `src/Cargo.toml:48`، `concat-vision/Cargo.toml` |
| ABI خروجی | فقط `arm64-v8a` در CI/ریلیز؛ Gradle به‌صورت اسمی چند ABI را می‌پذیرد (یافته‌ی D-B5) | `ci.yml:100`، `gradle.properties` ‏(`capcraft.abis`) |

کریت‌های ورک‌اسپیس (`src/crates/`): ‏`capcraft-android` (+ ‏`bindgen`)، ‏`concat-core`، ‏`concat-effects`، ‏`concat-export`، ‏`concat-host`، ‏`concat-media`، ‏`concat-project`، ‏`concat-render`، ‏`concat-speech`، ‏`concat-text`، ‏`concat-vision`. نکته: در `src/Cargo.toml:18` وابستگی ورک‌اسپیسی `concat-mcp = { path = "crates/concat-mcp" }` تعریف شده ولی چنین کریتی در ریپو نیست و هیچ کریتی از آن استفاده نمی‌کند؛ تعریف بلااستفاده‌ی ورک‌اسپیس با مسیر ناموجود فعلاً بیلد را نمی‌شکند، ولی یادگار نسخه‌ی دسکتاپ Concat است و اگر روزی کسی `concat-mcp.workspace = true` بنویسد بیلد می‌شکند (شدت: پایین).

## ۲) جریان بیلد (شاهد)

1. `src/scripts/ffmpeg-mobile.sh aarch64-linux-android` — FFmpeg را دانلود و در `src/vendor/ffmpeg/<target>` به‌صورت آرشیو استاتیک می‌سازد (در CI با کش actions/cache و کلید «نسخه‌ی NDK + هش اسکریپت»).
2. `src/scripts/sherpa-mobile.sh aarch64-linux-android` — آرشیو آماده‌ی sherpa-onnx را از ریلیزهای گیت‌هاب k2-fsa می‌گیرد، ABIهای دیگر و کتابخانه‌های JNI/C++ را حذف می‌کند و `libc++_shared.so` را از NDK کنارشان می‌گذارد (`sherpa-mobile.sh:42-52`).
3. `eval "$(src/scripts/mobile-env.sh aarch64-linux-android)"` — متغیرهای `FFMPEG_DIR`، ‏`SHERPA_ONNX_LIB_DIR`، مسیرهای NDK، آرگومان sysroot برای bindgen و `RUSTFLAGS` شامل لینک‌فلگ صفحه‌ی ۱۶کیلوبایتی را ست می‌کند.
4. `./gradlew assembleRelease -Pcapcraft.abis=arm64-v8a` در `src/crates/capcraft-android/android` — تسک سفارشی `CargoNdkBuild` با `cargo ndk --platform 29 build --release -p capcraft-android --lib` کتابخانه‌ی `libcapcraft_android.so` را می‌سازد، بقیه‌ی `.so`ها را پاک می‌کند و کتابخانه‌های ران‌تایم sherpa را کپی می‌کند (`app/build.gradle.kts:69-113`)؛ بعد `UniffiBindgen` بایندینگ کاتلین را از همان `.so` تولید می‌کند؛ آیکون‌های Lucide و Material Symbols از SVG به کد Compose تبدیل می‌شوند؛ فایل‌های لایسنس داخل assets کپی می‌شوند؛ در نهایت R8 (minify + shrinkResources) و امضا (کلید ریلیز اگر باشد، وگرنه دیباگ؛ با `-Pcapcraft.unsigned=true` بدون امضا برای F-Droid).

نقاط قوت قابل ذکر: نسخه‌ی sherpa از لاک‌فایل خوانده می‌شود تا از کریت جدا نیفتد؛ UniFFI در هر دو سمت دقیق پین شده و دلیلش کامنت شده؛ فلگ صفحه‌ی ۱۶کیلوبایتی هم برای FFmpeg و هم برای کتابخانه‌ی Rust ست می‌شود؛ در `CargoNdkBuild` باگ شناخته‌شده‌ی «گم‌شدن RUSTFLAGS وقتی CARGO_ENCODED_RUSTFLAGS ست است» صریحاً دور زده شده (`app/build.gradle.kts:86-95`) و در bindgen فلگ‌های گوشی از لینکر هاست حذف می‌شوند (`app/build.gradle.kts:125-131`)؛ proguard برای JNA/UniFFI/NativeContext قاعده‌ی keep دارد (`app/proguard-rules.pro`).

## ۳) یافته‌های بیلد و CI

### D-B1 — CI هیچ تستی اجرا نمی‌کند (بالا)
- **شاهد:** در `.github/workflows/ci.yml` و `release.yml` هیچ‌کدام از `cargo test`، ‏clippy، ‏`cargo fmt --check`، تست یونیت کاتلین، lint اندروید یا تست ابزاری نیست (جست‌وجوی این کلیدواژه‌ها در `.github/` خروجی ندارد). CI دو جاب دارد: `kotlin-guard` (اسکریپت پایتون) و `apk` (فقط `assembleRelease`).
- **زمینه:** در سورس ۱٬۰۳۲ ‏`#[test]` در ۱۱۳ فایل Rust هست (concat-project ‏193، concat-host ‏168 شامل ۱۸ تست یکپارچه در `tests/export.rs` و `tests/stabilize.rs`، concat-media ‏157، concat-render ‏111، capcraft-android ‏91 و بقیه) و ۲۵۰ پکیج افکت هرکدام `fixtures.toml` دارند. سمت کاتلین: `testImplementation(libs.junit)` در `app/build.gradle.kts` هست ولی `app/src/` فقط `main` دارد؛ هیچ تست کاتلینی وجود ندارد.
- **اثر:** رگرسیون رفتاری (موتور، تایم‌لاین، اکسپورت، زیرنویس) با CI سبز هم می‌تواند وارد main شود؛ «CI پاس شد» فقط یعنی کامپایل شد. این با سابقه‌ی ریپو مهم‌تر می‌شود: کامنت سر `ci.yml` می‌گوید بیلدهای ۹ و ۱۱ و ۱۴ روی main شکسته بودند چون PR قبل از مرج بیلد نمی‌شد؛ حالا آن سوراخ بسته شده ولی سوراخ تست باز است.
- **پیشنهاد:** دست‌کم یک جاب `cargo test` برای کریت‌های سبک/بدون FFmpeg دسکتاپ (مثل concat-core، concat-project، concat-effects، concat-text) و `cargo clippy`/`fmt --check` (کامپوننت‌هایشان از قبل در تول‌چین نصب می‌شوند)؛ تست‌های سنگین‌تر (concat-host/tests) می‌توانند شبانه یا دستی باشند، ولی باید صریحاً معلوم باشد کدام تست کجا اجرا می‌شود.

### D-B2 — مرج خودکار Dependabot روی همان CI بدون تست تکیه دارد (متوسط)
- **شاهد:** `.github/dependabot.yml` هفته‌ای (شنبه) برای gradle و cargo و github-actions آپدیت باز می‌کند (گروه‌های minor/patch، سقف ۵ PR)؛ `.github/workflows/dependabot-automerge.yml` بعد از موفقیت CI، آپدیت‌های غیر-major را squash-merge می‌کند. تشخیص major با regex روی عنوان PR است و اگر عنوان با الگوی «Bump x from A to B» نخواند، `major=false` فرض می‌شود و مرج انجام می‌شود (برای PRهای گروهی عنوان همین‌طور است و عمداً مرج می‌شوند، چون گروه فقط minor/patch دارد).
- **اثر:** آپدیت minor یک وابستگی Rust/AndroidX فقط با «APK کامپایل شد» وارد main می‌شود؛ تغییر رفتاری minorها گرفته نمی‌شود. ریسک دوم: اگر قالب عنوان Dependabot عوض شود، یک major هم ممکن است «غیر-major» تشخیص داده شود. ریسک سوم: ورک‌فلو سطح بالا `contents: write` و `pull-requests: write` دارد و کامنت خودش می‌گوید branch rule روی main نیست؛ یعنی پوش مستقیم به main هم CI را دور می‌زند (CI بعد از پوش اجرا می‌شود، نه قبلش).
- **پیشنهاد:** بعد از D-B1 این ریسک خیلی کم می‌شود. تا آن وقت، یا automerge فقط برای github-actions و پچ‌ها بماند، یا تشخیص major به‌جای عنوان از متادیتای Dependabot خوانده شود و در حالت نامشخص مرج انجام نشود (fail-closed).

### D-B3 — دانلودهای بیلد بدون checksum/امضا (متوسط)
- **شاهد:** `ffmpeg-mobile.sh:39-40` تاربال `ffmpeg-8.1.tar.xz` را از ffmpeg.org با curl می‌گیرد و بدون بررسی SHA-256/امضای GPG باز می‌کند؛ `sherpa-mobile.sh:42-43` آرشیو آماده‌ی `.so`ها را از ریلیز گیت‌هاب می‌گیرد و بدون checksum داخل APK می‌گذارد. در کل اسکریپت‌ها و ورک‌فلوها هیچ `sha256`/`gpg` نیست (تنها checksum موجود، توزیع Gradle است). افزون بر این `ort` با فیچر `download-binaries` در زمان بیلد باینری ONNX Runtime دانلود می‌کند (`src/Cargo.toml:48`) و whisper-rs سورس whisper.cpp را با cmake می‌سازد؛ درستی آن‌ها به مکانیزم خود کریت‌ها واگذار شده و در این ریپو چیزی ثبت نشده است.
- **اثر:** زنجیره‌ی تأمین (supply chain) بیلد ریلیز به TLS و سلامت سرور/حساب k2-fsa وابسته است؛ یک تاربال دست‌کاری‌شده مستقیم وارد APK امضاشده می‌شود. برای FFmpeg که از سورس ساخته می‌شود، checksum رسمی منتشر می‌شود و افزودنش ارزان است.
- **پیشنهاد:** SHA-256 مورد انتظار FFmpeg و sherpa-onnx (به‌ازای نسخه) در اسکریپت‌ها پین و قبل از بازکردن بررسی شود؛ نسخه‌ها هم از env قابل override نباشند یا override با checksum هماهنگ شود (نگاه کنید D-B4).

### D-B4 — کلید کش FFmpeg همه‌ی ورودی‌ها را پوشش نمی‌دهد (پایین)
- **شاهد:** کلید کش در `ci.yml:75` و `release.yml:89` فقط نسخه‌ی NDK و هش `ffmpeg-mobile.sh` است؛ ولی اسکریپت نسخه را از `FFMPEG_VERSION` (پیش‌فرض 8.1، خط ۲۷) و API را از `ANDROID_API` (پیش‌فرض ۲۶، خط ۳۰) می‌خواند. اگر کسی این envها را در ورک‌فلو ست کند، کش قدیمی بی‌سروصدا استفاده می‌شود. همچنین `ANDROID_API=26` با minSdk ‏29 و `--platform 29` در cargo-ndk یکی نیست؛ فعلاً بی‌ضرر است (FFmpeg برای API قدیمی‌تر ساخته می‌شود) ولی دو عدد متفاوت برای «حداقل API» در دو جا نگهداری می‌شود و کامنت `mobile-env.sh` هنوز از `--platform 26` و پکیج قدیمی `concat-android` حرف می‌زند.
- **پیشنهاد:** نسخه‌ی FFmpeg و API داخل کلید کش بیاید یا envها حذف و مقدارها ثابت شوند؛ کامنت‌های کهنه‌ی اسکریپت‌ها به‌روز شوند.

### D-B5 — چند ABI بودن Gradle اسمی است؛ sherpa فقط arm64 کپی می‌شود (متوسط)
- **شاهد:** `capcraft.abis` می‌تواند چند ABI بگیرد و `CargoNdkBuild` برای همه `cargo ndk -t` می‌زند، ولی `sherpaLibDir` همیشه پوشه‌ی `arm64-v8a` است (`app/build.gradle.kts:61-63`) و کپی کتابخانه‌های ران‌تایم فقط وقتی انجام می‌شود که `arm64-v8a` در فهرست باشد و فقط داخل همان پوشه (`app/build.gradle.kts:106-112`). بایندینگ UniFFI هم از `.so` اولین ABI ساخته می‌شود (`app/build.gradle.kts:337`). اسکریپت sherpa برای x86_64 وجود دارد ولی Gradle آن را نمی‌شناسد.
- **اثر:** بیلد `armeabi-v7a` یا `x86_64` یا چند ABI یا بدون کتابخانه‌های sherpa ساخته می‌شود (خرابی زمان اجرا در Isolate voice/TTS) یا اصلاً تست نشده است. CI و ریلیز فقط arm64 می‌سازند، پس امروز مشکلی در محصول نیست؛ خطر وقتی است که کسی به اتکای `gradle.properties` فکر کند چند ABI پشتیبانی می‌شود. versionCode هم برای چند ABI رقم ۰ می‌گذارد، یعنی این مسیر طراحی شده ولی کامل نشده است.
- **پیشنهاد:** یا پشتیبانی چند ABI کامل شود (sherpa به‌ازای ABI)، یا Gradle برای ABI غیر از arm64-v8a خطای صریح بدهد.

### D-B6 — نسخه‌های شناور در CI و نبود قفل وابستگی Gradle (متوسط)
- **شاهد:** اکشن‌ها با تگ major شناورند (`actions/checkout@v7`، ‏`setup-java@v6`، ‏`cache@v5`، ‏`upload-artifact@v7`، ‏`download-artifact@v8`، ‏`Swatinem/rust-cache@v2`) و به SHA پین نشده‌اند؛ `apt-get install -y cmake libclang-dev` بدون نسخه است (`ci.yml:53`)؛ رانر `ubuntu-24.04` و JDK ‏21 پچ‌شناورند؛ پلتفرم و build-tools اندروید از ایمیج رانر می‌آیند و در ریلیز `apksigner` از «جدیدترین build-tools نصب‌شده» برداشته می‌شود (`release.yml`، گام APK). سمت Gradle نه dependency locking هست نه `verification-metadata.xml`؛ نسخه‌های مستقیم در `libs.versions.toml` پین‌اند ولی وابستگی‌های transitive با قیدهای خودشان حل می‌شوند و قفلی برایشان نیست. سمت Cargo هم بیلد بدون `--locked`/`--frozen` اجرا می‌شود (`app/build.gradle.kts`، فرمان cargo ndk و cargo run bindgen)؛ لاک‌فایل هست ولی اجرایش اجباری نیست.
- **اثر:** همان کامیت در دو هفته‌ی متفاوت می‌تواند با تول‌چین/وابستگی متفاوت بیلد شود؛ بازتولید بیلد ریلیز و عیب‌یابی «روی CI من کار می‌کرد» سخت می‌شود.
- **پیشنهاد:** پین اکشن‌ها به SHA، افزودن `--locked` به هر دو فرمان cargo، و فعال‌کردن قفل/verification برای Gradle؛ نسخه‌ی cmake/libclang و build-tools دست‌کم در لاگ ریلیز ثبت شود.

### D-B7 — دو نسخه‌ی متفاوت برای یک محصول و نبود بررسی متقابل (پایین)
- **شاهد:** ورک‌اسپیس Cargo نسخه‌ی `0.2.8` دارد (`src/Cargo.toml:6`)، اپ `0.0.4-beta` (`gradle.properties:21`). ورک‌فلوی ریلیز فقط برابری تگ با `gradle.properties` را چک می‌کند و versionCode را Gradle از روی نسخه حساب و با مقدار ثبت‌شده مقابله می‌کند (`app/build.gradle.kts:24-48`) — این بخش خوب است — ولی هیچ‌جا رابطه‌ی نسخه‌ی Cargo با نسخه‌ی اپ تعریف یا بررسی نشده است.
- **اثر:** در گزارش باگ/لاگ معلوم نیست `0.2.8` دقیقاً کدام APK است؛ اگر روزی نسخه‌ی کریت‌ها جایی نمایش داده شود کاربر دو عدد می‌بیند.
- **پیشنهاد:** یا نسخه‌ی ورک‌اسپیس با اپ یکی شود، یا در README/NOTICE صریح نوشته شود که 0.2.8 نسخه‌ی موتور Concat است و نسخه‌ی محصول همان `capcraft.version` است.

### D-B8 — نگهبان کاتلین کمتر از چیزی است که مستندش می‌گوید (پایین)
- **شاهد:** داک‌استرینگ `scripts/check-kotlin-syntax.py` سه بررسی را وعده می‌دهد (ایمپورت tr/trf، پرانتز اضافه، و «متعادل‌بودن (){}[] در هر فایل») ولی کد فقط دو تای اول را دارد؛ بررسی تعادل اصلاً پیاده نشده است. همچنین `AGENTS.md` می‌گوید قبل از پوش با آرگومان `origin/main` اجرا شود (فقط فایل‌های تغییرکرده) ولی CI بدون آرگومان همه‌ی فایل‌های `.kt` را چک می‌کند؛ حالت آرگومان‌دار فایل‌های untracked را نمی‌بیند (`git diff --name-only`).
- **اثر:** اتکای کاذب به نگهبان؛ خطای تعادل پرانتز که اسمش در سند هست گرفته نمی‌شود و دیر، بعد از بیلد Rust، در کامپایل کاتلین معلوم می‌شود.
- **پیشنهاد:** یا بررسی سوم پیاده شود یا داک‌استرینگ اصلاح شود؛ رفتار CI و دستور AGENTS یکی شود.

### D-B9 — ریلیز: نقاط قوت و شکاف‌ها (اطلاع‌رسانی/پایین)
- **قوت‌ها (شاهد):** تگ `v*` ریلیز draft می‌سازد و دستی منتشر می‌شود؛ اجرای دستی dry-run است و چیزی منتشر نمی‌کند؛ اگر کلید ریلیز نباشد بیلد تگ‌دار خطا می‌دهد («ریلیز هرگز با کلید دیباگ امضا نمی‌شود») و بعد از بیلد هم گواهی APK با apksigner بررسی می‌شود تا دیباگ نباشد؛ کلید از secret به‌صورت base64 در `$RUNNER_TEMP` نوشته و در گام `always()` پاک می‌شود؛ concurrency ریلیز را وسط کار کنسل نمی‌کند؛ `--verify-tag` و `--generate-notes` استفاده می‌شود.
- **شکاف‌ها:** خروجی فقط یک APK ‏arm64 است (نه AAB، نه ABI دیگر)؛ فایل mapping ‏R8 آپلود نمی‌شود، پس کرش ریلیز بعداً deobfuscate نمی‌شود؛ checksum/SBOM/attestation برای APK منتشر نمی‌شود؛ artifact ریلیز retention مشخص ندارد (CI ‏۷ روز دارد)؛ یادداشت ریلیز خودکار از PRهاست و CHANGELOG دستی فقط خلاصه‌ی دو روز را دارد (نگاه کنید D-L5).
- **پیشنهاد:** آپلود mapping و SHA-256 ‏APK کنار ریلیز؛ بقیه انتخاب محصول است و باید آگاهانه باشد.

### D-B10 — بیلد محلی به «جدیدترین NDK نصب‌شده» برمی‌گردد (پایین)
- **شاهد:** هر سه اسکریپت `src/scripts/*.sh` اگر `ANDROID_NDK_HOME` ست نباشد جدیدترین پوشه‌ی زیر `$ANDROID_HOME/ndk/*` را برمی‌دارند؛ `mobile-env.sh` پلتفرم SDK را هم «جدیدترین android-*» می‌گیرد. در CI ‏NDK پین است، ولی محلی با نصب یک NDK تازه، بیلد بی‌سروصدا عوض می‌شود و با CI فرق می‌کند. README هم فقط می‌گوید SDK ‏API ‏37 و NDK ‏29.0.14206865، ولی اسکریپت اجبارش نمی‌کند.
- **پیشنهاد:** اسکریپت‌ها اگر NDK پیدا شده با نسخه‌ی مورد انتظار یکی نیست هشدار/خطا بدهند.

## ۴) تست‌ها — وضعیت دقیق (شاهد)

| لایه | چه هست | در CI اجرا می‌شود؟ |
|---|---|---|
| تست واحد Rust | ۱٬۰۳۲ ‏`#[test]` در ۱۱۳ فایل، در هر ۱۱ کریت (بیشترین: concat-project ‏193، concat-host ‏168، concat-media ‏157) | نه |
| تست یکپارچه Rust | `concat-host/tests/export.rs` ‏(۱۷ تست، ۲٬۵۵۰ خط) و `tests/stabilize.rs` ‏(۱ تست) | نه |
| فیکسچر افکت‌ها | ۲۵۰ پکیج در `concat-effects/packages/`، هرکدام `effect.toml` + ‏`effect.wgsl` + ‏`fixtures.toml` | نه (فقط کامپایل) |
| تست کاتلین/اندروید | هیچ؛ فقط وابستگی JUnit بدون سورس‌ست تست | نه |
| نگهبان نحوی کاتلین | `scripts/check-kotlin-syntax.py` (دو بررسی regex) | بله، جاب اول |
| بیلد کامل APK ‏release با R8 و امضای دیباگ | `assembleRelease` ‏arm64 | بله، روی PR و پوش main و دستی |
| clippy / rustfmt | کامپوننت‌ها در تول‌چین نصب می‌شوند، `rustfmt.toml` هست (edition ‏2024، ‏max_width ‏100)، لینت ورک‌اسپیس: `missing_docs=warn` | نه |

نتیجه‌ی عملی: دارایی تستی پروژه بزرگ است ولی هیچ‌کدامش دروازه‌ی مرج نیست. این مهم‌ترین یافته‌ی بخش بیلد است (D-B1) و ریسک automerge ‏(D-B2) و ریسک تعارض آپ‌استریم (بخش ۶) را هر دو تشدید می‌کند، چون بعد از حل تعارض هم فقط کامپایل بررسی می‌شود.

## ۵) تکرارپذیری بیلد (reproducibility)

**آنچه درست انجام شده (شاهد):**
- `.gitattributes` همه‌چیز را `-text` می‌کند تا چک‌اوت روی ویندوز CRLF نسازد و اسکریپت‌ها نشکنند؛ فایل‌های باینری صریحاً binary علامت خورده‌اند.
- مسیرهای بیلد از کتابخانه‌ی Rust حذف می‌شوند: `--remap-path-prefix` برای ورک‌اسپیس و CARGO_HOME ‏(`app/build.gradle.kts:82-85`).
- `vcsInfo.include=false`، ‏`dependenciesInfo` خاموش در APK و باندل، تسک‌های ArtProfile غیرفعال (`app/build.gradle.kts:296-306,374-377`) — هر سه با کامنت «reproducible builds» و برای F-Droid.
- `GGML_NATIVE=OFF` تا ggml به CPU ماشین بیلد وابسته نشود؛ `CARGO_INCREMENTAL=0` در ورک‌فلوها و پروفایل‌ها.
- تول‌چین Rust تا پچ پین است و دلیلش در `rust-toolchain.toml` نوشته شده؛ توزیع Gradle ‏SHA-256 دارد؛ Cargo.lock کامیت شده؛ نسخه‌ی sherpa از لاک‌فایل می‌آید؛ امکان بیلد بدون امضا برای F-Droid هست.

**آنچه هنوز تکرارپذیری را تضمین نمی‌کند:**
- دانلود بدون checksum ‏(D-B3) و اکشن/پکیج/رانر شناور (D-B6)؛ بیلد بدون `--locked`.
- هیچ `SOURCE_DATE_EPOCH` یا معادلش ست نمی‌شود و برای کد C ‏FFmpeg ‏remap مسیر (`-ffile-prefix-map`) نیست؛ `--prefix` مطلق به configure داده می‌شود.
- کتابخانه‌های آماده‌ی sherpa و باینری ONNX Runtime دانلودی‌اند؛ بایت‌هایشان دست پروژه نیست.
- امضای ریلیز ذاتاً خروجی را از بیلد بدون امضا متفاوت می‌کند (طبیعی است، ولی یعنی مقایسه‌ی F-Droid باید روی نسخه‌ی unsigned باشد).
- **هیچ بررسی خودکاری برای «دو بیلد تمیز = خروجی یکسان» وجود ندارد**؛ پس ادعای تکرارپذیری فعلاً نیت و چند اقدام درست است، نه نتیجه‌ی سنجیده‌شده.

شدت کلی این بخش: **متوسط** — برای انتشار فعلی (APK از گیت‌هاب/Obtainium) کافی است، برای ادعای reproducible یا ورود به F-Droid باید D-B3 و D-B6 بسته و یک بررسی دوبار-بیلد اضافه شود.

## تست‌های این ممیزی
- اجراشده: `python3 scripts/check-kotlin-syntax.py` → OK، ۸۳ فایل Kotlin.
- اجراشده: parse چهار JSON زبان و شمارش بازگشتی؛ هر چهار بسته ۴۶۹ کلید هم‌تراز.
- اجراشده: شمارش فایل/تست و مقایسه Git با upstream.
- اجراشده نشد: cargo test/check و Gradle، چون cargo/java در محیط نبود؛ APK و تست گوشی/emulator هم نبود.
