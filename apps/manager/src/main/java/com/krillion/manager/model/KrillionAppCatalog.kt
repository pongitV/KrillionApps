package com.krillion.manager.model

import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Terminal
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.krillion.manager.R

data class KrillionAppSpec(
    val id: String,
    @param:StringRes val nameRes: Int,
    val packageName: String,
    @param:StringRes val descriptionRes: Int,
    val icon: ImageVector,
    val requiresNetwork: Boolean = false,
)

object KrillionAppCatalog {
    val allApps: List<KrillionAppSpec> = listOf(
        KrillionAppSpec(
            id = "manager",
            nameRes = R.string.app_manager_name,
            packageName = "com.krillion.manager",
            descriptionRes = R.string.app_manager_desc,
            icon = Icons.Outlined.SystemUpdate,
            requiresNetwork = true,
        ),
        KrillionAppSpec(
            id = "habits",
            nameRes = R.string.app_habits_name,
            packageName = "com.krillion.habits",
            descriptionRes = R.string.app_habits_desc,
            icon = Icons.Outlined.CheckCircleOutline,
        ),
        KrillionAppSpec(
            id = "automations",
            nameRes = R.string.app_automations_name,
            packageName = "com.krillion.automations",
            descriptionRes = R.string.app_automations_desc,
            icon = Icons.Outlined.Bolt,
        ),
        KrillionAppSpec(
            id = "music",
            nameRes = R.string.app_music_name,
            packageName = "com.krillion.music",
            descriptionRes = R.string.app_music_desc,
            icon = Icons.Outlined.MusicNote,
        ),
        KrillionAppSpec(
            id = "gallery",
            nameRes = R.string.app_gallery_name,
            packageName = "com.krillion.gallery",
            descriptionRes = R.string.app_gallery_desc,
            icon = Icons.Outlined.PhotoLibrary,
        ),
        KrillionAppSpec(
            id = "camera",
            nameRes = R.string.app_camera_name,
            packageName = "com.krillion.camera",
            descriptionRes = R.string.app_camera_desc,
            icon = Icons.Outlined.CameraAlt,
        ),
        KrillionAppSpec(
            id = "notes",
            nameRes = R.string.app_notes_name,
            packageName = "com.krillion.notes",
            descriptionRes = R.string.app_notes_desc,
            icon = Icons.Outlined.Description,
        ),
        KrillionAppSpec(
            id = "messages",
            nameRes = R.string.app_messages_name,
            packageName = "com.krillion.messages",
            descriptionRes = R.string.app_messages_desc,
            icon = Icons.Outlined.Sms,
        ),
        KrillionAppSpec(
            id = "phone",
            nameRes = R.string.app_phone_name,
            packageName = "com.krillion.phone",
            descriptionRes = R.string.app_phone_desc,
            icon = Icons.Outlined.Call,
        ),
        KrillionAppSpec(
            id = "calendar",
            nameRes = R.string.app_calendar_name,
            packageName = "com.krillion.calendar",
            descriptionRes = R.string.app_calendar_desc,
            icon = Icons.Outlined.CalendarMonth,
        ),
        KrillionAppSpec(
            id = "clock",
            nameRes = R.string.app_clock_name,
            packageName = "com.krillion.clock",
            descriptionRes = R.string.app_clock_desc,
            icon = Icons.Outlined.AccessTime,
        ),
        KrillionAppSpec(
            id = "calculator",
            nameRes = R.string.app_calculator_name,
            packageName = "com.krillion.calculator",
            descriptionRes = R.string.app_calculator_desc,
            icon = Icons.Outlined.Calculate,
        ),
        KrillionAppSpec(
            id = "email",
            nameRes = R.string.app_email_name,
            packageName = "com.krillion.email",
            descriptionRes = R.string.app_email_desc,
            icon = Icons.Outlined.Email,
            requiresNetwork = true,
        ),
        KrillionAppSpec(
            id = "files",
            nameRes = R.string.app_files_name,
            packageName = "com.krillion.files",
            descriptionRes = R.string.app_files_desc,
            icon = Icons.Outlined.Folder,
        ),
        KrillionAppSpec(
            id = "appmanager",
            nameRes = R.string.app_appmanager_name,
            packageName = "com.krillion.appmanager",
            descriptionRes = R.string.app_appmanager_desc,
            icon = Icons.Outlined.Apps,
        ),
        KrillionAppSpec(
            id = "systemtools",
            nameRes = R.string.app_systemtools_name,
            packageName = "com.krillion.systemtools",
            descriptionRes = R.string.app_systemtools_desc,
            icon = Icons.Outlined.Terminal,
        ),
        KrillionAppSpec(
            id = "cleaner",
            nameRes = R.string.app_cleaner_name,
            packageName = "com.krillion.cleaner",
            descriptionRes = R.string.app_cleaner_desc,
            icon = Icons.Outlined.CleaningServices,
        ),
        KrillionAppSpec(
            id = "launcher",
            nameRes = R.string.app_launcher_name,
            packageName = "com.krillion.launcher",
            descriptionRes = R.string.app_launcher_desc,
            icon = Icons.Outlined.Apps,
        ),
        KrillionAppSpec(
            id = "tasks",
            nameRes = R.string.app_tasks_name,
            packageName = "com.krillion.tasks",
            descriptionRes = R.string.app_tasks_desc,
            icon = Icons.Outlined.CheckCircleOutline,
        ),
        KrillionAppSpec(
            id = "weather",
            nameRes = R.string.app_weather_name,
            packageName = "com.krillion.weather",
            descriptionRes = R.string.app_weather_desc,
            icon = Icons.Outlined.WbSunny,
            requiresNetwork = true,
        ),
        KrillionAppSpec(
            id = "vpn",
            nameRes = R.string.app_vpn_name,
            packageName = "com.krillion.vpn",
            descriptionRes = R.string.app_vpn_desc,
            icon = Icons.Outlined.Shield,
            requiresNetwork = true,
        ),
        KrillionAppSpec(
            id = "recorder",
            nameRes = R.string.app_recorder_name,
            packageName = "com.krillion.recorder",
            descriptionRes = R.string.app_recorder_desc,
            icon = Icons.Outlined.Mic,
        ),
        KrillionAppSpec(
            id = "reader",
            nameRes = R.string.app_reader_name,
            packageName = "com.krillion.reader",
            descriptionRes = R.string.app_reader_desc,
            icon = Icons.AutoMirrored.Outlined.MenuBook,
        ),
        KrillionAppSpec(
            id = "keyboard",
            nameRes = R.string.app_keyboard_name,
            packageName = "com.krillion.keyboard",
            descriptionRes = R.string.app_keyboard_desc,
            icon = Icons.Outlined.Keyboard,
        ),
        KrillionAppSpec(
            id = "maps",
            nameRes = R.string.app_maps_name,
            packageName = "com.krillion.maps",
            descriptionRes = R.string.app_maps_desc,
            icon = Icons.Outlined.Map,
            requiresNetwork = true,
        ),
    )
}
