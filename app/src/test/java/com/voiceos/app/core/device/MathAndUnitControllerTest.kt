package com.voiceos.app.core.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathAndUnitControllerTest {

    @Test
    fun `evaluates arithmetic and percentages`() {
        val pct = MathAndUnitController.evaluate("what is 18% of 2500")
        assertTrue(pct is ExecutionResult.Success)
        assertEquals("18% of 2500 is 450.", (pct as ExecutionResult.Success).message)

        val mul = MathAndUnitController.evaluate("calculate 245 times 18")
        assertEquals("The answer is 4410.", (mul as ExecutionResult.Success).message)
    }

    @Test
    fun `converts units accurately`() {
        val kgToLb = MathAndUnitController.evaluate("convert 10 kg to pounds")
        assertTrue(kgToLb is ExecutionResult.Success)
        assertEquals("10 kg is 22.05 pounds.", (kgToLb as ExecutionResult.Success).message)

        val cToF = MathAndUnitController.evaluate("convert 100 c to f")
        assertEquals("100 c is 212 Fahrenheit.", (cToF as ExecutionResult.Success).message)
    }

    @Test
    fun `handles divide by zero gracefully`() {
        val divZero = MathAndUnitController.evaluate("calculate 10 / 0")
        assertTrue(divZero is ExecutionResult.Failure)
    }
}
