package com.krillion.core.scanner

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.*

private fun decode(c: Context, source: Uri): Bitmap {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true; inSampleSize = 1 }
    fun read() = c.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, opts) }
    read()
    require(opts.outWidth > 0 && opts.outHeight > 0)
    while (maxOf(opts.outWidth, opts.outHeight) / opts.inSampleSize > 2400) opts.inSampleSize *= 2
    opts.inJustDecodeBounds = false
    val bitmap = requireNotNull(read())
    val angle = runCatching { c.contentResolver.openInputStream(source)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
    } }.getOrNull()
    val rotation = when (angle) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
    return if (rotation == 0f) bitmap else Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height,
        Matrix().apply { postRotate(rotation) }, true)
}

private fun recognize(bitmap: Bitmap): String {
    val image = InputImage.fromBitmap(bitmap, 0)
    val codes = runCatching {
        val scanner = BarcodeScanning.getClient()
        try { Tasks.await(scanner.process(image)).mapNotNull { it.rawValue } }
        finally { scanner.close() }
    }.getOrDefault(emptyList())
    val text = runCatching {
        val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try { Tasks.await(client.process(image)).text }
        finally { client.close() }
    }.getOrDefault("")
    return (codes + text).filter(String::isNotBlank).distinct().joinToString("\n\n")
}

suspend fun recognizePhoto(c: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = decode(c, uri)
        try { recognize(bitmap) } finally { bitmap.recycle() }
    }.getOrNull()
}

@Composable
fun ScanButton(onClick: () -> Unit) {
    IconButton(onClick) {
        Icon(Icons.Outlined.DocumentScanner, appString(R.string.scan_label), tint = Color.White)
    }
}

@Composable
fun ScanDialog(uri: Uri, close: () -> Unit) {
    val c = LocalContext.current
    val res = LocalAppResources.current
    val scope = rememberCoroutineScope()
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var result by remember(uri) { mutableStateOf<String?>(null) }
    var saved by androidx.compose.runtime.saveable.rememberSaveable(uri) { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun message(key: Int) = Toast.makeText(c, res.getString(key), Toast.LENGTH_SHORT).show()
    fun launch(intent: Intent) {
        runCatching { c.startActivity(intent) }.onFailure { message(R.string.scan_missing) }
    }
    LaunchedEffect(uri) {
        bitmap = withContext(Dispatchers.IO) { runCatching { decode(c, uri) }.getOrNull() }
        result = withContext(Dispatchers.IO) { bitmap?.let(::recognize).orEmpty() }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { target ->
        val image = bitmap
        if (target != null && image != null) scope.launch {
            busy = true
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val doc = PdfDocument()
                    try {
                        val page = doc.startPage(PdfDocument.PageInfo.Builder(image.width, image.height, 1).create())
                        page.canvas.drawBitmap(image, 0f, 0f, null)
                        doc.finishPage(page)
                        requireNotNull(c.contentResolver.openOutputStream(target)).use { doc.writeTo(it) }
                    } finally { doc.close() }
                }.isSuccess
            }
            if (ok) saved = target
            busy = false
            message(if (ok) R.string.scan_saved else R.string.scan_error)
        }
    }
    AlertDialog(onDismissRequest = { if (!busy) close() }, title = { Text(appString(R.string.scan_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                bitmap?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().heightIn(max = 220.dp)) }
                if (result == null || busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                else if (bitmap == null) Text(appString(R.string.scan_failed))
                else if (result.isNullOrBlank()) Text(appString(R.string.scan_empty))
                else {
                    TextButton({
                        launch(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            setPackage("com.krillion.notes")
                            putExtra(Intent.EXTRA_TEXT, result?.take(80000))
                        })
                    }) { Text(appString(R.string.scan_notes)) }
                    SelectionContainer { Text(result.orEmpty()) }
                }
                saved?.let { doc ->
                    TextButton({
                        launch(Intent(Intent.ACTION_VIEW).setDataAndType(doc, "application/pdf")
                            .setPackage("com.krillion.reader").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    }) { Text(appString(R.string.scan_reader)) }
                }
            }
        }, confirmButton = {
            TextButton({ save.launch("Krillion-${System.currentTimeMillis()}.pdf") }, enabled = bitmap != null && !busy) { Text(appString(R.string.scan_pdf)) }
        }, dismissButton = { TextButton(close, enabled = !busy) { Text(appString(R.string.scan_close)) } })
}
