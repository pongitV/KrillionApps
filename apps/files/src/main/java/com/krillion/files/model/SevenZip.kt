package com.krillion.files.model

import java.io.File
import java.io.InputStream
import org.apache.commons.compress.archivers.sevenz.SevenZFile

internal object SevenZip {
    private const val LIMIT = 512L * 1024L * 1024L

    fun read(input: InputStream, cache: File, dest: File? = null): List<ZipEntryInfo> {
        val archive = File.createTempFile("archive-", ".7z", cache)
        val entries = mutableListOf<ZipEntryInfo>()
        val buffer = ByteArray(32768)
        try {
            archive.outputStream().use { output ->
                var length = 0L
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    length += n
                    require(length <= LIMIT)
                    output.write(buffer, 0, n)
                }
            }
            SevenZFile.builder().setFile(archive).setMaxMemoryLimitKiB(65536).get().use { reader ->
                var total = 0L
                for (e in reader.entries) {
                    require(entries.size < 2000 && !e.isAntiItem && e.size in 0..(LIMIT - total))
                    total += e.size
                    val name = requireNotNull(e.name).replace('\\', '/')
                    require(name.isNotBlank() && !name.startsWith("/") && ".." !in name.split('/'))
                    entries += ZipEntryInfo(name, e.isDirectory, 0L, e.size)
                }
                if (dest != null) {
                    val root = dest.canonicalPath + File.separator
                    for (row in entries) {
                        checkNotNull(reader.nextEntry)
                        val target = File(dest, row.name)
                        require(target.canonicalPath.startsWith(root))
                        if (row.isDirectory) {
                            check(target.isDirectory || target.mkdirs())
                        } else {
                            target.parentFile?.mkdirs()
                            check(target.createNewFile())
                            target.outputStream().use { output ->
                                var left = row.uncompressedSizeBytes
                                while (left > 0) {
                                    val n = reader.read(buffer, 0, minOf(left, buffer.size.toLong()).toInt())
                                    check(n > 0)
                                    output.write(buffer, 0, n)
                                    left -= n
                                }
                            }
                        }
                    }
                }
            }
            return entries
        } finally { archive.delete() }
    }
}
