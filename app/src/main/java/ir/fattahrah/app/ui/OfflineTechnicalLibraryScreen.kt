package ir.fattahrah.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.fattahrah.app.data.DocumentEntity
import ir.fattahrah.app.data.FattahRahDatabase

private val LibraryNavy = Color(0xFF17283D)
private val LibraryGreen = Color(0xFF168447)

@Composable
fun OfflineTechnicalLibraryScreen(
    database: FattahRahDatabase,
    onBack: () -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit
) {
    val allDocuments by database.documentDao().observeAll().collectAsState(initial = emptyList())
    val documents = allDocuments
        .filter { it.sourceUrl.contains("transportsafety.ir", ignoreCase = true) }
        .sortedBy { it.title }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.End) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                Text("بازگشت")
            }
            Text("کتابخانه فنی آفلاین", fontWeight = FontWeight.Bold, color = LibraryNavy, fontSize = 17.sp)
        }
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.End) {
                Text("اسناد دریافت‌شده از transportsafety.ir", fontWeight = FontWeight.Bold, color = LibraryNavy)
                Text(
                    "فایل‌های PDF در حافظه داخلی برنامه نگهداری می‌شوند و برای مشاهده بدون اینترنت در دسترس هستند. استخراج متن برای جست‌وجوی کامل، در مرحله جداگانه و کنترل‌شده انجام خواهد شد. نسخه و وضعیت اعتبار هر سند در مشخصات همان سند جداگانه نمایش داده می‌شود.",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                    color = Color.Gray,
                    fontSize = 12.sp,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(6.dp))
                Text("تعداد اسناد: ${documents.size}", color = LibraryGreen, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(10.dp))
        if (documents.isEmpty()) {
            Text(
                "کتابخانه هنوز وارد نشده است. در صورت وجود بسته PDF در این نسخه، ورود آن در نخستین اجرای برنامه انجام می‌شود.",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                color = Color.Gray
            )
        } else {
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(documents, key = { it.id }) { document ->
                    Card(
                        onClick = { onOpenDocument(document) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(13.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = "PDF", tint = LibraryGreen)
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(document.title, fontWeight = FontWeight.Bold, color = LibraryNavy, textAlign = TextAlign.End)
                                Text(
                                    if (document.localFileName.isNotBlank()) "PDF آفلاین آماده مشاهده" else "فایل محلی ثبت نشده",
                                    color = if (document.localFileName.isNotBlank()) LibraryGreen else Color.Gray,
                                    fontSize = 11.sp
                                )
                                Text(document.versionLabel, color = Color.Gray, fontSize = 10.sp, textAlign = TextAlign.End)
                            }
                        }
                    }
                }
            }
        }
    }
}
