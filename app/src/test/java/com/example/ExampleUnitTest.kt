package com.example

import com.example.domain.CalcEvalResult
import com.example.domain.ScientificCalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun basicOperations_workCorrectly() {
        assertEquals(CalcEvalResult.Success("15"), ScientificCalculatorEngine.evaluate("10+5", true))
        assertEquals(CalcEvalResult.Success("5"), ScientificCalculatorEngine.evaluate("10-5", true))
        assertEquals(CalcEvalResult.Success("50"), ScientificCalculatorEngine.evaluate("10×5", true))
        assertEquals(CalcEvalResult.Success("2.5"), ScientificCalculatorEngine.evaluate("5÷2", true))
        assertEquals(CalcEvalResult.Success("0.3"), ScientificCalculatorEngine.evaluate("0.1+0.2", true))
    }

    @Test
    fun percentagesAndRoots_workCorrectly() {
        assertEquals(CalcEvalResult.Success("220"), ScientificCalculatorEngine.evaluate("200+10%", true))
        assertEquals(CalcEvalResult.Success("75"), ScientificCalculatorEngine.evaluate("100-25%", true))
        assertEquals(CalcEvalResult.Success("0.5"), ScientificCalculatorEngine.evaluate("50%", true))
        assertEquals(CalcEvalResult.Success("9"), ScientificCalculatorEngine.evaluate("√(81)", true))
    }

    @Test
    fun scientificFunctions_workCorrectly() {
        assertEquals(CalcEvalResult.Success("0.5"), ScientificCalculatorEngine.evaluate("sin(30)", true))
        assertEquals(CalcEvalResult.Success("0"), ScientificCalculatorEngine.evaluate("cos(90)", true))
        assertEquals(CalcEvalResult.Success("2"), ScientificCalculatorEngine.evaluate("log(100)", true))
        assertEquals(CalcEvalResult.Success("120"), ScientificCalculatorEngine.evaluate("5!", true))
        assertEquals(CalcEvalResult.Success("64"), ScientificCalculatorEngine.evaluate("2^6", true))
        assertEquals(CalcEvalResult.Success("3"), ScientificCalculatorEngine.evaluate("∛(27)", true))
        assertEquals(CalcEvalResult.Success("27"), ScientificCalculatorEngine.evaluate("3³", true))
    }

    @Test
    fun divisionByZero_returnsError() {
        val result = ScientificCalculatorEngine.evaluate("10÷0", true)
        assertTrue(result is CalcEvalResult.Error)
    }
}
