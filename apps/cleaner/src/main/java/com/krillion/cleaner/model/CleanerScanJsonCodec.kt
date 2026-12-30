package com.krillion.cleaner.model

import com.krillion.core.common.KrillionJson

object CleanerScanJsonCodec {
    private const val MAX_TREE_DEPTH = 8

    fun encodeScanResult(result: CleanerScanResult): String {
        val sb = StringBuilder(4096)
        sb.append("{\n  \"usedBytes\": ").append(result.usedBytes)
        sb.append(",\n  \"totalBytes\": ").append(result.totalBytes)
        sb.append(",\n  \"scannedAtMs\": ").append(result.scannedAtMs)
        sb.append(",\n  \"corpses\": ")
        appendJunkList(sb, result.corpses)
        sb.append(",\n  \"systemJunk\": ")
        appendJunkList(sb, result.systemJunk)
        sb.append(",\n  \"appCaches\": ")
        appendJunkList(sb, result.appCaches)
        sb.append(",\n  \"duplicateGroups\": [")
        result.duplicateGroups.forEachIndexed { idx, grp ->
            if (idx > 0) sb.append(',')
            sb.append("{\"hashHex\": "); KrillionJson.appendQuoted(sb, grp.hashHex)
            sb.append(",\"sizeBytes\": ").append(grp.sizeBytes)
            sb.append(",\"files\": [")
            grp.files.forEachIndexed { fIdx, f ->
                if (fIdx > 0) sb.append(',')
                sb.append("{\"path\": "); KrillionJson.appendQuoted(sb, f.path)
                sb.append(",\"name\": "); KrillionJson.appendQuoted(sb, f.name)
                sb.append(",\"parentFolder\": "); KrillionJson.appendQuoted(sb, f.parentFolder)
                sb.append(",\"sizeBytes\": ").append(f.sizeBytes)
                sb.append(",\"lastModifiedMs\": ").append(f.lastModifiedMs)
                sb.append(",\"mimeCategory\": "); KrillionJson.appendQuoted(sb, f.mimeCategory)
                sb.append('}')
            }
            sb.append("]}")
        }
        sb.append("],\n  \"categories\": [")
        result.categories.forEachIndexed { idx, c ->
            if (idx > 0) sb.append(',')
            sb.append("{\"label\": "); KrillionJson.appendQuoted(sb, c.label)
            sb.append(",\"totalBytes\": ").append(c.totalBytes)
            sb.append(",\"fileCount\": ").append(c.fileCount)
            sb.append('}')
        }
        sb.append("],\n  \"largestFiles\": [")
        result.largestFiles.forEachIndexed { idx, lf ->
            if (idx > 0) sb.append(',')
            sb.append("{\"path\": "); KrillionJson.appendQuoted(sb, lf.path)
            sb.append(",\"name\": "); KrillionJson.appendQuoted(sb, lf.name)
            sb.append(",\"folder\": "); KrillionJson.appendQuoted(sb, lf.folder)
            sb.append(",\"sizeBytes\": ").append(lf.sizeBytes)
            sb.append(",\"lastModifiedMs\": ").append(lf.lastModifiedMs)
            sb.append(",\"category\": "); KrillionJson.appendQuoted(sb, lf.category)
            sb.append('}')
        }
        sb.append("],\n  \"storageTreeRoot\": ")
        if (result.storageTreeRoot == null) {
            sb.append("null")
        } else {
            appendStorageTreeNode(sb, result.storageTreeRoot, depth = 0)
        }
        sb.append("\n}")
        return sb.toString()
    }

    fun decodeScanResult(raw: String): CleanerScanResult? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val usedBytes = (root["usedBytes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val totalBytes = (root["totalBytes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val scannedAtMs = (root["scannedAtMs"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val corpses = parseJunkList(root["corpses"])
            val systemJunk = parseJunkList(root["systemJunk"])
            val appCaches = parseJunkList(root["appCaches"])
            val duplicateGroups = (root["duplicateGroups"] as? List<*>)?.mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val hashHex = (map["hashHex"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val sizeBytes = (map["sizeBytes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
                val files = (map["files"] as? List<*>)?.mapNotNull { fItem ->
                    val fm = fItem as? Map<*, *> ?: return@mapNotNull null
                    val path = (fm["path"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    DuplicateFileEntry(
                        path = path,
                        name = (fm["name"] as? String).orEmpty(),
                        parentFolder = (fm["parentFolder"] as? String).orEmpty(),
                        sizeBytes = (fm["sizeBytes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: sizeBytes,
                        lastModifiedMs = (fm["lastModifiedMs"] as? Number)?.toLong() ?: 0L,
                        mimeCategory = (fm["mimeCategory"] as? String).orEmpty().ifBlank { "Other" },
                    )
                }.orEmpty()
                if (files.size >= 2) DuplicateGroup(hashHex = hashHex, sizeBytes = sizeBytes, files = files) else null
            }.orEmpty()
            val categories = (root["categories"] as? List<*>)?.mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val label = (map["label"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                StorageCategorySummary(
                    label = label,
                    totalBytes = (map["totalBytes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
                    fileCount = (map["fileCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                )
            }.orEmpty()
            val largestFiles = (root["largestFiles"] as? List<*>)?.mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val path = (map["path"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                LargeFileItem(
                    path = path,
                    name = (map["name"] as? String).orEmpty(),
                    folder = (map["folder"] as? String).orEmpty(),
                    sizeBytes = (map["sizeBytes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
                    lastModifiedMs = (map["lastModifiedMs"] as? Number)?.toLong() ?: 0L,
                    category = (map["category"] as? String).orEmpty().ifBlank { "Other" },
                )
            }.orEmpty()
            val treeRoot = parseStorageTreeNode(root["storageTreeRoot"], depth = 0)
            CleanerScanResult(
                corpses = corpses,
                systemJunk = systemJunk,
                appCaches = appCaches,
                duplicateGroups = duplicateGroups,
                categories = categories,
                largestFiles = largestFiles,
                storageTreeRoot = treeRoot,
                usedBytes = usedBytes,
                totalBytes = totalBytes,
                scannedAtMs = scannedAtMs,
            )
        }.getOrNull()
    }

    fun encodeDuplicatesProgress(state: DuplicatesProgressState): String {
        val sb = StringBuilder()
        sb.append("{\n  \"selectedPaths\": ")
        KrillionJson.appendStringList(sb, state.selectedPaths.sorted())
        sb.append(",\n  \"reviewedGroupHashes\": ")
        KrillionJson.appendStringList(sb, state.reviewedGroupHashes.sorted())
        sb.append(",\n  \"filterMode\": ")
        KrillionJson.appendQuoted(sb, state.filterMode.name)
        sb.append(",\n  \"firstVisibleIndex\": ").append(state.firstVisibleIndex.coerceAtLeast(0))
        sb.append("\n}")
        return sb.toString()
    }

    fun decodeDuplicatesProgress(raw: String): DuplicatesProgressState {
        if (raw.isBlank()) return DuplicatesProgressState()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return DuplicatesProgressState()
            val selected = (root["selectedPaths"] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
            val reviewed = (root["reviewedGroupHashes"] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
            val filter = (root["filterMode"] as? String)
                ?.let { name -> runCatching { DuplicatesFilterMode.valueOf(name) }.getOrNull() }
                ?: DuplicatesFilterMode.PENDING
            val firstIdx = (root["firstVisibleIndex"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            DuplicatesProgressState(
                selectedPaths = selected,
                reviewedGroupHashes = reviewed,
                filterMode = filter,
                firstVisibleIndex = firstIdx,
            )
        }.getOrDefault(DuplicatesProgressState())
    }

    private fun appendJunkList(sb: StringBuilder, items: List<JunkCandidate>) {
        sb.append('[')
        items.forEachIndexed { idx, item ->
            if (idx > 0) sb.append(',')
            sb.append("{\"path\": "); KrillionJson.appendQuoted(sb, item.path)
            sb.append(",\"name\": "); KrillionJson.appendQuoted(sb, item.name)
            sb.append(",\"detail\": "); KrillionJson.appendQuoted(sb, item.detail)
            sb.append(",\"sizeBytes\": ").append(item.sizeBytes)
            sb.append(",\"lastModifiedMs\": ").append(item.lastModifiedMs)
            sb.append(",\"kind\": "); KrillionJson.appendQuoted(sb, item.kind.name)
            sb.append(",\"isDirectory\": ").append(item.isDirectory)
            sb.append('}')
        }
        sb.append(']')
    }

    private fun parseJunkList(raw: Any?): List<JunkCandidate> {
        return (raw as? List<*>)?.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val path = (map["path"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val kindName = (map["kind"] as? String).orEmpty()
            val kind = runCatching { JunkKind.valueOf(kindName) }.getOrDefault(JunkKind.TEMP_FILE)
            JunkCandidate(
                path = path,
                name = (map["name"] as? String).orEmpty(),
                detail = (map["detail"] as? String).orEmpty(),
                sizeBytes = (map["sizeBytes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
                lastModifiedMs = (map["lastModifiedMs"] as? Number)?.toLong() ?: 0L,
                kind = kind,
                isDirectory = (map["isDirectory"] as? Boolean) ?: false,
            )
        }.orEmpty()
    }

    private fun appendStorageTreeNode(sb: StringBuilder, node: StorageTreeNode, depth: Int) {
        sb.append("{\"path\": "); KrillionJson.appendQuoted(sb, node.path)
        sb.append(",\"name\": "); KrillionJson.appendQuoted(sb, node.name)
        sb.append(",\"sizeBytes\": ").append(node.sizeBytes)
        sb.append(",\"isDirectory\": ").append(node.isDirectory)
        sb.append(",\"category\": "); KrillionJson.appendQuoted(sb, node.category)
        sb.append(",\"fileCount\": ").append(node.fileCount)
        sb.append(",\"children\": [")
        if (depth < MAX_TREE_DEPTH) {
            node.children.forEachIndexed { idx, child ->
                if (idx > 0) sb.append(',')
                appendStorageTreeNode(sb, child, depth + 1)
            }
        }
        sb.append("]}")
    }

    private fun parseStorageTreeNode(raw: Any?, depth: Int): StorageTreeNode? {
        if (depth > MAX_TREE_DEPTH) return null
        val map = raw as? Map<*, *> ?: return null
        val path = (map["path"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val children = if (depth < MAX_TREE_DEPTH) {
            (map["children"] as? List<*>)?.mapNotNull { parseStorageTreeNode(it, depth + 1) }.orEmpty()
        } else {
            emptyList()
        }
        return StorageTreeNode(
            path = path,
            name = (map["name"] as? String).orEmpty(),
            sizeBytes = (map["sizeBytes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            isDirectory = (map["isDirectory"] as? Boolean) ?: false,
            category = (map["category"] as? String).orEmpty().ifBlank { "Other" },
            fileCount = (map["fileCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 1,
            children = children,
        )
    }
}
