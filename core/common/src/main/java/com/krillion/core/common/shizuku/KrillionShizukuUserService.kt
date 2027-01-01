package com.krillion.core.common.shizuku

import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.Process
import java.io.File
import java.io.FileOutputStream
import kotlin.system.exitProcess

/**
 * Privileged Shizuku UserService running under shell (UID 2000) or root (UID 0).
 */
class KrillionShizukuUserService : IKrillionShizukuService.Stub {
    constructor() : super()

    @Suppress("UNUSED_PARAMETER")
    constructor(context: Context?) : super()

    override fun destroy() {
        exitProcess(0)
    }

    override fun getUid(): Int = Process.myUid()

    override fun execShell(command: String) = execute(command, "", 15_000L)

    override fun execute(command: String, input: String, timeoutMs: Long): String = runCatching {
        val proc = ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start()
        val output = StringBuffer()
        val reader = kotlin.concurrent.thread(isDaemon = true) {
            runCatching {
                proc.inputStream.bufferedReader().use { stream ->
                    val buffer = CharArray(4096)
                    while (true) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        output.append(buffer, 0, minOf(count, 65536 - output.length))
                    }
                }
            }
        }
        kotlin.concurrent.thread(isDaemon = true) {
            runCatching { proc.outputStream.bufferedWriter().use { it.write(input) } }
        }
        val done = proc.waitFor(timeoutMs.coerceIn(1000L, 120000L), java.util.concurrent.TimeUnit.MILLISECONDS)
        if (!done) proc.destroyForcibly()
        reader.join(500)
        if (reader.isAlive) runCatching { proc.inputStream.close() }
        val status = if (done) proc.exitValue() else 124
        val suffix = if (output.length >= 65536) "\n[…]" else ""
        "EXIT:$status\n$output$suffix"
    }.getOrElse { "EXIT:1\n${it.message}" }

    override fun installApkFd(
        pfd: ParcelFileDescriptor?,
        sizeBytes: Long,
        allowDowngrade: Boolean,
        selfUpdate: Boolean,
        relaunchPackage: String?,
    ): String {
        if (pfd == null || sizeBytes <= 0L) {
            return "EXIT:1\nInvalid APK file descriptor or size"
        }
        return runCatching {
            if (!selfUpdate) {
                val cmd = buildList {
                    add("pm")
                    add("install")
                    add("-r")
                    if (allowDowngrade) add("-d")
                    add("-S")
                    add(sizeBytes.toString())
                }
                val proc = ProcessBuilder(cmd)
                    .redirectErrorStream(true)
                    .start()
                ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
                    proc.outputStream.use { out ->
                        input.copyTo(out, bufferSize = 32 * 1024)
                        out.flush()
                    }
                }
                val output = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val code = proc.waitFor()
                "EXIT:$code\n$output"
            } else {
                val tmpApk = File.createTempFile("krillion_upd_", ".apk", File("/data/local/tmp"))
                runCatching {
                    tmpApk.setReadable(false, false)
                    tmpApk.setWritable(false, false)
                    tmpApk.setReadable(true, true)
                    tmpApk.setWritable(true, true)
                }
                ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
                    FileOutputStream(tmpApk).use { out ->
                        input.copyTo(out, bufferSize = 32 * 1024)
                        out.flush()
                    }
                }
                val safePath = tmpApk.absolutePath
                val downgradeFlag = if (allowDowngrade) "-d " else ""
                val safePkg = relaunchPackage?.trim()
                    ?.takeIf { Regex("^[A-Za-z0-9._]+$").matches(it) }
                    .orEmpty()
                val relaunchCmd = if (safePkg.isNotEmpty()) {
                    "; monkey -p '$safePkg' -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1"
                } else {
                    ""
                }
                val script =
                    "nohup sh -c 'sleep 1; pm install -r ${downgradeFlag}\"$safePath\" >/dev/null 2>&1; " +
                        "rm -f \"$safePath\"${relaunchCmd}' >/dev/null 2>&1 &"
                val proc = ProcessBuilder("sh", "-c", script)
                    .redirectErrorStream(true)
                    .start()
                val code = proc.waitFor()
                if (code == 0) {
                    "EXIT:0\nSuccess (self-update scheduled)"
                } else {
                    runCatching { tmpApk.delete() }
                    "EXIT:$code\nFailed to schedule self-update"
                }
            }
        }.getOrElse { err ->
            runCatching { pfd.close() }
            "EXIT:1\n${err.message ?: "APK installation failed"}"
        }
    }
}
