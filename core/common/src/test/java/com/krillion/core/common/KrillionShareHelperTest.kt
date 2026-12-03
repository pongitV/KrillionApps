package com.krillion.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KrillionShareHelperTest {
    @Test
    fun formatsCleanMarkdownSkippingBlankSections() {
        val doc = KrillionShareHelper.formatMarkdownDocument(
            title = "Calculation",
            sections = listOf(
                "Expression" to "2x^2 + 3",
                "Empty" to "   ",
                "Result" to "11",
            ),
        )
        assertTrue(doc.startsWith("# Calculation"))
        assertTrue(doc.contains("## Expression\n2x^2 + 3"))
        assertTrue(doc.contains("## Result\n11"))
        assertFalse(doc.contains("Empty"))
        assertEquals(false, doc.endsWith("\n"))
    }
}
