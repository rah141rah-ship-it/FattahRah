package ir.fattahrah.app.data

/**
 * Offline metadata catalogue for road-related publications indexed on imentaraddod.com.
 *
 * Only bibliographic metadata and source links are bundled here. The source website's
 * index page could not be fetched reliably during catalogue preparation; therefore this
 * seed contains only PDFs whose direct URLs and titles were independently identified.
 * PDF bytes and OCR text are not bundled. Legal/technical currency remains unverified.
 */
suspend fun seedImentaraddodPublications(dao: DocumentDao) {
    val sourceIndex = "http://imentaraddod.com/نشرات-سازمان-مدیریت-و-برنامه-ریزی-کشور/"
    val entries = listOf(
        DocumentEntity(
            title = "معیارهای فنی طراحی پایانه‌های مسافری جاده‌ای",
            category = "ضوابط فنی راه و حمل‌ونقل",
            issuer = "معاونت برنامه‌ریزی و نظارت راهبردی ریاست جمهوری؛ وزارت راه و ترابری؛ سازمان راهداری و حمل‌ونقل جاده‌ای",
            documentNumber = "نشریه ۳۵۲",
            approvalDate = "1386",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمن‌تردد؛ فهرست نشریات سازمان مدیریت و برنامه‌ریزی کشور",
            sourceUrl = "https://imentaraddod.com/wp-content/uploads/2017/07/طراحی-پایانه-های-بین-جاده-ای-352.pdf",
            bodyText = "",
            versionLabel = "فراداده در کتابخانه آفلاین ثبت شد؛ PDF از پیوند منبع باز می‌شود؛ اعتبار جاری و اصلاحیه‌ها نیازمند تطبیق است"
        ),
        DocumentEntity(
            title = "راهنمای طراحی و اجرای خط‌کشی راه‌ها",
            category = "ضوابط فنی راه و حمل‌ونقل",
            issuer = "وزارت راه و ترابری؛ پژوهشکده حمل‌ونقل",
            approvalDate = "1387/02",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمن‌تردد؛ فهرست نشریات سازمان مدیریت و برنامه‌ریزی کشور",
            sourceUrl = "https://imentaraddod.com/wp-content/uploads/2017/07/راهنماي-طراحي-و-اجراي-خط-كشي-راهها.pdf",
            bodyText = "",
            versionLabel = "۵۰۵ صفحه؛ ISBN 978-964-2993-05-5؛ فراداده آفلاین ثبت شد؛ PDF از پیوند منبع باز می‌شود؛ مجوز بازنشر و اعتبار جاری جداگانه بررسی شود"
        ),
        DocumentEntity(
            title = "دستورالعمل ارزیابی زیست‌محیطی طرح‌های حمل‌ونقل ریلی",
            category = "منابع تکمیلی حمل‌ونقل",
            issuer = "وزارت راه و ترابری؛ پژوهشکده حمل‌ونقل",
            approvalDate = "1386",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمن‌تردد؛ فایل PDF شناسایی‌شده در دامنه",
            sourceUrl = "https://imentaraddod.com/wp-content/uploads/2017/06/46-2009-1-3__11-39-6__ZistMohitiReili1.pdf",
            bodyText = "",
            versionLabel = "۴۶ صفحه؛ منبع تکمیلی ریلی؛ فراداده آفلاین ثبت شد؛ PDF از پیوند منبع باز می‌شود"
        )
    )

    entries.forEach { entry ->
        if (dao.findByTitle(entry.title) == null) {
            dao.insert(entry)
        }
    }
}
