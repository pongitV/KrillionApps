package com.krillion.core.common.shizuku

import android.content.Context
import android.os.Process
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

    override fun execShell(command: String): String {
        return runCatching {
            val proc = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val code = proc.waitFor()
            "EXIT:$code\n$output"
        }.getOrElse { err ->
            "EXIT:1\n${err.message ?: "Command execution failed"}"
        }
    }
}
