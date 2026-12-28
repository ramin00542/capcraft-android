# ۰۹ — فهرست قابلیت‌ها

> مرحله Discovery — فقط مستندسازی، بدون تغییر کد اجرایی. مبنا: `ramin00542/capcraft-android` در کامیت `d8300b2245337407ae10c155f4c297f35120b4b9` و upstream `bearcraft-studios/capcraft-android` در `31b4109dbee216612c5416eb400532e4d01a8a16`. ادعاها از سورس‌اند، نه README. موارد اجراشده/نشده و محدودیت دستگاه در سند ۱۸ ثبت شده‌اند.

## جدول شمارش

| دسته | کل | Verified | Not Verified | Partial | Not Implemented | Unknown |
|---|---:|---:|---:|---:|---:|---:|
| A ـ پروژه (Project) | 13 | 0 | 11 | 1 | 1 | 0 |
| B ـ تایم‌لاین (Timeline) | 16 | 2 | 13 | 0 | 1 | 0 |
| C ـ ویدیو (Video) | 18 | 0 | 16 | 2 | 0 | 0 |
| D ـ فیلتر و افکت (Filters/Effects) | 16 | 0 | 14 | 0 | 2 | 0 |
| E ـ متن و استیکر (Text/Stickers) | 15 | 0 | 13 | 0 | 2 | 0 |
| F ـ صدا (Audio) | 17 | 0 | 16 | 1 | 0 | 0 |
| G ـ زیرنویس و AI (Captions/AI) | 17 | 0 | 13 | 2 | 2 | 0 |
| H ـ موتور خروجی (Export engine) | 17 | 0 | 13 | 1 | 3 | 0 |
| **جمع** | **129** | **2** | **109** | **7** | **11** | **0** |

## A ـ پروژه (Project)

| # | قابلیت | وضعیت | شاهد کد (مسیر/تابع) |
|---|---|---|---|
| A1 | ساخت/بازکردن پروژه (ویدیو و عکس) | Implemented but Not Verified | ui/home/HomeScreen.kt, EditTab.kt؛ EditorViewModel.open() |
| A2 | فهرست پروژه‌ها + جست‌وجو + فیلتر نوع | Implemented but Not Verified | ui/home/ProjectsTab.kt («Search projects», All/Video/Photo) |
| A3 | تغییر نام پروژه | Implemented but Not Verified | HomeScreen.kt: renameProject() (core) + RenameSheet |
| A4 | تکثیر پروژه | Implemented but Not Verified | HomeScreen.kt: duplicateProject() |
| A5 | حذف به سطل زباله (۳۰ روز) + بازیابی | Implemented but Not Verified | HomeScreen.kt: trashProject()/listTrash()/restoreProject() |
| A6 | ذخیره خودکار/ذخیره هنگام بستن | Implemented but Not Verified | EditorViewModel.saveNow()/close()؛ concat-host/session.rs |
| A7 | کاور پروژه (فریم یا عکس) | Implemented but Not Verified | ui/editor/CoverEditor.kt: CoverEditor(), Media.saveCover() |
| A8 | واردکردن فایل پروژه (باندل) | Implemented but Not Verified | engine/ProjectBundle.kt: import()؛ ProjectsTab «Import project file» |
| A9 | خروجی/اشتراک باندل پروژه با مدیا | Implemented but Not Verified | engine/ProjectBundle.kt: export() (PLACEHOLDER path rewrite) |
| A10 | اتصال مجدد مدیای گمشده (relink) | Implemented but Not Verified | EditorViewModel.relink()/relinkByName() |
| A11 | قالب‌های آماده شروع (starter templates) | Implemented but Not Verified | ui/home/EditTab.kt: StarterTemplate؛ concat-host/templates.rs |
| A12 | پروژه کلاژ (چیدمان چندعکسی) | Partially Implemented | panels/Collage.kt: CollagePanel؛ ولی «Collage Forge» کامل طبق زمینه هنوز کار بزرگِ مانده است |
| A13 | همگام‌سازی ابری/حساب کاربری پروژه | Not Implemented | در کد ui/home و concat-host/projects.rs هیچ مسیر cloud/sync نیست |

## B ـ تایم‌لاین (Timeline)

| # | قابلیت | وضعیت | شاهد کد (مسیر/تابع) |
|---|---|---|---|
| B1 | تایم‌لاین چندردیفه (اصلی/اورلی/متن/صدا/افکت) | Implemented but Not Verified | ui/editor/Timeline.kt؛ concat-core/timeline.rs؛ concat-project/model.rs |
| B2 | برش کلیپ در پلی‌هد (Split) | Implemented but Not Verified | Dock.kt: split؛ concat-project/commands/clips.rs |
| B3 | تریم لبه کلیپ با کشیدن | Implemented but Not Verified | Timeline.kt (drag handles)؛ commands/clips.rs |
| B4 | برش/کشش لبه تا پلی‌هد (Trim to playhead) | Implemented but Not Verified | Dock.kt: trimStart/trimEnd؛ EditorViewModel.trimToPlayhead() |
| B5 | تکثیر/حذف کلیپ | Implemented but Not Verified | Dock.kt: duplicate/delete؛ commands/clips.rs |
| B6 | انتخاب چندتایی (Multi-select) | Implemented but Not Verified | Dock.kt: multiselect (vm.chosen)؛ panels/BatchEditPanel.kt |
| B7 | Undo/Redo | Implemented but Not Verified | EditorViewModel.step(back)؛ capcraft-android/history.rs |
| B8 | کی‌فریم روی پارامترها | Implemented but Not Verified | BasicPanel.kt/VolumePanel.kt (keysUs)؛ concat-core/animate.rs |
| B9 | گراف منحنی بین کی‌فریم‌ها (Graphs) | Implemented but Not Verified | panels/GraphsPanel.kt (فعال با ≥۲ کی‌فریم) |
| B10 | اتصال/جداسازی کلیپ‌ها (Link/Unlink) و چسبندگی | Implemented but Not Verified | Dock.kt: unlink؛ EditorViewModel.toggleLinkage()/toggleUnlinked() |
| B11 | زوم تایم‌لاین و اسکراب پلی‌هد | Implemented but Not Verified | Timeline.kt؛ EditorViewModel.scrub()؛ concat-media/scrub.rs |
| B12 | پخش پیش‌نمایش ویدیو | Implemented & Verified | EditorViewModel.togglePlay()/start()؛ concat-host/playback.rs — شاهد گوشی: کاربر گفت ویدیو «بهتر و خوب» شده (زمینه ۲۰۲۶-۱۲-۲۸) |
| B13 | پروکسی خودکار برای پیش‌نمایش روان | Implemented & Verified | concat-host/proxy.rs (آستانه 1280×720) — همان شاهد گوشی رفع لگ |
| B14 | نشانک بیت روی تایم‌لاین | Implemented but Not Verified | panels/BeatsPanel.kt؛ EditorViewModel.beatTimes()/setBeats()؛ beats.rs |
| B15 | یکپارچه‌سازی کلیپ‌های انتخابی (Consolidate) | Implemented but Not Verified | EditorViewModel.consolidateChosen()؛ concat-host/consolidate.rs |
| B16 | مالتی‌کم (Multicam) | Not Implemented | جست‌وجوی multicam در کل src بی‌نتیجه؛ در فهرست شکاف‌های زمینه هم هست |

## C ـ ویدیو (Video)

| # | قابلیت | وضعیت | شاهد کد (مسیر/تابع) |
|---|---|---|---|
| C1 | افزودن ویدیو/عکس/اورلی | Implemented but Not Verified | EditorViewModel.addToMain()/addFile()؛ ui/common/MediaPicker.kt |
| C2 | کراپ + صاف‌کردن (Straighten) | Implemented but Not Verified | panels/CropPage.kt: CropPanel |
| C3 | نسبت تصویر/قاب‌بندی + پس‌زمینه (رنگ/عکس/بلور) | Implemented but Not Verified | panels/RatioPanel.kt؛ Panel.Background در PanelHost.kt؛ background.rs |
| C4 | ترنسفورم: چرخش/آینه/شفافیت/موقعیت | Implemented but Not Verified | Dock.kt: rotate/mirror؛ panels/BasicPanel.kt؛ EditorViewModel.setOpacity() |
| C5 | سرعت عادی کلیپ | Implemented but Not Verified | panels/SpeedPanel.kt (setClipSpeed)؛ concat-project/speed.rs |
| C6 | منحنی سرعت (Speed curve) | Implemented but Not Verified | panels/SpeedCurveEditor.kt؛ concat-core/retime.rs |
| C7 | برعکس‌کردن ویدیو (Reverse) | Implemented but Not Verified | EditorViewModel.reverse()؛ concat-host/reverse.rs |
| C8 | فریز فریم (Freeze) | Implemented but Not Verified | EditorViewModel.freeze()؛ Dock.kt: freeze |
| C9 | جایگزینی کلیپ با حفظ ویرایش‌ها | Partially Implemented | EditorViewModel.replace() هست، اما حفظ کامل ویرایش‌ها طبق زمینه هنوز شکاف باز است |
| C10 | لرزش‌گیری (Stabilize) | Implemented but Not Verified | panels/StabilizePanel.kt؛ concat-vision/stabilize/*؛ concat-host/tests/stabilize.rs (تست هست، اجرای آن در این HEAD شاهد ندارد) |
| C11 | قاب‌بندی خودکار سوژه (Auto reframe) | Implemented but Not Verified | panels/AutoReframe.kt؛ capcraft-android/reframe.rs |
| C12 | ردیابی دوربین (Camera tracking) | Implemented but Not Verified | panels/Tracking.kt: cameraTrack()؛ tracking.rs |
| C13 | ردیابی سوژه برای اورلی/متن (Tracking) | Implemented but Not Verified | panels/Tracking.kt: track()؛ concat-vision/segment.rs |
| C14 | ماسک شکل‌دار + فیدر | Implemented but Not Verified | panels/MaskPanel.kt؛ concat-core/mask.rs؛ mask.rs |
| C15 | کروماکی (حذف رنگ پس‌زمینه) | Implemented but Not Verified | panels/RemoveBgPanel.kt: ChromaPanel/setChroma() |
| C16 | حذف خودکار پس‌زمینه با مدل (Remove BG) | Implemented but Not Verified | panels/RemoveBgPanel.kt؛ cutout.rs؛ concat-vision/onnx.rs |
| C17 | حذف دستی پس‌زمینه با قلم (Custom cutout) | Implemented but Not Verified | panels/CustomCutout.kt؛ concat-vision/brush.rs/strokes.rs |
| C18 | اسلوموشن نوری (درون‌یابی فریم) | Partially Implemented | capcraft-android/slowmo.rs هست، اما طبق زمینه «اسلوموشن نوری» هنوز در شکاف‌های بزرگ است؛ کیفیت/پوشش آن اثبات نشده |

## D ـ فیلتر و افکت (Filters/Effects)

| # | قابلیت | وضعیت | شاهد کد (مسیر/تابع) |
|---|---|---|---|
| D1 | فیلترهای آماده روی کلیپ و لایه جدا | Implemented but Not Verified | Panel.Packages("filter") در Dock.kt/PanelHost.kt؛ concat-effects/packages (۲۵۰ پکیج) |
| D2 | تنظیم رنگ پایه (روشنایی/کنتراست/اشباع…) | Implemented but Not Verified | panels/AdjustSheets.kt؛ Panel.Adjust؛ concat-effects/filters.rs |
| D3 | HSL و چرخ رنگ و منحنی‌ها | Implemented but Not Verified | AdjustSheets.kt (adjust-hsl-*, adjust-wheel-*, curve points) |
| D4 | واردکردن LUT/لوک سفارشی | Implemented but Not Verified | EditorViewModel.importLook()/removeLook()؛ concat-effects/cube.rs (.cube) |
| D5 | کپی/چسباندن لوک روی یک یا همه کلیپ‌ها | Implemented but Not Verified | EditorViewModel.copyLook()/pasteLook()؛ copylook.rs |
| D6 | ترنزیشن بین کلیپ‌ها | Implemented but Not Verified | panels/TransitionPanel.kt؛ concat-render/transitions.rs |
| D7 | انیمیشن ورود/خروج/حلقه کلیپ و متن | Implemented but Not Verified | Panel.Animation (OtherPanels.kt)؛ concat-core/animate.rs |
| D8 | افکت ویدیویی لایه‌ای + تنظیمات افکت | Implemented but Not Verified | Panel.Packages("effect",Layer)؛ panels/EffectLayer.kt؛ LayerAdjustPanel |
| D9 | افکت بدن (Body effects) | Implemented but Not Verified | panels/BodyEffects.kt؛ capcraft-android/body.rs |
| D10 | روتوش چهره (Retouch) | Implemented but Not Verified | panels/Retouch.kt: setRetouch() |
| D11 | نورپردازی مجدد (Relight) | Implemented but Not Verified | panels/Relight.kt؛ Panel.Relight (فقط ترک اصلی) |
| D12 | بهبود کیفیت/آپ‌اسکیل ویدیو | Implemented but Not Verified | panels/VideoQuality.kt؛ panels/Enhance.kt؛ concat-render/upscale.rs؛ enhance.rs |
| D13 | موشن بلور | Implemented but Not Verified | panels/MotionBlur.kt؛ motionblur.rs |
| D14 | حالت ترکیب لایه (Blend/Splice) | Implemented but Not Verified | panels/BlendPanel.kt؛ Panel.Blend |
| D15 | اسکوپ رنگ (Waveform/Vectorscope) | Not Implemented | در panels/ هیچ اسکوپی نیست؛ در شکاف‌های زمینه هم آمده |
| D16 | تطبیق رنگ با فریم مرجع | Not Implemented | مسیر UI/موتور ندارد؛ شکاف شناخته‌شده زمینه |

## E ـ متن و استیکر (Text/Stickers)

| # | قابلیت | وضعیت | شاهد کد (مسیر/تابع) |
|---|---|---|---|
| E1 | افزودن/ویرایش متن | Implemented but Not Verified | Panel.Text؛ panels/TextPanels.kt؛ EditorViewModel.addText()؛ concat-text/lib.rs |
| E2 | فونت‌ها + واردکردن فونت سفارشی | Implemented but Not Verified | panels/TextFonts.kt؛ EditorViewModel.importFont()؛ assets/fonts (وزیرمتن) |
| E3 | استایل متن: رنگ/حاشیه/سایه/پس‌زمینه | Implemented but Not Verified | panels/TextStyles.kt, TextColours.kt |
| E4 | حباب گفتار و وردآرت | Implemented but Not Verified | panels/TextBubbles.kt, TextWordArt.kt |
| E5 | قالب متن آماده | Implemented but Not Verified | panels/TextTemplates.kt (شامل نمونه «Coming soon» به‌عنوان متن قالب، نه قابلیت ناتمام) |
| E6 | افکت و انیمیشن متن | Implemented but Not Verified | Dock.kt: texteffects (Text tab=4)؛ Panel.Animation |
| E7 | استیکر آماده | Implemented but Not Verified | panels/Stickers.kt: StickersPanel؛ EditorViewModel.addSticker() |
| E8 | استیکر از عکس کاربر | Implemented but Not Verified | EditorViewModel.addStickerFrom(uri) |
| E9 | نقاشی روی ویدیو (Draw) | Implemented but Not Verified | panels/Draw.kt: DrawPanel؛ EditorViewModel.addDrawing() |
| E10 | شکل‌ها (Shape) و استایل آن | Implemented but Not Verified | EditorViewModel.addShape()؛ panels/ShapeStyle.kt |
| E11 | متن ماندگار کل ویدیو (Lasting text) | Implemented but Not Verified | Dock.kt: lastingText() |
| E12 | تقسیم خودکار متن به خط/جمله (Auto split) | Implemented but Not Verified | Dock.kt: autoSplitText()؛ text_tools.rs |
| E13 | چیدمان لایه‌ها (Arrange/Layers) | Implemented but Not Verified | panels/ArrangeLayers.kt, LayerPanel.kt |
| E14 | متن سه‌بعدی | Not Implemented | مسیر کد ندارد؛ شکاف شناخته‌شده زمینه |
| E15 | عنصر ذخیره‌شده/کیت مدیا (Saved element/Brand kit) | Not Implemented | مسیر کد ندارد؛ شکاف شناخته‌شده زمینه |

## F ـ صدا (Audio)

| # | قابلیت | وضعیت | شاهد کد (مسیر/تابع) |
|---|---|---|---|
| F1 | افزودن موسیقی از گوشی | Implemented but Not Verified | panels/SoundsPage.kt: deviceSounds()؛ EditorViewModel.addFile(asAudio) |
| F2 | کتابخانه صدای آماده داخل برنامه | Partially Implemented | concat-host/sounds.rs: fetch_catalogue() — مانیفست ممکن است 404 باشد و قفسه «coming soon» نشان می‌دهد؛ انتشار پک اثبات نشده |
| F3 | افکت صوتی ساخته‌شده (Sound FX) | Implemented but Not Verified | panels/SoundFx.kt: SoundFxPanel (سنتز روی گوشی) |
| F4 | ضبط صدای روی ویدیو (Voiceover) | Implemented but Not Verified | Panel.Voiceover؛ EditorViewModel.addRecording()؛ concat-host/record.rs |
| F5 | استخراج صدای ویدیو به ترک جدا | Implemented but Not Verified | EditorViewModel.extractAudio()؛ Dock.kt: extracted |
| F6 | بازگرداندن صدای استخراج‌شده (Recover) | Implemented but Not Verified | EditorViewModel.recoverAudio() (reattachAudio) |
| F7 | بلندی صدا + فید ورود/خروج | Implemented but Not Verified | panels/VolumePanel.kt؛ EditorViewModel.setVolume() |
| F8 | سرعت کلیپ صوتی | Implemented but Not Verified | Dock.kt audio: Panel.Speed(curve=false) |
| F9 | برعکس‌کردن کلیپ صوتی | Implemented but Not Verified | Dock.kt audio: reverse (PR #64 در تاریخچه) |
| F10 | تشخیص بیت + برش خودکار روی بیت | Implemented but Not Verified | panels/BeatsPanel.kt؛ EditorViewModel.cutOnBeats()؛ beats.rs |
| F11 | حذف سکوت خودکار | Implemented but Not Verified | panels/SilencePanel.kt؛ EditorViewModel.removeSilence()؛ pauses.rs |
| F12 | جداسازی صدای گوینده (Isolate voice) | Implemented but Not Verified | panels/IsolateVoice.kt؛ voice.rs |
| F13 | کاهش نویز | Implemented but Not Verified | EditorViewModel.toggleCleaner("concat.denoise") |
| F14 | بهبود صدای گوینده (Enhance voice) | Implemented but Not Verified | toggleCleaner("concat.enhance-voice") |
| F15 | افکت‌های صوتی روی کلیپ | Implemented but Not Verified | Panel.Packages("audio",Clip)؛ panels/AudioEffects.kt |
| F16 | پریست بلندی صدا LUFS ‎-14/-16/-23 | Implemented but Not Verified | capcraft-android/loudness.rs (PR #63) |
| F17 | کم‌کردن موسیقی زیر گفتار (Ducking) | Implemented but Not Verified | EditorViewModel.duckUnderSpeech() |

## G ـ زیرنویس و AI (Captions/AI)

| # | قابلیت | وضعیت | شاهد کد (مسیر/تابع) |
|---|---|---|---|
| G1 | زیرنویس خودکار با Whisper روی گوشی | Implemented but Not Verified | panels/AutoCaptions.kt؛ concat-speech/transcribe.rs (whisper-rs) |
| G2 | دانلود مدل Whisper با بررسی هش | Implemented but Not Verified | transcribe.rs: KNOWN_MODELS, model_upstream()؛ concat-host/models.rs |
| G3 | زمان‌بندی زیرنویس با VAD (Silero) | Implemented but Not Verified | transcribe.rs: VAD_MODEL, WhisperVadContext |
| G4 | زیرنویس فارسی خودکار با کیفیت اثبات‌شده | Partially Implemented | مدل‌ها چندزبانه‌اند («any language») اما هیچ شاهد تست فارسی در مخزن/زمینه نیست |
| G5 | واردکردن دستی زیرنویس (Enter captions) | Implemented but Not Verified | panels/EnterCaptions.kt: EnterCaptionsPage |
| G6 | واردکردن زیرنویس SRT | Implemented but Not Verified | EditorViewModel.importCaptions()؛ concat-project/srt.rs |
| G7 | خروجی زیرنویس SRT | Implemented but Not Verified | EditorViewModel.exportCaptions()/saveCaptions()؛ subtitles.rs |
| G8 | خروجی زیرنویس VTT | Implemented but Not Verified | Dock.kt: exportvtt؛ exportCaptions(vtt=true) (PR #62) |
| G9 | ویرایش دسته‌ای زیرنویس‌ها | Implemented but Not Verified | panels/BatchEditPanel.kt؛ Dock.kt: editcaptions |
| G10 | قالب/استایل زیرنویس | Implemented but Not Verified | Panel.CaptionTemplates؛ AutoCaptions.kt |
| G11 | هایلایت کلمه‌به‌کلمه (Karaoke) | Implemented but Not Verified | OtherPanels.kt: params karaoke؛ text_tools.rs |
| G12 | متن آهنگ خودکار (Auto lyrics) | Implemented but Not Verified | Panel.Lyrics؛ AutoCaptionsSheet(lyrics=true) |
| G13 | رونویسی و ویرایش متنی ویدیو (Transcript) | Implemented but Not Verified | panels/Transcript.kt: TranscriptPanel |
| G14 | متن به گفتار (TTS) | Implemented but Not Verified | panels/SpeechPanel.kt؛ concat-speech/tts.rs (Kokoro/sherpa-onnx) |
| G15 | کلون صدا | Partially Implemented | concat-host/voices.rs و concat-speech/chatterbox.rs (feature-gated) هست، اما عرضه کامل آن در UI اندروید این HEAD اثبات نشد؛ زمینه هم آن را شکاف می‌داند |
| G16 | تدوین با چت AI | Not Implemented | مسیر کد ندارد؛ شکاف شناخته‌شده زمینه |
| G17 | تبدیل ویدیوی بلند به شورت خودکار | Not Implemented | مسیر کد ندارد؛ شکاف شناخته‌شده زمینه |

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

## موارد جزئی و مفقود (خلاصه)

**Partially Implemented:**
- A12 کلاژ: پنل چیدمان هست، Forge کامل نیست.
- C9 جایگزینی کلیپ: تابع هست، حفظ کامل ویرایش‌ها اثبات نشده.
- C18 اسلوموشن نوری: `slowmo.rs` هست، پوشش/کیفیت اثبات نشده.
- F2 کتابخانه صدای آماده: وابسته به مانیفست منتشرنشده؛ قفسه می‌تواند «coming soon» باشد.
- G4 زیرنویس فارسی: مدل چندزبانه هست، شاهد کیفیت فارسی نیست.
- G15 کلون صدا: موتور/ذخیره صدا هست (feature-gated)، عرضه اندرویدی اثبات نشد.
- H6 VP9 شفاف: در موتور هست، در UI خروجی عرضه نمی‌شود.

**Not Implemented:** همگام‌سازی ابری (A13)، مالتی‌کم (B16)، اسکوپ رنگ (D15)، تطبیق رنگ مرجع (D16)، متن سه‌بعدی (E14)، کیت مدیا (E15)، تدوین با چت AI ‏(G16)، ویدیوی بلند به شورت (G17)، خروجی فقط صدا (H15)، خروجی XML/EDL ‏(H16)، پیش‌رندر حین تدوین (H17).

## یافته‌ها (Findings)

### F-B-01 ـ شکاف تأیید (Verification gap) در تقریباً همه قابلیت‌ها
- شدت: بالا (برای تصمیم ریلیز)
- شاهد: از ۱۲۹ قابلیت فقط ۲ مورد شاهد گوشی دارند (B12/B13)؛ بقیه کد-محورند. تست Rust فراوان است ولی نتیجه اجرایش برای `d8300b22` در مخزن نیست و تست Kotlin وجود ندارد (`find src -path '*test*'` فقط فایل‌های Rust را نشان می‌دهد).
- اثر: «پیاده شده» با «روی گوشی کار می‌کند» یکی نیست؛ ریسک اصلی ریلیز همین است.
- پیشنهاد: چک‌لیست تست گوشی دسته‌ای (A تا H) روی بیلد همین HEAD + ثبت نتیجه CI/تست کنار هر ریلیز.

### F-B-02 ـ VP9 شفاف در موتور هست ولی کاربر به آن نمی‌رسد
- شدت: متوسط
- شاهد: `concat-media/encode.rs: VideoCodec::Vp9Alpha` در برابر فهرست ۴ کدکی `ExportSheet.kt:206`.
- اثر: قابلیت آماده موتور، بدون عرضه؛ یا باید به UI اضافه شود یا از ادعای قابلیت حذف شود.

### F-B-03 ـ کتابخانه صدای آماده به انتشار بیرونی وابسته است
- شدت: متوسط
- شاهد: `concat-host/sounds.rs: fetch_catalogue()` ـ پاسخ 404 یعنی «coming soon».
- اثر: روی گوشی ممکن است قفسه خالی دیده شود؛ قبل از ریلیز باید مانیفست منتشر و روی گوشی دیده شود.

### F-B-04 ـ زیرنویس فارسی و کلون صدا ادعای اثبات‌نشده‌اند
- شدت: متوسط
- شاهد: `transcribe.rs` مدل‌ها را «any language» معرفی می‌کند و هیچ تست/نمونه فارسی نیست؛ `chatterbox.rs` پشت feature است و `voices.rs` در لایه host است.
- اثر: برای کاربر فارسی‌زبان، این دو مورد باید جدا روی گوشی سنجیده شوند، نه با فرض چندزبانه‌بودن.

### F-B-05 ـ خروجی فقط صدا و XML/EDL وجود ندارد
- شدت: پایین تا متوسط (بسته به نیاز کاربر)
- شاهد: نبود مسیر audio-only در `ExportSheet.kt`/`export.rs` و نبود edl/fcpxml در کل `src`.
- اثر: کاربر برای MP3 یا انتقال پروژه به برنامه دیگر راه داخلی ندارد.

### F-B-06 ـ قدرت اصلی برنامه در عمق موتور است، نه در تأیید
- شدت: اطلاع‌رسانی
- شاهد: ۲۵۰ پکیج افکت/فیلتر در `concat-effects/packages`، موتور خروجی با fallback کدک و HDR/ProRes، و پوشش تقریباً کامل ابزارهای CapCutمانند در `Dock.kt`.
- اثر: اولویت بعدی نباید قابلیت تازه باشد؛ تأیید دسته‌ای روی گوشی و بستن Partialها بازده بیشتری دارد.
