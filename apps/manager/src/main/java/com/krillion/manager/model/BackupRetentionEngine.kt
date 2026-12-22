package com.krillion.manager.model

import com.krillion.manager.data.ApkBackupEntry

// Regras de retenção de backups locais e validação de feed GitHub customizado
object BackupRetentionEngine {
    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    fun selectBackupsToPrune(
        entries: List<ApkBackupEntry>,
        keepPerApp: Int = 2,
    ): List<ApkBackupEntry> {
        val safeKeep = keepPerApp.coerceAtLeast(1)
        return entries
            .groupBy { it.appId }
            .values
            .flatMap { group ->
                group.sortedByDescending { it.createdAtMillis }.drop(safeKeep)
            }
    }

    fun normalizeCustomRepoSlug(raw: String): String? {
        val clean = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .trimEnd('/')
        return clean.takeIf { REPO_SLUG_REGEX.matches(it) }
    }
}
