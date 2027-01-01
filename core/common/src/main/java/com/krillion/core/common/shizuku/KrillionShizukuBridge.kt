package com.krillion.core.common.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import rikka.shizuku.Shizuku
import java.io.File

enum class ShizukuStatus {
    NOT_INSTALLED,
    STOPPED,
    PERMISSION_REQUIRED,
    READY_ADB,
    READY_ROOT,
}

data class ShizukuState(
    val status: ShizukuStatus = ShizukuStatus.NOT_INSTALLED,
    val uid: Int = -1,
) {
    val isReady: Boolean
        get() = status == ShizukuStatus.READY_ADB || status == ShizukuStatus.READY_ROOT
}

/**
 * Unified Shizuku + Root bridge shared across the Krillion suite.
 * Uses Shizuku UserService (AIDL) instead of deprecated newProcess.
 */
object KrillionShizukuBridge {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    private const val REQUEST_CODE_SHIZUKU = 7401
    private val serviceMutex = Mutex()

    private val _state = MutableStateFlow(ShizukuState())
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    @Volatile
    private var initialized = false

    @Volatile
    private var appContextRef: Context? = null

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        appContextRef?.let { refresh(it) }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        appContextRef?.let { refresh(it) }
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
        if (requestCode == REQUEST_CODE_SHIZUKU) {
            appContextRef?.let { refresh(it) }
        }
    }

    fun init(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    runCatching {
                        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
                        Shizuku.addBinderDeadListener(binderDeadListener)
                        Shizuku.addRequestPermissionResultListener(permissionListener)
                    }
                    initialized = true
                }
            }
        }
        refresh(appCtx)
    }

    fun refresh(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val next = runCatching {
            val installed = isShizukuInstalled(appCtx)
            if (!installed) {
                ShizukuState(ShizukuStatus.NOT_INSTALLED, -1)
            } else if (!Shizuku.pingBinder()) {
                ShizukuState(ShizukuStatus.STOPPED, -1)
            } else if (Shizuku.isPreV11()) {
                ShizukuState(ShizukuStatus.STOPPED, -1)
            } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                ShizukuState(ShizukuStatus.PERMISSION_REQUIRED, -1)
            } else {
                val uid = runCatching { Shizuku.getUid() }.getOrDefault(2000)
                val status = if (uid == 0) ShizukuStatus.READY_ROOT else ShizukuStatus.READY_ADB
                ShizukuState(status, uid)
            }
        }.getOrElse {
            ShizukuState(ShizukuStatus.STOPPED, -1)
        }
        _state.value = next
    }

    fun isShizukuInstalled(context: Context): Boolean = runCatching {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    }.getOrDefault(false)

    fun isReady(): Boolean = runCatching {
        Shizuku.pingBinder() &&
            !Shizuku.isPreV11() &&
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun isRootAvailable(): Boolean {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/vendor/bin/su", "/su/bin/su")
        return paths.any { File(it).exists() }
    }

    fun requestPermission(): Boolean = runCatching {
        if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return@runCatching false
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            appContextRef?.let { refresh(it) }
            return@runCatching true
        }
        Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
        true
    }.getOrDefault(false)

    fun openShizukuApp(context: Context): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
        if (launch != null) {
            return runCatching {
                context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }
        return runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        }.getOrDefault(false)
    }

    fun parseExecShellResult(raw: String): Result<String> {
        if (!raw.startsWith("EXIT:")) {
            return Result.success(raw.trim())
        }
        val newlineIdx = raw.indexOf('\n')
        val codeStr = if (newlineIdx > 5) raw.substring(5, newlineIdx) else raw.substring(5)
        val exitCode = codeStr.trim().toIntOrNull() ?: 1
        val body = if (newlineIdx >= 0 && newlineIdx + 1 <= raw.length) {
            raw.substring(newlineIdx + 1).trim()
        } else {
            ""
        }
        return if (exitCode == 0) {
            Result.success(body)
        } else {
            Result.failure(IllegalStateException(body.ifBlank { "Exit $exitCode" }))
        }
    }

    suspend fun runShizukuCommand(
        context: Context,
        command: String,
        timeoutMs: Long = 15_000L,
        input: String = "",
    ): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (!isReady()) {
            refresh(appCtx)
            return@withContext Result.failure(IllegalStateException("Shizuku is not ready or permission not granted"))
        }
        serviceMutex.withLock {
            runCatching {
                val args = Shizuku.UserServiceArgs(
                    ComponentName(appCtx.packageName, KrillionShizukuUserService::class.java.name),
                )
                    .daemon(false)
                    .processNameSuffix("krillion_shizuku")
                    .debuggable(false)
                    .version(3)

                val connected = CompletableDeferred<IKrillionShizukuService>()
                val connection = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                        val iface = IKrillionShizukuService.Stub.asInterface(service)
                        if (iface != null) {
                            connected.complete(iface)
                        } else {
                            connected.completeExceptionally(IllegalStateException("Null Shizuku service binder"))
                        }
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        if (!connected.isCompleted) {
                            connected.completeExceptionally(IllegalStateException("Shizuku service disconnected"))
                        }
                    }
                }

                Shizuku.bindUserService(args, connection)
                try {
                    val raw = withTimeout(timeoutMs) {
                        val service = connected.await()
                        service.execute(command, input, timeoutMs)
                    }
                    parseExecShellResult(raw).getOrThrow()
                } finally {
                    runCatching { Shizuku.unbindUserService(args, connection, true) }
                }
            }
        }
    }

    suspend fun installApkSilently(
        context: Context,
        apkFile: File,
        allowDowngrade: Boolean = false,
        selfUpdate: Boolean = false,
        timeoutMs: Long = 90_000L,
    ): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (!isReady()) {
            refresh(appCtx)
            return@withContext Result.failure(IllegalStateException("Shizuku is not ready or permission not granted"))
        }
        if (!apkFile.isFile || apkFile.length() <= 0L) {
            return@withContext Result.failure(IllegalArgumentException("Invalid APK file"))
        }
        serviceMutex.withLock {
            runCatching {
                val pfd = ParcelFileDescriptor.open(apkFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val args = Shizuku.UserServiceArgs(
                    ComponentName(appCtx.packageName, KrillionShizukuUserService::class.java.name),
                )
                    .daemon(false)
                    .processNameSuffix("krillion_shizuku")
                    .debuggable(false)
                    .version(3)

                val connected = CompletableDeferred<IKrillionShizukuService>()
                val connection = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                        val iface = IKrillionShizukuService.Stub.asInterface(service)
                        if (iface != null) {
                            connected.complete(iface)
                        } else {
                            connected.completeExceptionally(IllegalStateException("Null Shizuku service binder"))
                        }
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        if (!connected.isCompleted) {
                            connected.completeExceptionally(IllegalStateException("Shizuku service disconnected"))
                        }
                    }
                }

                Shizuku.bindUserService(args, connection)
                try {
                    val raw = withTimeout(timeoutMs) {
                        val service = connected.await()
                        service.installApkFd(
                            pfd,
                            apkFile.length(),
                            allowDowngrade,
                            selfUpdate,
                            appCtx.packageName,
                        )
                    }
                    val body = parseExecShellResult(raw).getOrThrow()
                    if (!body.contains("Success", ignoreCase = true)) {
                        error(body.ifBlank { "Install failed" })
                    }
                    body
                } finally {
                    runCatching { pfd.close() }
                    runCatching { Shizuku.unbindUserService(args, connection, true) }
                }
            }
        }
    }

    suspend fun runRootCommand(command: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val proc = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
            val output = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val exitCode = proc.waitFor()
            if (exitCode != 0) error(output.ifBlank { "Exit $exitCode" })
            output.trim()
        }
    }

    suspend fun runPrivilegedCommand(
        context: Context,
        command: String,
    ): Result<String> {
        if (isReady()) {
            return runShizukuCommand(context, command)
        }
        if (isRootAvailable()) {
            return runRootCommand(command)
        }
        return Result.failure(IllegalStateException("Neither Shizuku nor Root access is available"))
    }
}
