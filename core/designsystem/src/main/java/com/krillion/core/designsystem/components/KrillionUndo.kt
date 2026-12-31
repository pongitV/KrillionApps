package com.krillion.core.designsystem.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.launch

@Composable
fun rememberKrillionUndo(host: SnackbarHostState): (() -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    val message = appString(R.string.krillion_item_removed)
    val action = appString(R.string.krillion_undo_action)
    return { undo ->
        scope.launch {
            host.currentSnackbarData?.dismiss()
            val result = host.showSnackbar(message, action, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) undo()
        }
    }
}
