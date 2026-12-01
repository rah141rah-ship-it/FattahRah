package ir.fattahrah.app.data

/**
 * Minimal discovery catalogue. Entries are deliberately UNVERIFIED until the complete
 * text, official publication and amendments have been checked by a legal editor.
 * No legal body text is fabricated or copied into the offline library here.
 */
suspend fun seedInitialLegalCatalog(dao: DocumentDao) {
    val entries = listOf(
        DocumentEntity(
            title = "قانون رسیدگی به تخلفات رانندگی",
            category = "قوانین و مقررات",
            issuer = "مجلس شورای اسلامی",
            approvalDate = "1389/12/08",
            publicationDate = "1390/01/27",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "سامانه ملی قوانین و مقررات جمهوری اسلامی ایران",
            sourceUrl = "https://qavanin.ir/Law/TreeText/?IDS=14112827453919722484",
            bodyText = "",
            versionLabel = "پیوند منبع؛ متن محلی در انتظار بررسی"
        ),
        DocumentEntity(
            title = "قانون حمل و نقل و عبور کالاهای خارجی از قلمرو جمهوری اسلامی ایران",
            category = "قوانین و مقررات",
            issuer = "مجلس شورای اسلامی",
            approvalDate = "1374/12/22",
            publicationDate = "1375/01/25",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "سامانه ملی قوانین و مقررات جمهوری اسلامی ایران",
            sourceUrl = "https://qavanin.ir/Law/TreeText/?IDS=2259920955264613687",
            bodyText = "",
            versionLabel = "پیوند منبع؛ متن محلی در انتظار بررسی"
        ),
        DocumentEntity(
            title = "قانون فهرست قوانین و احکام نامعتبر در حوزه حمل و نقل",
            category = "قوانین و مقررات",
            issuer = "مجلس شورای اسلامی",
            approvalDate = "1403/06/27",
            publicationDate = "",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "پایگاه خبری اختبار؛ بازنشر ثانویه و نیازمند تطبیق با روزنامه رسمی",
            sourceUrl = "https://www.ekhtebar.ir/قانون-فهرست-قوانین-و-احکام-نامعتبر-در-5/",
            bodyText = "",
            versionLabel = "پیوند ثانویه؛ پیوست نسخ در انتظار تطبیق رسمی"
        ),
        DocumentEntity(
            title = "قانون توسعه حمل و نقل عمومی و مدیریت مصرف سوخت",
            category = "قوانین و مقررات",
            issuer = "مجلس شورای اسلامی",
            approvalDate = "1386/09/18",
            publicationDate = "",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "پایگاه خبری اختبار؛ بازنشر ثانویه با اشاره به اصلاحات بعدی",
            sourceUrl = "https://www.ekhtebar.ir/قانون-توسعه-حمل-و-نقل-عمومی-و-مدیریت-مصرف/amp/",
            bodyText = "",
            versionLabel = "متن ثانویه؛ اصلاحات ۱۳۹۰ و ۱۳۹۶ باید با مرجع رسمی تطبیق شود"
        ),
        DocumentEntity(
            title = "قانون الزام شرکتها و موسسات ترابری جاده‌ای به استفاده از صورت وضعیت مسافری و بارنامه",
            category = "قوانین و مقررات",
            issuer = "مجلس شورای اسلامی",
            approvalDate = "1368/02/31",
            publicationDate = "1368/04/04",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایران کدیفای؛ بازنشر تنقیحی ثانویه",
            sourceUrl = "https://www.irancodify.com/b/قانون_الزام_شرکتها_و_موسسات_ترابری_جاده_ای_به_استفاده_از_صورت_وضعیت_مسافری_و_بارنامه_مصوب_1368-02-31",
            bodyText = "",
            versionLabel = "مواد اصلاحی و منسوخ؛ متن نهایی باید با روزنامه رسمی تطبیق شود"
        ),
        DocumentEntity(
            title = "رأی شماره ۹۵۴۵۶ مورخ ۱۴۰۲/۰۱/۲۰ هیأت تخصصی اداری و امور عمومی دیوان عدالت اداری",
            category = "آرای قضایی و نظریات حقوقی",
            issuer = "هیأت تخصصی اداری و امور عمومی دیوان عدالت اداری",
            approvalDate = "1402/01/20",
            publicationDate = "",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "پایگاه ثانویه حقوقی؛ نیازمند تطبیق با نسخه رسمی رأی",
            sourceUrl = "https://hoghogh.ai/case-law/تخصصی-اداری-و-امور-عمومی-موضوع-شکایت-و-خواسته-ابطال-بند-۸-بخشنامه-95456-14020120",
            bodyText = "",
            versionLabel = "رأی مرتبط با مرجع رسیدگی به تخلفات بارنامه و صورت‌وضعیت"
        ),
        DocumentEntity(
            title = "قانون شهرداری",
            category = "قوانین و مقررات",
            issuer = "کمیسیون مشترک مجلسین",
            approvalDate = "1334/04/11",
            publicationDate = "",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "سامانه ملی قوانین و مقررات جمهوری اسلامی ایران؛ متن تنقیحی با اصلاحات و الحاقات بعدی",
            sourceUrl = "https://qavanin.ir/Law/TreeText/?IDS=15925545104560378787",
            bodyText = "",
            versionLabel = "پیوند رسمی؛ متن محلی و وضعیت مواد در انتظار تطبیق"
        ),
        DocumentEntity(
            title = "قانون اصلاح قانون ایمنی راه‌ها و راه‌آهن",
            category = "قوانین و مقررات",
            issuer = "مجلس شورای اسلامی",
            approvalDate = "1379/02/11",
            publicationDate = "",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "پایگاه ثانویه قوانین؛ نیازمند تطبیق با روزنامه رسمی",
            sourceUrl = "https://hoghogh.ai/laws/قانون-اصلاح-قانون-ایمنی-راهها-و-راه-آهن",
            bodyText = "",
            versionLabel = "پیوند ثانویه؛ متن محلی در انتظار تطبیق رسمی"
        ),
        DocumentEntity(
            title = "قانون ایمنی راه‌ها و راه‌آهن",
            category = "قوانین و مقررات",
            issuer = "مجلس شورای ملی",
            approvalDate = "1349/04/07",
            publicationDate = "1349/05/05",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "بازنشر غیررسمی؛ صرفاً برای یافتن سند و نیازمند تطبیق با مرجع رسمی",
            sourceUrl = "https://law-ir.ir/law/cat/867/",
            bodyText = "",
            versionLabel = "پیوند کمکی؛ متن محلی در انتظار بررسی"
        ),

        // Technical road-safety publications discovered in transportsafety.ir.
        // Metadata and source links only; PDF redistribution and current applicability
        // require separate verification before any document is marked VERIFIED.
        DocumentEntity(
            title = "آیین‌نامه ایمنی راه و حریم؛ نشریه ۱-۲۶۷ (نسخه بازنگری‌شده: مبانی طرح راه ایمن)",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان مدیریت و برنامه‌ریزی کشور؛ نظام فنی و اجرایی",
            approvalDate = "1393",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ پیوند معرفی و بازنشر",
            sourceUrl = "https://transportsafety.ir/آیین-نامه-ایمنی-راه-طرح-راه-ایمن-نشریه-1-267-نسخه-جدید/",
            bodyText = "",
            versionLabel = "بازنگری‌شده؛ کاربرد برخی بندها از ۱۴۰۲ با ضابطه ۱۱-۸۰۰ تغییر کرده است؛ نیازمند تطبیق"
        ),
        DocumentEntity(
            title = "آیین‌نامه ایمنی ابنیه فنی راه؛ نشریه ۲-۲۶۷",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان مدیریت و برنامه‌ریزی کشور؛ وزارت راه و ترابری",
            approvalDate = "1384",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ فایل PDF بازنشرشده",
            sourceUrl = "https://transportsafety.ir/wp-content/uploads/2015/06/2672.pdf",
            bodyText = "",
            versionLabel = "PDF شناسایی‌شده؛ نسخه و اعتبار جاری باید بررسی شود"
        ),
        DocumentEntity(
            title = "آیین‌نامه علائم ایمنی راه؛ نشریه ۳-۲۶۷",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان برنامه و بودجه کشور؛ نظام فنی و اجرایی",
            approvalDate = "1384",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ صفحه معرفی سند",
            sourceUrl = "https://transportsafety.ir/آیین-نامه-علایم-ایمنی-راه-نشریه-3-267/",
            bodyText = "",
            versionLabel = "صفحه منبع شناسایی شد؛ فایل و آخرین ویرایش باید تطبیق شود"
        ),
        DocumentEntity(
            title = "آیین‌نامه تجهیزات ایمنی راه؛ نشریه ۴-۲۶۷",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان برنامه و بودجه کشور؛ نظام فنی و اجرایی",
            approvalDate = "1384",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ صفحه معرفی سند",
            sourceUrl = "https://transportsafety.ir/آیین-نامه-تجهیزات-ایمنی-راه-نشریه-4-267/",
            bodyText = "",
            versionLabel = "دارای بازنگری با عنوان حاشیه ایمن راه؛ تعیین نسخه جاری لازم است"
        ),
        DocumentEntity(
            title = "آیین‌نامه تأسیسات ایمنی راه؛ نشریه ۵-۲۶۷",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان برنامه و بودجه کشور؛ نظام فنی و اجرایی",
            approvalDate = "1384",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ صفحه معرفی سند",
            sourceUrl = "https://transportsafety.ir/آیین-نامه-تاسیسات-ایمنی-راه-نشریه-5-267/",
            bodyText = "",
            versionLabel = "صفحه منبع شناسایی شد؛ فایل و آخرین ویرایش باید تطبیق شود"
        ),
        DocumentEntity(
            title = "آیین‌نامه ایمنی بهره‌برداری راه؛ نشریه ۶-۲۶۷",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان برنامه و بودجه کشور؛ نظام فنی و اجرایی",
            approvalDate = "1384",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ صفحه معرفی سند",
            sourceUrl = "https://transportsafety.ir/آیین-نامه-ایمنی-بهره-برداری-نشریه-6-267/",
            bodyText = "",
            versionLabel = "صفحه منبع شناسایی شد؛ فایل و آخرین ویرایش باید تطبیق شود"
        ),
        DocumentEntity(
            title = "آیین‌نامه ایمنی راه در عملیات اجرایی؛ نشریه ۷-۲۶۷ (نسخه ۱۴۰۲)",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان برنامه و بودجه کشور؛ نظام فنی و اجرایی",
            approvalDate = "1402",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ صفحه معرفی سند",
            sourceUrl = "https://transportsafety.ir/آیین-نامه-ایمنی-راه-در-عملیات-اجرایی-نشریه-7-267/",
            bodyText = "",
            versionLabel = "نسخه ۱۴۰۲ به همراه پیوست؛ فایل و وضعیت ابلاغ باید تطبیق شود"
        ),
        DocumentEntity(
            title = "راهنمای نگهداری از علائم و تجهیزات ایمنی راه؛ نشریه ۳۷۰",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "مرجع فنی منتشرکننده؛ نیازمند تطبیق شناسنامه",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ صفحه معرفی سند",
            sourceUrl = "https://transportsafety.ir/راهنمای-نگهداری-از-علائم-و-تجهیزات-ایمنی-راه-نشریه-370/",
            bodyText = "",
            versionLabel = "صفحه منبع شناسایی شد؛ شناسنامه و فایل باید بررسی شود"
        ),
        DocumentEntity(
            title = "قوانین و ضوابط مرتبط با ایمنی معابر شهری؛ مجموعه منابع",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "چند مرجع؛ از جمله سازمان ملی استاندارد، وزارت راه و شهرسازی و شهرداری‌ها",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ صفحه گردآوری منابع",
            sourceUrl = "https://transportsafety.ir/قوانین-و-ضوابط-ایمنی-معابر-شهری/",
            bodyText = "",
            versionLabel = "صفحه گردآوری؛ هر سند باید جداگانه شناسایی و ارزیابی شود"
        ),
        DocumentEntity(
            title = "استاندارد ملی معابر شهری؛ طبقه‌بندی شماره ۱۴۱۴۷",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان ملی استاندارد ایران",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ ارجاع به استاندارد ملی",
            sourceUrl = "https://transportsafety.ir/قوانین-و-ضوابط-ایمنی-معابر-شهری/",
            bodyText = "",
            versionLabel = "شماره استاندارد ثبت شد؛ نسخه و مجوز بازنشر باید بررسی شود"
        ),
        DocumentEntity(
            title = "استاندارد ملی معابر شهری؛ آرام‌سازی ترافیک شماره ۱۴۲۳۷",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان ملی استاندارد ایران",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ ارجاع به استاندارد ملی",
            sourceUrl = "https://transportsafety.ir/قوانین-و-ضوابط-ایمنی-معابر-شهری/",
            bodyText = "",
            versionLabel = "شماره استاندارد ثبت شد؛ نسخه و مجوز بازنشر باید بررسی شود"
        ),
        DocumentEntity(
            title = "استاندارد ملی معابر شهری؛ مسیرهای دوچرخه‌سواری شماره ۲۰۹۸۱",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان ملی استاندارد ایران",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ ارجاع به استاندارد ملی",
            sourceUrl = "https://transportsafety.ir/قوانین-و-ضوابط-ایمنی-معابر-شهری/",
            bodyText = "",
            versionLabel = "شماره استاندارد ثبت شد؛ نسخه و مجوز بازنشر باید بررسی شود"
        ),
        DocumentEntity(
            title = "مجموعه ضوابط و دستورالعمل‌های کاربردی مدیریت ترافیک شهری",
            category = "ضوابط، نشریات و استانداردهای فنی",
            issuer = "سازمان حمل‌ونقل و ترافیک شهرداری تهران",
            status = DocumentStatus.UNVERIFIED,
            sourceName = "ایمنی راه و حمل‌ونقل؛ صفحه گردآوری منابع",
            sourceUrl = "https://transportsafety.ir/قوانین-و-ضوابط-ایمنی-معابر-شهری/",
            bodyText = "",
            versionLabel = "شامل موضوعاتی مانند سرعت‌گیر، آرام‌سازی، جزایر ایمنی و تابلوهای هدایت؛ فایل و نسخه باید بررسی شود"
        ),
    )

    entries.forEach { entry ->
        if (dao.findByTitle(entry.title) == null) {
            dao.insert(entry)
        }
    }
}
