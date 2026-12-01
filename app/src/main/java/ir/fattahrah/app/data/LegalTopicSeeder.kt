package ir.fattahrah.app.data
data class LegalTopicSeed(val id:String,val title:String,val parentId:String?,val order:Int)
val legalTopicSeeds=listOf(
 LegalTopicSeed("01", "قوانین پایه و صلاحیت دستگاه‌ها", null, 1),
 LegalTopicSeed("01.01", "قوانین مادر و تعاریف", "01", 1),
 LegalTopicSeed("01.02", "وظایف وزارت راه و شهرسازی", "01", 2),
 LegalTopicSeed("01.03", "وظایف و اختیارات سازمان راهداری", "01", 3),
 LegalTopicSeed("01.04", "وظایف شهرداری‌ها و شوراها", "01", 4),
 LegalTopicSeed("01.05", "وظایف پلیس راه و راهور", "01", 5),
 LegalTopicSeed("01.06", "دستگاه‌های خدمات‌رسان و تأسیسات", "01", 6),
 LegalTopicSeed("01.07", "تنقیح قوانین، نسخ و اعتبار مقررات", "01", 7),
 LegalTopicSeed("02", "حریم، محدوده و دسترسی راه", null, 2),
 LegalTopicSeed("02.01", "حریم قانونی راه و راه‌آهن", "02", 1),
 LegalTopicSeed("02.02", "ساخت‌وساز و تأسیسات در حریم", "02", 2),
 LegalTopicSeed("02.03", "تجاوز، تصرف و رفع آثار تجاوز", "02", 3),
 LegalTopicSeed("02.04", "تقاطع و دسترسی املاک به راه", "02", 4),
 LegalTopicSeed("02.05", "محدوده و حریم شهر و روستا", "02", 5),
 LegalTopicSeed("02.06", "طرح جامع و طرح تفصیلی", "02", 6),
 LegalTopicSeed("02.07", "تحویل، تحول و نگهداری راه‌ها", "02", 7),
 LegalTopicSeed("03", "ایمنی راه و مدیریت سوانح", null, 3),
 LegalTopicSeed("03.01", "ممیزی و بازرسی ایمنی راه", "03", 1),
 LegalTopicSeed("03.02", "نقاط پرتصادف و اصلاح آن‌ها", "03", 2),
 LegalTopicSeed("03.03", "ناحیه عاری از مانع و ایمن‌سازی حاشیه", "03", 3),
 LegalTopicSeed("03.04", "حفاظ‌ها، جداکننده‌ها و ضربه‌گیرها", "03", 4),
 LegalTopicSeed("03.05", "روشنایی و دید", "03", 5),
 LegalTopicSeed("03.06", "مدیریت سوانح و کمیسیون‌های ایمنی", "03", 6),
 LegalTopicSeed("03.07", "امداد و مدیریت صحنه حادثه", "03", 7),
 LegalTopicSeed("04", "علائم، خط‌کشی و تجهیزات ترافیکی", null, 4),
 LegalTopicSeed("04.01", "تابلوهای انتظامی، اخطاری و اطلاعاتی", "04", 1),
 LegalTopicSeed("04.02", "خط‌کشی و علائم افقی", "04", 2),
 LegalTopicSeed("04.03", "چراغ‌ها و تجهیزات کنترل ترافیک", "04", 3),
 LegalTopicSeed("04.04", "تجهیزات هشدار و ایمنی کارگاه", "04", 4),
 LegalTopicSeed("04.05", "علائم موقت و هدایت ترافیک", "04", 5),
 LegalTopicSeed("04.06", "استاندارد و نگهداری تجهیزات", "04", 6),
 LegalTopicSeed("05", "سرعت و آرام‌سازی ترافیک", null, 5),
 LegalTopicSeed("05.01", "حدود سرعت و محدودیت‌های قانونی", "05", 1),
 LegalTopicSeed("05.02", "سرعتگاه و سرعتکاه", "05", 2),
 LegalTopicSeed("05.03", "آرام‌سازی ترافیک و مدیریت سرعت", "05", 3),
 LegalTopicSeed("05.04", "جانمایی و مجوزهای نصب", "05", 4),
 LegalTopicSeed("05.05", "نظارت و جمع‌آوری تجهیزات نامنطبق", "05", 5),
 LegalTopicSeed("06", "طرح هندسی، تقاطع‌ها و ابنیه فنی", null, 6),
 LegalTopicSeed("06.01", "طبقه‌بندی و مشخصات راه", "06", 1),
 LegalTopicSeed("06.02", "قوس‌ها، شیب‌ها و مقاطع عرضی", "06", 2),
 LegalTopicSeed("06.03", "تقاطع‌های همسطح و غیرهمسطح", "06", 3),
 LegalTopicSeed("06.04", "میدان‌ها و دوربرگردان‌ها", "06", 4),
 LegalTopicSeed("06.05", "پل، تونل، آبرو و ابنیه فنی", "06", 5),
 LegalTopicSeed("06.06", "روسازی، شانه و زهکشی", "06", 6),
 LegalTopicSeed("06.07", "دسترسی‌های جانبی و مسیرهای کندرو", "06", 7),
 LegalTopicSeed("07", "عملیات راهداری و نگهداری", null, 7),
 LegalTopicSeed("07.01", "نگهداری جاری و دوره‌ای", "07", 1),
 LegalTopicSeed("07.02", "لکه‌گیری، روکش و تعمیرات", "07", 2),
 LegalTopicSeed("07.03", "برف‌روبی و شرایط جوی", "07", 3),
 LegalTopicSeed("07.04", "انسداد، محدودیت و بازگشایی راه", "07", 4),
 LegalTopicSeed("07.05", "ماشین‌آلات و تجهیزات راهداری", "07", 5),
 LegalTopicSeed("07.06", "شرایط اضطراری", "07", 6),
 LegalTopicSeed("07.07", "پیمان‌ها و تحویل کار", "07", 7),
 LegalTopicSeed("08", "عملیات اجرایی و کارگاه‌های واقع در راه", null, 8),
 LegalTopicSeed("08.01", "مجوز حفاری و اشغال راه", "08", 1),
 LegalTopicSeed("08.02", "ایمنی کارگاه و انحراف ترافیک", "08", 2),
 LegalTopicSeed("08.03", "تعریض، بهسازی و احداث راه", "08", 3),
 LegalTopicSeed("08.04", "هماهنگی با پلیس و خدمات‌رسان‌ها", "08", 4),
 LegalTopicSeed("08.05", "مسئولیت پیمانکار و دستگاه اجرایی", "08", 5),
 LegalTopicSeed("09", "حمل‌ونقل جاده‌ای کالا و مسافر", null, 9),
 LegalTopicSeed("09.01", "شرکت‌ها و مؤسسات حمل‌ونقل", "09", 1),
 LegalTopicSeed("09.02", "بارنامه و صورت‌وضعیت", "09", 2),
 LegalTopicSeed("09.03", "حمل کالا و بارهای خاص", "09", 3),
 LegalTopicSeed("09.04", "حمل‌ونقل مسافر و ناوگان عمومی", "09", 4),
 LegalTopicSeed("09.05", "پایانه‌ها و مجتمع‌های خدماتی", "09", 5),
 LegalTopicSeed("09.06", "رانندگان، کارت‌ها و مجوزها", "09", 6),
 LegalTopicSeed("09.07", "ترانزیت و عبور کالاهای خارجی", "09", 7),
 LegalTopicSeed("10", "وسایل نقلیه و مقررات تردد", null, 10),
 LegalTopicSeed("10.01", "مقررات عمومی عبور و مرور", "10", 1),
 LegalTopicSeed("10.02", "وزن، ابعاد و بار محوری", "10", 2),
 LegalTopicSeed("10.03", "وسایل نقلیه خاص و مجوز تردد", "10", 3),
 LegalTopicSeed("10.04", "معاینه فنی و الزامات ایمنی", "10", 4),
 LegalTopicSeed("10.05", "تخلفات و ضمانت اجراها", "10", 5),
 LegalTopicSeed("11", "شهرداری، معابر شهری و ترافیک", null, 11),
 LegalTopicSeed("11.01", "وظایف قانونی شهرداری در معابر", "11", 1),
 LegalTopicSeed("11.02", "معابر شهری و پیاده‌روها", "11", 2),
 LegalTopicSeed("11.03", "مدیریت ترافیک و شورای ترافیک", "11", 3),
 LegalTopicSeed("11.04", "طرح‌های شهری و تغییرات کاربری", "11", 4),
 LegalTopicSeed("11.05", "روشنایی، فضای سبز و موانع شهری", "11", 5),
 LegalTopicSeed("11.06", "مرز مسئولیت راه برون‌شهری و معبر شهری", "11", 6),
 LegalTopicSeed("12", "مسئولیت مدنی، حوادث و دعاوی", null, 12),
 LegalTopicSeed("12.01", "مسئولیت دستگاه اجرایی و متولی راه", "12", 1),
 LegalTopicSeed("12.02", "مسئولیت شهرداری و پیمانکار", "12", 2),
 LegalTopicSeed("12.03", "عیب یا نقص راه و مسئولیت ناشی از آن", "12", 3),
 LegalTopicSeed("12.04", "بیمه و جبران خسارت", "12", 4),
 LegalTopicSeed("12.05", "کارشناسی تصادفات و ادله فنی", "12", 5),
 LegalTopicSeed("12.06", "صلاحیت مراجع و تشریفات دادرسی", "12", 6),
 LegalTopicSeed("13", "آرای قضایی و نظریات حقوقی", null, 13),
 LegalTopicSeed("13.01", "آرای وحدت رویه", "13", 1),
 LegalTopicSeed("13.02", "آرای هیأت عمومی دیوان عدالت اداری", "13", 2),
 LegalTopicSeed("13.03", "آرای شعب دیوان عدالت اداری", "13", 3),
 LegalTopicSeed("13.04", "نظریات مشورتی", "13", 4),
 LegalTopicSeed("13.05", "آرای حریم، مسئولیت و تصادفات", "13", 5),
 LegalTopicSeed("13.06", "آرای هیأت‌های تخصصی دیوان عدالت اداری", "13", 6),
 LegalTopicSeed("14", "ضوابط، نشریات و استانداردهای فنی", null, 14),
 LegalTopicSeed("14.01", "آیین‌نامه‌ها و ضوابط طراحی راه", "14", 1),
 LegalTopicSeed("14.02", "نشریات نظام فنی و اجرایی", "14", 2),
 LegalTopicSeed("14.03", "ضوابط ایمنی راه", "14", 3),
 LegalTopicSeed("14.04", "استانداردهای ملی", "14", 4),
 LegalTopicSeed("14.05", "دستورالعمل‌های سازمان راهداری", "14", 5),
 LegalTopicSeed("14.06", "دستورالعمل‌های مدیریت ترافیک شهری", "14", 6),
 LegalTopicSeed("15", "اسناد و مکاتبات سازمانی", null, 15),
 LegalTopicSeed("15.01", "بخشنامه‌ها و دستورالعمل‌های داخلی", "15", 1),
 LegalTopicSeed("15.02", "شیوه‌نامه‌ها و رویه‌های اجرایی", "15", 2),
 LegalTopicSeed("15.03", "مکاتبات و پاسخ استعلام‌ها", "15", 3),
 LegalTopicSeed("15.04", "صورت‌جلسات و مصوبات", "15", 4),
 LegalTopicSeed("15.05", "فرم‌ها و چک‌لیست‌های کارشناسی", "15", 5)
)
suspend fun seedLegalTopics(database:FattahRahDatabase) {
 database.legalTopicDao().upsertTopics(legalTopicSeeds.map{LegalTopicEntity(it.id,it.title,it.parentId,it.order)})
 val mappings=mapOf(
 "قانون ایمنی راه‌ها و راه‌آهن" to listOf("02.01","03.02","03.03","08.03","12.01"),
 "قانون اصلاح قانون ایمنی راه‌ها و راه‌آهن" to listOf("02.01","02.02","02.03","03.03","04.01","08.03","12.01"),
 "قانون فهرست قوانین و احکام نامعتبر در حوزه حمل و نقل" to listOf("01.07"),
 "قانون رسیدگی به تخلفات رانندگی" to listOf("04.01","05.01","10.05","11.03"),
 "قانون حمل و نقل و عبور کالاهای خارجی از قلمرو جمهوری اسلامی ایران" to listOf("09.03","09.07","10.03"),
 "قانون شهرداری" to listOf("01.04","02.05","11.01","11.02","11.04"),
 "قانون توسعه حمل و نقل عمومی و مدیریت مصرف سوخت" to listOf("06.01","09.04","09.05","10.04","11.03"),
 "قانون الزام شرکتها و موسسات ترابری جاده‌ای به استفاده از صورت وضعیت مسافری و بارنامه" to listOf("09.02","09.04","09.06"),
 "رأی شماره ۹۵۴۵۶ مورخ ۱۴۰۲/۰۱/۲۰ هیأت تخصصی اداری و امور عمومی دیوان عدالت اداری" to listOf("09.02","09.04","12.06","13.06")
 )
 mappings.forEach{(title,ids)-> val doc=database.documentDao().findByTitle(title) ?: return@forEach
 database.legalTopicDao().addDocumentTopics(ids.map{DocumentTopicCrossRef(doc.id,it)}) }
}

/**
 * Adds curated topic links for one provision. Call only after the provision text
 * and its legal relevance have been checked against an authoritative source.
 */
suspend fun linkProvisionToTopics(
    database: FattahRahDatabase,
    documentId: Long,
    provisionKey: String,
    topicIds: List<String>
): Boolean {
    val validTopicIds = legalTopicSeeds.map { it.id }.toSet()
    val selectedIds = topicIds.distinct().filter { it in validTopicIds }
    if (selectedIds.isEmpty()) return false

    val provision = database.legalProvisionDao().findByKey(documentId, provisionKey) ?: return false
    database.legalTopicDao().addProvisionTopics(
        selectedIds.map { ProvisionTopicCrossRef(provision.id, it) }
    )
    return true
}
