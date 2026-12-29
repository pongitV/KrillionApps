package com.krillion.core.designsystem

import com.krillion.core.designsystem.components.KrillionTabBackStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KrillionTabBackStackTest {
    @Test
    fun recordsAndPopsInReverseOrder() {
        val stack = KrillionTabBackStack("A")
        assertFalse(stack.canPop)
        stack.recordTab("B")
        stack.recordTab("C")
        assertTrue(stack.canPop)
        assertEquals(2, stack.size)
        assertEquals("B", stack.pop())
        assertEquals("A", stack.pop())
        assertNull(stack.pop())
        assertFalse(stack.canPop)
    }

    @Test
    fun deduplicatesConsecutiveTabsAndHandlesRevisitAfterPop() {
        val stack = KrillionTabBackStack("A")
        stack.recordTab("A")
        assertEquals(0, stack.size)
        stack.recordTab("B")
        stack.recordTab("C")
        assertEquals("B", stack.pop())
        stack.recordTab("D")
        assertEquals("B", stack.pop())
        assertEquals("A", stack.pop())
        assertNull(stack.pop())
    }

    @Test
    fun capsHistorySize() {
        val stack = KrillionTabBackStack(0, maxSize = 3)
        for (i in 1..6) {
            stack.recordTab(i)
        }
        assertEquals(3, stack.size)
        assertEquals(5, stack.pop())
        assertEquals(4, stack.pop())
        assertEquals(3, stack.pop())
        assertNull(stack.pop())
    }
}
