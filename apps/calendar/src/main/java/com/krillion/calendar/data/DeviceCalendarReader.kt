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

data class DeviceCalendarInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val accountType: String,
    val color: Int,
    val isWritable: Boolean,
) {
    val accountKey: String get() = "$accountType|$accountName"
}

data class DeviceCalendarAccountInfo(
    val accountName: String,
    val accountType: String,
    val calendarCount: Int,
    val calendars: List<DeviceCalendarInfo> = emptyList(),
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
    private const val KEY_DISABLED_CALENDARS = "disabled_calendar_ids"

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

    fun readDisabledCalendarIds(context: Context): Set<Long> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_DISABLED_CALENDARS, emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            .orEmpty()
    }

    fun setCalendarEnabled(context: Context, calendarId: Long, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_DISABLED_CALENDARS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val key = calendarId.toString()
        if (enabled) current.remove(key) else current.add(key)
        prefs.edit().putStringSet(KEY_DISABLED_CALENDARS, current).apply()
    }

    fun shouldIncludeCalendar(
        accountKey: String,
        calendarId: Long?,
        disabledAccountKeys: Set<String>,
        disabledCalendarIds: Set<Long>,
    ): Boolean {
        if (accountKey.isNotEmpty() && accountKey in disabledAccountKeys) return false
        if (calendarId != null && calendarId in disabledCalendarIds) return false
        return true
    }

    fun formatCalendarTargetLabel(displayName: String, accountName: String): String {
        val cleanDisplay = displayName.trim()
        val cleanAccount = accountName.trim()
        return when {
            cleanDisplay.isEmpty() -> cleanAccount
            cleanAccount.isEmpty() || cleanDisplay.equals(cleanAccount, ignoreCase = true) -> cleanDisplay
            else -> "$cleanDisplay ($cleanAccount)"
        }
    }

    fun resolveDefaultTargetCalendarId(
        savedTargetCalendarId: Long,
        defaultToDeviceCalendar: Boolean,
        writableCalendarIds: List<Long>,
        disabledCalendarIds: Set<Long>,
    ): Long? {
        if (savedTargetCalendarId == -1L) return null
        if (savedTargetCalendarId > 0L && savedTargetCalendarId in writableCalendarIds) {
            return savedTargetCalendarId
        }
        if (defaultToDeviceCalendar) {
            return writableCalendarIds.firstOrNull { it !in disabledCalendarIds }
                ?: writableCalendarIds.firstOrNull()
        }
        return null
    }

    fun readCalendarMetaMap(context: Context): Map<Long, DeviceCalendarInfo> = runCatching {
        val map = LinkedHashMap<Long, DeviceCalendarInfo>()
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.ACCOUNT_TYPE,
                CalendarContract.Calendars.CALENDAR_COLOR,
                CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
            ),
            null,
            null,
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val rawDisplayName = c.getString(1).orEmpty().trim()
                val name = c.getString(2).orEmpty().trim()
                val type = c.getString(3).orEmpty().trim()
                val color = if (c.isNull(4)) 0 else c.getInt(4)
                val accessLevel = if (c.isNull(5)) 0 else c.getInt(5)
                if (name.isNotBlank() && type.isNotBlank()) {
                    map[id] = DeviceCalendarInfo(
                        id = id,
                        displayName = rawDisplayName.ifBlank { name },
                        accountName = name,
                        accountType = type,
                        color = color,
                        isWritable = accessLevel >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR,
                    )
                }
            }
        }
        map
    }.getOrDefault(emptyMap())

    suspend fun queryAllAccounts(context: Context): List<DeviceCalendarAccountInfo> = withContext(Dispatchers.IO) {
        val grouped = readCalendarMetaMap(context).values
            .groupBy { it.accountType to it.accountName }
        grouped.map { (k, cals) ->
            val sorted = cals.sortedWith(
                compareByDescending<DeviceCalendarInfo> { it.isWritable }
                    .thenBy { it.displayName.lowercase() },
            )
            DeviceCalendarAccountInfo(
                accountName = k.second,
                accountType = k.first,
                calendarCount = sorted.size,
                calendars = sorted,
            )
        }.sortedWith(
            compareByDescending<DeviceCalendarAccountInfo> { it.accountType == "com.google" }
                .thenBy { it.accountName.lowercase() },
        )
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

    fun readCalendarAccountMap(context: Context): Map<Long, String> =
        readCalendarMetaMap(context).mapValues { it.value.accountKey }

    suspend fun readInstances(
        context: Context,
        startMillis: Long,
        endMillis: Long,
        disabledAccountKeys: Set<String> = readDisabledAccountKeys(context),
        disabledCalendarIds: Set<Long> = readDisabledCalendarIds(context),
    ): List<CalendarEvent> = withContext(Dispatchers.IO) {
        runCatching {
            val calMetaMap = readCalendarMetaMap(context)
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
                    val meta = calId?.let { calMetaMap[it] }
                    val accKey = meta?.accountKey.orEmpty()
                    if (!shouldIncludeCalendar(accKey, calId, disabledAccountKeys, disabledCalendarIds)) continue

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
                        isReadOnly = meta?.let { !it.isWritable } ?: false,
                    )
                    count++
                }
            }
            out
        }.getOrDefault(emptyList())
    }
}
