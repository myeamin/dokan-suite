package com.dokansuite.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ItemTotalCalculatorTest {

    @Test
    fun testStandardUnitCalculation() {
        // Quantity 1, price 80 for Kg -> 80
        assertEquals(80L, ItemTotalCalculator.calculateItemTotal(80L, 1.0, "কেজি"))
        // Quantity 2.5, price 100 for Kg -> 250
        assertEquals(250L, ItemTotalCalculator.calculateItemTotal(100L, 2.5, "কেজি"))
        // Quantity 3, price 15 for Pcs -> 45
        assertEquals(45L, ItemTotalCalculator.calculateItemTotal(15L, 3.0, "পিস"))
    }

    @Test
    fun testGramAndMilliliterCalculation() {
        // 1000 grams at 80 Tk/kg -> 80
        assertEquals(80L, ItemTotalCalculator.calculateItemTotal(80L, 1000.0, "গ্রাম"))
        // 500 grams at 80 Tk/kg -> 40
        assertEquals(40L, ItemTotalCalculator.calculateItemTotal(80L, 500.0, "গ্রাম"))
        // 250 grams at 80 Tk/kg -> 20
        assertEquals(20L, ItemTotalCalculator.calculateItemTotal(80L, 250.0, "গ্রাম"))
        // 500 ml at 160 Tk/liter -> 80
        assertEquals(80L, ItemTotalCalculator.calculateItemTotal(160L, 500.0, "মিলি"))
    }

    @Test
    fun testPriceUnitResolution() {
        val resolvePriceUnit: (String) -> String = { qtyUnit ->
            when (qtyUnit.trim()) {
                "গ্রাম" -> "কেজি"
                "মিলি" -> "লিটার"
                else -> qtyUnit
            }
        }

        assertEquals("কেজি", resolvePriceUnit("গ্রাম"))
        assertEquals("লিটার", resolvePriceUnit("মিলি"))
        assertEquals("কেজি", resolvePriceUnit("কেজি"))
        assertEquals("লিটার", resolvePriceUnit("লিটার"))
        assertEquals("ডজন", resolvePriceUnit("ডজন"))
    }

    @Test
    fun testBanglaAndEnglishNumberParsing() {
        assertEquals(80L, BanglaUtils.parseInputNumber("80"))
        assertEquals(80L, BanglaUtils.parseInputNumber("৮০"))
        assertEquals(1.0, BanglaUtils.parseInputDouble("1"), 0.001)
        assertEquals(1.0, BanglaUtils.parseInputDouble("১"), 0.001)
        assertEquals(2.5, BanglaUtils.parseInputDouble("2.5"), 0.001)
        assertEquals(2.5, BanglaUtils.parseInputDouble("২.৫"), 0.001)
    }
}
