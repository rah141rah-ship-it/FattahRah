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
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import ir.fattahrah.app.data.FattahRahDatabase
import ir.fattahrah.app.data.UserDocumentEntity
import ir.fattahrah.app.data.UserDocumentStorage
import ir.fattahrah.app.data.OwnerAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDocumentsScreen(
    category: String,
    displayCategory: String = category,
    database: FattahRahDatabase,
    ownerMode: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember(database) { database.userDocumentDao() }
    val documents by dao.observeByCategory(category).collectAsState(initial = emptyList())

    var treeUri by remember { mutableStateOf(UserDocumentStorage.savedTreeUri(context)) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var ownerUnlocked by remember { mutableStateOf(!ownerMode || OwnerAccess.isUnlocked(context)) }
    var ownerCode by remember { mutableStateOf("") }
    var ownerCodeConfirm by remember { mutableStateOf("") }
    var ownerCodeError by remember { mutableStateOf(false) }
    var ownerSetupMode by remember { mutableStateOf(ownerMode && !OwnerAccess.isConfigured(context)) }
    val ownerAccessGranted = ownerMode && ownerUnlocked
    DisposableEffect(ownerMode) {
        onDispose { if (ownerMode) OwnerAccess.lock(context) }
    }
    var selectedForDelete by remember { mutableStateOf<UserDocumentEntity?>(null) }
    var selectedForEdit by remember { mutableStateOf<UserDocumentEntity?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null && ownerAccessGranted) {
            scope.launch {
                busy = true
                error = null
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        )
                        UserDocumentStorage.rememberTree(context, uri)
                        UserDocumentStorage.restoreAndMigrate(context, uri, dao)
                    }
                    treeUri = uri
                } catch (e: Exception) {
                    error = "اتصال پوشه یا بازیابی اسناد انجام نشد: " + (e.message ?: "خطای نامشخص")
                } finally {
                    busy = false
                }
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && ownerAccessGranted) {
            pendingUri = uri
            val name = queryDisplayName(context, uri)
            title = name.substringBeforeLast('.').ifBlank { name }
            description = ""
            error = null
        }
    }

    LaunchedEffect(treeUri, category) {
        val uri = treeUri ?: return@LaunchedEffect
        try {
            withContext(Dispatchers.IO) {
                UserDocumentStorage.restoreAndMigrate(context, uri, dao)
            }
        } catch (e: Exception) {
            error = "پوشه ذخیره‌سازی در دسترس نیست؛ دوباره آن را انتخاب کنید."
        }
    }

    fun openDocument(document: UserDocumentEntity) {
        try {
            val uri = if (document.filePath.startsWith("content://")) {
                Uri.parse(document.filePath)
            } else {
                val file = File(context.filesDir, document.filePath)
                FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, document.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "بازکردن سند"))
        } catch (e: Exception) {
            error = "فایل در دسترس نیست یا برنامه‌ای برای بازکردن آن پیدا نشد."
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.End) {
        if (ownerMode && !ownerUnlocked) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                    Text(
                        if (ownerSetupMode) "تعریف رمز مدیریت مالک" else "دسترسی مدیریت مالک",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        if (ownerSetupMode)
                            "در اولین استفاده، یک رمز ۸ تا ۳۲ نویسه‌ای تعیین کنید و آن را در جای امنی نگه دارید. این رمز فقط روی همین گوشی ذخیره می‌شود."
                        else
                            "برای افزودن، ویرایش یا حذف اسناد، رمز مدیریت مالک را وارد کنید.",
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = ownerCode,
                        onValueChange = { if (it.length <= 32) ownerCode = it; ownerCodeError = false },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (ownerSetupMode) "رمز جدید مالک" else "رمز مدیریت مالک") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                    )
                    if (ownerSetupMode) {
                        OutlinedTextField(
                            value = ownerCodeConfirm,
                            onValueChange = { if (it.length <= 32) ownerCodeConfirm = it; ownerCodeError = false },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("تکرار رمز جدید") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                        )
                    }
                    if (ownerCodeError) {
                        Text(
                            if (ownerSetupMode) "رمزها باید یکسان و بین ۸ تا ۳۲ نویسه باشند."
                            else "رمز واردشده صحیح نیست.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = {
                            if (!busy && ownerCode.isNotBlank()) {
                                busy = true
                                scope.launch {
                                    val verified = withContext(Dispatchers.Default) {
                                        if (ownerSetupMode) OwnerAccess.configure(context, ownerCode, ownerCodeConfirm)
                                        else OwnerAccess.verifyAndUnlock(context, ownerCode)
                                    }
                                    ownerUnlocked = verified
                                    ownerCodeError = !verified
                                    if (verified) {
                                        ownerCode = ""
                                        ownerCodeConfirm = ""
                                        ownerSetupMode = false
                                    }
                                    busy = false
                                }
                            }
                        },
                        enabled = !busy && ownerCode.isNotBlank() &&
                            (!ownerSetupMode || ownerCodeConfirm.isNotBlank()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            when {
                                busy -> "در حال بررسی..."
                                ownerSetupMode -> "ثبت رمز و فعال‌سازی مدیریت"
                                else -> "فعال‌کردن دسترسی مدیریت"
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                if (ownerAccessGranted) {
                    TextButton(onClick = {
                        OwnerAccess.lock(context)
                        ownerUnlocked = false
                        ownerCode = ""
                    }) { Text("قفل مدیریت") }
                }
                TextButton(onClick = onBack) { Text("بازگشت") }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("اسناد این بخش", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(displayCategory, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        Text(
            "اسناد اختصاصی این بخش جدا از بانک قوانین تأییدشده نگهداری می‌شوند.",
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            textAlign = TextAlign.End,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )

        if (ownerAccessGranted) {
            OutlinedButton(
                onClick = { folderPicker.launch(treeUri) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (treeUri == null) "انتخاب پوشه ماندگار اسناد" else "تغییر / بازیابی پوشه اسناد")
            }
            Text(
                if (treeUri == null)
                    "یک پوشه در حافظه مشترک گوشی، ترجیحاً Documents/FattahRah، انتخاب کنید. فایل‌ها و فهرست پشتیبان در همان پوشه می‌مانند."
                else
                    "پوشه ذخیره‌سازی متصل است. برای بازیابی پس از نصب مجدد، همین پوشه را دوباره انتخاب کنید.",
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (treeUri == null) folderPicker.launch(null)
                    else filePicker.launch(arrayOf(
                        "application/pdf",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/vnd.ms-excel",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/vnd.ms-powerpoint",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                        "application/rtf",
                        "text/plain",
                        "text/csv",
                        "application/vnd.oasis.opendocument.text",
                        "application/vnd.oasis.opendocument.spreadsheet",
                        "application/vnd.oasis.opendocument.presentation",
                        "image/*"
                    ))
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy && treeUri != null
            ) {
                Icon(Icons.Outlined.AttachFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (treeUri == null) "ابتدا پوشه ذخیره‌سازی را انتخاب کنید" else "افزودن سند به این بخش")
            }
        }

        error?.let {
            Text(it, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), textAlign = TextAlign.End, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 6.dp))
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
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(documents, key = { it.id }) { document ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                            Text(document.title, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                            Text(document.originalFileName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (document.description.isNotBlank()) {
                                Text(document.description, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "افزوده‌شده: " + java.text.DateFormat.getDateInstance().format(java.util.Date(document.createdAt)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (ownerAccessGranted) {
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
                                TextButton(onClick = { openDocument(document) }) { Text("مشاهده فایل") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingUri != null && ownerAccessGranted) {
        AlertDialog(
            onDismissRequest = { if (!busy) pendingUri = null },
            title = { Text("ثبت سند در «$displayCategory»") },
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
                    val source = pendingUri ?: return@TextButton
                    val destination = treeUri ?: return@TextButton
                    busy = true
                    scope.launch {
                        var stored: DocumentFile? = null
                        try {
                            withContext(Dispatchers.IO) {
                                val root = UserDocumentStorage.root(context, destination)
                                    ?: throw IllegalStateException("پوشه ذخیره‌سازی در دسترس نیست.")
                                val originalName = queryDisplayName(context, source)
                                val mime = context.contentResolver.getType(source) ?: "application/octet-stream"
                                stored = UserDocumentStorage.copyIntoRoot(context, root, source, originalName, mime)
                                dao.insert(
                                    UserDocumentEntity(
                                        title = title.trim(),
                                        category = category,
                                        description = description.trim(),
                                        originalFileName = originalName,
                                        mimeType = mime,
                                        filePath = stored!!.uri.toString()
                                    )
                                )
                                UserDocumentStorage.addToManifest(context, destination, dao)
                            }
                            pendingUri = null
                            error = null
                        } catch (e: Exception) {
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
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("عنوان سند") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = editDescription, onValueChange = { editDescription = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Text("فایل اصلی و دسته‌بندی فعلی تغییر نمی‌کنند.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(enabled = editTitle.isNotBlank() && !busy, onClick = {
                    busy = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                dao.update(document.copy(title = editTitle.trim(), description = editDescription.trim()))
                                treeUri?.let { UserDocumentStorage.addToManifest(context, it, dao) }
                            }
                            selectedForEdit = null
                            error = null
                        } catch (e: Exception) {
                            error = "ویرایش سند انجام نشد: " + (e.message ?: "خطای نامشخص")
                        } finally {
                            busy = false
                        }
                    }
                }) {
                    Icon(Icons.Outlined.Save, contentDescription = null)
                    Text("ذخیره تغییرات")
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { selectedForEdit = null }) { Text("انصراف") } }
        )
    }

    selectedForDelete?.let { document ->
        AlertDialog(
            onDismissRequest = { selectedForDelete = null },
            title = { Text("حذف سند") },
            text = { Text("«${document.title}» از این بخش و پوشه ذخیره‌سازی حذف شود؟") },
            confirmButton = {
                TextButton(onClick = {
                    busy = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                UserDocumentStorage.deleteStoredFile(context, document.filePath)
                                dao.deleteById(document.id)
                                treeUri?.let { UserDocumentStorage.addToManifest(context, it, dao) }
                            }
                            error = null
                        } catch (e: Exception) {
                            error = "حذف سند کامل نشد: " + (e.message ?: "خطای نامشخص")
                        } finally {
                            busy = false
                        }
                    }
                    selectedForDelete = null
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { selectedForDelete = null }) { Text("انصراف") } }
        )
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String =
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
    } ?: "document"
