# فتاح‌راه — سرویس مرکزی (Backend)

این پوشه پیاده‌سازی اولیه API مرکزی است؛ هنوز روی میزبان عمومی مستقر نشده و هیچ نشانی عملیاتی برای اپلیکیشن اندروید ندارد.

## فناوری
Node.js 22، Fastify، PostgreSQL و اعتبارسنجی توکن‌های OIDC/JWT از طریق JWKS.

## متغیرهای محیطی
- DATABASE_URL
- OIDC_ISSUER
- OIDC_AUDIENCE
- OIDC_JWKS_URL
- OIDC_ROLES_CLAIM (اختیاری؛ پیش‌فرض roles)
- WEB_ALLOWED_ORIGINS (مبدأهای مجاز وب‌اپ عمومی و پنل مدیریت؛ چند مبدأ دقیق HTTPS با کاما جدا شوند؛ در صورت خالی بودن CORS غیرفعال است. برای سازگاری، ADMIN_WEB_ORIGIN قدیمی نیز پذیرفته می‌شود)
- PORT (اختیاری؛ پیش‌فرض 8080)
- PGSSL=disable فقط برای توسعه محلی؛ محیط عملیاتی باید TLS معتبر دیتابیس داشته باشد.

## راه‌اندازی
1. PostgreSQL ایجاد کنید.
2. فایل‌های migrations/001_initial.sql، migrations/002_document_pdf_assets.sql، migrations/003_pdf_document_consistency.sql و migrations/004_pdf_ocr_queue.sql را به‌ترتیب اجرا کنید.
3. برای PDFها یک volume پایدار و محدود به سرویس تعریف کنید و مسیر آن را در PDF_STORAGE_DIR قرار دهید (پیش‌فرض: /var/lib/fattahrah/pdfs). این مسیر نباید مستقیماً از وب‌سرور عمومی قابل دسترسی باشد.
4. یک ارائه‌دهنده OIDC با نقش‌های reader/editor/reviewer/publisher/admin پیکربندی کنید.
5. متغیرهای محیطی را در Secret Manager میزبان قرار دهید.
6. کانتینر Backend را بسازید و اجرا کنید؛ تصویر شامل Poppler و Tesseract با زبان‌های فارسی و انگلیسی است.

## API اولیه
- GET /health
- GET /api/v1/documents
- GET /api/v1/documents/:id
- GET /api/v1/documents/search?q=... (عمومی)
- GET /api/v1/documents/:id/versions
- GET /api/v1/documents/:id/versions/:versionId
- GET /api/v1/documents/:id/pdf (عمومی؛ فقط PDF متصل به نسخه منتشرشده)
- GET /api/v1/admin/session (editor/reviewer/publisher)
- GET /api/v1/admin/documents (editor/reviewer/publisher)
- GET /api/v1/admin/versions?status=... (editor/reviewer/publisher)
- GET /api/v1/admin/versions/:id (editor/reviewer/publisher)
- POST /api/v1/admin/documents (editor)
- POST /api/v1/admin/documents/:documentId/versions/:versionId/pdf (editor؛ multipart field=file؛ فقط برای پیش‌نویس خود ثبت‌کننده)
- GET /api/v1/admin/pdf-assets/:assetId/ocr-status (editor؛ وضعیت OCR فایل پیش‌نویس خود)
- POST /api/v1/admin/documents/:id/versions (editor)
- POST /api/v1/admin/versions/:id/submit (editor)
- POST /api/v1/admin/versions/:id/review (reviewer)
- POST /api/v1/admin/versions/:id/publish (publisher)

## محدودیت فعلی
- هنوز سرویس OIDC، پایگاه داده و میزبان عملیاتی برای پروژه انتخاب و پیکربندی نشده‌اند.
- پنل وب به OIDC با Authorization Code + PKCE و مقدار ADMIN_WEB_ORIGIN نیاز دارد.
- endpointهای مدیریتی بدون توکن معتبر صادرشده از ارائه‌دهنده OIDC کار نمی‌کنند.
- ثبت درخواست‌ها در audit log به‌صورت append-only در سطح دیتابیس محافظت شده است؛ مجوزهای نقش باید در IdP نیز درست تعریف شوند.
- برای بهره‌برداری عمومی، بازبینی امنیتی، تست یکپارچگی با PostgreSQL، پشتیبان‌گیری و سیاست نگهداری داده لازم است.

## ورود PDF و استخراج متن

- سقف حجم فایل ۲۵ مگابایت و سقف صفحات ۱۰۰۰ صفحه است.
- نوع فایل و امضای PDF بررسی می‌شود؛ نام فایل به‌عنوان مسیر ذخیره‌سازی استفاده نمی‌شود و فایل با UUID ذخیره می‌شود.
- SHA-256 ثبت می‌شود و بارگذاری دوباره همان فایل برای همان نسخه به‌عنوان تکراری شناسایی می‌شود.
- استخراج متن با PDF.js انجام می‌شود. متن استخراج‌شده جایگزین body_text پیش‌نویس می‌شود؛ فایل اصلی نیز جداگانه حفظ می‌شود.
- اگر PDF متن قابل استخراج نداشته باشد، فایل با وضعیت OCR_PENDING ذخیره و در صف پردازش قرار می‌گیرد. Worker از Poppler برای رندر صفحه و Tesseract با زبان‌های فارسی و انگلیسی برای OCR استفاده می‌کند. OCR حداکثر ۱۰۰ صفحه برای هر فایل، یک کار هم‌زمان، سقف خروجی ۲ میلیون نویسه، timeout محدود برای هر صفحه و سقف زمان کل ۱۵ دقیقه برای هر فایل دارد. قفل کار هر ۳۰ ثانیه تمدید می‌شود و در صورت توقف ناگهانی Worker، کار پس از ۳ دقیقه بدون heartbeat دوباره قابل دریافت خواهد بود. متن فقط وقتی در پیش‌نویس قرار می‌گیرد که پیش‌نویس در زمان پایان OCR تغییر نکرده باشد.
- فایل اصلی فقط از endpoint عمومی سند منتشرشده قابل دریافت است؛ فایل‌های پیش‌نویس مستقیم در دسترس عموم نیستند.
- در استقرار عملیاتی، PDF_STORAGE_DIR باید روی فضای پایدار، با مجوز محدود، backup و quota ذخیره‌سازی قرار گیرد. چند replica باید به storage مشترک امن یا object storage سازگار متصل شوند.
- آزمون CI، parser و استخراج PDF نمونه را بررسی می‌کند. مسیر آپلود/دانلود نیز در CI با PostgreSQL واقعی آزمایش می‌شود؛ آزمون استقرار روی میزبان عملیاتی و آزمون بار/امنیت مستقل همچنان لازم است.


## ساخت کانتینر عملیاتی

فایل `Dockerfile` تصویر Backend را بر پایه Node.js 22 می‌سازد. در مسیر `backend/`:

```bash
docker build -t fattahrah-api:latest .
```

پس از تنظیم فایل محیطی خارج از مخزن و ایجاد volume پایدار برای PDFها:

```bash
docker run -d --name fattahrah-api \
  --restart unless-stopped \
  --env-file /secure/path/fattahrah.env \
  -p 8080:8080 \
  -v fattahrah-pdfs:/var/lib/fattahrah/pdfs \
  fattahrah-api:latest
```

مهاجرت‌های SQL باید پیش از راه‌اندازی نسخه جدید و با کاربر دیتابیس دارای مجوز DDL اجرا شوند؛ برنامه در زمان startup به‌صورت خودکار schema را تغییر نمی‌دهد. برای محیط عملیاتی، پورت API را پشت reverse proxy با TLS قرار دهید، دسترسی مستقیم عمومی به volume PDF را مسدود کنید، backup منظم PostgreSQL و فایل‌ها را جداگانه برقرار کنید و اسرار OIDC/DB را فقط در secret manager نگه دارید.

این Dockerfile و build آن در CI بررسی می‌شوند؛ این کار به معنی استقرار روی میزبان عمومی یا تنظیم واقعی DNS، TLS، OIDC و پایگاه داده نیست.
