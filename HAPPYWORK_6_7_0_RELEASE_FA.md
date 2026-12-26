# خوشبختی ۶.۷.۰ — موتور جذب مشتری و زیرساخت بنگاه

## اضافه‌شده در سورس
- Backend مستقل Node.js/PostgreSQL با Docker Compose و schema اولیه
- ثبت‌نام مشتری/متخصص، OTP پیامکی، JWT، نقش‌ها و پروفایل‌ها
- سفارش‌ها، درخواست همکاری متخصص، تطبیق اولیه، تأیید دوطرفه و گردش وضعیت
- پیام‌رسانی سفارش با REST و Socket.IO
- موتور کشف مشتری B2B با provider قابل تنظیم SerpAPI، ذخیره سرنخ و امتیازدهی قاعده‌محور، پیش‌نویس ارتباط
- فید عمومی فرصت‌های Remotive و Arbeitnow
- اسکلت Stripe Connect: onboarding مجری، ایجاد PaymentIntent، webhook امضاشده و انتقال پس از پذیرش مشتری
- API client اندروید برای ثبت‌نام، ورود، سفارش‌ها، پیام و فید فرصت‌ها
- افزایش versionCode به 32 و versionName به 6.7.0

## مواردی که هنوز اتصال واقعی می‌خواهند
SMS، SerpAPI، Stripe Connect، KYC provider، API/Partner approval بازارهای Upwork/Fiverr/ProZ، دامنه و سرور production. بدون کلیدها و تأیید حساب‌های تجاری، این سرویس‌ها روشن نمی‌شوند.

## تست انجام‌شده
- بررسی syntax فایل سرور با `node --check`
- بررسی JSON فایل package
- بررسی ساختار آرشیو ZIP
- کامپایل Gradle/Android، اجرای تست JUnit، تست واقعی PostgreSQL، Stripe webhook و نصب APK انجام نشده است؛ محیط Android SDK/Gradle و حساب‌های provider در دسترس نبود.
