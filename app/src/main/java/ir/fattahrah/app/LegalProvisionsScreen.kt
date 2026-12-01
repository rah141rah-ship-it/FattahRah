package ir.fattahrah.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.fattahrah.app.data.DocumentEntity
import ir.fattahrah.app.data.LegalProvisionDao
import ir.fattahrah.app.data.LegalProvisionEntity

private val ProvisionNavy = Color(0xFF17283D)
private val ProvisionGreen = Color(0xFF168447)

@Composable
fun LegalProvisionsScreen(
    document: DocumentEntity,
    dao: LegalProvisionDao,
    onBack: () -> Unit,
    onOpenSource: (String) -> Unit
) {
    val provisions by dao.observeByDocument(document.id).collectAsState(initial = emptyList())

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.End) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                Text("بازگشت")
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("مواد و تبصره‌ها", fontWeight = FontWeight.Bold, color = ProvisionNavy, fontSize = 17.sp)
                Text(document.title, color = ProvisionGreen, fontSize = 11.sp, textAlign = TextAlign.End)
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7E8)),
            shape = RoundedCornerShape(13.dp)
        ) {
            Text(
                "متن‌های ثبت‌شده از منبع رسمی استخراج شده‌اند؛ وضعیت هر ماده جداگانه نمایش داده می‌شود. تا تکمیل بازبینی حقوقی و کنترل همه اصلاحیه‌ها، این بخش را جایگزین بررسی نسخه جاری قانون نکنید.",
                Modifier.fillMaxWidth().padding(12.dp),
                textAlign = TextAlign.End,
                color = ProvisionNavy,
                fontSize = 11.sp,
                lineHeight = 19.sp
            )
        }
        Spacer(Modifier.height(9.dp))

        if (provisions.isEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Text(
                    "هنوز ماده‌ای به‌صورت ساختاریافته برای این سند ثبت نشده است.",
                    Modifier.fillMaxWidth().padding(16.dp),
                    textAlign = TextAlign.End,
                    color = Color.Gray
                )
            }
        } else {
            Text(
                "${provisions.size} مدخل ثبت‌شده",
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                color = Color.Gray,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(provisions, key = { it.id }) { provision ->
                    ProvisionCard(provision = provision, onOpenSource = onOpenSource)
                }
            }
        }
    }
}

@Composable
private fun ProvisionCard(
    provision: LegalProvisionEntity,
    onOpenSource: (String) -> Unit
) {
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
                listOf(provision.numberLabel, provision.heading).filter { it.isNotBlank() }.joinToString(" ـ "),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                fontWeight = FontWeight.Bold,
                color = ProvisionNavy,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(5.dp))
            Text(
                provision.validityStatus,
                color = if (provision.validityStatus.contains("منسوخ")) Color(0xFFB3261E) else ProvisionGreen,
                fontSize = 10.sp
            )
            if (provision.effectiveFrom.isNotBlank()) {
                Text("تاریخ اثر: ${provision.effectiveFrom}", color = Color.Gray, fontSize = 10.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                provision.bodyText,
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Justify,
                color = ProvisionNavy,
                fontSize = 13.sp,
                lineHeight = 23.sp
            )
            if (provision.sourceNote.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                Text(
                    provision.sourceNote,
                    Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                    color = Color.Gray,
                    fontSize = 10.sp,
                    lineHeight = 17.sp
                )
            }
            if (provision.sourceUrl.startsWith("https://") || provision.sourceUrl.startsWith("http://")) {
                TextButton(onClick = { onOpenSource(provision.sourceUrl) }) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("بررسی در منبع")
                }
            }
        }
    }
}
