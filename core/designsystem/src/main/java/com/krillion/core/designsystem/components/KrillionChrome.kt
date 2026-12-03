package com.krillion.core.designsystem.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.AppLanguage
import com.krillion.core.common.ThemePreferences
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.ThemeToggleIconButton
import com.krillion.core.designsystem.theme.ThemeWaterTransitionState

/**
 * Shared flash-free TopAppBar enforcing Krillion chrome ordering:
 * `[app-specific actions] -> [Theme toggle] -> [Settings]`, and switching to Back + Settings
 * title when the full-screen settings view is active.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KrillionTopAppBar(
    title: String,
    showSettingsScreen: Boolean,
    themeTransitionState: ThemeWaterTransitionState,
    onOpenSettings: () -> Unit,
    onBackFromSettings: () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = if (showSettingsScreen) {
                        appString(R.string.krillion_settings_title)
                    } else {
                        title
                    },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                if (showSettingsScreen) {
                    IconButton(onClick = onBackFromSettings) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = appString(R.string.krillion_cd_back),
                        )
                    }
                } else {
                    navigationIcon()
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
            ),
            actions = {
                if (!showSettingsScreen) {
                    actions()
                }
                ThemeToggleIconButton(
                    state = themeTransitionState,
                    switchToLightDescription = appString(R.string.krillion_cd_switch_to_light),
                    switchToDarkDescription = appString(R.string.krillion_cd_switch_to_dark),
                )
                if (!showSettingsScreen) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = appString(R.string.krillion_cd_settings),
                        )
                    }
                }
            },
        )
    }
}

/**
 * Shared full-screen Settings template used across Krillion apps, with Appearance, optional
 * app-specific [extraSections], About metadata, and a built-in language selector dialog.
 */
@Composable
fun KrillionSettingsScreen(
    themePreferences: ThemePreferences,
    versionName: String,
    privacySummary: String,
    onDynamicColorChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    extraSections: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var showLanguagePicker by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        KrillionSectionHeader(title = appString(R.string.krillion_section_appearance))

        KrillionSwitchRow(
            title = appString(R.string.krillion_pref_dynamic_color_title),
            subtitle = appString(
                if (supportsDynamicColor) {
                    R.string.krillion_pref_dynamic_color_on_sub
                } else {
                    R.string.krillion_pref_dynamic_color_off_sub
                },
            ),
            icon = Icons.Outlined.Palette,
            checked = themePreferences.dynamicColor && supportsDynamicColor,
            onCheckedChange = onDynamicColorChange,
            enabled = supportsDynamicColor,
        )

        KrillionPreferenceRow(
            title = appString(R.string.krillion_pref_language_title),
            subtitle = themePreferences.language.displayName,
            icon = Icons.Outlined.Language,
            onClick = { showLanguagePicker = true },
        )

        if (extraSections != null) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            extraSections()
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        KrillionSectionHeader(title = appString(R.string.krillion_section_about))

        KrillionPreferenceRow(
            title = appString(R.string.krillion_pref_version_title),
            subtitle = versionName,
            icon = Icons.Outlined.Info,
            onClick = {},
        )

        KrillionPreferenceRow(
            title = appString(R.string.krillion_pref_license_title),
            subtitle = appString(R.string.krillion_pref_license_sub),
            icon = Icons.Outlined.Description,
            onClick = {},
        )

        KrillionPreferenceRow(
            title = appString(R.string.krillion_pref_privacy_title),
            subtitle = privacySummary,
            icon = Icons.Outlined.Lock,
            onClick = {},
        )
    }

    if (showLanguagePicker) {
        AlertDialog(
            onDismissRequest = { showLanguagePicker = false },
            title = { Text(appString(R.string.krillion_dialog_language_title)) },
            text = {
                Column {
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    role = Role.RadioButton,
                                    onClick = {
                                        onLanguageChange(lang)
                                        showLanguagePicker = false
                                    },
                                )
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = lang == themePreferences.language,
                                onClick = null,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = lang.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguagePicker = false }) {
                    Text(appString(R.string.krillion_btn_close))
                }
            },
        )
    }
}
