package com.krillion.core.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File

/**
 * Representa um conteúdo textual compartilhado entre aplicativos da suíte Krillion via ACTION_SEND.
 */
data class SharedTextPayload(
    val title: String?,
    val body: String,
)

/**
 * Utilitário compartilhado de interoperabilidade local entre os aplicativos Krillion (sem rede).
 * Permite exportar e receber textos/Markdown/arquivos via Intents padrão e FileProvider.
 */
object KrillionShareHelper {
    private const val MAX_SHARED_STREAM_BYTES = 512 * 1024

    /**
     * Extrai título e corpo de uma [Intent] com ação `ACTION_SEND` e tipo `text/plain`.
     */
    fun extractSharedText(intent: Intent?): SharedTextPayload? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val mimeType = intent.type.orEmpty()
        if (mimeType.isNotEmpty() && !mimeType.startsWith("text/")) return null

        val rawBody = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        val rawTitle = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim()?.takeIf { it.isNotEmpty() }
        if (rawBody.isEmpty() && rawTitle == null) return null

        return SharedTextPayload(
            title = rawTitle,
            body = rawBody.ifEmpty { rawTitle.orEmpty() },
        )
    }

    /**
     * Versão estendida que também lê `EXTRA_STREAM` (`ACTION_SEND`) e `ACTION_VIEW` de arquivos de texto (`text/`).
     */
    fun extractSharedText(context: Context, intent: Intent?): SharedTextPayload? {
        if (intent == null) return null
        extractSharedText(intent)?.let { return it }

        val action = intent.action
        val mimeType = intent.type.orEmpty()
        val uri: Uri? = when {
            action == Intent.ACTION_SEND && mimeType.startsWith("text/") -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            action == Intent.ACTION_VIEW && mimeType.startsWith("text/") -> intent.data
            else -> null
        }
        if (uri == null) return null
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(MAX_SHARED_STREAM_BYTES)
                var total = 0
                while (total < buf.size) {
                    val read = stream.read(buf, total, buf.size - total)
                    if (read <= 0) break
                    total += read
                }
                String(buf, 0, total, Charsets.UTF_8)
            }
        }.getOrNull()?.trim().orEmpty()
        if (text.isEmpty()) return null
        val title = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim()?.takeIf { it.isNotEmpty() }
            ?: KrillionSafUtils.queryDisplayName(context, uri, fallback = "").substringBeforeLast('.').takeIf { it.isNotBlank() }
        return SharedTextPayload(title = title, body = text)
    }

    fun resolveFileProviderUri(
        context: Context,
        file: File,
        authoritySuffix: String = "fileprovider",
    ): Uri = FileProvider.getUriForFile(context, "${context.packageName}.$authoritySuffix", file)

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
        authoritySuffix: String = "fileprovider",
    ): Boolean = runCatching {
        val uri = resolveFileProviderUri(context, file, authoritySuffix)
        shareFileUri(context, uri, mimeType, chooserTitle)
    }.getOrDefault(false)

    fun shareFileUri(
        context: Context,
        uri: Uri,
        mimeType: String,
        chooserTitle: String,
    ): Boolean = runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun openFile(
        context: Context,
        file: File,
        mimeType: String,
        authoritySuffix: String = "fileprovider",
    ): Boolean = runCatching {
        val uri = resolveFileProviderUri(context, file, authoritySuffix)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(viewIntent)
        true
    }.getOrDefault(false)

    /**
     * Cria uma [Intent] `ACTION_SEND` pronta para abrir o seletor do sistema (ex.: enviar ao Notes ou Tasks).
     */
    fun createShareTextIntent(
        title: String?,
        body: String,
        chooserTitle: String,
    ): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
            if (!title.isNullOrBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, title)
            }
        }
        return Intent.createChooser(sendIntent, chooserTitle)
    }

    /**
     * Inicia o seletor de compartilhamento padrão do Android para enviar [body] a outro app.
     */
    fun sharePlainText(
        context: Context,
        title: String?,
        body: String,
        chooserTitle: String,
    ) {
        val chooser = createShareTextIntent(title = title, body = body, chooserTitle = chooserTitle)
        if (context !is android.app.Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    /**
     * Formata um título e uma lista de pares chave/valor em Markdown limpo para colar no Notes.
     */
    fun formatMarkdownDocument(
        title: String,
        sections: List<Pair<String, String>>,
    ): String = buildString {
        append("# ").append(title.trim()).append('\n')
        for ((sectionTitle, sectionBody) in sections) {
            if (sectionBody.isBlank()) continue
            append('\n')
            if (sectionTitle.isNotBlank()) {
                append("## ").append(sectionTitle.trim()).append('\n')
            }
            append(sectionBody.trim()).append('\n')
        }
    }.trimEnd()
}
