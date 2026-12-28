package com.krillion.launcher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.locale.appString
import com.krillion.launcher.R
import com.krillion.launcher.data.IconPackEntry
import com.krillion.launcher.data.InstalledIconPack
import com.krillion.launcher.data.LauncherCustomAppIcon
import com.krillion.launcher.data.LauncherIconPackEngine
import com.krillion.launcher.model.LauncherAppItem

/**
 * Full-screen BundledNotes-styled custom icon picker supporting Play Store icon packs.
 */
@Composable
internal fun CustomIconPickerScreen(
    app: LauncherAppItem,
    currentLabel: String,
    currentCustomIconSpec: String?,
    iconShape: Shape,
    onSelectIconSpec: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var packs by remember { mutableStateOf<List<InstalledIconPack>>(emptyList()) }
    var loadingPacks by remember { mutableStateOf(true) }
    var selectedPackPkg by remember { mutableStateOf<String?>(null) }
    var packEntries by remember { mutableStateOf<List<IconPackEntry>>(emptyList()) }
    var matchedDrawable by remember { mutableStateOf<String?>(null) }
    var loadingIcons by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        loadingPacks = true
        val discovered = LauncherIconPackEngine.discoverInstalledIconPacks(context)
        packs = discovered
        val currentPack = LauncherIconPackEngine.parseSpec(currentCustomIconSpec)?.first
        selectedPackPkg = currentPack?.takeIf { p -> discovered.any { it.packageName == p } }
            ?: discovered.firstOrNull()?.packageName
        loadingPacks = false
    }

    LaunchedEffect(selectedPackPkg, app.packageName) {
        val pkg = selectedPackPkg
        if (pkg == null) {
            packEntries = emptyList()
            matchedDrawable = null
            return@LaunchedEffect
        }
        loadingIcons = true
        val (matched, allEntries) = LauncherIconPackEngine.loadPackIcons(context, pkg, app.packageName)
        matchedDrawable = matched
        packEntries = allEntries
        loadingIcons = false
    }

    val filteredEntries = remember(packEntries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val list = if (q.isEmpty()) packEntries else packEntries.filter { it.drawableName.lowercase().contains(q) }
        list.take(360)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = appString(DesignR.string.krillion_cd_back),
                        )
                    }
                    LauncherCustomAppIcon(
                        packageName = app.packageName,
                        customIconSpec = currentCustomIconSpec,
                        contentDescription = currentLabel,
                        modifier = Modifier.size(38.dp).clip(iconShape),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.custom_icon_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = currentLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!currentCustomIconSpec.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                onSelectIconSpec(null)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(appString(R.string.btn_reset_icon), maxLines = 1)
                        }
                    }
                }

                KrillionBundledCard(
                    onClick = {
                        onSelectIconSpec(null)
                        onDismiss()
                    },
                    selected = currentCustomIconSpec.isNullOrBlank(),
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KrillionAppIcon(
                            packageName = app.packageName,
                            contentDescription = currentLabel,
                            modifier = Modifier.size(40.dp).clip(iconShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appString(R.string.custom_icon_default_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = appString(R.string.custom_icon_default_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                when {
                    loadingPacks -> {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            KrillionLoadingSpinner(size = 64.dp)
                        }
                    }

                    packs.isEmpty() -> {
                        KrillionBundledCard(contentPadding = PaddingValues(18.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = appString(R.string.custom_icon_no_packs_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = appString(R.string.custom_icon_no_packs_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    else -> {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(items = packs, key = { it.packageName }) { pack ->
                                FilterChip(
                                    selected = selectedPackPkg == pack.packageName,
                                    onClick = { selectedPackPkg = pack.packageName },
                                    label = { Text(pack.label, maxLines = 1) },
                                )
                            }
                        }

                        val activePack = selectedPackPkg
                        val suggested = matchedDrawable
                        if (activePack != null && !suggested.isNullOrBlank()) {
                            KrillionBundledCard(
                                onClick = {
                                    onSelectIconSpec("$activePack:$suggested")
                                    onDismiss()
                                },
                                selected = currentCustomIconSpec == "$activePack:$suggested",
                                accentStripeColor = MaterialTheme.colorScheme.primary,
                                contentPadding = PaddingValues(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    IconPackTileBitmap(
                                        packPkg = activePack,
                                        drawableName = suggested,
                                        shape = iconShape,
                                        modifier = Modifier.size(42.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = appString(R.string.custom_icon_suggested),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Text(
                                            text = suggested,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(appString(R.string.custom_icon_search_hint)) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (loadingIcons) {
                            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                KrillionLoadingSpinner(size = 56.dp)
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 66.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f),
                            ) {
                                items(items = filteredEntries, key = { it.spec }) { entry ->
                                    val isChosen = currentCustomIconSpec == entry.spec
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isChosen) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clickable {
                                                onSelectIconSpec(entry.spec)
                                                onDismiss()
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                            IconPackTileBitmap(
                                                packPkg = entry.packPackageName,
                                                drawableName = entry.drawableName,
                                                shape = iconShape,
                                                modifier = Modifier.size(46.dp),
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
private fun IconPackTileBitmap(
    packPkg: String,
    drawableName: String,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(initialValue = null, packPkg, drawableName) {
        value = LauncherIconPackEngine.loadIconBitmap(context, packPkg, drawableName, sizePx = 128)
    }
    val img = bmp
    if (img != null) {
        Image(
            bitmap = img,
            contentDescription = drawableName,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape),
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
    }
}
