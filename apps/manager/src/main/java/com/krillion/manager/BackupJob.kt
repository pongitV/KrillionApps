package com.krillion.manager

import android.app.job.*
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionSecretBox
import com.krillion.core.common.backup.KrillionSuiteBackupArchive
import com.krillion.manager.data.*
import com.krillion.manager.model.KrillionAppCatalog
import java.io.File
import java.net.URI
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

internal fun webFolder(url: String) = runCatching {
    val uri = URI(url)
    uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.rawUserInfo == null &&
        uri.query == null && uri.fragment == null && uri.normalize() == uri && uri.port in -1..65535
}.getOrDefault(false)

internal object BackupSchedule {
    private const val ID = 72619
    private val gate = Mutex()
    private fun config(c: Context) = File(c.noBackupFilesDir, "scheduled-backup")
    fun active(c: Context) = c.getSystemService(JobScheduler::class.java).getPendingJob(ID) != null
    private fun status(c: Context) = File(c.noBackupFilesDir, "scheduled-status")
    fun last(c: Context) = runCatching { status(c).readText() }.getOrDefault("")

    suspend fun configure(c: Context, values: JSONObject?) = withContext(Dispatchers.IO) {
        gate.withLock {
            val jobs = c.getSystemService(JobScheduler::class.java)
            val file = config(c)
            if (values == null) {
                jobs.cancel(ID)
                check(!file.exists() || file.delete())
                return@withLock
            }
            require(values.getString("password").isNotBlank())
            val remote = values.getString("remote")
            require(remote.isEmpty() || webFolder(remote))
            val days = if (values.getBoolean("weekly")) 7L else 1L
            val job = JobInfo.Builder(ID, ComponentName(c, BackupJob::class.java))
                .setPeriodic(TimeUnit.DAYS.toMillis(days))
                .setPersisted(true).setRequiresBatteryNotLow(true).setRequiresStorageNotLow(true)
                .build()
            val sealed = KrillionSecretBox.encrypt(values.toString())
            check(KrillionSecretBox.isEncrypted(sealed))
            val before = if (file.exists()) file.readText() else null
            AtomicFileStore.writeTextAtomic(file, sealed)
            try {
                check(jobs.schedule(job) == JobScheduler.RESULT_SUCCESS)
            } catch (ex: Exception) {
                if (before == null) file.delete() else AtomicFileStore.writeTextAtomic(file, before)
                throw ex
            }
        }
    }

    suspend fun runBackup(c: Context) = withContext(Dispatchers.IO) {
        gate.withLock {
            var result = c.getString(R.string.schedule_error)
            val now = LocalDateTime.now()
            val name = "Krillion-${now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"))}.krillion-backup"
            val tmp = File.createTempFile("snapshot-", ".tmp", c.cacheDir)
            try {
                val values = JSONObject(KrillionSecretBox.decrypt(config(c).readText()))
                val password = values.getString("password")
                check(password.isNotBlank())
                val apps = KrillionAppCatalog.allApps
                val installed = InstalledAppsInspector.inspectAll(c, apps)
                val snapshots = UniversalSuiteBackupClient.exportAllInstalledApps(c, apps, installed)
                check(snapshots.isNotEmpty())
                tmp.outputStream().use { KrillionSuiteBackupArchive.writeSuiteArchive(snapshots, password, it) }
                ensureActive()
                val tree = Uri.parse(values.getString("folder"))
                val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
                val resolver = c.contentResolver
                val doc = requireNotNull(DocumentsContract.createDocument(resolver, parent, "application/octet-stream", name))
                try {
                    requireNotNull(resolver.openOutputStream(doc)).use { dst ->
                        tmp.inputStream().use { check(it.copyTo(dst) == tmp.length()) }
                    }
                } catch (ex: Exception) {
                    runCatching { DocumentsContract.deleteDocument(resolver, doc) }
                    throw ex
                }
                val count = installed.values.count { it.installed }
                result = c.getString(R.string.schedule_local, snapshots.size, count)
                val url = values.getString("remote")
                if (url.isNotBlank()) {
                    ensureActive()
                    result += " · " + c.getString(if (runCatching { upload(url, name, tmp, values) }.isSuccess)
                        R.string.schedule_sent else R.string.schedule_unsent)
                }
            } finally {
                tmp.delete()
                AtomicFileStore.writeTextAtomic(status(c), now.withNano(0).toString().replace('T', ' ') + "\n" + result)
            }
        }
    }

    private fun upload(folder: String, name: String, file: File, values: JSONObject) {
        require(webFolder(folder))
        val conn = URI(folder.trimEnd('/') + "/" + name).toURL().openConnection() as HttpsURLConnection
        try {
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.requestMethod = "PUT"
            conn.doOutput = true
            conn.setFixedLengthStreamingMode(file.length())
            conn.setRequestProperty("If-None-Match", "*")
            conn.setRequestProperty("Content-Type", "application/octet-stream")
            val account = values.getString("account")
            if (account.isNotEmpty()) {
                val basic = Base64.getEncoder().encodeToString((account + ":" + values.getString("token")).toByteArray())
                conn.setRequestProperty("Authorization", "Basic $basic")
            }
            conn.outputStream.use { dst -> file.inputStream().use { it.copyTo(dst) } }
            check(conn.responseCode in 200..299)
        } finally { conn.disconnect() }
    }
}

class BackupJob : JobService() {
    private var task: Job? = null
    override fun onStartJob(params: JobParameters): Boolean {
        task = CoroutineScope(Dispatchers.Main).launch {
            runCatching { BackupSchedule.runBackup(applicationContext) }
            if (isActive) jobFinished(params, false)
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean {
        task?.cancel()
        return false
    }
}
