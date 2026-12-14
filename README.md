# HIRADIA (هیرادیا) — Science Deck AI

> **Turn Knowledge Into Visual Science**  
> Native Android Application (`com.hiradia.academic.iafaly`) • v1.0.11

---

## معرفی فارسی (Persian Introduction)

**هیرادیا (HIRADIA)** یک اپلیکیشن تخصصی اندروید برای تبدیل اسناد دانشگاهی و علمی (PDF، DOCX و تصویر صفحات کتاب تا ۷۰ صفحه) به جزوه‌ها و فایل‌های PDF آکادمیک با پشتیبانی کامل از زبان فارسی راست‌به‌چپ (RTL)، فونت **Vazirmatn**، بیش از ۵۴ قالب نمودار و اینفوگرافیک علمی، ابزارهای برش و جایگزینی تصویر و مدیریت چندپروژه‌ای است.

امکانات کلیدی هیرادیا در نسخه ۱.۰.۱۱:
- **استخر هوشمند چند کلید API با اولویت و پیش‌فرض آماده**: پشتیبانی از اولویت‌بندی ترتیبی (`1, 2, 3...`)، چرخش چرخشی و پردازش هم‌زمان کنترل‌شده همراه با پیش‌فرض‌های یک‌ضربه‌ای «پایدار و اقتصادی»، «سرعت بالا» و «ضدقطعی و مقاوم» روی مدل پیش‌فرض `gemini-3.5-flash-lite`.
- **پردازش تا ۷۰ صفحه با ازسرگیری خودکار**: ذخیره پایدار پیشرفت هر مرحله (تحلیل، جستجوی وب، بسته‌های PDF و تصاویر) در Checkpoint و ادامه خودکار هنگام محدودیت سهمیه یا قطعی اینترنت.
- **مدیریت چندپروژه‌ای سریع و بدون لگ**: تعریف پروژه‌های مجزا، مشاهده حجم اشغالی هر پروژه روی دیسک، تغییر نام و بازگشت فوری به پروژه‌های قبلی.
- **کارگاه PDF با ۵۴ قالب بصری و ابزار تصویر**: تولید نمودارها و اینفوگرافیک‌های علمی، جستجوی علمی وب/ویکی‌پدیا، برش دقیق تصاویر صفحات منبع، حذف خودکار حاشیه و جایگزینی از گالری.

---

## Architecture & Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3 (Botanical Green, Warm Beige, Antique Gold)
- **Typography**: Bundled `Vazirmatn`, `Playfair Display`, `Plus Jakarta Sans`, `JetBrains Mono`
- **AI & Key Routing**: Direct Gemini REST API Pool encrypted at rest via **Android Keystore (AES-256-GCM)**, supporting `gemini-3.5-flash-lite` default and full multi-model fallback chains
- **Background & Resilience**: Android `dataSync` `AnalysisForegroundService` + atomic `AnalysisCheckpointStore` + Room (`projects`, `export_records`) + Jetpack DataStore Preferences
- **Document Extraction**: Android `PdfRenderer` (up to 70 pages per document), OpenXML `ZipInputStream` + `XmlPullParser` for DOCX, local `ImageToolProcessor` (crop, auto-trim, clarity lift)
- **Export Engine**:
  - `PdfExporter`: Android `PdfDocument` + `StaticLayout` + `PdfCompressor` with `Vazirmatn` RTL shaping, 54+ vector charts/infographics, and automatic compression

---

## Build & Release Instructions

1. Ensure JDK 17+ and Android SDK (API 36) are configured (`ANDROID_SDK_ROOT`).
2. Build the Debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. Run JVM unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
   ```
4. GitHub Actions automatically reads `versionName` from `app/build.gradle.kts`, runs tests, and publishes `HIRADIA-v1.0.11.apk`.
