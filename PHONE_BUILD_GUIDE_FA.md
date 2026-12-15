# راهنمای ساخت APK با گوشی اندرویدی و GitHub Actions

## مشخصات همین سورس
- نام پروژه: AFRAND GAMES
- شناسه بسته فعلی: `ir.afrandsazeh.games`
- حداقل اندروید: API 24 (Android 7)
- نسخه: 1.0 (versionCode 1)

> توجه: شناسه فعلی این ZIP برابر `ir.afrandsazeh.games` است و با `ir.afrand.games` متفاوت است. اگر نسخه‌ای با شناسه دوم قبلاً منتشر شده، این دو برنامه از دید اندروید جدا هستند. پیش از انتشار نهایی شناسه را قطعی کنید.

## ۱) بارگذاری سورس در GitHub
1. این ZIP را روی گوشی استخراج کنید.
2. وارد پوشه `AFRAND-GAMES` شوید؛ محتویات داخل این پوشه را در ریشه یک مخزن GitHub با شاخه `main` بارگذاری کنید. خود ZIP را به‌عنوان یک فایل تکی در مخزن نگذارید.
3. مطمئن شوید فایل `.github/workflows/android-build.yml` هم بارگذاری شده باشد.
4. در مخزن GitHub، تب **Actions** را باز کنید و workflow با نام **Android CI** را انتخاب کنید.
5. برای ساخت آزمایشی، **Run workflow** را اجرا کنید.
6. پس از پایان موفق، وارد اجرای workflow شوید و از **Artifacts** فایل `afrand-games-debug-apk` را دانلود کنید. ZIP آرتیفکت را استخراج و APK را روی گوشی آزمایش کنید. Debug APK برای انتشار عمومی نهایی توصیه نمی‌شود.

## ۲) ساخت کلید امضای خصوصی (یک‌بار)
در Termux با OpenJDK نصب‌شده اجرا کنید:

```bash
keytool -genkeypair -v -keystore afrand-games-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

رمز keystore و رمز کلید را خودتان تعیین و در جای امن آفلاین نگهداری کنید. فایل JKS را هرگز در GitHub، ZIP عمومی یا چت قرار ندهید. از فایل JKS چند نسخه پشتیبان امن داشته باشید.

برای تولید متن Base64 در Termux:

```bash
base64 -w 0 afrand-games-upload.jks
```

## ۳) ثبت GitHub Actions Secrets
در مخزن بروید به:
**Settings → Secrets and variables → Actions → New repository secret**

چهار Secret جداگانه بسازید:
- `KEYSTORE_BASE64`: تمام خروجی دستور Base64
- `STORE_PASSWORD`: رمز keystore
- `KEY_ALIAS`: دقیقاً `upload`
- `KEY_PASSWORD`: رمز کلید

هیچ‌کدام از این مقادیر را در فایل‌های پروژه یا پیام برای دیگران ارسال نکنید.

## ۴) ساخت نسخه امضاشده
1. در GitHub به **Actions → Android CI → Run workflow** بروید.
2. پس از موفقیت، Artifacts را باز کنید.
3. فایل `afrand-games-release-apk` را دانلود و از ZIP خارج کنید. این APK با کلید خصوصی شما امضا شده است.
4. قبل از انتشار عمومی، نصب و اجرای همه بازی‌ها، ذخیره‌سازی، زبان فارسی/انگلیسی و عملکرد آفلاین/آنلاین را روی گوشی واقعی بررسی کنید.

## نکات امنیتی
- فایل JKS و رمزها را هرگز commit یا عمومی نکنید.
- اگر کلید امضا را گم کنید، انتشار به‌روزرسانی برای همان شناسه برنامه ممکن است دشوار یا ناممکن شود.
- لینک GitHub Releases برای توزیع عمومی است؛ فایل APK را فقط پس از آزمایش نسخه Release منتشر کنید.
