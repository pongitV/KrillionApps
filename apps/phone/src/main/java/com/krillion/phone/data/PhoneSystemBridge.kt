package com.krillion.phone.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.telephony.SubscriptionManager
import com.krillion.phone.model.CallDirection
import com.krillion.phone.model.CallLogEntry
import com.krillion.phone.model.DialContactEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SimSlotInfo(
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
)

/**
 * Ponte local para leitura de histórico de chamadas, contatos T9, Dual SIM e tons DTMF.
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
                while (c.moveToNext() && count < 250) {
                    val dir = when (if (typeCol >= 0) c.getInt(typeCol) else 0) {
                        CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                        CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                        CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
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
        runCatching {
            val result = mutableListOf<DialContactEntry>()
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            )
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            )?.use { c ->
                val nameCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val seen = hashSetOf<String>()
                while (c.moveToNext()) {
                    val name = (if (nameCol >= 0) c.getString(nameCol) else null).orEmpty().trim()
                    val num = (if (numCol >= 0) c.getString(numCol) else null).orEmpty().trim()
                    if (num.isNotBlank() && seen.add("$name|$num")) {
                        result += DialContactEntry(name.ifBlank { num }, num)
                    }
                }
            }
            result
        }.getOrDefault(emptyList())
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

    fun playDtmfKey(digit: Char) {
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
