package com.krillion.phone

import com.krillion.phone.model.BlockRuleKind
import com.krillion.phone.model.SpamListCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class SpamListCodecTest {
    @Test
    fun parsesExactWildcardAndRegexRulesIgnoringCommentsAndDuplicates() {
        val raw = """
            # Community blocklist
            +551199990000,Telemarketing
            +27*,Intl prefix
            ^\+550800\d+,Toll free
            +27*,Duplicate
            
        """.trimIndent()
        val rules = SpamListCodec.parseSpamBlocklist(raw)
        assertEquals(3, rules.size)
        assertEquals(BlockRuleKind.EXACT, rules[0].kind)
        assertEquals("Telemarketing", rules[0].label)
        assertEquals(BlockRuleKind.WILDCARD, rules[1].kind)
        assertEquals(BlockRuleKind.REGEX, rules[2].kind)
    }
}
