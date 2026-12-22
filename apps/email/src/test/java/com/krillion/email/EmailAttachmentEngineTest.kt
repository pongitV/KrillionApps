package com.krillion.email

import com.krillion.email.model.EmailAttachmentEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class EmailAttachmentEngineTest {
    @Test
    fun extractsDistinctAttachmentFilenamesFromMimeHeaders() {
        val raw = """
            Content-Disposition: attachment; filename="invoice_2026.pdf"
            Content-Type: image/png; name=chart.png
            Content-Disposition: attachment; filename="invoice_2026.pdf"
        """.trimIndent()
        assertEquals(listOf("invoice_2026.pdf", "chart.png"), EmailAttachmentEngine.extractAttachmentNames(raw))
    }
}
