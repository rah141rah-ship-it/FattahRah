# استقرار فتاح‌راه

این پوشه یک الگوی Docker Compose برای استقرار وب‌اپ عمومی، پنل مدیریت، API، PostgreSQL و Caddy فراهم می‌کند. فایل‌ها زیرساخت را آماده می‌کنند، اما بدون سرور، DNS، دامنه و ارائه‌دهنده OIDC واقعی، سرویس عمومی ایجاد نمی‌شود.

## معماری

- Caddy: ورودی HTTPS و صدور/تمدید خودکار گواهی TLS برای سه دامنه.
- Public Web: وب‌اپ فارسی و PWA.
- Admin Web: پنل مدیریت با OIDC Authorization Code + PKCE.
- API: Fastify، اعتبارسنجی JWT و Worker پردازش OCR.
- PostgreSQL: پایگاه داده خصوصی؛ بدون انتشار پورت روی اینترنت.
- PDF volume: نگهداری فایل‌های اصلی و پایدار.

## پیش‌نیازها

1. یک سرور Linux با Docker Engine و Docker Compose v2.
2. سه نام دامنه یا زیردامنه که رکورد DNS آن‌ها به IP سرور اشاره کند: عمومی، مدیریت و API.
3. ارائه‌دهنده OIDC در دسترس مرورگر و API.
4. پورت‌های ورودی TCP 80 و 443 (و UDP 443 برای HTTP/3) روی فایروال باز باشند.
5. برای OCR و پایگاه داده، حداقل منابع متناسب با حجم اسناد؛ مقدار حافظه API در Compose برابر ۱ گیگابایت تنظیم شده و قابل تغییر است.

## راه‌اندازی اولیه

در پوشه `deploy/`:

```bash
cp .env.example .env
```

فایل `.env` را ویرایش کنید:
- سه دامنه واقعی را قرار دهید.
- رمز PostgreSQL طولانی و URL-safe بسازید؛ در این الگو از حروف و اعداد استفاده کنید تا رشته اتصال نیازمند URL encoding نباشد.
- مقادیر OIDC را از ارائه‌دهنده واقعی بگیرید.
- در کلاینت عمومی پنل مدیریت، Redirect URI دقیق `https://ADMIN_DOMAIN/auth/callback` و post-logout URI برابر `https://ADMIN_DOMAIN/` را ثبت کنید.
- کلاینت باید public client باشد و از Authorization Code با PKCE پشتیبانی کند؛ Client Secret در برنامه مرورگر قرار ندهید.
- توکن دسترسی باید audience برابر `fattahrah-api` و claim نقش‌ها با نام `roles` داشته باشد. نقش‌های موردنیاز: `editor`، `reviewer`، `publisher` و `admin`. حداقل یک کاربر مدیریتی را در IdP ایجاد کنید.
- مبدأهای وب عمومی و پنل مدیریت به‌صورت خودکار برای CORS در API تنظیم می‌شوند.

سپس:

```bash
docker compose up -d --build
docker compose ps
docker compose logs -f api
```

Caddy پس از دسترسی DNS و پورت‌ها، TLS را خودکار برقرار می‌کند. نشانی‌های نهایی:
- `https://PUBLIC_DOMAIN`
- `https://ADMIN_DOMAIN`
- `https://API_DOMAIN/health`

## پایگاه داده و Migrationها

API پیش از شروع پذیرش درخواست‌ها، Migrationهای شماره‌گذاری‌شده را از پوشه `backend/migrations` اجرا می‌کند. نام، SHA-256 و زمان اجرای هر Migration در جدول `schema_migrations` ثبت می‌شود. اجرای هم‌زمان چند نمونه API با قفل advisory پایگاه داده هماهنگ می‌شود؛ هر Migration در تراکنش مستقل اجرا می‌شود و در صورت شکست، همان Migration rollback خواهد شد. تغییر فایل Migration پس از اعمال، با خطای checksum متوقف می‌شود؛ اصلاح ساختار باید با Migration جدید انجام شود.

در volumeهای قدیمی که ساختار کامل نسخه قبلی فتاح‌راه را دارند، runner وجود جداول، ستون‌ها، triggerها و constraintهای کلیدی را بررسی و نسخه‌های موجود را baseline می‌کند. اگر ساختار ناقص یا ناشناخته باشد، راه‌اندازی متوقف می‌شود تا از اعمال حدسی SQL روی داده‌های موجود جلوگیری شود.

قبل از به‌روزرسانی محیط عملیاتی از دیتابیس پشتیبان بگیرید. برای مشاهده وضعیت:

```bash
docker compose exec db sh -lc 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT migration_name, applied_at FROM schema_migrations ORDER BY migration_name"'
```

## پشتیبان‌گیری و نگهداری

پایگاه داده و فایل‌های PDF دو منبع مستقل‌اند و هر دو باید backup شوند. نمونه backup پایگاه داده:

```bash
docker compose exec -T db sh -lc 'pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB"' > fattahrah-db-$(date +%F).sql
```

برای volume فایل‌های PDF نیز snapshot یا backup رمزگذاری‌شده و آزمون بازیابی دوره‌ای در نظر بگیرید. ظرفیت volumeها، فضای آزاد دیسک، گزارش خطاهای OCR و سلامت سرویس‌ها را پایش کنید.

## امنیت

- PostgreSQL پورت عمومی ندارد و فقط در شبکه داخلی Docker در دسترس API است.
- API فقط از طریق Caddy منتشر می‌شود؛ PDFهای پیش‌نویس از endpoint عمومی قابل دریافت نیستند.
- فایل‌های PDF با UUID ذخیره می‌شوند؛ حجم و نوع فایل محدود است.
- API در کانتینر غیر root اجرا می‌شود؛ قابلیت‌های Linux حذف و حافظه/CPU محدود شده‌اند.
- رمزها و تنظیمات واقعی را در Git commit نکنید؛ فقط فایل `.env.example` در مخزن قرار می‌گیرد.
- برای محیط عملیاتی، سیاست backup، بازیابی، به‌روزرسانی امنیتی و کنترل دسترسی OIDC را برقرار کنید.
- تنظیم `PGSSL=disable` فقط برای اتصال خصوصی داخل شبکه Docker این الگوست؛ پورت دیتابیس را به اینترنت منتشر نکنید.

## محدودیت‌های استقرار

این پوشه هنوز روی یک VPS واقعی اجرا نشده است. صدور TLS، DNS، ورود OIDC، نقش‌های واقعی، بارگذاری PDF از مرورگر و بازیابی backup باید پس از تعیین میزبان و دامنه در محیط مقصد آزموده شوند.
