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
        )
    )

    entries.forEach { entry ->
        if (dao.findByTitle(entry.title) == null) {
            dao.insert(entry)
        }
    }
}
