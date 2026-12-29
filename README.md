<div align="center">

<img src="assets/ic_launcher_art.png" alt="FreeMovie Remote Logo" width="136" />

# FreeMovie Remote — ریموت فیری مووی

**کنترلر هوشمند، سریع و متن‌باز اندروید برای [FreeMovie TV](https://github.com/FreeMovieIR/freemovie-android-tv) روی شبکه محلی (Wi-Fi)**

**بدون حساب کاربری · بدون تبلیغات · بدون سرور واسط · همیشه رایگان**

[![Release](https://img.shields.io/github/v/release/FreeMovieIR/freemovie-android-tv-remote?style=flat-square&color=f59e0b&label=Release)](https://github.com/FreeMovieIR/freemovie-android-tv-remote/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-fbbf24.svg?style=flat-square)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%E2%80%9334)-1e293b.svg?style=flat-square)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2%20%7C%20Compose-334155.svg?style=flat-square)](app/build.gradle.kts)

[**دانلود آخرین نسخه APK**](https://github.com/FreeMovieIR/freemovie-android-tv-remote/releases/latest) · [**اپلیکیشن تلویزیون (FreeMovie TV)**](https://github.com/FreeMovieIR/freemovie-android-tv) · [**وب‌سایت فیری مووی**](https://freemovieir.github.io/) · [**گزارش باگ**](https://github.com/FreeMovieIR/freemovie-android-tv-remote/issues)

</div>

---

## معرفی کوتاه

**FreeMovie Remote** گوشی شما را به یک ریموت حرفه‌ای برای کنترل **FreeMovie TV** روی تلویزیون هوشمند یا اندروید باکس تبدیل می‌کند. تمام ارتباط‌ها به‌صورت مستقیم و امن در همان شبکه Wi-Fi انجام می‌شود — بدون نیاز به اینترنت، بدون حساب کاربری و با تاخیر نزدیک به صفر.

---

## امکانات نسخه `v0.2.0`

| دسته‌بندی | امکانات |
|---|---|
| **اتصال سریع و چنددستگاهی** | اسکن **QR کد** تلویزیون · کشف خودکار در شبکه محلی (`mDNS / _freemovie._tcp.`) · ورود دستی IP و PIN شش‌رقمی · مدیریت و جابه‌جایی بین **چند تلویزیون (Multi-TV)** |
| **ناوبری و تایپ** | **D-Pad کلیدی** با لرزش لمسی · حالت **تاچ‌پد** با ژست Swipe و ضربه · تایپ سریع فارسی/انگلیسی · **جستجوی صوتی** |
| **کنترل حرفه‌ای پخش‌کننده** | اسلایدر دقیق عقب/جلو · پرش `±۱۰` و `±۳۰` ثانیه · رد کردن تیتراژ (`+۸۵` ثانیه) · کنترل سرعت پخش (`0.75x` تا `2.0x`) · قسمت قبل/بعد · **تایمر خواب** · نسبت تصویر · نشانک (Bookmark) · پنل X-Ray |
| **زیرنویس و صدا** | روشن/خاموش و تنظیم تاخیر زیرنویس (`±۰.۲۵s`) · **آپلود زیرنویس مستقیم از گوشی به تلویزیون** · کنترل صدا و Mute · **گوش دادن خصوصی (Private Listening)** از طریق گوشی |
| **کاوش و Cast** | مرور ترندها و جستجو در کاتالوگ از طریق خود تلویزیون (بدون نیاز به API Key روی گوشی) · انتخاب کیفیت (`1080p` / `720p`) یا قسمت سریال و پخش فوری روی TV |
| **دسترسی سریع اندروید** | **ویجت صفحه اصلی (Home Widget)** · **تایل تنظیمات سریع (Quick Settings Tile)** · **نوتیفیکیشن کنترل پخش** · **حالت OLED مشکی خالص** · **قفل لمس (Touch Lock)** |

---

## نحوه ارتباط با تلویزیون

```mermaid
flowchart LR
    Phone["گوشی اندروید<br/>(FreeMovie Remote)"]
    Net["شبکه محلی Wi-Fi<br/>mDNS · HTTP/JSON · Port 8765"]
    TV["تلویزیون / اندروید باکس<br/>(FreeMovie TV)"]

    Phone <-->|"X-FM-Token · PIN/QR"| Net
    Net <-->|"فرمان‌ها، وضعیت پخش،<br/>کاتالوگ و زیرنویس"| TV
```

> هیچ داده‌ای از گوشی به سرور خارجی ارسال نمی‌شود. تمام درخواست‌ها مستقیماً بین گوشی و IP محلی تلویزیون جابه‌جا می‌شوند.

---

## نصب و راه‌اندازی در ۳ قدم

1. **نصب اپ‌ها:**
   - آخرین نسخه [FreeMovie TV](https://github.com/FreeMovieIR/freemovie-android-tv/releases/latest) را روی تلویزیون/اندروید باکس نصب کنید.
   - آخرین نسخه [FreeMovie Remote](https://github.com/FreeMovieIR/freemovie-android-tv-remote/releases/latest) (`freemovie-remote-v0.2.0.apk`) را روی گوشی اندروید نصب کنید.
2. **اتصال به یک Wi-Fi:** گوشی و تلویزیون باید به یک مودم/شبکه محلی متصل باشند.
3. **جفت‌سازی (Pair):** در تلویزیون وارد **تنظیمات ← ریموت گوشی** شوید، سپس در اپ ریموت روی **اسکن QR کد** بزنید (یا کد ۶ رقمی را دستی وارد کنید).

---

## ساختار پروژه

```text
freemovie-android-tv-remote/
├── assets/
│   └── ic_launcher_art.png        # لوگوی رسمی FreeMovie Remote (1024×1024)
└── app/src/main/
    ├── java/ir/freemovie/remote/
    │   ├── MainActivity.kt        # ناوبری ۴ تب (ریموت، پخش‌کننده، کاوش، اتصال)
    │   ├── RemoteViewModel.kt     # وضعیت اتصال، Polling زنده و اجرای فرمان‌ها
    │   ├── data/
    │   │   ├── RemoteClient.kt            # کلاینت HTTP/JSON محلی با X-FM-Token
    │   │   ├── RemoteModels.kt            # قراردادهای پروتکل v1/v2
    │   │   ├── RemoteStorage.kt           # ذخیره چند تلویزیون و تنظیمات (OLED و...)
    │   │   ├── TvDiscovery.kt             # کشف خودکار mDNS / NSD
    │   │   ├── PrivateListeningEngine.kt  # پخش صدای خصوصی روی گوشی
    │   │   ├── UpdateChecker.kt           # بررسی نسخه جدید از GitHub Releases
    │   │   └── RemoteFormatters.kt        # فرمت زمان، اعتبارسنجی PIN و ژست‌ها
    │   ├── widget/                # ویجت صفحه اصلی و Quick Settings Tile
    │   └── ui/
    │       ├── theme/Theme.kt     # پالت Slate/Amber + فونت Vazirmatn + حالت OLED
    │       └── screens/           # Remote, Player, Discover, Connect
    └── res/
        ├── drawable/              # بک‌گراند و مونوکروم آیکون، ویجت و تایل
        ├── mipmap-*/              # آیکون‌های Adaptive و Legacy در تمام چگالی‌ها
        ├── layout/                # چیدمان ویجت صفحه اصلی
        └── font/                  # فونت باندل‌شده Vazirmatn
```

---

## بیلد و تست از سورس

### پیش‌نیازها
- JDK 17
- Android SDK (`compileSdk 36`, `targetSdk 34`, `minSdk 24`)
- Gradle 9.5+

### دستورات
```bash
# اجرای تست‌های واحد و ساخت APK دیباگ
gradle :app:testDebugUnitTest :app:assembleDebug --no-daemon

# نصب روی گوشی متصل به ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## رفع اشکال سریع

| مشکل | راه‌حل |
|---|---|
| تلویزیون در جستجوی خودکار پیدا نمی‌شود | مطمئن شوید هر دو دستگاه به یک Wi-Fi متصل‌اند و **Client Isolation** روی مودم خاموش است؛ همچنین می‌توانید از **اسکن QR کد** یا ورود دستی IP استفاده کنید. |
| خطای کد ۶ رقمی نادرست | در تنظیمات تلویزیون، صفحه **ریموت گوشی** را باز نگه دارید و آخرین کد نمایش‌داده‌شده را وارد کنید. |
| پس از آپدیت اپ نصب نمی‌شود | اگر نسخه قبلی با کلید متفاوتی نصب شده بود، ابتدا نسخه قبلی را حذف و سپس APK جدید را نصب کنید. |

---

## اکوسیستم FreeMovieIR

- **وب‌سایت اصلی:** [freemovieir.github.io](https://freemovieir.github.io/)
- **اپلیکیشن Android TV:** [FreeMovieIR/freemovie-android-tv](https://github.com/FreeMovieIR/freemovie-android-tv)
- **مخزن وب‌سایت:** [FreeMovieIR/freemovieir.github.io](https://github.com/FreeMovieIR/freemovieir.github.io)
- **سازمان گیت‌هاب:** [github.com/FreeMovieIR](https://github.com/FreeMovieIR)

---

## مجوز

این پروژه تحت مجوز [MIT](LICENSE) منتشر شده است.
