package ir.fattahrah.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.ImageView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File

@Composable
fun OfflinePdfScreen(file: File, title: String, onBack: () -> Unit) {
    val pageCount = remember(file.absolutePath) { pdfPageCount(file).coerceAtLeast(1) }
    var page by remember(file.absolutePath) { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("بازگشت به سند") }
            Text(title, color = Color(0xFF17283D), fontWeight = FontWeight.Bold)
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = { if (page < pageCount - 1) page++ }, enabled = page < pageCount - 1) { Text("صفحه بعد") }
            Text("صفحه ${page + 1} از $pageCount", color = Color(0xFF17283D))
            Button(onClick = { if (page > 0) page-- }, enabled = page > 0) { Text("صفحه قبل") }
        }
        AndroidView(
            modifier = Modifier.fillMaxSize().padding(top = 8.dp),
            factory = { context -> PdfPageImageView(context) },
            update = { it.showPage(file, page) }
        )
    }
}

private fun pdfPageCount(file: File): Int = try {
    val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    descriptor.use { PdfRenderer(it).use { renderer -> renderer.pageCount } }
} catch (_: Exception) {
    1
}

private class PdfPageImageView(context: Context) : ImageView(context) {
    private var displayedKey = ""
    private var rendered: Bitmap? = null

    init {
        scaleType = ScaleType.FIT_CENTER
        setBackgroundColor(android.graphics.Color.WHITE)
        adjustViewBounds = true
    }

    fun showPage(file: File, index: Int) {
        val key = "${file.absolutePath}:$index"
        if (displayedKey == key || !file.exists()) return
        displayedKey = key
        try {
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val safeIndex = index.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(safeIndex).use { page ->
                        val targetWidth = 1500
                        val targetHeight = (targetWidth.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        rendered?.recycle()
                        rendered = bitmap
                        setImageBitmap(bitmap)
                    }
                }
            }
        } catch (_: Exception) {
            displayedKey = ""
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        setImageDrawable(null)
        rendered?.recycle()
        rendered = null
        displayedKey = ""
    }
}
