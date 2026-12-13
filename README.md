# Libanon 4K IPTV — Android TV

> **Player only — مشغّل فقط.** This app contains **no channels, no playlists and no content**.
> The user adds their own M3U / Xtream Codes playlist. No real IPTV provider,
> playlist URL or pirated content is bundled or hardcoded anywhere in this project.

A complete, buildable Android TV IPTV player in the style of IBO Player,
with the **LIBANON 4K IPTV** home screen from the reference photo
(see `docs/home-design-reference.jpg`).

---

## 🇱🇧 إرشاد عربي لخطوة M3U — وتوضيح Expire

- عند اختيار **ADD PLAYLIST ثم M3U URL**، تظهر داخل التطبيق شاشة إرشاد بالعربية:
  الصق رابط M3U كاملاً (يبدأ بـ `https://…`)، اترك حقل EPG فارغاً إن لم يكن عندك
  رابط EPG، ثم اضغط **Save & Load Playlist**، وارجع واضغط **LIVE TV**.
- رابط M3U يعطيك القنوات المباشرة فقط؛ الأفلام والمسلسلات تحتاج Xtream Codes.
- **تاريخ Expire مع رابط M3U هو فترة تجريبية فقط**، وليس تاريخ اشتراك — يظهر هذا
  التوضيح داخل التطبيق في الشاشة الرئيسية (تحت الشريط السفلي) وفي شاشة إضافة
  القائمة وفي شاشة الجهاز. تاريخ الاشتراك من الخادم (`exp_date`) يظهر فقط بعد
  تسجيل دخول Xtream ناجح، وعندها يختفي توضيح «تجريبي».

## 🇱🇧 التصميم — الشاشة الرئيسية (Home Screen)

مطابقة للصورة المرفقة:

| عنصر الصورة | التنفيذ في الكود |
|---|---|
| خلفية كحلية داكنة + علم لبنان متموّج على اليمين | `ui/components/LibanonComponents.kt` — `LibanonBackground()` + `LebanonFlag()` مرسومة بـ Canvas (بدون ملفات صور خارجية) |
| الشعار أعلى اليسار: تلفاز + LIBANON **4K** بالأحمر و ★ IPTV ★ | `TvPlayIcon()` + نص الشعار في `ui/screens/HomeScreen.kt` |
| الساعة والتاريخ الحيّان أعلى اليمين | `HomeScreen` — تتحدث كل ثانية (`HH:mm` + `EEEE, dd MMMM yyyy`) |
| 3 أزرار حبوب: ADD PLAYLIST / CHANGE SERVER / SETTINGS ⚙️ | `PillButton()` — تفتح شاشات إضافة القائمة / تغيير السيرفر / الإعدادات |
| 4 بطاقات كبيرة: LIVE TV / MOVIES / TV SERIES / CATCH UP | `HomeCard()` — تدرّج أزرق، أيقونات بيضاء مع زر تشغيل أحمر مرسوم بـ Canvas |
| البطاقة المركّزة تتوهج بإطار بنفسجي | حالة التركيز `onFocusChanged` + `border(PurpleBorder)` + ظل — التنقل بالكامل بـ D-pad |
| الشريط السفلي: Welcome to Libanon4K IPTV / Connected (Wi-Fi أخضر) / Expire: 30/05/2026 | `HomeScreen` — حالة الاتصال من `ConnectivityManager`، وتاريخ الانتهاء من Xtream (`exp_date`) عند توفره، وإلا نهاية الفترة التجريبية (7 أيام) |
| الألوان | كحلي `#0A1A5A` / `#16247A`، توهج بنفسجي، أحمر `#E53935` — انظر `ui/theme/Theme.kt` |

---

## ✨ Features / المزايا

1. **Device screen** — Device ID / MAC (مثل IBO Player)، فترة تجريبية 7 أيام،
   وتفعيل Placeholder (بدون دفع حقيقي — يُستبدل بتحقق من خادم في النسخة التجارية).
2. **Add playlist** — M3U URL، استيراد ملف M3U (Storage Access Framework)،
   و Xtream Codes (server URL + username + password).
3. **Live TV** — تصنيفات، قائمة قنوات مع الشعارات، دليل EPG (XMLTV parsing)
   يعرض البرنامج الحالي لكل قناة.
4. **Movies & Series** — بوسترات (Coil)، تفاصيل، بحث، مواسم وحلقات Xtream VOD، مفضلة.
5. **Player** — Media3 ExoPlayer (HLS / DASH / TS / MP4)، اختيار مسار الصوت
   والترجمة، نسبة العرض Fit/Fill/Zoom، تقديم/ترجيع 10 ثوانٍ، استئناف المشاهدة.
6. **Settings** — 3 سمات (Dark / Light / Blue)، قفل أبوي PIN (افتراضي `0000`)
   للتصنيفات، مفضلة ومتابعة مشاهدة محفوظة محلياً في Room.
7. **Catch Up** — برامج آخر 24 ساعة من EPG (التشغيل الفعلي يتطلب دعم archive
   من سيرفر Xtream — انظر «Known limitations»).

## 🛠 Tech stack

- Kotlin, Jetpack Compose for TV (`androidx.tv:tv-material`, `tv-foundation`),
  Navigation Compose
- Media3 ExoPlayer 1.3.1 (+ HLS / DASH)
- Room 2.6.1 (KSP) — playlists, favourites, continue-watching, locked categories
- OkHttp 4.12 + `org.json` — Xtream Codes API (بدون Retrofit لتقليل الاعتماديات)
- Coil 2.7 — channel logos / posters
- Min SDK 21, Target/Compile SDK 34, AGP 8.5.2, Kotlin 1.9.24, Java 17

## ☁️ بناء APK عبر GitHub — بدون Android Studio

صحيح، يمكن بناء APK على GitHub (GitHub Actions) — أضفت ملف البناء الجاهز
`.github/workflows/build-apk.yml` إلى المشروع. الخطوات:

1. أنشئ مستودعاً جديداً على GitHub (مثلاً `libanon-4k-iptv`)، وارفع إليه كل ملفات
   المشروع (من صفحة المستودع: **Add file → Upload files**، أو عبر `git push`).
2. افتح تبويب **Actions** في المستودع — سيبدأ البناء تلقائياً، أو اضغط
   **Build APK → Run workflow** يدوياً.
3. انتظر انتهاء التشغيل (بضع دقائق أول مرة)، ثم حمّل ملف APK من قسم
   **Artifacts** باسم `libanon-4k-iptv-debug-apk`، وثبّته على التلفاز.
4. كل تعديل ترفعه لاحقاً يعيد بناء APK جديدة تلقائياً بنفس الطريقة.

> ملاحظة: لا أستطيع رفع المشروع إلى حساب GitHub الخاص بك بنفسي، لأن ذلك يحتاج
> حسابك. بعد أن تنشئ المستودع وترفع الملفات، سيتكفل GitHub بالبناء.

## 🚀 How to open & build / كيف تفتح وتبني

### المتطلبات
- Android Studio Hedgehog (2023.1.1) أو أحدث، مع Android SDK 34
- JDK 17 (مضمّن في Android Studio)

### الفتح
1. افتح Android Studio → **Open** → اختر مجلد `ibo-player-android-tv/`
2. انتظر مزامنة Gradle (أول مرة تنزّل الاعتماديات من الإنترنت).
3. أنشئ محاكي Android TV (Android TV 1080p, API 34) أو وصّل جهاز Android TV
   عبر ADB، ثم اضغط ▶ Run.

### بناء APK للتجربة (Debug APK)
في Android Studio: **Build → Make Project** ثم **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
أو من الطرفية (بعد أن يولّد Android Studio ملف `gradlew` عند أول مزامنة، أو إذا كان Gradle مثبّتاً):
```bash
cd ibo-player-android-tv
./gradlew assembleDebug   # أو: gradle assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```
> ملاحظة: ملف `gradlew` و `gradle-wrapper.jar` غير مضمّنين في هذا المشروع
> (يولّدهما Android Studio عند أول فتح للمشروع) — إعدادات الـ wrapper موجودة
> في `gradle/wrapper/gradle-wrapper.properties`.
ثبّته على التلفاز:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### الاختبارات الوحدوية (M3U + EPG parsers)
```bash
./gradlew testDebugUnitTest
```

> ملاحظة: هذا الجهاز (VM) لا يحتوي على Android SDK أو Java، لذلك لم يُبنى المشروع
> هنا فعلياً. تحقّق من الملفات ثابتاً (انظر «Verification» أدناه) وستحتاج إلى
> أول بناء في Android Studio.

## 📺 How to add a test playlist / كيف تضيف قائمة تجريبية

1. شغّل التطبيق على Android TV → من الشاشة الرئيسية اضغط **ADD PLAYLIST**.
2. اختر **Xtream Codes** وأدخل بيانات اشتراكك الخاص (Server URL + Username + Password)،
   أو اختر **M3U URL** والصق رابط قائمتك الخاصة (اختيارياً رابط EPG XMLTV).
3. أو اختر **M3U File** واختر ملف `.m3u` من التخزين.
4. اضغط **Save & Load Playlist** — ستظهر القنوات في LIVE TV، والأفلام/المسلسلات
   (من Xtream) في MOVIES / TV SERIES.
5. **CHANGE SERVER** يبدّل بين قوائم Xtream المحفوظة أو يضيف سيرفراً جديداً.
6. تاريخ الانتهاء في الشريط السفلي يأتي من `exp_date` في حساب Xtream عند توفره.

> ⚠️ لا تستخدم قوائم من مصادر غير موثوقة، ولا تشارك بيانات حسابك مع أحد.
> التطبيق لا يوفّر أي محتوى بنفسه.

## 📁 Project structure

```
ibo-player-android-tv/
├── settings.gradle.kts / build.gradle.kts / gradle.properties
├── app/build.gradle.kts
├── app/src/main/AndroidManifest.xml   # LEANBACK_LAUNCHER, touchscreen not required
├── app/src/main/java/com/libanon4k/tv/
│   ├── MainActivity.kt                # NavHost + PIN dialog for locked categories
│   ├── LibanonApp.kt                  # Coil ImageLoader
│   ├── data/model/Models.kt           # Playlist, Channel, VodItem, Episode, EpgProgramme…
│   ├── data/parser/M3uParser.kt       # M3U / M3U8 parser (unit-tested)
│   ├── data/parser/EpgParser.kt       # XMLTV EPG parser (unit-tested)
│   ├── data/network/XtreamApi.kt      # Xtream Codes player_api.php client
│   ├── data/db/AppDatabase.kt         # Room: playlists / favorites / continue-watching / locks
│   ├── data/repo/PlaylistRepository.kt# M3U + Xtream + EPG + Room in one place
│   ├── data/player/PlayerManager.kt   # ExoPlayer wrapper (audio/subs/aspect/resume)
│   ├── data/prefs/SettingsStore.kt    # Device ID/MAC, 7-day trial, theme, PIN
│   ├── ui/LibanonViewModel.kt         # Central state: playlists, content, expiry
│   ├── ui/navigation/NavGraph.kt      # Routes
│   ├── ui/theme/Theme.kt              # Libanon colors + 3 themes
│   ├── ui/components/LibanonComponents.kt  # Flag, logo, icons, PillButton, HomeCard
│   └── ui/screens/
│       ├── HomeScreen.kt              # ★ LIBANON 4K design (exact replica)
│       ├── DeviceScreen.kt            # Device ID / MAC / trial / activation
│       ├── AddPlaylistScreen.kt       # M3U URL / file / Xtream
│       ├── ChangeServerScreen.kt      # Switch Xtream server
│       ├── LiveTvScreen.kt            # Categories + channels + now-on EPG
│       ├── VodScreens.kt              # Movies/Series grid + search + details + episodes
│       ├── PlayerScreen.kt            # ExoPlayer + controls
│       ├── SettingsScreen.kt          # Themes, PIN, locked categories
│       └── CatchUpScreen.kt           # Last-24h EPG programmes
├── app/src/test/…/M3uParserTest.kt, EpgParserTest.kt
└── docs/home-design-reference.jpg     # Reference photo from the user
```

## ✅ Verification / التحقق

- ✅ File structure complete — كل الملفات المذكورة أعلاه موجودة.
- ✅ Static check: package `com.libanon4k.tv` متسق في كل الملفات، ولا توجد مراجع
  متبقية لـ `com.iboplayer.tv`.
- ✅ Unit tests for `M3uParser` و `EpgParser` موجودة (لم تُشغَّل هنا لعدم وجود JDK/SDK).
- ⚠️ **لم يُبنى المشروع بـ Gradle في هذا الجهاز** (لا يوجد Android SDK/Java) —
  أول بناء يجب أن يتم في Android Studio. الأخطاء المحتملة عند أول بناء تكون
  عادةً اختلاف إصدار Compose TV / Media3، ويمكن حلها بتحديث الإصدارات في
  `app/build.gradle.kts`.

## ⚠️ Known limitations / حدود معروفة

- **Catch-up playback is a stub:** الشاشة تعرض برامج آخر 24 ساعة من EPG، لكن
  التشغيل الفعلي يتطلب رابط archive من سيرفر Xtream (`get_simple_data_table` /
  `&action=get_short_epg` + رابط التسجيل) — غير منفّذ، والنقر على برنامج لا يفعل
  شيئاً حالياً.
- **Activation is a placeholder:** زر التفعيل يضبط `activated=true` محلياً فقط،
  بدون دفع أو تحقق من خادم.
- **MAC address is derived, not real:** Android 6+ يحجب MAC الحقيقي، لذلك
  المعروض MAC مشتق ثابت من Device ID (للعرض وربط القائمة فقط).
- **M3U VOD:** ملف M3U يعرض القنوات الحية فقط؛ الأفلام/المسلسلات تأتي من Xtream.
- **Recording / multiview:** غير منفّذة (مثل IBO Player الأصلي، لا يدعم التسجيل
  أو العرض المتعدد في هذا الإصدار).
- **Search screen route:** البحث مدمج داخل شبكة الأفلام/المسلسلات، ولا توجد
  شاشة بحث مستقلة.

## 📄 License

Private MVP for Nizar. The LIBANON 4K branding and reference image were
provided by the user. IBO Player is a trademark of its own developer;
this is an independent player implementation, not affiliated with IBO Player.

<!-- v1.2.2 speed build -->
<!-- retry -->
