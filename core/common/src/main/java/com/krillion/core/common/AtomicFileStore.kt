package com.krillion.core.common

import java.io.File

/**
 * Utilitário compartilhado para leitura e gravação atômica de arquivos locais (JSON, Markdown, ICS).
 * Escreve primeiro em um arquivo temporário e depois substitui o destino para evitar corrupção.
 */
object AtomicFileStore {
    /**
     * Lê o conteúdo textual de [file] em UTF-8 ou retorna `null` se não existir ou falhar.
     */
    fun readTextOrNull(file: File): String? = runCatching {
        if (file.exists()) file.readText(Charsets.UTF_8) else null
    }.getOrNull()

    /**
     * Grava [content] em [file] de forma atômica usando arquivo temporário irmão.
     */
    fun writeTextAtomic(file: File, content: String) {
        writeBytesAtomic(file, content.toByteArray(Charsets.UTF_8))
    }

    /**
     * Grava [bytes] em [file] de forma atômica usando arquivo temporário irmão.
     */
    fun writeBytesAtomic(file: File, bytes: ByteArray) {
        file.parentFile?.mkdirs()
        val tempFile = File(file.parentFile, "${file.name}.tmp")
        tempFile.writeBytes(bytes)
        if (!tempFile.renameTo(file)) {
            file.writeBytes(bytes)
            tempFile.delete()
        }
    }
}
