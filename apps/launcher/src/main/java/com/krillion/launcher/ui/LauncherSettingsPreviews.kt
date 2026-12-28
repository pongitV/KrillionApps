package com.krillion.launcher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.core.designsystem.locale.appString
import com.krillion.launcher.R
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherSearchConfig

/**
 * Mini-previews visuais estilo Nova Launcher que reagem em tempo real às opções e toggles.
 */
@Composable
internal fun LookAndFeelPreviewCard(
    database: LauncherDatabase,
    iconShape: Shape,
    effectiveAccent: Color,
    modifier: Modifier = Modifier,
) {
    val ap = database.appearance
    val padDp = (ap.iconPaddingDp * 0.6f).coerceIn(0f, 10f).dp
    val sampleIcons = listOf(Icons.Outlined.Phone, Icons.Outlined.PhotoCamera, Icons.Outlined.Palette)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(effectiveAccent.copy(alpha = 0.14f), Color.Transparent),
                    ),
                )
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            sampleIcons.forEachIndexed { idx, icon ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(horizontal = padDp)
                        .size(40.dp)
                        .clip(iconShape)
                        .background(
                            if (idx == 1) effectiveAccent else effectiveAccent.copy(alpha = 0.22f),
                        ),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (idx == 1) resolveAutoContentColor(effectiveAccent) else effectiveAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeScreenPreviewCard(
    database: LauncherDatabase,
    iconShape: Shape,
    effectiveAccent: Color,
    homeLabelColor: Color,
    pageIndicatorColor: Color,
    modifier: Modifier = Modifier,
) {
    val cols = database.homeGridColumns.coerceIn(3, 7)
    val ap = database.appearance
    val miniIcon = (ap.homeIconSizeDp * 0.42f).coerceIn(14f, 30f).dp
    val miniTextSp = (ap.homeLabelSizeSp * 0.68f).coerceIn(7f, 11f).sp
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0E131D),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1F2A44), Color(0xFF0B0E16)),
                    ),
                )
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (database.snapToGrid) effectiveAccent.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = appString(if (database.snapToGrid) R.string.preview_snap_on else R.string.preview_snap_off),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (database.snapToGrid) effectiveAccent else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = if (database.lockDesktop) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                        contentDescription = null,
                        tint = if (database.lockDesktop) effectiveAccent else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = appString(if (database.lockDesktop) R.string.preview_lock_on else R.string.preview_lock_off),
                        fontSize = 9.sp,
                        color = if (database.lockDesktop) effectiveAccent else Color.White.copy(alpha = 0.72f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                repeat(cols) { idx ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .then(
                                if (database.snapToGrid) {
                                    Modifier.border(
                                        0.6.dp,
                                        effectiveAccent.copy(alpha = 0.32f),
                                        RoundedCornerShape(6.dp),
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .padding(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(miniIcon)
                                .clip(iconShape)
                                .background(if (idx == 0) effectiveAccent else Color.White.copy(alpha = 0.22f)),
                        )
                        if (database.showHomeLabels) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "App",
                                fontSize = miniTextSp,
                                color = homeLabelColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(database.pageCount.coerceIn(1, 6)) { idx ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(if (idx == 0) 6.dp else 4.dp)
                            .clip(CircleShape)
                            .background(if (idx == 0) pageIndicatorColor else pageIndicatorColor.copy(alpha = 0.4f)),
                    )
                }
                if (!database.showHomeLabels) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = appString(R.string.preview_label_hidden),
                        fontSize = 8.sp,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun DockPreviewCard(
    database: LauncherDatabase,
    iconShape: Shape,
    effectiveAccent: Color,
    dockBgColor: Color,
    dockBaseBg: Color,
    homeLabelColor: Color,
    modifier: Modifier = Modifier,
) {
    val ap = database.appearance
    val slots = database.dockSlots.coerceIn(1, 7)
    val rows = database.dockRows.coerceIn(1, 2)
    val miniIcon = (ap.dockIconSizeDp * 0.46f).coerceIn(16f, 28f).dp
    val dockShape = RoundedCornerShape((ap.dockCornerRadiusDp * 0.7f).coerceIn(0f, 24f).dp)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0E131D),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF1A2235), Color(0xFF090C12))))
                .padding(10.dp),
        ) {
            if (!database.showDock) {
                Text(
                    text = appString(R.string.preview_dock_hidden),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            } else {
                Surface(
                    shape = dockShape,
                    color = if (database.showDockBackground) dockBgColor else Color.Transparent,
                    border = if (database.showDockBackground) {
                        BorderStroke(1.dp, resolveAutoContentColor(dockBaseBg).copy(alpha = 0.22f))
                    } else {
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        repeat(rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                repeat(slots) { idx ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(miniIcon)
                                                .clip(iconShape)
                                                .background(
                                                    if (idx == 0) effectiveAccent else Color.White.copy(alpha = 0.24f),
                                                ),
                                        )
                                        if (ap.showDockLabels) {
                                            Text(
                                                text = "App",
                                                fontSize = 8.sp,
                                                color = homeLabelColor,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DrawerPreviewCard(
    database: LauncherDatabase,
    iconShape: Shape,
    drawerBgColor: Color,
    drawerTextColor: Color,
    alphabetColor: Color,
    modifier: Modifier = Modifier,
) {
    val ap = database.appearance
    val cols = database.gridColumns.coerceIn(3, 7)
    val miniIcon = (ap.drawerIconSizeDp * 0.40f).coerceIn(14f, 26f).dp
    val miniTextSp = (ap.drawerLabelSizeSp * 0.68f).coerceIn(7f, 11f).sp
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1A2233),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(drawerBgColor)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                repeat(cols) { idx ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(miniIcon)
                                .clip(iconShape)
                                .background(
                                    if (idx == 1) alphabetColor.copy(alpha = 0.85f) else drawerTextColor.copy(alpha = 0.24f),
                                ),
                        )
                        if (database.showDrawerLabels) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "App",
                                fontSize = miniTextSp,
                                color = drawerTextColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(start = 6.dp),
            ) {
                listOf("A", "B", "C", "D").forEach { letter ->
                    Text(
                        text = letter,
                        fontSize = 8.sp,
                        fontWeight = if (letter == "B") FontWeight.Bold else FontWeight.Normal,
                        color = if (letter == "B") alphabetColor else drawerTextColor.copy(alpha = 0.55f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun FolderPreviewCard(
    database: LauncherDatabase,
    iconShape: Shape,
    folderBgColor: Color,
    folderLabelColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0E131D),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFF1A2235), Color(0xFF0A0D14))))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = iconShape,
                color = folderBgColor,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = folderLabelColor, modifier = Modifier.size(22.dp))
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = folderBgColor,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        text = "Media",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = folderLabelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(iconShape)
                                    .background(folderLabelColor.copy(alpha = 0.28f)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NotificationBadgePreviewRow(
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColor = if (enabled) Color(0xFF2ECC71) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            if (enabled) statusColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.size(38.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.20f))
                        .align(Alignment.Center),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (enabled) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                            .border(1.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
                    ) {
                        Text(
                            text = "3",
                            style = TextStyle(
                                fontSize = 9.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            maxLines = 1,
                            softWrap = false,
                            color = resolveAutoContentColor(accentColor),
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appString(R.string.pref_notif_badges_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = appString(
                        if (enabled) R.string.pref_notif_badges_enabled_sub else R.string.pref_notif_badges_disabled_sub,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = statusColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        text = appString(if (enabled) R.string.badge_status_on else R.string.badge_status_off),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchSourcesPreviewCard(
    searchConfig: LauncherSearchConfig,
    effectiveAccent: Color,
    modifier: Modifier = Modifier,
) {
    val chips = listOf(
        R.string.search_chip_web to searchConfig.searchWeb,
        R.string.search_chip_apps to searchConfig.searchApps,
        R.string.search_chip_math to searchConfig.searchMath,
        R.string.search_chip_contacts to searchConfig.searchContacts,
        R.string.search_chip_files to searchConfig.searchFiles,
        R.string.search_chip_media to searchConfig.searchMedia,
        R.string.search_chip_calendar to searchConfig.searchCalendar,
        R.string.search_chip_settings to searchConfig.searchSettings,
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            chips.forEach { (labelRes, enabled) ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (enabled) effectiveAccent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (enabled) effectiveAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Text(
                        text = appString(labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (enabled) FontWeight.Bold else FontWeight.Normal,
                        color = if (enabled) effectiveAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
