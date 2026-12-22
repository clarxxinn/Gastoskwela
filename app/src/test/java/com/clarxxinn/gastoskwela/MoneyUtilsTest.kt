package com.clarxxinn.gastoskwela

import com.clarxxinn.gastoskwela.utils.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyUtilsTest {
    @Test
    fun pesoAmountsKeepCentavosAndThousandsSeparators() {
        assertEquals("₱0.01", MoneyUtils.format(1L))
        assertEquals("₱1,240.00", MoneyUtils.format(124_000L))
        assertEquals("₱1,240.05", MoneyUtils.format(124_005L))
    }
}
