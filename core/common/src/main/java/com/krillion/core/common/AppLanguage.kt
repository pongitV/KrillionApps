package com.krillion.core.common

/**
 * Supported display languages across all Krillion apps.
 * Default is [EN_US].
 */
enum class AppLanguage(
    val tag: String,
    val displayName: String,
) {
    EN_US(tag = "en-US", displayName = "English (US)"),
    PT_BR(tag = "pt-BR", displayName = "Português (Brasil)");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) || it.name.equals(tag, ignoreCase = true) }
                ?: EN_US
    }
}
