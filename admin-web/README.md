# پنل مدیریت فتاح‌راه

کلاینت وب واکنش‌گرا برای گردش‌کار ثبت، بازبینی و انتشار اسناد. ورود با OIDC Authorization Code + PKCE انجام می‌شود؛ هیچ client secret یا رمز مدیریتی در مرورگر نگهداری نمی‌شود.

## راه‌اندازی توسعه
1. Node.js 22 نصب باشد.
2. `.env.example` را به `.env.local` کپی کنید.
3. مقادیر عمومی زیر را با اطلاعات واقعی زیرساخت خود جایگزین کنید:
   - `VITE_API_BASE_URL`
   - `VITE_OIDC_ISSUER`
   - `VITE_OIDC_CLIENT_ID`
   - `VITE_OIDC_REDIRECT_URI`
   - `VITE_OIDC_LOGOUT_REDIRECT_URI`
4. در OIDC، کلاینت از نوع Public و جریان Authorization Code با PKCE باشد؛ Redirect URI دقیقاً ثبت شود.
5. `npm install` و سپس `npm run dev`.

## ساخت
`npm run build` خروجی ایستا را در `dist/` می‌سازد.

## اتصال Backend
- نشانی API باید HTTPS باشد.
- در Backend، `ADMIN_WEB_ORIGIN` را روی مبدأ دقیق پنل تنظیم کنید؛ چند مبدأ با کاما جدا می‌شوند.
- نقش‌های `editor`, `reviewer`, `publisher` یا `admin` باید در توکن دسترسی مطابق `OIDC_ROLES_CLAIM` صادر شوند.
- مجوز واقعی فقط در Backend اعمال می‌شود؛ پنهان‌کردن دکمه در UI کنترل امنیتی محسوب نمی‌شود.

## وضعیت
این پنل کد آماده ساخت است اما تا زمانی که میزبان API، PostgreSQL، OIDC و متغیرهای محیطی واقعی پیکربندی نشده‌اند، قابلیت ورود و عملیات عملیاتی ندارد.
