package com.krillion.core.common

import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.io.OutputStream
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
        writeAtomic(file) { it.write(bytes) }
    }

    private val locks = Array(64) { Any() }

    /** Mesmo diretório e troca atômica. Uma falha mantém o original intacto. */
    fun writeAtomic(file: File, write: (OutputStream) -> Unit) {
        val target = file.absoluteFile
        synchronized(locks[target.path.hashCode() and 63]) {
            val dir = requireNotNull(target.parentFile)
            dir.mkdirs()
            val temp = File.createTempFile("krillion-", ".tmp", dir)
            try {
                temp.outputStream().use(write)
                Files.move(temp.toPath(), target.toPath(),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } finally {
                temp.delete()
            }
        }
    }
}
