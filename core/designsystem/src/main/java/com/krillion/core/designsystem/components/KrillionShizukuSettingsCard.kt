package com.krillion.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.common.shizuku.ShizukuStatus
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors

/**
 * Shared Settings card exposing Shizuku status, permission grant, and app launch.
 */
@Composable
fun KrillionShizukuSettingsCard(
    benefitDescription: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shizukuState by KrillionShizukuBridge.state.collectAsStateWithLifecycle()
    val semantics = LocalKrillionSemanticColors.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        KrillionShizukuBridge.init(context)
        KrillionShizukuBridge.refresh(context)
    }

    val (badgeLabel, badgeColor) = when (shizukuState.status) {
        ShizukuStatus.READY_ADB -> appString(R.string.krillion_shizuku_status_adb) to semantics.success
        ShizukuStatus.READY_ROOT -> appString(R.string.krillion_shizuku_status_root) to semantics.success
        ShizukuStatus.PERMISSION_REQUIRED -> appString(R.string.krillion_shizuku_status_perm) to semantics.warning
        ShizukuStatus.STOPPED -> appString(R.string.krillion_shizuku_status_stopped) to semantics.danger
        ShizukuStatus.NOT_INSTALLED -> appString(R.string.krillion_shizuku_status_missing) to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(modifier = modifier.fillMaxWidth()) {
        KrillionSectionHeader(title = appString(R.string.krillion_section_shizuku))
        KrillionBundledCard(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentPadding = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KrillionIconBadge(
                        icon = Icons.Outlined.AdminPanelSettings,
                        tint = badgeColor,
                        containerColor = badgeColor.copy(alpha = 0.16f),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.krillion_shizuku_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        KrillionBadge(
                            text = badgeLabel,
                            accentColor = badgeColor,
                        )
                    }
                    IconButton(
                        onClick = { KrillionShizukuBridge.refresh(context) },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = appString(R.string.krillion_cd_refresh),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Text(
                    text = benefitDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(2.dp))

                when (shizukuState.status) {
                    ShizukuStatus.PERMISSION_REQUIRED -> {
                        Button(
                            onClick = { KrillionShizukuBridge.requestPermission() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(R.string.krillion_shizuku_btn_grant))
                        }
                    }
                    ShizukuStatus.NOT_INSTALLED,
                    ShizukuStatus.STOPPED,
                    -> {
                        OutlinedButton(
                            onClick = { KrillionShizukuBridge.openShizukuApp(context) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                appString(
                                    if (shizukuState.status == ShizukuStatus.NOT_INSTALLED) {
                                        R.string.krillion_shizuku_btn_install
                                    } else {
                                        R.string.krillion_shizuku_btn_open
                                    },
                                ),
                            )
                        }
                    }
                    ShizukuStatus.READY_ADB,
                    ShizukuStatus.READY_ROOT,
                    -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "UID ${shizukuState.uid}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(onClick = { KrillionShizukuBridge.openShizukuApp(context) }) {
                                Text(appString(R.string.krillion_shizuku_btn_open))
                            }
                        }
                    }
                }
            }
        }
    }
}
