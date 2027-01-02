package com.krillion.manager

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.text.Normalizer

internal fun groupOf(id: String) = when (id) {
    "launcher", "keyboard", "phone", "messages", "email" -> 1
    "calendar", "tasks", "notes", "calculator", "clock", "habits" -> 2
    "camera", "gallery", "music", "recorder", "reader" -> 3
    "files", "cleaner", "appmanager", "freezer", "sysinfo", "systemtools", "automations" -> 4
    "vpn", "maps", "weather" -> 5
    else -> 6
}

internal fun termsOf(id: String) = when (id) {
    "gallery" -> "video player mp4 movie filme foto fotos imagens editor pip picture in picture"
    "reader" -> "livro livros book ebook comics manga mangas manhwa webtoon komikku tachiyomi extensao"
    "phone" -> "contato contatos contacts dialer discador ligaçao chamadas"
    "automations" -> "automacao automacoes automação rotinas rotina macros tasker bateria shizuku"
    "habits" -> "humor diario check-in metas energia emocoes how we feel mood streak"
    "appmanager" -> "canta debloat appops congelar freezer permissoes aplicativos"
    "systemtools" -> "terminal adb shell system info hardware sensores bateria cpu gpu"
    "vpn" -> "vpn dns internet rede conexoes wireguard netguard shizuwall bloqueio"
    "files" -> "zip pasta transferir compartilhar wifi localsend lan"
    "cleaner" -> "limpar lixo duplicado armazenamento cache espaco treemap"
    "keyboard" -> "historico copiar colar clipboard"
    "messages" -> "sms mensagem otp spam"
    "manager" -> "apk backup atualizar instalar download tema"
    else -> ""
}

internal fun normalized(text: String) = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").trim()

@Composable
internal fun pins(): MutableState<Set<String>> {
    val prefs = LocalContext.current.getSharedPreferences("catalog", Context.MODE_PRIVATE)
    val ids = remember { mutableStateOf(prefs.getStringSet("pins", null).orEmpty().toSet()) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "pins") ids.value = prefs.getStringSet("pins", null).orEmpty().toSet()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return ids
}
