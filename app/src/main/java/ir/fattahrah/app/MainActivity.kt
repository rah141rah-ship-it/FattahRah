package ir.fattahrah.app

import android.os.Bundle
import android.util.Log
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.fattahrah.app.data.DocumentEntity
import ir.fattahrah.app.data.DocumentStatus
import ir.fattahrah.app.data.DocumentVersionEntity
import ir.fattahrah.app.data.FattahRahDatabase
import ir.fattahrah.app.data.seedImentaraddodPublications
import ir.fattahrah.app.data.seedInitialLegalCatalog
import ir.fattahrah.app.data.seedInitialLegalProvisions
import ir.fattahrah.app.data.seedLegalTopics
import ir.fattahrah.app.data.toFtsExpression
import ir.fattahrah.app.data.TransportSafetyLibraryImporter
import ir.fattahrah.app.ui.OfflineTechnicalLibraryScreen
import ir.fattahrah.app.ui.OfflinePdfScreen
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Green = Color(0xFF168447)
private val Red = Color(0xFFD9272E)
private val Navy = Color(0xFF17283D)
private val Canvas = Color(0xFFF4F7F5)

class MainActivity : ComponentActivity() {
    private val database by lazy { FattahRahDatabase.getInstance(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary=Green, secondary=Red, background=Canvas, surface=Color.White, onSurface=Navy)) {
                var splashVisible by remember { mutableStateOf(true) }
                LaunchedEffect(Unit) {
                    delay(1800)
                    splashVisible = false
                }
                if (splashVisible) FattahRahSplash() else FattahRahHome(database)
            }
        }
    }
}

// Branded startup screen shared with the launcher identity.
@Composable
private fun FattahRahSplash() {
    Box(
        modifier = Modifier.fillMaxSize().background(Navy),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Box(Modifier.width(42.dp).height(4.dp).background(Green))
                Box(Modifier.width(42.dp).height(4.dp).background(Color.White))
                Box(Modifier.width(42.dp).height(4.dp).background(Red))
            }
            Spacer(Modifier.height(34.dp))
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Color.White,
                shadowElevation = 12.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.fattahrah_mark),
                    contentDescription = "نشان فتاح‌راه؛ حرف F، مسیر جاده و کتاب",
                    modifier = Modifier.padding(18.dp).size(116.dp)
                )
            }
            Spacer(Modifier.height(25.dp))
            Text(
                "فتاح‌راه",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(9.dp))
            Text(
                "دانش راه، قانون راه، ایمنی راه",
                color = Color(0xFFDCE7E1),
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            Text(
                "مرجع تخصصی قوانین و مقررات راه، راهداری و حمل‌ونقل جاده‌ای",
                color = Color(0xFFB8C6D2),
                fontSize = 12.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(42.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        }
        Text(
            "طراحی و توسعه: مهدی فتاحی",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp),
            color = Color(0xFFB8C6D2),
            fontSize = 11.sp
        )
    }
}

private data class Section(val title:String, val description:String, val icon:ImageVector)
private val sections = listOf(
    Section("فهرست موضوعی","۱۵ حوزه تخصصی و زیرشاخه‌ها",Icons.Outlined.AccountTree),
    Section("قوانین و مقررات","قوانین مادر و مصوبات",Icons.Outlined.Gavel),
    Section("آیین‌نامه‌ها","آیین‌نامه‌ها و دستورالعمل‌ها",Icons.Outlined.Description),
    Section("ضوابط فنی","نشریات و استانداردهای راه",Icons.Outlined.AccountTree),
    Section("آرای قضایی","آرا و نظریات مرتبط",Icons.Outlined.Balance),
    Section("آخرین تغییرات","اصلاحیه‌ها و مصوبات جدید",Icons.Outlined.History),
    Section("دستیار هوشمند","پاسخ مستند به پرسش‌ها",Icons.Outlined.Psychology),
    Section("اسناد ذخیره‌شده","کتابخانه آفلاین شما",Icons.Outlined.Download),
    Section("منابع رسمی","مراجع و شناسنامه اسناد",Icons.Outlined.Verified)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FattahRahHome(database: FattahRahDatabase) {
    val context = LocalContext.current
    var selectedPdf by remember { mutableStateOf<Pair<File, String>?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedDocument by remember { mutableStateOf<DocumentEntity?>(null) }
    var selectedTopicDocs by remember { mutableStateOf<ir.fattahrah.app.data.LegalTopicEntity?>(null) }
    var results by remember { mutableStateOf<List<DocumentEntity>>(emptyList()) }
    var searchError by remember { mutableStateOf(false) }
    var historyVisible by remember { mutableStateOf(false) }
    var provisionsVisible by rememberSaveable { mutableStateOf(false) }
    var historyVersions by remember { mutableStateOf<List<DocumentVersionEntity>>(emptyList()) }
    var historyLoading by remember { mutableStateOf(false) }
    var compareVersion by remember { mutableStateOf<DocumentVersionEntity?>(null) }
    var webPageUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var activeWebView by remember { mutableStateOf<WebView?>(null) }

    BackHandler(enabled = webPageUrl != null) {
        val current = activeWebView
        if (current != null && current.canGoBack()) current.goBack() else {
            activeWebView?.stopLoading()
            activeWebView = null
            webPageUrl = null
        }
    }

    var startupIssue by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val issue = withContext(Dispatchers.IO) {
            val failures = mutableListOf<String>()
            suspend fun runStartupStage(name: String, action: suspend () -> Unit) {
                try {
                    action()
                } catch (error: Exception) {
                    Log.e("FattahRahStartup", name, error)
                    failures += "$name: ${error.javaClass.simpleName}: ${error.localizedMessage ?: "بدون شرح"}"
                }
            }

            runStartupStage("فهرست قوانین") { seedInitialLegalCatalog(database.documentDao()) }
            runStartupStage("نشریات") { seedImentaraddodPublications(database.documentDao()) }
            runStartupStage("فهرست موضوعی") { seedLegalTopics(database) }
            runStartupStage("مواد قانونی") {
                seedInitialLegalProvisions(database.documentDao(), database.legalProvisionDao())
            }
            runStartupStage("کتابخانه PDF") {
                val summary = TransportSafetyLibraryImporter.importIfNeeded(context, database)
                if (summary.message.startsWith("ورود کتابخانه انجام نشد") ||
                    summary.failed > 0 || summary.imported == 0
                ) {
                    error("کتابخانه PDF به‌طور کامل وارد نشد: ${summary.message}")
                }
            }
            failures.joinToString("\n")
        }
        startupIssue = issue.ifBlank { null }
    }

    LaunchedEffect(historyVisible, selectedDocument?.id) {
        val docId = selectedDocument?.id
        if (historyVisible && docId != null) {
            historyLoading = true
            historyVersions = try {
                database.documentVersionDao().getHistory(docId)
            } catch (_: Exception) {
                emptyList()
            }
            historyLoading = false
        }
    }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = emptyList()
            searchError = false
        } else {
            delay(250)
            try {
                results = database.documentDao().searchFullText(toFtsExpression(query))
                searchError = false
            } catch (_: Exception) {
                results = emptyList()
                searchError = true
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title={ Column(horizontalAlignment=Alignment.End) {
            Text("فتاح‌راه",fontWeight=FontWeight.Bold,color=Navy,fontSize=22.sp)
            Text("دانش راه، قانون راه، ایمنی راه",fontSize=11.sp,color=Color.Gray)
        }}) },
        containerColor=Canvas
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=16.dp), horizontalAlignment=Alignment.End) {
            Card(colors=CardDefaults.cardColors(containerColor=Navy),shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(20.dp),horizontalAlignment=Alignment.End) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Image(painter = painterResource(id = R.drawable.fattahrah_mark), contentDescription = "نشان فتاح‌راه؛ حرف F، مسیر جاده و کتاب", modifier = Modifier.size(58.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("فتاح‌راه",fontSize=26.sp,fontWeight=FontWeight.Bold,color=Color.White)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("مرجع جامع قوانین و مقررات راه، راهداری و حمل‌ونقل جاده‌ای ایران و سایر قوانین و مقررات مرتبط",color=Color.White,textAlign=TextAlign.End,lineHeight=23.sp,fontSize=13.sp)
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("سازمان راهداری و حمل‌ونقل جاده‌ای", color = Color.White.copy(alpha = 0.82f), fontSize = 9.sp)
                        Row { Box(Modifier.size(28.dp,4.dp).background(Green)); Spacer(Modifier.width(5.dp)); Box(Modifier.size(28.dp,4.dp).background(Color.White)); Spacer(Modifier.width(5.dp)); Box(Modifier.size(28.dp,4.dp).background(Red)) }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            startupIssue?.let { issue ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1F0)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        Text("بخشی از راه‌اندازی با خطا روبه‌رو شد", color = Color(0xFF9B1C1C), fontWeight = FontWeight.Bold)
                        Text(issue, color = Color(0xFF6D2424), textAlign = TextAlign.End, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            OutlinedTextField(
                value=query,
                onValueChange={query=it},
                modifier=Modifier.fillMaxWidth(),
                singleLine=true,
                placeholder={Text("جست‌وجوی عنوان سند، ماده یا موضوع...")},
                leadingIcon={Icon(Icons.Outlined.Search,contentDescription="جست‌وجو")},
                trailingIcon={ if (query.isNotEmpty()) IconButton(onClick={query=""}) { Icon(Icons.Outlined.Close,contentDescription="پاک‌کردن") } },
                shape=RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.height(14.dp))

            when {
                webPageUrl != null -> {
                    OfficialWebScreen(
                        url = webPageUrl!!,
                        onBack = {
                            activeWebView?.stopLoading()
                            activeWebView = null
                            webPageUrl = null
                        },
                        onWebViewCreated = { activeWebView = it }
                    )
                }
                selectedPdf != null -> {
                    val pdf = selectedPdf!!
                    OfflinePdfScreen(file = pdf.first, title = pdf.second, onBack = { selectedPdf = null })
                }
                selectedTopicDocs != null -> {
                    val topic = selectedTopicDocs!!
                    UserDocumentsScreen(
                        category = "topic:${topic.id}",
                        displayCategory = topic.title,
                        database = database,
                        ownerMode = BuildConfig.OWNER_MODE,
                        onBack = { selectedTopicDocs = null }
                    )
                }
                selectedDocument != null -> {
                    val doc = selectedDocument!!
                    Text(doc.title,modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,fontWeight=FontWeight.Bold,color=Navy,fontSize=18.sp)
                    Spacer(Modifier.height(8.dp))
                    if (provisionsVisible) {
                        LegalProvisionsScreen(
                            document = doc,
                            dao = database.legalProvisionDao(),
                            onBack = { provisionsVisible = false },
                            onOpenSource = { webPageUrl = it }
                        )
                    } else if (historyVisible) {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                            TextButton(onClick={historyVisible=false}) { Text("بازگشت به متن سند") }
                            Text("تاریخچه نسخه‌ها",fontWeight=FontWeight.Bold,color=Navy,fontSize=16.sp)
                        }
                        when {
                            historyLoading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                            historyVersions.isEmpty() -> Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)) {
                                Column(Modifier.padding(16.dp),horizontalAlignment=Alignment.End) {
                                    Text("هنوز نسخه‌ای برای این سند ثبت نشده است.",fontWeight=FontWeight.Bold,color=Navy)
                                    Spacer(Modifier.height(6.dp))
                                    Text("نسخه‌های بعدی پس از ثبت اصلاحیه یا انتشار نسخه جدید در این بخش نگهداری می‌شوند. نبود تاریخچه به معنی نبود اصلاحیه نیست.",textAlign=TextAlign.End,color=Color.Gray,lineHeight=22.sp)
                                }
                            }
                            else -> LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=20.dp)) {
                                item {
                                    compareVersion?.let { oldVersion ->
                                        Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)) {
                                            Column(Modifier.fillMaxWidth().padding(14.dp),horizontalAlignment=Alignment.End) {
                                                Text("مقایسه با نسخه جاری",fontWeight=FontWeight.Bold,color=Navy,fontSize=16.sp)
                                                Text("نسخه قبلی: ${oldVersion.versionLabel.ifBlank { "بدون برچسب" }}",fontWeight=FontWeight.SemiBold,color=Red)
                                                Text(oldVersion.bodyText.ifBlank { "متن نسخه قبلی موجود نیست." },modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,lineHeight=22.sp)
                                                Divider(Modifier.padding(vertical=10.dp))
                                                Text("نسخه فعلی: ${doc.versionLabel.ifBlank { "نسخه جاری کاتالوگ" }}",fontWeight=FontWeight.SemiBold,color=Green)
                                                Text(doc.bodyText.ifBlank { "متن نسخه فعلی موجود نیست." },modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,lineHeight=22.sp)
                                                Text("این نمایش، متن دو نسخه را کنار هم قرار می‌دهد و تغییرات را به‌صورت خودکار نشانه‌گذاری نمی‌کند.",modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,color=Color.Gray,fontSize=11.sp)
                                                TextButton(onClick={compareVersion=null}) { Text("بستن مقایسه") }
                                            }
                                        }
                                    }
                                }
                                items(historyVersions.size) { index ->
                                    val version = historyVersions[index]
                                    Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White),shape=RoundedCornerShape(14.dp)) {
                                        Column(Modifier.fillMaxWidth().padding(14.dp),horizontalAlignment=Alignment.End) {
                                            Text(version.versionLabel.ifBlank { "نسخه بدون برچسب" },fontWeight=FontWeight.Bold,color=Navy)
                                            MetadataLine("وضعیت ثبت‌شده",version.status)
                                            MetadataLine("تاریخ اثرگذاری",version.effectiveFrom.ifBlank { "ثبت نشده" })
                                            MetadataLine("تاریخ ثبت",java.text.DateFormat.getDateTimeInstance().format(java.util.Date(version.recordedAt)))
                                            Text("منبع: ${version.sourceName.ifBlank { "ثبت نشده" }}",fontSize=11.sp,color=Color.Gray)
                                            if (version.changeSummary.isNotBlank()) Text("شرح تغییر: ${version.changeSummary}",modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,fontSize=12.sp,color=Color.Gray)
                                            Spacer(Modifier.height(8.dp))
                                            TextButton(onClick={compareVersion=version}) { Text("مقایسه با نسخه جاری") }
                                            Text("متن این نسخه",fontWeight=FontWeight.SemiBold,color=Green)
                                            Text(version.bodyText.ifBlank { "متنی برای این نسخه ذخیره نشده است." },modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,lineHeight=23.sp)
                                            Spacer(Modifier.height(8.dp))
                                            TextButton(onClick={
                                                historyVisible=false
                                                // The document view remains the current catalogue text.
                                            }) { Text("بازگشت به نسخه جاری") }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)) {
                            Column(Modifier.padding(16.dp),horizontalAlignment=Alignment.End) {
                                MetadataLine("دسته‌بندی",doc.category)
                                MetadataLine("مرجع",doc.issuer.ifBlank { "ثبت نشده" })
                                MetadataLine("شماره سند",doc.documentNumber.ifBlank { "ثبت نشده" })
                                MetadataLine("تاریخ تصویب",doc.approvalDate.ifBlank { "ثبت نشده" })
                                MetadataLine("تاریخ انتشار",doc.publicationDate.ifBlank { "ثبت نشده" })
                                MetadataLine("تاریخ اجرا",doc.effectiveDate.ifBlank { "ثبت نشده" })
                                MetadataLine("وضعیت اعتبار",doc.status)
                                if (doc.status == DocumentStatus.UNVERIFIED) {
                                    Spacer(Modifier.height(8.dp))
                                    Card(
                                        Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                                    ) {
                                        Text(
                                            "هشدار: این رکورد هنوز از نظر متن کامل، اصلاحیه‌ها و وضعیت اعتبار بررسی نهایی نشده است. پیش از استناد حقوقی، منبع رسمی و آخرین اصلاحات را کنترل کنید.",
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            textAlign = TextAlign.End,
                                            fontSize = 13.sp,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                if (doc.localFileName.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { selectedPdf = File(context.filesDir, "transport_safety_library/${doc.localFileName}") to doc.title },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("مشاهده فایل PDF آفلاین")
                                    }
                                }
                                Divider()
                                Spacer(Modifier.height(12.dp))
                                Text(doc.bodyText.ifBlank { "متن سند هنوز ثبت نشده است." },modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,lineHeight=25.sp)
                                Spacer(Modifier.height(12.dp))
                                Text("منبع: ${doc.sourceName.ifBlank { "ثبت نشده" }}",color=Color.Gray,fontSize=12.sp)
                                if (doc.sourceUrl.isNotBlank()) {
                                    val parsedSource = Uri.parse(doc.sourceUrl)
                                    val validWebSource = parsedSource.scheme == "https" || parsedSource.scheme == "http"
                                    if (validWebSource) {
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = { webPageUrl = doc.sourceUrl },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Outlined.OpenInNew, contentDescription = null)
                                            Spacer(Modifier.width(7.dp))
                                            Text(if (doc.sourceName.contains("غیررسمی")) "مشاهده نسخه بازنشرشده (غیررسمی)" else "مشاهده متن در منبع")
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { provisionsVisible = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.Article, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("مشاهده مواد و تبصره‌های ثبت‌شده")
                                }
                                OutlinedButton(
                                    onClick={
                                        historyVisible=true
                                        historyLoading=true
                                    },
                                    modifier=Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.History,contentDescription=null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("مشاهده تاریخچه نسخه‌ها")
                                }
                                TextButton(onClick={selectedDocument=null; historyVisible=false; provisionsVisible=false; historyVersions=emptyList()}) { Text("بازگشت") }
                            }
                        }
                    }
                }
                query.isNotBlank() -> {
                    Text("نتایج جست‌وجوی آفلاین",modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,fontWeight=FontWeight.Bold,color=Navy,fontSize=17.sp)
                    Spacer(Modifier.height(8.dp))
                    when {
                        searchError -> Text("در جست‌وجوی محلی خطایی رخ داد.",modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,color=Red)
                        results.isEmpty() -> Text("سندی با این عبارت در کتابخانهٔ محلی پیدا نشد. اسناد پس از بررسی منبع رسمی به کتابخانه افزوده می‌شوند.",modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,color=Color.Gray,lineHeight=23.sp)
                        else -> LazyColumn(modifier=Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=20.dp)) {
                            items(results.size) { index ->
                                val doc = results[index]
                                Card(onClick={selectedDocument=doc},modifier=Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White),shape=RoundedCornerShape(14.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(14.dp),horizontalAlignment=Alignment.End) {
                                        Text(doc.title,fontWeight=FontWeight.Bold,color=Navy,textAlign=TextAlign.End)
                                        Text("${doc.category}  •  ${doc.status}",fontSize=11.sp,color=Color.Gray)
                                        if (doc.issuer.isNotBlank()) Text(doc.issuer,fontSize=11.sp,color=Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
                selected == "ضوابط فنی" -> {
                    OfflineTechnicalLibraryScreen(
                        database = database,
                        onBack = { selected = null },
                        onOpenDocument = { doc ->
                            selectedDocument = doc
                            selected = null
                            historyVisible = false
                        }
                    )
                }
                selected == "فهرست موضوعی" -> {
                    LegalTaxonomyScreen(
                        database = database,
                        onBack = { selected = null },
                        onOpenDocument = { doc ->
                            selectedDocument = doc
                            selected = null
                            historyVisible = false
                        },
                        ownerMode = BuildConfig.OWNER_MODE,
                        onManageTopicDocuments = { topic -> selectedTopicDocs = topic }
                    )
                }
                selected == "منابع رسمی" -> {
                    OfficialSourcesScreen(
                        onBack = { selected = null },
                        onOpenSource = { webPageUrl = it }
                    )
                }
                selected != null -> {
                    UserDocumentsScreen(
                        category = selected!!,
                        database = database,
                        ownerMode = BuildConfig.OWNER_MODE,
                        onBack = { selected = null }
                    )
                }
                else -> {
                    Text("دسترسی سریع به کتابخانه تخصصی",modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,fontWeight=FontWeight.Bold,color=Navy,fontSize=17.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyVerticalGrid(columns=GridCells.Fixed(2),modifier=Modifier.weight(1f),contentPadding=PaddingValues(bottom=20.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        items(sections) { item ->
                            Card(onClick={selected=item.title},modifier=Modifier.fillMaxWidth().height(122.dp),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=Color.White),elevation=CardDefaults.cardElevation(2.dp)) {
                                Column(Modifier.fillMaxSize().padding(13.dp),horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.SpaceBetween) {
                                    Icon(item.icon,contentDescription=null,tint=Green,modifier=Modifier.size(27.dp))
                                    Column(horizontalAlignment=Alignment.End) {
                                        Text(item.title,fontWeight=FontWeight.Bold,color=Navy,fontSize=14.sp)
                                        Text(item.description,color=Color.Gray,fontSize=10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical=3.dp),horizontalArrangement=Arrangement.SpaceBetween) {
        Text(value,fontSize=12.sp,color=Navy)
        Text("$label:",fontSize=12.sp,color=Color.Gray)
    }
}


private data class OfficialSource(
    val title: String,
    val description: String,
    val url: String,
    val role: String
)

private val officialSources = listOf(
    OfficialSource(
        "سامانه ملی قوانین و مقررات جمهوری اسلامی ایران",
        "جست‌وجوی قوانین و مقررات و بررسی اطلاعات و وضعیت اسناد.",
        "https://qavanin.ir",
        "مرجع ملی قوانین و مقررات"
    ),
    OfficialSource(
        "پایگاه ملی اطلاع‌رسانی قوانین و مقررات",
        "درگاه اطلاع‌رسانی و دسترسی به مقررات منتشرشده.",
        "https://dotic.ir",
        "پایگاه اطلاع‌رسانی حقوقی"
    ),
    OfficialSource(
        "روزنامه رسمی جمهوری اسلامی ایران",
        "مرجع انتشار رسمی آگهی‌ها، قوانین و مقررات؛ نشانی سامانه ممکن است به مسیر جدید منتقل شود.",
        "https://rrk.ir",
        "مرجع انتشار رسمی"
    ),
    OfficialSource(
        "سازمان راهداری و حمل‌ونقل جاده‌ای",
        "اطلاعیه‌ها، دستورالعمل‌ها و اطلاعات سازمانی حوزه راهداری و حمل‌ونقل جاده‌ای.",
        "https://www.rmto.ir",
        "منبع سازمانی تخصصی"
    )
)

@Composable
private fun OfficialSourcesScreen(
    onBack: () -> Unit,
    onOpenSource: (String) -> Unit
) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.End
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick=onBack) { Text("بازگشت") }
            Text("منابع رسمی و سازمانی",fontWeight=FontWeight.Bold,color=Navy,fontSize=17.sp)
        }
        Card(
            Modifier.fillMaxWidth(),
            colors=CardDefaults.cardColors(containerColor=Color(0xFFFFF7E8)),
            shape=RoundedCornerShape(14.dp)
        ) {
            Text(
                "توجه: درج یک نشانی در این فهرست به معنی تأیید خودکار هر سند نیست. اعتبار، متن نهایی، اصلاحیه‌ها و تاریخ لازم‌الاجرا شدن هر سند باید جداگانه بررسی شود.",
                Modifier.fillMaxWidth().padding(13.dp),
                textAlign=TextAlign.End,
                color=Navy,
                fontSize=12.sp,
                lineHeight=21.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement=Arrangement.spacedBy(10.dp),
            contentPadding=PaddingValues(bottom=18.dp)
        ) {
            items(officialSources.size) { index ->
                val source = officialSources[index]
                Card(
                    Modifier.fillMaxWidth(),
                    colors=CardDefaults.cardColors(containerColor=Color.White),
                    shape=RoundedCornerShape(15.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(14.dp),
                        horizontalAlignment=Alignment.End
                    ) {
                        Text(source.title,fontWeight=FontWeight.Bold,color=Navy,fontSize=14.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(source.role,color=Green,fontSize=11.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(source.description,modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End,color=Color.Gray,fontSize=12.sp,lineHeight=21.sp)
                        Spacer(Modifier.height(7.dp))
                        Text(source.url,color=Navy,fontSize=11.sp)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick={ onOpenSource(source.url) },
                            modifier=Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.OpenInNew,contentDescription=null)
                            Spacer(Modifier.width(7.dp))
                            Text("مشاهده منبع در فتاح‌راه")
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun OfficialWebScreen(
    url: String,
    onBack: () -> Unit,
    onWebViewCreated: (WebView) -> Unit
) {
    val parsed = Uri.parse(url)
    val host = parsed.host ?: "منبع اینترنتی"
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.End) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("بازگشت به فتاح‌راه") }
            Column(horizontalAlignment = Alignment.End) {
                Text("مشاهده منبع", fontWeight = FontWeight.Bold, color = Navy)
                Text(host, fontSize = 11.sp, color = Green)
            }
        }
        Text(
            "این صفحه از وبگاه منبع بارگذاری می‌شود. دامنه مقصد در بالای صفحه مشخص است؛ برای مشاهده آن اینترنت لازم است.",
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            textAlign = TextAlign.End,
            color = Color.Gray,
            fontSize = 11.sp
        )
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val scheme = request?.url?.scheme?.lowercase()
                            return scheme != "https" && scheme != "http"
                        }
                    }
                    loadUrl(url)
                    onWebViewCreated(this)
                }
            }
        )
    }
}
