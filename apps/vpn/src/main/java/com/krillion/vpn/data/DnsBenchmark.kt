package com.krillion.vpn.data

import kotlinx.coroutines.*
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.ThreadLocalRandom

internal fun numericAddress(text: String): Boolean {
    if (text.isBlank() || text.length > 45 || !text.matches(Regex("[a-fA-F0-9.:]+"))) return false
    if (':' in text) return runCatching { InetAddress.getByName(text) }.isSuccess
    val parts = text.split('.')
    return parts.size == 4 && parts.all { it.toIntOrNull() in 0..255 && it.toInt().toString() == it }
}

internal fun dnsQuery(id: Int) = byteArrayOf((id shr 8).toByte(), id.toByte(), 1, 0, 0, 1, 0, 0, 0, 0, 0, 0, 7) +
    "example".toByteArray() + byteArrayOf(3) + "com".toByteArray() + byteArrayOf(0, 0, 1, 0, 1)

internal fun validReply(query: ByteArray, reply: ByteArray): Boolean =
    reply.size >= query.size + 12 && reply[0] == query[0] && reply[1] == query[1] &&
        reply[2].toInt() and 0xfa == 0x80 && reply[3].toInt() and 0xf == 0 &&
        reply[4].toInt() == 0 && reply[5].toInt() == 1 &&
        (reply[6].toInt() != 0 || reply[7].toInt() != 0) &&
        (12 until query.size).all { reply[it] == query[it] }

internal data class DnsSample(val ip: String, val times: List<Int>) {
    val median: Int? get() = times.sorted().getOrNull(times.size / 2)
}

internal suspend fun benchmark(ips: List<String>) = coroutineScope {
    ips.distinct().filter(::numericAddress).map { ip ->
        async(Dispatchers.IO) {
            val times = mutableListOf<Int>()
            repeat(3) {
                ensureActive()
                val query = dnsQuery(ThreadLocalRandom.current().nextInt(65536))
                try {
                    DatagramSocket().use { socket ->
                        socket.soTimeout = 1600
                        socket.connect(InetAddress.getByName(ip), 53)
                        val packet = DatagramPacket(ByteArray(2048), 2048)
                        val start = System.nanoTime()
                        socket.send(DatagramPacket(query, query.size))
                        socket.receive(packet)
                        val elapsed = System.nanoTime() - start
                        if (validReply(query, packet.data.copyOf(packet.length))) times += (elapsed / 1000000).toInt()
                    }
                } catch (_: java.io.IOException) {
                    // An unanswered probe is counted as a loss, never as a zero latency.
                } catch (_: SecurityException) { }
            }
            DnsSample(ip, times)
        }
    }.awaitAll().sortedWith(compareByDescending<DnsSample> { it.times.size }.thenBy { it.median ?: Int.MAX_VALUE })
}
