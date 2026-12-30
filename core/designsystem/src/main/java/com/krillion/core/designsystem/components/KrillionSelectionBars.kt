package com.krillion.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.locale.appString

data class KrillionSelectionAction(
    val icon: ImageVector,
    val contentDescription: String,
    val tint: Color? = null,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * Barra superior contextual reutilizável para modo de seleção múltipla em qualquer app Krillion.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KrillionSelectionTopBar(
    title: String,
    onClearSelection: () -> Unit,
    onSelectAll: (() -> Unit)? = null,
    selectAllDescription: String = appString(R.string.krillion_btn_confirm),
    extraActions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        navigationIcon = {
            IconButton(onClick = onClearSelection) {
                Icon(Icons.Outlined.Close, contentDescription = appString(R.string.krillion_btn_cancel))
            }
        },
        title = { Text(text = title) },
        actions = {
            if (onSelectAll != null) {
                IconButton(onClick = onSelectAll) {
                    Icon(Icons.Outlined.SelectAll, contentDescription = selectAllDescription)
                }
            }
            extraActions()
        },
    )
}

/**
 * Trilho lateral flutuante reutilizável de seleção múltipla (alinhado ao estilo Files/Cleaner).
 */
@Composable
fun BoxScope.KrillionFloatingSelectionRail(
    selectedCount: Int,
    actions: List<KrillionSelectionAction>,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier,
    endPadding: Dp = 12.dp,
    bottomPadding: Dp = 96.dp,
) {
    Surface(
        modifier = modifier
            .align(Alignment.BottomEnd)
            .padding(end = endPadding, bottom = bottomPadding),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = selectedCount.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            HorizontalDivider(
                modifier = Modifier.size(width = 28.dp, height = 1.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            actions.forEach { action ->
                IconButton(
                    enabled = action.enabled,
                    onClick = action.onClick,
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = action.contentDescription,
                        tint = action.tint ?: MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.size(width = 28.dp, height = 1.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            IconButton(onClick = onClearSelection) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = appString(R.string.krillion_btn_cancel),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
