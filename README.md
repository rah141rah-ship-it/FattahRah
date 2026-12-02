# فتاح‌راه | FATTAH RAH

**مرجع مستند قوانین و مقررات راه، راهداری و حمل‌ونقل جاده‌ای ایران**

شعار: دانش راه، قانون راه، ایمنی راه  
طراح و صاحب ایده: مهدی فتاحی

## هدف و اصول حقوقی

فتاح‌راه برای گردآوری، طبقه‌بندی، جست‌وجو، بازبینی و انتشار اسناد حقوقی و فنی حوزه راه طراحی می‌شود.

- هر سند باید شناسنامه، مرجع صادرکننده و منبع قابل بررسی داشته باشد.
- وضعیت اعتبار حقوقی از وضعیت گردش‌کار داخلی جداست.
- متن OCRشده یا ناقص پیش از بازبینی نباید منتشر شود.
- نسخه‌های قبلی و تاریخچه اصلاحات حفظ می‌شوند.
- پاسخ‌های هوشمند آتی باید به سند و ماده مشخص استناد کنند.
- هیچ سند نمونه یا ساختگی به‌عنوان قانون معتبر معرفی نمی‌شود.

## اجزای سامانه

### وب‌اپ عمومی — `public-web/`
- رابط فارسی، راست‌چین و واکنش‌گرا
- فهرست، جست‌وجو و شناسنامه اسناد منتشرشده
- PWA قابل نصب
- ذخیره خودکار پوسته و داده‌های عمومی مشاهده‌شده
- ذخیره انتخابی PDF برای مطالعه آفلاین، با امکان بازکردن و حذف نسخه محلی

### پنل مدیریت — `admin-web/`
- ورود OIDC با Authorization Code + PKCE
- ثبت سند و نسخه جدید
- بارگذاری PDF برای پیش‌نویس
- مشاهده وضعیت پردازش OCR
- ارسال برای بازبینی، تأیید/رد و انتشار

### Backend — `backend/`
- Node.js 22، Fastify و PostgreSQL
- API عمومی و مدیریتی
- احراز هویت JWT/OIDC و نقش‌های editor/reviewer/publisher/admin
- نسخه‌بندی و ثبت رویدادهای ممیزی
- ذخیره امن PDF، تشخیص تکراری با SHA-256 و کنترل دسترسی فایل‌های پیش‌نویس
- استخراج متن PDF با PDF.js
- صف OCR فارسی/انگلیسی با Poppler و Tesseract؛ پردازش محدود، retry و کنترل تغییر هم‌زمان پیش‌نویس

### استقرار — `deploy/`
- Docker Compose برای PostgreSQL، Backend، وب‌اپ عمومی و پنل مدیریت
- Caddy برای reverse proxy و TLS خودکار
- شبکه خصوصی دیتابیس، volume پایدار PDF و نمونه تنظیمات محیطی
- راهنمای راه‌اندازی، Migration، backup و امنیت

## مسیر PDF و OCR

- حداکثر حجم PDF: ۲۵ مگابایت؛ حداکثر صفحات فایل: ۱۰۰۰.
- PDF دارای لایه متن با PDF.js استخراج می‌شود.
- PDF اسکن‌شده در صف OCR قرار می‌گیرد؛ Tesseract با زبان‌های فارسی و انگلیسی متن را صفحه‌به‌صفحه استخراج می‌کند.
- سقف OCR برای هر فایل ۱۰۰ صفحه، ۱۵ دقیقه زمان پردازش و ۲ میلیون نویسه متن خروجی است.
- نتیجه فقط در صورتی به پیش‌نویس افزوده می‌شود که متن و وضعیت پیش‌نویس در زمان پردازش تغییر نکرده باشند.
- OCR ناموفق تا سه بار تلاش می‌شود و وضعیت خطا ثبت می‌شود.
- PDF پیش‌نویس از مسیر عمومی قابل دریافت نیست.

## پایگاه داده

Migrationها به ترتیب زیر اجرا می‌شوند:

1. `backend/migrations/001_initial.sql`
2. `backend/migrations/002_document_pdf_assets.sql`
3. `backend/migrations/003_pdf_document_consistency.sql`
4. `backend/migrations/004_pdf_ocr_queue.sql`

در حال حاضر migration runner خودکار و ثبت نسخه Migration در جدول مستقل وجود ندارد؛ در استقرار باید Migrationهای جدید با backup قبلی و دقیقاً یک‌بار اجرا شوند.

## آزمون‌های CI

GitHub Actions برای Backend، وب‌اپ عمومی و پنل مدیریت تعریف شده است. آزمون Backend شامل PostgreSQL 16 واقعی، استخراج PDF، تشخیص فایل فاقد متن، تست OCR با Poppler/Tesseract، صف OCR، بارگذاری و تکمیل job در PostgreSQL و ساخت Docker image است.

وضعیت جاری گردش‌کارها:
- [Backend CI — PostgreSQL، OCR و ساخت Docker](https://github.com/rah141rah-ship-it/FattahRah/actions/workflows/backend.yml)
- [Public Web CI](https://github.com/rah141rah-ship-it/FattahRah/actions/workflows/public-web.yml)
- [Admin Web CI](https://github.com/rah141rah-ship-it/FattahRah/actions/workflows/admin-web.yml)
- [Deployment Config CI — Docker Compose و Caddy](https://github.com/rah141rah-ship-it/FattahRah/actions/workflows/deployment.yml)

## وضعیت عملیاتی

کد و الگوی استقرار آماده شده‌اند، اما هنوز روی VPS واقعی اجرا نشده‌اند. برای فعال‌سازی عمومی باید سرور، سه دامنه، DNS، ارائه‌دهنده OIDC، نقش‌های واقعی و تنظیمات محرمانه تعیین شوند. تا آن زمان هیچ نشانی عملیاتی برای استفاده عمومی وجود ندارد.

## شروع کار

- راهنمای Backend: `backend/README.md`
- راهنمای وب‌اپ عمومی: `public-web/README.md`
- راهنمای پنل مدیریت: `admin-web/README.md`
- راهنمای استقرار: `deploy/README.md`
