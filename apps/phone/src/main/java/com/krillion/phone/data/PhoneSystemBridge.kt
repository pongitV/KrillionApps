package com.krillion.phone.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Environment
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.Settings
import android.telephony.SubscriptionManager
import com.krillion.phone.model.CallDirection
import com.krillion.phone.model.CallLogEntry
import com.krillion.phone.model.DialContactEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class SimSlotInfo(
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
)

/**
 * Contato completo unificado (substitui o app standalone de Contatos) com múltiplos
 * telefones, e-mails, organização e sincronização de anotações para o Krillion Notes.
 */
data class RichContactEntry(
    val contactId: String,
    val displayName: String,
    val phones: List<Pair<String, String>>, // (number, label)
    val emails: List<String>,
    val organization: String = "",
)

/**
 * Ponte local para chamadas, contatos completos (T9 + ficha), Dual SIM, notas em Markdown e DTMF.
 */
object PhoneSystemBridge {
    private var toneGenerator: ToneGenerator? = null

    suspend fun queryCallLogs(context: Context): List<CallLogEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val result = mutableListOf<CallLogEntry>()
            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION,
            )
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC",
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numCol = c.getColumnIndex(CallLog.Calls.NUMBER)
                val nameCol = c.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val typeCol = c.getColumnIndex(CallLog.Calls.TYPE)
                val dateCol = c.getColumnIndex(CallLog.Calls.DATE)
                val durCol = c.getColumnIndex(CallLog.Calls.DURATION)
                var count = 0
                while (c.moveToNext() && count < 500) {
                    val dir = when (if (typeCol >= 0) c.getInt(typeCol) else 0) {
                        CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                        CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                        CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
                        CallLog.Calls.REJECTED_TYPE -> CallDirection.REJECTED
                        CallLog.Calls.BLOCKED_TYPE -> CallDirection.BLOCKED
                        else -> CallDirection.UNKNOWN
                    }
                    result += CallLogEntry(
                        id = c.getString(idCol).orEmpty(),
                        number = (if (numCol >= 0) c.getString(numCol) else null).orEmpty(),
                        cachedName = (if (nameCol >= 0) c.getString(nameCol) else null).orEmpty(),
                        direction = dir,
                        dateMillis = if (dateCol >= 0) c.getLong(dateCol) else 0L,
                        durationSec = if (durCol >= 0) c.getLong(durCol) else 0L,
                    )
                    count++
                }
            }
            result
        }.getOrDefault(emptyList())
    }

    suspend fun queryContacts(context: Context): List<DialContactEntry> = withContext(Dispatchers.IO) {
        queryRichContacts(context).flatMap { rc ->
            rc.phones.map { (num, _) -> DialContactEntry(rc.displayName, num) }
        }
    }

    suspend fun queryRichContacts(context: Context): List<RichContactEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val names = LinkedHashMap<String, String>()
            val phonesMap = LinkedHashMap<String, MutableList<Pair<String, String>>>()
            val emailsMap = LinkedHashMap<String, MutableList<String>>()
            val seenPhones = HashSet<String>()

            val phoneProj = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.TYPE,
                ContactsContract.CommonDataKinds.Phone.LABEL,
            )
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                phoneProj,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            )?.use { c ->
                val idCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val typeCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
                val labelCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LABEL)
                while (c.moveToNext()) {
                    val cid = (if (idCol >= 0) c.getString(idCol) else null).orEmpty()
                    val name = (if (nameCol >= 0) c.getString(nameCol) else null).orEmpty().trim()
                    val num = (if (numCol >= 0) c.getString(numCol) else null).orEmpty().trim()
                    if (cid.isBlank() || num.isBlank()) continue
                    val normalized = num.filter { it.isDigit() || it == '+' }
                    if (!seenPhones.add("$cid|$normalized")) continue
                    val typeInt = if (typeCol >= 0) c.getInt(typeCol) else ContactsContract.CommonDataKinds.Phone.TYPE_OTHER
                    val customLabel = if (labelCol >= 0) c.getString(labelCol) else null
                    val typeLabel = ContactsContract.CommonDataKinds.Phone.getTypeLabel(context.resources, typeInt, customLabel).toString()
                    names.putIfAbsent(cid, name.ifBlank { num })
                    phonesMap.getOrPut(cid) { mutableListOf() }.add(num to typeLabel)
                }
            }

            val emailProj = arrayOf(
                ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                ContactsContract.CommonDataKinds.Email.ADDRESS,
            )
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                emailProj,
                null,
                null,
                null,
            )?.use { c ->
                val idCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
                val mailCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                while (c.moveToNext()) {
                    val cid = (if (idCol >= 0) c.getString(idCol) else null).orEmpty()
                    val mail = (if (mailCol >= 0) c.getString(mailCol) else null).orEmpty().trim()
                    if (cid.isNotBlank() && mail.isNotBlank() && cid in names) {
                        val list = emailsMap.getOrPut(cid) { mutableListOf() }
                        if (mail !in list) list.add(mail)
                    }
                }
            }

            names.entries.map { (cid, displayName) ->
                RichContactEntry(
                    contactId = cid,
                    displayName = displayName,
                    phones = phonesMap[cid].orEmpty(),
                    emails = emailsMap[cid].orEmpty(),
                )
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Grava a anotação sobre o contato como arquivo Markdown real dentro da pasta `Contacts`
     * do cofre compartilhado `Documents/KrillionNotes/Contacts/` para exibição automática no Krillion Notes.
     */
    fun writeContactNoteToNotesVault(
        context: Context,
        contactName: String,
        phones: List<Pair<String, String>>,
        emails: List<String>,
        noteBody: String,
    ): String? = runCatching {
        val safeFile = contactName.trim()
            .replace(Regex("[^A-Za-z0-9À-ÿ _-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .ifBlank { "Contact" } + ".md"
        val publicDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            "KrillionNotes/Contacts",
        )
        val targetDir = if (publicDir.mkdirs() || publicDir.canWrite()) {
            publicDir
        } else {
            File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "KrillionNotes/Contacts").apply { mkdirs() }
        }
        val outFile = File(targetDir, safeFile)
        val md = buildString {
            appendLine("# $contactName")
            appendLine()
            if (phones.isNotEmpty()) {
                appendLine("## Phones")
                phones.forEach { (num, lbl) -> appendLine("- $lbl: $num") }
                appendLine()
            }
            if (emails.isNotEmpty()) {
                appendLine("## Emails")
                emails.forEach { appendLine("- $it") }
                appendLine()
            }
            appendLine("## Notes")
            appendLine(noteBody.trim())
        }
        outFile.writeText(md, Charsets.UTF_8)
        outFile.absolutePath
    }.getOrNull()

    fun openSmsForNumber(context: Context, number: String) {
        val clean = number.trim()
        if (clean.isEmpty()) return
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(clean)}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun queryActiveSims(context: Context): List<SimSlotInfo> = runCatching {
        val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
            ?: return emptyList()
        @Suppress("DEPRECATION")
        val list = sm.activeSubscriptionInfoList.orEmpty()
        list.map { info ->
            SimSlotInfo(
                slotIndex = info.simSlotIndex,
                displayName = info.displayName?.toString().orEmpty().ifBlank { "SIM ${info.simSlotIndex + 1}" },
                carrierName = info.carrierName?.toString().orEmpty(),
            )
        }.sortedBy { it.slotIndex }
    }.getOrDefault(emptyList())

    fun placeCall(context: Context, number: String, hasCallPermission: Boolean, simSlotIndex: Int?) {
        val clean = number.trim()
        if (clean.isEmpty()) return
        val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:${Uri.encode(clean)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            simSlotIndex?.let {
                putExtra("com.android.phone.extra.slot", it)
                putExtra("simSlot", it)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    fun playDtmfKey(context: Context, digit: Char) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        // Respeita o modo silencioso/vibrar, o volume DTMF e a preferência do sistema
        if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        if (audioManager.getStreamVolume(AudioManager.STREAM_DTMF) <= 0) return
        val systemDtmfEnabled = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.DTMF_TONE_WHEN_DIALING, 1)
        }.getOrDefault(1)
        if (systemDtmfEnabled == 0) return

        val tone = when (digit) {
            '0' -> ToneGenerator.TONE_DTMF_0
            '1' -> ToneGenerator.TONE_DTMF_1
            '2' -> ToneGenerator.TONE_DTMF_2
            '3' -> ToneGenerator.TONE_DTMF_3
            '4' -> ToneGenerator.TONE_DTMF_4
            '5' -> ToneGenerator.TONE_DTMF_5
            '6' -> ToneGenerator.TONE_DTMF_6
            '7' -> ToneGenerator.TONE_DTMF_7
            '8' -> ToneGenerator.TONE_DTMF_8
            '9' -> ToneGenerator.TONE_DTMF_9
            '*' -> ToneGenerator.TONE_DTMF_S
            '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        runCatching {
            val tg = toneGenerator ?: ToneGenerator(AudioManager.STREAM_DTMF, 65).also { toneGenerator = it }
            tg.startTone(tone, 90)
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
