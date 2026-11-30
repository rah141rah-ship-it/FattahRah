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
- ADMIN_WEB_ORIGIN (مبدأهای مجاز پنل وب؛ چند مبدأ با کاما جدا شوند؛ در صورت خالی بودن CORS برای پنل غیرفعال است)
- PORT (اختیاری؛ پیش‌فرض 8080)
- PGSSL=disable فقط برای توسعه محلی؛ محیط عملیاتی باید TLS معتبر دیتابیس داشته باشد.

## راه‌اندازی
1. PostgreSQL ایجاد کنید.
2. فایل migrations/001_initial.sql را اجرا کنید.
3. یک ارائه‌دهنده OIDC با نقش‌های reader/editor/reviewer/publisher/admin پیکربندی کنید.
4. متغیرهای محیطی را در Secret Manager میزبان قرار دهید.
5. npm install و سپس npm start را اجرا کنید.

## API اولیه
- GET /health
- GET /api/v1/documents
- GET /api/v1/documents/:id
- GET /api/v1/documents/search?q=... (عمومی)
- GET /api/v1/documents/:id/versions
- GET /api/v1/documents/:id/versions/:versionId
- GET /api/v1/admin/session (editor/reviewer/publisher)
- GET /api/v1/admin/documents (editor/reviewer/publisher)
- GET /api/v1/admin/versions?status=... (editor/reviewer/publisher)
- GET /api/v1/admin/versions/:id (editor/reviewer/publisher)
- POST /api/v1/admin/documents (editor)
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
