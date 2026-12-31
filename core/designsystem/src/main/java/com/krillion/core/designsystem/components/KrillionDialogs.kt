package com.krillion.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.locale.appString

/**
 * Diálogo padrão de confirmação para ações destrutivas ou irreversíveis em toda a suíte Krillion.
 */
@Composable
fun KrillionConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = appString(R.string.krillion_btn_confirm),
    cancelLabel: String = appString(R.string.krillion_btn_cancel),
    isDestructive: Boolean = true,
    confirmIcon: ImageVector? = if (isDestructive) Icons.Outlined.DeleteOutline else Icons.Outlined.Check,
    holdDurationMillis: Int = 450,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.SemiBold) },
        text = { Text(text = message) },
        confirmButton = {
            if (isDestructive) {
                KrillionHoldToConfirmButton(
                    insideConfirmationDialog = true,
                    label = confirmLabel,
                    onConfirmed = onConfirm,
                    holdDurationMillis = holdDurationMillis,
                    icon = confirmIcon,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    fillColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    filledContentColor = MaterialTheme.colorScheme.onError,
                )
            } else {
                KrillionHoldToConfirmButton(
                    insideConfirmationDialog = true,
                    label = confirmLabel,
                    onConfirmed = onConfirm,
                    holdDurationMillis = holdDurationMillis,
                    icon = confirmIcon,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    fillColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    filledContentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelLabel)
            }
        },
    )
}

/**
 * Cartão reutilizável para exportação e importação local via SAF dentro de [KrillionSettingsScreen].
 */
@Composable
fun KrillionBackupSection(
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
    sectionTitle: String = appString(R.string.krillion_section_backup),
    subtitle: String = appString(R.string.krillion_backup_sub),
    exportLabel: String = appString(R.string.krillion_btn_export),
    importLabel: String = appString(R.string.krillion_btn_import),
) {
    KrillionSettingsGroup(
        title = sectionTitle,
        modifier = modifier,
    ) {
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onExportClick,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Upload,
                    contentDescription = null,
                )
                Text(
                    text = exportLabel,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            OutlinedButton(
                onClick = onImportClick,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                )
                Text(
                    text = importLabel,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}

/**
 * Ergonômico ModalBottomSheet reutilizável para formulários densos com suporte a teclado (`imePadding`),
 * rolagem vertical, contraste explícito e tema escuro AMOLED obsidiana.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KrillionModalSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = appString(R.string.krillion_btn_cancel),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

/**
 * Diálogo reutilizável com um único campo de texto (criar, renomear, tags, senha/PIN).
 * Quando [isSecret] = true, aplica `FLAG_SECURE` via [KrillionSecureScreenEffect] e mascara a entrada.
 */
@Composable
fun KrillionTextInputDialog(
    title: String,
    label: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    initialValue: String = "",
    placeholder: String? = null,
    confirmLabel: String = appString(R.string.krillion_btn_save),
    cancelLabel: String = appString(R.string.krillion_btn_cancel),
    singleLine: Boolean = true,
    isSecret: Boolean = false,
    allowBlank: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    supportingText: String? = null,
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    if (isSecret) {
        KrillionSecureScreenEffect(enabled = true)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.SemiBold) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                placeholder = placeholder?.let { p -> { Text(p) } },
                supportingText = supportingText?.let { s -> { Text(s) } },
                singleLine = singleLine,
                visualTransformation = if (isSecret) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = keyboardOptions,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                enabled = allowBlank || value.isNotBlank(),
                onClick = { onConfirm(if (isSecret) value else value.trim()) },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelLabel)
            }
        },
    )
}
