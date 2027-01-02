package com.krillion.files.ui

import android.app.DownloadManager
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.locale.appString
import com.krillion.files.R
import kotlinx.coroutines.*

private data class Transfer(val id: Long, val name: String, val loaded: Long, val size: Long, val status: Int)

@Composable
internal fun DownloadsCard() {
    val c = LocalContext.current
    val service = remember(c) { c.getSystemService(DownloadManager::class.java) }
    var url by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf(emptyList<Transfer>()) }
    if (open) LaunchedEffect(service) {
        while (isActive) {
            rows = withContext(Dispatchers.IO) {
                runCatching {
                    service.query(DownloadManager.Query()).use { cursor ->
                        buildList {
                            while (cursor.moveToNext() && size < 20) {
                                fun number(key: String) = cursor.getLong(cursor.getColumnIndexOrThrow(key))
                                add(Transfer(number(DownloadManager.COLUMN_ID),
                                    cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)).orEmpty(),
                                    number(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
                                    number(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),
                                    number(DownloadManager.COLUMN_STATUS).toInt()))
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }
            delay(1800)
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton({ open = !open }) { Text(appString(R.string.transfer_title)) }
            if (open) {
                OutlinedTextField(url, { url = it.trim(); failed = false }, Modifier.fillMaxWidth(),
                    singleLine = true, label = { Text("https://") })
                val uri = Uri.parse(url)
                Button({
                    failed = runCatching {
                        val file = uri.lastPathSegment.orEmpty().replace(Regex("[^\\p{L}\\p{N}._-]"), "_")
                            .trim('.').takeLast(120).ifBlank { "file-${System.currentTimeMillis()}" }
                        val request = DownloadManager.Request(uri).setTitle(file)
                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, file)
                        check(service.enqueue(request) > 0)
                        url = ""
                    }.isFailure
                }, enabled = uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null) {
                    Text(appString(R.string.transfer_start))
                }
                if (failed) Text(appString(R.string.transfer_error), color = MaterialTheme.colorScheme.error)
                rows.forEach { row ->
                    Text(row.name, maxLines = 2)
                    when (row.status) {
                        DownloadManager.STATUS_SUCCESSFUL -> TextButton({
                            failed = runCatching {
                                val file = requireNotNull(service.getUriForDownloadedFile(row.id))
                                c.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(file, service.getMimeTypeForDownloadedFile(row.id))
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                            }.isFailure
                        }) { Text(appString(R.string.transfer_open)) }
                        DownloadManager.STATUS_FAILED -> Text(appString(R.string.transfer_error))
                        else -> {
                            if (row.size > 0) LinearProgressIndicator({ (row.loaded.toFloat()/row.size).coerceIn(0f,1f) }, Modifier.fillMaxWidth())
                            else LinearProgressIndicator(Modifier.fillMaxWidth())
                            TextButton({
                                runCatching {
                                    service.query(DownloadManager.Query().setFilterById(row.id)
                                        .setFilterByStatus(DownloadManager.STATUS_RUNNING or DownloadManager.STATUS_PAUSED or DownloadManager.STATUS_PENDING))
                                        .use { if (it.moveToFirst()) service.remove(row.id) }
                                }
                            }) { Text(appString(android.R.string.cancel)) }
                        }
                    }
                }
            }
        }
    }
}
