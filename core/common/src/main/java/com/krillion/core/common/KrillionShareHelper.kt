package com.krillion.core.common

import android.content.Context
import android.content.Intent

/**
 * Representa um conteúdo textual compartilhado entre aplicativos da suíte Krillion via ACTION_SEND.
 */
data class SharedTextPayload(
    val title: String?,
    val body: String,
)

/**
 * Utilitário compartilhado de interoperabilidade local entre os aplicativos Krillion (sem rede).
 * Permite exportar e receber textos/Markdown via Intents padrão do Android (`ACTION_SEND`).
 */
object KrillionShareHelper {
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
