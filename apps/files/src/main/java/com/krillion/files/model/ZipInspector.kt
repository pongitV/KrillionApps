package com.krillion.files.model

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Inspetor, criador e extrator offline de arquivos `.zip` com proteção contra Zip-Slip.
 */
object ZipInspector {
    /**
     * Lista as entradas contidas em um fluxo `.zip`.
     */
    fun listEntries(input: InputStream): List<ZipEntryInfo> {
        val result = mutableListOf<ZipEntryInfo>()
        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                result += ZipEntryInfo(
                    name = entry.name,
                    isDirectory = entry.isDirectory,
                    compressedSizeBytes = entry.compressedSize.coerceAtLeast(0L),
                    uncompressedSizeBytes = entry.size.coerceAtLeast(0L),
                )
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return result.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    /**
     * Extrai um arquivo `.zip` para [destDir] validando cada caminho contra path traversal (Zip-Slip).
     */
    fun extractAll(input: InputStream, destDir: File): Int {
        if (!destDir.exists()) destDir.mkdirs()
        val destCanonical = destDir.canonicalPath + File.separator
        val maxEntries = 2000
        val maxTotalBytes = 512L * 1024L * 1024L
        var extractedCount = 0
        var totalEntries = 0
        var totalBytes = 0L

        ZipInputStream(input).use { zis ->
            val buffer = ByteArray(16 * 1024)
            var entry = zis.nextEntry
            while (entry != null) {
                totalEntries++
                if (totalEntries > maxEntries) {
                    throw SecurityException("Zip archive exceeds maximum entry limit ($maxEntries)")
                }
                val outFile = File(destDir, entry.name)
                val outCanonical = outFile.canonicalPath
                if (!outCanonical.startsWith(destCanonical) && outCanonical != destDir.canonicalPath) {
                    throw SecurityException("Blocked unsafe zip entry: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { fos ->
                        var read = zis.read(buffer)
                        while (read > 0) {
                            totalBytes += read
                            if (totalBytes > maxTotalBytes) {
                                throw SecurityException("Zip archive exceeds maximum uncompressed size")
                            }
                            fos.write(buffer, 0, read)
                            read = zis.read(buffer)
                        }
                    }
                    extractedCount++
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return extractedCount
    }

    /**
     * Compacta os arquivos/pastas em [sources] para [output].
     */
    fun createZip(sources: List<File>, output: OutputStream): Int {
        var added = 0
        ZipOutputStream(output).use { zos ->
            sources.forEach { source ->
                if (source.exists()) {
                    added += writeNode(source, source.name, zos)
                }
            }
        }
        return added
    }

    private fun writeNode(file: File, entryName: String, zos: ZipOutputStream): Int {
        if (file.isDirectory) {
            val dirEntry = ZipEntry("$entryName/")
            zos.putNextEntry(dirEntry)
            zos.closeEntry()
            var count = 0
            file.listFiles().orEmpty().forEach { child ->
                count += writeNode(child, "$entryName/${child.name}", zos)
            }
            return count
        }
        zos.putNextEntry(ZipEntry(entryName))
        file.inputStream().use { input ->
            input.copyTo(zos, bufferSize = 16 * 1024)
        }
        zos.closeEntry()
        return 1
    }
}
