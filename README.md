# ديار – عقارات السودان (Android)

## الفكرة
- التطبيق يتثبت على الجوال مرة وحدة.
- شاشات التطبيق (ملف app/src/main/assets/index.html) تنرفع على GitHub Pages،
  والتطبيق يحمّلها من هناك كل ما ينفتح. أي تحديث ترفعه يوصل للجوال تلقائياً.
- بدون إنترنت: التطبيق يفتح النسخة المحفوظة داخله.

## أول مرة
1. سوّ حساب في github.com.
2. New repository باسم diyar، خلّه Public، واضغط Create.
3. اضغط "uploading an existing file" واسحب كل محتوى مجلد DiyarAndroid (مع مجلد .github)، ثم Commit changes.
4. Settings > Pages > Source: اختار GitHub Actions.
5. Actions > Build Diyar > Run workflow (أو يشتغل لحاله بعد الرفع).
6. بعد ما يخلص (علامة ✓ خضراء) افتح الـ run، وتحت Artifacts نزّل Diyar-APK، فك الضغط وثبّت app-debug.apk على الجوال.

## كل تحديث
- ارفع ملف index.html الجديد مكان القديم في app/src/main/assets ثم Commit.
- بعد دقيقتين افتح التطبيق في الجوال – التحديث موجود. ما تحتاج تثبيت جديد.
- تحتاج APK جديد فقط إذا تغيّرت ملفات Kotlin أو الأيقونة.

## Android Studio (اختياري)
افتح المجلد في Android Studio واضغط Run. بدون webUrl التطبيق يستخدم النسخة اللي داخله.
