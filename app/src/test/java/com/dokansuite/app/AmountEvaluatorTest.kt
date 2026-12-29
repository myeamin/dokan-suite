package com.dokansuite.app

import org.junit.Assert.*
import org.junit.Test

class AmountEvaluatorTest {

    @Test
    fun `test basic arithmetic and precedence`() {
        val result = AmountEvaluator.evaluate("120+50×2")
        assertTrue(result is AmountEvalResult.Success)
        val success = result as AmountEvalResult.Success
        assertEquals(220L, success.amount)
        assertTrue(success.hasOperator)

        val result2 = AmountEvaluator.evaluate("100-30÷3")
        assertTrue(result2 is AmountEvalResult.Success)
        assertEquals(90L, (result2 as AmountEvalResult.Success).amount)

        val result3 = AmountEvaluator.evaluate("10+20*3-50/2")
        assertTrue(result3 is AmountEvalResult.Success)
        assertEquals(45L, (result3 as AmountEvalResult.Success).amount)
    }

    @Test
    fun `test bangla digits and unicode operators`() {
        val result = AmountEvaluator.evaluate("১২০+৫০×২")
        assertTrue(result is AmountEvalResult.Success)
        val success = result as AmountEvalResult.Success
        assertEquals(220L, success.amount)
        assertTrue(success.hasOperator)

        val result2 = AmountEvaluator.evaluate("১০০−৩০÷৩")
        assertTrue(result2 is AmountEvalResult.Success)
        assertEquals(90L, (result2 as AmountEvalResult.Success).amount)
    }

    @Test
    fun `test plain numbers and decimal rounding`() {
        // Plain number without operator
        val resPlain = AmountEvaluator.evaluate("120")
        assertTrue(resPlain is AmountEvalResult.Success)
        val successPlain = resPlain as AmountEvalResult.Success
        assertEquals(120L, successPlain.amount)
        assertFalse(successPlain.hasOperator)

        // 12.5 must round to 13 half-up
        val res12_5 = AmountEvaluator.evaluate("12.5")
        assertTrue(res12_5 is AmountEvalResult.Success)
        val success12_5 = res12_5 as AmountEvalResult.Success
        assertEquals(13L, success12_5.amount)
        assertFalse(success12_5.hasOperator)

        // 12.4 must round to 12
        val res12_4 = AmountEvaluator.evaluate("12.4")
        assertTrue(res12_4 is AmountEvalResult.Success)
        assertEquals(12L, (res12_4 as AmountEvalResult.Success).amount)

        // Decimal in expression
        val resExprDec = AmountEvaluator.evaluate("10.5+2.4")
        assertTrue(resExprDec is AmountEvalResult.Success)
        val successExprDec = resExprDec as AmountEvalResult.Success
        assertEquals(13L, successExprDec.amount) // 12.9 -> 13
        assertTrue(successExprDec.hasOperator)
    }

    @Test
    fun `test commas and spaces`() {
        val result = AmountEvaluator.evaluate("1,200.50 + 500")
        assertTrue(result is AmountEvalResult.Success)
        assertEquals(1701L, (result as AmountEvalResult.Success).amount) // 1700.50 -> 1701
    }

    @Test
    fun `test error incomplete input`() {
        val res1 = AmountEvaluator.evaluate("120+")
        assertTrue(res1 is AmountEvalResult.Error)
        assertEquals(AmountEvalResult.ErrorType.INCOMPLETE, (res1 as AmountEvalResult.Error).type)
        assertEquals("অসম্পূর্ণ হিসাব", res1.message)

        val res2 = AmountEvaluator.evaluate("120+*50")
        assertTrue(res2 is AmountEvalResult.Error)
        assertEquals(AmountEvalResult.ErrorType.INCOMPLETE, (res2 as AmountEvalResult.Error).type)

        val res3 = AmountEvaluator.evaluate(".")
        assertTrue(res3 is AmountEvalResult.Error)
        assertEquals(AmountEvalResult.ErrorType.INCOMPLETE, (res3 as AmountEvalResult.Error).type)
    }

    @Test
    fun `test error division by zero`() {
        val result = AmountEvaluator.evaluate("120÷0")
        assertTrue(result is AmountEvalResult.Error)
        val err = result as AmountEvalResult.Error
        assertEquals(AmountEvalResult.ErrorType.DIVISION_BY_ZERO, err.type)
        assertEquals("শূন্য দিয়ে ভাগ করা যাবে না", err.message)

        val result2 = AmountEvaluator.evaluate("120/0.0")
        assertTrue(result2 is AmountEvalResult.Error)
        assertEquals(AmountEvalResult.ErrorType.DIVISION_BY_ZERO, (result2 as AmountEvalResult.Error).type)
    }

    @Test
    fun `test error result less than or equal to zero`() {
        val resNegative = AmountEvaluator.evaluate("50-100")
        assertTrue(resNegative is AmountEvalResult.Error)
        val err1 = resNegative as AmountEvalResult.Error
        assertEquals(AmountEvalResult.ErrorType.INVALID_RESULT, err1.type)
        assertEquals("পরিমাণ ০ এর বেশি হতে হবে", err1.message)

        val resZero = AmountEvaluator.evaluate("50-50")
        assertTrue(resZero is AmountEvalResult.Error)
        assertEquals(AmountEvalResult.ErrorType.INVALID_RESULT, (resZero as AmountEvalResult.Error).type)

        val resZeroPlain = AmountEvaluator.evaluate("0")
        assertTrue(resZeroPlain is AmountEvalResult.Error)
        assertEquals(AmountEvalResult.ErrorType.INVALID_RESULT, (resZeroPlain as AmountEvalResult.Error).type)
    }

    @Test
    fun `test error overflow`() {
        val result = AmountEvaluator.evaluate("999999999999999999999999999999999999")
        assertTrue(result is AmountEvalResult.Error)
        val err = result as AmountEvalResult.Error
        assertEquals(AmountEvalResult.ErrorType.OVERFLOW, err.type)
        assertEquals("পরিমাণ অত্যন্ত বড়", err.message)
    }

    @Test
    fun `test empty input`() {
        val result = AmountEvaluator.evaluate("")
        assertTrue(result is AmountEvalResult.Empty)

        val resultSpaces = AmountEvaluator.evaluate("   ")
        assertTrue(resultSpaces is AmountEvalResult.Empty)
    }
}
