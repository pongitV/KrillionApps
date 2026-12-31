package com.krillion.reader.extensions

/** Compara o certificado do APK com o índice e com o vínculo local já existente. */
internal object ExtensionSigner {
    private val sha256 = Regex("[0-9a-f]{64}")

    fun fingerprint(certificate: ByteArray): String {
        val bytes = java.security.MessageDigest.getInstance("SHA-256").digest(certificate)
        val digits = "0123456789abcdef"
        return buildString(64) {
            for (byte in bytes) {
                val value = byte.toInt() and 0xff
                append(digits[value ushr 4])
                append(digits[value and 15])
            }
        }
    }

    fun normalize(value: String): String? = value.trim().lowercase()
        .replaceFirst(Regex("^sha-?256\\s*[:=]\\s*"), "")
        .filterNot { it == ':' || it.isWhitespace() || it == '-' }
        .takeIf { sha256.matches(it) }

    fun matches(lineage: Set<String>, repository: String, previous: String?): Boolean {
        if (lineage.isEmpty() || lineage.any { !sha256.matches(it) }) return false
        if (repository.isNotBlank() && normalize(repository) !in lineage) return false
        return previous == null || normalize(previous) in lineage
    }
}
