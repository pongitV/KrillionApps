package com.krillion.core.designsystem.locale

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.krillion.core.common.AppLanguage
import java.util.Locale

val LocalAppResources = compositionLocalOf<Resources> {
    error("LocalAppResources not provided. Wrap content with ProvideAppLanguage.")
}

/**
 * Provides locale-overridden [Resources] via [LocalAppResources] without replacing
 * [LocalContext], keeping Activity/Window/PackageManager lookups intact.
 */
@Composable
fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val localizedResources = remember(context, language) {
        val locale = Locale.forLanguageTag(language.tag)
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        context.createConfigurationContext(config).resources
    }
    CompositionLocalProvider(LocalAppResources provides localizedResources) {
        content()
    }
}

/**
 * Resolves a string resource using the currently selected [AppLanguage] resources.
 */
@Composable
fun appString(@StringRes id: Int, vararg formatArgs: Any): String {
    val resources = LocalAppResources.current
    return if (formatArgs.isEmpty()) {
        resources.getString(id)
    } else {
        resources.getString(id, *formatArgs)
    }
}
