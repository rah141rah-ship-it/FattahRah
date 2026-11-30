package ir.fattahrah.app

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import ir.fattahrah.app.data.FattahRahDatabase
import ir.fattahrah.app.data.UserDocumentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDocumentsScreen(category: String, database: FattahRahDatabase, ownerMode: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val documents by database.userDocumentDao().observeByCategory(category).collectAsState(initial = emptyList())
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var selectedForDelete by remember { mutableStateOf<UserDocumentEntity?>(null) }
    var selectedForEdit by remember { mutableStateOf<UserDocumentEntity?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && ownerMode) {
            pendingUri = uri
            title = queryDisplayName(context, uri).substringBeforeLast('.').ifBlank { queryDisplayName(context, uri) }
            description = ""
            error = null
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.End) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("بازگشت") }
            Column(horizontalAlignment = Alignment.End) {
                Text("اسناد این بخش", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        Text(
            "اسناد این دسته جدا از بانک قوانین تأییدشده نگهداری می‌شوند.",
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            textAlign = TextAlign.End,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        if (ownerMode) {
            Button(
                onClick = { picker.launch(arrayOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain", "image/*")) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy
            ) {
                Icon(Icons.Outlined.AttachFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("افزودن سند به این بخش")
            }
        }
        Spacer(Modifier.height(12.dp))
        if (documents.isEmpty()) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text("هنوز سندی در این بخش ثبت نشده است.", textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(documents, key = { it.id }) { document ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                            Text(document.title, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                            Text(document.originalFileName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (document.description.isNotBlank()) Text(document.description, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, style = MaterialTheme.typography.bodySmall)
                            Text("افزوده‌شده: " + java.text.DateFormat.getDateInstance().format(java.util.Date(document.createdAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (ownerMode) {
                                    TextButton(onClick = {
                                        editTitle = document.title
                                        editDescription = document.description
                                        selectedForEdit = document
                                        error = null
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = null)
                                        Text("ویرایش")
                                    }
                                    TextButton(onClick = { selectedForDelete = document }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = null)
                                        Text("حذف")
                                    }
                                }
                                TextButton(onClick = {
                                    try {
                                        val file = File(context.filesDir, document.filePath)
                                        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, document.mimeType)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "بازکردن سند"))
                                    } catch (_: Exception) {
                                        error = "برنامه‌ای برای بازکردن این نوع فایل پیدا نشد."
                                    }
                                }) { Text("مشاهده فایل") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingUri != null && ownerMode) {
        AlertDialog(
            onDismissRequest = { if (!busy) pendingUri = null },
            title = { Text("ثبت سند در «$category»") },
            text = {
                Column {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان سند") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات (اختیاری)") }, minLines = 2)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(enabled = title.isNotBlank() && !busy, onClick = {
                    val uri = pendingUri ?: return@TextButton
                    busy = true
                    scope.launch {
                        var copiedFile: File? = null
                        try {
                            withContext(Dispatchers.IO) {
                                val directory = File(context.filesDir, "user_documents").apply { mkdirs() }
                                val storedName = UUID.randomUUID().toString()
                                val target = File(directory, storedName)
                                context.contentResolver.openInputStream(uri)?.use { input ->
                                    target.outputStream().use { output -> input.copyTo(output) }
                                } ?: throw IllegalStateException("امکان خواندن فایل انتخاب‌شده وجود ندارد.")
                                copiedFile = target
                                database.userDocumentDao().insert(
                                    UserDocumentEntity(
                                        title = title.trim(),
                                        category = category,
                                        description = description.trim(),
                                        originalFileName = queryDisplayName(context, uri),
                                        mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream",
                                        filePath = "user_documents/$storedName"
                                    )
                                )
                            }
                            pendingUri = null
                            error = null
                        } catch (e: Exception) {
                            copiedFile?.delete()
                            error = "ذخیره سند انجام نشد: " + (e.message ?: "خطای نامشخص")
                        } finally {
                            busy = false
                        }
                    }
                }) { Text(if (busy) "در حال ذخیره..." else "ذخیره در این بخش") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { pendingUri = null }) { Text("انصراف") } }
        )
    }

    selectedForEdit?.let { document ->
        AlertDialog(
            onDismissRequest = { if (!busy) selectedForEdit = null },
            title = { Text("ویرایش مشخصات سند") },
            text = {
                Column {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("عنوان سند") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editDescription,
                        onValueChange = { editDescription = it },
                        label = { Text("توضیحات") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "فایل اصلی و دسته‌بندی فعلی در این ویرایش تغییر نمی‌کنند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = editTitle.isNotBlank() && !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    database.userDocumentDao().update(
                                        document.copy(
                                            title = editTitle.trim(),
                                            description = editDescription.trim()
                                        )
                                    )
                                }
                                selectedForEdit = null
                                error = null
                            } catch (e: Exception) {
                                error = "ویرایش سند انجام نشد: " + (e.message ?: "خطای نامشخص")
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) { Text(if (busy) "در حال ذخیره..." else "ذخیره تغییرات") }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { selectedForEdit = null }) { Text("انصراف") }
            }
        )
    }

    selectedForDelete?.let { document ->
        AlertDialog(
            onDismissRequest = { selectedForDelete = null },
            title = { Text("حذف سند") },
            text = { Text("«${document.title}» از این بخش و حافظه برنامه حذف شود؟") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            database.userDocumentDao().deleteById(document.id)
                            File(context.filesDir, document.filePath).delete()
                        }
                    }
                    selectedForDelete = null
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { selectedForDelete = null }) { Text("انصراف") } }
        )
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String =
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
    } ?: "document"
