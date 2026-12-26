# گزارش ممیزی سورس خوشبختی ۶.۷.۰

## موارد بررسی‌شده
- `node --check backend/src/server.js`: موفق
- parse فایل `backend/package.json`: موفق
- چهار آزمون ایستا با Node test runner: موفق
- بررسی وجود مسیرهای ثبت‌نام/OTP/ورود، سفارش، پیام‌رسانی، جذب B2B و بازارهای کار: موفق
- بررسی fail-closed پرداخت در نبود کلید Stripe و رد webhook با امضای نامعتبر: موفق
- بررسی محدودیت کمیسیون ۵ تا ۳۰ درصد و کلیدهای مالکیت/نقش در schema: موفق
- نسخه Android: versionCode 32 / versionName 6.7.0

## هنوز انجام نشده
- نصب وابستگی‌های npm، اجرای سرور با PostgreSQL واقعی، migration/SQL integration test
- Gradle Sync، کامپایل APK، JUnit و نصب/تست روی دستگاه
- استقرار در cloud، DNS/TLS و مانیتورینگ production
- اتصال و ارسال واقعی OTP، تأیید KYC توسط provider، Stripe live mode و تست webhook واقعی
- اتصال تجاری Upwork/Fiverr/ProZ؛ این‌ها نیازمند پذیرش partner/API و OAuth رسمی هستند
- اتصال UI اندروید به آدرس backend واقعی و نگهداری امن توکن در Android Keystore

## ملاحظات مهم
- جستجوی B2B با SerpAPI پیکربندی می‌شود؛ API قدیمی Bing Search که در ۱۱ اوت ۲۰۲۵ بازنشسته شد استفاده نشده است.
- Stripe Connect مسیر پرداخت marketplace است و تضمین escrow حقوقی یا مجوز فعالیت در همه کشورها نیست.
- KYC در حال حاضر دستی/وضعیت‌محور است؛ داده هویتی حساس نباید به این API فرستاده شود تا provider تأییدشده انتخاب و متصل شود.
- موتور تطبیق فقط پیشنهاددهنده است؛ تصمیم نهایی استخدام، قرارداد، پرداخت و حل اختلاف انسانی باقی می‌ماند.
