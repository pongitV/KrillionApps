package com.krillion.launcher.model

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Motor puro para categorização automática (Smart Launcher 5), ordenação, busca universal e cálculo rápido inline.
 */
object LauncherCategoryEngine {
    fun classifyApp(
        app: LauncherAppItem,
        overrides: Map<String, String> = emptyMap(),
    ): String {
        overrides[app.packageName]?.takeIf { it.isNotBlank() }?.let { return it }
        val p = app.packageName.lowercase(Locale.US)
        val l = app.label.lowercase(Locale.US)

        return when {
            p in setOf("com.krillion.phone", "com.krillion.messages", "com.krillion.contacts", "com.krillion.email") ||
                containsAny(p, "whatsapp", "telegram", "signal", "discord", "mail", "dialer", "mms", "sms", "messenger", "chat") ||
                containsAny(l, "phone", "messages", "email", "contacts", "telefone", "mensagens", "contatos") -> "communication"

            p in setOf("com.krillion.music", "com.krillion.video", "com.krillion.gallery", "com.krillion.camera") ||
                containsAny(p, "spotify", "youtube", "vlc", "mpv", "music", "video", "gallery", "camera", "photo", "netflix", "podcast") ||
                containsAny(l, "music", "video", "gallery", "camera", "galeria", "câmera", "música", "vídeo") -> "media"

            p in setOf("com.krillion.notes", "com.krillion.tasks", "com.krillion.calendar", "com.krillion.calculator", "com.krillion.clock") ||
                containsAny(p, "notes", "obsidian", "tasks", "todo", "calendar", "docs", "sheets", "office", "calc", "clock", "alarm") ||
                containsAny(l, "notes", "notas", "tasks", "tarefas", "calendar", "calendário", "calculator", "clock", "relógio") -> "productivity"

            p in setOf("com.krillion.manager", "com.krillion.files", "com.krillion.freezer", "com.krillion.appmanager", "com.krillion.sysinfo") ||
                containsAny(p, "settings", "system", "android.vending", "packageinstaller", "manager", "files", "freezer", "sysinfo") ||
                containsAny(l, "settings", "configurações", "files", "arquivos", "manager", "system info") -> "system"

            containsAny(p, "game", "unity", "minecraft", "roblox", "epic", "steam", "supercell", "mojang") ||
                containsAny(l, "game", "jogo", "play games") -> "games"

            else -> "utilities"
        }
    }

    fun filterAndSortDrawer(
        apps: List<LauncherAppItem>,
        categoryId: String?,
        sortMode: DrawerSortMode,
        hiddenPackages: Set<String>,
        customLabels: Map<String, String>,
        categoryOverrides: Map<String, String>,
        usageCounts: Map<String, Int>,
        query: String,
        customOrder: List<String> = emptyList(),
    ): List<LauncherAppItem> {
        val q = query.trim().lowercase(Locale.US)
        val filtered = apps.filter { app ->
            if (app.packageName in hiddenPackages) return@filter false
            val displayLabel = customLabels[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
            val okQuery = q.isEmpty() ||
                displayLabel.lowercase(Locale.US).contains(q) ||
                app.packageName.lowercase(Locale.US).contains(q)
            val okCategory = categoryId.isNullOrBlank() || classifyApp(app, categoryOverrides) == categoryId
            okQuery && okCategory
        }
        return when (sortMode) {
            DrawerSortMode.CUSTOM -> {
                val orderMap = customOrder.withIndex().associate { (i, pkg) -> pkg to i }
                filtered.sortedWith(
                    compareBy<LauncherAppItem> { orderMap[it.packageName] ?: Int.MAX_VALUE }
                        .thenBy { (customLabels[it.packageName]?.takeIf { lbl -> lbl.isNotBlank() } ?: it.label).lowercase(Locale.US) },
                )
            }
            DrawerSortMode.ALPHA_ASC -> filtered.sortedBy {
                (customLabels[it.packageName]?.takeIf { lbl -> lbl.isNotBlank() } ?: it.label).lowercase(Locale.US)
            }
            DrawerSortMode.MOST_USED -> filtered.sortedWith(
                compareByDescending<LauncherAppItem> { usageCounts[it.packageName] ?: 0 }
                    .thenBy { (customLabels[it.packageName] ?: it.label).lowercase(Locale.US) },
            )
            DrawerSortMode.RECENTLY_INSTALLED -> filtered.sortedByDescending { it.installedAtMillis }
        }
    }

    /**
     * Alinha uma posição normalizada (0..1) à grade customizada da tela inicial.
     */
    fun snapToHomeGrid(
        xFraction: Float,
        yFraction: Float,
        columns: Int,
        rows: Int,
    ): Pair<Float, Float> {
        val cols = columns.coerceIn(2, 10)
        val safeRows = rows.coerceIn(3, 12)
        val col = (xFraction * cols).roundToInt().coerceIn(0, cols - 1)
        val row = (yFraction * safeRows).roundToInt().coerceIn(0, safeRows - 1)
        return (col.toFloat() / cols.toFloat()) to (row.toFloat() / safeRows.toFloat())
    }

    /**
     * Normaliza a inicial de um rótulo removendo acentos (A..Z ou '#' para números/símbolos).
     */
    fun normalizeInitialBucket(label: String): Char {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return '#'
        val normalized = Normalizer.normalize(trimmed.substring(0, 1), Normalizer.Form.NFD)
        val asciiChar = normalized.firstOrNull { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
            ?: return '#'
        val upper = asciiChar.uppercaseChar()
        return if (upper in 'A'..'Z') upper else '#'
    }

    /**
     * Constrói o mapa letra -> primeiro índice na lista da gaveta.
     */
    fun buildDrawerAlphabetIndex(
        apps: List<LauncherAppItem>,
        customLabels: Map<String, String>,
    ): Map<Char, Int> = buildMap {
        apps.forEachIndexed { index, app ->
            val label = customLabels[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
            val bucket = normalizeInitialBucket(label)
            if (bucket !in this) {
                put(bucket, index)
            }
        }
    }

    /**
     * Retorna o índice da letra solicitada ou do balde populado mais próximo no alfabeto.
     */
    fun nearestAlphabetTargetIndex(
        letter: Char,
        sectionMap: Map<Char, Int>,
        alphabet: List<Char>,
    ): Int? {
        if (sectionMap.isEmpty()) return null
        sectionMap[letter]?.let { return it }
        val targetPos = alphabet.indexOf(letter)
        if (targetPos < 0) return sectionMap.values.minOrNull()
        for (distance in 1 until alphabet.size) {
            val before = targetPos - distance
            if (before >= 0) {
                sectionMap[alphabet[before]]?.let { return it }
            }
            val after = targetPos + distance
            if (after < alphabet.size) {
                sectionMap[alphabet[after]]?.let { return it }
            }
        }
        return sectionMap.values.minOrNull()
    }

    /**
     * Curva gaussiana (bell curve) usada na onda do alfabeto estilo Niagara Launcher.
     */
    fun niagaraWaveIntensity(
        index: Int,
        touchIndex: Float,
        spread: Float = 2.3f,
    ): Float {
        val safeSpread = spread.coerceAtLeast(0.1f)
        val delta = index.toFloat() - touchIndex
        val value = exp(-(delta * delta) / (2f * safeSpread * safeSpread))
        return value.coerceIn(0f, 1f)
    }

    /**
     * Avaliador leve de expressões aritméticas (`+`, `-`, `*`, `/`) para a busca universal.
     */
    fun evaluateQuickMath(rawQuery: String): String? {
        val expr = rawQuery.trim().replace(',', '.').replace("×", "*").replace("÷", "/")
        if (expr.length < 3 || !expr.any { it == '+' || it == '-' || it == '*' || it == '/' }) return null
        if (!Regex("^[0-9.+\\-*/()\\s]+$").matches(expr)) return null
        val tokens = tokenize(expr) ?: return null
        val result = runCatching { Parser(tokens).parse() }.getOrNull() ?: return null
        if (!result.isFinite()) return null
        val longVal = result.toLong()
        return if (kotlin.math.abs(result - longVal.toDouble()) < 1e-9) {
            longVal.toString()
        } else {
            String.format(Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
        }
    }

    private fun containsAny(text: String, vararg needles: String): Boolean =
        needles.any { text.contains(it) }

    private fun tokenize(expr: String): List<String>? {
        val out = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isWhitespace() -> i++
                c in "+-*/()" -> {
                    out.add(c.toString())
                    i++
                }
                c.isDigit() || c == '.' -> {
                    val start = i
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                    out.add(expr.substring(start, i))
                }
                else -> return null
            }
        }
        return out
    }

    private class Parser(private val tokens: List<String>) {
        private var pos = 0

        fun parse(): Double {
            val v = parseExpr()
            if (pos != tokens.size) error("Unexpected token")
            return v
        }

        private fun parseExpr(): Double {
            var left = parseTerm()
            while (pos < tokens.size && (tokens[pos] == "+" || tokens[pos] == "-")) {
                val op = tokens[pos++]
                val right = parseTerm()
                left = if (op == "+") left + right else left - right
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parseFactor()
            while (pos < tokens.size && (tokens[pos] == "*" || tokens[pos] == "/")) {
                val op = tokens[pos++]
                val right = parseFactor()
                left = if (op == "*") left * right else left / right
            }
            return left
        }

        private fun parseFactor(): Double {
            val tok = tokens.getOrNull(pos) ?: error("EOF")
            if (tok == "-") {
                pos++
                return -parseFactor()
            }
            if (tok == "(") {
                pos++
                val v = parseExpr()
                if (tokens.getOrNull(pos) != ")") error("Missing )")
                pos++
                return v
            }
            pos++
            return tok.toDouble()
        }
    }
}
