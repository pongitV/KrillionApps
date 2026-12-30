package com.krillion.calendar.data

import android.accounts.Account
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.os.Bundle
import android.provider.CalendarContract
import com.krillion.calendar.model.CalendarEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

data class GoogleCalendarAccountInfo(
    val accountName: String,
    val calendarCount: Int,
)

data class DeviceCalendarAccountInfo(
    val accountName: String,
    val accountType: String,
    val calendarCount: Int,
) {
    val key: String get() = "$accountType|$accountName"
}

/**
 * Leitor local dos calendarios sincronizados no Android (incluindo Google Calendar
 * e contas locais/CalDAV) via `CalendarContract`, respeitando as contas selecionadas pelo usuario.
 */
object DeviceCalendarReader {
    private const val PREFS_NAME = "krillion_calendar_prefs"
    private const val KEY_DISABLED_ACCOUNTS = "disabled_calendar_accounts"

    fun readDisabledAccountKeys(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_DISABLED_ACCOUNTS, emptySet())?.toSet().orEmpty()
    }

    fun setAccountEnabled(context: Context, accountKey: String, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_DISABLED_ACCOUNTS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (enabled) current.remove(accountKey) else current.add(accountKey)
        prefs.edit().putStringSet(KEY_DISABLED_ACCOUNTS, current).apply()
    }

    suspend fun queryAllAccounts(context: Context): List<DeviceCalendarAccountInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val counts = LinkedHashMap<Pair<String, String>, Int>()
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(
                    CalendarContract.Calendars.ACCOUNT_NAME,
                    CalendarContract.Calendars.ACCOUNT_TYPE,
                ),
                null,
                null,
                null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(0).orEmpty().trim()
                    val type = c.getString(1).orEmpty().trim()
                    if (name.isNotBlank() && type.isNotBlank()) {
                        val k = type to name
                        counts[k] = (counts[k] ?: 0) + 1
                    }
                }
            }
            counts.map { (k, count) ->
                DeviceCalendarAccountInfo(
                    accountName = k.second,
                    accountType = k.first,
                    calendarCount = count,
                )
            }.sortedWith(
                compareByDescending<DeviceCalendarAccountInfo> { it.accountType == "com.google" }
                    .thenBy { it.accountName.lowercase() },
            )
        }.getOrDefault(emptyList())
    }

    suspend fun queryGoogleAccounts(context: Context): List<GoogleCalendarAccountInfo> =
        queryAllAccounts(context)
            .filter { it.accountType == "com.google" }
            .map { GoogleCalendarAccountInfo(it.accountName, it.calendarCount) }

    fun requestGoogleCalendarSync(accountName: String, accountType: String = "com.google") {
        if (accountName.isBlank() || accountType.isBlank()) return
        runCatching {
            val extras = Bundle().apply {
                putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
                putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
            }
            ContentResolver.requestSync(Account(accountName, accountType), CalendarContract.AUTHORITY, extras)
        }
    }

    fun readCalendarAccountMap(context: Context): Map<Long, String> = runCatching {
        val map = HashMap<Long, String>()
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.ACCOUNT_TYPE,
            ),
            null,
            null,
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val name = c.getString(1).orEmpty().trim()
                val type = c.getString(2).orEmpty().trim()
                if (name.isNotBlank() && type.isNotBlank()) {
                    map[id] = "$type|$name"
                }
            }
        }
        map
    }.getOrDefault(emptyMap())

    suspend fun readInstances(
        context: Context,
        startMillis: Long,
        endMillis: Long,
        disabledAccountKeys: Set<String> = readDisabledAccountKeys(context),
    ): List<CalendarEvent> = withContext(Dispatchers.IO) {
        runCatching {
            val calAccountMap = readCalendarAccountMap(context)
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startMillis)
            ContentUris.appendId(builder, endMillis)
            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.DESCRIPTION,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
                CalendarContract.Instances.CALENDAR_ID,
            )
            val zone = ZoneId.systemDefault()
            val out = mutableListOf<CalendarEvent>()
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                val idCol = c.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val titleCol = c.getColumnIndex(CalendarContract.Instances.TITLE)
                val descCol = c.getColumnIndex(CalendarContract.Instances.DESCRIPTION)
                val beginCol = c.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endCol = c.getColumnIndex(CalendarContract.Instances.END)
                val allDayCol = c.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val locCol = c.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val calNameCol = c.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val calIdCol = c.getColumnIndex(CalendarContract.Instances.CALENDAR_ID)
                var count = 0
                while (c.moveToNext() && count < 400) {
                    val calId = if (calIdCol >= 0) c.getLong(calIdCol) else null
                    val accKey = calId?.let { calAccountMap[it] }.orEmpty()
                    if (accKey.isNotEmpty() && accKey in disabledAccountKeys) continue

                    val eventId = if (idCol >= 0) c.getLong(idCol) else count.toLong()
                    val title = (if (titleCol >= 0) c.getString(titleCol) else null).orEmpty().ifBlank { "Event" }
                    val begin = if (beginCol >= 0) c.getLong(beginCol) else continue
                    val end = if (endCol >= 0) c.getLong(endCol) else begin
                    val allDay = if (allDayCol >= 0) c.getInt(allDayCol) == 1 else false
                    val desc = (if (descCol >= 0) c.getString(descCol) else null).orEmpty()
                    val loc = (if (locCol >= 0) c.getString(locCol) else null).orEmpty()
                    val calName = (if (calNameCol >= 0) c.getString(calNameCol) else null).orEmpty()
                    val startZdt = Instant.ofEpochMilli(begin).atZone(if (allDay) ZoneOffset.UTC else zone)
                    val endZdt = Instant.ofEpochMilli(end).atZone(if (allDay) ZoneOffset.UTC else zone)
                    val note = listOfNotNull(
                        calName.takeIf { it.isNotBlank() }?.let { "[$it]" },
                        desc.takeIf { it.isNotBlank() },
                    ).joinToString(" ")
                    out += CalendarEvent(
                        id = "gcal_${eventId}_$begin",
                        title = title,
                        description = note,
                        location = loc,
                        dateEpochDay = startZdt.toLocalDate().toEpochDay(),
                        allDay = allDay,
                        startMinute = startZdt.hour * 60 + startZdt.minute,
                        endMinute = (endZdt.hour * 60 + endZdt.minute).coerceAtLeast(startZdt.hour * 60 + startZdt.minute),
                        categoryId = "personal",
                        deviceEventId = eventId,
                        deviceCalendarId = calId,
                        sourceAccountKey = accKey,
                    )
                    count++
                }
            }
            out
        }.getOrDefault(emptyList())
    }
}
