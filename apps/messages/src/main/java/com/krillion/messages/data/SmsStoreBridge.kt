package com.krillion.messages.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.SmsManager
import com.krillion.messages.model.OtpAndSpamEngine
import com.krillion.messages.model.SmsContactOption
import com.krillion.messages.model.SmsItem
import com.krillion.messages.model.SmsThreadSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Ponte local via ContentResolver/Telephony.Sms para leitura de threads e envio de SMS.
 */
object SmsStoreBridge {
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
                    while (c.moveToNext() && count < 800) {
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

            val threads = allMessages.groupBy { it.address.ifBlank { it.threadId.toString() } }
                .values
                .map { group ->
                    val latest = group.maxBy { it.dateMillis }
                    val cleanDigits = latest.address.filter { it.isDigit() }.takeLast(8)
                    val displayName = nameCache[cleanDigits] ?: latest.address.ifBlank { "SMS" }
                    SmsThreadSummary(
                        threadId = latest.threadId,
                        address = latest.address,
                        displayName = displayName,
                        lastBody = latest.body,
                        lastDateMillis = latest.dateMillis,
                        unreadCount = group.count { !it.isRead && it.isIncoming },
                        messageCount = group.size,
                        detectedOtp = OtpAndSpamEngine.extractOtpCode(latest.body),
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

    /**
     * Lista contatos com telefone deduplicados por número para o seletor de destinatário.
     */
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
            return runCatching {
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
     * Tenta remover a conversa do provedor SMS do sistema (requer ser o app SMS padrão no Android).
     */
    fun deleteThread(context: Context, threadId: Long, address: String): Boolean = runCatching {
        val rows = if (threadId > 0L) {
            context.contentResolver.delete(
                Telephony.Sms.CONTENT_URI,
                "${Telephony.Sms.THREAD_ID} = ?",
                arrayOf(threadId.toString()),
            )
        } else if (address.isNotBlank()) {
            context.contentResolver.delete(
                Telephony.Sms.CONTENT_URI,
                "${Telephony.Sms.ADDRESS} = ?",
                arrayOf(address),
            )
        } else {
            0
        }
        rows > 0
    }.getOrDefault(false)
}
