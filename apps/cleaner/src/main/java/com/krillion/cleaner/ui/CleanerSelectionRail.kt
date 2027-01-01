package com.krillion.cleaner.ui

import com.krillion.core.designsystem.components.KrillionHoldToConfirmButton
import androidx.compose.runtime.key
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.cleaner.R
import com.krillion.cleaner.data.CleanerFileThumbnail
import com.krillion.cleaner.data.CleanerThumbnailLoader
import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.locale.appString
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CleanerRailAction(
    val icon: ImageVector,
    val label: String,
    val tint: Color? = null,
    val onClick: () -> Unit,
)

data class CleanerFilePreviewItem(
    val path: String,
    val name: String,
    val folder: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val category: String,
    val isDirectory: Boolean = false,
    val hashHex: String? = null,
)

/**
 * Floating side selection rail matching Krillion Files UX: appears smoothly on hold-to-select
 * without shifting or squeezing the underlying list.
 */
@Composable
fun BoxScope.CleanerFloatingSelectionRail(
    selectedPaths: Set<String>,
    canDelete: Boolean,
    actions: List<CleanerRailAction>,
    onClearSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
) {
    val selectedCount = selectedPaths.size
    val visible = selectedCount > 0
    val dockBottom = LocalKrillionDockBottomPadding.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .width(116.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.50f)),
                    ),
                ),
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInHorizontally { it },
        exit = fadeOut() + slideOutHorizontally { it },
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(end = 10.dp, top = 8.dp, bottom = dockBottom + 16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 14.dp,
            modifier = Modifier.width(72.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Surface(
                    onClick = onClearSelection,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = appString(DesignR.string.krillion_btn_close),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "$selectedCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp))
                actions.forEach { action ->
                    CleanerRailButton(
                        icon = action.icon,
                        label = action.label,
                        tint = action.tint ?: MaterialTheme.colorScheme.onSurface,
                        onClick = action.onClick,
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp))
                key(selectedPaths) {
                    KrillionHoldToConfirmButton(
                        label = appString(R.string.rail_hold_delete),
                        holdingLabel = appString(R.string.rail_delete),
                        onConfirmed = onDeleteSelected,
                        enabled = canDelete && visible,
                        icon = Icons.Outlined.DeleteOutline,
                        modifier = Modifier.fillMaxWidth(),
                        compact = true,
                        holdDurationMillis = 800,
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanerRailButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun CleanerFilePreviewDialog(
    item: CleanerFilePreviewItem,
    isSelected: Boolean,
    onDismiss: () -> Unit,
    onOpenFile: () -> Unit,
    onToggleSelect: () -> Unit,
    onCopyPath: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    var previewBmp by remember(item.path) { mutableStateOf<Bitmap?>(null) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    LaunchedEffect(item.path, item.isDirectory) {
        if (!item.isDirectory) {
            previewBmp = CleanerThumbnailLoader.loadLargePreview(context, item.path, item.name, maxDim = 960)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                KrillionBadge(text = item.category, highlighted = true)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val bmp = previewBmp
                if (bmp != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black)
                            .clickable(enabled = !item.isDirectory, onClick = onOpenFile),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !item.isDirectory, onClick = onOpenFile),
                        contentAlignment = Alignment.Center,
                    ) {
                        CleanerFileThumbnail(
                            path = item.path,
                            fileName = item.name,
                            category = item.category,
                            lastModifiedMs = item.lastModifiedMs,
                            isDirectory = item.isDirectory,
                            size = 76.dp,
                            selected = isSelected,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${appString(R.string.preview_size)}: ${CleanerRulesEngine.formatBytes(item.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                    if (item.lastModifiedMs > 0L) {
                        val dateStr = remember(item.lastModifiedMs) {
                            Instant.ofEpochMilli(item.lastModifiedMs)
                                .atZone(ZoneId.systemDefault())
                                .format(dateFmt)
                        }
                        Text(
                            text = "${appString(R.string.preview_modified)}: $dateStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onCopyPath),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = appString(R.string.preview_path),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = item.path,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = appString(R.string.rail_copy),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (!item.hashHex.isNullOrBlank()) {
                        Text(
                            text = "${appString(R.string.preview_sha256)}: ${item.hashHex.take(24)}…",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (!item.isDirectory) {
                    Button(
                        onClick = onOpenFile,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(appString(R.string.btn_open_file), maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onToggleSelect,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(appString(if (isSelected) R.string.btn_selected else R.string.btn_select), maxLines = 1)
                    }
                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(appString(R.string.swiper_delete), maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_close))
            }
        },
    )
}
