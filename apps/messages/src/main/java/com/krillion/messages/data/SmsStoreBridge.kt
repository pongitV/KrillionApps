package com.krillion.messages.data

import android.app.role.RoleManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.SmsManager
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.messages.model.OtpAndSpamEngine
import com.krillion.messages.model.SmsContactOption
import com.krillion.messages.model.SmsItem
import com.krillion.messages.model.SmsThreadSummary
import com.krillion.messages.widget.MessagesWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SmsDeleteResult(
    val deletedFromSystem: Boolean,
    val deletedRows: Int,
    val needsSystemPermission: Boolean,
)

/**
 * Ponte local via ContentResolver/Telephony.Sms para leitura, exclusão real em todo o sistema
 * (SMS + MMS + Threads), envio e integração opcional com Shizuku (`WRITE_SMS`).
 */
object SmsStoreBridge {
    private fun normalizeAddressKey(address: String, threadId: Long): String {
        val digits = address.filter { it.isDigit() }
        return if (digits.length >= 7) {
            digits.takeLast(8)
        } else {
            address.trim().lowercase().ifBlank { threadId.toString() }
        }
    }

    fun isDefaultSmsApp(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            rm?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
        }
    }.getOrDefault(false)

    fun createRequestDefaultSmsIntent(context: Context): Intent? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java) ?: return@runCatching null
            rm.createRequestRoleIntent(RoleManager.ROLE_SMS)
        } else {
            Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
                putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
            }
        }
    }.getOrNull()

    suspend fun ensureWriteSmsViaShizuku(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (!KrillionShizukuBridge.isReady()) return@withContext false
        val pkg = context.packageName
        val res = KrillionShizukuBridge.runShizukuCommand(context, "appops set $pkg WRITE_SMS allow")
        res.isSuccess
    }

    suspend fun queryAllMessages(context: Context, hasContactsPerm: Boolean): Pair<List<SmsItem>, List<SmsThreadSummary>> =
        withContext(Dispatchers.IO) {
            val nameCache = if (hasContactsPerm) loadContactNames(context) else emptyMap()
            val allMessages = mutableListOf<SmsItem>()
            runCatching {
                val projection = arrayOf(
                    Telephony.Sms._ID,
                    Telephony.Sms.THREAD_ID,
                    Telephony.Sms.ADDRESS,
                    Telephony.Sms.BODY,
                    Telephony.Sms.DATE,
                    Telephony.Sms.TYPE,
                    Telephony.Sms.READ,
                )
                context.contentResolver.query(
                    Telephony.Sms.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${Telephony.Sms.DATE} DESC",
                )?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(Telephony.Sms._ID)
                    val thCol = c.getColumnIndex(Telephony.Sms.THREAD_ID)
                    val addrCol = c.getColumnIndex(Telephony.Sms.ADDRESS)
                    val bodyCol = c.getColumnIndex(Telephony.Sms.BODY)
                    val dateCol = c.getColumnIndex(Telephony.Sms.DATE)
                    val typeCol = c.getColumnIndex(Telephony.Sms.TYPE)
                    val readCol = c.getColumnIndex(Telephony.Sms.READ)
                    var count = 0
                    while (c.moveToNext() && count < 1000) {
                        val type = if (typeCol >= 0) c.getInt(typeCol) else Telephony.Sms.MESSAGE_TYPE_INBOX
                        allMessages += SmsItem(
                            id = c.getString(idCol).orEmpty(),
                            threadId = if (thCol >= 0) c.getLong(thCol) else 0L,
                            address = (if (addrCol >= 0) c.getString(addrCol) else null).orEmpty(),
                            body = (if (bodyCol >= 0) c.getString(bodyCol) else null).orEmpty(),
                            dateMillis = if (dateCol >= 0) c.getLong(dateCol) else 0L,
                            isIncoming = type == Telephony.Sms.MESSAGE_TYPE_INBOX,
                            isRead = if (readCol >= 0) c.getInt(readCol) == 1 else true,
                        )
                        count++
                    }
                }
            }

            val threads = allMessages.groupBy { normalizeAddressKey(it.address, it.threadId) }
                .values
                .map { group ->
                    val latest = group.maxBy { it.dateMillis }
                    val cleanDigits = latest.address.filter { it.isDigit() }.takeLast(8)
                    val displayName = nameCache[cleanDigits] ?: latest.address.ifBlank { "SMS" }
                    val threadIds = group.mapNotNull { it.threadId.takeIf { id -> id > 0L } }.toSet()
                    val addresses = group.mapNotNull { it.address.takeIf(String::isNotBlank) }.toSet()
                    SmsThreadSummary(
                        threadId = latest.threadId,
                        address = latest.address,
                        displayName = displayName,
                        lastBody = latest.body,
                        lastDateMillis = latest.dateMillis,
                        unreadCount = group.count { !it.isRead && it.isIncoming },
                        messageCount = group.size,
                        detectedOtp = OtpAndSpamEngine.extractOtpCode(latest.body),
                        threadIds = threadIds,
                        addresses = addresses,
                    )
                }
                .sortedByDescending { it.lastDateMillis }

            allMessages to threads
        }

    private fun loadContactNames(context: Context): Map<String, String> = runCatching {
        val map = hashMapOf<String, String>()
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null,
            null,
            null,
        )?.use { c ->
            val nCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val pCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (c.moveToNext()) {
                val name = (if (nCol >= 0) c.getString(nCol) else null).orEmpty()
                val num = (if (pCol >= 0) c.getString(pCol) else null).orEmpty()
                val key = num.filter { it.isDigit() }.takeLast(8)
                if (key.isNotEmpty() && name.isNotBlank()) map.putIfAbsent(key, name)
            }
        }
        map
    }.getOrDefault(emptyMap())

    suspend fun queryContacts(context: Context, hasContactsPerm: Boolean): List<SmsContactOption> =
        withContext(Dispatchers.IO) {
            if (!hasContactsPerm) return@withContext emptyList()
            runCatching {
                val seenNumbers = HashSet<String>()
                val out = mutableListOf<SmsContactOption>()
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ),
                    null,
                    null,
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
                )?.use { c ->
                    val nCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val pCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    while (c.moveToNext()) {
                        val rawName = (if (nCol >= 0) c.getString(nCol) else null).orEmpty().trim()
                        val rawNum = (if (pCol >= 0) c.getString(pCol) else null).orEmpty().trim()
                        val normalized = rawNum.filter { it.isDigit() || it == '+' }
                        if (normalized.isEmpty()) continue
                        if (seenNumbers.add(normalized)) {
                            out += SmsContactOption(
                                name = rawName.ifBlank { rawNum },
                                number = rawNum,
                            )
                        }
                    }
                }
                out.sortedBy { it.name.lowercase() }
            }.getOrDefault(emptyList())
        }

    fun sendSms(context: Context, recipient: String, body: String, hasSendPerm: Boolean): Boolean {
        val cleanRecipient = recipient.trim()
        val cleanBody = body.trim()
        if (cleanRecipient.isEmpty() || cleanBody.isEmpty()) return false
        if (hasSendPerm) {
            val sentOk = runCatching {
                val mgr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
                val parts = mgr.divideMessage(cleanBody)
                if (parts.size > 1) {
                    mgr.sendMultipartTextMessage(cleanRecipient, null, parts, null, null)
                } else {
                    mgr.sendTextMessage(cleanRecipient, null, cleanBody, null, null)
                }
                true
            }.getOrDefault(false)

            if (sentOk && isDefaultSmsApp(context)) {
                runCatching {
                    val values = ContentValues().apply {
                        put(Telephony.Sms.ADDRESS, cleanRecipient)
                        put(Telephony.Sms.BODY, cleanBody)
                        put(Telephony.Sms.DATE, System.currentTimeMillis())
                        put(Telephony.Sms.READ, 1)
                        put(Telephony.Sms.SEEN, 1)
                        put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                    }
                    context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
                    context.contentResolver.notifyChange(Telephony.MmsSms.CONTENT_URI, null)
                    context.contentResolver.notifyChange(Telephony.Sms.CONTENT_URI, null)
                    MessagesWidgetProvider.requestUpdate(context)
                }
            }
            return sentOk
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(cleanRecipient)}")).apply {
            putExtra("sms_body", cleanBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /**
     * Apaga conversas inteiras do provedor do sistema (Threads + SMS + MMS),
     * sincronizando a exclusão com todos os apps de mensagem do aparelho.
     * Se não for app SMS padrão e Shizuku estiver pronto, concede `WRITE_SMS` e tenta novamente.
     */
    suspend fun deleteThreads(context: Context, threads: Collection<SmsThreadSummary>): SmsDeleteResult =
        withContext(Dispatchers.IO) {
            if (threads.isEmpty()) return@withContext SmsDeleteResult(false, 0, false)
            val cr = context.contentResolver

            fun attemptDelete(): Int {
                var totalRows = 0
                threads.forEach { thread ->
                    val tids = thread.threadIds.ifEmpty {
                        if (thread.threadId > 0L) setOf(thread.threadId) else emptySet()
                    }
                    tids.forEach { tid ->
                        totalRows += runCatching {
                            cr.delete(
                                Uri.withAppendedPath(Telephony.Threads.CONTENT_URI, tid.toString()),
                                null,
                                null,
                            )
                        }.getOrDefault(0)
                        totalRows += runCatching {
                            cr.delete(
                                Telephony.Sms.CONTENT_URI,
                                "${Telephony.Sms.THREAD_ID} = ?",
                                arrayOf(tid.toString()),
                            )
                        }.getOrDefault(0)
                        totalRows += runCatching {
                            cr.delete(
                                Telephony.Mms.CONTENT_URI,
                                "${Telephony.Mms.THREAD_ID} = ?",
                                arrayOf(tid.toString()),
                            )
                        }.getOrDefault(0)
                    }
                    val addrs = thread.addresses.ifEmpty {
                        if (thread.address.isNotBlank()) setOf(thread.address) else emptySet()
                    }
                    addrs.forEach { addr ->
                        totalRows += runCatching {
                            cr.delete(
                                Telephony.Sms.CONTENT_URI,
                                "${Telephony.Sms.ADDRESS} = ?",
                                arrayOf(addr),
                            )
                        }.getOrDefault(0)
                    }
                }
                return totalRows
            }

            var rows = attemptDelete()
            val isDefault = isDefaultSmsApp(context)
            if (rows == 0 && !isDefault && ensureWriteSmsViaShizuku(context)) {
                rows = attemptDelete()
            }
            if (rows > 0) {
                runCatching {
                    cr.notifyChange(Telephony.MmsSms.CONTENT_URI, null)
                    cr.notifyChange(Telephony.Sms.CONTENT_URI, null)
                    MessagesWidgetProvider.requestUpdate(context)
                }
            }
            SmsDeleteResult(
                deletedFromSystem = rows > 0,
                deletedRows = rows,
                needsSystemPermission = rows == 0 && !isDefault,
            )
        }

    suspend fun deleteThread(context: Context, threadId: Long, address: String): Boolean =
        deleteThreads(
            context,
            listOf(
                SmsThreadSummary(
                    threadId = threadId,
                    address = address,
                    displayName = address,
                    lastBody = "",
                    lastDateMillis = 0L,
                    unreadCount = 0,
                    messageCount = 0,
                ),
            ),
        ).deletedFromSystem

    suspend fun deleteMessagesByIds(context: Context, messageIds: Collection<String>): SmsDeleteResult =
        withContext(Dispatchers.IO) {
            val ids = messageIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (ids.isEmpty()) return@withContext SmsDeleteResult(false, 0, false)
            val cr = context.contentResolver

            fun attemptDelete(): Int {
                var totalRows = 0
                ids.forEach { id ->
                    val uriRows = runCatching {
                        cr.delete(Uri.withAppendedPath(Telephony.Sms.CONTENT_URI, id), null, null)
                    }.getOrDefault(0)
                    totalRows += if (uriRows > 0) {
                        uriRows
                    } else {
                        runCatching {
                            cr.delete(Telephony.Sms.CONTENT_URI, "${Telephony.Sms._ID} = ?", arrayOf(id))
                        }.getOrDefault(0)
                    }
                }
                return totalRows
            }

            var rows = attemptDelete()
            val isDefault = isDefaultSmsApp(context)
            if (rows == 0 && !isDefault && ensureWriteSmsViaShizuku(context)) {
                rows = attemptDelete()
            }
            if (rows > 0) {
                runCatching {
                    cr.notifyChange(Telephony.MmsSms.CONTENT_URI, null)
                    cr.notifyChange(Telephony.Sms.CONTENT_URI, null)
                    MessagesWidgetProvider.requestUpdate(context)
                }
            }
            SmsDeleteResult(
                deletedFromSystem = rows > 0,
                deletedRows = rows,
                needsSystemPermission = rows == 0 && !isDefault,
            )
        }

    suspend fun markThreadsRead(context: Context, threadIds: Collection<Long>): Boolean =
        withContext(Dispatchers.IO) {
            val ids = threadIds.filter { it > 0L }.distinct()
            if (ids.isEmpty()) return@withContext false
            val cr = context.contentResolver

            fun attemptUpdate(): Int {
                var total = 0
                val values = ContentValues().apply {
                    put(Telephony.Sms.READ, 1)
                    put(Telephony.Sms.SEEN, 1)
                }
                ids.forEach { tid ->
                    total += runCatching {
                        cr.update(
                            Telephony.Sms.CONTENT_URI,
                            values,
                            "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0",
                            arrayOf(tid.toString()),
                        )
                    }.getOrDefault(0)
                }
                return total
            }

            var updated = attemptUpdate()
            if (updated == 0 && !isDefaultSmsApp(context) && ensureWriteSmsViaShizuku(context)) {
                updated = attemptUpdate()
            }
            if (updated > 0) {
                runCatching {
                    cr.notifyChange(Telephony.MmsSms.CONTENT_URI, null)
                    cr.notifyChange(Telephony.Sms.CONTENT_URI, null)
                    MessagesWidgetProvider.requestUpdate(context)
                }
            }
            updated > 0
        }
}
