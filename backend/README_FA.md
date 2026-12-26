# سرور مرکزی بنگاه هوشمند خوشبختی — 6.7.0

این پوشه یک Backend قابل استقرار برای MVP بنگاه دورکاری است؛ صرفاً کد سرور است و هنوز روی دامنه عمومی deploy نشده است.

## معماری
- Node.js 20 + Express + PostgreSQL 16
- JWT با عمر ۱۲ ساعت، رمز عبور bcrypt، محدودسازی نرخ، Helmet و CORS allow-list
- OTP پیامکی از طریق درگاه SMS سازگار با JSON (تنظیمات در `.env`)
- نقش‌های client / worker / admin، پروفایل شرکت و متخصص، وضعیت KYC
- سفارش، درخواست همکاری، پیشنهاد مجری، پیام‌های REST و Socket.IO
- کشف مشتری B2B از طریق SerpAPI (فقط نتایج عمومی و لینک منبع؛ بدون خزش سایت یا ارسال خودکار پیام)
- فیدهای عمومی Remotive و Arbeitnow برای کشف فرصت؛ فقط read-only
- Stripe Connect برای پرداخت marketplace و انتقال پس از پذیرش تحویل؛ این سرویس «حساب امانی حقوقی» نیست.
- رویدادهای audit برای عملیات مهم

## راه‌اندازی محلی/سرور
1. Node.js 20 و Docker نصب کنید.
2. از `.env.example` یک `.env` بسازید.
3. `DB_PASSWORD` قوی، `JWT_SECRET` و `OTP_SECRET` تصادفی حداقل ۶۴ کاراکتری بسازید؛ کلیدها را در Git قرار ندهید.
4. آدرس عمومی HTTPS و `CORS_ORIGINS` را تنظیم کنید.
5. برای ارسال OTP، `SMS_API_URL` و `SMS_API_TOKEN` درگاه مجاز پیامک را تنظیم کنید.
6. برای کشف B2B، `SERPAPI_KEY` معتبر تنظیم کنید. موتور Bing Search API در اوت ۲۰۲۵ بازنشسته شده و در این نسخه استفاده نشده است.
7. برای پرداخت، حساب پلتفرم Stripe، فعال‌سازی Connect برای کشورهای هدف، `STRIPE_SECRET_KEY`، `STRIPE_WEBHOOK_SECRET` و URLهای بازگشت را تنظیم کنید.
8. `docker compose up -d --build` را از همین پوشه اجرا کنید. API روی localhost:8080 در دسترس است؛ آن را فقط پشت reverse proxy با TLS منتشر کنید.
9. اولین کاربر را ثبت و شماره‌اش را با OTP تأیید کنید؛ سپس با همان حساب و `ADMIN_BOOTSTRAP_TOKEN` یک بار endpoint `/api/v1/admin/bootstrap` را اجرا کنید. توکن bootstrap را فوراً از محیط حذف کنید.

## مسیرهای اصلی API
- `POST /api/v1/auth/register`, `/auth/verify-phone`, `/auth/login`
- `PUT /api/v1/profile/client`, `PUT /api/v1/profile/worker`
- `POST /api/v1/kyc/start`, `PATCH /api/v1/admin/users/:id/kyc`
- `POST /api/v1/orders`, `GET /api/v1/orders`
- `GET /api/v1/orders/:id/candidates`, `POST /api/v1/orders/:id/apply`, `GET /api/v1/orders/:id/applications`
- `POST /api/v1/orders/:id/match`, `POST /api/v1/orders/:id/worker-accept`, `POST /api/v1/orders/:id/status`
- `GET/POST /api/v1/orders/:id/messages` و Socket.IO eventهای `join-order`, `send-message`
- `POST /api/v1/hunter/search`, `GET /api/v1/hunter/leads`, `POST /api/v1/hunter/leads/:id/outreach-draft`
- `GET /api/v1/marketplaces/jobs`, `GET /api/v1/marketplaces/connections`
- `POST /api/v1/payments/connect/onboard`, `POST /api/v1/payments/intent`, `POST /api/v1/payments/release`, `POST /api/v1/payments/stripe/webhook`

## محدودیت‌های اتصال بیرونی
- ثبت‌نام ابری و OTP فقط پس از تهیه درگاه SMS واقعی کار می‌کند.
- KYC در حال حاضر وضعیت‌محور و بررسی دستی است؛ provider احراز هویت متصل نشده. مدارک هویتی را به این سرور ارسال نکنید.
- Stripe Connect به حساب تجاری تأییدشده، فعال بودن کشور/نوع کسب‌وکار، onboarding مجری و webhook نیاز دارد. قبل از فعال‌سازی باید flow مالیاتی، refund، chargeback، dispute و زمان‌بندی انتقال بررسی شود. این پیاده‌سازی تضمین‌کننده نگهداری امانی یا مجاز بودن در همه کشورها نیست.
- Upwork / Fiverr / ProZ فقط در فهرست وضعیت آمده‌اند. اتصال تجاری واقعی منوط به پذیرش درخواست API/Partner و دریافت OAuth/توکن رسمی است. از scraping، ربات ورود یا ذخیره رمز حساب کاربران استفاده نمی‌شود.
- Remotive و Arbeitnow فقط فید عمومی آگهی‌اند؛ این به معنی اتصال حساب تجاری یا امکان ارسال درخواست نیست.
- موتور جذب مشتری از SerpAPI و نتایج عمومی استفاده می‌کند. امتیاز فعلی rule-based است، نه ارزیابی قطعی AI؛ پیش‌نویس ارتباط نیازمند بازبینی انسانی است.

## ترتیب گردش کار
مشتری سفارش را ثبت می‌کند ← متخصص درخواست/پیشنهاد می‌دهد ← مشتری مجری را پیشنهاد می‌کند ← متخصص می‌پذیرد ← مشتری پرداخت را از طریق Stripe تأیید می‌کند ← webhook پرداخت موفق را ثبت می‌کند ← پروژه فعال و اجرا می‌شود ← متخصص تحویل می‌دهد ← مشتری تحویل را می‌پذیرد ← انتقال به حساب متصل مجری اجرا می‌شود. اختلاف و بازپرداخت هنوز به سیاست و ابزار رسمی provider نیاز دارد.

## امنیت و حریم خصوصی
- HTTPS اجباری؛ secrets فقط در secret manager محیط production.
- دسترسی JWT و کنترل مالکیت سفارش؛ نرخ محدود برای auth و API.
- مدارک KYC و داده‌های بانکی نباید در این API ذخیره شوند؛ فقط provider مرجع باشد.
- قبل از production، تست نفوذ، backup رمزگذاری‌شده، سیاست حذف داده، GDPR notice/DPA، retention، incident response، مالیات/VAT و قراردادهای مشتری/مجری لازم است.

## نسخه 6.8.0 — اجرای PostgreSQL و موتور فرصت‌های بازار کار

### اجرای واقعی پایگاه‌داده روی سرور دارای Docker

1. Docker Engine و Docker Compose Plugin را نصب کنید.
2. در پوشه `backend` دستور `./start.sh` را اجرا کنید. این اسکریپت `.env` می‌سازد، رمزهای تصادفی سرور را تولید می‌کند و PostgreSQL و API را بالا می‌آورد.
3. مقادیر `PUBLIC_BASE_URL` و `CORS_ORIGINS` را با دامنه واقعی HTTPS خود در `.env` جایگزین و سرویس را با `docker compose up -d` بازراه‌اندازی کنید.
4. وضعیت: `docker compose ps` و سپس `curl http://127.0.0.1:8080/health`
5. گزارش لاگ: `docker compose logs -f api db`
6. فایل `.env` را محرمانه نگه دارید؛ حاوی کلیدها و رمزهای سرور است.

PostgreSQL 16 در volume پایدار `happywork_pg` اجرا می‌شود، به اینترنت پورت مستقیم ندارد و API فقط پس از healthy شدن دیتابیس بالا می‌آید. schema به شکل idempotent هنگام شروع API ایجاد/تکمیل می‌شود. برای نسخه‌های بعدی تغییرات ساختاری، migration جداگانه اضافه کنید و قبل از ارتقا backup بگیرید.

پشتیبان‌گیری: از پوشه `backend` دستور `./backup-postgres.sh` را اجرا کنید. فایل خروجی در `backend/backups` ذخیره می‌شود. بازیابی باید ابتدا روی محیط staging تمرین شود.

### بازارهای کار و امتیازدهی AI

- Remotive و Arbeitnow: فید عمومی فقط‌خواندنی؛ آگهی‌ها با لینک منبع نگهداری می‌شوند.
- ProZ: جست‌وجوی فرصت‌های اعضا با API رسمی و کلید ProZ؛ کلید فقط در `.env` سرور قرار می‌گیرد و دسترسی وابسته به نوع عضویت/مجوز ProZ است.
- Upwork: ادغام تجاری فقط پس از مجوز کتبی شریک تجاری Upwork؛ کلید API معمولی لزوماً مجوز استفاده تجاری نیست.
- Fiverr: برنامه OAuth باید توسط Fiverr تأیید شود؛ داشتن client credentials به معنی دسترسی به فید عمومی همه سفارش‌ها نیست.

برای امتیازدهی مدل زبانی، `AI_API_URL` (سازگار با قالب OpenAI Chat Completions)، `AI_API_KEY` و `AI_MODEL` را روی سرور تنظیم کنید. اگر تنظیم نشده باشد، موتور امتیازدهی شفاف مبتنی بر قواعد اجرا می‌شود. امتیاز AI صرفاً پیشنهاد ارتباط/تناسب است و تصمیم استخدامی یا تضمین کیفیت نیست.

مسیرهای مدیریتی:
- `GET /api/v1/marketplaces/connections` — وضعیت واقعی پیکربندی اتصال‌ها.
- `POST /api/v1/marketplaces/sync` — همگام‌سازی و امتیازدهی فرصت‌ها (نیازمند نقش admin؛ بدنه اختیاری شامل `skills` و `languages`).
- `GET /api/v1/marketplaces/jobs?limit=50` — فهرست ذخیره‌شده در PostgreSQL.

هیچ رمز حساب بازار کار جمع‌آوری نمی‌شود؛ ارسال درخواست، پیام، پذیرش قرارداد یا پرداخت خودکار نیست. شرایط هر بازار و لینک منبع باید رعایت شود. Remotive الزام attribution و محدودیت نرخ دارد؛ فید عمومی آن را بیش از چهار بار در روز فراخوانی نکنید.
