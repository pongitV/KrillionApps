package com.krillion.vpn.data

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class FirewallDnsTest {
    @Test fun addressRulesDoNotChangeGlobalNetworkState() {
        val raw = "-A OUTPUT -d 192.0.2.1/32 -m owner --uid-owner 12000 -m comment --comment krillion_address -j REJECT"
        assertEquals(setOf("192.0.2.1"), parseAddresses(raw)[12000])
        assertTrue(parseRules(raw).isEmpty())
        for (ip in listOf("1", "1234", "123.456.7.8", "host", "1.1.1.1;id", "::::", "01.2.3.4", "fe80::4%lo"))
            assertFalse(numericAddress(ip))
        assertTrue(numericAddress("2001:db8::1"))
    }

    @Test fun conditionalRulesAreIndependent() {
        assertFalse(conditionalBlock(true, true, true, true, false, false))
        assertTrue(conditionalBlock(true, false, false, false, false, false))
        assertTrue(conditionalBlock(false, true, false, true, true, false))
        assertTrue(conditionalBlock(false, false, true, true, false, true))
        assertFalse(conditionalBlock(false, false, false, false, true, true))
    }

    @Test fun dnsRequiresMatchingQuestionAndAnswer() {
        val query = dnsQuery(42)
        val answer = query + byteArrayOf(0xc0.toByte(),12,0,1,0,1,0,0,0,60,0,4,127,0,0,1)
        answer[2] = 0x81.toByte()
        answer[7] = 1
        assertTrue(validReply(query, answer))
        assertFalse(validReply(dnsQuery(43), answer))
        assertFalse(validReply(query, answer.copyOf(10)))
        answer[3] = 3
        assertFalse(validReply(query, answer))
        assertEquals(14, DnsSample("test", listOf(28, 7, 14)).median)
        assertNull(DnsSample("test", emptyList()).median)
    }

    @Test fun tcpCountersStayWithTheirSocket() {
        val rows = socketRows("Netid State\n tcp ESTAB 0 0 127.0.0.1:1 127.0.0.1:2 uid:10001\n\tbytes_sent:35 bytes_received:25\nudp UNCONN 0 0 0.0.0.0:4 *:* uid:11000")
        assertEquals(2, rows.size)
        assertTrue(rows.first().contains("↓ 25 B   ↑ 35 B"))
        assertFalse(rows.last().contains("25 B"))
    }

    @Test fun headerExportRejectsTruncationAndExcessData() {
        val bytes = ByteBuffer.allocate(76).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0, 0xa1b2c3d4.toInt()).putInt(20, 113).putInt(32, 36).array()
        assertTrue(validCapture(bytes))
        assertFalse(validCapture(bytes.copyOf(72)))
        bytes[32] = 37
        assertFalse(validCapture(bytes.copyOf(77)))
    }
}
