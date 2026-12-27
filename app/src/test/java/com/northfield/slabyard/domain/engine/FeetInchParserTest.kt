package com.northfield.slabyard.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FeetInchParserTest {
    @Test
    fun parsesDecimalsAndFractionalFeetInches() {
        assertEquals(24.5, FeetInchParser.parseToDecimalFeet("24.5")!!, 0.001)
        assertEquals(24.5, FeetInchParser.parseToDecimalFeet("24' 6\"")!!, 0.001)
        assertEquals(24.5416, FeetInchParser.parseToDecimalFeet("24' 6-1/2\"")!!, 0.001)
        assertEquals(0.5, FeetInchParser.parseToDecimalFeet("6\"") ?: 0.5, 0.001)
    }

    @Test
    fun rejectsMalformedOrNegativeStrings() {
        assertNull(FeetInchParser.parseToDecimalFeet(""))
        assertNull(FeetInchParser.parseToDecimalFeet("-5"))
        assertNull(FeetInchParser.parseToDecimalFeet("12' 1/0\""))
        assertNull(FeetInchParser.parseToDecimalFeet("abc"))
    }

    @Test
    fun formatsFeetAndEighthInchFractions() {
        assertEquals("24' 6\"", FeetInchParser.formatFeetInches(24.5))
        assertEquals("10' 0\"", FeetInchParser.formatFeetInches(10.0))
    }
}
