# گزارش تغییرات و آزمون Crypto AI Hunter – نسخه 4.7.0

## پیاده‌سازی
- اضافه شدن بخش Crypto AI Hunter به صفحه Crypto Radar.
- جست‌وجوی on-demand و زمان‌بندی پس‌زمینه هر ۶ ساعت در GitHub Issues API عمومی برای issueهای باز با کلیدواژه‌های فرصت Web3/crypto/bounty.
- ذخیره محلی سرنخ‌های کشف‌شده برای نمایش در اجرای بعدی برنامه.
- نمایش عنوان، مخزن، نشانی منبع، تاریخ به‌روزرسانی و برچسب‌ها.
- تحلیل با هوش مصنوعی از طریق کلید OpenRouter ذخیره‌شده در Android Keystore.
- آماده‌سازی چک‌لیست فنی و پیش‌نویس گزارش برای وظایفی که کاربر مجاز به انجام آن‌هاست.
- عدم انجام خودکار claim، امضا، انتقال، پذیرش قرارداد یا ارسال گزارش.

## آزمون‌های افزوده‌شده
- CryptoHunterRulesTest.reviewPromptNeverAssumesPayment
- CryptoHunterRulesTest.taskPromptRequiresAuthorizationAndNoFabrication

## محدودیت آزمون محیط
- فایل‌های منبع و آزمون‌ها اضافه شده‌اند.
- در محیط ساخت فعلی Gradle و Gradle Wrapper و Android SDK قابل‌دسترس نبودند؛ بنابراین اجرای تست JUnit، کامپایل APK و نصب روی دستگاه انجام نشده است.
- اتصال زنده GitHub و OpenRouter در این محیط اجرا نشده است.
- GitHub Issues فقط سرنخ عمومی می‌دهد؛ وجود issue به معنی پاداش قطعی یا پرداخت نیست و API محدودیت نرخ دارد.
