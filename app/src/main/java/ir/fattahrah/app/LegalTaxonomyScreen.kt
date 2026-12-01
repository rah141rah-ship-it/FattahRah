package ir.fattahrah.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material3.*
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.fattahrah.app.data.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private val TNavy = Color(0xFF17283D)
private val TGreen = Color(0xFF168447)

@Composable
fun LegalTaxonomyScreen(
    database: FattahRahDatabase,
    onBack: () -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit,
    ownerMode: Boolean = false,
    onManageTopicDocuments: (LegalTopicEntity) -> Unit = {}
) {
    var parent by remember { mutableStateOf<LegalTopicEntity?>(null) }
    var selected by remember { mutableStateOf<LegalTopicEntity?>(null) }
    val dao = remember(database) { database.legalTopicDao() }
    val roots by dao.observeRootTopics().collectAsState(initial = emptyList())

    val childFlow: Flow<List<LegalTopicEntity>> = remember(parent?.id) {
        parent?.id?.let { dao.observeChildren(it) } ?: flowOf(emptyList())
    }
    val children by childFlow.collectAsState(initial = emptyList())

    val docsFlow: Flow<List<DocumentEntity>> = remember(selected?.id) {
        selected?.id?.let { dao.observeDocuments(it) } ?: flowOf(emptyList())
    }
    val docs by docsFlow.collectAsState(initial = emptyList())

    val provisionsFlow: Flow<List<LegalProvisionEntity>> = remember(selected?.id) {
        selected?.id?.let { dao.observeProvisions(it) } ?: flowOf(emptyList())
    }
    val provisions by provisionsFlow.collectAsState(initial = emptyList())

    // Android system back follows the same hierarchy as the visible back control.
    BackHandler(enabled = selected != null || parent != null) {
        when {
            selected != null -> selected = null
            parent != null -> parent = null
            else -> onBack()
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.End) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("صفحه اصلی") }
                TextButton(onClick = {
                    when {
                        selected != null -> selected = null
                        parent != null -> parent = null
                        else -> onBack()
                    }
                }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                    Text("بازگشت")
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("فهرست موضوعی قوانین", fontWeight = FontWeight.Bold, color = TNavy, fontSize = 18.sp)
                Text(selected?.title ?: parent?.title ?: "انتخاب حوزه تخصصی", color = TGreen, fontSize = 11.sp)
            }
        }

        if (selected != null) {
            if (ownerMode) {
                OutlinedButton(
                    onClick = { selected?.let(onManageTopicDocuments) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("مدیریت اسناد اختصاصی این زیرشاخه")
                }
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "اسناد مرتبط با این زیرشاخه",
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                color = TNavy,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            if (docs.isEmpty() && provisions.isEmpty()) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Text(
                        "هنوز سند یا ماده‌ای به این زیرشاخه متصل نشده است. خالی بودن این شاخه به معنی نبود قانون مرتبط نیست.",
                        Modifier.fillMaxWidth().padding(16.dp),
                        textAlign = TextAlign.End,
                        color = Color.Gray,
                        lineHeight = 23.sp
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    if (docs.isNotEmpty()) {
                        item {
                            Text(
                                "اسناد مادر",
                                Modifier.fillMaxWidth().padding(top = 4.dp),
                                textAlign = TextAlign.End,
                                color = TGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(docs, key = { "doc-${it.id}" }) { doc ->
                            Card(
                                Modifier.fillMaxWidth().clickable { onOpenDocument(doc) },
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(doc.title, fontWeight = FontWeight.Bold, color = TNavy, textAlign = TextAlign.End)
                                    Text("${doc.status} • ${doc.issuer}", color = Color.Gray, fontSize = 11.sp)
                                    Text("مشاهده شناسنامه و متن سند", color = TGreen, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    if (provisions.isNotEmpty()) {
                        item {
                            Text(
                                "مواد و تبصره‌های متصل به این موضوع",
                                Modifier.fillMaxWidth().padding(top = 8.dp),
                                textAlign = TextAlign.End,
                                color = TGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(provisions, key = { "provision-${it.id}" }) { provision ->
                            Card(
                                Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        listOf(provision.numberLabel, provision.heading)
                                            .filter { it.isNotBlank() }.joinToString(" — ")
                                            .ifBlank { "ماده / تبصره بدون عنوان" },
                                        fontWeight = FontWeight.Bold,
                                        color = TNavy,
                                        textAlign = TextAlign.End
                                    )
                                    if (provision.bodyText.isNotBlank()) {
                                        Text(
                                            provision.bodyText.take(360) + if (provision.bodyText.length > 360) "…" else "",
                                            Modifier.fillMaxWidth().padding(top = 6.dp),
                                            textAlign = TextAlign.End,
                                            color = Color.DarkGray,
                                            lineHeight = 21.sp,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Text(
                                        "وضعیت: ${provision.validityStatus}",
                                        Modifier.padding(top = 6.dp),
                                        color = Color.Gray,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        "این ماده به یک سند مادر در کتابخانه متصل است.",
                                        color = Color.Gray,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val topics = if (parent == null) roots else children
            if (ownerMode && parent != null) {
                OutlinedButton(
                    onClick = { parent?.let(onManageTopicDocuments) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("مدیریت اسناد اختصاصی این حوزه اصلی")
                }
                Spacer(Modifier.height(8.dp))
            }
            Text(
                if (parent == null) "۱۵ حوزه اصلی تخصصی" else "زیرشاخه‌های این حوزه",
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                color = TNavy,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(topics, key = { it.id }) { topic ->
                    Card(
                        Modifier.fillMaxWidth().clickable {
                            if (parent == null) parent = topic else selected = topic
                        },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.AccountTree, null, tint = TGreen)
                            Column(
                                Modifier.weight(1f).padding(horizontal = 10.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(topic.title, fontWeight = FontWeight.SemiBold, color = TNavy, textAlign = TextAlign.End)
                                Text(
                                    if (parent == null) "مشاهده زیرشاخه‌ها" else "مشاهده اسناد و مواد مرتبط",
                                    color = Color.Gray,
                                    fontSize = 11.sp
                                )
                            }
                            Text(topic.id, color = TGreen, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Text(
            "انتساب ماده به موضوع فقط پس از بررسی محتوای همان ماده انجام می‌شود؛ وضعیت تأیید حقوقی مستقل باقی می‌ماند.",
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            textAlign = TextAlign.End,
            color = Color.Gray,
            fontSize = 10.sp
        )
    }
}
