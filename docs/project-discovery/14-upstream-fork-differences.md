# ۱۴ — تفاوت فورک و upstream

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.

## ۶) فورک در برابر آپ‌استریم

### ۶٫۱) راستی‌آزمایی ahead/behind (شاهد)

```
$ git rev-list --left-right --count main...upstream/main
133	0
$ git merge-base main upstream/main
31b4109dbee216612c5416eb400532e4d01a8a16   (= خود upstream/main)
$ git rev-list --count upstream/main..main   → 133
$ git rev-list --count main..upstream/main   → 0
```

- پس جهت درست: **فورک ۱۳۳ جلو، ۰ عقب**. عدد «۰/۱۳۳» اگر به معنای behind/ahead بوده باشد درست است؛ اگر ahead/behind خوانده شود برعکس است. در هر حال نتیجه‌ی عملی یکی است: **هیچ کامیت آپ‌استریمی منتظر آوردن نیست** و آپ‌استریم از 2026-11-04 روی همان کامیت مانده است (تا زمان fetch موجود در این ریپو؛ تازه‌بودن fetch در این ممیزی بررسی نشد).
- ۱۳۳ کامیت انحصاری: ۶۴ مرج PR ‏(#1 تا #67 با چند شماره‌ی جاافتاده در مرج‌ها) + ۶۹ کامیت محتوایی؛ ۸۸ کامیت در 2026-12-27 و ۴۵ کامیت در 2026-12-28؛ نویسنده‌ی همه `ramin00542`. سه کامیت آخر (#68 ماژولارکردن UI، #69 مرج خودکار Dependabot، #70 حذف `!!`) به‌صورت squash روی main نشسته‌اند.
- بخشی از محتوای فورک در اصل از PRهای باز آپ‌استریم cherry-pick/بازسازی شده است و در پیام کامیت‌ها صریح آمده: PRهای آپ‌استریم #31 (بخشی)، #33، #34، #35، #36، #38، #42، #48، #49، #50، #52، #65، #66، #69، #70، #71، #87، #88، #89 و دو قابلیت از فورک CapCraft Forge. یعنی اگر آپ‌استریم روزی آن PRها را خودش مرج کند، همان تغییرها از دو مسیر می‌رسند و تعارض/تکراری‌شدن محتمل است (ریسک معنایی، نه لزوماً متنی).

### ۶٫۲) حجم و دسته‌بندی فایل‌های انحصاری فورک (شاهد)

`git diff --shortstat upstream/main...main` ‏← **۱۴۰ فایل، ‎+22,773 / ‏‎-4,096 خط**. از این‌ها ۴۳ فایل تازه‌اند، ۹۷ فایل آپ‌استریمی تغییر کرده‌اند، **هیچ فایلی حذف یا rename نشده است**. درخت آپ‌استریم ۱٬۲۵۴ فایل و فورک ۱٬۲۹۷ فایل دارد (تفاوت دقیقاً همان ۴۳ فایل تازه). توجه: ۸٬۶۸۱ خط از افزوده‌ها فقط base64 فونت وزیرمتن است (سه فایل `.b64`) و ۱٬۸۹۲ خط بسته‌های زبان‌اند؛ حجم کد واقعی کمتر از عدد خام است.

| دسته | فایل | ‎+خط | ‎-خط | توضیح |
|---|---:|---:|---:|---|
| کاتلین UI/موتور اندروید | ۷۴ | ۸٬۵۹۵ | ۳٬۵۹۷ | تقریباً همه‌ی پنل‌ها و صفحه‌ها (i18n/RTL/تم/قابلیت‌ها) + شکستن ۳ فایل بزرگ به فایل‌های کوچک‌تر (۲۱ فایل تازه در خانه/پنل‌ها) |
| Rust پل اندروید (`capcraft-android/src`) | ۲۰ | ۱٬۴۹۳ | ۱۶۴ | ۴ فایل تازه (consolidate، copylook، framing، mask) + تغییر ۱۶ فایل، از جمله ‎+404 خط تست در `tests.rs` |
| بسته‌های زبان `assets/lang/*.json` | ۴ | ۱٬۸۹۲ | ۰ | en/fa/ar/ja تازه |
| فونت‌های `concat-text` | ۳ | ۴٬۵۴۰ | ۰ | وزیرمتن Regular/Bold ‏base64 + لایسنس |
| اندروید/Gradle/مانیفست/res | ۶ | ۴٬۲۷۰ | ۳ | بیشترش فونت متغیر وزیرمتن ‏base64 ‏(‎+4,234)؛ بقیه build.gradle و مانیفست و gradle.properties |
| Rust موتور: concat-media | ۸ | ۴۹۴ | ۵۳ | decode/encode/ffi/pool/prefetch/peaks |
| Rust موتور: concat-host | ۷ | ۵۱۹ | ۱۴۲ | playback ‏(‎+364/-122)، proxy، preview، projects، scrub، media |
| Rust موتور: بقیه | ۷ | ۵۳۶ | ۱۲۱ | concat-render ‏۳ فایل، concat-export، concat-speech، concat-core، concat-project، concat-text هرکدام ۱ فایل |
| CI/گیت‌هاب | ۴ | ۱۸۹ | ۲ | ‏ci.yml و dependabot.yml و automerge تازه + تغییر کوچک release.yml |
| ریشه/مستندات | ۴ | ۶۱ | ۲ | ‏AGENTS.md و CHANGELOG.md تازه، README و THIRD_PARTY_NOTICES تغییر |
| اسکریپت و assets | ۲ | ۱۱۳ | ۰ | `scripts/check-kotlin-syntax.py` + لایسنس وزیرمتن در assets کریت |

**۴۳ فایل تازه (همه انحصاری فورک):** ‏`.github/dependabot.yml`، ‏`.github/workflows/ci.yml`، ‏`.github/workflows/dependabot-automerge.yml`، ‏`AGENTS.md`، ‏`CHANGELOG.md`، ‏`scripts/check-kotlin-syntax.py`، فونت متغیر وزیرمتن و ۴ بسته‌ی زبان در assets اپ، ‏`engine/ProjectBundle.kt`، ‏`ui/PreviewQuality.kt`، ‏`ui/i18n/AppLanguage.kt`، سیزده فایل پنل تازه (BlendPanel، PanelControls، RatioPanel، SilencePanel، SpeedPanel، TextBubbles، TextColours، TextFonts، TextStyles، TextTemplates، TextWordArt، TransitionPanel، VolumePanel)، هشت فایل خانه‌ی تازه (AboutScreens، EditTab، HomeData، HomeSheets، HomeTheme، LanguageScreen، ProjectsTab، SettingsTab)، لایسنس وزیرمتن در `capcraft-android/assets/fonts/`، چهار فایل Rust تازه (`consolidate.rs`، ‏`copylook.rs`، ‏`framing.rs`، ‏`mask.rs`) و سه فایل وزیرمتن در `concat-text/fonts/`.

**دسته‌بندی محتوایی ۶۹ کامیت غیرمرج (بر اساس پیام کامیت‌ها):**
- **فارسی‌سازی و i18n/RTL:** بسته‌های زبان JSON و فارسی، وزیرمتن UI و عنوان، اسلایدر RTL، رشته‌های هاردکد، تاریخ شمسی، قالب‌های فارسی ریلز/پروژه، زیرنویس فارسی پیش‌فرض و مدل Base و SRT قدیمی، هایلایت کلمه‌به‌کلمه، VTT.
- **اکسپورت:** پریست و HEVC، فشرده‌سازی و حجم هدف، AV1 و HDR و ProRes شفاف در موتور Concat، 4K60 و هشدار فضا، انتشار در گالری، retry نرم‌افزاری انکدر، سرویس mediaProcessing اندروید ۱۵.
- **کارایی/لگ:** پروکسی پیش‌نمایش و کیفیت تطبیقی 360/720، سطح دیکد، سخت‌سازی تایم‌لاین/GPU/حافظه.
- **ویرایش و صدا:** ادغام کلیپ‌ها، برش روی بیت، حذف سکوت، trim تا پلی‌هد، ducking موسیقی، بلندی LUFS، برعکس‌کردن صدا، کپی/پیست ظاهر کلیپ، fit/fill و ناحیه‌ی امن ریلز، موقعیت یکسان زیرنویس‌ها.
- **پروژه و فایل:** باندل zip پروژه، پشتیبان و بازیابی، سطل زباله، ذخیره‌ی خودکار، ترمیم رسانه‌ی گمشده، انتخاب از فایل‌ها، Open with/Edit with و گزارش کرش.
- **رابط و دسترس‌پذیری:** تم روشن/تیره/سیستم، رنگ تایم‌لاین، هدف لمس، بخش‌بندی تنظیمات، ماژولارکردن UI.
- **بیلد/CI:** CI برای PR، نگهبان کاتلین، retry دانلود Gradle، رفع چند خطای کامپایل بیلدهای ۹ تا ۱۴، Dependabot و مرج خودکار، یادداشت خودکار ریلیز، لینک‌های فورک.

### ۶٫۳) ریسک تعارض با آپ‌استریم آینده

امروز تعارضی وجود ندارد، چون آپ‌استریم جدّ است. ریسک از اولین کامیت آینده‌ی آپ‌استریم شروع می‌شود:

| ناحیه | ریسک | چرا |
|---|---|---|
| فایل‌های UI کاتلین (۵۰ فایل تغییرکرده + ۲۴ فایل تازه، از جمله خروجی شکستن ۳ فایل بزرگ) | **بالا** | تقریباً هر رشته به `tr(...)` رفته و چیدمان RTL شده؛ `TextPanels.kt` ‏(‎+17/-1,301)، ‏`HomeScreen.kt` ‏(‎+106/-957) و `PanelHost.kt` ‏(‎+15/-896) عملاً بازنویسی ساختاری‌اند. هر تغییر آپ‌استریم در این فایل‌ها یا تعارض متنی می‌دهد یا باید دستی به ساختار تازه منتقل شود. |
| `EditorViewModel.kt` ‏(‎+533/-34)، ‏`EditorScreen.kt`، ‏`ExportSheet.kt`، ‏`ExportScreen.kt`، ‏`AutoCaptions.kt` | **بالا** | هم قابلیت تازه گرفته‌اند هم i18n؛ نقطه‌ی تلاقی محتمل با کار آپ‌استریم روی ادیتور/اکسپورت/زیرنویس. |
| Rust پل (`session.rs` ‏‎+264/-60 و ۱۵ فایل دیگر) و موتور (media/host/render) | **متوسط** | تغییرها موضعی‌ترند ولی در مسیرهای داغ‌اند (پخش، دیکد، اکسپورت). تعارض معنایی (رفتار) محتمل‌تر از تعارض متنی است و CI فعلی فقط کامپایل را می‌گیرد (D-B1). |
| PRهای آپ‌استریمی که قبلاً cherry-pick شده‌اند (#31 تا #89، فهرست در ۶٫۱) | **متوسط** | اگر آپ‌استریم همان PRها را مرج کند، تغییر تکراری می‌رسد؛ گیت ممکن است بی‌تعارض مرج کند و کد دوبرابر/رفتار دوگانه بسازد. |
| فایل‌های تازه‌ی فورک (۴۳ فایل) | **پایین** | مگر آپ‌استریم دقیقاً همان مسیرها را بسازد؛ محتمل‌ترین‌ها `ci.yml` و بسته‌های زبان و `AGENTS.md`/`CHANGELOG.md` هستند. |
| فایل‌های بیلد (`build.gradle.kts` ‏‎+13 خط، `gradle.properties`، wrapper، `release.yml` ‏۲ خط) | **پایین** | تغییر فورک کوچک و موضعی است؛ ولی از دست رفتنشان در مرج، بیلد مک (RUSTFLAGS) و retry گریدل را برمی‌گرداند. |

توصیه‌ی فرایندی (بدون انجام در این ممیزی): قبل از اولین مرج آپ‌استریم، تست‌های Rust دروازه شوند (D-B1)؛ مرج آپ‌استریم در PR جدا با بیلد و تست روی گوشی انجام شود؛ و برای فایل‌های شکسته‌شده‌ی UI از قبل معلوم باشد تغییر آپ‌استریم به کدام فایل تازه می‌رود.

### ۶٫۴) فهرست «حتماً حفظ شود» در هر مرج/ریبیس آینده

این‌ها چیزهایی‌اند که اگر در حل تعارض گم شوند، محصول یا بیلد یا تعهد لایسنسی آسیب می‌بیند:

1. **فارسی‌سازی کامل:** `assets/lang/{en,fa,ar,ja}.json`، ‏`ui/i18n/AppLanguage.kt`، همه‌ی `tr/trf`ها و ایمپورت‌هایشان، RTL و اسلایدرها، `supportsRtl` در مانیفست.
2. **وزیرمتن هر سه جا + لایسنسش:** فونت متغیر UI ‏(`assets/fonts/vazirmatn-variable.ttf.b64` و لودرش در `Theme.kt`)، Regular/Bold موتور متن (`concat-text/fonts/Vazirmatn-*.ttf.b64` و `vazirmatn_fonts()` در `concat-text/src/lib.rs`) و هر دو نسخه‌ی `LICENSE-Vazirmatn.txt` و خط وزیرمتن در THIRD_PARTY_NOTICES و کپی لایسنس در `build.gradle.kts`.
3. **CI و نگهبان:** `.github/workflows/ci.yml`، ‏`scripts/check-kotlin-syntax.py`، ‏`.github/dependabot.yml` و ورک‌فلوی automerge (اگر سیاست مرج خودکار حفظ می‌شود) و `--generate-notes` در `release.yml`.
4. **اصلاح‌های بیلد:** پاس‌دادن RUSTFLAGS محیط در `CargoNdkBuild` و حذفشان در `UniffiBindgen` ‏(`app/build.gradle.kts`)، retry ریپازیتوری و timeout ‏۶۰ثانیه‌ای wrapper ‏(`gradle.properties`، ‏`gradle-wrapper.properties`)، سرویس `mediaProcessing` در مانیفست و ExportService.
5. **قابلیت‌های انحصاری فورک:** باندل پروژه (`ProjectBundle.kt`)، چهار فایل Rust تازه (consolidate/copylook/framing/mask) و سیم‌کشی‌شان در `lib.rs`/`session.rs`، پروکسی و کیفیت پیش‌نمایش (`PreviewQuality.kt`)، قالب‌های فارسی، اکسپورت‌های AV1/HDR/ProRes/فشرده‌سازی و کدک HEVC، و تست‌های اضافه‌شده در `capcraft-android/src/tests.rs` ‏(‎+404 خط).
6. **هویت و ارجاع فورک:** لینک‌های README به `ramin00542/capcraft-android`، ‏`SOURCE_URL` در `AboutScreens.kt`، ‏`CHANGELOG.md` و `AGENTS.md`.
7. **ساختار ماژولار UI:** ۲۱ فایل تازه‌ی خانه/پنل‌ها و ارجاع‌هایشان از `HomeScreen.kt`/`PanelHost.kt`/`TextPanels.kt`؛ برگرداندن فایل‌های قدیمی یکپارچه، همه‌ی تغییرهای بعدی فورک را یتیم می‌کند.

## قانون حفظ
هیچ merge/rebase/reset/force-push در این مرحله انجام نشد. upstream جد مستقیم فورک است؛ تعارض امروز نیست، اما اولین تغییر آینده upstream روی UI/i18n و فایل‌های شکسته‌شده ریسک بالایی دارد. فهرست «حتماً حفظ شود» در همین سند مرجع حل تعارض آینده است.
