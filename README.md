# Banner (`com.symo.banner`)

تطبيق أندرويد أصلي بـ Kotlin و Jetpack Compose (Material 3) لتجميع وتنسيق لقطات الشاشة في بنرات احترافية للمتاجر مع دعم القص الفردي والجماعي، وإضافة النصوص والأسعار، وحفظ المشاريع محلياً.

---

## التشغيل محلياً (Android Studio)

1. افتح المشروع في **Android Studio** (JDK 21).
2. تأكد من وجود ملف `debug.keystore` في جذر المشروع (أو فك تشفيره من `debug.keystore.base64` عبر `base64 -d debug.keystore.base64 > debug.keystore`).
3. قم بمزامنة Gradle وتشغيل التطبيق على المحاكي أو جهاز حقيقي.

---

## التشغيل عبر GitHub Actions

المشروع مجهز بملف Workflow جاهز في `.github/workflows/android.yml`:

### 1. البناء التجريبي والاختبارات (تلقائي)
* يعمل تلقائياً عند كل `push` أو `pull_request` على فرع `main` أو `master`، أو يدوياً من تبويب **Actions ← Android CI & Build ← Run workflow**.
* يقوم بتشغيل اختبارات الوحدة وبناء ملف **`app-debug.apk`** ورفعه في قسم **Artifacts** للتحميل المباشر.

### 2. بناء نسخة الإصدار الموقّعة (`Release APK / AAB`)
لتفعيل بناء نسخة الـ Release عبر GitHub Actions (باستخدام `keyAlias = upload`):
1. اذهب في المستودع على GitHub إلى: **Settings ← Secrets and variables ← Actions ← New repository secret**.
2. أضف الأسرار الثلاثة التالية:
   * `KEYSTORE_BASE64`: محتوى ملف مفتاح التوقيع `.jks` محوّلاً إلى Base64.
   * `STORE_PASSWORD`: كلمة مرور مخزن المفاتيح (Keystore password).
   * `KEY_PASSWORD`: كلمة مرور المفتاح (`upload`).
3. من تبويب **Actions ← Android CI & Build ← Run workflow** اختر `release` أو `both`، وبعد اكتمال التشغيل ستجد ملفات `.apk` و `.aab` في قسم **Artifacts**.
