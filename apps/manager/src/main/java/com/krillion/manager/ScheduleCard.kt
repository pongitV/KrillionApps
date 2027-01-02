package com.krillion.manager

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
internal fun ScheduleCard() {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(BackupSchedule.active(c)) }
    var last by remember { mutableStateOf(BackupSchedule.last(c)) }
    var busy by remember { mutableStateOf(false) }
    var show by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    fun perform(work: suspend () -> Unit) {
        busy = true
        error = false
        scope.launch {
            error = runCatching { work() }.isFailure
            last = BackupSchedule.last(c)
            active = BackupSchedule.active(c)
            busy = false
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(appString(R.string.schedule_title), style = MaterialTheme.typography.titleMedium)
            if (last.isNotBlank()) Text(last, style = MaterialTheme.typography.bodySmall)
            if (error) Text(appString(R.string.schedule_error), color = MaterialTheme.colorScheme.error)
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (active) {
                Button({ perform { BackupSchedule.runBackup(c) } }, enabled = !busy) { Text(appString(R.string.schedule_now)) }
                TextButton({ perform { BackupSchedule.configure(c, null) } }, enabled = !busy) { Text(appString(R.string.schedule_stop)) }
            } else OutlinedButton({ show = true }, enabled = !busy) { Text(appString(R.string.schedule_set)) }
        }
    }
    if (!show) return
    var folder by remember { mutableStateOf<Uri?>(null) }
    var pass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var weekly by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) folder = uri
    }
    @Composable fun field(label: Int, text: String, secret: Boolean = false, update: (String) -> Unit) {
        OutlinedTextField(text, update, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(appString(label)) },
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None)
    }
    AlertDialog(onDismissRequest = { show = false },
        title = { Text(appString(R.string.schedule_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(appString(R.string.schedule_help))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(!weekly, { weekly = false }, { Text(appString(R.string.schedule_daily)) })
                    FilterChip(weekly, { weekly = true }, { Text(appString(R.string.schedule_weekly)) })
                }
                OutlinedButton({ choose.launch(null) }) { Text(folder?.lastPathSegment ?: appString(R.string.schedule_folder)) }
                field(R.string.schedule_password, pass, true) { pass = it }
                field(R.string.schedule_repeat, confirm, true) { confirm = it }
                field(R.string.schedule_url, url) { url = it.trim() }
                if (url.isNotEmpty()) {
                    if (!webFolder(url)) Text(appString(R.string.schedule_invalid), color = MaterialTheme.colorScheme.error)
                    field(R.string.schedule_account, account) { account = it.trim() }
                    field(R.string.schedule_token, token, true) { token = it }
                }
            }
        }, confirmButton = {
            Button({
                val tree = requireNotNull(folder)
                val config = JSONObject().put("folder",tree.toString()).put("password",pass).put("weekly",weekly)
                    .put("remote",url).put("account",if (url.isEmpty()) "" else account)
                    .put("token",if (url.isEmpty()) "" else token)
                show = false
                perform {
                    c.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    BackupSchedule.configure(c,config)
                }
            }, enabled = folder != null && pass.trim().length >= 8 && pass == confirm &&
                (url.isBlank() || webFolder(url) && ':' !in account && (token.isEmpty() || account.isNotBlank()))) {
                Text(appString(R.string.schedule_set))
            }
        }, dismissButton = { TextButton({ show = false }) { Text(appString(android.R.string.cancel)) } })
}
