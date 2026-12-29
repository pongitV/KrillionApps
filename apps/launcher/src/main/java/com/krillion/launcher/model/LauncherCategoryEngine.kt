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
            p in setOf("com.krillion.phone", "com.krillion.messages", "com.krillion.email") ||
                containsAny(p, "whatsapp", "telegram", "signal", "discord", "mail", "dialer", "mms", "sms", "messenger", "chat") ||
                containsAny(l, "phone", "messages", "email", "contacts", "telefone", "mensagens", "contatos") -> "communication"

            p in setOf("com.krillion.music", "com.krillion.video", "com.krillion.gallery", "com.krillion.camera", "com.krillion.recorder") ||
                containsAny(p, "spotify", "youtube", "vlc", "mpv", "music", "video", "gallery", "camera", "photo", "netflix", "podcast", "recorder") ||
                containsAny(l, "music", "video", "gallery", "camera", "recorder", "galeria", "câmera", "música", "vídeo", "gravador") -> "media"

            p in setOf("com.krillion.notes", "com.krillion.tasks", "com.krillion.calendar", "com.krillion.calculator", "com.krillion.clock", "com.krillion.reader") ||
                containsAny(p, "notes", "obsidian", "tasks", "todo", "calendar", "docs", "sheets", "office", "calc", "clock", "alarm", "reader", "epub", "pdf") ||
                containsAny(l, "notes", "notas", "tasks", "tarefas", "calendar", "calendário", "calculator", "clock", "relógio", "reader", "leitor") -> "productivity"

            p in setOf("com.krillion.manager", "com.krillion.files", "com.krillion.freezer", "com.krillion.appmanager", "com.krillion.sysinfo", "com.krillion.cleaner", "com.krillion.vpn", "com.krillion.keyboard") ||
                containsAny(p, "settings", "system", "android.vending", "packageinstaller", "manager", "files", "freezer", "sysinfo", "cleaner", "keyboard", "vpn") ||
                containsAny(l, "settings", "configurações", "files", "arquivos", "manager", "system info", "cleaner", "limpador", "keyboard", "teclado", "vpn") -> "system"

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
        val showHiddenOnly = categoryId == LAUNCHER_HIDDEN_FILTER_ID
        val filtered = apps.filter { app ->
            val isHidden = app.packageName in hiddenPackages
            if (showHiddenOnly) {
                if (!isHidden) return@filter false
            } else {
                if (isHidden) return@filter false
            }
            val displayLabel = customLabels[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
            val okQuery = q.isEmpty() ||
                displayLabel.lowercase(Locale.US).contains(q) ||
                app.packageName.lowercase(Locale.US).contains(q)
            val okCategory = showHiddenOnly || categoryId.isNullOrBlank() || classifyApp(app, categoryOverrides) == categoryId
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
            DrawerSortMode.ALPHA_ASC -> filtered.sortedWith(
                compareBy<LauncherAppItem> {
                    val displayLabel = customLabels[it.packageName]?.takeIf { lbl -> lbl.isNotBlank() } ?: it.label
                    alphabetBucketSortOrder(normalizeInitialBucket(displayLabel))
                }.thenBy {
                    val displayLabel = customLabels[it.packageName]?.takeIf { lbl -> lbl.isNotBlank() } ?: it.label
                    normalizeForAlphaSort(displayLabel)
                }.thenBy {
                    val displayLabel = customLabels[it.packageName]?.takeIf { lbl -> lbl.isNotBlank() } ?: it.label
                    displayLabel.lowercase(Locale.US)
                },
            )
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
     * Alinha um widget ao centro horizontal (eixo vertical central da tela) quando dentro do limiar.
     */
    fun snapWidgetToCenter(
        xFraction: Float,
        widthFraction: Float,
        threshold: Float = 0.035f,
    ): Pair<Float, Boolean> {
        val safeW = widthFraction.coerceIn(0.14f, 1f)
        val clampedX = xFraction.coerceIn(0f, (1f - safeW).coerceAtLeast(0f))
        val centeredX = ((1f - safeW) / 2f).coerceAtLeast(0f)
        val centerOffset = abs((clampedX + safeW / 2f) - 0.5f)
        return if (centerOffset <= threshold) centeredX to true else clampedX to false
    }

    /**
     * Reposiciona automaticamente apps e pastas ao redimensionar a grade da tela inicial,
     * evitando colisões entre ícones e widgets e expandindo páginas em caso de overflow.
     */
    fun reflowPlacementsForGrid(
        placements: List<LauncherHomePlacement>,
        pageCount: Int,
        newCols: Int,
        newRows: Int,
        maxPages: Int = 8,
        widgetFeedPages: Map<Int, LauncherWidgetFeedPageConfig> = emptyMap(),
    ): GridReflowResult {
        val cols = newCols.coerceIn(2, 10)
        val rows = newRows.coerceIn(3, 12)
        val safeMaxPages = maxPages.coerceIn(1, 8)
        var effectivePageCount = pageCount.coerceIn(1, safeMaxPages)

        val cleaned = placements.filterNot { it.kind == HomeItemKind.CLOCK }
        val widgets = cleaned.filter { it.kind == HomeItemKind.WIDGET }.map { w ->
            val clampedPage = w.page.coerceIn(0, effectivePageCount - 1)
            val feedCfg = widgetFeedPages[clampedPage]?.takeIf { it.enabled }
            val clampedW = w.widthFraction.coerceIn(0.14f, 1f)
            val clampedH = if (feedCfg != null) {
                w.heightFraction.coerceIn(0.08f, 1.5f)
            } else {
                w.heightFraction.coerceIn(0.08f, 0.95f)
            }
            val maxY = if (feedCfg != null) {
                200.0f
            } else {
                (1f - clampedH).coerceAtLeast(0f)
            }
            w.copy(
                page = clampedPage,
                xFraction = w.xFraction.coerceIn(0f, (1f - clampedW).coerceAtLeast(0f)),
                yFraction = w.yFraction.coerceIn(0f, maxY),
                widthFraction = clampedW,
                heightFraction = clampedH,
            )
        }

        val widgetCellsByPage = mutableMapOf<Int, MutableSet<Pair<Int, Int>>>()
        widgets.forEach { widget ->
            val covered = widgetCellsByPage.getOrPut(widget.page) { mutableSetOf() }
            val right = widget.xFraction + widget.widthFraction
            val bottom = widget.yFraction + widget.heightFraction
            for (r in 0 until rows) {
                val centerY = (r + 0.5f) / rows.toFloat()
                if (centerY < widget.yFraction || centerY > bottom) continue
                for (c in 0 until cols) {
                    val centerX = (c + 0.5f) / cols.toFloat()
                    if (centerX >= widget.xFraction && centerX <= right) {
                        covered.add(c to r)
                    }
                }
            }
        }

        val appCellsByPage = mutableMapOf<Int, MutableSet<Pair<Int, Int>>>()
        val allIcons = cleaned.filter { it.kind == HomeItemKind.APP || it.kind == HomeItemKind.FOLDER }
        val freeIcons = allIcons
            .filter { it.freePosition == true }
            .map { item ->
                item.copy(
                    page = item.page.coerceIn(0, effectivePageCount - 1),
                    xFraction = item.xFraction.coerceIn(0f, 0.94f),
                    yFraction = item.yFraction.coerceIn(0f, 0.94f),
                )
            }
        val icons = allIcons
            .filter { it.freePosition != true }
            .sortedWith(compareBy<LauncherHomePlacement> { it.page }.thenBy { it.yFraction }.thenBy { it.xFraction }.thenBy { it.id })

        val cellW = 1f / cols.toFloat()
        val cellH = 1f / rows.toFloat()

        val reflowedIcons = icons.map { item ->
            val startPage = item.page.coerceIn(0, effectivePageCount - 1)
            val desiredCol = ((item.xFraction + 0.0001f) * cols).toInt().coerceIn(0, cols - 1)
            val desiredRow = ((item.yFraction + 0.0001f) * rows).toInt().coerceIn(0, rows - 1)

            var chosenPage = startPage
            var chosenCell: Pair<Int, Int>? = findNearestFreeCell(
                desiredCol = desiredCol,
                desiredRow = desiredRow,
                cols = cols,
                rows = rows,
                blocked = (widgetCellsByPage[startPage].orEmpty()) + (appCellsByPage[startPage].orEmpty()),
            )

            if (chosenCell == null) {
                for (p in (startPage + 1) until safeMaxPages) {
                    val occupied = (widgetCellsByPage[p].orEmpty()) + (appCellsByPage[p].orEmpty())
                    val firstFree = findFirstFreeCell(cols, rows, occupied)
                    if (firstFree != null) {
                        chosenPage = p
                        chosenCell = firstFree
                        effectivePageCount = maxOf(effectivePageCount, p + 1)
                        break
                    }
                }
            }

            if (chosenCell == null) {
                // Todas as páginas até maxPages estão bloqueadas por widgets; evita sobrepor outro app/pasta
                chosenPage = startPage
                chosenCell = findNearestFreeCell(
                    desiredCol = desiredCol,
                    desiredRow = desiredRow,
                    cols = cols,
                    rows = rows,
                    blocked = appCellsByPage[startPage].orEmpty(),
                ) ?: (desiredCol to desiredRow)
            }

            appCellsByPage.getOrPut(chosenPage) { mutableSetOf() }.add(chosenCell)
            item.copy(
                page = chosenPage,
                xFraction = chosenCell.first.toFloat() / cols.toFloat(),
                yFraction = chosenCell.second.toFloat() / rows.toFloat(),
                widthFraction = cellW,
                heightFraction = cellH,
            )
        }

        return GridReflowResult(
            placements = widgets + freeIcons + reflowedIcons,
            pageCount = effectivePageCount,
        )
    }

    /**
     * Troca de posição todos os itens entre duas telas válidas da tela inicial.
     */
    fun swapHomePages(
        placements: List<LauncherHomePlacement>,
        pageA: Int,
        pageB: Int,
        pageCount: Int,
    ): List<LauncherHomePlacement> {
        if (pageA == pageB || pageA !in 0 until pageCount || pageB !in 0 until pageCount) {
            return placements
        }
        return placements.map { p ->
            when (p.page) {
                pageA -> p.copy(page = pageB)
                pageB -> p.copy(page = pageA)
                else -> p
            }
        }
    }

    /**
     * Troca as configurações de feed de widgets ao inverter duas páginas.
     */
    fun swapWidgetFeedPages(
        configs: Map<Int, LauncherWidgetFeedPageConfig>,
        pageA: Int,
        pageB: Int,
        pageCount: Int,
    ): Map<Int, LauncherWidgetFeedPageConfig> {
        if (pageA == pageB || pageA !in 0 until pageCount || pageB !in 0 until pageCount) {
            return configs
        }
        return buildMap {
            configs.forEach { (idx, cfg) ->
                val target = when (idx) {
                    pageA -> pageB
                    pageB -> pageA
                    else -> idx
                }
                put(target, cfg)
            }
        }
    }

    /**
     * Remove a configuração de feed da página excluída e desloca índices posteriores.
     */
    fun removeWidgetFeedPage(
        configs: Map<Int, LauncherWidgetFeedPageConfig>,
        pageToRemove: Int,
        pageCount: Int,
    ): Map<Int, LauncherWidgetFeedPageConfig> {
        if (pageCount <= 1 || pageToRemove !in 0 until pageCount) {
            return configs
        }
        return buildMap {
            configs.forEach { (idx, cfg) ->
                when {
                    idx == pageToRemove -> Unit
                    idx > pageToRemove -> put(idx - 1, cfg)
                    else -> put(idx, cfg)
                }
            }
        }
    }

    /**
     * Remove uma tela inicial deslocando as páginas seguintes e migrando itens com resolução de colisão.
     */
    fun removeHomePage(
        placements: List<LauncherHomePlacement>,
        pageCount: Int,
        pageToRemove: Int,
        cols: Int,
        rows: Int,
    ): GridReflowResult {
        if (pageCount <= 1 || pageToRemove !in 0 until pageCount) {
            return GridReflowResult(placements = placements, pageCount = pageCount.coerceIn(1, 8))
        }
        val newPageCount = (pageCount - 1).coerceAtLeast(1)
        val fallbackPage = (pageToRemove - 1).coerceAtLeast(0)
        val hadIconsOnRemovedPage = placements.any {
            it.page == pageToRemove && (it.kind == HomeItemKind.APP || it.kind == HomeItemKind.FOLDER)
        }

        val remapped = placements
            .filterNot { it.kind == HomeItemKind.CLOCK }
            .map { p ->
                val nextPage = when {
                    p.page == pageToRemove -> fallbackPage
                    p.page > pageToRemove -> p.page - 1
                    else -> p.page
                }
                p.copy(page = nextPage.coerceIn(0, newPageCount - 1))
            }

        if (!hadIconsOnRemovedPage) {
            return GridReflowResult(placements = remapped, pageCount = newPageCount)
        }

        val otherPages = remapped.filter { it.page != fallbackPage }
        val fallbackItems = remapped.filter { it.page == fallbackPage }
        val reflowedFallback = reflowPlacementsForGrid(
            placements = fallbackItems,
            pageCount = 1,
            newCols = cols,
            newRows = rows,
            maxPages = 8,
        )
        val resolvedFallback = if (reflowedFallback.pageCount == 1) {
            reflowedFallback.placements.map { it.copy(page = fallbackPage) }
        } else {
            // Se houver overflow após mesclar na página anterior, faz reflow global seguro
            val globalReflow = reflowPlacementsForGrid(
                placements = remapped,
                pageCount = newPageCount,
                newCols = cols,
                newRows = rows,
                maxPages = 8,
            )
            return globalReflow
        }

        return GridReflowResult(
            placements = otherPages + resolvedFallback,
            pageCount = newPageCount,
        )
    }

    private fun findNearestFreeCell(
        desiredCol: Int,
        desiredRow: Int,
        cols: Int,
        rows: Int,
        blocked: Set<Pair<Int, Int>>,
    ): Pair<Int, Int>? {
        var bestCell: Pair<Int, Int>? = null
        var bestScore = Int.MAX_VALUE
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cell = c to r
                if (cell in blocked) continue
                val dx = c - desiredCol
                val dy = r - desiredRow
                // Desempate prefere manter o item na mesma linha ou abaixo, evitando inverter ordem vertical
                val upwardPenalty = if (r < desiredRow) 1 else 0
                val score = (dx * dx + dy * dy) * 2 + upwardPenalty
                if (score < bestScore) {
                    bestScore = score
                    bestCell = cell
                }
            }
        }
        return bestCell
    }

    private fun findFirstFreeCell(
        cols: Int,
        rows: Int,
        blocked: Set<Pair<Int, Int>>,
    ): Pair<Int, Int>? {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cell = c to r
                if (cell !in blocked) return cell
            }
        }
        return null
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

    private fun alphabetBucketSortOrder(bucket: Char): Int =
        if (bucket in 'A'..'Z') bucket - 'A' else 26

    private fun normalizeForAlphaSort(label: String): String {
        val normalized = Normalizer.normalize(label.trim(), Normalizer.Form.NFD)
        return buildString(normalized.length) {
            normalized.forEach { ch ->
                if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                    append(ch)
                }
            }
        }.lowercase(Locale.US)
    }

    /**
     * Constrói seções com cabeçalho por letra e mapa de índices planos (compatível com lista e grade).
     */
    fun buildDrawerAlphabetSections(
        apps: List<LauncherAppItem>,
        customLabels: Map<String, String>,
    ): DrawerAlphabetSections {
        val entries = mutableListOf<DrawerListEntry>()
        val headerIndexByLetter = mutableMapOf<Char, Int>()
        var lastBucket: Char? = null
        apps.forEach { app ->
            val label = customLabels[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
            val bucket = normalizeInitialBucket(label)
            if (bucket != lastBucket && bucket !in headerIndexByLetter) {
                headerIndexByLetter[bucket] = entries.size
                entries.add(DrawerListEntry.Header(bucket))
            }
            lastBucket = bucket
            entries.add(DrawerListEntry.App(app))
        }
        return DrawerAlphabetSections(
            entries = entries,
            headerIndexByLetter = headerIndexByLetter,
        )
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
     * Atualiza a lista do Dock: remove se já estiver fixado, adiciona se houver espaço
     * ou substitui o último slot quando o Dock estiver cheio.
     */
    fun addOrReplaceDockPackage(
        current: List<String>,
        packageName: String,
        maxSlots: Int,
    ): List<String> {
        val safeMax = maxSlots.coerceAtLeast(1)
        if (packageName in current) return current - packageName
        return if (current.size < safeMax) {
            current + packageName
        } else {
            current.take(safeMax - 1) + packageName
        }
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
