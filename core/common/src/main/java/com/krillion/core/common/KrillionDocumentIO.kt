package com.krillion.core.common

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.IOException

object KrillionDocumentIO {
    /** Não confia no tamanho informado pelo provedor. Nunca retorna dados truncados. */
    fun readLimited(source: InputStream, maxBytes: Int): ByteArray {
        require(maxBytes > 0)
        val result = ByteArrayOutputStream(minOf(maxBytes, 8192))
        val buffer = ByteArray(8192)
        while (true) {
            val count = source.read(buffer)
            if (count < 0) return result.toByteArray()
            if (count > maxBytes - result.size()) throw IOException("Document exceeds size limit")
            result.write(buffer, 0, count)
        }
    }
}
