package com.krillion.cleaner.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.krillion.cleaner.R
import com.krillion.cleaner.data.CleanerFileThumbnail
import com.krillion.cleaner.data.cleanerCategoryColor
import com.krillion.cleaner.model.StorageTreeNode
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.storage.StorageMap

@Composable
fun WizTreeStorageMap(
    root: StorageTreeNode, selectedPaths: Set<String>, onToggleSelect: (String) -> Unit,
    onInspectNode: (StorageTreeNode) -> Unit, modifier: Modifier = Modifier,
) {
    StorageMap(
        categoryColor = ::cleanerCategoryColor,
        thumbnail = { child, selected ->
            CleanerFileThumbnail(path = child.path, fileName = child.name, category = child.category,
                lastModifiedMs = 0L, isDirectory = child.isDirectory, size = 42.dp, selected = selected)
        },
        zoomIn = appString(R.string.map_zoom_in), zoomOut = appString(R.string.map_zoom_out),
        resetLabel = appString(R.string.map_reset), root = root, selectedPaths = selectedPaths,
        onToggleSelect = onToggleSelect, onInspectNode = onInspectNode, modifier = modifier,
    )
}
