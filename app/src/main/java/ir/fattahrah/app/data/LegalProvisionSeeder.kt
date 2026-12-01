package ir.fattahrah.app.data

/**
 * Initial article-level excerpts from the official Qavanin consolidated page.
 * These entries remain SOURCE_TEXT_UNREVIEWED: official-source extraction is not
 * the same as a completed legal/editorial review of every amendment and repeal.
 */
suspend fun seedInitialLegalProvisions(
    documentDao: DocumentDao,
    provisionDao: LegalProvisionDao
) {
    val document = documentDao.findByTitle("قانون رسیدگی به تخلفات رانندگی") ?: return
    val source = "https://qavanin.ir/Law/TreeText/?IDS=14112827453919722484"
    val note = "استخراج از صفحه تنقیحی سامانه ملی قوانین و مقررات؛ بازبینی حقوقی و کنترل پیوست‌ها همچنان لازم است."
    val status = LegalProvisionStatus.SOURCE_TEXT_UNREVIEWED

    val entries = listOf(
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-3",
            provisionType = "ARTICLE",
            numberLabel = "ماده ۳",
            heading = "تجهیزات ثبت تخلف و کنترل عبور و مرور",
            bodyText = "تهیه، نصب و نگهداری تجهیزات الکترونیکی از قبیل عکسبرداری، فیلمبرداری و سامانه‌های ماهواره‌ای و نظایر آن جهت ثبت تخلف و کنترل عبور و مرور در شهرها به عهده شهرداری‌ها و در خارج از شهرها به عهده وزارت راه و شهرسازی (سازمان راهداری و حمل و نقل پایانه‌های کشور) می‌باشد که با هماهنگی راهنمایی و رانندگی ملزم به اجرا می‌باشند.",
            validityStatus = status,
            effectiveFrom = "اصلاحی ۱۳۹۰/۰۳/۳۱",
            sourceUrl = source,
            sourceNote = note,
            sortOrder = 300
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-12",
            provisionType = "ARTICLE",
            numberLabel = "ماده ۱۲",
            heading = "تعیین محل‌های توقف خطرآفرین",
            bodyText = "وزارت راه و شهرسازی و شهرداری‌ها بنا به تشخیص و اعلام راهنمایی و رانندگی موظفند محل‌هایی را که توقف وسایل نقلیه در آنها به هر میزان موجب بروز خطر و کاهش ظرفیت و انسداد راه می‌شود با نصب علامت مخصوص مشخص نمایند. در صورت توقف وسایل نقلیه در این قبیل محل‌ها و ترک آن یا امتناع راننده از حرکت و همچنین توقف خودرو در پیاده‌روها، مأموران موضوع ماده (۲) این قانون مکلفند ضمن صدور قبض جریمه نسبت به انتقال وسیله نقلیه مطابق ماده (۱۳) این قانون اقدام نمایند.",
            validityStatus = status,
            effectiveFrom = "اصلاحی ۱۳۹۰/۰۳/۳۱",
            sourceUrl = source,
            sourceNote = note,
            sortOrder = 1200
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-14-note-3",
            provisionType = "NOTE",
            numberLabel = "ماده ۱۴ ـ تبصره ۳",
            heading = "نقص راه یا وسیله نقلیه مؤثر در تصادف",
            bodyText = "در صورتی که براساس نظر کارشناسان تصادفات نقص راه یا وسیله نقلیه مؤثر در علت تصادفات باشد حسب مورد متصدیان ذی‌ربط، مسؤول جبران خسارات وارده بوده و با آنان برابر قانون رفتار خواهد شد.",
            validityStatus = status,
            sourceUrl = source,
            sourceNote = note,
            sortOrder = 1403
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-23-clause-a",
            provisionType = "SUBPARAGRAPH",
            numberLabel = "ماده ۲۳ ـ بند الف",
            heading = "تخصیص وجوه جرائم به ایمنی راه",
            bodyText = "شصت درصد (۶۰٪) از کل وجوه حاصله به تفکیک درآمدهای ناشی از تخلفات رانندگی خارج از شهرها و داخل محدوده شهرها و روستاها حسب مورد به وزارت راه و شهرسازی (سازمان راهداری و حمل و نقل جاده‌ای کشور) به صورت متمرکز و در شهرها به شهرداری‌های محل و دهیاری‌ها از طریق استانداری همان استان به تناسب هفتاد درصد (۷۰٪) و سی درصد (۳۰٪) اختصاص می‌یابد تا حسب مورد صرف استانداردسازی وسایل و تجهیزات ایمنی راه‌ها، خط‌کشی و نگهداری آن، تهیه و نصب و نگهداری علائم راهنمایی و رانندگی و تجهیزات ایمنی، احداث پل‌های عابر پیاده، احداث توقفگاه‌های عمومی و اصلاح راه‌های روستایی، معابر و نقاط حادثه‌خیز در شهرها و روستاها نمایند.",
            validityStatus = status,
            effectiveFrom = "اصلاحی ۱۳۹۰/۰۳/۳۱",
            sourceUrl = source,
            sourceNote = note,
            sortOrder = 2301
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-23-clause-b-repealed",
            provisionType = "SUBPARAGRAPH",
            numberLabel = "ماده ۲۳ ـ بند ب",
            heading = "بند منسوخ",
            bodyText = "این بند در صفحه تنقیحی سامانه ملی قوانین و مقررات با وضعیت «منسوخه ۱۳۹۵/۱۲/۱۴» مشخص شده است. متن پیشین برای حفظ سابقه در این رکورد درج نشده و نباید به‌عنوان حکم جاری اعمال شود.",
            validityStatus = LegalProvisionStatus.REPEALED,
            effectiveFrom = "منسوخ ۱۳۹۵/۱۲/۱۴",
            sourceUrl = source,
            sourceNote = "وضعیت نسخ مطابق نشانگر تنقیحی منبع رسمی؛ برای استناد، جزئیات تاریخچه در سامانه رسمی بررسی شود.",
            sortOrder = 2302
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-23-clause-d-repealed",
            provisionType = "SUBPARAGRAPH",
            numberLabel = "ماده ۲۳ ـ بند د",
            heading = "بند منسوخ",
            bodyText = "این بند در صفحه تنقیحی سامانه ملی قوانین و مقررات با وضعیت «منسوخه ۱۳۹۵/۱۲/۱۴» مشخص شده است. متن پیشین برای حفظ سابقه در این رکورد درج نشده و نباید به‌عنوان حکم جاری اعمال شود.",
            validityStatus = LegalProvisionStatus.REPEALED,
            effectiveFrom = "منسوخ ۱۳۹۵/۱۲/۱۴",
            sourceUrl = source,
            sourceNote = "وضعیت نسخ مطابق نشانگر تنقیحی منبع رسمی؛ برای استناد، جزئیات تاریخچه در سامانه رسمی بررسی شود.",
            sortOrder = 2304
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-26-note",
            provisionType = "NOTE",
            numberLabel = "ماده ۲۶ ـ تبصره",
            heading = "تعیین محل عبور عابران پیاده",
            bodyText = "وزارت راه و شهرسازی و شهرداری‌ها مکلفند حسب مورد با هماهنگی راهنمایی و رانندگی محل‌های عبور عابران پیاده در کلیه معابر برون‌شهری و درون‌شهری را با نصب علائم و تجهیزات مشخص نمایند.",
            validityStatus = status,
            effectiveFrom = "اصلاحی ۱۳۹۰/۰۳/۳۱",
            sourceUrl = source,
            sourceNote = note,
            sortOrder = 2601
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-31",
            provisionType = "ARTICLE",
            numberLabel = "ماده ۳۱",
            heading = "تخلفات شرکت‌های حمل‌ونقل و خسارت به راه",
            bodyText = "شرکت‌ها و مؤسسات حمل و نقل بار و مسافر و رانندگان وسایل نقلیه عمومی در صورت تخلف از ضوابط حمل بار و مسافر و ایمنی عبور و مرور در راه‌های کشور که در قوانین و مقررات مربوط پیش‌بینی شده است، راننده وسیله نقلیه توسط مأموران راهنمایی و رانندگی وفق مقررات این قانون جریمه و در موارد حمل بار اضافی یا مسافر در محل بار یا ایراد خسارت به راه، ابنیه و تأسیسات فنی، ضمن متوقف کردن وسیله نقلیه حامل بار، جهت تعیین و پرداخت خسارت وارده حسب مورد به سازمان راهداری و حمل و نقل جاده‌ای یا شهرداری محل معرفی خواهند شد. در موارد فوق و همچنین در صورت نقض ایمنی عبور و مرور ادامه حرکت وسیله نقلیه منوط به انطباق وضعیت آن با مقررات مربوط و پرداخت خسارت وارده توسط شرکت یا مؤسسه حمل و نقل یا راننده می‌باشد.",
            validityStatus = status,
            sourceUrl = source,
            sourceNote = note,
            sortOrder = 3100
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-31-note-1",
            provisionType = "NOTE",
            numberLabel = "ماده ۳۱ ـ تبصره ۱",
            heading = "مرجع رسیدگی به تخلفات شرکت‌های حمل‌ونقل",
            bodyText = "تخلفات شرکت‌ها و مؤسسات حمل و نقل بار و مسافر حسب مورد، توسط سازمان راهداری و حمل و نقل جاده‌ای و یا شهرداری رسیدگی و در مورد تخلفات ایمنی و تصادفات، موضوع توسط کمیسیونی متشکل از نماینده سازمان مزبور و نماینده پلیس راهنمایی و رانندگی و نماینده صنف مربوطه رسیدگی می‌شود. در صورت احراز تخلف، برای بار اول تذکر کتبی و برای بار دوم به بعد متناسب با نوع و تکرار تخلف جریمه مقرر اعمال می‌شود. در مورد تخلفات منتهی به تصادفات جرحی یا فوتی ناشی از قصور یا تقصیر و یا در صورت تکرار تخلف بیش از سه بار، مراجع مذکور مجازند پروانه فعالیت شرکت یا مؤسسه حمل و نقل متخلف را از یک ماه تا یک سال تعلیق و در صورت تکرار برای بار چهارم به طور دائم لغو نمایند. نیروی انتظامی موظف است با اعلام سازمان مذکور نسبت به تعطیلی مؤسسه یا شرکت متخلف اقدام نماید. در صورت اعتراض، قاضی مذکور در ماده (۵) این قانون با حضور معترض و حسب مورد نماینده سازمان راهداری یا شهرداری به موضوع رسیدگی و رأی لازم را صادر می‌نماید. رأی صادره قطعی است.",
            validityStatus = status,
            effectiveFrom = "اصلاحی ۱۴۰۱/۱۰/۲۵",
            sourceUrl = source,
            sourceNote = "مبالغ جریمه در متن منبع با ارقام ریالی درج شده‌اند؛ پیش از استفاده اداری، متن و اصلاحیه رسمی روزآمد کنترل شود. " + note,
            sortOrder = 3101
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-31-note-2",
            provisionType = "NOTE",
            numberLabel = "ماده ۳۱ ـ تبصره ۲",
            heading = "مصرف وجوه جرائم برای ارتقای ایمنی",
            bodyText = "وجوه حاصل از جریمه‌های موضوع تبصره (۱) فوق به حساب سازمان راهداری و حمل و نقل جاده‌ای نزد خزانه‌داری کل واریز می‌شود تا جهت ارتقای ایمنی حمل و نقل جاده‌ای و راه‌های روستایی به مصرف برسد.",
            validityStatus = status,
            sourceUrl = source,
            sourceNote = note,
            sortOrder = 3102
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-31-note-3",
            provisionType = "NOTE",
            numberLabel = "ماده ۳۱ ـ تبصره ۳",
            heading = "تداوم تعهد حمل پس از تعطیلی شرکت",
            bodyText = "شرکت یا مؤسسه حمل و نقلی که طبق این ماده تعطیل می‌گردد مکلف است با موافقت مسافر یا صاحب کالا، حمل کالا و مسافری را که قبلاً تعهد کرده، به شرکت‌ها و مؤسسات دیگر واگذار نماید و الا مسؤول خسارت وارده خواهد بود.",
            validityStatus = status,
            sourceUrl = source,
            sourceNote = note,
            sortOrder = 3103
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-32",
            provisionType = "ARTICLE",
            numberLabel = "ماده ۳۲",
            heading = "ساماندهی حمل‌ونقل در محدوده شهرها",
            bodyText = "شهرداری‌ها موظفند کلیه فعالیت‌های مربوط به حمل و نقل کالا و بار و مسافر در محدوده شهرها را در قالب مؤسسات و شرکت‌های حمل و نقل تعاونی و خصوصی ساماندهی و بر آنها نظارت کنند.",
            validityStatus = status,
            sourceUrl = source,
            sourceNote = note,
            sortOrder = 3200
        ),
        LegalProvisionEntity(
            documentId = document.id,
            provisionKey = "article-32-note",
            provisionType = "NOTE",
            numberLabel = "ماده ۳۲ ـ تبصره",
            heading = "محدوده اجرای اختیارات شهرداری",
            bodyText = "اختیارات و وظایف مندرج در ماده (۳۲) این قانون و تبصره‌های آن در محدوده شهرها بر عهده شهرداری ذی‌ربط می‌باشد.",
            validityStatus = status,
            sourceUrl = source,
            sourceNote = note,
            sortOrder = 3201
        )
    )

    provisionDao.insertAllIgnore(entries)
}
