# گزارش ممیزی 6.8.0

| مورد | وضعیت |
|---|---|
| کد Node.js | بررسی نحوی |
| تست‌های ایستا | اجرا |
| PostgreSQL runtime | اجرا نشده؛ Docker/psql در محیط ساخت موجود نیست |
| Compose production topology | آماده، نیازمند اجرای روی میزبان |
| Remotive / Arbeitnow | connector فید عمومی read-only پیاده‌سازی شد؛ تست زنده در این محیط انجام نشد |
| ProZ | connector رسمی member-gated پیاده‌سازی شد؛ بدون API key تست زنده ممکن نیست |
| Upwork | نیازمند مجوز کتبی تجاری؛ اتصال فعال ادعا نمی‌شود |
| Fiverr | نیازمند تأیید اپ و OAuth؛ فید عمومی jobs ادعا نمی‌شود |
| AI | adapter اختیاری OpenAI-compatible + fallback قواعدی؛ بدون کلید AI در این محیط فقط fallback |
| APK / Android UI | versionName به 6.8.0 ارتقا یافت؛ build و اتصال UI به backend تست نشده |

## ریسک‌ها و کارهای باقیمانده
- تنظیم `.env`، دامنه HTTPS، SMS/KYC/Stripe و کلیدهای AI روی سرور واقعی.
- تست restore backup و migration در staging.
- تکمیل OAuth callback و token refresh برای بازارهایی که مجوز می‌دهند.
- اتصال صفحه Android به API و نگهداری امن token در Android Keystore.
- تکمیل رسیدگی به refund/dispute/chargeback و بررسی حقوقی مدل کارگزاری قبل از پذیرش پول واقعی.
