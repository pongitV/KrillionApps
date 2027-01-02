package com.krillion.calculator
import com.krillion.calculator.ui.installment
import com.krillion.calculator.ui.summary
import org.junit.Assert.*
import org.junit.Test
class ExtraTest {
    @Test fun rateAndMedian() {
        assertEquals(10.0, installment(120.0,0.0,12),1e-7)
        assertEquals(110.0, installment(100.0,0.1,1),1e-7)
        assertEquals(2.5, summary(listOf(9.0,1.0,2.0,3.0))[2],1e-7)
    }
}
