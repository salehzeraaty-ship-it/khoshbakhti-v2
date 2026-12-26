# خوشبختی 6.8.0 — PostgreSQL و AI Marketplace Engine

## افزوده‌شده
- PostgreSQL 16 با Docker Compose، volume پایدار، healthcheck و شبکه داخلی.
- health endpoint شامل نام دیتابیس و نسخه PostgreSQL.
- جدول پایدار marketplace_opportunities با deduplication، source URL، tags، score و زمان آخرین مشاهده.
- connector برای Remotive، Arbeitnow و ProZ member-gated API؛ فید Remotive با فاصله حداقل ۶ ساعت (حداکثر ۴ بار در روز) محدود شده است.
- امتیازدهی AI از طریق endpoint سازگار با OpenAI Chat Completions، با fallback قواعدی و توضیح امتیاز.
- API همگام‌سازی مدیر و API خواندن فرصت‌های ذخیره‌شده.
- گزارش وضعیت اتصال‌ها بدون ادعای اتصال تأییدنشده به Upwork/Fiverr.
- اسکریپت پشتیبان‌گیری PostgreSQL.

## محدودیت واقعی این محیط
Docker، PostgreSQL client/server و Android SDK/Gradle در محیط ساخت حاضر نصب نیستند؛ بنابراین PostgreSQL واقعی در این محیط اجرا نشده و سرور deploy نشده است. فایل Compose برای اجرای واقعی روی میزبان Docker آماده شده، اما اجرای runtime پس از انتقال به میزبان لازم است.

اتصال Remotive/Arbeitnow از فیدهای عمومی read-only است. ProZ نیازمند API key و دسترسی عضویت معتبر است. Upwork commercial API requires prior written partner permission. Fiverr requires approved OAuth app; API credentials alone do not provide a global jobs feed. هیچ کلید یا مجوزی از طرف کاربر دریافت نشده است.

## بررسی‌های انجام‌شده
- Node.js syntax checks
- package.json parse
- Node built-in static tests
- Compose YAML parse when parser available
- ZIP integrity

این‌ها جایگزین تست اتصال زنده PostgreSQL، تست با کلیدهای ارائه‌دهنده، تست پرداخت یا ساخت APK نیستند.
