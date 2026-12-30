package com.krillion.core.common

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.annotation.StringRes

/**
 * Helper unificado de área de transferência para toda a suíte Krillion.
 * Quando `sensitive = true`, marca `EXTRA_IS_SENSITIVE` (Android 13+) para evitar
 * pré-visualizações e captura por gerenciadores de clipboard.
 */
object KrillionClipboard {
    const val EXTRA_IS_SENSITIVE_COMPAT = "android.content.extra.IS_SENSITIVE"

    fun copyText(
        context: Context,
        label: String,
        text: String,
        toastMessage: String? = null,
        sensitive: Boolean = false,
    ): Boolean {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        val clip = ClipData.newPlainText(label, text)
        if (sensitive) {
            clip.description.extras = PersistableBundle().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
                putBoolean(EXTRA_IS_SENSITIVE_COMPAT, true)
            }
        }
        val ok = runCatching { cm.setPrimaryClip(clip); true }.getOrDefault(false)
        if (ok && !toastMessage.isNullOrBlank()) {
            Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
        }
        return ok
    }

    fun copyText(
        context: Context,
        label: String,
        text: String,
        @StringRes toastResId: Int,
        sensitive: Boolean = false,
    ): Boolean = copyText(
        context = context,
        label = label,
        text = text,
        toastMessage = context.getString(toastResId),
        sensitive = sensitive,
    )
}
