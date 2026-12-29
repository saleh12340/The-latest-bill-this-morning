# دليل الرفع والبناء والتوقيع الدائم على GitHub — فاتورة العزي

الحزمة الثابتة للتطبيق: `com.alazzi.invoice`  
اسم المفتاح (Key Alias) المطلوب داخل `app/build.gradle.kts`: **`upload`**

> **تحذير مهم جداً:**
> - **لا ترفع ملف `my-upload-key.jks` إلى GitHub أبداً** (تم حجبه تلقائياً في `.gitignore`).
> - **احتفظ بنسخة احتياطية آمنة من ملف `my-upload-key.jks` وكلمتي المرور** — فقدانه يعني عدم إمكانية تحديث النسخة المثبتة على الجوالات فوق النسخة السابقة دون حذف التطبيق (مما يحذف البيانات المحلية).
> - **لا تغيّر `applicationId` (`com.alazzi.invoice`) أو `keyAlias` (`upload`) أبداً.**

---

## 1) إنشاء مفتاح التوقيع الدائم (مرة واحدة فقط)

على الكمبيوتر (مع تثبيت Java)، نفّذ الأمر التالي:

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

## 2) تحويل المفتاح إلى نص Base64

- **Linux / macOS:**
  ```bash
  base64 -w 0 my-upload-key.jks > key.b64
  ```
- **Windows (PowerShell):**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Out-File -NoNewline key.b64
  ```

## 3) إضافة أسرار التوقيع داخل GitHub

افتح المستودع على GitHub → **Settings** → **Secrets and variables** → **Actions** → **New repository secret** وأضف الثلاثة التالية:

| اسم السر (Secret Name) | القيمة |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | كامل محتوى ملف `key.b64` |
| `STORE_PASSWORD` | كلمة مرور ملف Keystore |
| `KEY_PASSWORD` | كلمة مرور المفتاح (`upload`) |

*(احذف ملف `key.b64` المؤقت بعد النسخ).*

## 4) طريقة إصدار تحديث جديد يثبّت فوق النسخة السابقة بدون مسح البيانات

1. افتح `app/build.gradle.kts` وارفع رقم الإصدار:
   ```kotlin
   versionCode = 2      // كان 1 — يجب زيادته في كل تحديث
   versionName = "1.1"  // وصف الإصدار للمستخدم
   ```
2. ارفع التعديل إلى فرع `main` على GitHub.
3. افتح تبويب **Actions** على GitHub → آخر تشغيل لـ **Build Signed Android APK** → حمّل **`alazzi-invoice-release-apk`**.
4. ثبّت الـ APK الجديد مباشرة فوق التطبيق المثبت — **ستبقى جميع الفواتير والعملاء والأصناف والإعدادات محفوظة كما هي تماماً**.
